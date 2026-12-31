# Quickstart: validasi 045

## Prasyarat

- Dashboard orang tua desktop dan perangkat anak Android pada jaringan lokal yang sama.
- Repo di cabang `claude/spec-045-ulang` (dari `origin/main` `6ddc0fe`).

## 1. Uji Rust (desktop)

```bash
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --lib
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all -- --check
```

Yang diharapkan: semua lulus, termasuk tes `cancel_*`, `handle_status_saves_the_marker_before_it_changes_memory`, dan `a_device_that_sent_a_status_stays_cancel_proof_after_restart`.

## 2. Uji Android

```bash
cd code/android-agent && ./gradlew testDebugUnitTest assembleDebug
```

Yang diharapkan: `CancelPairingTest` lulus, termasuk `cancelFailureIsRecordedInLastErrorStore`.

## 3. Uji manual pembatalan

1. Pasangkan perangkat anak, lalu tekan BATAL pada dialog konfirmasi.
2. Di dashboard orang tua, perangkat harus hilang dari daftar.
3. Ulangi dengan pairing yang sudah menerima status: pembatalan harus ditolak dan perangkat tetap ada.
4. Picu simpan gagal: ganti berkas data pairing di folder data dashboard orang tua dengan direktori yang namanya sama (berkas read-only tidak memicu galat, karena penulisan atomik memakai rename), lalu tunggu `/status` berikutnya dari perangkat anak. Jawabannya harus 500 `status_not_saved`, dan perangkat anak mencoba lagi pada tick berikutnya. Setelah berkas dipulihkan dan `/status` berikutnya tersimpan, pembatalan harus ditolak 409 `too_old`.

Alasan kegagalan sesi kamera tidak diuji di spec ini. Itu ada di spec 046.
