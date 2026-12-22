//! Perangkat orang tua yang diundang ke dashboard ini dan pencabutannya.
//!
//! Grant dibuat oleh kanal undangan orang tua. Sampai kanal itu tersambung,
//! daftar ini hanya bisa diisi lewat uji; perintah baca dan cabut sudah final.

use serde::{Deserialize, Serialize};
use std::fs;
use std::path::{Path, PathBuf};

pub const GRANTS_FILE: &str = "parent-grants.json";
pub const OWNER_KEY_FILE: &str = "owner-signing-key.json";
pub const SESSION_FILE: &str = "parent-session.json";

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ParentGrant {
    pub child_id: String,
    pub parent_id: String,
    pub parent_name: String,
    /// Kunci publik Ed25519 perangkat orang tua, hex.
    #[serde(default)]
    pub parent_public_key: String,
    pub role: opg_core::roles::Role,
    pub created_at_ms: u64,
    #[serde(default)]
    pub revoked_at_ms: Option<u64>,
}

#[derive(Default, Serialize, Deserialize)]
struct GrantsFile {
    #[serde(default)]
    grants: Vec<ParentGrant>,
}

pub struct ParentGrants {
    file: PathBuf,
    grants: Vec<ParentGrant>,
}

impl ParentGrants {
    pub fn load(dir: &Path) -> Self {
        let file = dir.join(GRANTS_FILE);
        let grants = fs::read_to_string(&file)
            .ok()
            .and_then(|text| serde_json::from_str::<GrantsFile>(&text).ok())
            .unwrap_or_default()
            .grants;
        Self { file, grants }
    }

    pub fn list(&self) -> Vec<ParentGrant> {
        self.grants.clone()
    }

    pub fn add(&mut self, grant: ParentGrant) -> Result<(), String> {
        if self
            .grants
            .iter()
            .any(|g| g.parent_id == grant.parent_id && g.child_id == grant.child_id)
        {
            return Err("Perangkat orang tua itu sudah terdaftar.".into());
        }
        self.grants.push(grant);
        self.save()
    }

    /// Tandatangani pencabutan untuk satu grant lalu cabut.
    /// Pesan mengikuti kontrak: child_id, kunci publik orang tua, waktu, nonce.
    pub fn revoke_signed(
        &mut self,
        owner: &OwnerKey,
        parent_id: &str,
        child_id: &str,
        at_ms: u64,
    ) -> Result<ParentGrant, String> {
        let grant = self
            .grants
            .iter()
            .find(|g| g.parent_id == parent_id && g.child_id == child_id)
            .ok_or("Perangkat orang tua tidak ditemukan.")?;
        let child = unhex(child_id).ok_or("child_id tidak valid.")?;
        let public = unhex(&grant.parent_public_key)
            .ok_or("Kunci publik perangkat orang tua tidak tersedia.")?;
        let revocation = opg_core::ParentRevocation {
            child_id: child,
            parent_public_key: public,
            revoked_at_ms: at_ms,
            nonce: opg_core::revocation_nonce(),
        };
        let signature = owner.sign(revocation.message())?;
        revocation
            .verify(&owner.public, &signature)
            .map_err(|e| e.to_string())?;
        self.revoke(parent_id, child_id, at_ms)
    }

    /// Cabut satu grant. Grant lain tidak berubah.
    pub fn revoke(
        &mut self,
        parent_id: &str,
        child_id: &str,
        at_ms: u64,
    ) -> Result<ParentGrant, String> {
        let grant = self
            .grants
            .iter_mut()
            .find(|g| g.parent_id == parent_id && g.child_id == child_id)
            .ok_or("Perangkat orang tua tidak ditemukan.")?;
        if grant.revoked_at_ms.is_some() {
            return Err("Perangkat orang tua itu sudah dicabut.".into());
        }
        grant.revoked_at_ms = Some(at_ms);
        let revoked = grant.clone();
        self.save()?;
        Ok(revoked)
    }

    fn save(&self) -> Result<(), String> {
        let text = serde_json::to_string_pretty(&GrantsFile {
            grants: self.grants.clone(),
        })
        .map_err(|e| e.to_string())?;
        crate::persist::write_atomic(&self.file, text.as_bytes()).map_err(|e| e.to_string())
    }
}

/// Kunci tanda tangan pemilik dashboard. Disimpan lokal, tidak pernah dikirim.
pub struct OwnerKey {
    pub public: Vec<u8>,
    secret: Vec<u8>,
}

#[derive(Serialize, Deserialize)]
struct StoredKey {
    public: String,
    secret: String,
}

impl OwnerKey {
    pub fn load_or_create(dir: &Path) -> Result<Self, String> {
        let file = dir.join(OWNER_KEY_FILE);
        if let Some(key) = read_key(&file) {
            return Ok(key);
        }
        let pair = opg_core::generate_signing_keypair();
        let stored = StoredKey {
            public: hex(&pair.public),
            secret: hex(&pair.secret),
        };
        crate::persist::write_atomic(
            &file,
            serde_json::to_string(&stored)
                .map_err(|e| e.to_string())?
                .as_bytes(),
        )
        .map_err(|e| e.to_string())?;
        Ok(Self {
            public: pair.public,
            secret: pair.secret,
        })
    }

    pub fn public_hex(&self) -> String {
        hex(&self.public)
    }

    /// Tanda tangani isi pencabutan dengan kunci pemilik.
    pub fn sign(&self, message: Vec<u8>) -> Result<Vec<u8>, String> {
        opg_core::sign_message(self.secret.clone(), message).map_err(|e| e.to_string())
    }
}

fn read_key(file: &Path) -> Option<OwnerKey> {
    let text = fs::read_to_string(file).ok()?;
    let stored: StoredKey = serde_json::from_str(&text).ok()?;
    Some(OwnerKey {
        public: unhex(&stored.public)?,
        secret: unhex(&stored.secret)?,
    })
}

/// Sesi dashboard orang tua kedua setelah pairing dengan dashboard pemilik.
#[derive(Default, Clone, Serialize, Deserialize)]
pub struct ParentSession {
    #[serde(default)]
    pub host: String,
    #[serde(default)]
    pub port: u16,
    #[serde(default)]
    pub token: String,
    #[serde(default)]
    pub cert_pin: String,
}

pub struct ParentSessions {
    file: PathBuf,
    pub current: ParentSession,
}

impl ParentSessions {
    pub fn load(dir: &Path) -> Self {
        let file = dir.join(SESSION_FILE);
        let current = fs::read_to_string(&file)
            .ok()
            .and_then(|text| serde_json::from_str(&text).ok())
            .unwrap_or_default();
        Self { file, current }
    }

    pub fn save(&self) -> Result<(), String> {
        let text = serde_json::to_string_pretty(&self.current).map_err(|e| e.to_string())?;
        crate::persist::write_atomic(&self.file, text.as_bytes()).map_err(|e| e.to_string())
    }
}

fn hex(bytes: &[u8]) -> String {
    bytes.iter().map(|b| format!("{b:02x}")).collect()
}

fn unhex(text: &str) -> Option<Vec<u8>> {
    if !text.len().is_multiple_of(2) {
        return None;
    }
    (0..text.len())
        .step_by(2)
        .map(|i| u8::from_str_radix(&text[i..i + 2], 16).ok())
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    fn temp_dir(name: &str) -> PathBuf {
        let dir = std::env::temp_dir().join(format!("opg-parent-{name}-{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        dir
    }

    fn grant(parent: &str) -> ParentGrant {
        ParentGrant {
            child_id: "anak-1".into(),
            parent_id: parent.into(),
            parent_name: "hp".into(),
            parent_public_key: "00".repeat(32),
            role: opg_core::roles::Role::Viewer,
            created_at_ms: 1,
            revoked_at_ms: None,
        }
    }

    #[test]
    fn pencabutan_hanya_menyentuh_grant_yang_diminta() {
        let dir = temp_dir("parent-grants");
        let mut store = ParentGrants::load(&dir);
        store.add(grant("ibu")).unwrap();
        store.add(grant("ayah")).unwrap();
        let revoked = store.revoke("ibu", "anak-1", 99).unwrap();
        assert_eq!(revoked.revoked_at_ms, Some(99));
        assert_eq!(store.list()[1].revoked_at_ms, None);
        assert!(store.revoke("ibu", "anak-1", 100).is_err());

        let reloaded = ParentGrants::load(&dir);
        assert_eq!(reloaded.list()[0].revoked_at_ms, Some(99));
        assert_eq!(reloaded.list()[1].revoked_at_ms, None);
    }

    #[test]
    fn pencabutan_bertanda_tangan_pemilik() {
        let dir = temp_dir("parent-signed");
        let owner = OwnerKey::load_or_create(&dir).unwrap();
        let mut store = ParentGrants::load(&dir);
        let mut entry = grant("ibu");
        entry.child_id = "ab".repeat(32);
        store.add(entry).unwrap();
        let revoked = store
            .revoke_signed(&owner, "ibu", &"ab".repeat(32), 77)
            .unwrap();
        assert_eq!(revoked.revoked_at_ms, Some(77));
        assert!(
            store
                .revoke_signed(&owner, "ibu", &"ab".repeat(32), 78)
                .is_err()
        );
    }

    #[test]
    fn kunci_pemilik_tetap_dan_bisa_menandatangani() {
        let dir = temp_dir("owner-key");
        let first = OwnerKey::load_or_create(&dir).unwrap();
        let second = OwnerKey::load_or_create(&dir).unwrap();
        assert_eq!(first.public, second.public);
        let message = b"pesan".to_vec();
        let signature = first.sign(message.clone()).unwrap();
        assert!(opg_core::verify_signature(first.public.clone(), message, signature).is_ok());
    }
}
