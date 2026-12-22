//! Pairing anak↔ortu: kode 6 digit + handshake SPAKE2 (PAKE).
//!
//! Kode = password SPAKE2 → kunci bersama hanya bila kedua sisi pakai kode sama.
//! Identitas (public X25519 jangka-panjang + nama) ditukar **di bawah** kunci
//! SPAKE2 (AEAD): tag auth sekaligus mengonfirmasi kode. Kode salah → AEAD gagal
//! → `CodeMismatch`, tak pernah membocorkan kode. SPAKE2 membuat kode hanya bisa
//! ditebak *online* (dibatasi lockout di `PairingAttempts`), bukan offline.
//!
//! Modul ini MURNI (tanpa I/O): menghasilkan & mengonsumsi byte pesan. Transport
//! (TCP) yang mengantarnya ada di crate `opg-net`.

use std::collections::{HashSet, VecDeque};

use crate::audit::{AuditAction, AuditEntry, AuditResult, AuditScope};
use crate::crypto::{open_with_key, seal_with_key, KeyPair};
use crate::roles::{allowed, Action, Role};
use crate::storage::pairing_records::{ParentDeviceRecord, ParentGrantRecord};
use hkdf::Hkdf;
use rand::{rngs::OsRng, RngCore};
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use spake2::{Ed25519Group, Identity, Password, Spake2};
use zeroize::Zeroizing;

const PAIR_CHANNEL_INFO: &[u8] = b"opg-core/v1 pairing channel";
const PAIR_ID_AAD: &[u8] = b"opg-core/v1 pairing identity";
const ID_A: &[u8] = b"opg-A";
const ID_B: &[u8] = b"opg-B";
const PUBLIC_LEN: usize = 32;

/// Kode pairing 6 digit, nol di depan dipertahankan (mis. "007421").
#[uniffi::export]
pub fn generate_pairing_code() -> String {
    // 0..=999_999 seragam, tolak bias modulo.
    let n = loop {
        let v = OsRng.next_u32();
        // 4_294_000_000 adalah kelipatan 1_000_000 terbesar di bawah 2^32.
        if v < 4_294_000_000 {
            break v % 1_000_000;
        }
    };
    format!("{n:06}")
}

/// Peran handshake. A & B harus berlawanan di dua perangkat (mis. ortu=A, anak=B).
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum PairingRole {
    A,
    B,
}

#[derive(Debug, thiserror::Error, PartialEq, Eq)]
pub enum PairingError {
    #[error("pesan handshake rusak")]
    BadMessage,
    #[error("kode pairing tak cocok")]
    CodeMismatch,
    #[error("kode pairing kedaluwarsa")]
    Expired,
    #[error("kode pairing sudah dipakai")]
    AlreadyRedeemed,
    #[error("amplop undangan rusak")]
    InviteMalformed,
    #[error("amplop undangan melebihi batas")]
    InviteTooLarge,
    #[error("nonce sudah dipakai")]
    Replay,
    #[error("laporan pelepasan rusak")]
    ReleaseMalformed,
}

/// Galat laporan pelepasan untuk platform.
#[derive(Debug, thiserror::Error, PartialEq, Eq, uniffi::Error)]
pub enum ReleaseError {
    #[error("laporan pelepasan tidak valid")]
    Invalid,
}

/// Kode pairing berlaku satu kali selama 10 menit.
pub const PAIRING_TTL_MS: u64 = 10 * 60 * 1000;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum TicketState {
    Active,
    Expired,
    Redeemed,
}

/// Tiket kode sekali pakai. Satu tiket per perangkat anak; orang tua boleh
/// membuat banyak tiket berurutan untuk memasangkan beberapa anak.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PairingTicket {
    code: String,
    created_at_ms: u64,
    redeemed: bool,
}

impl PairingTicket {
    pub fn new(code: impl Into<String>, now_ms: u64) -> Self {
        Self {
            code: code.into(),
            created_at_ms: now_ms,
            redeemed: false,
        }
    }

    pub fn state(&self, now_ms: u64) -> TicketState {
        if self.redeemed {
            TicketState::Redeemed
        } else if now_ms.saturating_sub(self.created_at_ms) >= PAIRING_TTL_MS {
            TicketState::Expired
        } else {
            TicketState::Active
        }
    }

    /// Pakai kode sekali. Gagal jika kedaluwarsa, sudah dipakai, atau salah.
    pub fn redeem(&mut self, code: &str, now_ms: u64) -> Result<(), PairingError> {
        match self.state(now_ms) {
            TicketState::Redeemed => return Err(PairingError::AlreadyRedeemed),
            TicketState::Expired => return Err(PairingError::Expired),
            TicketState::Active => {}
        }
        if code != self.code {
            return Err(PairingError::CodeMismatch);
        }
        self.redeemed = true;
        Ok(())
    }
}

/// Perangkat lawan yang berhasil dipasangkan (dipercaya).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PairedPeer {
    pub public: Vec<u8>,
    pub name: String,
}

/// State setelah langkah 1 (pesan SPAKE2 terkirim), menunggu pesan SPAKE2 lawan.
pub struct PairingStarted {
    spake: Spake2<Ed25519Group>,
}

/// State setelah langkah 2 (identitas terkirim), menunggu identitas lawan.
pub struct PairingAwaitingIdentity {
    channel_key: Zeroizing<[u8; 32]>,
}

/// Langkah 1: mulai SPAKE2. Kembalikan state + pesan SPAKE2 untuk dikirim ke lawan.
pub fn pair_begin(code: &str, role: PairingRole) -> (PairingStarted, Vec<u8>) {
    let pw = Password::new(code.as_bytes());
    let (spake, msg) = match role {
        PairingRole::A => {
            Spake2::<Ed25519Group>::start_a(&pw, &Identity::new(ID_A), &Identity::new(ID_B))
        }
        PairingRole::B => {
            Spake2::<Ed25519Group>::start_b(&pw, &Identity::new(ID_A), &Identity::new(ID_B))
        }
    };
    (PairingStarted { spake }, msg)
}

/// Langkah 2: terima pesan SPAKE2 lawan → selesaikan SPAKE2, turunkan kunci kanal,
/// kirim identitas sendiri (public + nama) ter-enkripsi di bawah kunci kanal.
pub fn pair_exchange(
    started: PairingStarted,
    me: &KeyPair,
    name: &str,
    peer_spake_msg: Vec<u8>,
) -> Result<(PairingAwaitingIdentity, Vec<u8>), PairingError> {
    let spake_key = started
        .spake
        .finish(&peer_spake_msg)
        .map_err(|_| PairingError::BadMessage)?;
    let hk = Hkdf::<Sha256>::new(None, &spake_key);
    let mut channel_key = Zeroizing::new([0u8; 32]);
    hk.expand(PAIR_CHANNEL_INFO, channel_key.as_mut())
        .map_err(|_| PairingError::BadMessage)?;

    let mut payload = Vec::with_capacity(PUBLIC_LEN + name.len());
    payload.extend_from_slice(&me.public);
    payload.extend_from_slice(name.as_bytes());
    let sealed =
        seal_with_key(&channel_key, PAIR_ID_AAD, &payload).map_err(|_| PairingError::BadMessage)?;
    Ok((PairingAwaitingIdentity { channel_key }, sealed))
}

/// Langkah 3: terima identitas lawan → buka di bawah kunci kanal. Gagal buka =
/// kode tak cocok (kode salah / penyerang). Sukses = peer dipercaya.
pub fn pair_finish(
    state: PairingAwaitingIdentity,
    peer_identity_sealed: Vec<u8>,
) -> Result<PairedPeer, PairingError> {
    let payload = open_with_key(&state.channel_key, PAIR_ID_AAD, &peer_identity_sealed)
        .map_err(|_| PairingError::CodeMismatch)?;
    if payload.len() < PUBLIC_LEN {
        return Err(PairingError::BadMessage);
    }
    let (public, name) = payload.split_at(PUBLIC_LEN);
    let name = String::from_utf8(name.to_vec()).map_err(|_| PairingError::BadMessage)?;
    Ok(PairedPeer {
        public: public.to_vec(),
        name,
    })
}

/// Batas percobaan pairing (anti brute-force online kode 6 digit). Logika murni;
/// pemanggil (layer sesi/transport) yang memegang waktu & mempersist state.
const MAX_FAILS: u32 = 5;
const BASE_LOCK_MS: u64 = 30_000;

#[derive(Debug, Clone, Default, PartialEq, Eq)]
pub struct PairingAttempts {
    fails: u32,
    locked_until_ms: Option<u64>,
}

#[derive(Debug, PartialEq, Eq)]
pub enum AttemptVerdict {
    /// Boleh mencoba sekarang.
    Allow,
    /// Terkunci; sisa milidetik sampai boleh mencoba lagi.
    LockedFor(u64),
}

impl PairingAttempts {
    pub fn new() -> Self {
        Self::default()
    }

    /// Verdict untuk `now_ms` tanpa mengubah state.
    pub fn check(&self, now_ms: u64) -> AttemptVerdict {
        match self.locked_until_ms {
            Some(until) if until > now_ms => AttemptVerdict::LockedFor(until - now_ms),
            _ => AttemptVerdict::Allow,
        }
    }

    /// Catat satu percobaan gagal. Setelah `MAX_FAILS`, kunci dengan backoff
    /// berlipat (30s, 60s, 120s, …). Kembalikan verdict terkini.
    pub fn register_fail(&mut self, now_ms: u64) -> AttemptVerdict {
        self.fails = self.fails.saturating_add(1);
        if self.fails >= MAX_FAILS {
            let shift = (self.fails - MAX_FAILS).min(16);
            let lock = BASE_LOCK_MS.saturating_mul(1u64 << shift);
            self.locked_until_ms = Some(now_ms.saturating_add(lock));
        }
        self.check(now_ms)
    }

    /// Reset setelah pairing sukses.
    pub fn reset(&mut self) {
        self.fails = 0;
        self.locked_until_ms = None;
    }
}

/// Amplop undangan perangkat orang tua. Dikirim setelah tiket ditukar.
///
/// Format biner ringkas: magic, grant, alamat anak, port, dan identitas anak.
/// Kontrak: `contracts/parent-grant.md`.
pub const INVITE_MAGIC: &[u8; 8] = b"OPGINV1\0";
/// Batas amplop, termasuk grant.
pub const MAX_INVITE_BYTES: usize = 1024;
const MAX_GRANT_BYTES: usize = 768;
const MAX_CHILD_ID_BYTES: usize = 128;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct InviteEnvelope {
    /// Grant kanonik ditambah tanda tangan pemilik.
    pub grant: Vec<u8>,
    pub child_host: String,
    pub child_port: u16,
    pub child_id: String,
}

impl InviteEnvelope {
    pub fn encode(&self) -> Result<Vec<u8>, PairingError> {
        self.validate()?;
        let host = self.child_host.as_bytes();
        let child = self.child_id.as_bytes();
        let mut out = Vec::with_capacity(11 + self.grant.len() + host.len() + child.len());
        out.extend_from_slice(INVITE_MAGIC);
        out.extend_from_slice(&(self.grant.len() as u16).to_be_bytes());
        out.extend_from_slice(&self.grant);
        out.push(host.len() as u8);
        out.extend_from_slice(host);
        out.extend_from_slice(&self.child_port.to_be_bytes());
        out.push(child.len() as u8);
        out.extend_from_slice(child);
        if out.len() > MAX_INVITE_BYTES {
            return Err(PairingError::InviteTooLarge);
        }
        Ok(out)
    }

    pub fn decode(bytes: &[u8]) -> Result<Self, PairingError> {
        if bytes.len() > MAX_INVITE_BYTES {
            return Err(PairingError::InviteTooLarge);
        }
        let mut cursor = Cursor::new(bytes);
        if cursor.take(INVITE_MAGIC.len())? != INVITE_MAGIC {
            return Err(PairingError::InviteMalformed);
        }
        let grant_len = cursor.u16()? as usize;
        let grant = cursor.take(grant_len)?.to_vec();
        let host_len = cursor.u8()? as usize;
        let host = std::str::from_utf8(cursor.take(host_len)?)
            .map_err(|_| PairingError::InviteMalformed)?
            .to_string();
        let child_port = cursor.u16()?;
        let child_len = cursor.u8()? as usize;
        let child_id = std::str::from_utf8(cursor.take(child_len)?)
            .map_err(|_| PairingError::InviteMalformed)?
            .to_string();
        if !cursor.is_empty() {
            return Err(PairingError::InviteMalformed);
        }
        let value = Self {
            grant,
            child_host: host,
            child_port,
            child_id,
        };
        value.validate()?;
        Ok(value)
    }

    /// Identitas anak di amplop harus sama dengan yang ada di grant.
    pub fn matches_child(&self, child_id: &str) -> bool {
        !child_id.is_empty() && self.child_id == child_id
    }

    fn validate(&self) -> Result<(), PairingError> {
        if self.grant.is_empty()
            || self.grant.len() > MAX_GRANT_BYTES
            || !crate::pairing_qr::valid_host(&self.child_host)
            || self.child_port == 0
            || self.child_id.is_empty()
            || self.child_id.len() > MAX_CHILD_ID_BYTES
            || self.child_id.chars().any(|c| c.is_control())
        {
            return Err(PairingError::InviteMalformed);
        }
        Ok(())
    }
}

struct Cursor<'a> {
    bytes: &'a [u8],
    pos: usize,
}

impl<'a> Cursor<'a> {
    fn new(bytes: &'a [u8]) -> Self {
        Self { bytes, pos: 0 }
    }

    fn take(&mut self, len: usize) -> Result<&'a [u8], PairingError> {
        let end = self
            .pos
            .checked_add(len)
            .ok_or(PairingError::InviteMalformed)?;
        let slice = self
            .bytes
            .get(self.pos..end)
            .ok_or(PairingError::InviteMalformed)?;
        self.pos = end;
        Ok(slice)
    }

    fn u8(&mut self) -> Result<u8, PairingError> {
        Ok(self.take(1)?[0])
    }

    fn u16(&mut self) -> Result<u16, PairingError> {
        let bytes = self.take(2)?;
        Ok(u16::from_be_bytes([bytes[0], bytes[1]]))
    }

    fn is_empty(&self) -> bool {
        self.pos == self.bytes.len()
    }
}

/// Domain tanda tangan untuk aktivasi koneksi pertama.
pub const HELLO_DOMAIN: &[u8] = b"pagari-parent-hello-v1";
/// Nonce lama dibuang setelah batas ini.
pub const MAX_SEEN_NONCES: usize = 1024;

/// Hash grant kanonik tanpa tanda tangan.
pub fn grant_hash(canonical_grant_without_signature: &[u8]) -> [u8; 32] {
    let mut hasher = Sha256::new();
    hasher.update(canonical_grant_without_signature);
    hasher.finalize().into()
}

/// Pesan yang ditandatangani calon perangkat orang tua.
pub fn hello_message(child_id: &str, nonce: &[u8; 32], grant_hash: &[u8; 32]) -> Vec<u8> {
    let mut message = Vec::with_capacity(HELLO_DOMAIN.len() + 4 + child_id.len() + 64);
    message.extend_from_slice(HELLO_DOMAIN);
    message.extend_from_slice(&(child_id.len() as u32).to_be_bytes());
    message.extend_from_slice(child_id.as_bytes());
    message.extend_from_slice(nonce);
    message.extend_from_slice(grant_hash);
    message
}

/// Bukti kepemilikan kunci privat yang tercatat di grant.
pub fn verify_parent_hello(
    parent_public_key: Vec<u8>,
    child_id: &str,
    nonce: &[u8; 32],
    grant_hash: &[u8; 32],
    signature: Vec<u8>,
) -> Result<(), PairingError> {
    crate::crypto::verify_signature(
        parent_public_key,
        hello_message(child_id, nonce, grant_hash),
        signature,
    )
    .map_err(|_| PairingError::BadMessage)
}

/// Penjaga nonce agar hello yang sama tidak diulang.
#[derive(Debug, Default)]
pub struct HelloReplayGuard {
    seen: HashSet<[u8; 32]>,
    order: VecDeque<[u8; 32]>,
}

impl HelloReplayGuard {
    pub fn accept(&mut self, nonce: [u8; 32]) -> Result<(), PairingError> {
        if !self.seen.insert(nonce) {
            return Err(PairingError::Replay);
        }
        self.order.push_back(nonce);
        while self.order.len() > MAX_SEEN_NONCES {
            if let Some(old) = self.order.pop_front() {
                self.seen.remove(&old);
            }
        }
        Ok(())
    }
}

/// Status aktivasi grant pada perangkat anak.
///
/// Grant belum aktif sampai hello terbukti dan nonce baru diterima.
#[derive(Debug, Default)]
pub struct GrantActivation {
    pub activated_at_ms: Option<u64>,
    replay: HelloReplayGuard,
}

impl GrantActivation {
    pub fn is_active(&self) -> bool {
        self.activated_at_ms.is_some()
    }

    /// Aktifkan sekali. Panggilan kedua ditolak.
    pub fn activate(
        &mut self,
        parent_public_key: Vec<u8>,
        child_id: &str,
        nonce: [u8; 32],
        grant_hash: [u8; 32],
        signature: Vec<u8>,
        now_ms: u64,
    ) -> Result<(), PairingError> {
        if self.is_active() {
            return Err(PairingError::BadMessage);
        }
        verify_parent_hello(parent_public_key, child_id, &nonce, &grant_hash, signature)?;
        self.replay.accept(nonce)?;
        self.activated_at_ms = Some(now_ms);
        Ok(())
    }
}

/// Versi pesan pelepasan perangkat.
pub const RELEASE_VERSION: &str = "pagari-release-v1";
/// Batas ukuran pesan pelepasan.
pub const MAX_RELEASE_BYTES: usize = 512;

/// Alasan perangkat anak berhenti terpasang.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize, uniffi::Enum)]
#[serde(rename_all = "snake_case")]
pub enum ReleaseReason {
    OwnerRelease,
    OwnerRecover,
    ChildReset,
}

/// Pesan terakhir anak sebelum data lokal dihapus.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize, uniffi::Record)]
pub struct ReleaseReport {
    pub child_id: String,
    pub released_at_ms: u64,
    pub policy_version: u64,
    pub audit_digest: String,
    pub reason: ReleaseReason,
}

#[derive(Serialize, Deserialize)]
struct ReleaseWire {
    version: String,
    child_id: String,
    released_at_ms: u64,
    policy_version: u64,
    audit_digest: String,
    reason: ReleaseReason,
}

impl ReleaseReport {
    pub fn encode(&self) -> Result<Vec<u8>, PairingError> {
        self.validate()?;
        let wire = ReleaseWire {
            version: RELEASE_VERSION.to_string(),
            child_id: self.child_id.clone(),
            released_at_ms: self.released_at_ms,
            policy_version: self.policy_version,
            audit_digest: self.audit_digest.clone(),
            reason: self.reason,
        };
        let bytes = serde_json::to_vec(&wire).map_err(|_| PairingError::ReleaseMalformed)?;
        if bytes.len() > MAX_RELEASE_BYTES {
            return Err(PairingError::ReleaseMalformed);
        }
        Ok(bytes)
    }

    pub fn decode(bytes: &[u8]) -> Result<Self, PairingError> {
        if bytes.len() > MAX_RELEASE_BYTES {
            return Err(PairingError::ReleaseMalformed);
        }
        let wire: ReleaseWire =
            serde_json::from_slice(bytes).map_err(|_| PairingError::ReleaseMalformed)?;
        if wire.version != RELEASE_VERSION {
            return Err(PairingError::ReleaseMalformed);
        }
        let value = Self {
            child_id: wire.child_id,
            released_at_ms: wire.released_at_ms,
            policy_version: wire.policy_version,
            audit_digest: wire.audit_digest,
            reason: wire.reason,
        };
        value.validate()?;
        Ok(value)
    }

    fn validate(&self) -> Result<(), PairingError> {
        if self.child_id.is_empty()
            || self.child_id.len() > 128
            || self.child_id.chars().any(|c| c.is_control())
            || !is_hex_64(&self.audit_digest)
        {
            return Err(PairingError::ReleaseMalformed);
        }
        Ok(())
    }
}

fn is_hex_64(value: &str) -> bool {
    value.len() == 64 && value.bytes().all(|b| b.is_ascii_hexdigit())
}

fn hex(bytes: &[u8]) -> String {
    let mut out = String::with_capacity(bytes.len() * 2);
    for b in bytes {
        out.push_str(&format!("{b:02x}"));
    }
    out
}

/// Id perangkat anak yang stabil dari token.
///
/// shortcut: hash token menjadi pengganti fingerprint kunci publik sampai
/// handshake pairing menyimpan kunci anak. Naikkan saat kunci sudah tersimpan.
pub fn child_id_from_token(token: &str) -> String {
    let mut hasher = Sha256::new();
    hasher.update(b"pagari-child-id-v1");
    hasher.update(token.as_bytes());
    hex(&hasher.finalize())
}

/// Digest log audit lokal sebelum log dihapus.
pub fn audit_digest(entries: &[u8]) -> String {
    hex(&Sha256::digest(entries))
}

#[uniffi::export]
pub fn encode_release_report(report: ReleaseReport) -> Result<Vec<u8>, ReleaseError> {
    report.encode().map_err(|_| ReleaseError::Invalid)
}

#[uniffi::export]
pub fn child_id_for_token(token: String) -> String {
    child_id_from_token(&token)
}

#[uniffi::export]
pub fn digest_audit_entries(entries: Vec<u8>) -> String {
    audit_digest(&entries)
}

/// Domain tanda tangan untuk penukaran kode pemulihan.
pub const RECOVER_DOMAIN: &[u8] = b"pagari-owner-recover-v1";

/// Hash kode pemulihan. Simpan hash, bukan kode.
pub fn recovery_code_hash(code: &str) -> [u8; 32] {
    Sha256::digest(code.as_bytes()).into()
}

/// Bukti bahwa sebuah kode sudah cocok dengan hash tersimpan.
///
/// Hanya dibuat oleh [`redeem_recovery_code`], sehingga fungsi mutasi seperti
/// [`recover_owner`] tidak bisa dipanggil tanpa pemeriksaan kode lebih dulu.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct RecoveryProof {
    stored_hash: [u8; 32],
}

impl RecoveryProof {
    /// True bila bukti ini dibuat untuk hash yang sama.
    pub fn matches(&self, stored_hash: &[u8; 32]) -> bool {
        self.stored_hash == *stored_hash
    }
}

/// Cocokkan kode dengan hash tersimpan secara waktu tetap.
pub fn redeem_recovery_code(
    code: &str,
    stored_hash: &[u8; 32],
) -> Result<RecoveryProof, PairingError> {
    if code.is_empty() {
        return Err(PairingError::CodeMismatch);
    }
    let digest = recovery_code_hash(code);
    let mut diff = 0u8;
    for (a, b) in digest.iter().zip(stored_hash.iter()) {
        diff |= a ^ b;
    }
    if diff == 0 {
        Ok(RecoveryProof {
            stored_hash: *stored_hash,
        })
    } else {
        Err(PairingError::CodeMismatch)
    }
}

/// Bukti penukaran kode pemulihan oleh pemilik baru.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct OwnerRecovery {
    pub child_id: String,
    pub new_owner_public_key: Vec<u8>,
    pub redeemed_at_ms: u64,
    pub nonce: [u8; 32],
}

impl OwnerRecovery {
    /// Isi yang ditandatangani. Harus sama di semua platform.
    pub fn message(&self) -> Vec<u8> {
        let mut message =
            Vec::with_capacity(RECOVER_DOMAIN.len() + 4 + self.child_id.len() + 32 + 8 + 32);
        message.extend_from_slice(RECOVER_DOMAIN);
        message.extend_from_slice(&(self.child_id.len() as u32).to_be_bytes());
        message.extend_from_slice(self.child_id.as_bytes());
        message.extend_from_slice(&self.new_owner_public_key);
        message.extend_from_slice(&self.redeemed_at_ms.to_be_bytes());
        message.extend_from_slice(&self.nonce);
        message
    }

    /// Tanda tangan memakai kunci privat pemilik baru.
    pub fn verify(&self, signature: &[u8]) -> Result<(), PairingError> {
        if self.child_id.is_empty() || self.new_owner_public_key.len() != 32 {
            return Err(PairingError::BadMessage);
        }
        crate::crypto::verify_signature(
            self.new_owner_public_key.clone(),
            self.message(),
            signature.to_vec(),
        )
        .map_err(|_| PairingError::BadMessage)
    }
}

/// Hasil penukaran kode pemulihan.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct RecoveryResult {
    pub promoted_parent_id: String,
    pub revoked_parent_id: Option<String>,
}

/// Angkat pemilik baru dan cabut pemilik lama.
///
/// [stored_code_hash] harus hash kode pemulihan milik perangkat ini, dan
/// [proof] harus berasal dari [`redeem_recovery_code`] untuk hash itu.
/// Setelah berhasil, hash kode harus dihapus agar tidak dapat dipakai lagi.
#[allow(clippy::too_many_arguments)]
pub fn recover_owner(
    grants: &mut Vec<ParentGrantRecord>,
    recovery: &OwnerRecovery,
    signature: Vec<u8>,
    expires_at_ms: u64,
    stored_code_hash: &[u8; 32],
    proof: &RecoveryProof,
) -> Result<RecoveryResult, PairingError> {
    if !proof.matches(stored_code_hash) {
        return Err(PairingError::CodeMismatch);
    }
    recovery.verify(&signature)?;
    if expires_at_ms <= recovery.redeemed_at_ms {
        return Err(PairingError::BadMessage);
    }
    let new_key = hex(&recovery.new_owner_public_key);
    let parent_id = format!("recovered:{}", &new_key[..16]);

    let revoked_parent_id = {
        let old_owner = grants.iter_mut().find(|grant| {
            grant.child_id == recovery.child_id
                && grant.revoked_at_ms.is_none()
                && grant.role == Role::Owner
        });
        let Some(old_owner) = old_owner else {
            return Err(PairingError::BadMessage);
        };
        if old_owner.parent_id == parent_id {
            return Err(PairingError::AlreadyRedeemed);
        }
        old_owner.revoked_at_ms = Some(recovery.redeemed_at_ms);
        old_owner.parent_id.clone()
    };

    grants.push(ParentGrantRecord {
        child_id: recovery.child_id.clone(),
        parent_id: parent_id.clone(),
        role: Role::Owner,
        issued_at_ms: recovery.redeemed_at_ms,
        expires_at_ms,
        activated_at_ms: Some(recovery.redeemed_at_ms),
        revoked_at_ms: None,
        owner_signature: hex(&signature),
    });
    Ok(RecoveryResult {
        promoted_parent_id: parent_id,
        revoked_parent_id: Some(revoked_parent_id),
    })
}

/// Domain tanda tangan pencabutan perangkat orang tua.
pub const REVOKE_PARENT_DOMAIN: &[u8] = b"pagari-parent-revoke-v1";

/// Entri audit untuk aksi grant. Selalu terikat satu anak.
pub fn parent_audit(action: AuditAction, actor_id: &str, child_id: &str, at_ms: u64) -> AuditEntry {
    AuditEntry {
        at_ms,
        actor_id: actor_id.to_string(),
        action,
        result: AuditResult::Accepted,
        scope: AuditScope::Device,
        device_id: Some(child_id.to_string()),
        reason: None,
    }
}

/// Perintah orang tua hanya sah bila perangkat, grant, dan peran masih aktif.
pub fn parent_may_act(
    device: &ParentDeviceRecord,
    grant: &ParentGrantRecord,
    action: Action,
    now_ms: u64,
) -> bool {
    device.revoked_at_ms.is_none()
        && device.parent_id == grant.parent_id
        && grant.revoked_at_ms.is_none()
        && grant.activated_at_ms.is_some()
        && now_ms < grant.expires_at_ms
        && allowed(grant.role, action)
}

/// Pencabutan satu perangkat orang tua, ditandatangani pemilik.
/// Pesan mengikuti `contracts/parent-grant.md`:
/// domain || child_id(32) || parent_public_key(32) || revoked_at(8) || nonce(16).
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ParentRevocation {
    pub child_id: Vec<u8>,
    pub parent_public_key: Vec<u8>,
    pub revoked_at_ms: u64,
    pub nonce: [u8; 16],
}

impl ParentRevocation {
    /// Isi yang ditandatangani. Harus sama di semua platform.
    pub fn message(&self) -> Vec<u8> {
        let mut message = Vec::with_capacity(REVOKE_PARENT_DOMAIN.len() + 88);
        message.extend_from_slice(REVOKE_PARENT_DOMAIN);
        message.extend_from_slice(&self.child_id);
        message.extend_from_slice(&self.parent_public_key);
        message.extend_from_slice(&self.revoked_at_ms.to_be_bytes());
        message.extend_from_slice(&self.nonce);
        message
    }

    pub fn verify(&self, owner_public_key: &[u8], signature: &[u8]) -> Result<(), PairingError> {
        if self.child_id.len() != 32 || self.parent_public_key.len() != 32 {
            return Err(PairingError::BadMessage);
        }
        crate::crypto::verify_signature(
            owner_public_key.to_vec(),
            self.message(),
            signature.to_vec(),
        )
        .map_err(|_| PairingError::BadMessage)
    }

    /// Cabut perangkat dan semua grant-nya pada anak ini.
    /// Pemilik terakhir tidak boleh dicabut; pakai pemulihan atau angkat pemilik baru.
    /// Tanda tangan pemilik diverifikasi di sini, bukan oleh pemanggil.
    pub fn apply(
        &self,
        owner_public_key: &[u8],
        signature: &[u8],
        actor_id: &str,
        device: &mut ParentDeviceRecord,
        grants: &mut [ParentGrantRecord],
    ) -> Result<AuditEntry, PairingError> {
        self.verify(owner_public_key, signature)?;
        if device.public_key != hex(&self.parent_public_key) {
            return Err(PairingError::BadMessage);
        }
        let child_id = hex(&self.child_id);
        let is_owner = grants.iter().any(|grant| {
            grant.child_id == child_id
                && grant.parent_id == device.parent_id
                && grant.role == Role::Owner
                && grant.revoked_at_ms.is_none()
        });
        let another_owner = grants.iter().any(|grant| {
            grant.child_id == child_id
                && grant.parent_id != device.parent_id
                && grant.role == Role::Owner
                && grant.revoked_at_ms.is_none()
        });
        if is_owner && !another_owner {
            return Err(PairingError::BadMessage);
        }
        device.revoked_at_ms = Some(self.revoked_at_ms);
        for grant in grants
            .iter_mut()
            .filter(|grant| grant.child_id == child_id && grant.parent_id == device.parent_id)
        {
            if grant.revoked_at_ms.is_none() {
                grant.revoked_at_ms = Some(self.revoked_at_ms);
            }
        }
        Ok(parent_audit(
            AuditAction::GrantRevoke,
            actor_id,
            &child_id,
            self.revoked_at_ms,
        ))
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::crypto::generate_keypair;

    #[test]
    fn selalu_enam_digit() {
        let mut saw_leading_zero = false;
        for _ in 0..2_000 {
            let kode = generate_pairing_code();
            assert_eq!(kode.len(), 6, "kode = {kode}");
            assert!(kode.chars().all(|c| c.is_ascii_digit()), "kode = {kode}");
            // kontrak {n:06}: nilai tetap <= 999_999, nol-depan dipertahankan.
            let v: u32 = kode.parse().expect("kode numerik");
            assert!(v <= 999_999, "kode = {kode}");
            if kode.starts_with('0') {
                saw_leading_zero = true;
            }
        }
        // ~90% peluang per iterasi → praktis pasti; menjaga {n:06} tak diganti to_string().
        assert!(
            saw_leading_zero,
            "kode nol-depan tak pernah muncul dalam 2000 iterasi"
        );
    }

    // Jalankan dua sisi handshake di satu proses. Kembalikan hasil kedua sisi.
    fn jalankan(
        code_a: &str,
        code_b: &str,
    ) -> (
        Result<PairedPeer, PairingError>,
        Result<PairedPeer, PairingError>,
    ) {
        let ortu = generate_keypair();
        let anak = generate_keypair();
        let (sa, msg_a) = pair_begin(code_a, PairingRole::A);
        let (sb, msg_b) = pair_begin(code_b, PairingRole::B);
        let (wa, id_a) = match pair_exchange(sa, &ortu, "ortu", msg_b) {
            Ok(v) => v,
            Err(e) => return (Err(e), Err(PairingError::BadMessage)),
        };
        let (wb, id_b) = match pair_exchange(sb, &anak, "anak", msg_a) {
            Ok(v) => v,
            Err(e) => return (Err(PairingError::BadMessage), Err(e)),
        };
        // ortu membuka identitas anak; anak membuka identitas ortu.
        let pa = pair_finish(wa, id_b).inspect(|p| {
            assert_eq!(p.public, anak.public);
        });
        let pb = pair_finish(wb, id_a).inspect(|p| {
            assert_eq!(p.public, ortu.public);
        });
        (pa, pb)
    }

    #[test]
    fn pairing_sukses_kode_sama() {
        let (pa, pb) = jalankan("123456", "123456");
        assert_eq!(pa.unwrap().name, "anak");
        assert_eq!(pb.unwrap().name, "ortu");
    }

    #[test]
    fn kode_beda_gagal() {
        let (pa, pb) = jalankan("111111", "222222");
        // SPAKE2 selesai di kedua sisi, tapi kunci kanal beda → buka identitas gagal.
        assert_eq!(pa, Err(PairingError::CodeMismatch));
        assert_eq!(pb, Err(PairingError::CodeMismatch));
    }

    #[test]
    fn spake_msg_rusak_tak_pernah_sukses() {
        let ortu = generate_keypair();
        let anak = generate_keypair();
        let (sa, msg_a) = pair_begin("123456", PairingRole::A);
        let (sb, mut msg_b) = pair_begin("123456", PairingRole::B);
        msg_b[1] ^= 1; // rusak pesan SPAKE2 dari B
        match pair_exchange(sa, &ortu, "ortu", msg_b) {
            Err(_) => {} // ditolak di finish SPAKE2 — bagus
            Ok((wa, _id_a)) => {
                // Kalau lolos (point masih valid), kunci kanal pasti beda → finish gagal.
                let (_wb, id_b) = pair_exchange(sb, &anak, "anak", msg_a).unwrap();
                assert!(
                    pair_finish(wa, id_b).is_err(),
                    "tamper SPAKE2 tak boleh sukses pairing"
                );
            }
        }
    }

    #[test]
    fn identitas_rusak_gagal() {
        let ortu = generate_keypair();
        let anak = generate_keypair();
        let (sa, msg_a) = pair_begin("123456", PairingRole::A);
        let (sb, msg_b) = pair_begin("123456", PairingRole::B);
        let (wa, _id_a) = pair_exchange(sa, &ortu, "ortu", msg_b).unwrap();
        let (_wb, mut id_b) = pair_exchange(sb, &anak, "anak", msg_a).unwrap();
        let n = id_b.len() - 1;
        id_b[n] ^= 1; // rusak identitas tersegel
        assert_eq!(pair_finish(wa, id_b), Err(PairingError::CodeMismatch));
    }

    #[test]
    fn lockout_setelah_lima_gagal() {
        let mut a = PairingAttempts::new();
        assert_eq!(a.check(0), AttemptVerdict::Allow);
        // 4 gagal pertama belum mengunci.
        for _ in 0..4 {
            assert_eq!(a.register_fail(0), AttemptVerdict::Allow);
        }
        // gagal ke-5 mengunci.
        assert!(matches!(a.register_fail(0), AttemptVerdict::LockedFor(ms) if ms > 0));
        // masih terkunci sebelum waktu habis.
        assert!(matches!(
            a.check(BASE_LOCK_MS - 1),
            AttemptVerdict::LockedFor(_)
        ));
        // setelah lock lewat → boleh lagi.
        assert_eq!(a.check(BASE_LOCK_MS), AttemptVerdict::Allow);
    }

    #[test]
    fn lockout_backoff_naik_lalu_reset() {
        let mut a = PairingAttempts::new();
        for _ in 0..MAX_FAILS {
            a.register_fail(0);
        }
        let AttemptVerdict::LockedFor(first) = a.check(0) else {
            panic!("harus terkunci");
        };
        // gagal berikutnya memperpanjang lock (backoff berlipat).
        a.register_fail(0);
        let AttemptVerdict::LockedFor(second) = a.check(0) else {
            panic!("harus terkunci");
        };
        assert!(second > first, "backoff harus naik: {second} > {first}");
        // reset setelah sukses.
        a.reset();
        assert_eq!(a.check(0), AttemptVerdict::Allow);
    }

    #[test]
    fn tiket_pairing_kedaluwarsa_setelah_10_menit() {
        let mut ticket = PairingTicket::new("123456", 1_000);
        assert_eq!(ticket.state(1_000), TicketState::Active);
        assert_eq!(
            ticket.state(1_000 + PAIRING_TTL_MS - 1),
            TicketState::Active
        );
        assert_eq!(ticket.state(1_000 + PAIRING_TTL_MS), TicketState::Expired);
        assert_eq!(
            ticket.redeem("123456", 1_000 + PAIRING_TTL_MS),
            Err(PairingError::Expired)
        );
    }

    #[test]
    fn tiket_pairing_sekali_pakai() {
        let mut ticket = PairingTicket::new("123456", 0);
        assert_eq!(ticket.redeem("000000", 1), Err(PairingError::CodeMismatch));
        // kode salah tidak menghabiskan tiket.
        assert_eq!(ticket.state(2), TicketState::Active);
        ticket.redeem("123456", 2).unwrap();
        assert_eq!(ticket.state(3), TicketState::Redeemed);
        assert_eq!(
            ticket.redeem("123456", 3),
            Err(PairingError::AlreadyRedeemed)
        );
    }

    #[test]
    fn banyak_tiket_untuk_banyak_anak() {
        let mut first = PairingTicket::new("111111", 0);
        let mut second = PairingTicket::new("222222", 0);
        first.redeem("111111", 1).unwrap();
        second.redeem("222222", 1).unwrap();
        assert_eq!(first.state(2), TicketState::Redeemed);
        assert_eq!(second.state(2), TicketState::Redeemed);
    }

    fn amplop() -> InviteEnvelope {
        InviteEnvelope {
            grant: vec![7; 64],
            child_host: "192.168.1.20".into(),
            child_port: 8787,
            child_id: "c".repeat(64),
        }
    }

    #[test]
    fn amplop_undangan_bolak_balik() {
        let value = amplop();
        let bytes = value.encode().unwrap();
        assert_eq!(InviteEnvelope::decode(&bytes), Ok(value));
    }

    #[test]
    fn amplop_undangan_menolak_bentuk_rusak() {
        let value = amplop();
        let bytes = value.encode().unwrap();
        assert_eq!(
            InviteEnvelope::decode(&bytes[..bytes.len() - 1]),
            Err(PairingError::InviteMalformed)
        );
        let mut trailing = bytes.clone();
        trailing.push(0);
        assert_eq!(
            InviteEnvelope::decode(&trailing),
            Err(PairingError::InviteMalformed)
        );
        let mut magic = bytes;
        magic[0] = b'X';
        assert_eq!(
            InviteEnvelope::decode(&magic),
            Err(PairingError::InviteMalformed)
        );

        let mut no_port = amplop();
        no_port.child_port = 0;
        assert_eq!(no_port.encode(), Err(PairingError::InviteMalformed));

        assert!(value.matches_child(&value.child_id));
        assert!(!value.matches_child("d".repeat(64).as_str()));
    }

    #[test]
    fn amplop_undangan_terlalu_besar_ditolak() {
        let host = format!(
            "{}.{}.{}.{}",
            "a".repeat(63),
            "b".repeat(63),
            "c".repeat(63),
            "d".repeat(61)
        );
        let value = InviteEnvelope {
            grant: vec![7; MAX_GRANT_BYTES],
            child_host: host,
            child_port: 8787,
            child_id: "c".repeat(MAX_CHILD_ID_BYTES),
        };
        assert_eq!(value.encode(), Err(PairingError::InviteTooLarge));
    }

    #[test]
    fn hello_hanya_dari_kunci_yang_benar() {
        use ed25519_dalek::{Signer, SigningKey};
        let signing = SigningKey::from_bytes(&[7u8; 32]);
        let public = signing.verifying_key().to_bytes().to_vec();
        let nonce = [1u8; 32];
        let hash = grant_hash(b"grant");
        let signature = signing
            .sign(&hello_message("anak-1", &nonce, &hash))
            .to_bytes()
            .to_vec();
        assert_eq!(
            verify_parent_hello(public.clone(), "anak-1", &nonce, &hash, signature.clone()),
            Ok(())
        );
        assert_eq!(
            verify_parent_hello(public.clone(), "anak-2", &nonce, &hash, signature.clone()),
            Err(PairingError::BadMessage)
        );
        assert_eq!(
            verify_parent_hello(public, "anak-1", &[2u8; 32], &hash, signature),
            Err(PairingError::BadMessage)
        );
    }

    #[test]
    fn nonce_tidak_boleh_diulang() {
        let mut guard = HelloReplayGuard::default();
        assert_eq!(guard.accept([1; 32]), Ok(()));
        assert_eq!(guard.accept([1; 32]), Err(PairingError::Replay));
        assert_eq!(guard.accept([2; 32]), Ok(()));
    }

    #[test]
    fn grant_hanya_aktif_sekali() {
        use ed25519_dalek::{Signer, SigningKey};
        let signing = SigningKey::from_bytes(&[9u8; 32]);
        let public = signing.verifying_key().to_bytes().to_vec();
        let nonce = [3u8; 32];
        let hash = grant_hash(b"grant");
        let signature = signing
            .sign(&hello_message("anak", &nonce, &hash))
            .to_bytes()
            .to_vec();
        let mut activation = GrantActivation::default();
        assert!(!activation.is_active());
        assert_eq!(
            activation.activate(
                public.clone(),
                "anak",
                nonce,
                hash,
                signature.clone(),
                1_000
            ),
            Ok(())
        );
        assert!(activation.is_active());
        assert_eq!(activation.activated_at_ms, Some(1_000));
        assert_eq!(
            activation.activate(public, "anak", nonce, hash, signature, 2_000),
            Err(PairingError::BadMessage)
        );
        assert_eq!(activation.activated_at_ms, Some(1_000));
    }

    #[test]
    fn laporan_pelepasan_bolak_balik() {
        let report = ReleaseReport {
            child_id: child_id_from_token("tok"),
            released_at_ms: 5,
            policy_version: 2,
            audit_digest: audit_digest(b""),
            reason: ReleaseReason::OwnerRelease,
        };
        let bytes = report.encode().unwrap();
        assert_eq!(ReleaseReport::decode(&bytes), Ok(report));
        let mut trailing = bytes;
        trailing.push(b'x');
        assert_eq!(
            ReleaseReport::decode(&trailing),
            Err(PairingError::ReleaseMalformed)
        );
    }

    #[test]
    fn id_anak_stabil_dan_bukan_token() {
        let id = child_id_from_token("tok");
        assert_eq!(id, child_id_from_token("tok"));
        assert_ne!(id, "tok");
        assert_ne!(id, child_id_from_token("tok-2"));
        assert_eq!(id.len(), 64);
    }

    #[test]
    fn laporan_dengan_digest_rusak_ditolak() {
        let mut report = ReleaseReport {
            child_id: "anak".into(),
            released_at_ms: 1,
            policy_version: 0,
            audit_digest: audit_digest(b""),
            reason: ReleaseReason::ChildReset,
        };
        report.audit_digest = "x".into();
        assert_eq!(report.encode(), Err(PairingError::ReleaseMalformed));
    }

    fn owner_grant(parent: &str) -> ParentGrantRecord {
        ParentGrantRecord {
            child_id: "anak-1".into(),
            parent_id: parent.into(),
            role: Role::Owner,
            issued_at_ms: 1,
            expires_at_ms: 1_000,
            activated_at_ms: Some(1),
            revoked_at_ms: None,
            owner_signature: "00".into(),
        }
    }

    fn recovery(signing: &ed25519_dalek::SigningKey) -> OwnerRecovery {
        OwnerRecovery {
            child_id: "anak-1".into(),
            new_owner_public_key: signing.verifying_key().to_bytes().to_vec(),
            redeemed_at_ms: 2_000,
            nonce: [1u8; 32],
        }
    }

    fn parent_device(parent: &str) -> ParentDeviceRecord {
        ParentDeviceRecord {
            parent_id: parent.into(),
            name: "hp".into(),
            public_key: "00".repeat(32),
            created_at_ms: 1,
            revoked_at_ms: None,
        }
    }

    #[test]
    fn pencabutan_menandatangani_dan_menutup_grant() {
        use ed25519_dalek::{Signer, SigningKey};
        let signing = SigningKey::from_bytes(&[9u8; 32]);
        let child = vec![7u8; 32];
        let mut device = parent_device("ibu");
        let mut grants = vec![owner_grant("ibu"), owner_grant("ayah")];
        for grant in &mut grants {
            grant.child_id = hex(&child);
        }
        let revocation = ParentRevocation {
            child_id: child.clone(),
            parent_public_key: vec![0u8; 32],
            revoked_at_ms: 500,
            nonce: [3u8; 16],
        };
        let signature = signing.sign(&revocation.message()).to_bytes().to_vec();
        assert!(revocation
            .verify(&signing.verifying_key().to_bytes(), &signature)
            .is_ok());
        assert!(revocation
            .verify(&signing.verifying_key().to_bytes(), &[0u8; 64])
            .is_err());

        let audit = revocation
            .apply(
                &signing.verifying_key().to_bytes(),
                &signature,
                "owner",
                &mut device,
                &mut grants,
            )
            .unwrap();
        assert_eq!(audit.action, AuditAction::GrantRevoke);
        assert_eq!(device.revoked_at_ms, Some(500));
        assert_eq!(grants[0].revoked_at_ms, Some(500));
        assert_eq!(grants[1].revoked_at_ms, None);
    }

    #[test]
    fn pemilik_terakhir_tidak_boleh_dicabut() {
        let child = vec![7u8; 32];
        let mut device = parent_device("ibu");
        let mut grants = vec![owner_grant("ibu")];
        grants[0].child_id = hex(&child);
        let revocation = ParentRevocation {
            child_id: child,
            parent_public_key: vec![0u8; 32],
            revoked_at_ms: 500,
            nonce: [3u8; 16],
        };
        let signing = ed25519_dalek::SigningKey::from_bytes(&[1u8; 32]);
        use ed25519_dalek::Signer;
        let signature = signing.sign(&revocation.message()).to_bytes().to_vec();
        assert_eq!(
            revocation.apply(
                &signing.verifying_key().to_bytes(),
                &signature,
                "owner",
                &mut device,
                &mut grants,
            ),
            Err(PairingError::BadMessage)
        );
        assert_eq!(device.revoked_at_ms, None);
        assert_eq!(grants[0].revoked_at_ms, None);
    }

    #[test]
    fn pencabutan_dengan_kunci_berbeda_ditolak() {
        let mut device = parent_device("ibu");
        let mut grants = vec![owner_grant("ibu")];
        let revocation = ParentRevocation {
            child_id: vec![7u8; 32],
            parent_public_key: vec![9u8; 32],
            revoked_at_ms: 500,
            nonce: [3u8; 16],
        };
        let signing = ed25519_dalek::SigningKey::from_bytes(&[1u8; 32]);
        use ed25519_dalek::Signer;
        let signature = signing.sign(&revocation.message()).to_bytes().to_vec();
        assert_eq!(
            revocation.apply(
                &signing.verifying_key().to_bytes(),
                &signature,
                "owner",
                &mut device,
                &mut grants,
            ),
            Err(PairingError::BadMessage)
        );
    }

    #[test]
    fn perangkat_tercabut_tidak_boleh_berperintah() {
        let mut device = parent_device("ibu");
        let mut grant = owner_grant("ibu");
        assert!(parent_may_act(&device, &grant, Action::UpdatePolicy, 2));
        device.revoked_at_ms = Some(3);
        assert!(!parent_may_act(&device, &grant, Action::UpdatePolicy, 4));
        device.revoked_at_ms = None;
        grant.revoked_at_ms = Some(3);
        assert!(!parent_may_act(&device, &grant, Action::UpdatePolicy, 4));
        grant.revoked_at_ms = None;
        assert!(!parent_may_act(
            &device,
            &grant,
            Action::UpdatePolicy,
            1_000
        ));
        assert!(!parent_may_act(&device, &grant, Action::View, 1_000));
    }

    #[test]
    fn audit_grant_create_dan_owner_recover() {
        let create = parent_audit(AuditAction::GrantCreate, "owner", "anak-1", 10);
        assert_eq!(create.scope, AuditScope::Device);
        assert_eq!(create.device_id.as_deref(), Some("anak-1"));
        assert_eq!(create.validate(), Ok(()));
        let recover = parent_audit(AuditAction::OwnerRecover, "pemilik-baru", "anak-1", 20);
        assert_eq!(recover.action, AuditAction::OwnerRecover);
        assert_eq!(recover.validate(), Ok(()));
    }

    #[test]
    fn kode_pemulihan_sekali_pakai() {
        let hash = recovery_code_hash("kode-rahasia");
        assert!(redeem_recovery_code("kode-rahasia", &hash).is_ok());
        assert_eq!(
            redeem_recovery_code("salah", &hash),
            Err(PairingError::CodeMismatch)
        );
        assert_eq!(
            redeem_recovery_code("", &hash),
            Err(PairingError::CodeMismatch)
        );
    }

    #[test]
    fn pemulihan_mengangkat_pemilik_baru_dan_mencabut_lama() {
        use ed25519_dalek::{Signer, SigningKey};
        let signing = SigningKey::from_bytes(&[4u8; 32]);
        let recovery = recovery(&signing);
        let signature = signing.sign(&recovery.message()).to_bytes().to_vec();
        let mut grants = vec![owner_grant("lama")];
        let hash = recovery_code_hash("kode-rahasia");
        let proof = redeem_recovery_code("kode-rahasia", &hash).unwrap();

        let result = recover_owner(
            &mut grants,
            &recovery,
            signature.clone(),
            9_000,
            &hash,
            &proof,
        )
        .unwrap();
        assert_eq!(result.revoked_parent_id.as_deref(), Some("lama"));
        assert_eq!(grants[0].revoked_at_ms, Some(2_000));
        let promoted = grants
            .iter()
            .find(|grant| grant.parent_id == result.promoted_parent_id)
            .unwrap();
        assert_eq!(promoted.role, Role::Owner);
        assert_eq!(promoted.activated_at_ms, Some(2_000));

        assert_eq!(
            recover_owner(&mut grants, &recovery, signature, 9_000, &hash, &proof),
            Err(PairingError::AlreadyRedeemed)
        );
    }

    #[test]
    fn pemulihan_menolak_tanda_tangan_dari_kunci_lain() {
        use ed25519_dalek::{Signer, SigningKey};
        let signing = SigningKey::from_bytes(&[4u8; 32]);
        let other = SigningKey::from_bytes(&[5u8; 32]);
        let recovery = recovery(&signing);
        let signature = other.sign(&recovery.message()).to_bytes().to_vec();
        let mut grants = vec![owner_grant("lama")];
        let hash = recovery_code_hash("kode-rahasia");
        let proof = redeem_recovery_code("kode-rahasia", &hash).unwrap();
        assert_eq!(
            recover_owner(&mut grants, &recovery, signature, 9_000, &hash, &proof),
            Err(PairingError::BadMessage)
        );
        assert_eq!(grants[0].revoked_at_ms, None);
    }

    #[test]
    fn pemulihan_menolak_masa_berlaku_habis() {
        use ed25519_dalek::{Signer, SigningKey};
        let signing = SigningKey::from_bytes(&[4u8; 32]);
        let recovery = recovery(&signing);
        let signature = signing.sign(&recovery.message()).to_bytes().to_vec();
        let mut grants = vec![owner_grant("lama")];
        let hash = recovery_code_hash("kode-rahasia");
        let proof = redeem_recovery_code("kode-rahasia", &hash).unwrap();
        assert_eq!(
            recover_owner(&mut grants, &recovery, signature, 2_000, &hash, &proof),
            Err(PairingError::BadMessage)
        );
    }

    #[test]
    fn pemulihan_menolak_bukti_untuk_hash_lain() {
        use ed25519_dalek::{Signer, SigningKey};
        let signing = SigningKey::from_bytes(&[4u8; 32]);
        let recovery = recovery(&signing);
        let signature = signing.sign(&recovery.message()).to_bytes().to_vec();
        let mut grants = vec![owner_grant("lama")];
        let other = recovery_code_hash("kode-lain");
        let proof = redeem_recovery_code("kode-lain", &other).unwrap();
        assert_eq!(
            recover_owner(
                &mut grants,
                &recovery,
                signature,
                9_000,
                &recovery_code_hash("milik-perangkat"),
                &proof,
            ),
            Err(PairingError::CodeMismatch)
        );
        assert_eq!(grants[0].revoked_at_ms, None);
    }
}
