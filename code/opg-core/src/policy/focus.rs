//! Sesi Focus Mode: validasi, sisa waktu, dan pengecualian.
//!
//! Murni tanpa Android. Ponsel memberi waktu dinding dan jam monoton;
//! sisa waktu memakai nilai terkecil agar perubahan jam tidak memperpanjang sesi.

use crate::policy::model::{FocusSession, PolicyError};

pub const MIN_FOCUS_MS: u64 = 5 * 60 * 1000;
pub const MAX_FOCUS_MS: u64 = 120 * 60 * 1000;
/// Pengingat dikirim saat sisa waktu tinggal lima menit atau kurang.
pub const REMINDER_BEFORE_MS: u64 = 5 * 60 * 1000;
/// Toleransi selisih waktu mulai dan berakhir terhadap durasi (jam perangkat).
const WINDOW_TOLERANCE_MS: u64 = 5_000;

/// Paket yang tidak pernah diblokir sesi: keselamatan dan pemulihan perangkat.
pub const FOCUS_ESSENTIAL_PACKAGES: [&str; 5] = [
    "com.android.settings",
    "com.android.dialer",
    "com.google.android.dialer",
    "com.android.emergency",
    "com.android.phone",
];

impl FocusSession {
    /// Tolak sesi yang tidak masuk akal. Aturan lama tidak berubah saat gagal.
    pub fn validate(&self) -> Result<(), PolicyError> {
        if !(MIN_FOCUS_MS..=MAX_FOCUS_MS).contains(&self.duration_ms) {
            return Err(PolicyError::InvalidValue);
        }
        if self.ends_at_ms <= self.started_at_ms {
            return Err(PolicyError::InvalidValue);
        }
        let window = self.ends_at_ms.saturating_sub(self.started_at_ms);
        if window.abs_diff(self.duration_ms) > WINDOW_TOLERANCE_MS {
            return Err(PolicyError::InvalidValue);
        }
        for package in &self.blocked_packages {
            let valid = !package.is_empty()
                && package
                    .chars()
                    .all(|c| c.is_ascii_alphanumeric() || c == '.' || c == '_');
            if !valid {
                return Err(PolicyError::InvalidValue);
            }
        }
        Ok(())
    }

    /// Sesi masih berlaku pada waktu dinding ini.
    pub fn is_active(&self, now_ms: u64) -> bool {
        now_ms < self.ends_at_ms
    }

    /// Sisa waktu: terkecil dari batas waktu dinding dan batas durasi monoton.
    pub fn remaining_ms(&self, now_ms: u64, started_elapsed_ms: u64, elapsed_now_ms: u64) -> u64 {
        let by_wall = self.ends_at_ms.saturating_sub(now_ms);
        let spent = elapsed_now_ms.saturating_sub(started_elapsed_ms);
        let by_elapsed = self.duration_ms.saturating_sub(spent);
        by_wall.min(by_elapsed)
    }

    /// Pengingat lima menit perlu dikirim tepat sekali.
    pub fn reminder_due(
        &self,
        now_ms: u64,
        started_elapsed_ms: u64,
        elapsed_now_ms: u64,
        reminder_sent: bool,
    ) -> bool {
        !reminder_sent
            && self.is_active(now_ms)
            && self.remaining_ms(now_ms, started_elapsed_ms, elapsed_now_ms) <= REMINDER_BEFORE_MS
    }

    /// Paket ini diblokir sesi. Daftar kosong berarti semua paket.
    pub fn blocks(&self, package: &str) -> bool {
        self.blocked_packages.is_empty()
            || self.blocked_packages.iter().any(|entry| entry == package)
    }
}

/// Paket yang selalu diizinkan selama sesi.
pub fn focus_exempt(package: &str, always_allowed: &[String]) -> bool {
    FOCUS_ESSENTIAL_PACKAGES.contains(&package)
        || always_allowed.iter().any(|allowed| allowed == package)
}

/// Sisa waktu sesi untuk platform. Lihat [`FocusSession::remaining_ms`].
#[uniffi::export]
pub fn focus_remaining_ms(
    session: &FocusSession,
    now_ms: u64,
    started_elapsed_ms: u64,
    elapsed_now_ms: u64,
) -> u64 {
    session.remaining_ms(now_ms, started_elapsed_ms, elapsed_now_ms)
}

/// Apakah pengingat lima menit perlu dikirim. Lihat [`FocusSession::reminder_due`].
#[uniffi::export]
pub fn focus_reminder_due(
    session: &FocusSession,
    now_ms: u64,
    started_elapsed_ms: u64,
    elapsed_now_ms: u64,
    reminder_sent: bool,
) -> bool {
    session.reminder_due(now_ms, started_elapsed_ms, elapsed_now_ms, reminder_sent)
}

/// Waktu efektif untuk penegakan.
///
/// Jam dinding dibatasi bawah oleh waktu mulai ditambah durasi monoton. Jam yang
/// dimundurkan tidak memperpanjang sesi; jam yang dimajukan tetap memotongnya.
#[uniffi::export]
pub fn focus_effective_now(
    session: &FocusSession,
    wall_now_ms: u64,
    started_elapsed_ms: u64,
    elapsed_now_ms: u64,
) -> u64 {
    let spent = elapsed_now_ms.saturating_sub(started_elapsed_ms);
    wall_now_ms.max(session.started_at_ms.saturating_add(spent))
}

/// Toleransi sebelum sesi dianggap datang terlambat.
const RECEIPT_TOLERANCE_MS: u64 = 60_000;

impl FocusSession {
    /// Sesi yang tiba terlambat (ponsel offline saat mulai) dihitung dari waktu tiba,
    /// sehingga anak mendapat durasi penuh.
    pub fn anchored_on_receipt(&self, received_at_ms: u64) -> FocusSession {
        if received_at_ms <= self.started_at_ms.saturating_add(RECEIPT_TOLERANCE_MS) {
            return self.clone();
        }
        FocusSession {
            started_at_ms: received_at_ms,
            ends_at_ms: received_at_ms.saturating_add(self.duration_ms),
            duration_ms: self.duration_ms,
            blocked_packages: self.blocked_packages.clone(),
        }
    }
}

/// Lihat [`FocusSession::anchored_on_receipt`].
#[uniffi::export]
pub fn focus_anchor_on_receipt(session: &FocusSession, received_at_ms: u64) -> FocusSession {
    session.anchored_on_receipt(received_at_ms)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn session(duration_ms: u64) -> FocusSession {
        FocusSession {
            started_at_ms: 1_000_000,
            ends_at_ms: 1_000_000 + duration_ms,
            duration_ms,
            blocked_packages: vec!["com.game".into()],
        }
    }

    #[test]
    fn valid_session_passes_and_bad_ones_fail() {
        assert_eq!(session(10 * 60_000).validate(), Ok(()));
        assert_eq!(session(60_000).validate(), Err(PolicyError::InvalidValue));
        assert_eq!(
            session(121 * 60_000).validate(),
            Err(PolicyError::InvalidValue)
        );
        let mut wrong_window = session(10 * 60_000);
        wrong_window.ends_at_ms += 60_000;
        assert_eq!(wrong_window.validate(), Err(PolicyError::InvalidValue));
        let mut bad_package = session(10 * 60_000);
        bad_package.blocked_packages = vec!["com game".into()];
        assert_eq!(bad_package.validate(), Err(PolicyError::InvalidValue));
    }

    #[test]
    fn clock_forward_shortens_and_clock_back_does_not_extend() {
        let s = session(10 * 60_000);
        let start_elapsed = 5_000;
        // Jam mundur satu jam: batas monoton tetap 10 menit.
        assert_eq!(s.remaining_ms(400_000, start_elapsed, 5_000), 10 * 60_000);
        // Jam maju melewati batas: habis.
        assert_eq!(s.remaining_ms(9_000_000, start_elapsed, 5_000), 0);
        // Waktu normal: 4 menit berjalan.
        assert_eq!(
            s.remaining_ms(
                1_000_000 + 4 * 60_000,
                start_elapsed,
                start_elapsed + 4 * 60_000
            ),
            6 * 60_000
        );
    }

    #[test]
    fn reminder_fires_once_at_five_minutes() {
        let s = session(10 * 60_000);
        let start = 7_000;
        assert!(!s.reminder_due(1_000_000 + 60_000, start, start + 60_000, false));
        assert!(s.reminder_due(1_000_000 + 5 * 60_000, start, start + 5 * 60_000, false));
        assert!(!s.reminder_due(1_000_000 + 5 * 60_000, start, start + 5 * 60_000, true));
    }

    #[test]
    fn short_session_reminds_at_once() {
        let s = session(5 * 60_000);
        assert!(s.reminder_due(1_000_000, 0, 0, false));
    }

    #[test]
    fn blocks_only_listed_packages_unless_list_empty() {
        assert!(session(10 * 60_000).blocks("com.game"));
        assert!(!session(10 * 60_000).blocks("com.other"));
        let mut all = session(10 * 60_000);
        all.blocked_packages.clear();
        assert!(all.blocks("com.other"));
    }

    #[test]
    fn essentials_and_always_allowed_stay_open() {
        let allowed = vec!["com.school".to_string()];
        assert!(focus_exempt("com.android.settings", &allowed));
        assert!(focus_exempt("com.school", &allowed));
        assert!(!focus_exempt("com.game", &allowed));
    }

    #[test]
    fn effective_now_never_moves_back_with_the_wall_clock() {
        let s = session(10 * 60_000);
        let start_wall = s.started_at_ms;
        let started_elapsed = 1_000;
        // Jam mundur satu jam: pakai waktu mulai + durasi monoton.
        assert_eq!(
            focus_effective_now(
                &s,
                start_wall.saturating_sub(3_600_000),
                started_elapsed,
                started_elapsed + 60_000
            ),
            start_wall + 60_000
        );
        // Jam maju: jam dinding menang.
        assert_eq!(
            focus_effective_now(
                &s,
                start_wall + 5 * 60_000,
                started_elapsed,
                started_elapsed + 60_000
            ),
            start_wall + 5 * 60_000
        );
    }

    #[test]
    fn a_late_session_is_anchored_to_receipt() {
        let s = session(10 * 60_000);
        // Tepat waktu: tidak berubah.
        assert_eq!(s.anchored_on_receipt(s.started_at_ms + 5_000), s);
        // Terlambat lebih dari satu menit: durasi penuh dari waktu tiba.
        let late = s.anchored_on_receipt(s.started_at_ms + 5 * 60_000);
        assert_eq!(late.started_at_ms, s.started_at_ms + 5 * 60_000);
        assert_eq!(late.ends_at_ms, late.started_at_ms + s.duration_ms);
        assert_eq!(late.blocked_packages, s.blocked_packages);
    }
}
