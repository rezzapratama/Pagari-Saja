# Data Model: Sembunyikan Donasi di Build Toko

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

## Entitas persisten

Tidak ada. Fitur ini hanya mengubah konfigurasi build.

## Kanal build

| Kanal | Platform | Donasi | Keterangan |
|---|---|---|---|
| `debug` | Android | Tampil | Build pengembangan. |
| `release` | Android | Tampil | Sideload internal. |
| `store` | Android | Tersembunyi | Kandidat Play Store. |
| biasa | iOS | Tampil | Build simulator dan perangkat internal. |
| `STORE_BUILD` | iOS | Tersembunyi | Kandidat App Store. |
| dashboard | Desktop | Tampil | Bukan target toko. |

## Aturan

1. Hanya kanal toko yang menyembunyikan donasi.
2. Semua kanal lain berperilaku sama seperti fitur 018.
3. Tidak ada status yang disimpan di perangkat.
4. Tidak ada transisi status. Kanal ditentukan saat build.

## Uji yang diturunkan

- Android: nilai `SHOW_DONATION` pada `BuildConfig.java` tiap varian.
- iOS: ketiadaan URL donasi di binary toko dan keberadaannya di binary internal.
- Dashboard: uji i18n dan build yang ada tetap lulus.
