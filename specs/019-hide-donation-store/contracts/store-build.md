# Kontrak: Kanal Build dan Visibilitas Donasi

**Fitur**: [spec.md](../spec.md) | **Plan**: [plan.md](../plan.md)

## Definisi kanal

| Kanal | Cara membuat | Tujuan |
|---|---|---|
| Android internal | `./gradlew assembleDebug` atau `assembleRelease` | Pengembangan dan sideload |
| Android toko | `./gradlew assembleStore` | Kandidat Play Store |
| iOS internal | `./build.sh` | Simulator dan perangkat internal |
| iOS toko | `PAGARI_STORE_BUILD=1 ./build.sh` | Kandidat App Store |
| Dashboard | `npm run build` | Desktop |

## Matriks visibilitas

| Permukaan | Internal | Toko | Dashboard |
|---|---|---|---|
| Baris Donasi di Bantuan | Tampil | Tidak tampil | Tampil |
| Pilihan DANA | Tampil | Tidak tampil | Tampil |
| Pilihan PayPal | Tampil | Tidak tampil | Tampil |
| Fallback Salin tautan | Tampil bila gagal | Tidak tampil | Tidak berlaku |
| Laporan masalah | Tampil | Tampil | Tampil |
| Pilihan bahasa | Tampil | Tampil | Tampil |
| Tentang | Tampil | Tampil | Tampil |

## Invarian

1. Build toko tidak punya jalur UI ke URL DANA atau PayPal.
2. Binary iOS toko tidak memuat string URL donasi.
3. Build internal tidak berubah dari fitur 018.
4. Tidak ada data pengguna baru, SDK baru, atau perubahan inti Rust.
5. Semua kanal memakai teks tiga bahasa yang sama.

## Verifikasi kontrak

```bash
# Android: nilai flag per varian
rg 'SHOW_DONATION' code/android-agent/app/build/generated/source/buildConfig/debug/org/openparentalguard/agent/BuildConfig.java
rg 'SHOW_DONATION' code/android-agent/app/build/generated/source/buildConfig/store/org/openparentalguard/agent/BuildConfig.java

# iOS: URL ada di build internal, tidak ada di build toko
strings code/ios-agent/Pagari/xtool/Pagari.app/Pagari | rg 'm\.dana\.id'
```

Hasil yang diharapkan: Android debug `true`, store `false`. iOS internal memuat URL. iOS toko tidak memuat URL.

## Non-goals

- Kebijakan toko atau proses review.
- Perubahan application ID.
- Build otomatis untuk unggah toko.
- Perubahan dashboard.
