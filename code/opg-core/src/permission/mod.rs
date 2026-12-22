//! Kesehatan izin anak.
//!
//! Shim platform hanya membaca status izin sistem operasi. Katalog, tingkat
//! inti, ringkasan, validasi payload, dan jendela peringatan diputuskan di sini.

pub mod alert;
pub mod catalog;
pub mod summary;

use serde::{Deserialize, Serialize};

/// Versi payload kesehatan izin.
pub const SCHEMA_VERSION: u32 = 1;
/// Batas payload satu snapshot.
pub const MAX_SNAPSHOT_BYTES: usize = 64 * 1024;
/// Batas jumlah kemampuan dalam satu snapshot.
pub const MAX_STATES: usize = 8;
/// Batas panjang id perangkat anak.
pub const MAX_CHILD_ID: usize = 128;
/// Batas panjang versi aplikasi.
pub const MAX_APP_VERSION: usize = 64;
/// Batas panjang detail status.
pub const MAX_DETAIL: usize = 32;

/// Tingkat sebuah kemampuan.
#[derive(Serialize, Deserialize, Clone, Copy, Debug, PartialEq, Eq, uniffi::Enum)]
#[serde(rename_all = "snake_case")]
pub enum CapabilityTier {
    Core,
    Optional,
}

/// Status nyata satu kemampuan.
#[derive(Serialize, Deserialize, Clone, Copy, Debug, PartialEq, Eq, uniffi::Enum)]
#[serde(rename_all = "snake_case")]
pub enum PermissionStatus {
    Active,
    Inactive,
    Unsupported,
}

impl PermissionStatus {
    pub fn as_str(self) -> &'static str {
        match self {
            Self::Active => "active",
            Self::Inactive => "inactive",
            Self::Unsupported => "unsupported",
        }
    }
}

/// Ringkasan kesehatan semua kemampuan.
#[derive(Serialize, Deserialize, Clone, Copy, Debug, PartialEq, Eq, uniffi::Enum)]
#[serde(rename_all = "snake_case")]
pub enum HealthOverall {
    Complete,
    Partial,
    None,
}

/// Satu kemampuan perlindungan.
#[derive(Serialize, Deserialize, Clone, Debug, PartialEq, Eq, uniffi::Record)]
pub struct Capability {
    pub id: String,
    pub tier: CapabilityTier,
    pub requires: Vec<String>,
}

/// Status satu kemampuan pada satu waktu.
#[derive(Serialize, Deserialize, Clone, Debug, PartialEq, Eq, uniffi::Record)]
pub struct PermissionState {
    pub capability_id: String,
    pub status: PermissionStatus,
    pub checked_at_ms: u64,
    pub detail: Option<String>,
}

/// Ringkasan yang dikirim ke perangkat orang tua.
#[derive(Serialize, Deserialize, Clone, Debug, PartialEq, Eq, uniffi::Record)]
pub struct HealthSnapshot {
    pub schema_version: u32,
    pub child_id: String,
    pub overall: HealthOverall,
    pub states: Vec<PermissionState>,
    pub app_version: String,
    pub generated_at_ms: u64,
}

/// Galat kontrak kesehatan izin.
#[derive(Debug, thiserror::Error, uniffi::Error, PartialEq, Eq)]
pub enum PermissionError {
    #[error("kemampuan tidak dikenal")]
    UnknownCapability,
    #[error("kemampuan ganda")]
    DuplicateCapability,
    #[error("snapshot tidak valid")]
    InvalidSnapshot,
}

fn valid_detail(detail: &str) -> bool {
    !detail.is_empty()
        && detail.len() <= MAX_DETAIL
        && detail
            .bytes()
            .all(|b| b.is_ascii_lowercase() || b.is_ascii_digit() || b == b'_')
}

/// Periksa bentuk snapshot.
pub fn validate_snapshot(snapshot: &HealthSnapshot) -> Result<(), PermissionError> {
    if snapshot.schema_version != SCHEMA_VERSION
        || snapshot.child_id.is_empty()
        || snapshot.child_id.len() > MAX_CHILD_ID
        || snapshot.app_version.len() > MAX_APP_VERSION
        || snapshot.states.len() > MAX_STATES
    {
        return Err(PermissionError::InvalidSnapshot);
    }
    let mut seen = std::collections::HashSet::new();
    for state in &snapshot.states {
        if catalog::capability(state.capability_id.clone()).is_none() {
            return Err(PermissionError::UnknownCapability);
        }
        if !seen.insert(state.capability_id.as_str()) {
            return Err(PermissionError::DuplicateCapability);
        }
        if let Some(detail) = &state.detail {
            if !valid_detail(detail) {
                return Err(PermissionError::InvalidSnapshot);
            }
        }
    }
    if summary::overall_of(&snapshot.states) != snapshot.overall {
        return Err(PermissionError::InvalidSnapshot);
    }
    Ok(())
}

/// Ubah snapshot menjadi JSON payload yang tervalidasi.
#[uniffi::export]
pub fn snapshot_json(snapshot: HealthSnapshot) -> Result<String, PermissionError> {
    validate_snapshot(&snapshot)?;
    let json = serde_json::to_string(&snapshot).map_err(|_| PermissionError::InvalidSnapshot)?;
    if json.len() > MAX_SNAPSHOT_BYTES {
        return Err(PermissionError::InvalidSnapshot);
    }
    Ok(json)
}

/// Baca dan validasi JSON payload.
#[uniffi::export]
pub fn parse_snapshot(json: String) -> Result<HealthSnapshot, PermissionError> {
    if json.len() > MAX_SNAPSHOT_BYTES {
        return Err(PermissionError::InvalidSnapshot);
    }
    let snapshot: HealthSnapshot =
        serde_json::from_str(&json).map_err(|_| PermissionError::InvalidSnapshot)?;
    validate_snapshot(&snapshot)?;
    Ok(snapshot)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn state(id: &str, status: PermissionStatus) -> PermissionState {
        PermissionState {
            capability_id: id.to_string(),
            status,
            checked_at_ms: 1,
            detail: None,
        }
    }

    fn snapshot(overall: HealthOverall, states: Vec<PermissionState>) -> HealthSnapshot {
        HealthSnapshot {
            schema_version: SCHEMA_VERSION,
            child_id: "child-1".to_string(),
            overall,
            states,
            app_version: "1.0".to_string(),
            generated_at_ms: 1,
        }
    }

    #[test]
    fn valid_snapshot_round_trips() {
        let s = snapshot(
            HealthOverall::Complete,
            vec![
                state("accessibility", PermissionStatus::Active),
                state("app_limit", PermissionStatus::Active),
                state("usage_access", PermissionStatus::Active),
                state("notification_access", PermissionStatus::Active),
            ],
        );
        validate_snapshot(&s).unwrap();
        let json = snapshot_json(s.clone()).unwrap();
        assert_eq!(parse_snapshot(json).unwrap(), s);
    }

    #[test]
    fn rejects_duplicate_and_unknown() {
        let dup = snapshot(
            HealthOverall::Partial,
            vec![
                state("accessibility", PermissionStatus::Active),
                state("accessibility", PermissionStatus::Active),
            ],
        );
        assert_eq!(
            validate_snapshot(&dup),
            Err(PermissionError::DuplicateCapability)
        );
        let unknown = snapshot(
            HealthOverall::None,
            vec![state("tidak_ada", PermissionStatus::Inactive)],
        );
        assert_eq!(
            validate_snapshot(&unknown),
            Err(PermissionError::UnknownCapability)
        );
    }

    #[test]
    fn rejects_wrong_overall_and_bad_detail() {
        let wrong = snapshot(
            HealthOverall::Complete,
            vec![state("accessibility", PermissionStatus::Inactive)],
        );
        assert_eq!(
            validate_snapshot(&wrong),
            Err(PermissionError::InvalidSnapshot)
        );
        let mut bad = snapshot(
            HealthOverall::None,
            vec![state("accessibility", PermissionStatus::Inactive)],
        );
        bad.states[0].detail = Some("Detail Bebas!".to_string());
        assert_eq!(
            validate_snapshot(&bad),
            Err(PermissionError::InvalidSnapshot)
        );
    }

    #[test]
    fn rejects_oversized_json() {
        let mut s = snapshot(HealthOverall::None, vec![]);
        s.child_id = "x".repeat(MAX_CHILD_ID + 1);
        assert_eq!(snapshot_json(s), Err(PermissionError::InvalidSnapshot));
        assert_eq!(
            parse_snapshot("x".repeat(MAX_SNAPSHOT_BYTES + 1)),
            Err(PermissionError::InvalidSnapshot)
        );
    }
}
