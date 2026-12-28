# Tasks: Tambah Ikon Menu dan Motion Android

**Input**: Design documents dari `specs/035-menu-icon-motion/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, quickstart.md, checklists/requirements.md

**Tests**: Wajib sesuai Konstitusi VI. Tulis uji perilaku baru lebih dulu dan pastikan gagal sebelum implementasi. Uji regresi boleh lulus sebelum perubahan.

**Organization**: Sepuluh user story dipetakan ke fase berurutan. Prioritas P1 lebih dulu.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda)
- **[Story]**: `[US1]` sampai `[US10]`
- Semua path relatif terhadap root repositori.

## Path Conventions

- Sumber Android: `code/android-agent/app/src/main/java/org/openparentalguard/agent/`
- Resource: `code/android-agent/app/src/main/res/`
- Uji JVM: `code/android-agent/app/src/test/java/org/openparentalguard/agent/`
- Uji instrumen: `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/`

---

## Phase 1: Setup

- [x] T001 Catat baseline `git status --short`, `git branch --show-current`, `adb devices -l`, dan `./gradlew testDebugUnitTest --console=plain` di `code/android-agent/`; simpan hasil nyata.
- [x] T002 Verifikasi tidak ada perubahan pada token warna terkunci di `res/values*/colors.xml`, logo `R.drawable.ic_pagari_symbol`, inti Rust, protokol, atau dashboard Tauri.

---

## Phase 2: Foundational

**Purpose**: Helper bersama yang dipakai semua user story.

- [x] T003 Tambah `PagariViews.icon(context, iconRes, contentDescription, tintRes)` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/PagariViews.kt`: ukuran 24 dp, tint dari warna tema, `contentDescription` wajib, dan fallback `ic_menu_generic`.
- [x] T004 Perluas parameter `PagariViews.row` dengan `iconRes: Int?` dan `iconTintRes: Int?`; ikon tampil di kiri judul tanpa mengubah `contentDescription` gabungan baris yang dapat diklik.
- [x] T005 [P] Tambah dimensi `icon_menu` 24 dp di `code/android-agent/app/src/main/res/values/dimens.xml` dan warna status ikon di `res/values/colors.xml` serta `res/values-night/colors.xml` tanpa mengubah token yang terkunci.
- [x] T006 [P] Tambah string deskripsi ikon dan deskripsi fallback di `res/values/strings.xml`, `values-en/strings.xml`, dan `values-ms-rMY/strings.xml`; tampilkan paritas tiga locale.
- [x] T007 Tambah 25 custom drawable XML di `code/android-agent/app/src/main/res/drawable/` untuk ikon menu utama (10), izin inti (8), izin perangkat (3), tentang (4), termasuk `ic_menu_generic.xml`; ukuran viewport 24 dp.

---

## Phase 3: User Story 1 - Setiap menu memiliki ikon visual (Priority: P1)

**Goal**: Setiap baris menu di layar utama, izin, dan tentang menampilkan ikon 24 dp di kiri judul.

**Independent Test**: Buka layar utama, izin, dan tentang; periksa ikon 24 dp di setiap baris dan skala benar pada layar lebar.

### Tests

- [x] T008 [P] [US1] Tambah uji instrumen `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/MenuIconTest.kt`: setiap baris menu utama, izin, dan tentang memiliki `ImageView` 24 dp di kiri judul.
- [x] T009 [P] [US1] Tambah uji JVM `code/android-agent/app/src/test/java/org/openparentalguard/agent/ui/MenuIconResourcesTest.kt`: semua resource ikon menu ada dan berukuran 24 dp.

### Implementation

- [x] T010 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`: petakan ikon untuk baris LAN lanjutan, panduan pairing, ringkasan izin, dan tombol SOS.
- [x] T011 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/permission/PermissionActivity.kt`: petakan ikon untuk setiap kapabilitas inti dan baris perangkat (komunikasi, panggilan, media).
- [x] T012 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/AboutActivity.kt`: petakan ikon untuk laporan, dukungan, privasi, dan bahasa.
- [x] T013 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt` dan layar lain yang memakai `PagariViews.row`: pastikan ikon tetap proporsional pada layar lebar.

**Checkpoint**: US1 selesai dan dapat diuji sendiri.

---

## Phase 4: User Story 9 - Ikon dengan deskripsi aksesibilitas (Priority: P1)

**Goal**: Setiap ikon memiliki `contentDescription` bermakna atau deskripsi fallback.

**Independent Test**: Aktifkan TalkBack; fokus pada setiap ikon menu dan periksa deskripsi fungsi terbaca.

### Tests

- [x] T014 [P] [US9] Perluas `MenuIconTest.kt`: setiap ikon menu memiliki `contentDescription` non-kosong dan bukan nama resource; deskripsi fallback dipakai saat string kosong dan ikon dekoratif SOS ditandai `IMPORTANT_FOR_ACCESSIBILITY_NO`.

### Implementation

- [x] T015 [US9] Lengkapi `contentDescription` pada setiap ikon di `PagariViews.icon`; pakai `R.string.icon_desc_fallback` saat string kosong.
- [x] T016 [US9] Pastikan ikon dekoratif di dalam baris yang dapat diklik tidak menggandakan bacaan TalkBack; baris tetap memakai `rowDescription`.

**Checkpoint**: US9 selesai dan dapat diuji sendiri.

---

## Phase 5: User Story 5 - Ikon menampilkan status dinamis (Priority: P2)

**Goal**: Warna ikon mengikuti status aktual: hijau aktif, merah nonaktif, abu-abu tidak didukung.

**Independent Test**: Buka layar izin; periksa warna ikon untuk setiap status dan setelah refresh.

### Tests

- [x] T017 [P] [US5] Tambah uji instrumen di `PermissionActivityTest.kt`: warna ikon mengikuti status `ACTIVE`, `INACTIVE`, dan `UNSUPPORTED` (enum `PermissionStatus` tidak memiliki `REJECTED`).

### Implementation

- [x] T018 [US5] Perbarui `PermissionActivity.kt`: teruskan tint status ke parameter ikon dan perbarui saat daftar di-refresh.
- [x] T019 [US5] Perbarui `PagariViews.row`: pakai `statusColorRes` untuk tint ikon status tanpa mengubah titik status atau teks status.

**Checkpoint**: US5 selesai dan dapat diuji sendiri.

---

## Phase 6: User Story 2 - Layar menampilkan skeleton screen saat memuat (Priority: P2)

**Goal**: Layar yang memuat data menampilkan skeleton screen instan lalu menggantinya dengan konten asli atau pesan kesalahan.

**Independent Test**: Buka layar laporan dan layar utama; periksa skeleton tampil saat memuat dan hilang saat selesai atau gagal.

### Tests

- [x] T020 [P] [US2] Tambah uji instrumen `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/SkeletonScreenTest.kt`: skeleton tampil segera, hilang saat konten siap, dan berhenti saat gagal.

### Implementation

- [x] T021 [US2] Tambah helper `PagariSkeleton` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/PagariSkeleton.kt`: baris placeholder dengan animasi shimmer halus dan dukungan kurangi animasi.
- [x] T022 [US2] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/ReportActivity.kt`: tampilkan skeleton saat diagnostik dimuat, ganti dengan konten saat siap, dan hentikan saat gagal.
- [x] T023 [US2] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`: tampilkan skeleton di area ringkasan izin saat status izin dimuat asinkron.
- [x] T024 [US2] Batasi durasi skeleton maksimal 5 detik dengan `PagariSkeleton.withTimeout` di `ReportActivity` dan `MainActivity`, lalu tampilkan pesan kesalahan saat gagal.

**Checkpoint**: US2 selesai dan dapat diuji sendiri.

---

## Phase 7: User Story 6 - Skeleton screen meniru tata letak konten asli (Priority: P2)

**Goal**: Jumlah baris dan posisi elemen skeleton sama dengan konten asli.

**Independent Test**: Buka layar laporan; bandingkan tata letak skeleton dengan konten asli.

### Tests

- [x] T025 [P] [US6] Perluas `SkeletonScreenTest.kt`: jumlah baris skeleton tetap (6 diagnostik, 2 ringkasan izin) dan urutan vertikal cocok dengan area konten asli.

### Implementation

- [x] T026 [US6] Samakan struktur skeleton laporan dengan kartu diagnostik dan field laporan di `ReportActivity.kt`.
- [x] T027 [US6] Samakan struktur skeleton ringkasan izin dengan baris status asli.

**Checkpoint**: US6 selesai dan dapat diuji sendiri.

---

## Phase 8: User Story 3 - Aksi pengguna memberikan respons segera (optimistic UI) (Priority: P2)

**Goal**: Tombol aksi utama berubah visual maksimal 100 ms setelah ditekan dan rollback saat gagal.

**Independent Test**: Tekan tombol aksi utama; periksa perubahan visual instan, konfirmasi, dan rollback dengan pesan kesalahan.

### Tests

- [x] T028 [P] [US3] Tambah uji JVM `code/android-agent/app/src/test/java/org/openparentalguard/agent/ui/OptimisticUiStateTest.kt`: transisi `IDLE -> PENDING -> CONFIRMED -> IDLE` dan `PENDING -> FAILED -> ROLLED_BACK -> IDLE`, termasuk eksekusi immediate action secara sinkron.

### Implementation

- [x] T029 [US3] Tambah helper state optimistic UI di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/PagariOptimistic.kt`: status pending, konfirmasi, gagal, rollback, dan respons visual instan (≤ 100 ms).
- [x] T030 [US3] Terapkan optimistic UI pada tombol aksi utama di `MainActivity.kt`, `permission/PermissionActivity.kt`, dan `ui/BlockActivity.kt`: perubahan warna/centang/status instan.
- [x] T031 [US3] Tampilkan pesan kesalahan jelas dan pulihkan state sebelumnya saat aksi gagal.

**Checkpoint**: US3 selesai dan dapat diuji sendiri.

---

## Phase 9: User Story 7 - Optimistic UI dengan penanganan conflict (Priority: P2)

**Goal**: Perubahan data latar belakang saat optimistic aktif ditangani tanpa kehilangan data.

**Independent Test**: Aktifkan optimistic state lalu ubah data latar belakang; periksa conflict ditangani dan pengguna dapat memilih data.

### Tests

- [x] T032 [P] [US7] Perluas `OptimisticUiStateTest.kt`: conflict tanpa pilihan memakai data terbaru; conflict dengan konfirmasi menunggu pilihan pengguna.

### Implementation

- [x] T033 [US7] Tambah `ConflictHandler` di `PagariOptimistic.kt`: bandingkan nilai lokal dan masuk, pilih `LATEST_WINS` atau minta konfirmasi.
- [x] T034 [US7] Tampilkan dialog pilihan data yang dipertahankan saat conflict meminta konfirmasi; terapkan pilihan pengguna.

**Checkpoint**: US7 selesai dan dapat diuji sendiri.

---

## Phase 10: User Story 4 - Motion transisi halus antar layar (Priority: P3)

**Goal**: Transisi antar layar memakai fade/slide halus maksimal 300 ms dan berhenti saat kurangi animasi aktif.

**Independent Test**: Pindah utama, izin, laporan, tentang, dan kembali; ukur durasi dan periksa kurangi animasi.

### Tests

- [x] T035 [P] [US4] Tambah uji JVM `code/android-agent/app/src/test/java/org/openparentalguard/agent/ui/PagariMotionTest.kt`: durasi transisi maksimal 300 ms dan easing ease-out.

### Implementation

- [x] T036 [US4] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/PagariMotion.kt`: tambah transisi fade/slide konsisten, easing ease-out, dan penghentian saat `animationsEnabled()` false.
- [x] T037 [US4] Tambah animasi XML enter/exit fade dan slide di `code/android-agent/app/src/main/res/anim/` dengan durasi maksimal 300 ms dan interpolator decelerate.
- [x] T038 [US4] Terapkan transisi pada navigasi `MainActivity.kt`, `permission/PermissionActivity.kt`, `ui/AboutActivity.kt`, `ui/ReportActivity.kt`, dan `ui/BlockActivity.kt`.

**Checkpoint**: US4 selesai dan dapat diuji sendiri.

---

## Phase 11: User Story 8 - Motion enter dan exit layar (Priority: P3)

**Goal**: Setiap layar memiliki animasi masuk dan keluar, berhenti saat kurangi animasi aktif.

**Independent Test**: Buka dan tutup layar izin; periksa animasi enter dan exit.

### Tests

- [x] T039 [P] [US8] Perluas `PagariMotionTest.kt`: durasi enter dan exit menjadi 0 saat kurangi animasi aktif (`animatedDuration`).

### Implementation

- [x] T040 [US8] Terapkan `enterContent` dan animasi exit pada `MainActivity.kt`, `permission/PermissionActivity.kt`, `ui/AboutActivity.kt`, `ui/ReportActivity.kt`, `ui/BlockActivity.kt`, dan `pairing/QrScannerActivity.kt` (toolbar, tombol kembali utama, dan tombol beranda blokir).
- [x] T041 [US8] Batasi transisi berulang saat tombol ditekan cepat agar animasi tidak menumpuk.

**Checkpoint**: US8 selesai dan dapat diuji sendiri.

---

## Phase 12: User Story 10 - Loading state gabungan skeleton dan optimistic UI (Priority: P3)

**Goal**: Skeleton dan optimistic UI bekerja bersama tanpa bentrokan saat aksi dan pemuatan terjadi bersamaan.

**Independent Test**: Tekan aksi yang memuat data; periksa optimistic tampil di tombol sementara skeleton tampil di area data.

### Tests

- [x] T042 [P] [US10] Perluas `OptimisticUiStateTest.kt` dan `SkeletonScreenTest.kt`: optimistic hanya mengubah area aksi sementara skeleton mengisi area data.

### Implementation

- [x] T043 [US10] Koordinasikan `PagariSkeleton` dan `PagariOptimistic` pada layar yang memuat data saat aksi aktif; pastikan keduanya tidak menimpa area satu sama lain.

**Checkpoint**: US10 selesai dan dapat diuji sendiri.

---

## Phase 13: Polish dan Verifikasi

- [x] T044 Jalankan `./gradlew testDebugUnitTest --console=plain`, `./gradlew assembleDebug --console=plain`, dan `bash ../scripts/check-strings-parity.sh` di `code/android-agent/`; catat keluaran nyata.
- [x] T045 Pasang APK debug di emulator API 37, jalankan uji instrumentasi terarah, dan ambil tangkapan layar mode terang, gelap, dan tablet.
- [x] T046 Perbarui checklist implementasi, catat status PARTIAL atau BLOCKED untuk perangkat fisik, TalkBack, dan CI, lalu jalankan review read-only.
