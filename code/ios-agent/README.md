# iOS agent (M10)

Fondasi iOS untuk Pagari Saja: inti bersama, binding Swift, dan aplikasi
SwiftUI `Pagari/`.

## Isi

- `scripts/build-core.sh`: membangun `opg-core` sebagai `staticlib` untuk perangkat
  (`aarch64-apple-ios`) dan simulator (`aarch64-apple-ios-sim`), lalu
  menghasilkan binding Swift.
- `Pagari/Sources/PolicyCore/opg_core.swift`, `Pagari/Sources/opg_coreFFI/opg_coreFFI.h`,
  dan `Pagari/Sources/opg_coreFFI/module.modulemap` berasal dari `uniffi-bindgen`.
  Hasil build, tetapi dikomit agar build bisa langsung memakainya.

Arsip statis `libopg_core.a` (sekitar 34 MB per target) tidak dikomit. Jalankan
`./scripts/build-core.sh` dari `code/ios-agent` untuk membuatnya.

## Batas Apple

- Family Controls / Screen Time (iOS 16+) membutuhkan akun Apple Developer
  Program berbayar dan entitlement yang disetujui Apple.
- Yang mungkin: shield aplikasi per kategori, jadwal dan batas waktu, laporan
  aktivitas kasar.
- Yang tidak mungkin: kamera, mikrofon, atau layar latar; lokasi latar tanpa
  MDM; membaca notifikasi; log per aplikasi yang rinci.
- Distribusi untuk keluarga lewat TestFlight atau App Store; sideload gratis
  hanya berlaku 7 hari.

## Verifikasi

`cargo build --release --target aarch64-apple-ios` dan
`aarch64-apple-ios-sim` lulus pada Xcode 27.3. Binding Swift dihasilkan dari
arsip simulator. Aplikasi `Pagari/` lulus build simulator dan uji Swift di
macOS; perilaku di perangkat fisik belum diuji.
