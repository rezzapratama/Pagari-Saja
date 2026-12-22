# Tasks: Kesehatan Izin Anak

**Input**: Design documents from `specs/020-kid-permission-health/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/permission-health.md, quickstart.md

**Tests**: Disertakan. Konstitusi Prinsip VI mewajibkan uji sebelum pekerjaan dianggap selesai.

**Organization**: Task dikelompokkan per user story. Setiap story dapat diuji sendiri.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Boleh paralel. Berkas berbeda dan tanpa dependensi.
- **[Story]**: US1, US2, US3, atau US4.
- Setiap task memuat path berkas.

## Path Conventions

Proyek multi-platform:

- Inti bersama: `code/opg-core/src/`
- Android: `code/android-agent/app/src/`
- Dashboard: `code/desktop-dashboard/`

---

## Phase 1: Setup

**Purpose**: Kerangka modul dan antarmuka.

- [x] T001 Buat modul `permission` di `code/opg-core/src/permission/mod.rs` dan daftarkan `pub mod permission;` di `code/opg-core/src/lib.rs`
- [x] T002 [P] Buat antarmuka `PermissionStatusReader` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionStatusReader.kt`
- [x] T003 [P] Buat tipe `HealthSnapshot` dan fungsi kosong `sortRows` di `code/desktop-dashboard/src/permission-health.ts`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Model, katalog, kontrak, dan pembaca status. Wajib selesai sebelum semua story.

- [x] T004 Definisikan `Capability`, `CapabilityTier`, `PermissionStatus`, `HealthOverall`, `PermissionState`, `HealthSnapshot`, dan `PermissionError` di `code/opg-core/src/permission/mod.rs`
- [x] T005 [P] Tulis katalog 8 kemampuan dan aturan `requires` di `code/opg-core/src/permission/catalog.rs`
- [x] T006 [P] Implementasikan fungsi `overall()` di `code/opg-core/src/permission/summary.rs`
- [x] T007 Tulis uji unit katalog di `code/opg-core/src/permission/catalog.rs`
- [x] T008 Tulis uji unit `overall()` di `code/opg-core/src/permission/summary.rs`
- [x] T009 Tambah validasi payload JSON `HealthSnapshot` di `code/opg-core/src/permission/mod.rs`
- [x] T010 [P] Tambah `RecordKind::PermissionHealth` dan perbarui `RecordKind::ALL` di `code/opg-core/src/storage/records.rs`
- [x] T011 Implementasikan pembaca status OS di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionStatusReader.kt`
- [x] T012 Implementasikan pemetaan kemampuan ke status di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionCatalog.kt`
- [x] T013 [P] Tulis tes JVM dengan pembaca palsu di `code/android-agent/app/src/test/java/org/openparentalguard/agent/permission/PermissionCatalogTest.kt`

**Checkpoint**: Model, kontrak, dan pembaca status siap. Semua story boleh mulai.

---

## Phase 3: User Story 1 - Anak menyelesaikan checklist izin (Priority: P1) 🎯 MVP

**Goal**: Anak melihat satu daftar izin, memperbaiki tiap baris, lalu menyelesaikan atau melewati.

**Independent Test**: Pasang di perangkat bersih. Selesaikan daftar. Pastikan status segar dan tombol selesai mengikuti empat izin inti.

- [x] T014 [US1] Tambah string resource checklist di `code/android-agent/app/src/main/res/values/strings.xml`
- [x] T015 [P] [US1] Buat kerangka layar daftar di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionActivity.kt`
- [x] T016 [US1] Tambah baris lengkap: nama, alasan, dampak, status, dan tombol perbaikan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionActivity.kt`
- [x] T017 [US1] Tambah pemeriksaan ulang status di `onResume` pada `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionActivity.kt`
- [x] T018 [US1] Tambah aturan tombol selesai dan aksi lewati pada `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionActivity.kt`
- [x] T019 [P] [US1] Daftarkan `PermissionActivity` di `code/android-agent/app/src/main/AndroidManifest.xml`
- [x] T020 [US1] Hubungkan onboarding pertama dan bagian Izin di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T021 [P] [US1] Tulis tes instrumentasi dua titik masuk dan pembaruan `onResume` di `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/permission/PermissionActivityTest.kt`

**Checkpoint**: US1 berfungsi sendiri. Ini MVP.

---

## Phase 4: User Story 2 - Orang tua melihat kesehatan izin (Priority: P2)

**Goal**: Dashboard menampilkan ringkasan dan semua baris, yang bermasalah lebih dulu.

**Independent Test**: Ubah satu izin. Pastikan dashboard menampilkan status baru dan label waktu.

- [x] T022 [P] [US2] Implementasikan penyusunan baris dan pengurutan di `code/desktop-dashboard/src/permission-health.ts`
- [x] T023 [P] [US2] Tulis tes urutan dan label waktu di `code/desktop-dashboard/src/permission-health.test.ts`
- [x] T024 [US2] Tambah panel kesehatan izin di `code/desktop-dashboard/src/main.ts` dan gaya di `code/desktop-dashboard/src/styles.css`
- [x] T025 [US2] Perluas perintah Tauri untuk membaca record `PermissionHealth` di `code/desktop-dashboard/src-tauri/src/lib.rs`
- [x] T026 [US2] Tambah label waktu untuk data lama di `code/desktop-dashboard/src/permission-health.ts`

**Checkpoint**: US1 dan US2 berfungsi sendiri.

---

## Phase 5: User Story 3 - Anak memperbaiki izin dari satu layar (Priority: P3)

**Goal**: Setiap baris jelas, dan status tidak didukung tidak tampil sebagai kegagalan.

**Independent Test**: Uji dengan pengguna awam. Minta mereka menjelaskan fungsi tiap baris.

- [x] T027 [P] [US3] Lengkapi teks dampak tiap kemampuan di `code/android-agent/app/src/main/res/values/strings.xml`
- [x] T028 [US3] Tambah panduan dua langkah untuk aksesibilitas di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionActivity.kt`
- [x] T029 [US3] Tangani status `unsupported` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionCatalog.kt`
- [x] T030 [P] [US3] Tambah tes JVM untuk teks dampak dan `unsupported` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/permission/PermissionCatalogTest.kt`
- [x] T031 [US3] Tambah skenario uji keterbacaan di `specs/020-kid-permission-health/quickstart.md`

**Checkpoint**: Semua baris dapat dipahami tanpa istilah teknis.

---

## Phase 6: User Story 4 - Wali menerima peringatan saat izin dicabut (Priority: P4)

**Goal**: Peringatan gabungan dikirim saat izin inti dicabut.

**Independent Test**: Cabut dua izin berurutan. Pastikan satu peringatan gabungan.

- [x] T032 [P] [US4] Implementasikan jendela 60 detik di `code/opg-core/src/permission/alert.rs`
- [x] T033 [US4] Tulis uji agregasi dan `dedupe_key` di `code/opg-core/src/permission/alert.rs`
- [x] T034 [US4] Buat pemantau perubahan izin di `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionMonitor.kt`
- [x] T035 [US4] Kirim snapshot dan peringatan lewat `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`
- [x] T036 [P] [US4] Tulis tes JVM dedupe di `code/android-agent/app/src/test/java/org/openparentalguard/agent/permission/PermissionMonitorTest.kt`

**Checkpoint**: Peringatan tidak berulang untuk kondisi yang sama.

---

## Phase 7: Polish & Cross-Cutting Concerns

- [x] T037 [P] Jalankan `cargo fmt --all -- --check` dan `cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings`
- [x] T038 [P] Jalankan `cargo test --manifest-path code/opg-core/Cargo.toml`
- [x] T039 Jalankan `cd code/android-agent && ./gradlew testDebugUnitTest assembleDebug`
- [x] T040 Jalankan `cd code/android-agent && ./gradlew connectedDebugAndroidTest` di emulator
- [x] T041 [P] Jalankan `cd code/desktop-dashboard && npm test` dan `cd code/desktop-dashboard/src-tauri && cargo test`
- [x] T042 [P] Audit payload tanpa data pribadi terhadap `specs/020-kid-permission-health/contracts/permission-health.md`
- [x] T043 [P] Audit transparansi indikator di `PermissionActivity.kt` dan `MainActivity.kt`
- [ ] T044 Validasi manual seluruh skenario di `specs/020-kid-permission-health/quickstart.md`
- [x] T045 Perbarui status pekerjaan di `local/ai/memory/status.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- Setup (Phase 1): tanpa dependensi.
- Foundational (Phase 2): setelah Setup. Memblokir semua story.
- User Stories (Phase 3–6): setelah Foundational.
- Polish (Phase 7): setelah story yang dipilih selesai.

### User Story Dependencies

- US1 (P1): setelah Foundational. MVP.
- US2 (P2): setelah Foundational. Dapat paralel dengan US1.
- US3 (P3): setelah US1 T015–T018 karena memakai layar yang sama.
- US4 (P4): setelah Foundational. Dapat paralel dengan US1 dan US2.

### Within Each User Story

- Tes ditulis lebih dulu dan harus gagal.
- Model sebelum layanan.
- Layar sebelum integrasi.
- Story selesai sebelum pindah prioritas.

### Parallel Opportunities

- Setup: T002 dan T003.
- Foundational: T005, T006, T010, dan T013.
- US1: T015 dan T019, lalu T021.
- US2: T022 dan T023.
- US3: T027 dan T030.
- US4: T032 dan T036.
- Polish: T037, T038, T041, T042, dan T043.

---

## Parallel Example: Foundational

```bash
Task: "Tulis katalog 8 kemampuan di code/opg-core/src/permission/catalog.rs"
Task: "Implementasikan overall() di code/opg-core/src/permission/summary.rs"
Task: "Tambah RecordKind::PermissionHealth di code/opg-core/src/storage/records.rs"
```

## Parallel Example: User Story 1

```bash
Task: "Buat kerangka layar di PermissionActivity.kt"
Task: "Daftarkan PermissionActivity di AndroidManifest.xml"
```

---

## Implementation Strategy

### MVP First (User Story 1)

1. Selesaikan Setup.
2. Selesaikan Foundational.
3. Selesaikan US1.
4. Validasi US1 sendiri.
5. Demonstrasikan.

### Incremental Delivery

1. Setup + Foundational → fondasi siap.
2. US1 → MVP.
3. US2 → dashboard terlihat.
4. US3 → teks jelas.
5. US4 → peringatan.
6. Polish → semua gerbang lulus.

---

## Notes

- [P] berarti berkas berbeda dan tanpa dependensi.
- Setiap story dapat diuji sendiri.
- Jangan gabungkan task yang menyentuh berkas sama.
- Commit setelah satu task atau satu kelompok logis.

---

## Phase 8: Convergence

- [ ] T046 Jalankan sisa skenario manual quickstart di desktop dan perangkat nyata, lalu catat bukti SC-001, SC-003, SC-004, SC-006, SC-007, dan SC-009 (missing)
