//! Peringatan pencabutan izin inti.

use serde::{Deserialize, Serialize};

use super::{catalog, PermissionStatus};

/// Jendela penggabungan peringatan.
pub const ALERT_WINDOW_MS: u64 = 60_000;

/// Satu perubahan status.
#[derive(Serialize, Deserialize, Clone, Debug, PartialEq, Eq, uniffi::Record)]
pub struct PermissionChange {
    pub capability_id: String,
    pub from: PermissionStatus,
    pub to: PermissionStatus,
}

/// Peringatan gabungan untuk wali.
#[derive(Serialize, Deserialize, Clone, Debug, PartialEq, Eq, uniffi::Record)]
pub struct PermissionAlert {
    pub child_id: String,
    pub changes: Vec<PermissionChange>,
    pub window_start_ms: u64,
    pub dedupe_key: String,
}

/// Susun peringatan dari perubahan dalam satu jendela.
///
/// Hanya kemampuan inti yang berubah menjadi `Inactive` yang dipakai.
/// Kunci dedupe tidak memuat jendela waktu, jadi kondisi yang sama tidak
/// dikirim ulang.
#[uniffi::export]
pub fn build_alert(
    child_id: String,
    changes: Vec<PermissionChange>,
    window_start_ms: u64,
) -> Option<PermissionAlert> {
    let mut kept: Vec<PermissionChange> = changes
        .into_iter()
        .filter(|c| {
            catalog::is_core(c.capability_id.clone())
                && c.to == PermissionStatus::Inactive
                && c.from != PermissionStatus::Inactive
        })
        .collect();
    if kept.is_empty() {
        return None;
    }
    kept.sort_by(|a, b| a.capability_id.cmp(&b.capability_id));
    kept.dedup_by(|a, b| a.capability_id == b.capability_id && a.from == b.from && a.to == b.to);
    let mut canonical = child_id.clone();
    for change in &kept {
        canonical.push_str(&format!(
            "|{}:{}:{}",
            change.capability_id,
            change.from.as_str(),
            change.to.as_str()
        ));
    }
    Some(PermissionAlert {
        child_id,
        changes: kept,
        window_start_ms,
        dedupe_key: format!("sha256:{}", crate::crypto::sha256_hex(canonical.as_bytes())),
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn change(id: &str, from: PermissionStatus, to: PermissionStatus) -> PermissionChange {
        PermissionChange {
            capability_id: id.to_string(),
            from,
            to,
        }
    }

    #[test]
    fn two_revocations_in_one_window_become_one_alert() {
        let alert = build_alert(
            "child-1".to_string(),
            vec![
                change(
                    "notification_access",
                    PermissionStatus::Active,
                    PermissionStatus::Inactive,
                ),
                change(
                    "accessibility",
                    PermissionStatus::Active,
                    PermissionStatus::Inactive,
                ),
            ],
            1_000,
        )
        .unwrap();
        assert_eq!(alert.changes.len(), 2);
        assert_eq!(alert.changes[0].capability_id, "accessibility");
        assert_eq!(alert.changes[1].capability_id, "notification_access");
    }

    #[test]
    fn optional_and_non_revocations_are_ignored() {
        let alert = build_alert(
            "child-1".to_string(),
            vec![
                change(
                    "location",
                    PermissionStatus::Active,
                    PermissionStatus::Inactive,
                ),
                change(
                    "accessibility",
                    PermissionStatus::Inactive,
                    PermissionStatus::Active,
                ),
            ],
            1_000,
        );
        assert_eq!(alert, None);
    }

    #[test]
    fn dedupe_key_survives_a_new_window() {
        let changes = vec![change(
            "accessibility",
            PermissionStatus::Active,
            PermissionStatus::Inactive,
        )];
        let first = build_alert("child-1".to_string(), changes.clone(), 1_000).unwrap();
        let second = build_alert("child-1".to_string(), changes, 61_000).unwrap();
        assert_eq!(first.dedupe_key, second.dedupe_key);
        assert_ne!(first.window_start_ms, second.window_start_ms);
    }

    #[test]
    fn different_child_or_change_gets_a_different_key() {
        let change = change(
            "accessibility",
            PermissionStatus::Active,
            PermissionStatus::Inactive,
        );
        let a = build_alert("child-1".to_string(), vec![change.clone()], 1).unwrap();
        let b = build_alert("child-2".to_string(), vec![change], 1).unwrap();
        assert_ne!(a.dedupe_key, b.dedupe_key);
    }
}
