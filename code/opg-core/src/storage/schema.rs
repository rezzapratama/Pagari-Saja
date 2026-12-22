//! Database schema and opening a device database.

use std::path::Path;
use std::time::Duration;

use rand::{rngs::OsRng, RngCore};
use rusqlite::Connection;

use super::records::StorageError;

pub const SCHEMA_VERSION: u32 = 2;

/// Versi turunan kunci. 2 = HKDF dengan salt per basis data. Basis data lama
/// tanpa penanda ini memakai salt tetap supaya record lamanya tetap terbuka.
pub const KDF_VERSION: u32 = 2;

/// Cadangan sebelum migrasi skema. Nama tetap agar uji dan panduan cepat cocok.
pub const MIGRATION_BACKUP: &str = "migration_backup_v1";

/// Cadangan khusus basis data ini: dua basis data di satu direktori tidak
/// boleh memakai cadangan yang sama.
pub fn migration_backup_path(path: &Path) -> std::path::PathBuf {
    let name = path
        .file_name()
        .and_then(|name| name.to_str())
        .unwrap_or("state.db");
    path.with_file_name(format!("{name}.{MIGRATION_BACKUP}"))
}

const RECORDS_DDL: &str = "
CREATE TABLE IF NOT EXISTS records (
    id TEXT PRIMARY KEY NOT NULL,
    kind TEXT NOT NULL,
    device_id TEXT NOT NULL,
    occurred_at_ms INTEGER NOT NULL,
    nonce BLOB NOT NULL,
    payload BLOB NOT NULL
);
CREATE INDEX IF NOT EXISTS records_kind_time ON records(kind, occurred_at_ms);
CREATE INDEX IF NOT EXISTS records_time ON records(occurred_at_ms);
CREATE TABLE IF NOT EXISTS meta (
    key TEXT PRIMARY KEY NOT NULL,
    value BLOB NOT NULL
);
";

/// Opens or creates the database at `path` and makes sure its schema is usable.
pub fn open(path: &Path) -> Result<Connection, StorageError> {
    if let Some(parent) = path.parent() {
        if !parent.as_os_str().is_empty() {
            std::fs::create_dir_all(parent).map_err(|_| StorageError::InvalidPath)?;
        }
    }
    let mut conn = Connection::open(path).map_err(|_| StorageError::OpenFailed)?;
    conn.busy_timeout(Duration::from_secs(5))
        .map_err(|_| StorageError::OpenFailed)?;
    let mode: String = conn
        .query_row("PRAGMA journal_mode=WAL", [], |row| row.get(0))
        .map_err(|_| StorageError::OpenFailed)?;
    if !mode.eq_ignore_ascii_case("wal") {
        return Err(StorageError::OpenFailed);
    }
    conn.pragma_update(None, "foreign_keys", true)
        .map_err(|_| StorageError::OpenFailed)?;

    let version: u32 = conn
        .pragma_query_value(None, "user_version", |row| row.get(0))
        .map_err(|_| StorageError::OpenFailed)?;
    if version > SCHEMA_VERSION {
        return Err(StorageError::SchemaTooNew);
    }
    match version {
        0 => initialize(&mut conn)?,
        1 => migrate_v1_to_v2(&mut conn, path)?,
        _ => {}
    }
    Ok(conn)
}

/// Salt KDF milik basis data ini, hanya bila dibuat oleh versi yang memakainya.
pub fn kdf_salt(conn: &Connection) -> Option<Vec<u8>> {
    let version: Vec<u8> = conn
        .query_row(
            "SELECT value FROM meta WHERE key='kdf_version'",
            [],
            |row| row.get(0),
        )
        .ok()?;
    if version != KDF_VERSION.to_be_bytes().to_vec() {
        return None;
    }
    conn.query_row("SELECT value FROM meta WHERE key='kdf_salt'", [], |row| {
        row.get::<_, Vec<u8>>(0)
    })
    .ok()
    .filter(|salt| salt.len() == 32)
}

/// Skema 1 ke 2: buat cadangan sekali, lalu naikkan versi dalam transaksi.
///
/// Idempoten: versi 2 tidak masuk lagi. Bila proses berhenti di tengah,
/// transaksi dibatalkan dan cadangan yang sudah ada dipakai ulang.
fn migrate_v1_to_v2(conn: &mut Connection, path: &Path) -> Result<(), StorageError> {
    let backup = migration_backup_path(path);
    if !backup.exists() {
        // VACUUM INTO menyalin isi WAL juga. Rename membuat cadangan final atomik.
        let tmp = backup.with_extension("tmp");
        let _ = std::fs::remove_file(&tmp);
        let tmp_text = tmp.to_str().ok_or(StorageError::InvalidPath)?;
        conn.execute("VACUUM INTO ?1", [tmp_text])
            .map_err(|_| StorageError::OpenFailed)?;
        std::fs::rename(&tmp, &backup).map_err(|_| StorageError::OpenFailed)?;
    }
    let tx = conn.transaction().map_err(|_| StorageError::OpenFailed)?;
    tx.execute(
        "INSERT INTO meta(key, value) VALUES ('schema_version', ?1)
         ON CONFLICT(key) DO UPDATE SET value = excluded.value",
        [SCHEMA_VERSION.to_be_bytes().to_vec()],
    )
    .map_err(|_| StorageError::OpenFailed)?;
    tx.pragma_update(None, "user_version", SCHEMA_VERSION)
        .map_err(|_| StorageError::OpenFailed)?;
    tx.commit().map_err(|_| StorageError::OpenFailed)
}

fn initialize(conn: &mut Connection) -> Result<(), StorageError> {
    let tx = conn.transaction().map_err(|_| StorageError::OpenFailed)?;
    tx.execute_batch(RECORDS_DDL)
        .map_err(|_| StorageError::OpenFailed)?;

    let mut salt = [0u8; 32];
    OsRng.fill_bytes(&mut salt);
    let entries: [(&str, Vec<u8>); 4] = [
        ("schema_version", SCHEMA_VERSION.to_be_bytes().to_vec()),
        ("kdf_salt", salt.to_vec()),
        ("kdf_version", KDF_VERSION.to_be_bytes().to_vec()),
        ("created_at_ms", super::now_ms().to_be_bytes().to_vec()),
    ];
    for (key, value) in entries {
        tx.execute(
            "INSERT OR IGNORE INTO meta(key, value) VALUES (?1, ?2)",
            rusqlite::params![key, value],
        )
        .map_err(|_| StorageError::OpenFailed)?;
    }
    tx.pragma_update(None, "user_version", SCHEMA_VERSION)
        .map_err(|_| StorageError::OpenFailed)?;
    tx.commit().map_err(|_| StorageError::OpenFailed)
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::path::PathBuf;

    fn temp_path(name: &str) -> PathBuf {
        std::env::temp_dir().join(format!(
            "opg-schema-{}-{}-{name}.db",
            std::process::id(),
            super::super::now_ms()
        ))
    }

    fn legacy_v1(path: &Path) {
        let conn = Connection::open(path).unwrap();
        conn.execute_batch(RECORDS_DDL).unwrap();
        conn.pragma_update(None, "user_version", 1u32).unwrap();
        conn.execute(
            "INSERT INTO meta(key, value) VALUES ('schema_version', ?1)",
            [1u32.to_be_bytes().to_vec()],
        )
        .unwrap();
        // State satu perangkat lama: satu record dengan payload terenkripsi.
        conn.execute(
            "INSERT INTO records(id, kind, device_id, occurred_at_ms, nonce, payload)
             VALUES ('old-1', 'event', 'dev-1', 5, X'00', X'0102')",
            [],
        )
        .unwrap();
    }

    fn cleanup(path: &Path) {
        let _ = std::fs::remove_file(path);
        let _ = std::fs::remove_file(path.with_file_name(MIGRATION_BACKUP));
        let _ = std::fs::remove_file(migration_backup_path(path));
        let _ = std::fs::remove_file(path.with_extension("db-wal"));
        let _ = std::fs::remove_file(path.with_extension("db-shm"));
    }

    #[test]
    fn dua_basis_data_memakai_cadangan_berbeda() {
        let a = temp_path("backup-a");
        let b = temp_path("backup-b");
        assert_ne!(migration_backup_path(&a), migration_backup_path(&b));
    }

    #[test]
    fn migrasi_v1_ke_v2_membuat_cadangan_sekali() {
        let path = temp_path("migrate");
        legacy_v1(&path);

        let conn = open(&path).unwrap();
        let version: u32 = conn
            .pragma_query_value(None, "user_version", |row| row.get(0))
            .unwrap();
        assert_eq!(version, SCHEMA_VERSION);
        let kept: i64 = conn
            .query_row(
                "SELECT COUNT(*) FROM records WHERE id = 'old-1'",
                [],
                |row| row.get(0),
            )
            .unwrap();
        assert_eq!(kept, 1);
        drop(conn);

        let backup = migration_backup_path(&path);
        assert!(backup.exists());
        let backup_conn = Connection::open(&backup).unwrap();
        let old: u32 = backup_conn
            .pragma_query_value(None, "user_version", |row| row.get(0))
            .unwrap();
        assert_eq!(old, 1);
        let backup_kept: i64 = backup_conn
            .query_row(
                "SELECT COUNT(*) FROM records WHERE id = 'old-1'",
                [],
                |row| row.get(0),
            )
            .unwrap();
        assert_eq!(backup_kept, 1);
        drop(backup_conn);

        let first = std::fs::read(&backup).unwrap();
        drop(open(&path).unwrap());
        assert_eq!(std::fs::read(&backup).unwrap(), first);
        cleanup(&path);
    }

    #[test]
    fn versi_lebih_baru_ditolak() {
        let path = temp_path("too-new");
        let conn = Connection::open(&path).unwrap();
        conn.pragma_update(None, "user_version", SCHEMA_VERSION + 1)
            .unwrap();
        drop(conn);
        assert_eq!(open(&path).err(), Some(StorageError::SchemaTooNew));
        cleanup(&path);
    }
}
