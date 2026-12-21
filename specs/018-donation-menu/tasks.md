# Tasks: Menu Donasi di Tiga App

**Input**: Design documents from `/specs/018-donation-menu/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/donation-entry.md, quickstart.md

**Tests**: Uji opsional. Satu uji unit URL ditambahkan untuk konstanta Android. Uji i18n dashboard yang sudah ada menutup kunci baru. Uji UI lain manual sesuai quickstart.

**Organization**: Tugas dikelompokkan per user story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda, tanpa dependensi).
- **[Story]**: User story asal tugas.
- Setiap tugas menyebut path berkas persis.

## Path Conventions

Tiga akar app: `code/android-agent/`, `code/ios-agent/Pagari/`, `code/desktop-dashboard/`.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Konstanta URL tetap di Android dan iOS.

- [x] T001 [P] Buat objek `DonationLinks` berisi `dana`, `paypal`, dan daftar berurutan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/DonationLinks.kt`
- [x] T002 [P] Buat enum `DonationLink` berisi `dana` dan `paypal` dengan `url: URL` di `code/ios-agent/Pagari/Sources/Pagari/DonationLinks.swift`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Teks tiga bahasa. Wajib sebelum layar donasi.

- [x] T003 [P] Tambah string `donation`, `donation_hint`, `donation_no_browser`, `donation_copy`, `donation_copied`, `donation_copy_failed`, dan `donation_close` di `code/android-agent/app/src/main/res/values/strings.xml`, `values-en/strings.xml`, dan `values-ms-rMY/strings.xml`
- [x] T004 [P] Tambah `HelpKey` donasi dan terjemahannya dalam `id`, `en`, dan `ms-MY` di `code/ios-agent/Pagari/Sources/PagariKit/HelpText.swift`
- [x] T005 [P] Tambah kunci `help.donation` dan `help.donationHint` untuk `id`, `en`, dan `ms-MY` di `code/desktop-dashboard/src/i18n.ts`

**Checkpoint**: Konstanta dan teks siap. User story boleh mulai.

---

## Phase 3: User Story 1 - Donasi dari Bantuan (Priority: P1) 🎯 MVP

**Goal**: Baris Donasi di grup Bantuan. Layar menampilkan DANA dan PayPal. Tautan membuka browser luar.

**Independent Test**: Buka Bantuan di tiap app, tekan Donasi, tekan DANA, dan periksa URL di browser.

### Implementation for User Story 1

- [x] T006 [US1] Tambah tombol Donasi tepat setelah tombol Laporkan masalah dan dialog dua pilihan yang membuka `Intent.ACTION_VIEW` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T007 [US1] Tambah `NavigationLink` Donasi tepat setelah Laporkan masalah di `code/ios-agent/Pagari/Sources/Pagari/HelpView.swift`
- [x] T008 [US1] Buat `DonationView` dengan dua tombol penyedia yang membuka `UIApplication.open` di `code/ios-agent/Pagari/Sources/Pagari/DonationView.swift`
- [x] T009 [US1] Tambah blok Donasi dengan tautan DANA dan PayPal `target="_blank"` `rel="noopener noreferrer"` di `code/desktop-dashboard/index.html`

**Checkpoint**: US1 berfungsi sendiri di ketiga app.

---

## Phase 4: User Story 2 - Donasi Sukarela dan Transparan (Priority: P2)

**Goal**: Teks menyatakan donasi sukarela dan tidak mengubah fitur. Tidak ada pelacakan.

**Independent Test**: Periksa teks di tiga app dan audit daftar dependensi.

### Implementation for User Story 2

- [x] T010 [US2] Tampilkan `donation_hint` di dialog Android dan pastikan tidak ada data pengguna dikirim di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T011 [US2] Tampilkan `donationHint` di `DonationView` iOS di `code/ios-agent/Pagari/Sources/Pagari/DonationView.swift`
- [x] T012 [US2] Pasang `data-i18n="help.donationHint"` pada teks blok Donasi dashboard di `code/desktop-dashboard/index.html`
- [x] T013 [US2] Audit dependensi dan pastikan tidak ada SDK pembayaran, iklan, atau analitik baru di `code/android-agent/app/build.gradle.kts`, `code/ios-agent/Pagari/Package.swift`, dan `code/desktop-dashboard/package.json`

**Checkpoint**: US2 terbukti dengan teks dan audit.

---

## Phase 5: User Story 3 - Tautan Tidak Dapat Dibuka (Priority: P3)

**Goal**: Galat yang jelas dan opsi Salin tautan.

**Independent Test**: Paksa tautan gagal dibuka, tekan Salin tautan, lalu tempel URL.

### Implementation for User Story 3

- [x] T014 [US3] Tangkap `ActivityNotFoundException`, tampilkan dialog galat, dan sediakan aksi Salin tautan clipboard di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T015 [US3] Tangkap kegagalan buka URL, tampilkan alert, dan sediakan aksi Salin tautan `UIPasteboard` di `code/ios-agent/Pagari/Sources/Pagari/DonationView.swift`
- [x] T016 [P] [US3] Tulis uji unit URL `https`, host, urutan, dan nilai tetap di `code/android-agent/app/src/test/java/org/openparentalguard/agent/DonationLinksTest.kt`

**Checkpoint**: Semua user story mandiri.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Gerbang akhir.

- [x] T017 Jalankan gerbang quickstart: `./gradlew testDebugUnitTest assembleDebug`, `swift test`, `npm test`, `npm run build`, dan `rg` paritas URL sesuai `specs/018-donation-menu/quickstart.md`
- [x] T018 Catat progres di `local/ai/memory/status.md` dan putuskan apakah keputusan URL per platform masuk `docs/decisions.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Tanpa dependensi.
- **Foundational (Phase 2)**: Setelah Setup. Memblokir semua user story.
- **User Stories (Phase 3-5)**: Setelah Foundational.
- **Polish (Phase 6)**: Setelah US1, US2, dan US3.

### User Story Dependencies

- **US1 (P1)**: Mandiri setelah Foundational.
- **US2 (P2)**: Menyentuh berkas yang sama dengan US1. Jalankan setelah US1.
- **US3 (P3)**: Menyentuh berkas yang sama dengan US1 dan US2. Jalankan setelahnya.

### Within Each User Story

- Konstanta dan teks sebelum layar.
- Layar sebelum fallback galat.
- Uji setelah konstanta ada.

### Parallel Opportunities

- T001 dan T002 paralel.
- T003, T004, dan T005 paralel.
- T016 paralel dengan tugas lain setelah T001 selesai.

---

## Implementation Strategy

### MVP First

1. Selesaikan Setup dan Foundational.
2. Selesaikan US1.
3. Validasi US1 di tiga app.

### Incremental Delivery

1. US1 → tampil dan buka tautan.
2. US2 → teks sukarela.
3. US3 → fallback galat.
4. Polish → gerbang quickstart.

---

## Notes

- [P] menandai berkas berbeda tanpa dependensi.
- Semua URL adalah konstanta. Jangan ambil dari input pengguna.
- Jangan menambah SDK pembayaran atau webview.
- Verifikasi uji sebelum melaporkan tugas selesai.
