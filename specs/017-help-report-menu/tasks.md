# Tasks: Menu Bantuan, Laporan Masalah, dan Bahasa (017)

**Input**: Design documents from `specs/017-help-report-menu/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: Disertakan untuk logika inti dan modul murni, karena Prinsip VI konstitusi mewajibkan test-first. Uji UI otomatis tidak dibuat; verifikasi UI lewat `quickstart.md`.

**Organization**: Tugas dikelompokkan per user story agar setiap cerita dapat diimplementasikan dan diuji sendiri.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda, tanpa dependensi)
- **[Story]**: US1 sampai US5 sesuai spec.md
- Setiap tugas memuat path berkas persis

## Path Conventions

- Inti bersama: `code/opg-core/`
- Android: `code/android-agent/app/src/`
- iOS: `code/ios-agent/Pagari/`
- Dashboard: `code/desktop-dashboard/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Menyiapkan modul, sumber daya terjemahan, dan konfigurasi dasar.

- [x] T001 [P] Tambah `pub mod report;` dan ekspor tipe laporan di `code/opg-core/src/lib.rs`
- [x] T002 [P] Pisahkan seluruh teks UI Android ke `code/android-agent/app/src/main/res/values/strings.xml`, lalu buat folder `values-en/` dan `values-ms-rMY/`
- [x] T003 [P] Buat kerangka kamus bertipe `id`/`en`/`ms-MY` di `code/desktop-dashboard/src/i18n.ts`
- [x] T004 [P] Buat String Catalog base Indonesia di `code/ios-agent/Pagari/Sources/Pagari/Resources/Localizable.xcstrings` (selesai sebagai kamus `HelpText`, bukan xcstrings)
- [x] T005 [P] Tambah FileProvider dan `res/xml/file_paths.xml` untuk lampiran laporan di `code/android-agent/app/src/main/AndroidManifest.xml`
- [x] T006 [P] Tambah konstanta alamat dukungan `support_email` di `code/android-agent/app/src/main/res/values/config.xml`
- [x] T007 [P] Tambah konstanta `SUPPORT_EMAIL` di `code/ios-agent/Pagari/Sources/Pagari/SupportContact.swift`
- [x] T008 [P] Tambah konstanta `SUPPORT_EMAIL` di `code/desktop-dashboard/src/config.ts`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Mesin laporan bersama dan penyimpanan preferensi bahasa. Semua user story bergantung pada fase ini.

**⚠️ CRITICAL**: Tidak ada user story yang boleh dimulai sebelum fase ini selesai.

- [x] T009 [P] Tulis uji gagal untuk validasi `ReportDraft` di `code/opg-core/src/report.rs`
- [x] T010 Tulis uji gagal untuk pembersihan dan allowlist `DiagnosticItem` di `code/opg-core/src/report.rs`
- [x] T011 Implementasikan `ReportError` dan tipe `ReportDraft`, `DiagnosticItem`, `ReportInput`, `RenderedReport` di `code/opg-core/src/report.rs` (dep T009, T010)
- [x] T012 Implementasikan `build_report()` dengan label `id`, `en`, dan `ms-MY` di `code/opg-core/src/report.rs` (dep T011)
- [x] T013 [P] Tulis uji gagal resolusi bahasa dashboard di `code/desktop-dashboard/src/i18n.test.ts`
- [x] T014 Implementasikan `resolveLanguage` dan tipe `LanguageCode` di `code/desktop-dashboard/src/i18n.ts` (dep T013)
- [x] T015 [P] Implementasikan `LanguageStore` Android di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/LanguageStore.kt`
- [x] T016 [P] Implementasikan logika murni `LanguagePreference` di `code/ios-agent/Pagari/Sources/PagariKit/LanguagePreference.swift`
- [x] T017 [P] Implementasikan `LanguageStore` iOS di `code/ios-agent/Pagari/Sources/Pagari/LanguageStore.swift` (dep T016)
- [x] T018 [P] Buat `code/android-agent/app/src/main/res/xml/locales_config.xml` berisi `id`, `en`, `ms-MY`
- [x] T019 Daftarkan `android:localeConfig` di `code/android-agent/app/src/main/AndroidManifest.xml` (dep T018)

**Checkpoint**: Mesin laporan dan preferensi bahasa siap. User story dapat dimulai.

---

## Phase 3: User Story 1 - Laporkan masalah lewat email (Priority: P1) 🎯 MVP

**Goal**: Pengguna membuka Bantuan, mengisi formulir, dan app email terbuka dengan laporan terisi.

**Independent Test**: Isi dua kolom wajib di tiap app, tekan Kirim, dan pastikan app email terbuka dengan tujuan dan subjek benar. Tidak ada email terkirim otomatis.

### Tests for User Story 1 ⚠️

> **NOTE: Tulis uji dulu, pastikan gagal sebelum implementasi.**

- [x] T020 [P] [US1] Uji `build_report()` menghasilkan subjek tetap dan body lengkap di `code/opg-core/src/report.rs`
- [x] T021 [P] [US1] Uji perakit laporan dashboard di `code/desktop-dashboard/src/report.test.ts`

### Implementation for User Story 1

- [x] T022 [US1] Kumpulkan diagnostik perangkat Android di `code/android-agent/app/src/main/java/org/openparentalguard/agent/report/Diagnostics.kt`
- [x] T023 [US1] Buat layar formulir laporan Android dengan pesan galat per field di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt`
- [x] T024 [US1] Tambah bagian Bantuan dan tombol Laporkan masalah di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` (dep T023)
- [x] T025 [US1] Kirim email lewat `ACTION_SEND` dengan `SUPPORT_EMAIL` dan lampiran FileProvider di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt` (dep T005, T023)
- [x] T026 [US1] Kumpulkan diagnostik perangkat iOS di `code/ios-agent/Pagari/Sources/Pagari/Diagnostics.swift`
- [x] T027 [US1] Buat formulir laporan iOS dengan pesan galat per field dan share sheet dengan `SUPPORT_EMAIL` serta lampiran `.txt` saat laporan panjang di `code/ios-agent/Pagari/Sources/Pagari/ReportView.swift`
- [x] T028 [US1] Tambah Section Bantuan di `code/ios-agent/Pagari/Sources/Pagari/HomeView.swift` (dep T027)
- [x] T029 [US1] Buat perakit laporan dashboard di `code/desktop-dashboard/src/report.ts` (dep T021)
- [x] T030 [US1] Tambah grup Bantuan dan tautan email di `code/desktop-dashboard/index.html`
- [x] T031 [US1] Sambungkan aksi Bantuan dengan pesan galat per field ke perakit laporan dan `SUPPORT_EMAIL` di `code/desktop-dashboard/src/main.ts` (dep T029, T030)

**Checkpoint**: US1 dapat dikirim sendiri sebagai MVP.

---

## Phase 4: User Story 2 - Tinjau dan redaksi diagnostik (Priority: P2)

**Goal**: Pratinjau sebelum kirim, setiap field dapat dihapus, tidak ada data sensitif.

**Independent Test**: Buka pratinjau, hapus satu field, kirim, dan pastikan field itu tidak muncul di app email.

### Tests for User Story 2 ⚠️

- [x] T032 [P] [US2] Uji ambang `MAX_BODY_CHARS` dan ringkasan lampiran di `code/opg-core/src/report.rs`
- [x] T033 [US2] Uji tidak ada token, nama perangkat, atau domain di hasil laporan di `code/opg-core/src/report.rs`

### Implementation for User Story 2

- [x] T034 [US2] Implementasikan `body_summary`, `body_full`, dan `needs_attachment` di `code/opg-core/src/report.rs` (dep T032, T033)
- [x] T035 [US2] Tambah pratinjau dan penghapusan field di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt` (dep T034)
- [x] T036 [US2] Tambah pratinjau dan penghapusan field di `code/ios-agent/Pagari/Sources/Pagari/ReportView.swift` (dep T034)
- [x] T037 [US2] Tambah pratinjau dan penghapusan field di `code/desktop-dashboard/src/main.ts` (dep T034)
- [x] T038 [P] [US2] Tambah teks peringatan email ke `code/android-agent/app/src/main/res/values/strings.xml`
- [x] T039 [P] [US2] Tambah teks peringatan email ke `code/ios-agent/Pagari/Sources/PagariKit/HelpText.swift`
- [x] T040 [P] [US2] Tambah teks peringatan email ke `code/desktop-dashboard/src/i18n.ts`

**Checkpoint**: Laporan aman ditinjau sebelum keluar dari perangkat.

---

## Phase 5: User Story 3 - Salin atau unduh laporan (Priority: P3)

**Goal**: Laporan tetap bisa dipakai tanpa app email.

**Independent Test**: Tanpa app email, salin laporan dan tempel di catatan. Di dashboard, unduh dan buka berkas `.txt`.

### Tests for User Story 3 ⚠️

- [x] T041 [P] [US3] Uji isi berkas unduhan dashboard di `code/desktop-dashboard/src/report.test.ts`

### Implementation for User Story 3

- [x] T042 [US3] Tambah tombol Salin laporan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt`
- [x] T043 [US3] Tambah tombol Salin laporan di `code/ios-agent/Pagari/Sources/Pagari/ReportView.swift`
- [x] T044 [US3] Tambah tombol Salin laporan dan Unduh laporan dengan `Blob` di `code/desktop-dashboard/src/main.ts` (dep T041)
- [x] T045 [US3] Tangani perangkat tanpa app email dengan pesan dan tombol Salin di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt`

**Checkpoint**: Semua kanal cadangan bekerja.

---

## Phase 6: User Story 4 - Tentang dan konsistensi bahasa Indonesia (Priority: P3)

**Goal**: Tidak ada teks Inggris hardcoded. Halaman Tentang menampilkan versi dan alamat dukungan.

**Independent Test**: Buka setiap layar di tiap app dan pastikan semua teks berbahasa Indonesia sebagai default.

### Implementation for User Story 4

- [x] T046 [P] [US4] Terjemahkan teks Inggris ke string resource di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T047 [P] [US4] Terjemahkan teks Inggris ke string resource di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/QrScannerActivity.kt`
- [x] T048 [P] [US4] Terjemahkan teks Inggris ke string resource di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt`
- [x] T049 [US4] Tambah halaman Tentang dengan versi app dan alamat dukungan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` (dep T002)
- [x] T050 [US4] Buat HelpView dengan daftar Bantuan dan halaman Tentang di `code/ios-agent/Pagari/Sources/Pagari/HelpView.swift`
- [x] T051 [US4] Tambah halaman Tentang di `code/desktop-dashboard/index.html`

**Checkpoint**: Konsistensi bahasa Indonesia tercapai.

---

## Phase 7: User Story 5 - Pilih bahasa antarmuka (Priority: P3)

**Goal**: Pengguna memilih Indonesia, Inggris, atau Melayu Malaysia. Pilihan bertahan.

**Independent Test**: Ganti bahasa di tiap app, tutup, buka lagi, dan pastikan pilihan tetap serta isi formulir tidak hilang.

### Tests for User Story 5 ⚠️

- [x] T052 [P] [US5] Uji presedensi bahasa Android di `code/android-agent/app/src/test/java/org/openparentalguard/agent/ui/LanguageStoreTest.kt`
- [x] T053 [P] [US5] Uji `LanguagePreference` iOS di `code/ios-agent/Pagari/Tests/PagariKitTests/LanguagePreferenceTests.swift`
- [x] T054 [P] [US5] Uji persistensi bahasa dan isi formulir bertahan saat bahasa berganti di `code/desktop-dashboard/src/i18n.test.ts`

### Implementation for User Story 5

- [x] T055 [US5] Tambah pemilih bahasa di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` (dep T015, T019, T052)
- [x] T056 [US5] Tambah pemilih bahasa di `code/ios-agent/Pagari/Sources/Pagari/HelpView.swift` (dep T017, T050, T053)
- [x] T057 [US5] Tambah pemilih bahasa di `code/desktop-dashboard/src/main.ts` (dep T014, T054)
- [x] T058 [P] [US5] Lengkapi terjemahan Inggris Android di `code/android-agent/app/src/main/res/values-en/strings.xml`
- [x] T059 [P] [US5] Lengkapi terjemahan Melayu Malaysia Android di `code/android-agent/app/src/main/res/values-ms-rMY/strings.xml`
- [x] T060 [P] [US5] Lengkapi terjemahan Inggris iOS di `code/ios-agent/Pagari/Sources/PagariKit/HelpText.swift`
- [x] T061 [US5] Lengkapi terjemahan Melayu Malaysia iOS di `code/ios-agent/Pagari/Sources/PagariKit/HelpText.swift`
- [x] T062 [P] [US5] Lengkapi kamus Inggris dashboard di `code/desktop-dashboard/src/i18n.ts`
- [x] T063 [US5] Lengkapi kamus Melayu Malaysia dashboard di `code/desktop-dashboard/src/i18n.ts`
- [x] T064 [US5] Ganti format tanggal dan angka ke locale aktif di `code/desktop-dashboard/src/main.ts`
- [x] T065 [US5] Pastikan format waktu diagnostik Android memakai locale aktif di `code/android-agent/app/src/main/java/org/openparentalguard/agent/report/Diagnostics.kt`
- [x] T066 [US5] Pastikan format waktu diagnostik iOS memakai locale aktif di `code/ios-agent/Pagari/Sources/Pagari/Diagnostics.swift`

**Checkpoint**: Ketiga bahasa bekerja di ketiga app.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [x] T067 Jalankan gerbang Rust: `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, dan `cargo test` di `code/opg-core/`
- [x] T068 Jalankan gerbang Android: `./gradlew testDebugUnitTest` dan `./gradlew assembleDebug` di `code/android-agent/`
- [x] T069 Jalankan gerbang iOS: `swift test` di `code/ios-agent/Pagari/`, lalu periksa semua kunci `HelpText` punya terjemahan `id`, `en`, dan `ms-MY`
- [x] T070 Jalankan gerbang dashboard: `npm test` dan `npm run build` di `code/desktop-dashboard/`
- [x] T071 Jalankan cek manual dari `specs/017-help-report-menu/quickstart.md`: layout tiga bahasa, isi formulir bertahan saat ganti bahasa di Android dan iOS, dan pemeriksaan privasi (Android, iOS, dan dashboard diverifikasi; layout iOS diperiksa lewat screenshot simulator tiga bahasa)
- [x] T072 Catat keputusan bahasa default dan kanal dukungan di `docs/decisions.md`
- [x] T073 Periksa diff akhir: tanpa rahasia, tanpa hasil build, dan tanpa berkas `local/`

---

## Catatan Implementasi

- iOS memakai kamus `HelpText` di `PagariKit`, bukan String Catalog. Build xtool/SwiftPM tidak memuat bundel resource. Ini mengganti pendekatan T004, T060, dan T061.
- Dashboard memakai `dom-i18n.ts`: kamus teks sumber Indonesia untuk seluruh teks statis `index.html`, plus pengamat mutasi untuk teks yang dirender `main.ts`. Teks interpolasi yang tidak cocok tetap Indonesia sesuai fallback FR-018.
- T033 dibuktikan lewat tipe allowlist: `ReportInput` tidak punya field token, nama perangkat, atau domain. Tidak ada uji string.
- Format waktu laporan disusun inti Rust dalam UTC. Tampilan waktu di app memakai bahasa antarmuka aktif: Android dan iOS lewat locale pilihan (T065, T066), dashboard lewat `formatDateTime` (T064).
- T071-T073 butuh perangkat atau emulator, keputusan dokumentasi, dan pemeriksaan diff akhir.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Fase 1)**: Tanpa dependensi.
- **Foundational (Fase 2)**: Depends on Setup. Memblokir semua user story.
- **US1 (Fase 3)**: Depends on Foundational. Inti MVP.
- **US2 (Fase 4)**: Depends on US1 (pratinjau butuh formulir) dan T034.
- **US3 (Fase 5)**: Depends on US1.
- **US4 (Fase 6)**: Depends on Setup. Dapat jalan paralel dengan US1.
- **US5 (Fase 7)**: Depends on Foundational (T014-T019) dan US4 (teks sudah di sumber daya).
- **Polish (Fase 8)**: Depends on semua fase.

### Within Each User Story

1. Uji ditulis dan gagal.
2. Lalu implementasi.
3. Lalu verifikasi cerita selesai.

### Parallel Opportunities

- Setup: T001-T008 berjalan paralel.
- Foundational: T009, T013, T015, T016, T017, T018 berjalan paralel setelah struktur ada.
- US1: T020 dan T021 paralel. T022 dan T026 paralel.
- US2: T038-T040 paralel.
- US5: T052-T054 paralel. T058-T060 dan T062 paralel.

### Parallel Example: US1

```text
T020 Uji build_report (opg-core)
T021 Uji perakit dashboard (dashboard)
T022 Diagnostik Android
T026 Diagnostik iOS
```

---

## Requirement Traceability

| Kebutuhan | Fase | Task |
|---|---|---|
| FR-001, FR-013, FR-014 | US4 | T046-T051 |
| FR-002-FR-005, FR-007 | US1 | T020-T031 |
| FR-006, FR-011, FR-012 | US2 | T032-T040 |
| FR-008-FR-010 | US3 | T041-T045 |
| FR-015-FR-021 | US5 | T052-T066 |
| FR-018 lintas app, SC-001-SC-010 | Polish dan Convergence | T067-T081 |

## Implementation Strategy

### MVP First (US1 saja)

1. Fase 1 dan 2.
2. Fase 3 (US1).
3. Uji: kirim laporan dari ketiga app.
4. Hentikan dan validasi MVP.

### Incremental Delivery

1. MVP (US1).
2. US2: pratinjau dan redaksi.
3. US3: salin dan unduh.
4. US4: Tentang dan konsistensi bahasa.
5. US5: pemilih bahasa.
6. Polish.

### Suggested MVP Scope

US1 saja: formulir dan email terisi di ketiga app.

## Phase 9: Convergence

- [x] T074 [US4] Lokalkan seluruh teks UI iOS di luar Bantuan (`HomeView`, `PairingView`, `ContentView`) per FR-018 (partial)
- [x] T075 [US5] Lokalkan seluruh teks UI dashboard ke kamus i18n, bukan hanya grup Bantuan, per FR-018 (partial)
- [x] T076 [US1] Lengkapi diagnostik iOS: status izin, layanan aktif, versi aturan, dan kode galat terakhir per FR-004 (partial)
- [x] T077 [US1] Lengkapi diagnostik dashboard: status pairing, versi aturan, dan kode galat terakhir per FR-004 (partial)
- [x] T078 [US2] Tampilkan label diagnostik Android dalam bahasa aktif, bukan nama enum, per FR-018 (partial)

---

## Phase 10: Convergence

- [x] T079 [US1] Simpan kode galat terakhir beserta waktu di Android dan dashboard, lalu tampilkan sebagai diagnostik per FR-004 (partial)
- [x] T080 [US5] Tutup celah teks interpolasi dashboard yang tidak cocok dengan kamus i18n per FR-018 (partial)

---

## Phase 11: Convergence

- [x] T081 Lengkapi terjemahan Android yang hilang di `values-en` dan `values-ms-rMY` (termasuk `section_*`, `more_options`, dan teks persetujuan pairing) per FR-018

---
- [x] T081 Lengkapi terjemahan Android yang hilang di `values-en` dan `values-ms-rMY` (termasuk `section_*`, `more_options`, dan teks persetujuan pairing) per FR-018 (partial)

---

## Phase 12: Convergence

- [ ] T082 [P] Batalkan pratinjau (`rendered`) setiap kali isi formulir berubah, sehingga Kirim/Salin tidak mengirim laporan lama, di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt` dan `code/ios-agent/Pagari/Sources/Pagari/ReportView.swift` per edge case pratinjau setelah perubahan (partial)
- [ ] T083 [P] Tangani penolakan clipboard: tampilkan pesan galat dan biarkan isi tetap di pratinjau, di `code/desktop-dashboard/src/main.ts` per edge case clipboard ditolak (partial)
