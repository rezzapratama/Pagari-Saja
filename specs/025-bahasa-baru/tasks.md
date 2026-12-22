# Tasks: Bahasa Baru

**Input**: Design documents from `specs/025-bahasa-baru/`

**Prerequisites**: plan.md, spec.md, research.md, contracts/

**Tests**: Pemeriksaan paritas kunci dan uji bahasa yang ada.

## Format: `[ID] [P?] [Story] Description`

## Phase 1: Setup

- [x] T001 Jalankan baseline: `./gradlew testDebugUnitTest` di `code/android-agent` dan `npm test` di `code/desktop-dashboard`.

## Phase 2: Foundational

- [x] T002 [P] Tulis `code/scripts/check-strings-parity.sh` (direktori resource opsional, abaikan `translatable="false"`, keluar 1 dengan daftar kunci hilang).
- [x] T003 [P] Pasang skrip di `.github/workflows/android.yml` sebagai langkah sebelum build.

## Phase 3: User Story 1 - Pilih bahasa (P1)

- [x] T004 Verifikasi pemilih bahasa Android dan dashboard memakai daftar yang sama (`id`, `en`, `ms-MY`) dan tambah uji paritas daftar bila belum ada.

## Phase 4: User Story 2 - Tambah bahasa tanpa ubah kode (P2)

- [x] T005 Lengkapi tiga kunci yang hilang (`web_filter_channel`, `web_filter_notice_title`, `web_filter_notice_text`) di `values-en/strings.xml` dan `values-ms-rMY/strings.xml`.
- [x] T006 Tulis `docs/i18n.md`: daftar bahasa, berkas yang harus diubah, fallback, paritas, dan catatan RTL.

## Phase 5: User Story 3 - Teks konsisten (P3)

- [x] T007 Jalankan skrip paritas; pastikan lulus setelah T005, dan gagal pada salinan sementara yang kehilangan satu kunci.

## Phase 6: Polish

- [x] T008 Jalankan `assembleDebug`, `testDebugUnitTest`, dan `npm test`.
- [x] T009 Jalankan `/speckit-analyze` lalu `/speckit-converge` untuk 025 dan catat sisa temuan.

## Dependencies

- T001 → T002 → T003.
- T004, T006 paralel setelah T001.
- T005 → T007.
- T008 setelah semua, lalu T009.

## Implementation Strategy

MVP = US1 + US2: semua kunci lengkap dan ada pemeriksaan otomatis. US3 memastikan pemeriksaan benar-benar menangkap kekurangan.

## Phase 7: Bukti Susulan (027)

- [x] T010 [P] [US3] Tunjuk uji format tanggal: `formatDateTime` di `i18n.ts` memakai `Intl.DateTimeFormat(language)`, diuji di `i18n.test.ts` baris 50–51 (FR-007). Uji tata letak teks panjang ditunda (lihat `docs/decisions.md`).
