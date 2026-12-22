//! Katalog kemampuan izin versi 1.

use super::{Capability, CapabilityTier};

/// Kemampuan yang wajib diberikan sebelum checklist dianggap selesai.
pub const CORE: [&str; 4] = [
    "accessibility",
    "app_limit",
    "usage_access",
    "notification_access",
];

/// Kemampuan yang bergantung pada perangkat atau pilihan orang tua.
pub const OPTIONAL: [&str; 4] = [
    "location",
    "social_detection",
    "website_restriction",
    "battery_optimization",
];

/// Pasangan kemampuan yang membutuhkan kemampuan lain.
const REQUIRES: [(&str, &str); 3] = [
    ("app_limit", "accessibility"),
    ("social_detection", "accessibility"),
    ("website_restriction", "accessibility"),
];

pub fn core_ids() -> &'static [&'static str] {
    &CORE
}

/// Semua kemampuan, inti lebih dulu.
#[uniffi::export]
pub fn capabilities() -> Vec<Capability> {
    CORE.iter()
        .map(|id| (id, CapabilityTier::Core))
        .chain(OPTIONAL.iter().map(|id| (id, CapabilityTier::Optional)))
        .map(|(id, tier)| Capability {
            id: (*id).to_string(),
            tier,
            requires: REQUIRES
                .iter()
                .filter(|(from, _)| from == id)
                .map(|(_, to)| (*to).to_string())
                .collect(),
        })
        .collect()
}

/// Cari satu kemampuan.
#[uniffi::export]
pub fn capability(id: String) -> Option<Capability> {
    capabilities().into_iter().find(|c| c.id == id)
}

/// Apakah kemampuan ini inti.
#[uniffi::export]
pub fn is_core(id: String) -> bool {
    CORE.contains(&id.as_str())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn catalog_has_eight_unique_capabilities() {
        let all = capabilities();
        assert_eq!(all.len(), 8);
        let mut ids: Vec<_> = all.iter().map(|c| c.id.as_str()).collect();
        ids.sort();
        ids.dedup();
        assert_eq!(ids.len(), 8);
        assert_eq!(
            all.iter()
                .filter(|c| c.tier == CapabilityTier::Core)
                .count(),
            4
        );
    }

    #[test]
    fn requires_reference_known_capabilities() {
        for cap in capabilities() {
            for req in cap.requires {
                assert!(
                    capability(req.clone()).is_some(),
                    "{} butuh {}",
                    cap.id,
                    req
                );
                assert_ne!(cap.id, req);
            }
        }
    }

    #[test]
    fn core_membership_matches_tier() {
        for cap in capabilities() {
            assert_eq!(is_core(cap.id.clone()), cap.tier == CapabilityTier::Core);
        }
        assert!(!is_core("location".to_string()));
    }
}
