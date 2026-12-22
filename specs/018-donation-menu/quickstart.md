# Quickstart: Menu Donasi di Tiga App

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

Panduan validasi. Bukan panduan implementasi.

## Prasyarat

- JDK 17 dan Android SDK.
- Xcode 16+ atau xtool.
- Node.js 20+ dan npm.

## 1. Android

```bash
cd code/android-agent
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Cek manual pada emulator atau perangkat:

1. Buka Bantuan. Baris Donasi tampil tepat di bawah Laporkan masalah.
2. Tekan Donasi. Dialog menampilkan teks sukarela, DANA, dan PayPal.
3. Tekan DANA. Browser membuka URL DANA persis.
4. Tekan PayPal. Browser membuka URL PayPal persis.
5. Ganti bahasa ke English dan Bahasa Melayu. Teks berganti, nama penyedia tetap.
6. Matikan penangan tautan (misalnya lewat perangkat tanpa browser). Tekan DANA. Dialog galat tampil dengan Salin tautan.
7. Tekan Salin tautan. Tempel di kolom lain. URL sama persis.

## 2. iOS

```bash
cd code/ios-agent/Pagari
swift test
./build.sh
```

Cek manual di simulator:

1. Buka Bantuan. Baris Donasi tampil di bawah Laporkan masalah.
2. Tekan Donasi. DANA dan PayPal tampil berurutan.
3. Tekan tiap penyedia. Browser Safari terbuka dengan URL persis.
4. Ulangi di tiga bahasa.
5. Putuskan jaringan. App tetap tenang. Safari menampilkan galat.

## 3. Dashboard

```bash
cd code/desktop-dashboard
npm test
npm run build
npm run tauri dev
```

Cek manual:

1. Buka grup Bantuan. Blok Donasi tampil setelah form laporan.
2. Tekan DANA. Tab baru membuka URL DANA.
3. Tekan PayPal. Tab baru membuka URL PayPal.
4. Ulangi di tiga bahasa.

## 4. Paritas URL

```bash
rg -n "m\.dana\.id/n/link/minta|paypal\.com/ncp/payment/WRXSP6NTTDZX6" code \
  -g '!**/build/**' -g '!**/node_modules/**' -g '!**/target/**'
```

Hasil yang diharapkan: setiap URL muncul di Android, iOS, dan dashboard. Semua kemunculan berisi URL yang sama persis. Kemunculan tambahan di berkas uji diperbolehkan asalkan identik.

## 5. Pemeriksaan Privasi

- Tidak ada SDK pembayaran, iklan, atau analitik baru.
- Tidak ada kolom kartu, kredensial, atau nominal di app.
- App tidak membuat permintaan jaringan saat layar donasi dibuka.
- Clipboard hanya diisi setelah pengguna menekan Salin tautan.

## 6. Gerbang Selesai

- [ ] `./gradlew testDebugUnitTest` dan `assembleDebug` lulus.
- [ ] `swift test` lulus.
- [ ] `npm test` dan `npm run build` lulus.
- [ ] Paritas URL menunjukkan URL identik di Android, iOS, dan dashboard.
- [ ] Cek manual ketiga app lulus.
- [ ] Pemeriksaan privasi bersih.
