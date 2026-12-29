//! Permintaan dan hasil sesi jarak jauh.
//!
//! Media hanya dikirim setelah kredensial orang tua dan consent aktif.
//! Potongan media dibatasi ukurannya dan tidak pernah masuk audit log.

use serde::{Deserialize, Serialize};

use super::EventsError;

/// Batas satu potongan media mentah.
pub const MAX_REMOTE_FRAME_BYTES: usize = 512 * 1024;
/// Batas teks base64 untuk satu potongan.
pub const MAX_REMOTE_BASE64_LEN: usize = MAX_REMOTE_FRAME_BYTES * 4 / 3 + 4;
/// Batas umur satu permintaan sesi.
pub const MAX_REMOTE_REQUEST_MS: u64 = 5 * 60_000;

/// Jenis sesi yang dikenal.
pub const REMOTE_KINDS: &[&str] = &["camera_front", "camera_back", "microphone", "screen"];

/// Permintaan satu sesi dari orang tua ke satu perangkat.
#[derive(Serialize, Deserialize, Clone, Debug, PartialEq, Eq)]
pub struct RemoteRequest {
    pub id: String,
    pub device: String,
    pub kind: String,
    pub requested_at_ms: u64,
    pub expires_at_ms: u64,
}

impl RemoteRequest {
    pub fn new(id: &str, device: &str, kind: &str, now_ms: u64) -> Result<Self, EventsError> {
        let request = Self {
            id: id.to_string(),
            device: device.to_string(),
            kind: kind.to_string(),
            requested_at_ms: now_ms,
            expires_at_ms: now_ms.saturating_add(MAX_REMOTE_REQUEST_MS),
        };
        request.validate()?;
        Ok(request)
    }

    pub fn is_active(&self, now_ms: u64) -> bool {
        now_ms >= self.requested_at_ms && now_ms < self.expires_at_ms
    }

    pub fn validate(&self) -> Result<(), EventsError> {
        if !valid_id(&self.id) || !valid_id(&self.device) {
            return Err(EventsError::InvalidRemote);
        }
        if !REMOTE_KINDS.contains(&self.kind.as_str()) {
            return Err(EventsError::InvalidRemote);
        }
        if self.expires_at_ms <= self.requested_at_ms
            || self.expires_at_ms - self.requested_at_ms > MAX_REMOTE_REQUEST_MS
        {
            return Err(EventsError::InvalidRemote);
        }
        Ok(())
    }
}

/// Satu potongan media dari perangkat anak.
#[derive(Serialize, Deserialize, Clone, Debug, PartialEq, Eq)]
pub struct RemoteFrame {
    pub id: String,
    pub kind: String,
    pub mime: String,
    /// Base64 dari media. Tidak pernah dicatat.
    pub data: String,
    pub bytes: u64,
    /// False bila perangkat menolak atau gagal menangkap.
    #[serde(default)]
    pub ok: bool,
    /// Alasan kegagalan dari daftar tetap FR-006. Telepon lama tidak mengirimnya.
    #[serde(default, skip_serializing_if = "Option::is_none")]
    pub reason: Option<String>,
}

/// Alasan yang diakui dasbor. Nilai lain dicatat sebagai `unknown` (FR-013).
const KNOWN_REASONS: [&str; 8] = [
    "no_consent",
    "expired",
    "notifications_off",
    "channel_blocked",
    "camera_permission_denied",
    "capture_failed",
    "too_large",
    "no_pending_request",
];

impl RemoteFrame {
    pub fn new(
        id: &str,
        kind: &str,
        mime: &str,
        data: &str,
        bytes: u64,
    ) -> Result<Self, EventsError> {
        let frame = Self {
            id: id.to_string(),
            kind: kind.to_string(),
            mime: mime.to_string(),
            data: data.to_string(),
            bytes,
            ok: true,
            reason: None,
        };
        frame.validate()?;
        Ok(frame)
    }

    /// Penolakan tanpa media.
    pub fn refused(id: &str, kind: &str) -> Result<Self, EventsError> {
        let frame = Self {
            id: id.to_string(),
            kind: kind.to_string(),
            mime: String::new(),
            data: String::new(),
            bytes: 0,
            ok: false,
            reason: None,
        };
        frame.validate()?;
        Ok(frame)
    }

    pub fn validate(&self) -> Result<(), EventsError> {
        if !valid_id(&self.id) || !REMOTE_KINDS.contains(&self.kind.as_str()) {
            return Err(EventsError::InvalidRemote);
        }
        if !self.ok {
            return Ok(());
        }
        if !matches!(self.mime.as_str(), "image/jpeg" | "audio/wav" | "image/png") {
            return Err(EventsError::InvalidRemote);
        }
        if self.data.is_empty() || self.data.len() > MAX_REMOTE_BASE64_LEN {
            return Err(EventsError::InvalidRemote);
        }
        if self.bytes == 0 || self.bytes > MAX_REMOTE_FRAME_BYTES as u64 {
            return Err(EventsError::InvalidRemote);
        }
        // Base64 berpadding: panjang dan padding harus persis hasil encoding `bytes`.
        let expected = self.bytes.div_ceil(3) * 4;
        let pad = ((3 - self.bytes % 3) % 3) as usize;
        let data = self.data.as_bytes();
        let valid_chars = data
            .iter()
            .all(|b| b.is_ascii_alphanumeric() || matches!(b, b'+' | b'/' | b'='));
        let valid_padding = if pad == 0 {
            !data.contains(&b'=')
        } else {
            data.ends_with(&vec![b'='; pad]) && !data[..data.len() - pad].contains(&b'=')
        };
        if data.len() as u64 != expected || !valid_chars || !valid_padding {
            return Err(EventsError::InvalidRemote);
        }
        Ok(())
    }

    /// Ringkasan audit: id, jenis, mime, ukuran. Tanpa media.
    pub fn audit_summary(&self) -> String {
        let base = format!(
            "{} {} {} {} ok={}",
            self.id, self.kind, self.mime, self.bytes, self.ok
        );
        match &self.reason {
            Some(reason) => format!("{base} reason={}", known_reason(reason)),
            None => base,
        }
    }
}

fn known_reason(reason: &str) -> &str {
    if KNOWN_REASONS.contains(&reason) {
        reason
    } else {
        "unknown"
    }
}

fn valid_id(id: &str) -> bool {
    !id.is_empty()
        && id.len() <= 200
        && id
            .chars()
            .all(|c| c.is_ascii_alphanumeric() || c == '-' || c == '_' || c == ':' || c == '.')
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn request_expires_and_needs_a_known_kind() {
        let r = RemoteRequest::new("req_1", "dev_1", "camera_front", 1_000).unwrap();
        assert!(r.is_active(1_000));
        assert!(r.is_active(1_000 + MAX_REMOTE_REQUEST_MS - 1));
        assert!(!r.is_active(1_000 + MAX_REMOTE_REQUEST_MS));
        assert_eq!(
            RemoteRequest::new("req_1", "dev_1", "camera_side", 1_000),
            Err(EventsError::InvalidRemote)
        );
    }

    #[test]
    fn frame_is_bounded_and_audit_has_no_media() {
        let data = "A".repeat(32);
        let frame = RemoteFrame::new("req_1", "camera_front", "image/jpeg", &data, 24).unwrap();
        assert_eq!(
            frame.audit_summary(),
            "req_1 camera_front image/jpeg 24 ok=true"
        );
        assert!(!frame.audit_summary().contains(&data));
        let refused = RemoteFrame::refused("req_1", "camera_front").unwrap();
        assert!(!refused.ok);
        assert!(refused.audit_summary().contains("ok=false"));
        assert_eq!(
            RemoteFrame::new("req_1", "camera_front", "image/jpeg", &data, 0),
            Err(EventsError::InvalidRemote)
        );
        assert_eq!(
            RemoteFrame::new("req_1", "camera_front", "text/html", &data, 24),
            Err(EventsError::InvalidRemote)
        );
        let huge = "A".repeat(MAX_REMOTE_BASE64_LEN + 1);
        assert_eq!(
            RemoteFrame::new("req_1", "camera_front", "image/jpeg", &huge, 24),
            Err(EventsError::InvalidRemote)
        );
    }

    #[test]
    fn frame_size_must_match_its_base64() {
        let data = "A".repeat(32); // 32 karakter base64 = 24 byte
        assert!(RemoteFrame::new("req_1", "camera_front", "image/jpeg", &data, 24).is_ok());
        assert_eq!(
            RemoteFrame::new("req_1", "camera_front", "image/jpeg", &data, 23),
            Err(EventsError::InvalidRemote)
        );
    }
}

// Tes-dulu (045, FR-008 dan FR-013): field reason dan allowlist belum ada di implementasi.
#[cfg(test)]
mod reason_red_tests {
    use super::*;

    fn failed_frame(json_extra: &str) -> RemoteFrame {
        let json = format!(
            r#"{{"id":"f1","kind":"camera","mime":"image/jpeg","data":"AAAA","bytes":4,"ok":false{json_extra}}}"#
        );
        serde_json::from_str(&json).unwrap()
    }

    #[test]
    fn reason_is_optional_so_old_frames_still_parse() {
        let frame = failed_frame("");
        assert_eq!(frame.reason, None);
        assert!(!serde_json::to_string(&frame).unwrap().contains("reason"));

        let with_reason = failed_frame(r#","reason":"notifications_off""#);
        assert_eq!(with_reason.reason.as_deref(), Some("notifications_off"));
        assert!(with_reason
            .audit_summary()
            .ends_with("ok=false reason=notifications_off"));
    }

    #[test]
    fn audit_keeps_only_the_fixed_reason_codes() {
        let frame = failed_frame(r#","reason":"alasan bebas dari telepon""#);
        let summary = frame.audit_summary();
        assert!(summary.ends_with("ok=false reason=unknown"), "{summary}");
        assert!(!summary.contains("alasan bebas"));
    }

    #[test]
    fn audit_never_contains_the_media() {
        let frame = failed_frame(r#","reason":"capture_failed""#);
        assert!(!frame.audit_summary().contains("AAAA"));
    }
}
