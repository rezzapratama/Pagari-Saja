# Quickstart: Sembunyikan Donasi di Build Toko

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md) | **Kontrak**: [contracts/store-build.md](./contracts/store-build.md)

Panduan validasi. Bukan panduan implementasi.

## Prasyarat

- JDK 17 dan Android SDK.
- Xcode 16+ dan xtool.
- Node.js 20+.

## 1. Android

```bash
cd code/android-agent
./gradlew assembleDebug assembleStore testDebugUnitTest
```

Periksa flag varian:

```bash
rg 'SHOW_DONATION' app/build/generated/source/buildConfig/debug/org/openparentalguard/agent/BuildConfig.java
rg 'SHOW_DONATION' app/build/generated/source/buildConfig/store/org/openparentalguard/agent/BuildConfig.java
```

Hasil yang diharapkan: debug `true`, store `false`.

Cek manual:

1. Pasang APK debug. Buka Bantuan. Baris Donasi tampil.
2. Pasang APK store. Buka Bantuan. Baris Donasi tidak tampil di tiga bahasa.
3. Periksa laporan masalah, bahasa, dan Tentang di APK store. Semua tetap berfungsi.

## 2. iOS

Build internal:

```bash
cd code/ios-agent/Pagari
./build.sh
strings xtool/Pagari.app/Pagari | rg 'm\.dana\.id'
```

Hasil yang diharapkan: URL DANA ditemukan.

Build toko:

```bash
PAGARI_STORE_BUILD=1 ./build.sh
strings xtool/Pagari.app/Pagari | rg 'm\.dana\.id'
```

Hasil yang diharapkan: tidak ada kecocokan. Bila masih ada, hapus `.build` lokal lalu ulangi build toko.

Cek manual: buka Bantuan pada app internal. Baris Donasi tampil. Pada app toko, baris Donasi tidak tampil dan bagian lain tetap berfungsi.

## 3. Dashboard

```bash
cd code/desktop-dashboard
npm test
npm run build
```

Cek manual: blok Donasi tetap tampil.

## 4. Gerbang Selesai

- [ ] Android `assembleDebug`, `assembleStore`, dan `testDebugUnitTest` lulus.
- [ ] Flag Android debug `true` dan store `false`.
- [ ] iOS build internal lulus dan binary memuat URL donasi.
- [ ] iOS build toko lulus dan binary tidak memuat URL donasi.
- [ ] Dashboard `npm test` dan `npm run build` lulus.
- [ ] Cek manual tiga kanal lulus.
