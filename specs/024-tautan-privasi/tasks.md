# Tasks: Tautan Privasi

**Input**: Design documents from `specs/024-tautan-privasi/`

**Prerequisites**: plan.md, spec.md, research.md, contracts/

**Tests**: Tidak ada logika inti baru. Verifikasi berupa build dan pemeriksaan tautan.

## Format: `[ID] [P?] [Story] Description`

## Phase 1: Setup

- [x] T001 Jalankan baseline: `./gradlew testDebugUnitTest` dan `assembleDebug` di `code/android-agent`, `npm test` di `code/desktop-dashboard`.

## Phase 2: Foundational

- [x] T002 Tulis `docs/PRIVACY.md` (Indonesia dan Inggris, versi, tanggal, data yang diproses, penyimpanan lokal, pengiriman, pihak ketiga, izin, kontak, tautan `SECURITY.md`).

## Phase 3: User Story 1 - Tautan di tiga permukaan (P1)

- [x] T003 [P] [US1] Tambah tautan "Kebijakan privasi" di `README.md`.
- [x] T004 [P] [US1] Tambah tautan privasi di footer `code/desktop-dashboard/index.html` dan penanganannya di `code/desktop-dashboard/src/main.ts` (buka browser, fallback salin tautan).
- [x] T005 [US1] Tambah baris "Kebijakan privasi" di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/AboutActivity.kt` yang membuka dialog lokal dengan tombol browser.

## Phase 4: User Story 2 - Kebijakan jujur dan lengkap (P1)

- [x] T006 [P] [US2] Salin kebijakan ke `code/android-agent/app/src/main/res/raw/privacy.txt` dan pastikan versi/tanggal sama dengan sumber.
- [x] T007 [P] [US2] Tambah label privasi ke `values/strings.xml`, `values-en/strings.xml`, dan `values-ms-rMY/strings.xml`.

## Phase 5: User Story 3 - Offline (P2)

- [x] T008 [US3] Pastikan dialog membaca `res/raw/privacy.txt` tanpa jaringan dan tombol browser menangani `ActivityNotFoundException`.

## Phase 6: Polish

- [x] T009 Jalankan `assembleDebug`, `testDebugUnitTest`, `npm test`, dan `npm run build`.
- [x] T010 Jalankan `/speckit-analyze` lalu `/speckit-converge` untuk 024 dan catat sisa temuan.

## Dependencies

- T001 → T002.
- T002 → T003, T004, T005, T006, T007.
- T005 → T008.
- T009 setelah semua, lalu T010.

## Implementation Strategy

MVP = US1 + US2: tautan di tiga tempat dengan dokumen lengkap. US3 menutup syarat offline. Perubahan kecil; satu PR.

## Phase 7: Bukti Susulan (027)

- [x] T011 [P] [US1] Tunjuk satu alamat kebijakan: `docs/PRIVACY.md` dipakai README, `PRIVACY_URL` di `config.ts`, dan `privacy_url` Android (SC-001).
- [x] T012 [P] [US3] Tunjuk fallback salin tautan di `AboutActivity.openPrivacy` saat `ActivityNotFoundException` (FR-008).
