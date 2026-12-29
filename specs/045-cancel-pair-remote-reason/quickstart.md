# Quickstart: validasi 045

## Prasyarat

- Dasbor desktop dan telepon Android pada jaringan lokal yang sama.
- Repo di cabang `claude/spec-045-ulang` (dari `origin/main` `6ddc0fe`).

## 1. Uji Rust (desktop)

```bash
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --lib
```

Yang diharapkan: semua lulus, termasuk tes `cancel_*`, `handle_status_saves_the_marker_before_it_changes_memory`, dan `a_device_that_sent_a_status_stays_cancel_proof_after_restart`.

## 2. Uji Android

```bash
cd code/android-agent && ./gradlew testDebugUnitTest
```

Yang diharapkan: `CancelPairingTest` lulus, termasuk `cancelFailureIsRecordedInLastErrorStore`.

## 3. Uji manual pembatalan

1. Pasangkan telepon, lalu tekan BATAL pada dialog konfirmasi.
2. Di dasbor, perangkat harus hilang dari daftar.
3. Ulangi dengan pairing yang sudah menerima status: pembatalan harus ditolak dan perangkat tetap ada.
4. Matikan dasbor saat `/status` masuk: jawabannya harus 500 `status_not_saved` dan telepon mencoba lagi.

Alasan kegagalan sesi kamera tidak diuji di spec ini. Itu ada di spec 046.
