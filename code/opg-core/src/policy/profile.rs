//! Profil kebijakan per perangkat anak dengan versi compare-and-swap.
//!
//! Satu profil dimiliki satu anak. Setiap perubahan membawa versi harapan dan
//! `request_id`. Permintaan yang versinya tidak cocok ditolak. Permintaan yang
//! `request_id`-nya sudah pernah diterapkan mengembalikan hasil lama.

use serde::{Deserialize, Serialize};
use std::collections::VecDeque;

use super::model::FamilyRules;
use crate::audit::{AuditAction, AuditEntry, AuditResult, AuditScope};

/// Batas id anak, id permintaan, dan cache hasil.
pub const MAX_ID_LEN: usize = 128;
pub const MAX_APPLIED_REQUESTS: usize = 32;

/// Satu set aturan untuk satu anak, dengan versi.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct PolicyProfile {
    pub child_id: String,
    pub version: u64,
    pub rules: FamilyRules,
    #[serde(default)]
    applied: VecDeque<AppliedRequest>,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
struct AppliedRequest {
    request_id: String,
    version: u64,
}

/// Perubahan yang diminta perangkat orang tua.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PolicyRequest {
    pub expected_version: u64,
    pub request_id: String,
    pub rules: FamilyRules,
}

/// Hasil penerapan.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum ApplyOutcome {
    /// Perubahan diterapkan. Versi naik satu.
    Applied { version: u64 },
    /// Permintaan ini sudah pernah diterapkan. Tidak ada perubahan.
    Replayed { version: u64 },
}

#[derive(Debug, thiserror::Error, PartialEq, Eq)]
pub enum PolicyProfileError {
    #[error("id perangkat kosong atau terlalu panjang")]
    BadChildId,
    #[error("id permintaan kosong atau terlalu panjang")]
    BadRequestId,
    #[error("id aktor audit tidak valid")]
    BadActor,
    #[error("versi harapan tidak cocok dengan versi terakhir")]
    VersionConflict,
}

fn valid_id(value: &str) -> bool {
    !value.is_empty() && value.len() <= MAX_ID_LEN && !value.chars().any(|c| c.is_control())
}

impl PolicyProfile {
    /// Profil awal versi 0 dengan aturan kosong.
    pub fn new(child_id: impl Into<String>) -> Result<Self, PolicyProfileError> {
        let child_id = child_id.into();
        if !valid_id(&child_id) {
            return Err(PolicyProfileError::BadChildId);
        }
        Ok(Self {
            child_id,
            version: 0,
            rules: FamilyRules::default(),
            applied: VecDeque::new(),
        })
    }

    /// Terapkan perubahan dengan compare-and-swap.
    ///
    /// Replay diperiksa lebih dulu. Permintaan lama yang diulang tidak menjadi
    /// konflik palsu.
    pub fn apply(&mut self, request: &PolicyRequest) -> Result<ApplyOutcome, PolicyProfileError> {
        if !valid_id(&request.request_id) {
            return Err(PolicyProfileError::BadRequestId);
        }
        if let Some(old) = self
            .applied
            .iter()
            .find(|a| a.request_id == request.request_id)
        {
            return Ok(ApplyOutcome::Replayed {
                version: old.version,
            });
        }
        if request.expected_version != self.version {
            return Err(PolicyProfileError::VersionConflict);
        }
        self.rules = request.rules.clone();
        self.version = self.version.saturating_add(1);
        self.applied.push_back(AppliedRequest {
            request_id: request.request_id.clone(),
            version: self.version,
        });
        while self.applied.len() > MAX_APPLIED_REQUESTS {
            self.applied.pop_front();
        }
        Ok(ApplyOutcome::Applied {
            version: self.version,
        })
    }

    /// Terapkan perubahan dan kembalikan entri audit untuk perubahan nyata.
    ///
    /// Replay tidak membuat entri baru. Aktor divalidasi sebelum state berubah.
    pub fn apply_audited(
        &mut self,
        request: &PolicyRequest,
        actor_id: &str,
        now_ms: u64,
    ) -> Result<(ApplyOutcome, Option<AuditEntry>), PolicyProfileError> {
        if !valid_id(actor_id) {
            return Err(PolicyProfileError::BadActor);
        }
        let outcome = self.apply(request)?;
        let entry = match outcome {
            ApplyOutcome::Applied { version } => Some(AuditEntry {
                at_ms: now_ms,
                actor_id: actor_id.to_string(),
                action: AuditAction::PolicyUpdate,
                result: AuditResult::Accepted,
                scope: AuditScope::Device,
                device_id: Some(self.child_id.clone()),
                reason: Some(format!("versi {version}")),
            }),
            ApplyOutcome::Replayed { .. } => None,
        };
        Ok((outcome, entry))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn request(version: u64, id: &str, keyword: &str) -> PolicyRequest {
        PolicyRequest {
            expected_version: version,
            request_id: id.into(),
            rules: FamilyRules {
                keywords: vec![keyword.into()],
                ..FamilyRules::default()
            },
        }
    }

    #[test]
    fn profil_baru_mulai_dari_versi_nol() {
        let profile = PolicyProfile::new("anak-1").unwrap();
        assert_eq!(profile.version, 0);
        assert_eq!(profile.rules, FamilyRules::default());
    }

    #[test]
    fn apply_menaikkan_versi_satu() {
        let mut profile = PolicyProfile::new("anak-1").unwrap();
        let out = profile.apply(&request(0, "r1", "judi")).unwrap();
        assert_eq!(out, ApplyOutcome::Applied { version: 1 });
        assert_eq!(profile.version, 1);
        assert_eq!(profile.rules.keywords, vec!["judi"]);
    }

    #[test]
    fn versi_lama_ditolak_tanpa_perubahan() {
        let mut profile = PolicyProfile::new("anak-1").unwrap();
        profile.apply(&request(0, "r1", "judi")).unwrap();
        assert_eq!(
            profile.apply(&request(0, "r2", "porno")),
            Err(PolicyProfileError::VersionConflict)
        );
        assert_eq!(profile.version, 1);
        assert_eq!(profile.rules.keywords, vec!["judi"]);
    }

    #[test]
    fn replay_mengembalikan_hasil_lama() {
        let mut profile = PolicyProfile::new("anak-1").unwrap();
        profile.apply(&request(0, "r1", "judi")).unwrap();
        profile.apply(&request(1, "r2", "porno")).unwrap();
        assert_eq!(
            profile.apply(&request(0, "r1", "lain")),
            Ok(ApplyOutcome::Replayed { version: 1 })
        );
        assert_eq!(profile.version, 2);
        assert_eq!(profile.rules.keywords, vec!["porno"]);
    }

    #[test]
    fn id_tidak_valid_ditolak() {
        assert_eq!(PolicyProfile::new(""), Err(PolicyProfileError::BadChildId));
        let mut profile = PolicyProfile::new("anak-1").unwrap();
        assert_eq!(
            profile.apply(&request(0, "", "judi")),
            Err(PolicyProfileError::BadRequestId)
        );
        assert_eq!(
            profile.apply(&request(0, &"x".repeat(MAX_ID_LEN + 1), "judi")),
            Err(PolicyProfileError::BadRequestId)
        );
    }

    #[test]
    fn audit_hanya_untuk_perubahan_baru() {
        let mut profile = PolicyProfile::new("anak-1").unwrap();
        let (outcome, entry) = profile
            .apply_audited(&request(0, "r1", "judi"), "ortu-1", 1_000)
            .unwrap();
        assert_eq!(outcome, ApplyOutcome::Applied { version: 1 });
        let entry = entry.unwrap();
        assert_eq!(entry.validate(), Ok(()));
        assert_eq!(entry.action, AuditAction::PolicyUpdate);
        assert_eq!(entry.device_id.as_deref(), Some("anak-1"));

        let (_, replay) = profile
            .apply_audited(&request(0, "r1", "judi"), "ortu-1", 2_000)
            .unwrap();
        assert_eq!(replay, None);
        assert_eq!(
            profile.apply_audited(&request(0, "r2", "porno"), "", 3_000),
            Err(PolicyProfileError::BadActor)
        );
    }

    #[test]
    fn dua_anak_tidak_saling_mempengaruhi() {
        let mut a = PolicyProfile::new("anak-a").unwrap();
        let mut b = PolicyProfile::new("anak-b").unwrap();
        a.apply(&request(0, "a1", "judi")).unwrap();
        b.apply(&request(0, "b1", "porno")).unwrap();
        assert_eq!(a.rules.keywords, vec!["judi"]);
        assert_eq!(b.rules.keywords, vec!["porno"]);
        assert_eq!(a.version, 1);
        assert_eq!(b.version, 1);
    }

    #[test]
    fn cache_hasil_dibatasi() {
        let mut profile = PolicyProfile::new("anak-1").unwrap();
        for i in 0..MAX_APPLIED_REQUESTS {
            let out = profile
                .apply(&request(i as u64, &format!("r{i}"), "judi"))
                .unwrap();
            assert_eq!(
                out,
                ApplyOutcome::Applied {
                    version: i as u64 + 1
                }
            );
        }
        assert_eq!(
            profile.apply(&request(MAX_APPLIED_REQUESTS as u64, "rx", "porno")),
            Ok(ApplyOutcome::Applied {
                version: MAX_APPLIED_REQUESTS as u64 + 1
            })
        );
        // Entri tertua keluar dari cache: replay menjadi konflik, bukan hasil lama.
        assert_eq!(
            profile.apply(&request(1, "r0", "judi")),
            Err(PolicyProfileError::VersionConflict)
        );
    }
}
