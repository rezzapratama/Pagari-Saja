mod access;
mod cert;
mod e2e;
mod lock;
mod pairing;
mod parent;
mod parent_client;
mod persist;
mod sync;

use lock::{DashboardLock, LockStatus};
use opg_core::policy::model::DowntimeSchedule;
use opg_core::webfilter::catalog::{AppCatalogEntry, AppSelection};
use opg_core::webfilter::filterlist::FilterSubscription;
use pairing::{PairedDevice, SharedPairingState};
use serde::Serialize;
use std::collections::HashMap;
use std::sync::{Arc, Mutex};
use sync::{
    CallRules, Capabilities, Comms, DataUsageEntry, DeviceStatus, DomainEntry, ExceptionRequest,
    FilterPreview, FocusStatus, GeofenceEvent, KeywordAlert, LocationEntry, NotificationEntry,
    SharedSyncState, SosAlert, WeeklyUsage, Zone,
};
use tauri::Manager;
use tauri_plugin_notification::NotificationExt;

#[derive(Serialize)]
struct PairingInfo {
    code: String,
    lan_ip: String,
    port: u16,
    qr_uri: String,
    remote_host: String,
    remote_has_key: bool,
    seconds_left: u64,
    expired: bool,
    cert_pin: String,
}

fn pairing_info(guard: &pairing::PairingState, cert_pin: &str) -> PairingInfo {
    let remote = guard.remote_config();
    let now = pairing::now_secs();
    let lan_ip = pairing::local_lan_ip();
    let qr_uri = opg_core::PairUri {
        host: lan_ip.clone(),
        port: pairing::PAIRING_PORT,
        code: guard.code.clone(),
        purpose: opg_core::PairPurpose::Child,
    }
    .to_uri();
    PairingInfo {
        code: guard.code.clone(),
        lan_ip,
        port: pairing::PAIRING_PORT,
        qr_uri,
        remote_host: remote.host,
        remote_has_key: !remote.auth_key.is_empty(),
        seconds_left: guard.seconds_left(now),
        expired: guard.code_expired(now),
        cert_pin: cert_pin.to_string(),
    }
}

#[tauri::command]
fn get_pairing_info(state: tauri::State<Arc<SharedPairingState>>, cert: tauri::State<cert::CertPin>) -> PairingInfo {
    pairing_info(&state.lock().unwrap(), &cert.0)
}

/// Tiket baru atas permintaan pengguna. Kode tidak pernah diputar otomatis.
#[tauri::command]
fn new_pairing_code(state: tauri::State<Arc<SharedPairingState>>, cert: tauri::State<cert::CertPin>) -> PairingInfo {
    let mut guard = state.lock().unwrap();
    guard.rotate_code(pairing::now_secs());
    pairing_info(&guard, &cert.0)
}

#[derive(Serialize)]
struct InviteSummary {
    host: String,
    port: u16,
}

/// Validasi URI undangan di Rust, lalu simpan untuk kanal pairing berikutnya.
#[tauri::command]
fn accept_invite_uri(
    state: tauri::State<Arc<SharedPairingState>>,
    uri: String,
) -> Result<InviteSummary, String> {
    let parsed = opg_core::PairUri::parse(&uri).map_err(|e| e.to_string())?;
    if parsed.purpose != opg_core::PairPurpose::Parent {
        return Err("QR ini bukan undangan perangkat orang tua.".to_string());
    }
    let mut guard = state.lock().unwrap();
    guard.pending_invite = Some(pairing::PendingInvite {
        host: parsed.host.clone(),
        port: parsed.port,
        code: parsed.code,
    });
    Ok(InviteSummary {
        host: parsed.host,
        port: parsed.port,
    })
}

/// Input manual: URI disusun di Rust, lalu divalidasi lewat jalur yang sama.
#[tauri::command]
fn accept_invite_manual(
    state: tauri::State<Arc<SharedPairingState>>,
    host: String,
    port: u16,
    code: String,
) -> Result<InviteSummary, String> {
    let uri = opg_core::PairUri {
        host,
        port,
        code,
        purpose: opg_core::PairPurpose::Parent,
    }
    .to_uri();
    accept_invite_uri(state, uri)
}

/// QR undangan untuk perangkat orang tua kedua: tiket dashboard ini dengan
/// `purpose=parent`, untuk anak dan peran yang dipilih pemilik.
#[tauri::command]
fn create_parent_invite(
    state: tauri::State<Arc<SharedPairingState>>,
    role_state: tauri::State<SharedParentRole>,
    child_token: String,
    role: String,
) -> Result<String, String> {
    let role = opg_core::roles::Role::parse(&role).ok_or("Peran tidak dikenal.")?;
    let caller = *role_state.lock().unwrap();
    if !opg_core::roles::allowed_on(caller, role, opg_core::roles::Action::ChangeRole) {
        return Err("Peran ini tidak boleh diundang.".into());
    }
    // FR-013: tepat satu pemilik per anak. Kepemilikan berpindah lewat kode
    // pemulihan, bukan lewat undangan kedua.
    if role == opg_core::roles::Role::Owner {
        return Err(
            "Peran pemilik tidak diundang; pindahkan kepemilikan lewat kode pemulihan.".into(),
        );
    }
    let mut guard = state.lock().unwrap();
    let child_id = guard
        .devices
        .iter()
        .find(|device| device.token == child_token)
        .map(pairing::PairedDevice::identity)
        .ok_or("Perangkat anak tidak ditemukan.")?;
    guard.pending_parent_invite = Some(pairing::PendingParentInvite { child_id, role });
    Ok(opg_core::PairUri {
        host: pairing::local_lan_ip(),
        port: pairing::PAIRING_PORT,
        code: guard.code.clone(),
        purpose: opg_core::PairPurpose::Parent,
    }
    .to_uri())
}

/// Dashboard orang tua kedua: tukar undangan dengan dashboard pemilik.
#[tauri::command]
fn connect_parent_invite(
    state: tauri::State<Arc<SharedPairingState>>,
    owner: tauri::State<Arc<parent::OwnerKey>>,
    sessions: tauri::State<Arc<Mutex<parent::ParentSessions>>>,
    role_state: tauri::State<SharedParentRole>,
) -> Result<String, String> {
    let invite = state
        .lock()
        .unwrap()
        .pending_invite
        .clone()
        .ok_or("Tempel URI undangan dulu.")?;
    let public = owner.public_hex();
    let identity = opg_core::child_id_from_token(&public);
    // Pin lama hanya berlaku untuk dashboard yang sama; undangan dashboard
    // lain memulai TOFU baru.
    let expected_pin = {
        let saved = sessions.lock().unwrap();
        let same = saved.current.host == invite.host && saved.current.port == invite.port;
        same.then(|| saved.current.cert_pin.clone())
            .filter(|pin| !pin.is_empty())
    };
    let result = parent_client::connect(
        &invite.host,
        invite.port,
        &invite.code,
        "dashboard-2",
        &identity,
        &public,
        expected_pin.as_deref(),
    )?;
    let mut sessions = sessions.lock().unwrap();
    sessions.current = parent::ParentSession {
        host: invite.host,
        port: invite.port,
        token: result.token,
        cert_pin: result.cert_pin.clone(),
    };
    sessions.save()?;
    // Peran grant menentukan perintah yang boleh dijalankan dashboard ini.
    *role_state.lock().unwrap() = result.role.unwrap_or(opg_core::roles::Role::Viewer);
    Ok(result.cert_pin)
}

#[tauri::command]
fn list_parent_grants(state: tauri::State<Arc<SharedPairingState>>) -> Vec<parent::ParentGrant> {
    state.lock().unwrap().parent_grants.list()
}

/// Cabut perangkat orang tua. Tanda tangan pemilik dibuat di sini dari kunci lokal.
#[tauri::command]
fn revoke_parent_device(
    parent_id: String,
    child_id: String,
    state: tauri::State<Arc<SharedPairingState>>,
    owner: tauri::State<Arc<parent::OwnerKey>>,
    role_state: tauri::State<SharedParentRole>,
) -> Result<parent::ParentGrant, String> {
    let target = state
        .lock()
        .unwrap()
        .parent_grants
        .list()
        .iter()
        .find(|g| g.parent_id == parent_id && g.child_id == child_id)
        .map(|g| g.role)
        .ok_or("Perangkat orang tua tidak ditemukan.")?;
    let caller = *role_state.lock().unwrap();
    if !opg_core::roles::allowed_on(caller, target, opg_core::roles::Action::ChangeRole) {
        return Err("Peran ini tidak boleh mencabut perangkat itu.".into());
    }
    let revoked_at_ms = pairing::now_secs() * 1000;
    state
        .lock()
        .unwrap()
        .parent_grants
        .revoke_signed(&owner, &parent_id, &child_id, revoked_at_ms)
}

/// Saves the optional tailnet path the next pairing hands to the phone. An
/// empty host clears it; an empty key keeps the stored one (it is write-only
/// from the UI).
#[tauri::command]
fn set_remote_config(
    host: String,
    auth_key: String,
    state: tauri::State<Arc<SharedPairingState>>,
) -> Result<(), String> {
    let guard = state.lock().unwrap();
    match pairing::RemoteConfig::merged(guard.remote_config(), &host, &auth_key) {
        None => guard.clear_remote_config(),
        Some(config) => guard.save_remote_config(&config),
    }
}

#[tauri::command]
fn list_paired_devices(state: tauri::State<Arc<SharedPairingState>>) -> Vec<PairedDevice> {
    state.lock().unwrap().devices.clone()
}

#[tauri::command]
fn get_blocked_apps(state: tauri::State<Arc<SharedSyncState>>) -> Vec<String> {
    state.lock().unwrap().blocked_packages.clone()
}

/// Payload `/rules` efektif untuk satu perangkat, termasuk override.
#[tauri::command]
fn get_device_rules(
    token: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<String, String> {
    state.lock().unwrap().device_rules_json(&token)
}

/// Simpan override aturan untuk satu perangkat saja.
#[tauri::command]
fn set_device_rules(
    token: String,
    json: String,
    state: tauri::State<Arc<SharedSyncState>>,
    lock: tauri::State<SharedLock>,
) -> Result<(), String> {
    require_reauth(&lock, "set_device_rules")?;
    let mut guard = state.lock().unwrap();
    guard.set_device_rules(token.clone(), json)?;
    guard.record_audit(
        "device.rules",
        &format!(
            "device rules: {}",
            token.chars().take(8).collect::<String>()
        ),
    );
    Ok(())
}

/// Status sesi Focus Mode satu perangkat, atau null bila tidak ada.
#[tauri::command]
fn get_focus_session(
    token: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Option<FocusStatus> {
    state
        .lock()
        .unwrap()
        .focus_status(&token, now_ms().max(0) as u64)
}

/// Mulai sesi Focus Mode. Sesi lama untuk perangkat itu diganti.
#[tauri::command]
fn start_focus_session(
    token: String,
    minutes: u32,
    packages: Vec<String>,
    state: tauri::State<Arc<SharedSyncState>>,
    lock: tauri::State<SharedLock>,
) -> Result<(), String> {
    require_reauth(&lock, "start_focus_session")?;
    state.lock().unwrap().start_focus(&token, minutes, packages)
}

/// Hentikan sesi Focus Mode.
#[tauri::command]
fn stop_focus_session(
    token: String,
    state: tauri::State<Arc<SharedSyncState>>,
    lock: tauri::State<SharedLock>,
) -> Result<(), String> {
    require_reauth(&lock, "stop_focus_session")?;
    state.lock().unwrap().stop_focus(&token)
}

#[tauri::command]
fn set_blocked_apps(
    packages: Vec<String>,
    state: tauri::State<Arc<SharedSyncState>>,
    lock: tauri::State<SharedLock>,
) -> Result<(), String> {
    require_reauth(&lock, "set_blocked_apps")?;
    let mut guard = state.lock().unwrap();
    guard.set_blocked_packages(packages.clone())?;
    guard.record_audit(
        "apps.block",
        &format!("blocked apps: {}", packages.join(", ")),
    );
    Ok(())
}

#[tauri::command]
fn get_blocked_domains(state: tauri::State<Arc<SharedSyncState>>) -> Vec<String> {
    state.lock().unwrap().blocked_domains.clone()
}

#[tauri::command]
fn list_apps(state: tauri::State<Arc<SharedSyncState>>) -> Result<Vec<AppCatalogEntry>, String> {
    state
        .lock()
        .unwrap()
        .catalog()
        .map(|catalog| catalog.entries().to_vec())
}

#[tauri::command]
fn list_custom_apps(state: tauri::State<Arc<SharedSyncState>>) -> Vec<AppCatalogEntry> {
    state.lock().unwrap().custom_apps.clone()
}

#[tauri::command]
fn save_custom_app(
    entry: AppCatalogEntry,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().save_custom_app(entry)
}

#[tauri::command]
fn delete_custom_app(id: String, state: tauri::State<Arc<SharedSyncState>>) -> Result<(), String> {
    state.lock().unwrap().delete_custom_app(id)
}

#[tauri::command]
fn get_app_selection(state: tauri::State<Arc<SharedSyncState>>) -> AppSelection {
    state.lock().unwrap().app_selection.clone()
}

#[tauri::command]
fn set_app_selection(
    selection: AppSelection,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().set_app_selection(selection)
}

#[tauri::command]
fn export_app_catalog(state: tauri::State<Arc<SharedSyncState>>) -> Result<String, String> {
    state.lock().unwrap().export_app_catalog()
}

#[tauri::command]
fn import_app_catalog(
    json: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<usize, String> {
    state.lock().unwrap().import_app_catalog(&json)
}

#[tauri::command]
fn set_blocked_domains(
    domains: Vec<String>,
    state: tauri::State<Arc<SharedSyncState>>,
    lock: tauri::State<SharedLock>,
) -> Result<(), String> {
    require_reauth(&lock, "set_blocked_domains")?;
    let mut guard = state.lock().unwrap();
    guard.set_blocked_domains(domains.clone())?;
    guard.record_audit(
        "domains.block",
        &format!("blocked domains: {}", domains.len()),
    );
    Ok(())
}

#[tauri::command]
fn preview_filter_import(
    path: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<FilterPreview, String> {
    state.lock().unwrap().preview_filter_import(&path)
}

#[tauri::command]
fn apply_filter_import(
    path: String,
    name: String,
    category: Option<String>,
    replace: bool,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<FilterSubscription, String> {
    state.lock().unwrap().apply_filter_import(
        &path,
        &name,
        category.as_deref().unwrap_or(""),
        replace,
    )
}

#[tauri::command]
fn rules_payload_size(state: tauri::State<Arc<SharedSyncState>>) -> Result<usize, String> {
    state.lock().unwrap().rules_payload_size()
}

#[tauri::command]
fn list_filter_subscriptions(state: tauri::State<Arc<SharedSyncState>>) -> Vec<FilterSubscription> {
    state.lock().unwrap().filter_subscriptions.clone()
}

#[tauri::command]
fn set_filter_subscription_enabled(
    id: String,
    enabled: bool,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state
        .lock()
        .unwrap()
        .set_filter_subscription_enabled(&id, enabled)
}

#[tauri::command]
fn delete_filter_subscription(
    id: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().delete_filter_subscription(&id)
}

#[tauri::command]
fn get_keywords(state: tauri::State<Arc<SharedSyncState>>) -> Vec<String> {
    state.lock().unwrap().keywords.clone()
}

#[tauri::command]
fn set_keywords(
    keywords: Vec<String>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    let mut guard = state.lock().unwrap();
    guard.set_keywords(keywords.clone())?;
    guard.record_audit("keywords.set", &format!("keywords: {}", keywords.len()));
    Ok(())
}

#[tauri::command]
fn get_capabilities(state: tauri::State<Arc<SharedSyncState>>) -> Capabilities {
    state.lock().unwrap().capabilities.clone()
}

/// sec2: the dashboard asks the parent to confirm the disclosure before calling this with `true`.
#[tauri::command]
fn set_capability(
    name: String,
    enabled: bool,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<Capabilities, String> {
    let mut sync = state.lock().unwrap();
    sync.set_capability(&name, enabled)?;
    sync.record_audit("capability.set", &format!("{name}={enabled}"));
    Ok(sync.capabilities.clone())
}

#[tauri::command]
fn get_call_rules(state: tauri::State<Arc<SharedSyncState>>) -> CallRules {
    state.lock().unwrap().call_rules.clone()
}

#[tauri::command]
fn set_call_rules(
    rules: CallRules,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().set_call_rules(rules)
}

#[tauri::command]
fn get_downtime(state: tauri::State<Arc<SharedSyncState>>) -> Vec<DowntimeSchedule> {
    state.lock().unwrap().downtime.clone()
}

#[tauri::command]
fn set_downtime(
    downtime: Vec<DowntimeSchedule>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().set_downtime(downtime)
}

#[tauri::command]
fn get_always_allowed(state: tauri::State<Arc<SharedSyncState>>) -> Vec<String> {
    state.lock().unwrap().always_allowed.clone()
}

#[tauri::command]
fn set_always_allowed(
    packages: Vec<String>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().set_always_allowed(packages)
}

#[tauri::command]
fn get_keyword_alerts(state: tauri::State<Arc<SharedSyncState>>) -> Vec<KeywordAlert> {
    state.lock().unwrap().keyword_alerts.clone()
}

#[tauri::command]
fn get_time_limits(state: tauri::State<Arc<SharedSyncState>>) -> HashMap<String, u64> {
    state.lock().unwrap().time_limits.clone()
}

#[tauri::command]
fn get_app_exceptions(
    state: tauri::State<Arc<SharedSyncState>>,
) -> Vec<opg_core::policy::exception::TemporaryException> {
    state.lock().unwrap().app_exceptions.clone()
}

#[tauri::command]
fn grant_app_exception(
    package: String,
    minutes: u64,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().grant_app_exception(package, minutes)
}

#[tauri::command]
fn clear_app_exceptions(state: tauri::State<Arc<SharedSyncState>>) -> Result<(), String> {
    state.lock().unwrap().clear_app_exceptions()
}

#[tauri::command]
fn get_exception_requests(state: tauri::State<Arc<SharedSyncState>>) -> Vec<ExceptionRequest> {
    state.lock().unwrap().exception_requests.clone()
}

/// Approves or rejects a child's request. Approving needs the unlocked
/// dashboard (the command gate) and is capped at one hour by opg-core.
#[tauri::command]
fn decide_exception_request(
    id: String,
    approve: bool,
    minutes: u64,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    let mut guard = state.lock().unwrap();
    let request = guard
        .exception_requests
        .iter()
        .find(|r| r.id == id)
        .cloned()
        .ok_or("The request no longer exists.")?;
    if approve {
        guard.grant_app_exception(request.package.clone(), minutes)?;
        guard.record_audit(
            "exception.approve",
            &format!("{} for {} min", request.package, minutes),
        );
    } else {
        guard.record_audit("exception.reject", &request.package);
    }
    guard.resolve_exception_request(&id);
    Ok(())
}

#[tauri::command]
fn get_blocked_categories(
    token: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> std::collections::HashMap<String, u32> {
    state
        .lock()
        .unwrap()
        .blocked_categories
        .get(&token)
        .cloned()
        .unwrap_or_default()
}

#[tauri::command]
fn get_data_usage(token: String, state: tauri::State<Arc<SharedSyncState>>) -> Vec<DataUsageEntry> {
    state
        .lock()
        .unwrap()
        .data_usage
        .get(&token)
        .cloned()
        .unwrap_or_default()
}

#[tauri::command]
fn list_location_history(
    token: Option<String>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Vec<LocationEntry> {
    state.lock().unwrap().location_history(token.as_deref())
}

#[tauri::command]
fn clear_location_history(
    token: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<u64, String> {
    let mut guard = state.lock().unwrap();
    let removed = guard.clear_location_history(&token)?;
    guard.record_audit("location.history_clear", &format!("{removed} samples"));
    Ok(removed)
}

#[tauri::command]
fn get_silent_mode(state: tauri::State<Arc<SharedSyncState>>) -> bool {
    state.lock().unwrap().silent_mode()
}

#[tauri::command]
fn set_silent_mode(
    enabled: bool,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<bool, String> {
    let mut guard = state.lock().unwrap();
    guard.set_silent_mode(enabled)?;
    guard.record_audit("silent_mode.set", if enabled { "on" } else { "off" });
    Ok(guard.silent_mode())
}

#[tauri::command]
fn get_chat_evidence(state: tauri::State<Arc<SharedSyncState>>) -> bool {
    state.lock().unwrap().chat_evidence()
}

#[tauri::command]
fn set_chat_evidence(
    enabled: bool,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<bool, String> {
    let mut guard = state.lock().unwrap();
    guard.set_chat_evidence(enabled)?;
    guard.record_audit("chat_evidence.set", if enabled { "on" } else { "off" });
    Ok(guard.chat_evidence())
}

#[tauri::command]
fn wipe_chat_evidence(state: tauri::State<Arc<SharedSyncState>>) -> Result<u64, String> {
    let mut guard = state.lock().unwrap();
    let cutoff = guard.wipe_chat_evidence()?;
    guard.record_audit("chat_evidence.wipe", &cutoff.to_string());
    Ok(cutoff)
}

#[tauri::command]
fn get_message_content_consent(state: tauri::State<Arc<SharedSyncState>>) -> bool {
    state.lock().unwrap().message_content_consent()
}

#[tauri::command]
fn set_message_content_consent(
    enabled: bool,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<bool, String> {
    let mut guard = state.lock().unwrap();
    guard.set_message_content_consent(enabled)?;
    guard.record_audit("message_content.set", if enabled { "on" } else { "off" });
    Ok(guard.message_content_consent())
}

#[tauri::command]
fn request_message_content(
    device: String,
    kind: String,
    record_id: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<opg_core::events::content::ContentRequest, String> {
    let kind = match kind.as_str() {
        "sms" => opg_core::events::content::ContentKind::Sms,
        "notification" => opg_core::events::content::ContentKind::Notification,
        _ => return Err("Unknown content kind.".into()),
    };
    let mut guard = state.lock().unwrap();
    let request = guard.request_content(&device, kind, &record_id)?;
    guard.record_audit("content.request", &request.id);
    Ok(request)
}

/// Returns the revealed body once, then drops it from memory.
#[tauri::command]
fn take_content_result(
    id: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Option<opg_core::events::content::ContentResult> {
    state.lock().unwrap().take_content_result(&id)
}

#[tauri::command]
fn get_remote_session_consent(state: tauri::State<Arc<SharedSyncState>>) -> bool {
    state.lock().unwrap().remote_session_consent()
}

#[tauri::command]
fn set_remote_session_consent(
    enabled: bool,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<bool, String> {
    let mut guard = state.lock().unwrap();
    guard.set_remote_session_consent(enabled)?;
    guard.record_audit("remote_session.set", if enabled { "on" } else { "off" });
    Ok(guard.remote_session_consent())
}

#[tauri::command]
fn start_remote_session(
    device: String,
    kind: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<opg_core::events::remote::RemoteRequest, String> {
    let mut guard = state.lock().unwrap();
    let request = guard.start_remote_session(&device, &kind)?;
    guard.record_audit("remote.start", &format!("{device} {kind}"));
    Ok(request)
}

#[tauri::command]
fn stop_remote_session(state: tauri::State<Arc<SharedSyncState>>) -> Result<(), String> {
    let mut guard = state.lock().unwrap();
    guard.stop_remote_session()?;
    guard.record_audit("remote.stop", "by parent");
    Ok(())
}

#[tauri::command]
fn take_remote_frame(
    id: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Option<opg_core::events::remote::RemoteFrame> {
    state.lock().unwrap().take_remote_frame(&id)
}

#[tauri::command]
fn get_audit_log(
    limit: u32,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Vec<opg_core::events::audit::AuditEntry> {
    state.lock().unwrap().audit_log.recent(limit as usize)
}

#[tauri::command]
fn get_retention_days(
    kind: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<u32, String> {
    let kind = opg_core::RecordKind::parse(&kind).ok_or("Unknown record kind.")?;
    state.lock().unwrap().retention_days(kind)
}

#[tauri::command]
fn set_retention_days(
    kind: String,
    days: u32,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    let kind = opg_core::RecordKind::parse(&kind).ok_or("Unknown record kind.")?;
    let mut guard = state.lock().unwrap();
    guard.set_retention_days(kind, days)?;
    guard.record_audit("retention.set", &format!("{}={} days", kind.as_str(), days));
    Ok(())
}

/// Deletes every stored record. The page must export first; there is no undo.
#[tauri::command]
fn delete_all_records(state: tauri::State<Arc<SharedSyncState>>) -> Result<u64, String> {
    let mut guard = state.lock().unwrap();
    let removed = guard.delete_all_records()?;
    guard.record_audit("records.delete_all", &format!("deleted {removed} records"));
    Ok(removed)
}

#[tauri::command]
fn prune_records(state: tauri::State<Arc<SharedSyncState>>) -> Result<u64, String> {
    state.lock().unwrap().prune_records()
}

#[tauri::command]
fn set_time_limits(
    limits: HashMap<String, u64>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().set_time_limits(limits)
}

#[tauri::command]
fn list_records(
    kind: opg_core::RecordKind,
    from_ms: u64,
    to_ms: u64,
    limit: u32,
    offset: u32,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<Vec<opg_core::Record>, String> {
    state
        .lock()
        .unwrap()
        .records(kind, from_ms, to_ms, limit, offset)
}

#[tauri::command]
fn write_records(
    records: Vec<opg_core::RecordInput>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().write_records(records)
}

#[tauri::command]
fn export_state(
    path: String,
    passphrase: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().export_state(path, passphrase)
}

#[tauri::command]
fn import_state(
    path: String,
    passphrase: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<opg_core::ImportReport, String> {
    state.lock().unwrap().import_state(path, passphrase)
}

#[tauri::command]
fn get_weekly_report(token: String, state: tauri::State<Arc<SharedSyncState>>) -> WeeklyUsage {
    state
        .lock()
        .unwrap()
        .weekly_usage
        .get(&token)
        .cloned()
        .unwrap_or_default()
}

#[tauri::command]
fn get_comms(token: String, state: tauri::State<Arc<SharedSyncState>>) -> Comms {
    state
        .lock()
        .unwrap()
        .comms
        .get(&token)
        .cloned()
        .unwrap_or_default()
}

#[tauri::command]
fn get_zones(state: tauri::State<Arc<SharedSyncState>>) -> Vec<Zone> {
    state.lock().unwrap().zones.clone()
}

#[tauri::command]
fn set_zones(zones: Vec<Zone>, state: tauri::State<Arc<SharedSyncState>>) -> Result<(), String> {
    state.lock().unwrap().set_zones(zones)
}

#[tauri::command]
fn get_geofence_events(state: tauri::State<Arc<SharedSyncState>>) -> Vec<GeofenceEvent> {
    state.lock().unwrap().geofence_events.clone()
}

#[tauri::command]
fn get_emergency_contact(state: tauri::State<Arc<SharedSyncState>>) -> String {
    state.lock().unwrap().emergency_contact.clone()
}

#[tauri::command]
fn set_emergency_contact(
    number: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    state.lock().unwrap().set_emergency_contact(number)
}

#[tauri::command]
fn get_sos_alerts(state: tauri::State<Arc<SharedSyncState>>) -> Vec<SosAlert> {
    state.lock().unwrap().sos_alerts.clone()
}

#[tauri::command]
fn dismiss_sos(id: String, state: tauri::State<Arc<SharedSyncState>>) -> Result<(), String> {
    state.lock().unwrap().dismiss_sos(&id);
    Ok(())
}

#[tauri::command]
fn list_domain_history(
    token: Option<String>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Vec<DomainEntry> {
    state.lock().unwrap().domain_history(token.as_deref())
}

#[tauri::command]
fn get_notifications(
    token: Option<String>,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Vec<NotificationEntry> {
    state.lock().unwrap().notification_summary(token.as_deref())
}

#[tauri::command]
fn delete_domain_entry(
    id: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<bool, String> {
    state.lock().unwrap().delete_domain_entry(&id)
}

#[tauri::command]
fn clear_domain_history(
    token: String,
    state: tauri::State<Arc<SharedSyncState>>,
) -> Result<u64, String> {
    state.lock().unwrap().clear_domain_history(&token)
}

#[tauri::command]
fn list_device_status(state: tauri::State<Arc<SharedSyncState>>) -> Vec<DeviceStatus> {
    state.lock().unwrap().statuses.values().cloned().collect()
}

#[tauri::command]
fn unpair_device(
    token: String,
    pairing: tauri::State<Arc<SharedPairingState>>,
    sync: tauri::State<Arc<SharedSyncState>>,
    lock: tauri::State<SharedLock>,
) -> Result<bool, String> {
    require_reauth(&lock, "unpair_device")?;
    let removed = pairing.lock().unwrap().unpair(&token)?;
    let mut guard = sync.lock().unwrap();
    guard.statuses.remove(&token);
    // Third parties' numbers and what the child read: gone once the parent unpairs the phone.
    guard.forget_device_logs(&token);
    Ok(removed)
}

type SharedLock = Mutex<DashboardLock>;
/// Peran perangkat orang tua yang sedang memakai dashboard ini.
/// Default pemilik agar perangkat lama tetap bisa dipakai.
type SharedParentRole = Arc<Mutex<opg_core::roles::Role>>;

/// Tolak aksi sensitif bila passphrase belum dimasukkan ulang.
fn require_reauth(lock: &tauri::State<SharedLock>, command: &str) -> Result<(), String> {
    if !lock::command_needs_reauth(command) {
        return Ok(());
    }
    if lock.lock().unwrap().is_reauthenticated(pairing::now_secs()) {
        Ok(())
    } else {
        Err("reauth_required".to_string())
    }
}

#[tauri::command]
fn reauth_dashboard(
    passphrase: String,
    lock: tauri::State<SharedLock>,
    sync: tauri::State<Arc<SharedSyncState>>,
) -> Result<(), String> {
    let result = lock
        .lock()
        .unwrap()
        .reauth(&passphrase, pairing::now_secs());
    if result.is_err() {
        sync.lock()
            .unwrap()
            .record_audit("auth.reauth_fail", "wrong passphrase");
    }
    result
}

#[derive(Serialize)]
struct ReportDiagnosticView {
    index: usize,
    key: String,
    value: String,
}

#[derive(Serialize)]
struct ReportReply {
    subject: String,
    body_summary: String,
    body_full: String,
    attachment_name: String,
    needs_attachment: bool,
    diagnostics: Vec<ReportDiagnosticView>,
}

#[derive(serde::Deserialize)]
struct ReportDraftArgs {
    kind: String,
    observed: String,
    expected: String,
    steps: String,
    impact: String,
    language: String,
    excluded: Vec<usize>,
}

/// Susun laporan terredaksi. Logika ada di `opg-core`; perintah ini hanya
/// menyediakan diagnostik platform dan meneruskan hasilnya ke UI.
#[tauri::command]
fn build_report(
    sync: tauri::State<'_, Arc<SharedSyncState>>,
    draft: ReportDraftArgs,
) -> Result<ReportReply, String> {
    let ReportDraftArgs {
        kind,
        observed,
        expected,
        steps,
        impact,
        language,
        excluded,
    } = draft;
    let diagnostics = dashboard_diagnostics(&sync);
    let selected = diagnostics
        .iter()
        .enumerate()
        .filter(|(index, _)| !excluded.contains(index))
        .map(|(_, item)| item.clone())
        .collect();
    let input = opg_core::ReportInput {
        draft: opg_core::ReportDraft {
            kind: match kind.as_str() {
                "feature" => opg_core::ReportKind::Feature,
                "data" => opg_core::ReportKind::DataError,
                "other" => opg_core::ReportKind::Other,
                _ => opg_core::ReportKind::Bug,
            },
            observed,
            expected,
            steps,
            impact: match impact.as_str() {
                "blocked" => opg_core::ReportImpact::Blocked,
                "minor" => opg_core::ReportImpact::Minor,
                _ => opg_core::ReportImpact::Annoying,
            },
        },
        diagnostics: selected,
        language: match language.as_str() {
            "en" => opg_core::ReportLanguage::En,
            "ms-MY" => opg_core::ReportLanguage::MsMy,
            _ => opg_core::ReportLanguage::Id,
        },
        generated_at_ms: now_ms(),
    };
    let rendered = opg_core::build_report(input).map_err(|error| error.to_string())?;
    Ok(ReportReply {
        subject: rendered.subject,
        body_summary: rendered.body_summary,
        body_full: rendered.body_full,
        attachment_name: rendered.attachment_name,
        needs_attachment: rendered.needs_attachment,
        diagnostics: diagnostics
            .iter()
            .enumerate()
            .map(|(index, item)| ReportDiagnosticView {
                index,
                key: format!("{:?}", item.key),
                value: item.value.clone(),
            })
            .collect(),
    })
}

fn dashboard_diagnostics(sync: &SharedSyncState) -> Vec<opg_core::DiagnosticItem> {
    let (paired_devices, rules_version, last_error) = {
        let guard = sync.lock().unwrap();
        let version = guard
            .statuses
            .values()
            .map(|status| status.rules_version)
            .max()
            .unwrap_or(0);
        (guard.statuses.len(), version, guard.last_error.clone())
    };
    let mut items = vec![
        opg_core::DiagnosticItem {
            key: opg_core::DiagnosticKey::AppVersion,
            value: env!("CARGO_PKG_VERSION").to_string(),
        },
        opg_core::DiagnosticItem {
            key: opg_core::DiagnosticKey::Platform,
            value: format!("{} ({})", std::env::consts::OS, std::env::consts::ARCH),
        },
        opg_core::DiagnosticItem {
            key: opg_core::DiagnosticKey::PairingStatus,
            value: if paired_devices == 0 {
                "unpaired".to_string()
            } else {
                format!("paired_devices={paired_devices}")
            },
        },
    ];
    if rules_version > 0 {
        items.push(opg_core::DiagnosticItem {
            key: opg_core::DiagnosticKey::RulesVersion,
            value: rules_version.to_string(),
        });
    }
    if let Some((code, at)) = last_error {
        items.push(opg_core::DiagnosticItem {
            key: opg_core::DiagnosticKey::LastError,
            value: format!("{code} @ {at}"),
        });
    }
    items
}

fn now_ms() -> i64 {
    std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|duration| duration.as_millis() as i64)
        .unwrap_or(0)
}

#[tauri::command]
fn lock_status(lock: tauri::State<SharedLock>) -> LockStatus {
    lock.lock().unwrap().status(pairing::now_secs())
}

#[tauri::command]
fn create_passphrase(passphrase: String, lock: tauri::State<SharedLock>) -> Result<(), String> {
    lock.lock().unwrap().create(&passphrase)
}

#[tauri::command]
fn unlock_dashboard(passphrase: String, lock: tauri::State<SharedLock>) -> Result<(), String> {
    lock.lock()
        .unwrap()
        .unlock(&passphrase, pairing::now_secs())
}

#[tauri::command]
fn lock_dashboard(lock: tauri::State<SharedLock>, state: tauri::State<Arc<SharedSyncState>>) {
    lock.lock().unwrap().lock();
    state.lock().unwrap().drop_content_access();
}

#[tauri::command]
fn recovery_status(lock: tauri::State<SharedLock>) -> bool {
    lock.lock().unwrap().recovery_available()
}

#[tauri::command]
fn create_recovery_code(lock: tauri::State<SharedLock>) -> Result<String, String> {
    require_reauth(&lock, "create_recovery_code")?;
    lock.lock().unwrap().create_recovery()
}

#[tauri::command]
fn recover_dashboard(
    code: String,
    new_passphrase: String,
    lock: tauri::State<SharedLock>,
) -> Result<(), String> {
    lock.lock()
        .unwrap()
        .recover(&code, &new_passphrase, pairing::now_secs())
}

#[tauri::command]
fn change_passphrase(
    current: String,
    replacement: String,
    lock: tauri::State<SharedLock>,
) -> Result<(), String> {
    lock.lock()
        .unwrap()
        .change(&current, &replacement, pairing::now_secs())
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    with_commands(tauri::Builder::default())
        .plugin(tauri_plugin_opener::init())
        .plugin(tauri_plugin_notification::init())
        .plugin(tauri_plugin_dialog::init())
        .setup(|app| {
            let data_dir = app
                .path()
                .app_data_dir()
                .unwrap_or_else(|_| std::env::temp_dir());
            let _ = std::fs::create_dir_all(&data_dir);

            let pairing_state = Arc::new(SharedPairingState::new(pairing::load_or_init_state(
                data_dir.join("paired-devices.json"),
            )));
            let sync_state = Arc::new(SharedSyncState::new(sync::load_or_init(&data_dir)));

            app.manage(Mutex::new(DashboardLock::load(
                data_dir.join("dashboard-lock.json"),
            )));
            app.manage(pairing_state.clone());
            app.manage(sync_state.clone());
            app.manage(Arc::new(Mutex::new(opg_core::roles::Role::Owner)));
            let owner_key =
                parent::OwnerKey::load_or_create(&data_dir).map_err(std::io::Error::other)?;
            app.manage(Arc::new(owner_key));
            app.manage(Arc::new(Mutex::new(parent::ParentSessions::load(
                &data_dir,
            ))));

            let handle = app.handle().clone();
            let server_cert = cert::load_or_generate(
                &data_dir.join("sync-cert.pem"),
                &data_dir.join("sync-key.pem"),
            );
            app.manage(cert::CertPin(cert::display_fingerprint(&server_cert.certificate)));
            std::thread::spawn(move || {
                pairing::run_server(pairing_state, sync_state, server_cert, move |alert| {
                    // A refused notification (e.g. alerts turned off) must not stop the sync server.
                    let _ = handle
                        .notification()
                        .builder()
                        .title("Pagari Saja")
                        .body(alert)
                        .show();
                })
            });
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("error while running tauri application");
}

/// The one place the app gets its commands, shared with the tests so they check what runs.
fn with_commands<R: tauri::Runtime>(builder: tauri::Builder<R>) -> tauri::Builder<R> {
    builder.invoke_handler(gated)
}

/// sec3: every command passes here, so a new one is guarded without anyone remembering to.
fn gated<R: tauri::Runtime>(invoke: tauri::ipc::Invoke<R>) -> bool {
    let unlocked = invoke
        .message
        .webview()
        .try_state::<SharedLock>()
        .is_some_and(|lock| lock.lock().unwrap().is_unlocked());
    if !lock::command_allowed(invoke.message.command(), unlocked) {
        invoke.resolver.reject("The dashboard is locked.");
        return true;
    }
    // Satu gerbang untuk semua perintah sensitif: daftar di lock.rs, bukan ingatan pemanggil.
    let reauth_ok = invoke
        .message
        .webview()
        .try_state::<SharedLock>()
        .is_none_or(|lock| {
            let guard = lock.lock().unwrap();
            !lock::command_needs_reauth(invoke.message.command())
                || guard.is_reauthenticated(pairing::now_secs())
        });
    if !reauth_ok {
        invoke.resolver.reject("reauth_required");
        return true;
    }
    let role = invoke
        .message
        .webview()
        .try_state::<SharedParentRole>()
        .map(|role| *role.lock().unwrap())
        // Gagal tertutup: state peran yang hilang tidak boleh memberi Owner.
        .unwrap_or(opg_core::roles::Role::Viewer);
    if !access::command_allowed(invoke.message.command(), role) {
        invoke.resolver.reject("This role cannot run this command.");
        return true;
    }
    commands(invoke)
}

fn commands<R: tauri::Runtime>(invoke: tauri::ipc::Invoke<R>) -> bool {
    let handler: fn(tauri::ipc::Invoke<R>) -> bool = tauri::generate_handler![
        lock_status,
        build_report,
        create_passphrase,
        unlock_dashboard,
        lock_dashboard,
        reauth_dashboard,
        change_passphrase,
        recovery_status,
        create_recovery_code,
        recover_dashboard,
        get_pairing_info,
        new_pairing_code,
        accept_invite_uri,
        accept_invite_manual,
        create_parent_invite,
        connect_parent_invite,
        list_parent_grants,
        revoke_parent_device,
        set_remote_config,
        list_paired_devices,
        get_blocked_apps,
        get_device_rules,
        set_device_rules,
        set_blocked_apps,
        get_blocked_domains,
        set_blocked_domains,
        list_apps,
        list_custom_apps,
        save_custom_app,
        delete_custom_app,
        get_app_selection,
        set_app_selection,
        export_app_catalog,
        import_app_catalog,
        preview_filter_import,
        apply_filter_import,
        rules_payload_size,
        list_filter_subscriptions,
        set_filter_subscription_enabled,
        delete_filter_subscription,
        get_keywords,
        set_keywords,
        get_keyword_alerts,
        get_capabilities,
        set_capability,
        get_call_rules,
        set_call_rules,
        get_downtime,
        set_downtime,
        get_focus_session,
        start_focus_session,
        stop_focus_session,
        get_always_allowed,
        set_always_allowed,
        get_time_limits,
        set_time_limits,
        get_app_exceptions,
        grant_app_exception,
        clear_app_exceptions,
        get_exception_requests,
        decide_exception_request,
        get_retention_days,
        set_retention_days,
        get_audit_log,
        get_silent_mode,
        set_silent_mode,
        get_chat_evidence,
        set_chat_evidence,
        wipe_chat_evidence,
        get_message_content_consent,
        set_message_content_consent,
        request_message_content,
        take_content_result,
        get_remote_session_consent,
        set_remote_session_consent,
        start_remote_session,
        stop_remote_session,
        take_remote_frame,
        list_location_history,
        get_data_usage,
        get_blocked_categories,
        clear_location_history,
        delete_all_records,
        prune_records,
        list_records,
        write_records,
        export_state,
        import_state,
        get_weekly_report,
        get_comms,
        get_zones,
        set_zones,
        get_geofence_events,
        get_emergency_contact,
        set_emergency_contact,
        get_sos_alerts,
        dismiss_sos,
        list_domain_history,
        get_notifications,
        delete_domain_entry,
        clear_domain_history,
        list_device_status,
        unpair_device,
        e2e::e2e_pairing_code,
        e2e::e2e_pair_selftest,
        e2e::e2e_session_selftest,
        e2e::e2e_tcp_selftest,
        e2e::e2e_mdns_browse_once
    ];
    handler(invoke)
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::{json, Value};
    use tauri::test::{
        get_ipc_response, mock_builder, mock_context, noop_assets, MockRuntime, INVOKE_KEY,
    };

    fn call(
        webview: &tauri::WebviewWindow<MockRuntime>,
        cmd: &str,
        body: Value,
    ) -> Result<Value, Value> {
        get_ipc_response(
            webview,
            tauri::webview::InvokeRequest {
                cmd: cmd.into(),
                callback: tauri::ipc::CallbackFn(0),
                error: tauri::ipc::CallbackFn(1),
                url: "tauri://localhost".parse().unwrap(),
                body: tauri::ipc::InvokeBody::Json(body),
                headers: Default::default(),
                invoke_key: INVOKE_KEY.to_string(),
            },
        )
        .map(|reply| reply.deserialize::<Value>().unwrap())
    }

    #[test]
    fn a_locked_dashboard_answers_only_the_lock_screen() {
        let dir = std::env::temp_dir().join(format!("opg-gate-test-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        std::fs::create_dir_all(&dir).unwrap();
        let app = with_commands(mock_builder())
            .build(mock_context(noop_assets()))
            .unwrap();
        app.manage(Mutex::new(DashboardLock::load(
            dir.join("dashboard-lock.json"),
        )));
        app.manage(Arc::new(SharedPairingState::new(
            pairing::load_or_init_state(dir.join("paired-devices.json")),
        )));
        app.manage(Arc::new(SharedSyncState::new(sync::load_or_init(&dir))));
        let webview = tauri::WebviewWindowBuilder::new(&app, "main", Default::default())
            .build()
            .unwrap();
        let locked = Err(json!("The dashboard is locked."));

        assert_eq!(call(&webview, "list_paired_devices", json!({})), locked);
        assert_eq!(call(&webview, "get_pairing_info", json!({})), locked);
        assert!(call(&webview, "lock_status", json!({})).is_ok());
        assert!(call(
            &webview,
            "create_passphrase",
            json!({ "passphrase": "correct horse" })
        )
        .is_ok());
        assert_eq!(
            call(&webview, "list_paired_devices", json!({})),
            Ok(json!([]))
        );

        assert!(call(&webview, "lock_dashboard", json!({})).is_ok());
        assert_eq!(call(&webview, "list_paired_devices", json!({})), locked);
        assert!(call(
            &webview,
            "unlock_dashboard",
            json!({ "passphrase": "wrong one" })
        )
        .is_err());
        assert_eq!(call(&webview, "list_paired_devices", json!({})), locked);
        assert!(call(
            &webview,
            "unlock_dashboard",
            json!({ "passphrase": "correct horse" })
        )
        .is_ok());
        assert_eq!(
            call(&webview, "list_paired_devices", json!({})),
            Ok(json!([]))
        );
    }

    #[test]
    fn blocked_package_exception_requests_are_refused_over_ipc() {
        let mut suffix = [0u8; 8];
        getrandom::fill(&mut suffix).expect("OS RNG unavailable");
        let tag: String = suffix.iter().map(|byte| format!("{byte:02x}")).collect();
        let dir = std::env::temp_dir().join(format!(
            "opg-ipc-exception-blocked-{}-{tag}",
            std::process::id()
        ));
        std::fs::create_dir(&dir).unwrap();
        let mut sync_state = sync::load_or_init(&dir);
        sync_state
            .set_blocked_packages(vec!["com.block".into()])
            .unwrap();
        sync_state.record_exception_requests(
            "tok",
            vec![
                ExceptionRequest {
                    token: String::new(),
                    id: "req-block".into(),
                    package: "com.block".into(),
                    reason: "blocked_package".into(),
                    time_ms: 100,
                },
                ExceptionRequest {
                    token: String::new(),
                    id: "req-game".into(),
                    package: "com.game".into(),
                    reason: "time_limit_exceeded".into(),
                    time_ms: 200,
                },
            ],
        );
        let app = with_commands(mock_builder())
            .build(mock_context(noop_assets()))
            .unwrap();
        app.manage(Mutex::new(DashboardLock::load(
            dir.join("dashboard-lock.json"),
        )));
        app.manage(Arc::new(SharedPairingState::new(
            pairing::load_or_init_state(dir.join("paired-devices.json")),
        )));
        app.manage(Arc::new(SharedSyncState::new(sync_state)));
        app.manage(Arc::new(Mutex::new(opg_core::roles::Role::Owner)));
        let webview = tauri::WebviewWindowBuilder::new(&app, "main", Default::default())
            .build()
            .unwrap();
        assert!(call(
            &webview,
            "create_passphrase",
            json!({ "passphrase": "correct horse" })
        )
        .is_ok());
        assert!(call(
            &webview,
            "reauth_dashboard",
            json!({ "passphrase": "correct horse" })
        )
        .is_ok());

        let rejection =
            json!("Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.");
        assert_eq!(
            call(
                &webview,
                "grant_app_exception",
                json!({ "package": "com.block", "minutes": 15 })
            ),
            Err(rejection.clone())
        );
        assert_eq!(
            call(&webview, "get_app_exceptions", json!({})),
            Ok(json!([]))
        );

        assert_eq!(
            call(
                &webview,
                "decide_exception_request",
                json!({ "id": "req-block", "approve": true, "minutes": 15 })
            ),
            Err(rejection)
        );
        let pending = call(&webview, "get_exception_requests", json!({})).unwrap();
        assert!(pending
            .as_array()
            .unwrap()
            .iter()
            .any(|request| request["id"] == "req-block"));
        assert_eq!(
            call(&webview, "get_app_exceptions", json!({})),
            Ok(json!([]))
        );

        assert!(call(
            &webview,
            "decide_exception_request",
            json!({ "id": "req-block", "approve": false, "minutes": 0 })
        )
        .is_ok());
        let pending = call(&webview, "get_exception_requests", json!({})).unwrap();
        assert!(!pending
            .as_array()
            .unwrap()
            .iter()
            .any(|request| request["id"] == "req-block"));

        assert!(call(
            &webview,
            "decide_exception_request",
            json!({ "id": "req-game", "approve": true, "minutes": 15 })
        )
        .is_ok());
        let exceptions = call(&webview, "get_app_exceptions", json!({})).unwrap();
        let exceptions = exceptions.as_array().unwrap();
        assert_eq!(exceptions.len(), 1);
        assert_eq!(exceptions[0]["package"], "com.game");

        let _ = std::fs::remove_dir_all(&dir);
    }

    #[test]
    fn pairing_info_reports_the_remote_key_without_exposing_it() {
        let dir = std::env::temp_dir().join(format!("opg-pairing-info-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        std::fs::create_dir_all(&dir).unwrap();
        let guard = pairing::load_or_init_state(dir.join("paired-devices.json"));
        guard
            .save_remote_config(&pairing::RemoteConfig {
                host: "100.64.0.5".into(),
                auth_key: "tskey-auth-secret".into(),
            })
            .unwrap();
        let info = pairing_info(&guard, "0123456789ab");
        assert_eq!(info.remote_host, "100.64.0.5");
        assert_eq!(info.cert_pin, "0123456789ab");
        assert!(info.remote_has_key);
        let json = serde_json::to_string(&info).unwrap();
        assert!(!json.contains("tskey-auth-secret"));
        let _ = std::fs::remove_dir_all(&dir);
    }
}
