# Contract: Kumpulan Bahasa

## Kode yang didukung

```text
id     Indonesia, bawaan
en     Inggris
ms-MY  Melayu
```

- Android: `LanguageStore.SUPPORTED`, preferensi `pagari_ui` kunci `ui_language`.
- Dashboard: `LANGUAGES` dan `STORAGE_KEY = "pagari.language"` di `i18n.ts`.
- Normalisasi menerima `in` sebagai `id`, `ms` sebagai `ms-MY`, dan tag berawalan bahasa yang sama.

## Fallback

```text
pilihan tersimpan -> bahasa sistem (bila didukung) -> id
```

- Kunci yang hilang di Android memakai resource `values/`.
- Kunci yang hilang di dashboard memakai kamus `id`, lalu kunci asli.

## Paritas kunci

`code/scripts/check-strings-parity.sh [direktori-res]`:

- Membandingkan `name=` di `values`, `values-en`, dan `values-ms-rMY`.
- Mengabaikan kunci dengan `translatable="false"`.
- Kode keluar 0 bila semua bahasa memuat kunci yang sama.
- Kode keluar 1 dengan daftar kunci yang hilang.
- Kode keluar 2 bila direktori tidak ada.

## Menambah bahasa

1. Tambah `values-<tag>/strings.xml` di Android (salinan dari `values/`).
2. Tambah `ms-MY`-style kode ke `LanguageStore.SUPPORTED` dan labelnya.
3. Tambah kamus dan entri `LANGUAGES` di `i18n.ts`.
4. Jalankan skrip paritas dan `npm test`.
5. Perbarui `docs/i18n.md`.

## Uji yang diharapkan

- `LanguageStoreTest` tetap lulus (resolusi dan normalisasi).
- `i18n.test.ts` tetap lulus (paritas kamus dan fallback).
- Skrip paritas gagal bila satu kunci dihapus dari satu bahasa, dan lulus pada keadaan sekarang.
