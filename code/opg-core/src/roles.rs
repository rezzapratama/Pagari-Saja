//! Peran perangkat orang tua per anak: `owner`, `admin`, `viewer`.
//!
//! Murni: matriks izin tanpa I/O. Penegakan di lapisan perintah memakai modul ini.

use argon2::password_hash::{phc::PasswordHash, PasswordHasher, PasswordVerifier};
use argon2::Argon2;
use serde::{Deserialize, Serialize};
use thiserror::Error;

/// Peran satu perangkat orang tua pada satu perangkat anak.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum Role {
    Owner,
    Admin,
    Viewer,
}

/// Aksi yang dilindungi peran.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Action {
    /// Melihat data dan kebijakan anak.
    View,
    /// Mengubah daftar blokir atau batas waktu.
    UpdatePolicy,
    /// Memasangkan atau mencabut perangkat.
    ManagePairing,
    /// Mengubah peran perangkat orang tua lain.
    ChangeRole,
    /// Mengubah kredensial perangkat orang tua lain.
    ManageCredentials,
    /// Menukar kode pemulihan. Kode itu sendiri adalah kredensialnya, jadi
    /// semua peran boleh mencoba; penukaran yang berhasil mengangkat pemilik.
    RecoverAccess,
    /// Menukar kode pemulihan dan mengangkat pemilik.
    ExchangeRecovery,
}

impl Role {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Owner => "owner",
            Self::Admin => "admin",
            Self::Viewer => "viewer",
        }
    }

    pub fn parse(value: &str) -> Option<Self> {
        match value {
            "owner" => Some(Self::Owner),
            "admin" => Some(Self::Admin),
            "viewer" => Some(Self::Viewer),
            _ => None,
        }
    }
}

/// Izin dasar peran, tanpa melihat perangkat sasaran.
pub fn allowed(role: Role, action: Action) -> bool {
    match role {
        Role::Owner => true,
        Role::Admin => matches!(
            action,
            Action::View
                | Action::UpdatePolicy
                | Action::ManagePairing
                | Action::ChangeRole
                | Action::RecoverAccess
        ),
        Role::Viewer => matches!(action, Action::View | Action::RecoverAccess),
    }
}

/// Izin peran terhadap perangkat sasaran.
///
/// Hanya pemilik yang boleh menyentuh perangkat pemilik lain, mengubah
/// kredensial orang tua lain, atau memulihkan kepemilikan.
pub fn allowed_on(actor: Role, target: Role, action: Action) -> bool {
    if !allowed(actor, action) {
        return false;
    }
    match action {
        Action::ChangeRole | Action::ManagePairing => actor == Role::Owner || target != Role::Owner,
        Action::ManageCredentials | Action::ExchangeRecovery => actor == Role::Owner,
        Action::View | Action::UpdatePolicy | Action::RecoverAccess => true,
    }
}

/// Panjang minimum passphrase perangkat orang tua.
pub const MIN_PASSPHRASE_CHARS: usize = 6;
/// Percobaan salah gratis sebelum kunci pertama.
const FREE_ATTEMPTS: u32 = 5;
const FIRST_LOCKOUT_SECS: u64 = 30;
const MAX_LOCKOUT_SECS: u64 = 3600;

#[derive(Debug, Error, PartialEq, Eq)]
pub enum CredentialError {
    #[error("id perangkat orang tua tidak valid")]
    BadParentId,
    #[error("passphrase minimal {MIN_PASSPHRASE_CHARS} karakter")]
    WeakPassphrase,
    #[error("terkunci: coba lagi dalam {retry_after_secs} detik")]
    Locked { retry_after_secs: u64 },
    #[error("passphrase salah")]
    WrongPassphrase,
}

/// Kunci berlipat ganda: 30 detik, 60, 120, ... maksimum 1 jam.
fn lockout_secs(failed_attempts: u32) -> u64 {
    let doublings = failed_attempts.saturating_sub(FREE_ATTEMPTS).min(16);
    (FIRST_LOCKOUT_SECS << doublings).min(MAX_LOCKOUT_SECS)
}

/// Kredensial satu perangkat orang tua. Hash tidak pernah meninggalkan perangkat.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ParentCredential {
    parent_id: String,
    hash: String,
    failed_attempts: u32,
    locked_until_ms: u64,
}

/// Bentuk yang boleh dikirim ke perangkat lain: tanpa hash dan tanpa status kunci.
#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
pub struct SharedParentCredential {
    pub parent_id: String,
}

impl ParentCredential {
    /// Buat kredensial pertama untuk satu perangkat orang tua.
    pub fn provision(parent_id: &str, passphrase: &str) -> Result<Self, CredentialError> {
        if parent_id.is_empty() || parent_id.chars().any(|c| c.is_control()) {
            return Err(CredentialError::BadParentId);
        }
        if passphrase.chars().count() < MIN_PASSPHRASE_CHARS {
            return Err(CredentialError::WeakPassphrase);
        }
        let hash = Argon2::default()
            .hash_password(passphrase.as_bytes())
            .map_err(|_| CredentialError::WeakPassphrase)?
            .to_string();
        Ok(Self {
            parent_id: parent_id.to_string(),
            hash,
            failed_attempts: 0,
            locked_until_ms: 0,
        })
    }

    pub fn parent_id(&self) -> &str {
        &self.parent_id
    }

    /// Hash tersimpan lokal. Jangan kirim ke perangkat lain.
    pub fn stored_hash(&self) -> &str {
        &self.hash
    }

    pub fn retry_after_secs(&self, now_ms: u64) -> u64 {
        self.locked_until_ms.saturating_sub(now_ms) / 1000
    }

    /// Cocokkan passphrase. Selama terkunci, passphrase tidak diperiksa.
    pub fn verify(&mut self, passphrase: &str, now_ms: u64) -> Result<(), CredentialError> {
        if now_ms < self.locked_until_ms {
            return Err(CredentialError::Locked {
                retry_after_secs: self.retry_after_secs(now_ms),
            });
        }
        let parsed = PasswordHash::new(&self.hash).map_err(|_| CredentialError::WrongPassphrase)?;
        if Argon2::default()
            .verify_password(passphrase.as_bytes(), &parsed)
            .is_ok()
        {
            self.failed_attempts = 0;
            self.locked_until_ms = 0;
            return Ok(());
        }
        self.failed_attempts += 1;
        if self.failed_attempts >= FREE_ATTEMPTS {
            self.locked_until_ms = now_ms + lockout_secs(self.failed_attempts) * 1000;
        }
        Err(CredentialError::WrongPassphrase)
    }

    /// Data yang aman dibagikan ke anak atau orang tua lain.
    pub fn shared_view(&self) -> SharedParentCredential {
        SharedParentCredential {
            parent_id: self.parent_id.clone(),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn penonton_hanya_melihat() {
        for action in [
            Action::View,
            Action::UpdatePolicy,
            Action::ManagePairing,
            Action::ChangeRole,
            Action::ManageCredentials,
            Action::ExchangeRecovery,
            Action::RecoverAccess,
        ] {
            // Kode pemulihan adalah kredensial: penonton boleh mencobanya.
            let may_use = matches!(action, Action::View | Action::RecoverAccess);
            assert_eq!(allowed(Role::Viewer, action), may_use);
            assert_eq!(allowed_on(Role::Viewer, Role::Owner, action), may_use);
        }
    }

    #[test]
    fn admin_tidak_menyentuh_pemilik() {
        assert!(allowed(Role::Admin, Action::UpdatePolicy));
        assert!(allowed_on(Role::Admin, Role::Admin, Action::ChangeRole));
        assert!(!allowed_on(Role::Admin, Role::Owner, Action::ChangeRole));
        assert!(!allowed_on(
            Role::Admin,
            Role::Viewer,
            Action::ManageCredentials
        ));
        assert!(!allowed(Role::Admin, Action::ExchangeRecovery));
    }

    #[test]
    fn pemilik_boleh_semua() {
        for target in [Role::Owner, Role::Admin, Role::Viewer] {
            for action in [
                Action::View,
                Action::UpdatePolicy,
                Action::ManagePairing,
                Action::ChangeRole,
                Action::ManageCredentials,
                Action::ExchangeRecovery,
            ] {
                assert!(allowed_on(Role::Owner, target, action));
            }
        }
    }

    #[test]
    fn parse_dan_format_konsisten() {
        for role in [Role::Owner, Role::Admin, Role::Viewer] {
            assert_eq!(Role::parse(role.as_str()), Some(role));
        }
        assert_eq!(Role::parse("superuser"), None);
    }

    #[test]
    fn kredensial_terpisah_per_orang_tua() {
        let mut a = ParentCredential::provision("parent-a", "rahasia-1").unwrap();
        let mut b = ParentCredential::provision("parent-b", "rahasia-2").unwrap();
        // Salt acak: hash berbeda walau passphrase sama.
        let c = ParentCredential::provision("parent-c", "rahasia-1").unwrap();
        assert_ne!(a.stored_hash(), c.stored_hash());
        assert!(a.verify("rahasia-1", 0).is_ok());
        assert_eq!(
            a.verify("rahasia-2", 0),
            Err(CredentialError::WrongPassphrase)
        );
        assert!(b.verify("rahasia-2", 0).is_ok());
    }

    #[test]
    fn hash_tidak_dikirim_ke_anak_atau_orang_tua_lain() {
        let credential = ParentCredential::provision("parent-a", "rahasia-1").unwrap();
        let json = serde_json::to_string(&credential.shared_view()).unwrap();
        assert!(json.contains("parent-a"));
        assert!(!json.contains(credential.stored_hash()));
        assert!(!json.contains("rahasia-1"));
    }

    #[test]
    fn kunci_berlipat_ganda_dan_maksimum() {
        let mut credential = ParentCredential::provision("parent-a", "rahasia-1").unwrap();
        for _ in 0..5 {
            assert_eq!(
                credential.verify("salah", 0),
                Err(CredentialError::WrongPassphrase)
            );
        }
        assert_eq!(credential.retry_after_secs(0), 30);
        assert_eq!(
            credential.verify("rahasia-1", 0),
            Err(CredentialError::Locked {
                retry_after_secs: 30
            })
        );
        // Lewat masa kunci: percobaan salah berikutnya menggandakan.
        credential.verify("salah", 30_000).unwrap_err();
        assert_eq!(credential.retry_after_secs(30_000), 60);
        credential.verify("salah", 90_000).unwrap_err();
        assert_eq!(credential.retry_after_secs(90_000), 120);
        // Batas atas 1 jam.
        credential.failed_attempts = 30;
        credential.locked_until_ms = 0;
        credential.verify("salah", 0).unwrap_err();
        assert_eq!(credential.retry_after_secs(0), MAX_LOCKOUT_SECS);
    }

    #[test]
    fn passphrase_benar_setelah_kunci_berakhir() {
        let mut credential = ParentCredential::provision("parent-a", "rahasia-1").unwrap();
        let now = 5_000;
        for _ in 0..5 {
            let _ = credential.verify("salah", now);
        }
        assert!(credential.verify("rahasia-1", now).is_err());
        assert!(credential.verify("rahasia-1", now + 30_000).is_ok());
        assert_eq!(credential.retry_after_secs(now + 30_000), 0);
    }

    #[test]
    fn passphrase_lemah_ditolak() {
        assert_eq!(
            ParentCredential::provision("parent-a", "lima5").map(|_| ()),
            Err(CredentialError::WeakPassphrase)
        );
        assert_eq!(
            ParentCredential::provision("", "rahasia-1").map(|_| ()),
            Err(CredentialError::BadParentId)
        );
    }
}
