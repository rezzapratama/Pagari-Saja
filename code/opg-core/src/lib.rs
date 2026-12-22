//! opg-core — inti bersama Pagari Saja.
//!
//! M0 scaffold: crypto E2E (X25519 + ChaCha20-Poly1305) dan pairing.
//! Diekspos ke Kotlin/Swift via UniFFI; dipakai desktop (Tauri) sebagai crate langsung.

uniffi::setup_scaffolding!();

pub mod audit;
mod crypto;
pub mod detect;
pub mod events;
mod guardian;
pub mod location;
pub mod media;
mod pairing;
pub mod pairing_qr;
pub mod permission;
pub mod policy;
pub mod report;
pub mod roles;
mod session;
pub mod storage;
pub mod webfilter;
mod wire;

pub use crypto::{
    generate_keypair, generate_signing_keypair, open, revocation_nonce, seal, sha256_hex,
    sign_message, verify_signature, CryptoError, KeyPair, SigningKeyPair,
};
pub use guardian::{
    wipe, GuardianCredential, GuardianError, RecoveryCode, MIN_CREDENTIAL_LEN, RECOVERY_CODE_GROUPS,
};
pub use pairing::{
    audit_digest, child_id_for_token, child_id_from_token, digest_audit_entries,
    encode_release_report, generate_pairing_code, grant_hash, hello_message, pair_begin,
    pair_exchange, pair_finish, parent_audit, parent_may_act, recover_owner, recovery_code_hash,
    redeem_recovery_code, verify_parent_hello, AttemptVerdict, GrantActivation, HelloReplayGuard,
    InviteEnvelope, OwnerRecovery, PairedPeer, PairingAttempts, PairingAwaitingIdentity,
    PairingError, PairingRole, PairingStarted, PairingTicket, ParentRevocation, RecoveryResult,
    ReleaseError, ReleaseReason, ReleaseReport, TicketState, HELLO_DOMAIN, INVITE_MAGIC,
    MAX_INVITE_BYTES, MAX_RELEASE_BYTES, MAX_SEEN_NONCES, PAIRING_TTL_MS, RECOVER_DOMAIN,
    RELEASE_VERSION, REVOKE_PARENT_DOMAIN,
};
pub use pairing_qr::{parse_pair_uri, PairPurpose, PairUri, PairUriError, PAIR_URI_MAX};
pub use report::{
    build_report, DiagnosticItem, DiagnosticKey, RenderedReport, ReportDraft, ReportError,
    ReportImpact, ReportInput, ReportKind, ReportLanguage, MAX_BODY_CHARS, MAX_DIAGNOSTICS,
    MAX_DIAGNOSTIC_VALUE_CHARS, MAX_TEXT_CHARS, REPORT_SUBJECT,
};
pub use session::{
    establish_session_id, grant_consent, grant_silent_mode, revoke_silent_mode, session_nonce,
    silent_mode_active, ConsentKind, ConsentRecord, RemoteKind, RemoteOutcome, RemoteSession,
    RemoteSessionLog, Session, SessionError, MAX_REMOTE_ID_LEN, REMOTE_SESSION_MAX_MS,
};

/// True for an emergency number. The phone uses this before any fail-closed
/// default, so 112 is never rejected even when no rules are loaded.
#[uniffi::export]
pub fn is_emergency_number(number: &str) -> bool {
    policy::matcher::is_emergency(number)
}
pub use storage::{
    ImportReport, MigrationReport, Record, RecordInput, RecordKind, Report, ReportCount, Storage,
    StorageError,
};
pub use wire::{
    decode_frame, encode_frame, SyncBatch, SyncError, SyncRecord, WireError, MAX_BATCH_RECORDS,
    MAX_FRAME, SYNC_VERSION,
};
