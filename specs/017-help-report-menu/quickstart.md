# Quickstart: Menu Bantuan, Laporan Masalah, dan Bahasa

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

Panduan validasi. Bukan panduan implementasi.

## Prasyarat

- Rust toolchain stabil.
- JDK 17 dan Android SDK (untuk Android).
- Xcode 16+ atau xtool (untuk iOS).
- Node.js 20+ dan npm (untuk dashboard).

## 1. Inti Rust (logika bersama)

```bash
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo test --manifest-path code/opg-core/Cargo.toml report
```

Hasil yang diharapkan:

- Semua uji `report` lulus.
- Uji membuktikan: field wajib kosong ditolak, diagnostik duplikat dibuang, nilai dibersihkan, laporan panjang memicu lampiran, subjek sama di tiga bahasa.

## 2. Android

```bash
cd code/android-agent
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Cek manual pada emulator atau perangkat (API 26 dan API 33+):

1. Buka app. Semua teks berbahasa Indonesia.
2. Buka Bantuan. Pilih English. Semua teks berganti, termasuk layar blokir dan notifikasi.
3. Pilih Bahasa Melayu. Ulangi. Tutup dan buka app. Pilihan bertahan.
4. Isi laporan. Tekan pratinjau. Hapus satu field. Tekan Kirim.
5. App email terbuka dengan tujuan, subjek `[Pagari] Laporan masalah`, dan tanpa field yang dihapus.
6. Tanpa app email: tombol Salin tetap menghasilkan laporan.
7. Isi laporan, ganti bahasa, lalu pastikan isi formulir tetap. Periksa tidak ada teks terpotong di tiga bahasa.

Hasil yang diharapkan: tidak ada teks Inggris hardcoded, tidak ada token atau nama perangkat di laporan.

## 3. iOS

```bash
cd code/ios-agent/Pagari
swift test
```

Untuk app di simulator:

```bash
./build.sh
```

Cek manual:

1. Buka Bantuan. Ganti bahasa ke English dan Bahasa Melayu.
2. Ulangi langkah Android 4-6.
3. Catat batasan: dialog sistem dan share sheet mengikuti bahasa sistem.
4. Isi laporan, ganti bahasa, lalu pastikan isi formulir tetap. Periksa layout di tiga bahasa.

## 4. Dashboard

```bash
cd code/desktop-dashboard
npm test
npm run build
npm run tauri dev
```

Cek manual:

1. Ganti bahasa di grup Bantuan. Teks dashboard berganti dan tetap setelah restart. Periksa layout di tiga bahasa.
2. Isi laporan. Unduh laporan. Buka berkas `.txt`.
3. Tekan tautan email. App email default terbuka.

## 5. Pemeriksaan Privasi

Jalankan laporan dengan perangkat yang sudah dipasangkan. Periksa teks final:

- Tidak ada token pairing.
- Tidak ada nama perangkat atau nama anak.
- Tidak ada domain atau URL diblokir.
- Tidak ada isi pesan, daftar aplikasi, atau lokasi.
- Status pairing hanya `Terpasang`, tanpa ID.

## 6. Gerbang Selesai

- [ ] `cargo fmt`, `clippy`, dan `cargo test` opg-core lulus.
- [ ] `./gradlew testDebugUnitTest` dan `assembleDebug` lulus.
- [ ] `swift test` lulus.
- [ ] `npm test` dan `npm run build` lulus.
- [ ] Cek manual ketiga app lulus.
- [ ] Pemeriksaan privasi bersih.
