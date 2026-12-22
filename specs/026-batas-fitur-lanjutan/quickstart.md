# Quickstart: Batas Fitur Lanjutan

Tidak ada fitur baru untuk dijalankan. Verifikasi memastikan kemampuan yang dipertahankan tetap lulus.

## 1. Inti Rust

```bash
cargo test --manifest-path code/opg-core/Cargo.toml
```

Hasil yang diharapkan: semua lulus, termasuk uji `detect` dan `webfilter`.

## 2. Android

```bash
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
```

Hasil yang diharapkan: semua lulus, termasuk uji sesi remote.

## 3. Dashboard

```bash
cd code/desktop-dashboard && npm test
```

## 4. Dokumen

1. Buka `docs/decisions.md`.
2. Periksa ada entri 2026-12-23 untuk snapshot kamera, deteksi, dan blokir web.
3. Setiap entri harus menyebut keputusan, alasan, dan dampak.

## 5. Batas

1. Cari "live view" atau "video kamera" di UI dan dokumentasi. Kecualikan `docs/arsitektur.html`, yang memakai "live view" untuk penampil diagram. Tidak boleh ada janji fitur.
2. Cari mode blokir web baru. Tidak boleh ada janji.
