//! Pemilihan jalur koneksi (spec 036). Keputusan dibuat di Rust; Android menjalankannya.

/// Field log yang diizinkan, dalam urutan tetap (specs/036 contracts/path-events.md).
const LOG_FIELDS: &[&str] = &["cid", "event", "result", "komponen"];

#[derive(Debug, PartialEq, Eq)]
pub enum LogError {
    /// Field di luar daftar putih. Nilainya tidak pernah ikut dicatat.
    UnknownField(String),
}

/// Membentuk satu baris log jalur. Hanya field di [`LOG_FIELDS`] yang lolos.
pub fn log_line(fields: &[(&str, &str)]) -> Result<String, LogError> {
    for (key, _) in fields {
        if !LOG_FIELDS.contains(key) {
            return Err(LogError::UnknownField((*key).to_string()));
        }
    }
    let parts: Vec<String> = LOG_FIELDS
        .iter()
        .filter_map(|name| {
            fields
                .iter()
                .find(|(key, _)| key == name)
                .map(|(key, value)| format!("{key}={value}"))
        })
        .collect();
    Ok(parts.join(" "))
}

/// Status tailnet dari shim Android (`tailnet_state` di kontrak).
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Tailnet {
    Up,
    NotReady,
    Down,
}

/// Jenis keputusan jalur (`kind` di kontrak).
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Kind {
    Lan,
    RetryLan,
    Tailscale,
    Offline,
}

/// Masukan keputusan. Tidak berisi nama Wi-Fi atau IP.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Inputs {
    pub lan_reachable: bool,
    pub tailnet: Tailnet,
    pub attempts_done: u8,
}

/// Hasil keputusan. `attempt` hanya terisi (1 sampai 3) bila `kind` = RetryLan.
#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub struct Decision {
    pub kind: Kind,
    pub reason: &'static str,
    pub retry_after_ms: u32,
    pub attempt: u8,
}

/// Jeda coba ulang LAN sebelum percobaan ke-1, ke-2, dan ke-3 (FR-002).
const RETRY_BACKOFF_MS: [u32; 3] = [2_000, 5_000, 10_000];

/// Aturan keputusan 1 sampai 4 dari contracts/path-events.md.
/// Aturan 5 (jarak minimum 10 detik) milik US3 dan belum ada.
pub fn decide(input: &Inputs) -> Decision {
    if input.lan_reachable {
        return Decision {
            kind: Kind::Lan,
            reason: "lan_selected",
            retry_after_ms: 0,
            attempt: 0,
        };
    }
    if input.attempts_done < 3 {
        let idx = input.attempts_done as usize;
        return Decision {
            kind: Kind::RetryLan,
            reason: "",
            retry_after_ms: RETRY_BACKOFF_MS[idx],
            attempt: input.attempts_done + 1,
        };
    }
    match input.tailnet {
        Tailnet::Up => Decision {
            kind: Kind::Tailscale,
            reason: "tailscale_selected",
            retry_after_ms: 0,
            attempt: 0,
        },
        // Shim belum siap atau putus: LAN tidak terpengaruh, tetapi Tailscale tidak dipilih (FR-012).
        Tailnet::NotReady | Tailnet::Down => Decision {
            kind: Kind::Offline,
            reason: "no_tailscale",
            retry_after_ms: 0,
            attempt: 0,
        },
    }
}

/// Baris log untuk satu keputusan (`cid` diteruskan pemanggil, FR-008).
pub fn log_decision(cid: &str, d: &Decision) -> String {
    let (event, result) = match d.kind {
        Kind::Lan => ("jalur.pilih", "lan".to_string()),
        Kind::Tailscale => ("jalur.pilih", "tailscale".to_string()),
        Kind::RetryLan => ("jalur.coba_ulang", format!("attempt_{}", d.attempt)),
        Kind::Offline => ("jalur.offline", d.reason.to_string()),
    };
    // Field dibentuk dari konstanta, sehingga tidak mungkin gagal daftar putih.
    log_line(&[
        ("cid", cid),
        ("event", event),
        ("result", &result),
        ("komponen", "rust"),
    ])
    .unwrap_or_default()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn log_line_has_only_whitelisted_fields_in_fixed_order() {
        let line = log_line(&[
            ("komponen", "rust"),
            ("result", "lan_selected"),
            ("event", "jalur.pilih"),
            ("cid", "a1b2c3d4e5f60718"),
        ])
        .unwrap();
        assert_eq!(
            line,
            "cid=a1b2c3d4e5f60718 event=jalur.pilih result=lan_selected komponen=rust"
        );
    }

    fn base(lan: bool, tailnet: Tailnet, attempts: u8) -> Inputs {
        Inputs {
            lan_reachable: lan,
            tailnet,
            attempts_done: attempts,
        }
    }

    // T008 (FR-001): LAN dicoba lebih dulu.
    #[test]
    fn path_selects_lan_first() {
        let d = decide(&base(true, Tailnet::Up, 0));
        assert_eq!(
            d,
            Decision {
                kind: Kind::Lan,
                reason: "lan_selected",
                retry_after_ms: 0,
                attempt: 0
            }
        );
    }

    // T009 (FR-008): pemilihan dicatat dengan cid dan event.
    #[test]
    fn lan_selection_logs_cid_and_event() {
        let d = decide(&base(true, Tailnet::Up, 0));
        assert_eq!(
            log_decision("a1b2c3d4e5f60718", &d),
            "cid=a1b2c3d4e5f60718 event=jalur.pilih result=lan komponen=rust"
        );
    }

    // T016 (FR-002): coba ulang 2, 5, 10 detik sebelum menyerah.
    #[test]
    fn retries_three_times_with_2_5_10_second_backoff() {
        assert_eq!(decide(&base(false, Tailnet::Up, 0)).retry_after_ms, 2_000);
        assert_eq!(decide(&base(false, Tailnet::Up, 1)).retry_after_ms, 5_000);
        assert_eq!(decide(&base(false, Tailnet::Up, 2)).retry_after_ms, 10_000);
        assert_eq!(decide(&base(false, Tailnet::Up, 0)).kind, Kind::RetryLan);
        assert_eq!(decide(&base(false, Tailnet::Up, 2)).attempt, 3);
    }

    // T017 (FR-001, SC-002): setelah LAN gagal tiga kali, pindah ke Tailscale.
    #[test]
    fn falls_back_to_tailscale_after_lan_fails() {
        let d = decide(&base(false, Tailnet::Up, 3));
        assert_eq!(
            d,
            Decision {
                kind: Kind::Tailscale,
                reason: "tailscale_selected",
                retry_after_ms: 0,
                attempt: 0
            }
        );
    }

    // T018 (edge case FR-010): kedua jalur gagal, status offline dengan alasan.
    #[test]
    fn offline_when_both_paths_fail_with_reason() {
        let d = decide(&base(false, Tailnet::Down, 3));
        assert_eq!(
            d,
            Decision {
                kind: Kind::Offline,
                reason: "no_tailscale",
                retry_after_ms: 0,
                attempt: 0
            }
        );
    }

    // T019 (FR-012): shim belum siap; LAN tidak terpengaruh dan Tailscale tidak dipilih.
    #[test]
    fn no_tailscale_when_shim_not_ready_lan_unaffected() {
        let lan = decide(&base(true, Tailnet::NotReady, 0));
        assert_eq!(lan.kind, Kind::Lan);
        let off = decide(&base(false, Tailnet::NotReady, 3));
        assert_eq!(off.kind, Kind::Offline);
        assert_eq!(off.reason, "no_tailscale");
    }

    #[test]
    fn log_line_rejects_secret_and_identity_fields() {
        for key in [
            "token",
            "remote_authkey",
            "pin",
            "pairing_code",
            "wifi_name",
            "ssid",
        ] {
            assert_eq!(
                log_line(&[("cid", "a1b2c3d4e5f60718"), (key, "x")]),
                Err(LogError::UnknownField(key.to_string())),
                "field {key} harus ditolak"
            );
        }
    }
}
