# Implementation Plan: Bahasa Baru

**Branch**: `025-bahasa-baru` | **Date**: 2026-12-23 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/025-bahasa-baru/spec.md`

## Summary

Pemilih bahasa sudah ada di Android (`LanguageStore`, locale per aplikasi) dan dashboard (`i18n.ts`, `dom-i18n.ts`), dengan Indonesia sebagai bawaan, Inggris, dan Melayu. Fitur ini menutup celah: tiga teks Android belum diterjemahkan, tidak ada pemeriksaan otomatis kelengkapan kunci Android, dan belum ada panduan menambah bahasa. Tidak ada bahasa baru yang ditambahkan pada tahap ini.

## Technical Context

**Language/Version**: Kotlin (Android), TypeScript (dashboard), XML resource, Bash (pemeriksaan).

**Primary Dependencies**: tidak ada dependensi baru. Pemeriksaan memakai `grep`/`comm` di CI Android.

**Storage**: preferensi `pagari_ui` di Android; `localStorage` di dashboard. Tidak ada data baru.

**Testing**: `./gradlew testDebugUnitTest` dan `assembleDebug`; `npm test`; skrip paritas kunci dijalankan manual dan di CI Android.

**Target Platform**: Android `minSdk 26`; dashboard Tauri.

**Project Type**: Multi-platform.

**Performance Goals**: Ganti bahasa selesai di bawah 5 detik. Tidak ada target jaringan.

**Constraints**: Tanpa layanan terjemahan online. Fallback selalu Indonesia. Bahasa kanan-ke-kiri ditunda sampai tata letak diuji. Nama merek tidak diterjemahkan.

**Scale/Scope**: Tiga bahasa sekarang; penambahan berikutnya lewat berkas resource dan daftar.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Daftar bahasa adalah konfigurasi platform; tidak ada logika kebijakan baru. |
| II. Tanpa Server Developer | PASS | Semua terjemahan lokal. |
| III. Local-First | PASS | Pilihan tersimpan di perangkat. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport. |
| V. Terbuka dan Dapat Diaudit | PASS | Panduan dan daftar bahasa terbuka. |
| VI. Test-First untuk Logika Inti | PASS | Uji paritas kunci + uji LanguageStore dan i18n yang ada. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia. |
| VIII. Kode Rapi dan Modular | PASS | Satu skrip pemeriksaan, satu panduan. |
| IX. Penanganan Galat Konsisten | PASS | Tidak ada kode galat baru. |
| X. Kompatibilitas Terjaga | PASS | Kunci bersumber daya bersifat aditif; tidak ada kunci yang dihapus. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak ada perubahan arsitektur. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Skrip di `code/scripts/`, panduan di `docs/`, resource di Android. |
| XIII. Kebersihan Repositori | PASS | Tidak ada artefak. |

Tidak ada pelanggaran.

## Project Structure

```text
code/android-agent/app/src/main/res/
├── values/strings.xml
├── values-en/strings.xml
└── values-ms-rMY/strings.xml

code/desktop-dashboard/src/
├── i18n.ts          # daftar bahasa + kamus + fallback
└── i18n.test.ts     # paritas kunci sudah diuji

code/scripts/check-strings-parity.sh   # kunci Android harus sama di tiap bahasa
.github/workflows/android.yml         # menjalankan pemeriksaan
docs/i18n.md                          # cara menambah bahasa
specs/025-bahasa-baru/                # dokumen fitur
```

**Structure Decision**: Pemeriksaan kelengkapan menjadi skrip kecil di `code/scripts/`, bukan plugin Gradle baru.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- Bahasa yang didukung tetap `id`, `en`, `ms-MY`.
- Fallback Indonesia sudah dijamin Android resource dan `i18n.ts`; uji yang ada dipertahankan.
- Pemeriksaan paritas kunci Android ditambahkan ke CI.
- Bahasa kanan-ke-kiri ditunda.
- Menambah bahasa = berkas resource + daftar `SUPPORTED`/`LANGUAGES`.

## Phase 0 / Phase 1

Keluaran: [research.md](research.md), [contracts/language-set.md](contracts/language-set.md), [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
