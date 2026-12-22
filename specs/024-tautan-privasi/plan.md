# Implementation Plan: Tautan Privasi

**Branch**: `024-tautan-privasi` | **Date**: 2026-12-23 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/024-tautan-privasi/spec.md`

## Summary

Satu dokumen kebijakan privasi di `docs/PRIVACY.md` menjadi sumber. Dokumen itu ditautkan dari README, footer dashboard, dan layar Tentang Android. Android menyimpan salinan lokal dan menampilkannya di dialog, sehingga kebijakan tetap terbaca tanpa jaringan.

## Technical Context

**Language/Version**: Markdown, Kotlin (Android), TypeScript/HTML (dashboard).

**Primary Dependencies**: tidak ada dependensi baru. Android memakai `AlertDialog`, `ScrollView`, dan resource mentah.

**Storage**: salinan kebijakan sebagai resource lokal di aplikasi Android. Tidak ada data pengguna baru.

**Testing**: `./gradlew testDebugUnitTest` dan `assembleDebug`; `npm test` dan build dashboard; pemeriksaan tautan manual.

**Target Platform**: Android `minSdk 26`; dashboard Tauri.

**Project Type**: Multi-platform. Perubahan kecil di tiga permukaan.

**Performance Goals**: Dialog kebijakan tampil di bawah 1 detik tanpa jaringan.

**Constraints**: Tanpa server developer. Tanpa pelacak di halaman kebijakan. Salinan lokal harus sama bahasanya dengan dokumen sumber.

**Scale/Scope**: Satu dokumen, dua bahasa (Indonesia dan Inggris), tiga tautan.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Tidak ada logika inti baru; hanya tampilan dan tautan. |
| II. Tanpa Server Developer | PASS | Dokumentasi statis di repo. |
| III. Local-First | PASS | Kebijakan menjelaskan penyimpanan lokal; salinan lokal di aplikasi. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport. |
| V. Terbuka dan Dapat Diaudit | PASS | Kebijakan terbuka di repo. |
| VI. Test-First untuk Logika Inti | PASS | Tidak ada logika inti baru; verifikasi build dan tautan. |
| VII. Tanpa Rahasia di Repositori | PASS | Hanya teks kebijakan. |
| VIII. Kode Rapi dan Modular | PASS | Baris Tentang ditambah di `AboutActivity`; tautan dashboard di tempat yang ada. |
| IX. Penanganan Galat Konsisten | PASS | Bila browser tidak ada, dialog lokal tetap tampil. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada kontrak yang berubah. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak ada perubahan arsitektur. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Dokumen di `docs/`, kode di `code/`. |
| XIII. Kebersihan Repositori | PASS | Dokumen final, bukan draf. |

Tidak ada pelanggaran.

## Project Structure

```text
docs/PRIVACY.md                              # sumber kebijakan, id + en

README.md                                    # tautan
code/desktop-dashboard/index.html             # tautan footer
code/desktop-dashboard/src/main.ts            # buka tautan / salin

code/android-agent/app/src/main/
├── java/org/openparentalguard/agent/ui/AboutActivity.kt   # baris privasi
├── res/raw/privacy.txt                                   # salinan lokal
└── res/values*/strings.xml                                # label 3 bahasa

specs/024-tautan-privasi/                     # dokumen fitur
```

**Structure Decision**: Dokumen kebijakan adalah sumber tunggal. Salinan lokal di Android adalah duplikasi yang disengaja untuk syarat offline, dan dicatat di quickstart.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- Kebijakan di-host di repo (`docs/PRIVACY.md`) sampai ada situs resmi.
- Satu berkas berisi bagian Indonesia dan Inggris.
- Android selalu menampilkan dialog lokal, dengan tombol buka browser. Ini menjamin offline.
- Dashboard memakai tautan GitHub dan pola salin tautan yang sudah ada.

## Phase 0 / Phase 1

Keluaran: [research.md](research.md), [contracts/privacy-link.md](contracts/privacy-link.md), [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada layanan atau data baru.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
