//! Peta perintah Tauri ke aksi yang dilindungi peran.
//!
//! Gerbang ada di dispatcher IPC (`gated`), bukan di halaman: menyembunyikan
//! tombol saja bisa dibatalkan dari developer tools webview.
//! Perintah yang belum diklasifikasi hanya boleh dijalankan pemilik.

use opg_core::roles::{allowed, Action, Role};

/// Aksi untuk satu perintah. `None` = belum diklasifikasi.
pub fn command_action(command: &str) -> Option<Action> {
    let action = match command {
        // Sesi dan status: siapa pun yang memegang dashboard boleh membukanya.
        "lock_status" | "create_passphrase" | "unlock_dashboard" | "lock_dashboard"
        | "reauth_dashboard" | "recovery_status" | "build_report" => Action::View,

        // Kredensial dan pemulihan kepemilikan.
        "change_passphrase" | "create_recovery_code" => Action::ManageCredentials,
        // Kode pemulihan adalah kredensialnya: semua peran boleh mencoba.
        "recover_dashboard" => Action::RecoverAccess,

        // Pairing, perangkat, dan jalur remote.
        "get_pairing_info"
        | "new_pairing_code"
        | "accept_invite_uri"
        | "accept_invite_manual"
        | "set_remote_config"
        | "unpair_device" => Action::ManagePairing,
        "list_paired_devices" | "list_device_status" => Action::View,

        // Peran perangkat orang tua lain (perintah menyusul di T044).
        "create_parent_invite" | "revoke_parent_device" | "set_parent_role" => Action::ChangeRole,

        // Mengubah kebijakan atau data anak.
        "set_device_rules"
        | "set_blocked_apps"
        | "save_custom_app"
        | "delete_custom_app"
        | "set_app_selection"
        | "import_app_catalog"
        | "set_blocked_domains"
        | "apply_filter_import"
        | "set_filter_subscription_enabled"
        | "delete_filter_subscription"
        | "set_keywords"
        | "set_capability"
        | "set_call_rules"
        | "set_downtime"
        | "start_focus_session"
        | "stop_focus_session"
        | "set_always_allowed"
        | "set_time_limits"
        | "grant_app_exception"
        | "clear_app_exceptions"
        | "decide_exception_request"
        | "set_retention_days"
        | "set_silent_mode"
        | "set_chat_evidence"
        | "wipe_chat_evidence"
        | "set_message_content_consent"
        | "set_remote_session_consent"
        | "start_remote_session"
        | "stop_remote_session"
        | "clear_location_history"
        | "delete_all_records"
        | "prune_records"
        | "write_records"
        | "import_state"
        | "set_zones"
        | "set_emergency_contact"
        | "dismiss_sos"
        | "delete_domain_entry"
        | "clear_domain_history" => Action::UpdatePolicy,

        // Membaca data dan kebijakan.
        "get_blocked_apps"
        | "get_device_rules"
        | "get_blocked_domains"
        | "list_apps"
        | "list_custom_apps"
        | "get_app_selection"
        | "export_app_catalog"
        | "preview_filter_import"
        | "rules_payload_size"
        | "list_filter_subscriptions"
        | "get_keywords"
        | "get_keyword_alerts"
        | "get_capabilities"
        | "get_call_rules"
        | "get_downtime"
        | "get_focus_session"
        | "get_always_allowed"
        | "get_time_limits"
        | "get_app_exceptions"
        | "get_exception_requests"
        | "get_retention_days"
        | "get_audit_log"
        | "get_silent_mode"
        | "get_chat_evidence"
        | "get_message_content_consent"
        | "request_message_content"
        | "take_content_result"
        | "get_remote_session_consent"
        | "take_remote_frame"
        | "list_location_history"
        | "get_data_usage"
        | "get_blocked_categories"
        | "list_records"
        | "export_state"
        | "get_weekly_report"
        | "get_comms"
        | "get_zones"
        | "get_geofence_events"
        | "get_emergency_contact"
        | "get_sos_alerts"
        | "list_domain_history"
        | "get_notifications"
        | "list_parent_grants" => Action::View,

        // Perkakas uji di handler.
        "get_ipc_response" | "mock_builder" | "mock_context" | "noop_assets" | "webview" => {
            Action::View
        }

        _ => return None,
    };
    Some(action)
}

/// Apakah [role] boleh menjalankan [command].
pub fn command_allowed(command: &str, role: Role) -> bool {
    match command_action(command) {
        Some(action) => allowed(role, action),
        // Gagal tertutup: perintah baru tidak terbuka sebelum diklasifikasi.
        None => role == Role::Owner,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn penonton_ditolak_untuk_ubah_kebijakan_pairing_peran_kredensial_kecuali_pemulihan() {
        for command in [
            "set_blocked_apps",
            "unpair_device",
            "revoke_parent_device",
            "change_passphrase",
        ] {
            assert!(!command_allowed(command, Role::Viewer), "{command}");
        }
        // Kode pemulihan adalah kredensial: penonton boleh mencobanya.
        assert!(command_allowed("recover_dashboard", Role::Viewer));
        assert!(command_allowed("get_blocked_apps", Role::Viewer));
    }

    #[test]
    fn admin_boleh_kebijakan_tetapi_tidak_kredensial_atau_pemulihan() {
        for command in ["set_blocked_apps", "unpair_device", "revoke_parent_device"] {
            assert!(command_allowed(command, Role::Admin), "{command}");
        }
        for command in ["change_passphrase", "create_recovery_code"] {
            assert!(!command_allowed(command, Role::Admin), "{command}");
        }
        assert!(command_allowed("recover_dashboard", Role::Admin));
    }

    #[test]
    fn pemilik_boleh_semua_perintah_terdaftar() {
        for command in [
            "lock_status",
            "get_pairing_info",
            "set_device_rules",
            "revoke_parent_device",
            "change_passphrase",
            "recover_dashboard",
        ] {
            assert!(command_allowed(command, Role::Owner), "{command}");
        }
    }

    #[test]
    fn perintah_tak_dikenal_hanya_untuk_pemilik() {
        assert_eq!(command_action("perintah_baru"), None);
        assert!(command_allowed("perintah_baru", Role::Owner));
        assert!(!command_allowed("perintah_baru", Role::Admin));
        assert!(!command_allowed("perintah_baru", Role::Viewer));
    }
}
