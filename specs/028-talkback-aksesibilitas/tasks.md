# Tasks: Dukungan TalkBack

**Input**: Design documents from `specs/028-talkback-aksesibilitas/`

**Prerequisites**: plan.md, spec.md, research.md

**Tests**: Uji JVM untuk helper murni. Uji runtime TalkBack butuh emulator atau perangkat.

**Organization**: Dikelompokkan per user story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel.
- **[Story]**: US1, US2, US3.

## Phase 1: Setup

- [x] T001 Jalankan baseline: `./gradlew testDebugUnitTest` dan `assembleDebug` di `code/android-agent`.
- [x] T002 Inventaris elemen interaktif per layar: Main, Blokir, Laporan, Tentang, Izin, Pemindai QR, dan bottom sheet. Catat label yang ada dan yang hilang.

## Phase 2: Foundational

- [x] T003 Tulis `docs/ACCESSIBILITY.md`: aturan label, peran, urutan fokus yang diharapkan per layar, live region, penanganan dialog, batas keamanan, panduan walkthrough, dan ringkasan temuan dari `local/design/android-ui-ux-package.md`.
- [x] T004 Tambah helper di `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/PagariViews.kt`: pasang label, tandai dekoratif, atur live region, dan simpan serta pulihkan fokus dialog.
- [x] T005 Tambah uji JVM untuk helper murni: label tidak kosong, elemen dekoratif ditandai, dan dedupe pengumuman.

## Phase 3: User Story 1 - Operasikan layar utama (P1)

**Goal**: Setiap elemen interaktif punya label dan urutan fokus yang benar.

**Independent Test**: Selesaikan alur utama hanya dengan TalkBack.

- [x] T006 [P] [US1] `MainActivity.kt`: label tombol, ikon dekoratif, dan urutan fokus.
- [x] T007 [P] [US1] `ui/BlockActivity.kt`: dialog blokir membacakan judul, alasan, dan tombol; fokus kembali saat ditutup.
- [x] T008 [P] [US1] `ui/ReportActivity.kt`: daftar laporan terbaca; header sebagai heading.
- [x] T009 [P] [US1] `ui/AboutActivity.kt`: baris Tentang dan tautan privasi berlabel; dialog privasi mengembalikan fokus.
- [x] T010 [P] [US1] `permission/PermissionActivity.kt`: setiap izin punya label, status, dan aksi.
- [x] T011 [P] [US1] `pairing/QrScannerActivity.kt` dan `ui/PagariBottomSheet.kt`: kamera dan sheet berlabel; fokus pindah dan kembali.
- [x] T012 [US1] `service/AppMonitorAccessibilityService.kt`: pastikan layanan tidak mematikan layanan lain dan tidak bergantung TalkBack.
- [x] T013 [US1] Tambah kunci label baru ke `values/strings.xml`, `values-en/strings.xml`, dan `values-ms-rMY/strings.xml`.

## Phase 4: User Story 2 - Status dinamis diumumkan (P2)

**Goal**: Perubahan status penting diumumkan tanpa spam.

**Independent Test**: Mulai sesi fokus dan periksa pengumuman sisa waktu.

- [x] T014 [US2] Pasang live region pada status sinkronisasi, sisa waktu fokus, dan sesi kamera. Dedupe nilai yang sama.
- [x] T015 [P] [US2] Tambah uji JVM: pengumuman hanya saat nilai berubah.

## Phase 5: User Story 3 - Uji runtime tercatat (P3)

**Goal**: Walkthrough TalkBack lima layar tercatat.

**Independent Test**: Ikuti `quickstart.md` dan periksa catatan hasil.

- [x] T016 [US3] (butuh perangkat) Walkthrough TalkBack lima layar. Catat hasil dan severity di `docs/ACCESSIBILITY.md`. Hasil: 4 alur lulus traversal TalkBack; Blokir lulus uji instrumented `BlockActivityAccessibilityTest`.
- [x] T017 [US3] Bila TalkBack tidak tersedia, catat tunda di `docs/decisions.md` dengan pemicu tinjau.
- [x] T020 [P] [US1] Periksa APK hasil build tidak memuat paket TalkBack (SC-004).
- [x] T021 [P] [US3] (butuh perangkat) Catat skor dimensi Adaptivitas audit setelah walkthrough. Skor akhir: 4/4 (keputusan peninjau, 2026-12-24); skor 3/4 dicatat 2026-12-23. Alasan di `docs/ACCESSIBILITY.md`.
- [x] T022 [P] [US1] Uji batas keamanan: TalkBack tidak membuka kontrol hentikan fokus di ponsel anak (FR-008).
- [x] T023 [P] [US1] (butuh perangkat) Uji jebakan fokus dan aksi kembali pada setiap layar (FR-007). Hasil: 10 stop unik tanpa jebakan; dialog memindahkan fokus dan BACK mengembalikannya. Layar Blokir dan QR ditinjau dari kode.
- [x] T024 [P] [US1] Tinjau diff: tidak ada dependensi baru dan tidak ada panggilan jaringan baru (FR-012).

## Phase 6: Polish

- [x] T018 Jalankan `testDebugUnitTest`, `assembleDebug`, dan `code/scripts/check-strings-parity.sh`.
- [x] T019 Jalankan `/speckit-analyze` lalu `/speckit-converge` untuk 028 dan catat sisa temuan.

## Dependencies

- T001 → T002 → T003/T004 → T005.
- T004 → T006–T013.
- T006–T013 → T014 → T015.
- T014 → T016 → T017.
- T018 setelah semua, lalu T019.

## Parallel Example

```text
T006 (Main) || T007 (Blokir) || T008 (Laporan) || T009 (Tentang) || T010 (Izin) || T011 (QR + sheet)
```

## Implementation Strategy

MVP = US1: semua layar berlabel dan fokus benar. US2 menambah pengumuman. US3 menutup bukti runtime.
