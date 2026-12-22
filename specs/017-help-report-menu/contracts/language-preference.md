# Kontrak: Preferensi Bahasa

**Fitur**: [spec.md](../spec.md) | **Plan**: [plan.md](../plan.md)

## Kode yang Didukung

| Nama | Tag BCP-47 | Android resource | iOS |
|---|---|---|---|
| Indonesia (default) | `id` | `values/` | base |
| Inggris | `en` | `values-en/` | `en` |
| Melayu Malaysia | `ms-MY` | `values-ms-rMY/` | `ms-MY` |

Normalisasi: `in` menjadi `id`. `ms` dan `ms-<wilayah>` menjadi `ms-MY`. Tag lain tidak didukung.

## Penyimpanan

| Platform | Lokasi | Kunci | Nilai |
|---|---|---|---|
| Android | SharedPreferences `pagari_ui` | `ui_language` | `id`, `en`, `ms-MY` |
| iOS | UserDefaults standar | `ui_language` | `id`, `en`, `ms-MY` |
| Dashboard | `localStorage` | `pagari.language` | `id`, `en`, `ms-MY` |

Nilai tidak valid dianggap tidak ada.

## Resolusi

```text
resolve(stored, systemTag):
  jika stored valid      -> stored
  jika systemTag didukung -> padanan systemTag
  selain itu              -> id
```

Bahasa sistem hanya dipakai saat belum ada pilihan. Pilihan tersimpan menang sampai diubah pengguna.

## Perilaku Saat Berubah

- Teks UI langsung berganti. Tidak perlu restart.
- Formulir laporan yang sedang terisi dipertahankan.
- Format tanggal, waktu, dan angka ikut locale aktif.
- Laporan bug memakai bahasa aktif. Subjek email tetap `[Pagari] Laporan masalah`.

## Mekanisme Platform

- **Android**: `AppCompatDelegate.setApplicationLocales`. `res/xml/locales_config.xml` didaftarkan lewat `android:localeConfig` agar muncul di Pengaturan Android 13+. AppCompat 1.7.0 menangani API 26-32.
- **iOS**: `.environment(\.locale, Locale(identifier: kode))` di root. String Catalog `Localizable.xcstrings`.
- **Dashboard**: kamus `src/i18n.ts`, atribut `data-i18n`, `Intl` untuk format.

## Batasan Diketahui

- iOS: dialog sistem dan share sheet mengikuti bahasa sistem, bukan pilihan app.
- Android: layar sistem seperti pengaturan izin mengikuti bahasa sistem.
- Nama bahasa di pemilih selalu ditulis dalam bahasa itu sendiri (Indonesia, English, Bahasa Melayu).

## Uji Wajib

1. Tanpa pilihan dan sistem `en-US` menghasilkan `en`.
2. Tanpa pilihan dan sistem `ja-JP` menghasilkan `id`.
3. Tersimpan `ms-MY` dan sistem `en-US` menghasilkan `ms-MY`.
4. Tersimpan `xx` dianggap tidak ada.
5. Bahasa berubah tanpa kehilangan isi formulir.
