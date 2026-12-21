//! Typed pairing records: perangkat orang tua, grant, dan tiket.
//!
//! Bentuk kanonik dari `specs/016-pairing-qr-multiparent/data-model.md`.
//! Modul ini murni: konversi ke [`RecordInput`] dan validasi. Penyimpanan
//! memakai [`Storage`](super::Storage).

use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

use super::records::{Record, RecordInput, RecordKind, StorageError};
use crate::roles::Role;

/// Batas id record yang sama dengan [`RecordInput::validate`].
pub const MAX_ID_LEN: usize = 128;
/// Batas nama perangkat dari data model.
pub const MAX_NAME_LEN: usize = 64;
/// Batas material kunci atau tanda tangan yang disimpan sebagai teks.
pub const MAX_KEY_LEN: usize = 512;

fn valid_id(value: &str) -> bool {
    !value.is_empty() && value.len() <= MAX_ID_LEN && !value.chars().any(|c| c.is_control())
}

fn valid_name(value: &str) -> bool {
    let len = value.chars().count();
    (1..=MAX_NAME_LEN).contains(&len) && !value.chars().any(|c| c.is_control())
}

fn valid_material(value: &str) -> bool {
    !value.is_empty() && value.len() <= MAX_KEY_LEN && !value.chars().any(|c| c.is_control())
}

fn payload<T: Serialize>(value: &T) -> Result<String, StorageError> {
    serde_json::to_string(value).map_err(|_| StorageError::InvalidRecord)
}

fn parse<T: for<'de> Deserialize<'de>>(
    record: &Record,
    kind: RecordKind,
) -> Result<T, StorageError> {
    if record.kind != kind {
        return Err(StorageError::InvalidRecord);
    }
    serde_json::from_str(&record.payload_json).map_err(|_| StorageError::InvalidRecord)
}

/// Satu perangkat orang tua pada satu anak.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ParentDeviceRecord {
    pub parent_id: String,
    pub name: String,
    pub public_key: String,
    pub created_at_ms: u64,
    pub revoked_at_ms: Option<u64>,
}

impl ParentDeviceRecord {
    pub const KIND: RecordKind = RecordKind::ParentDevice;

    pub fn validate(&self) -> Result<(), StorageError> {
        if !valid_id(&self.parent_id)
            || !valid_name(&self.name)
            || !valid_material(&self.public_key)
            || self.revoked_at_ms.is_some_and(|at| at < self.created_at_ms)
        {
            return Err(StorageError::InvalidRecord);
        }
        Ok(())
    }

    pub fn to_input(&self) -> Result<RecordInput, StorageError> {
        self.validate()?;
        Ok(RecordInput {
            id: self.parent_id.clone(),
            kind: Self::KIND,
            device_id: self.parent_id.clone(),
            occurred_at_ms: self.created_at_ms,
            payload_json: payload(self)?,
        })
    }

    pub fn from_record(record: &Record) -> Result<Self, StorageError> {
        let value: Self = parse(record, Self::KIND)?;
        value.validate()?;
        Ok(value)
    }
}

/// Peran satu perangkat orang tua pada satu anak.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct ParentGrantRecord {
    pub child_id: String,
    pub parent_id: String,
    pub role: Role,
    pub issued_at_ms: u64,
    pub expires_at_ms: u64,
    pub activated_at_ms: Option<u64>,
    pub revoked_at_ms: Option<u64>,
    pub owner_signature: String,
}

impl ParentGrantRecord {
    pub const KIND: RecordKind = RecordKind::ParentGrant;

    /// Id record pendek dan stabil: hash dari pasangan dan waktu terbit.
    pub fn record_id(&self) -> String {
        let mut hasher = Sha256::new();
        hasher.update(self.child_id.as_bytes());
        hasher.update(b"\n");
        hasher.update(self.parent_id.as_bytes());
        hasher.update(b"\n");
        hasher.update(self.issued_at_ms.to_be_bytes());
        let digest = hasher.finalize();
        format!("grant:{}", hex32(&digest[..16]))
    }

    pub fn validate(&self) -> Result<(), StorageError> {
        if !valid_id(&self.child_id)
            || !valid_id(&self.parent_id)
            || !valid_material(&self.owner_signature)
            || self.expires_at_ms <= self.issued_at_ms
            || self
                .activated_at_ms
                .is_some_and(|at| at < self.issued_at_ms || at > self.expires_at_ms)
            || self.revoked_at_ms.is_some_and(|at| at < self.issued_at_ms)
        {
            return Err(StorageError::InvalidRecord);
        }
        Ok(())
    }

    pub fn to_input(&self) -> Result<RecordInput, StorageError> {
        self.validate()?;
        Ok(RecordInput {
            id: self.record_id(),
            kind: Self::KIND,
            device_id: self.child_id.clone(),
            occurred_at_ms: self.issued_at_ms,
            payload_json: payload(self)?,
        })
    }

    pub fn from_record(record: &Record) -> Result<Self, StorageError> {
        let value: Self = parse(record, Self::KIND)?;
        value.validate()?;
        Ok(value)
    }
}

/// Tujuan tiket pairing.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum TicketPurpose {
    ChildPair,
    ParentInvite,
}

/// Tiket pairing sekali pakai.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct PairingTicketRecord {
    pub ticket_id: String,
    pub purpose: TicketPurpose,
    pub code_hash: String,
    pub created_at_ms: u64,
    pub expires_at_ms: u64,
    pub consumed_by: Option<String>,
    pub child_id: Option<String>,
    pub parent_id: Option<String>,
}

impl PairingTicketRecord {
    pub const KIND: RecordKind = RecordKind::Pairing;

    pub fn validate(&self) -> Result<(), StorageError> {
        if !valid_id(&self.ticket_id)
            || !valid_material(&self.code_hash)
            || self.expires_at_ms <= self.created_at_ms
            || self.consumed_by.as_deref().is_some_and(|id| !valid_id(id))
            || self.child_id.as_deref().is_some_and(|id| !valid_id(id))
            || self.parent_id.as_deref().is_some_and(|id| !valid_id(id))
        {
            return Err(StorageError::InvalidRecord);
        }
        if self.purpose == TicketPurpose::ParentInvite
            && (self.child_id.is_none() || self.parent_id.is_none())
        {
            return Err(StorageError::InvalidRecord);
        }
        Ok(())
    }

    pub fn to_input(&self) -> Result<RecordInput, StorageError> {
        self.validate()?;
        Ok(RecordInput {
            id: self.ticket_id.clone(),
            kind: Self::KIND,
            device_id: self
                .child_id
                .clone()
                .unwrap_or_else(|| "pairing".to_string()),
            occurred_at_ms: self.created_at_ms,
            payload_json: payload(self)?,
        })
    }

    pub fn from_record(record: &Record) -> Result<Self, StorageError> {
        let value: Self = parse(record, Self::KIND)?;
        value.validate()?;
        Ok(value)
    }
}

fn hex32(bytes: &[u8]) -> String {
    let mut out = String::with_capacity(bytes.len() * 2);
    for b in bytes {
        out.push_str(&format!("{b:02x}"));
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    fn parent() -> ParentDeviceRecord {
        ParentDeviceRecord {
            parent_id: "p".repeat(64),
            name: "Dashboard Ibu".into(),
            public_key: "a2V5".into(),
            created_at_ms: 1_000,
            revoked_at_ms: None,
        }
    }

    fn grant() -> ParentGrantRecord {
        ParentGrantRecord {
            child_id: "c".repeat(64),
            parent_id: "p".repeat(64),
            role: Role::Admin,
            issued_at_ms: 1_000,
            expires_at_ms: 2_000,
            activated_at_ms: Some(1_100),
            revoked_at_ms: None,
            owner_signature: "c2ln".into(),
        }
    }

    fn ticket() -> PairingTicketRecord {
        PairingTicketRecord {
            ticket_id: "t-1".into(),
            purpose: TicketPurpose::ParentInvite,
            code_hash: "aGFzaA".into(),
            created_at_ms: 1_000,
            expires_at_ms: 2_000,
            consumed_by: None,
            child_id: Some("c".repeat(64)),
            parent_id: Some("p".repeat(64)),
        }
    }

    fn record(input: RecordInput) -> Record {
        Record {
            id: input.id,
            kind: input.kind,
            device_id: input.device_id,
            occurred_at_ms: input.occurred_at_ms,
            payload_json: input.payload_json,
        }
    }

    #[test]
    fn perangkat_orang_tua_bolak_balik() {
        let value = parent();
        let input = value.to_input().unwrap();
        assert_eq!(input.kind, RecordKind::ParentDevice);
        assert_eq!(ParentDeviceRecord::from_record(&record(input)), Ok(value));
    }

    #[test]
    fn grant_bolak_balik_dan_id_stabil() {
        let value = grant();
        let input = value.to_input().unwrap();
        assert_eq!(input.kind, RecordKind::ParentGrant);
        assert_eq!(input.id, value.record_id());
        assert!(input.id.len() <= MAX_ID_LEN);
        assert_eq!(ParentGrantRecord::from_record(&record(input)), Ok(value));
    }

    #[test]
    fn tiket_bolak_balik() {
        let value = ticket();
        let input = value.to_input().unwrap();
        assert_eq!(input.kind, RecordKind::Pairing);
        assert_eq!(PairingTicketRecord::from_record(&record(input)), Ok(value));
    }

    #[test]
    fn jenis_record_harus_cocok() {
        let input = parent().to_input().unwrap();
        assert_eq!(
            ParentGrantRecord::from_record(&record(input)),
            Err(StorageError::InvalidRecord)
        );
    }

    #[test]
    fn waktu_tidak_valid_ditolak() {
        let mut g = grant();
        g.expires_at_ms = g.issued_at_ms;
        assert_eq!(g.validate(), Err(StorageError::InvalidRecord));
        g = grant();
        g.activated_at_ms = Some(g.expires_at_ms + 1);
        assert_eq!(g.validate(), Err(StorageError::InvalidRecord));
        let mut t = ticket();
        t.expires_at_ms = t.created_at_ms;
        assert_eq!(t.validate(), Err(StorageError::InvalidRecord));
    }

    #[test]
    fn nama_dan_id_dibatasi() {
        let mut p = parent();
        p.name = "n".repeat(MAX_NAME_LEN + 1);
        assert_eq!(p.validate(), Err(StorageError::InvalidRecord));
        p = parent();
        p.parent_id = "x".repeat(MAX_ID_LEN + 1);
        assert_eq!(p.validate(), Err(StorageError::InvalidRecord));
    }

    #[test]
    fn undangan_orang_tua_wajib_menyebut_anak_dan_orang_tua() {
        let mut t = ticket();
        t.child_id = None;
        assert_eq!(t.validate(), Err(StorageError::InvalidRecord));
        t = ticket();
        t.purpose = TicketPurpose::ChildPair;
        t.parent_id = None;
        assert_eq!(t.validate(), Ok(()));
    }
}
