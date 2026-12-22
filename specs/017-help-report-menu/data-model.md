# Data Model: Menu Bantuan, Laporan Masalah, dan Bahasa

**Feature**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md) | **Date**: 2026-12-22

Semua entitas laporan bersifat sementara di memori. Tidak ada penyimpanan permanen selain preferensi bahasa.

## ReportDraft

Isi yang diketik pengguna.

| Field | Tipe | Aturan |
|---|---|---|
| `kind` | enum: `Bug`, `Feature`, `DataError`, `Other` | Wajib. Default `Bug`. |
| `observed` | teks | Wajib. Setelah trim 1-4000 karakter. |
| `expected` | teks | Wajib. Setelah trim 1-4000 karakter. |
| `steps` | teks | Opsional. Maksimum 4000 karakter. |
| `impact` | enum: `Blocked`, `Annoying`, `Minor` | Wajib. Default `Annoying`. |

Validasi: `observed` dan `expected` tidak boleh kosong. Formulir menampilkan galat per field. Email tidak dibuka bila validasi gagal.

## DiagnosticItem

Satu fakta perangkat yang diizinkan.

| Field | Tipe | Aturan |
|---|---|---|
| `key` | enum allowlist | Wajib. Lihat daftar di bawah. |
| `value` | teks | Wajib. Maksimum 200 karakter setelah pembersihan. |

Allowlist kunci: `AppVersion`, `Platform`, `OsVersion`, `DeviceModel`, `ServiceStatus`, `PermissionStatus`, `RulesVersion`, `PairingStatus`, `LastError`, `ReportTime`.

Aturan:

- Kunci di luar allowlist ditolak saat kompilasi, karena `DiagnosticItem` hanya menerima enum.
- Nilai dibersihkan: buang `\r`, `\n`, karakter kontrol, dan spasi berlebih.
- Satu item per kunci. Duplikat dibuang; item pertama dipertahankan.
- Item dengan nilai kosong dilewati.
- `PairingStatus` hanya bernilai `Belum dipasangkan`, `Menunggu`, atau `Terpasang`. Tanpa token, tanpa ID perangkat.
- `LastError` hanya kode galat dan waktu. Tanpa stack trace dan tanpa isi pesan pengguna.
- Nama perangkat, token, domain, isi pesan, daftar aplikasi, dan lokasi bukan bagian dari model.

## ReportInput

Gabungan data untuk `build_report()`.

| Field | Tipe | Aturan |
|---|---|---|
| `draft` | `ReportDraft` | Wajib dan valid. |
| `diagnostics` | `list<DiagnosticItem>` | Boleh kosong. Maksimum 10 item. |
| `language` | `LanguageCode`: `Id`, `En`, `MsMy` | Wajib. Bahasa label laporan. |
| `generated_at_ms` | bilangan bulat | Waktu laporan. |

## RenderedReport

Hasil `build_report()`.

| Field | Tipe | Aturan |
|---|---|---|
| `subject` | teks | Selalu `[Pagari] Laporan masalah`. |
| `body_summary` | teks | Ringkasan maksimum `MAX_BODY_CHARS` (1800) karakter untuk body email. |
| `body_full` | teks | Laporan lengkap untuk lampiran atau salin. |
| `attachment_name` | teks atau kosong | `laporan-pagari-<YYYYMMDD-HHMM>.txt` bila perlu. |
| `needs_attachment` | boolean | Benar bila `body_full` melebihi `MAX_BODY_CHARS`. |

Aturan:

- `body_full` selalu memuat semua bagian.
- Bila `needs_attachment` salah, `body_summary` sama dengan `body_full`.
- Bila benar, `body_summary` memuat ringkasan dan catatan bahwa lampiran berisi versi lengkap.

## LanguagePreference

Pilihan bahasa antarmuka.

| Field | Tipe | Aturan |
|---|---|---|
| `code` | enum: `Id`, `En`, `MsMy` | Wajib. `MsMy` = `ms-MY`. |

Penyimpanan: kunci `ui_language`, nilai `id`, `en`, atau `ms-MY`. Lokasi: SharedPreferences (Android), UserDefaults (iOS), `localStorage` (dashboard).

Resolusi `resolve(stored, systemTag)`:

1. Bila `stored` valid, pakai `stored`.
2. Bila `systemTag` didukung, pakai padanannya. `ms` dan `ms-*` dipetakan ke `MsMy`. `in` dipetakan ke `Id`.
3. Selain itu pakai `Id`.

Format tanggal dan angka memakai locale dari kode yang dipilih.

## Siklus Laporan

```text
Draft --(pratinjau)--> Rendered --(kirim email)--> Email terbuka
                            |--(salin)--------> Clipboard
                            |--(unduh)---------> Berkas teks (dashboard)
```

Tidak ada transisi otomatis ke "terkirim". App tidak tahu apakah email benar-benar dikirim. Pratinjau dibuat ulang bila isi berubah.
