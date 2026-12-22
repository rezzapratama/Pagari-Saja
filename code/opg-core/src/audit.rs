//! Entri audit untuk perubahan kebijakan, grant, dan autentikasi.
//!
//! Murni: model entri dan validasi. Penyimpanan memakai `storage`.

use serde::{Deserialize, Serialize};

/// Batas panjang aktor dan alasan agar audit tidak memuat data berlebih.
pub const MAX_ACTOR_LEN: usize = 128;
pub const MAX_REASON_LEN: usize = 200;

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum AuditAction {
    PolicyUpdate,
    GrantCreate,
    GrantRevoke,
    OwnerRecover,
    ReauthFail,
    Release,
    CommandReject,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum AuditResult {
    Accepted,
    Rejected,
    Failed,
}

/// Apakah entri terikat satu perangkat atau berlaku global.
///
/// Entri global dipakai saat pelepasan perangkat, sehingga tidak ikut
/// terhapus bersama data perangkat.
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "snake_case")]
pub enum AuditScope {
    Device,
    Global,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
pub struct AuditEntry {
    pub at_ms: u64,
    pub actor_id: String,
    pub action: AuditAction,
    pub result: AuditResult,
    pub scope: AuditScope,
    pub device_id: Option<String>,
    pub reason: Option<String>,
}

#[derive(Debug, thiserror::Error, PartialEq, Eq)]
pub enum AuditError {
    #[error("aktor audit kosong atau terlalu panjang")]
    BadActor,
    #[error("alasan audit terlalu panjang atau memuat karakter kontrol")]
    BadReason,
    #[error("entri perangkat harus menyebut id perangkat")]
    MissingDevice,
    #[error("entri global tidak boleh terikat perangkat")]
    GlobalWithDevice,
}

impl AuditEntry {
    /// Tolak entri yang tidak dapat dipercaya atau memuat data berlebih.
    pub fn validate(&self) -> Result<(), AuditError> {
        if self.actor_id.is_empty()
            || self.actor_id.len() > MAX_ACTOR_LEN
            || self.actor_id.chars().any(|c| c.is_control())
        {
            return Err(AuditError::BadActor);
        }
        if let Some(reason) = &self.reason {
            if reason.len() > MAX_REASON_LEN || reason.chars().any(|c| c.is_control()) {
                return Err(AuditError::BadReason);
            }
        }
        match self.scope {
            AuditScope::Device if self.device_id.is_none() => Err(AuditError::MissingDevice),
            AuditScope::Global if self.device_id.is_some() => Err(AuditError::GlobalWithDevice),
            _ => Ok(()),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn entry() -> AuditEntry {
        AuditEntry {
            at_ms: 1_000,
            actor_id: "parent-1".into(),
            action: AuditAction::PolicyUpdate,
            result: AuditResult::Accepted,
            scope: AuditScope::Device,
            device_id: Some("child-1".into()),
            reason: Some("batas waktu diubah".into()),
        }
    }

    #[test]
    fn entri_valid_diterima() {
        assert_eq!(entry().validate(), Ok(()));
    }

    #[test]
    fn aktor_kosong_ditolak() {
        let mut e = entry();
        e.actor_id.clear();
        assert_eq!(e.validate(), Err(AuditError::BadActor));
    }

    #[test]
    fn aktor_terlalu_panjang_ditolak() {
        let mut e = entry();
        e.actor_id = "a".repeat(MAX_ACTOR_LEN + 1);
        assert_eq!(e.validate(), Err(AuditError::BadActor));
    }

    #[test]
    fn aktor_dengan_kontrol_ditolak() {
        let mut e = entry();
        e.actor_id = "parent\n1".into();
        assert_eq!(e.validate(), Err(AuditError::BadActor));
    }

    #[test]
    fn alasan_terlalu_panjang_ditolak() {
        let mut e = entry();
        e.reason = Some("x".repeat(MAX_REASON_LEN + 1));
        assert_eq!(e.validate(), Err(AuditError::BadReason));
    }

    #[test]
    fn setiap_jenis_aksi_audit_valid() {
        for action in [
            AuditAction::PolicyUpdate,
            AuditAction::GrantCreate,
            AuditAction::GrantRevoke,
            AuditAction::OwnerRecover,
            AuditAction::ReauthFail,
            AuditAction::Release,
            AuditAction::CommandReject,
        ] {
            let entry = AuditEntry {
                at_ms: 1,
                actor_id: "parent-1".into(),
                action,
                result: AuditResult::Accepted,
                scope: AuditScope::Device,
                device_id: Some("child-1".into()),
                reason: None,
            };
            assert_eq!(entry.validate(), Ok(()), "{action:?}");
        }
    }

    #[test]
    fn cakupan_harus_konsisten() {
        let mut e = entry();
        e.device_id = None;
        assert_eq!(e.validate(), Err(AuditError::MissingDevice));
        e.scope = AuditScope::Global;
        assert_eq!(e.validate(), Ok(()));
        e.device_id = Some("child-1".into());
        assert_eq!(e.validate(), Err(AuditError::GlobalWithDevice));
    }
}
