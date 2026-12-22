//! Ringkasan kesehatan izin.

use super::{catalog, HealthOverall, PermissionState, PermissionStatus};

fn satisfies(state: Option<&PermissionState>) -> bool {
    matches!(
        state.map(|s| s.status),
        Some(PermissionStatus::Active | PermissionStatus::Unsupported)
    )
}

/// Hitung ringkasan dari status yang ada.
///
/// `Complete` bila setiap kemampuan inti aktif atau tidak didukung.
/// `None` bila tidak ada kemampuan aktif.
/// Selain itu `Partial`.
pub fn overall_of(states: &[PermissionState]) -> HealthOverall {
    let complete = catalog::core_ids()
        .iter()
        .all(|id| satisfies(states.iter().find(|s| s.capability_id == *id)));
    let any_active = states.iter().any(|s| s.status == PermissionStatus::Active);
    if complete {
        HealthOverall::Complete
    } else if any_active {
        HealthOverall::Partial
    } else {
        HealthOverall::None
    }
}

/// Versi yang menyeberang UniFFI.
#[uniffi::export]
pub fn overall(states: Vec<PermissionState>) -> HealthOverall {
    overall_of(&states)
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

    #[test]
    fn complete_when_all_core_active_or_unsupported() {
        let states = vec![
            state("accessibility", PermissionStatus::Active),
            state("app_limit", PermissionStatus::Active),
            state("usage_access", PermissionStatus::Unsupported),
            state("notification_access", PermissionStatus::Active),
        ];
        assert_eq!(overall_of(&states), HealthOverall::Complete);
    }

    #[test]
    fn partial_when_one_core_missing_but_something_active() {
        let states = vec![
            state("accessibility", PermissionStatus::Active),
            state("usage_access", PermissionStatus::Active),
        ];
        assert_eq!(overall_of(&states), HealthOverall::Partial);
    }

    #[test]
    fn none_when_nothing_active() {
        let states = vec![
            state("accessibility", PermissionStatus::Inactive),
            state("location", PermissionStatus::Unsupported),
        ];
        assert_eq!(overall_of(&states), HealthOverall::None);
        assert_eq!(overall_of(&[]), HealthOverall::None);
    }

    #[test]
    fn optional_permissions_do_not_complete_the_summary() {
        let states = vec![
            state("location", PermissionStatus::Active),
            state("website_restriction", PermissionStatus::Active),
        ];
        assert_eq!(overall_of(&states), HealthOverall::Partial);
    }
}
