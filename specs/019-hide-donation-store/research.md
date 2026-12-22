# Research: Sembunyikan Donasi di Build Toko

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

## Keputusan 1 - Android memakai build type `store`

**Decision**: Tambah build type `store` yang mewarisi `release`, dengan `BuildConfig.SHOW_DONATION = false`. `defaultConfig` memakai `true`. Aktifkan `buildFeatures.buildConfig`.

**Rationale**: Build type memberi nama build eksplisit `assembleStore` tanpa menggandakan seluruh matriks varian. Perintah lama `assembleDebug` dan `testDebugUnitTest` tetap ada. Product flavor akan membuat `testInternalDebugUnitTest` dan sejenisnya, sehingga memutus perintah yang sudah didokumentasikan.

**Alternatives considered**:
- Product flavor `internal`/`store`: ditolak. Matriks varian membengkak dan perintah build lama berubah.
- Gradle property `-Pstore`: ditolak. Mudah terlupa dan tidak menghasilkan nama build yang jelas.
- Memakai `release` sebagai build toko: ditolak. Build release juga dipakai untuk sideload internal.

## Keputusan 2 - iOS memakai define `STORE_BUILD`

**Decision**: `Package.swift` membaca `PAGARI_STORE_BUILD == "1"` lalu menambahkan `.define("STORE_BUILD")` pada target `Pagari`. Baris donasi dan berkas donasi dibungkus `#if !STORE_BUILD`.

**Rationale**: `xtool dev build` tidak punya opsi meneruskan flag `swiftc`. Manifest SwiftPM adalah kode Swift, jadi environment dapat dibaca saat evaluasi manifest. Kode donasi hilang saat kompilasi, bukan hanya disembunyikan saat runtime.

**Alternatives considered**:
- Kunci Info.plist runtime: ditolak. Skema `xtool.yml` belum mendukung kunci kustom, dan flag runtime bisa dilewati.
- Berkas konfigurasi yang di-flip manual: ditolak. Rawan drift.
- Flavor atau skema Xcode terpisah: ditolak. Proyek memakai SwiftPM dan xtool.

**Catatan cache**: Bila hasil build toko masih memuat URL donasi, hapus artefak `.build` lokal lalu bangun ulang. Gate verifikasi di quickstart menangkap kasus ini.

## Keputusan 3 - iOS menyembunyikan seluruh permukaan donasi

**Decision**: Bungkus `DonationLinks.swift`, `DonationView.swift`, dan baris `NavigationLink` di `HelpView.swift` dengan `#if !STORE_BUILD`.

**Rationale**: Hanya menyembunyikan baris akan meninggalkan URL donasi di binary. Membungkus semuanya membuat hasil dapat diverifikasi dengan mencari string URL di binary toko.

**Alternatives considered**:
- Sembunyikan baris saja: ditolak. Tidak dapat dibuktikan dari artefak.

## Keputusan 4 - Android menjaga tombol, bukan resource

**Decision**: Tombol donasi hanya ditambahkan ke layout bila `BuildConfig.SHOW_DONATION`. String resource tetap ada.

**Rationale**: String resource tidak dapat dibuka tanpa tombol. Menghapus resource per build type menambah duplikasi tanpa manfaat. Verifikasi memakai nilai BuildConfig pada varian.

**Alternatives considered**:
- Resource bool per build type: ditolak. Butuh pembacaan resource saat runtime dan uji Robolectric untuk verifikasi.

## Keputusan 5 - Dashboard tidak berubah

**Decision**: Tidak ada perubahan di `code/desktop-dashboard`.

**Rationale**: Dashboard bukan target distribusi toko.

## Keputusan 6 - Verifikasi dari artefak

**Decision**: Android diperiksa lewat `BuildConfig.java` varian `debug` dan `store`. iOS diperiksa dengan `strings` pada binary hasil build internal dan build toko.

**Rationale**: Membuktikan perilaku build sebenarnya, bukan hanya asumsi konfigurasi.

## Ringkasan yang perlu diklarifikasi ulang

Tidak ada.
