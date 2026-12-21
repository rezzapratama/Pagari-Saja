# Tasks: Sembunyikan Donasi di Build Toko

**Input**: Design documents from `/specs/019-hide-donation-store/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/store-build.md, quickstart.md

**Tests**: Tidak ada uji unit baru. Verifikasi memakai inspeksi artefak build dan gerbang uji yang ada.

**Organization**: Tugas dikelompokkan per user story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda, tanpa dependensi).
- **[Story]**: User story asal tugas.
- Setiap tugas menyebut path berkas persis.

## Path Conventions

`code/android-agent/`, `code/ios-agent/Pagari/`, `code/desktop-dashboard/`.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Menyiapkan flag build di masing-masing platform.

- [x] T001 [P] Aktifkan `buildFeatures.buildConfig` dan tambah `buildConfigField("boolean", "SHOW_DONATION", "true")` di `defaultConfig` pada `code/android-agent/app/build.gradle.kts`
- [x] T002 [P] Tambah pembacaan environment `PAGARI_STORE_BUILD` dan `swiftSettings: [.define("STORE_BUILD")]` untuk target `Pagari` pada `code/ios-agent/Pagari/Package.swift`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Kanal toko dan pembungkusan kode donasi iOS.

- [x] T003 Tambah build type `store` yang mewarisi `release` dengan `buildConfigField("boolean", "SHOW_DONATION", "false")` dan `matchingFallbacks += listOf("release")` pada `code/android-agent/app/build.gradle.kts`
- [x] T004 [P] Bungkus isi `code/ios-agent/Pagari/Sources/Pagari/DonationLinks.swift` dengan `#if !STORE_BUILD`
- [x] T005 [P] Bungkus isi `code/ios-agent/Pagari/Sources/Pagari/DonationView.swift` dengan `#if !STORE_BUILD`

**Checkpoint**: Kanal toko tersedia. Donasi belum dijaga di titik tampil.

---

## Phase 3: User Story 1 - Build Toko Tanpa Donasi (Priority: P1) 🎯 MVP

**Goal**: Build toko Android dan iOS tidak menampilkan donasi.

**Independent Test**: Buat build toko kedua platform, buka Bantuan, dan pastikan tidak ada baris Donasi.

### Implementation for User Story 1

- [x] T006 [US1] Jaga penambahan `donationButton` ke layout dengan `BuildConfig.SHOW_DONATION` pada `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T007 [US1] Bungkus `NavigationLink` Donasi dengan `#if !STORE_BUILD` pada `code/ios-agent/Pagari/Sources/Pagari/HelpView.swift`

**Checkpoint**: Kanal toko tidak menampilkan donasi.

---

## Phase 4: User Story 2 - Build Internal Tetap Menampilkan Donasi (Priority: P2)

**Goal**: Build debug, release, dan iOS biasa tidak berubah.

**Independent Test**: Buka Donasi pada build internal Android dan iOS.

### Implementation for User Story 2

- [x] T008 [US2] Periksa nilai `SHOW_DONATION=true` pada `code/android-agent/app/build/generated/source/buildConfig/debug/org/openparentalguard/agent/BuildConfig.java`
- [x] T009 [US2] Periksa bahwa `strings code/ios-agent/Pagari/xtool/Pagari.app/Pagari` memuat URL donasi pada build internal
- [x] T010 [US2] Periksa blok Donasi dashboard dengan `rg -n 'help.donation' code/desktop-dashboard/index.html code/desktop-dashboard/src/i18n.ts` dan `npm test`

---

## Phase 5: User Story 3 - Bukti Build Toko (Priority: P3)

**Goal**: Bukti dari artefak build, bukan asumsi.

**Independent Test**: Periksa BuildConfig Android dan string binary iOS.

### Implementation for User Story 3

- [x] T011 [US3] Bangun `assembleDebug` dan `assembleStore`, lalu periksa `SHOW_DONATION` pada `code/android-agent/app/build/generated/source/buildConfig/{debug,store}/org/openparentalguard/agent/BuildConfig.java` dengan nilai `true` dan `false`
- [x] T012 [US3] Bangun iOS internal dan toko dengan `./build.sh` dan `PAGARI_STORE_BUILD=1 ./build.sh`, lalu periksa `strings xtool/Pagari.app/Pagari | rg 'm\.dana\.id'` pada `code/ios-agent/Pagari` dengan hasil ada dan tidak ada
- [x] T013 [US3] Jalankan `testDebugUnitTest` Android, `swift test` iOS, serta `npm test` dan `npm run build` dashboard

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Dokumentasi dan cek manual.

- [x] T014 Catat kanal build toko di `docs/decisions.md` dan progres di `local/ai/memory/status.md`
- [x] T015 Catat cek manual: emulator Android tidak dapat menjalankan app karena libopg_core.so lama (di luar scope); bukti build dipakai di T011-T013
---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Tanpa dependensi.
- **Foundational (Phase 2)**: T003 setelah T001. T004 dan T005 setelah T002.
- **US1 (Phase 3)**: T006 setelah T003. T007 setelah T004 dan T005.
- **US2 (Phase 4)**: Setelah US1.
- **US3 (Phase 5)**: Setelah US1 dan US2.
- **Polish (Phase 6)**: Setelah US3.

### Parallel Opportunities

- T001 dan T002 paralel.
- T004 dan T005 paralel setelah T002.

---

## Implementation Strategy

### MVP First

1. Setup dan Foundational.
2. US1: build toko menyembunyikan donasi.
3. Verifikasi artefak US3.

### Incremental Delivery

1. Flag build.
2. Penjagaan titik tampil.
3. Bukti artefak.
4. Dokumentasi.

---

## Notes

- Build toko Android: `./gradlew assembleStore`.
- Build toko iOS: `PAGARI_STORE_BUILD=1 ./build.sh`.
- Jangan mengubah dashboard.
- Jangan menambah dependensi.

---

## Phase 7: Remediation (Temuan Analisis)

**Purpose**: Menutup temuan I1, G1, G2, dan G3 dari analisis spec 019.

- [x] T016 [US3] Jalankan `testStoreUnitTest` Android dan catat hasil pada `code/android-agent`
- [x] T017 [US3] Verifikasi FR-006: tunjukkan build toko hanya menjagakan donasi dan `help_report`, `help_language`, serta `help_about` tetap ada di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`, `code/ios-agent/Pagari/Sources/Pagari/HelpView.swift`, dan `code/desktop-dashboard/index.html`
- [x] T018 [US3] Audit FR-007: tunjukkan tidak ada dependensi atau SDK baru di `code/android-agent/app/build.gradle.kts`, `code/ios-agent/Pagari/Package.swift`, dan `code/desktop-dashboard/package.json`
- [x] T019 [US3] Verifikasi FR-009: tunjukkan kondisi `SHOW_DONATION` dan `STORE_BUILD` tidak bergantung bahasa, dan string donasi ada di tiga bahasa pada `code/android-agent/app/src/main/res/values*/strings.xml`
