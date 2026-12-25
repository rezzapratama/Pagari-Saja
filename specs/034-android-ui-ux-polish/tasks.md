---
description: "Task list for Polish UI/UX Android Pagari Saja"
---

# Tasks: Polish UI/UX Android Pagari Saja

**Input**: Design documents from `specs/034-android-ui-ux-polish/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, quickstart.md, checklists/requirements.md

**Tests**: Wajib sesuai Konstitusi VI. Tulis uji perilaku baru lebih dulu dan pastikan gagal sebelum implementasi. Uji regresi boleh lulus sebelum perubahan.

**Organization**: Empat user story dipetakan ke empat PR berurutan.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda)
- **[Story]**: `[US1]`, `[US2]`, `[US3]`, `[US4]`
- Semua path relatif terhadap root repositori.

## Path Conventions

- Sumber Android: `code/android-agent/app/src/main/java/org/openparentalguard/agent/`
- Resource: `code/android-agent/app/src/main/res/`
- Uji JVM: `code/android-agent/app/src/test/java/org/openparentalguard/agent/`
- Uji instrumen: `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/`

---

## Phase 1: Setup

- [x] T001 Catat baseline `git status --short`, `git branch --show-current`, `adb devices -l`, dan `./gradlew testDebugUnitTest --console=plain` di `code/android-agent/`; simpan hasil nyata.

---

## Phase 2: Foundational

- [x] T002 Verifikasi tidak ada perubahan pada `.specify/memory/constitution.md`, token warna `res/values*/colors.xml`, logo `R.drawable.ic_pagari_symbol`, inti Rust, protokol, atau dashboard Tauri.

---

## Phase 3: User Story 1 - State dan waktu benar (Priority: P1) — PR 1

**Goal**: Isian pairing, status LAN, diagnostik terpilih, hitung mundur fokus, dan ikon bilah navigasi bertahan benar.

**Independent Test**: Uji rotasi `MainActivity`/`ReportActivity`, uji teks timer `BlockActivity`, dan periksa bilah sistem pada mode terang/gelap.

### Tests

- [x] T003 [P] [US1] Tambah uji instrumentasi `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/MainActivityStateTest.kt`: rotasi mempertahankan host, port, kode, nama, dan panel LAN terbuka.
- [x] T004 [P] [US1] Perluas `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/ReportActivityTest.kt`: diagnostik yang dilepas tetap dilepas setelah rotasi dan pratinjau lama hilang.
- [x] T005 [P] [US1] Perluas `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/BlockActivityFocusLifecycleTest.kt`: teks sisa waktu berubah sebelum sesi berakhir.

### Implementation

- [x] T006 [US1] Tambah ID stabil di `code/android-agent/app/src/main/res/values/ids.xml` untuk field pairing, tombol, panel LAN, dan kontrol yang diuji.
- [x] T007 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`: pakai ID stabil, simpan/pulihkan state LAN terbuka, dan pertahankan input melewati rotasi.
- [x] T008 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt`: simpan/pulihkan himpunan diagnostik yang dilepas dan batalkan pratinjau setelah rotasi.
- [x] T009 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt`: simpan referensi teks fokus dan perbarui teks pada setiap tick tanpa timer baru.
- [x] T010 [US1] Perbarui `code/android-agent/app/src/main/res/values/themes.xml` dan `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/EdgeToEdge.kt`: atur tampilan ikon bilah navigasi untuk terang/gelap dengan API yang didukung.
- [x] T011 [US1] Verifikasi PR 1: jalankan gate, uji, build, screenshot, review, dan CI. Catat tahap `@impeccable` serta `@impeccable-design-polish`.

---

## Phase 4: User Story 2 - Pesan sistem dan privasi sesuai bahasa (Priority: P1) — PR 2

**Goal**: Teks yang dilihat anak dan orang tua mengikuti bahasa aplikasi pada tiga locale; nama lama hilang.

**Independent Test**: Ganti locale, periksa `Consent.notice`, diagnostik, tombol batal, pesan blokir situs, dukungan Device Owner, dan dialog privasi.

### Tests

- [x] T012 [P] [US2] Perbarui `code/android-agent/app/src/test/java/org/openparentalguard/agent/ConsentTest.kt`: uji daftar kapabilitas yang terlihat secara murni, tanpa teks Inggris tetap.
- [x] T013 [P] [US2] Tambah uji `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/LocalizationActivityTest.kt`: teks `Consent.notice`, nilai diagnostik, tombol batal, dan pesan blokir sesuai tiga locale.
- [x] T014 [P] [US2] Tambah uji statis `UiCopyHygieneTest` untuk nama lama dan `android.R.string.cancel`. Uji juga menolak literal diagnostik `accessibility=` dan `notification=`.

### Implementation

- [x] T015 [US2] Perbarui `code/android-agent/app/src/main/res/values/strings.xml`, `values-en/strings.xml`, dan `values-ms-rMY/strings.xml`: tambah string batal, consent, situs diblokir, dukungan Device Owner, status diagnostik, dan bantuan diagnostik.
- [x] T016 [US2] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/Consent.kt` dan `service/SyncForegroundService.kt`: bentuk teks notifikasi dari resource locale.
- [x] T017 [US2] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/DeviceOwnerTier.kt`: ambil pesan dukungan dari resource.
- [x] T018 [US2] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/service/AppMonitorAccessibilityService.kt`: pesan situs diblokir memakai resource dan "Pagari Saja".
- [x] T019 [US2] Ganti `android.R.string.cancel` di `MainActivity.kt` dan `permission/PermissionActivity.kt` dengan string aplikasi.
- [x] T020 [US2] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/report/Diagnostics.kt`: nilai layanan dan izin memakai nama serta status dari resource.
- [x] T021 [US2] Pisahkan dokumen privasi ke `res/raw/privacy.txt`, `res/raw-en/privacy.txt`, dan `res/raw-ms-rMY/privacy.txt`; pastikan `AboutActivity.kt` membaca resource yang sesuai.
- [x] T022 [US2] Verifikasi PR 2: jalankan `gate-implement`, paritas string, uji JVM, build, uji instrumen terarah, catat `@impeccable` harden/distill/polish dan design-polish Audit/Critique/Polish, lalu review dan CI.

---

## Phase 5: User Story 3 - Alur jelas dan aksesibel (Priority: P2) — PR 3

**Goal**: TalkBack membaca status tanpa glyph, QR dapat dipulihkan, validasi pairing jelas, dan izin terurut serta tidak menduplikasi aksi.

**Independent Test**: Uji properti aksesibilitas, validasi field, pemulihan QR, dan struktur tombol/urutan kapabilitas izin.

### Tests

- [x] T023 [P] [US3] Tambah `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/pairing/QrScannerActivityTest.kt`: penolakan izin/kegagalan menampilkan aksi coba lagi dan isi manual serta pesan live region.
- [x] T024 [P] [US3] Perbarui `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/permission/PermissionActivityTest.kt`: urutan kapabilitas, satu judul, Selesai selalu ada, Lewati hanya kunjungan pertama.
- [x] T025 [P] [US3] Tambah `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/PairingValidationTest.kt`: kolom kosong/tidak valid ditandai dan status terbaca; `contentDescription` status tanpa glyph.

### Implementation

- [x] T026 [US3] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`: validasi field terpadu, status tanpa Toast satu-satunya, dan `contentDescription` status tanpa simbol dekoratif.
- [x] T027 [US3] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/QrScannerActivity.kt`: tambah tombol coba lagi yang hanya tampil saat ditolak/gagal, pertahankan isi manual, dan umumkan pesan.
- [x] T028 [US3] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionActivity.kt`: urutkan INACTIVE → ACTIVE → UNSUPPORTED, tampilkan Lewati hanya pada onboarding, beri ID stabil, dan pertahankan satu aksi utama.
- [x] T029 [US3] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt`: tampilkan bantuan diagnostik, target sentuh 48 dp, dan jarak baris yang terbaca.
- [x] T030 [US3] Verifikasi PR 3: jalankan `gate-implement`, uji JVM, build, uji instrumen terarah, catat `@impeccable` critique/audit/distill dan design-polish Audit/Critique/Polish/Harden, lalu review dan CI.

---

## Phase 6: User Story 4 - Layout, gerak, tablet, dan QA akhir (Priority: P2) — PR 4

**Goal**: Toolbar/sheet tidak melebar, inset aman, teks besar tidak terpotong, animasi dekoratif berulang hilang, transisi konsisten, dan paket bukti final lengkap.

**Independent Test**: Uji lebar terbatas, mode terang/gelap, font besar, kurangi animasi, bottom sheet, dan transisi.

### Tests

- [x] T031 [P] [US4] Tambah `code/android-agent/app/src/test/java/org/openparentalguard/agent/ui/PagariViewsTest.kt`: lebar efektif 360 → 360, 640 → 640, 800 → 640.

### Implementation

- [x] T032 [US4] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/PagariViews.kt`: helper lebar murni, host toolbar maksimal 640 dp, dan hapus pemotongan agresif pada baris.
- [x] T033 [US4] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/PagariBottomSheet.kt`: batasi lebar 640 dp, pusatkan di bawah, dan terapkan inset sistem serta IME.
- [x] T034 [US4] Terapkan host toolbar terbatas di `AboutActivity.kt`, `ReportActivity.kt`, `QrScannerActivity.kt`, dan toolbar kustom `MainActivity.kt`.
- [x] T035 [US4] Hapus animasi logo berulang di `MainActivity.kt` dan pastikan `reduce motion` tetap mematikan transisi.
- [x] T036 [US4] Samakan pemanggilan `navigateFade()` pada pembukaan/penutupan layar sekunder, termasuk `PermissionActivity.kt` dan jalur pemulihan QR.
- [x] T037 [US4] Hapus string yatim dari tiga locale setelah pemakaian final; jangan hapus string yang dirujuk manifest atau XML.
- [x] T038 [US4] Jalankan verifikasi perangkat/emulator: mode terang/gelap, font 1,3 dan lebih besar, kurangi animasi, screenshot semua layar, catat PASS/PARTIAL/BLOCKED per perangkat.
- [x] T039 [US4] Perbarui `local/design/android-ui-ux-package.md` (tim tidak meng-commit berkas ini) dengan bukti tiap PR, skor critique kedua, hasil Live, dan status perangkat aktual.
- [ ] T040 [US4] Verifikasi PR 4: jalankan `gate-implement`, gerbang Android penuh, paritas string, uji instrumen, catat `@impeccable` adapt/polish/critique dan design-polish Animate/Live/Harden/QA akhir, lalu review dan CI.

---

## Dependencies & Execution Order

1. T001-T002 sebelum PR 1.
2. PR 1 = T003-T011, merge lebih dulu.
3. PR 2 = T012-T022, dimulai dari `origin/main` setelah PR 1 merge.
4. PR 3 = T023-T030, dimulai setelah PR 2 merge.
5. PR 4 = T031-T040, dimulai setelah PR 3 merge.
6. Setiap PR mengulang analyze sebelum gate implement karena tim mengubah `tasks.md`.
7. Setiap PR menulis uji lebih dulu dan memastikan uji gagal sebelum implementasi.

## Parallel Opportunities

- T003, T004, T005 berbeda berkas uji.
- T012, T013, T014 berbeda berkas uji.
- T023, T024, T025 berbeda berkas uji.

## Implementation Strategy

- Satu fitur Speckit, empat PR atomik. Jangan mencampur refaktor di luar cakupan.
- Jangan membuat stamp manual. Jalankan gate yang sah sebelum setiap PR.
- Merge melalui CI. Tim mencatat pengujian perangkat fisik atau tablet yang tidak tersedia sebagai BLOCKED, bukan PASS.
- Perbarui berkas lokal audit setelah setiap merge, tetapi tim tidak meng-commit `local/`.
