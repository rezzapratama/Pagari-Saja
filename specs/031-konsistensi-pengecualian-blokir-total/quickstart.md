# Quickstart: Konsistensi Pengecualian untuk Aplikasi yang Diblokir Total

Panduan ini memvalidasi sisi backend saja. Validasi UI/UX dijalankan di sesi terpisah dengan skill `impeccable`.

## Prasyarat

- Rust toolchain dengan komponen `rustfmt` dan `clippy`.
- Checkout repositori di branch `031-konsistensi-pengecualian-blokir-total`.
- Tidak perlu perangkat Android atau dashboard berjalan untuk validasi backend.

## 1. Gerbang Rust inti

```bash
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo test --manifest-path code/opg-core/Cargo.toml
```

Hasil yang diharapkan: fmt dan clippy bersih, semua uji lulus. Uji baru di `policy::decision` membuktikan:

- Pengecualian aktif membuka blokir batas waktu harian.
- Pengecualian aktif membuka blokir jadwal downtime.
- Paket blokir total tetap ditutup dengan alasan `BlockedPackage` walau ada pengecualian aktif.
- Paket yang masuk daftar blokir total setelah pengecualian aktif tetap ditutup dengan alasan `BlockedPackage`.
- Matriks SC-001 lulus untuk 8 kombinasi: dua paket blokir total dikali keadaan tanpa pengecualian, runtime aktif, runtime kedaluwarsa, dan `rules.app_exceptions` aktif. Semua menghasilkan `BlockedPackage`; paket terbuka 0 kali.

## 2. Gerbang backend dashboard Tauri

```bash
cargo fmt --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all -- --check
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml
```

Hasil yang diharapkan: semua uji lulus. Uji baru mencakup:

- `grant_app_exception` menolak paket di `blocked_packages` dengan galat `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.`
- Penolakan tidak mengubah daftar `app_exceptions` di memori maupun setelah state dimuat ulang dari penyimpanan.
- Pengecualian aktif untuk paket lain tetap utuh setelah penolakan.
- Pemberian pengecualian untuk paket tidak terblokir tetap berhasil.
- IPC Tauri `decide_exception_request` dengan `approve=true` untuk paket blokir total mengembalikan galat, mempertahankan permintaan di daftar tertunda, dan tidak menyimpan pengecualian.
- `decide_exception_request` dengan `approve=false` menutup permintaan paket blokir total tanpa membuat pengecualian.
- Permintaan untuk paket tidak terblokir tetap dapat disetujui dan menghasilkan pengecualian.
- Uji integrasi payload menyiapkan pengecualian lama dengan mengisi `SyncState.app_exceptions` langsung atau memuat `app-exceptions.json` lama. Uji tidak memanggil `grant_app_exception` untuk fixture itu. Payload aturan yang memuat pengecualian lama tetap menghasilkan `BlockedPackage` saat dievaluasi inti.

Tiga jalur backend SC-002 (state/sync, IPC `grant_app_exception`, IPC approve permintaan) tercakup di uji ini. Jalur keempat adalah validasi kontrol UI di bagian 4.

## 3. Pemeriksaan kontrak manual (opsional)

Jalankan uji terarah saat menyelidiki kegagalan:

```bash
cargo test --manifest-path code/opg-core/Cargo.toml policy::decision -- --nocapture
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml app_exception -- --nocapture
```

Periksa kontrak di [contracts/exceptions.md](contracts/exceptions.md) dan state di [data-model.md](data-model.md). Tidak ada perubahan JSON aturan yang perlu diperiksa dengan alat eksternal.

## 4. Validasi UI/UX tertunda (sesi `impeccable`)

Jangan menandai fitur selesai penuh sebelum sesi UI/UX terpisah menyelesaikan dan memvalidasi:

- Dashboard menyembunyikan atau menonaktifkan `Izinkan 15 mnt` untuk paket blokir total, disertai alasan dalam bahasa yang dipilih.
- Dashboard menyembunyikan atau menonaktifkan persetujuan permintaan paket blokir total, disertai alasan.
- Permintaan dari blokir batas waktu atau downtime tetap dapat disetujui.
- Layar blokir Android tidak menawarkan permintaan pengecualian untuk alasan `blocked_package`, tetapi tetap menawarkannya untuk `time_limit_exceeded` dan `downtime`.
- Alasan terbaca pembaca layar dan tersedia dalam bahasa Indonesia, Inggris, dan Melayu.
- Jalur ke-4 SC-002: kontrol dashboard untuk memberi atau menyetujui pengecualian paket blokir total tidak dapat dipakai, alasan jelas tampil, dan 0 pengecualian baru tersimpan.

```bash
cd code/desktop-dashboard
npm test
npm run build

cd ../android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew connectedDebugAndroidTest
```

Catat `connectedDebugAndroidTest` belum dijalankan bila perangkat atau emulator tidak tersedia. Uji instrumentasi mencakup `BlockActivityAccessibilityTest`.

Sampai sesi itu selesai, kontrol lama di UI masih tampil dan akan menerima galat dari backend.
