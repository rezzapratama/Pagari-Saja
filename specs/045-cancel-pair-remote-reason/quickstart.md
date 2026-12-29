# Quickstart: validasi 045

## Prasyarat

- Dasbor desktop dan telepon Android pada jaringan lokal yang sama.
- Repo di cabang `claude/spec-045-cancel-reason`.

## 1. Uji Rust (opg-core dan desktop)

```bash
cargo test --manifest-path code/opg-core/Cargo.toml
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --lib
```

Yang diharapkan: semua lulus, termasuk tes `cancel_*` dan `reason_is_optional_*`.

## 2. Uji Android

```bash
cd code/android-agent && ./gradlew testDebugUnitTest
```

Yang diharapkan: `CancelPairingTest`, `ProtocolTest`, dan `PairingClientE2ETest` lulus.

## 3. Uji manual pembatalan

1. Pasangkan telepon, lalu tekan BATAL pada dialog konfirmasi.
2. Di dasbor, perangkat harus hilang dari daftar.
3. Ulangi dengan pairing yang sudah menerima status: pembatalan harus ditolak dan perangkat tetap ada.

## 4. Uji manual alasan kamera

1. Matikan notifikasi Pagari di telepon, lalu minta sesi kamera dari dasbor.
2. Caption sesi harus menampilkan "Notifikasi Pagari di telepon anak dimatikan."
