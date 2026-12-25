---
description: "Task list for feature implementation"
---

# Tasks: Konsistensi Pengecualian untuk Aplikasi yang Diblokir Total

**Input**: Design documents from `/specs/031-konsistensi-pengecualian-blokir-total/`

**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/exceptions.md, quickstart.md

**Tests**: Wajib untuk perubahan ini. Konstitusi VI mewajibkan uji untuk logika inti dan batas perilaku. Uji inti baru adalah uji regresi karena presedensi sudah benar.

**Organization**: Task dikelompokkan per user story. Task backend dijalankan di sesi backend. Task bertanda "Sesi UI/UX (skill impeccable)" dijalankan di sesi terpisah; jangan mencampur perubahan UI ke sesi backend.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel pada sesi yang sama (berkas berbeda, tanpa dependensi pada task belum selesai)
- **[Story]**: User story asal task (`US1`, `US2`, `US3`, `US4`)
- Path berkas ditulis relatif dari akar repositori

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Inisialisasi proyek dan struktur dasar

Tidak ada task. Repositori, crate Rust, dependensi, dan penyimpanan sudah ada. Tidak ada skema atau dependensi baru.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Infrastruktur inti yang wajib selesai sebelum user story

Tidak ada task. Tidak ada infrastruktur bersama baru. Presedensi inti sudah tersedia dan hanya perlu dikunci dengan uji.

---

## Phase 3: User Story 1 - Blokir total menang atas pengecualian sementara (Priority: P1) 🎯 MVP

**Goal**: Mengunci perilaku inti: blokir total selalu menang, pengecualian hanya membuka batas waktu harian dan downtime.

**Independent Test**: Jalankan uji `policy::decision` di `opg-core`. Matriks SC-001 (8 kombinasi) harus menutup paket dengan `BlockedPackage`, sedangkan pengecualian tetap membuka `Downtime` untuk paket yang tidak diblokir total.

### Tests for User Story 1

> Uji adalah uji regresi untuk perilaku inti yang sudah ada. Uji harus lulus terhadap kode inti saat ini tanpa perubahan implementasi inti.

- [x] T001 [P] [US1] Tambah uji regresi di `code/opg-core/src/policy/decision.rs` untuk matriks SC-001: dua paket blokir total (`com.block.a` dan `com.block.b`) dikali empat keadaan, yaitu tanpa pengecualian, pengecualian runtime aktif, pengecualian runtime kedaluwarsa, dan pengecualian dari `rules.app_exceptions` aktif; semua 8 kombinasi harus menghasilkan `Close` dengan `DecisionReason::BlockedPackage`. Tambah uji pengecualian aktif membuka `Downtime`, uji paket yang masuk `blocked_packages` setelah pengecualian aktif tetap `BlockedPackage`, dan pertahankan uji yang ada.

**Checkpoint**: Perilaku inti terbukti dan terkunci. User story ini selesai tanpa perubahan kode produksi.

---

## Phase 4: User Story 2 - Permintaan pengecualian paket blokir total ditolak dengan alasan jelas (Priority: P1)

**Goal**: Backend menolak pemberian dan persetujuan pengecualian untuk paket blokir total tanpa mengubah state. Layar blokir Android tidak menawarkan kontrol permintaan untuk alasan `blocked_package`.

**Independent Test**: Uji state dan IPC mock di sesi backend membuktikan penolakan aman. Uji Android di sesi UI/UX membuktikan kontrol dan alasan sesuai alasan blokir.

### Tests for User Story 2 — Backend

- [x] T002 [P] [US2] Tambah uji unit di modul test `code/desktop-dashboard/src-tauri/src/sync.rs` untuk `SyncState::grant_app_exception` (SC-002 jalur 1): paket di `blocked_packages` ditolak dengan pesan `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.`, `app_exceptions` dan isi store tetap sama setelah galat, pengecualian paket lain tidak terhapus, paket tidak terblokir tetap berhasil, dan paket yang keluar dari daftar blokir dapat diberi pengecualian. Pastikan uji gagal sebelum T004.
- [x] T003 [P] [US2] Tambah uji IPC Tauri di modul test `code/desktop-dashboard/src-tauri/src/lib.rs` memakai pola mock yang ada (SC-002 jalur 2 dan 3): setelah dashboard dibuka, `grant_app_exception` untuk paket blokir total mengembalikan galat; `decide_exception_request` dengan `approve=true` untuk paket blokir total mengembalikan galat, mempertahankan permintaan di `get_exception_requests`, dan tidak menyimpan pengecualian; `approve=false` menghapus permintaan tanpa pengecualian; permintaan paket tidak terblokir tetap dapat disetujui dan menyimpan pengecualian. Pastikan uji gagal sebelum T004.

### Implementation for User Story 2 — Backend

- [x] T004 [US2] Ubah `SyncState::grant_app_exception` di `code/desktop-dashboard/src-tauri/src/sync.rs` agar memeriksa `self.blocked_packages` sebelum membuat `TemporaryException` dan mengembalikan galat `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.` tanpa mutasi memori atau penyimpanan. Biarkan `decide_exception_request` di `code/desktop-dashboard/src-tauri/src/lib.rs` meneruskan galat lewat `?` yang sudah ada (FR-005, FR-006, FR-007, FR-012). API inti `PolicyEngine::grant_exception` tidak diubah.

### Tests and Implementation for User Story 2 — Sesi UI/UX (skill impeccable)

- [x] T005 [US2] Sesi UI/UX (skill impeccable): tambah atau perbarui uji di `code/android-agent/app/src/test/java/org/openparentalguard/agent/ui/BlockActivityTest.kt` dan `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/BlockActivityAccessibilityTest.kt` agar layar blokir tidak menawarkan kontrol permintaan pengecualian untuk alasan `blocked_package`, tetap menawarkannya untuk `time_limit_exceeded` dan `downtime`, dan alasan tersedia dalam bahasa Indonesia, Inggris, dan Melayu. Pastikan uji gagal sebelum T006. Hasil: uji JVM gagal kompilasi karena `offersExceptionRequest` belum ada; uji instrumentasi menemukan tombol `block_request_exception` masih tampil. Setelah T006 lulus: unit 12/12 kelas terkait, instrumentasi 13/13 di `Medium_Phone` API 37.
- [x] T006 [US2] Sesi UI/UX (skill impeccable): ubah `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt` serta `code/android-agent/app/src/main/res/values/strings.xml`, `code/android-agent/app/src/main/res/values-en/strings.xml`, dan `code/android-agent/app/src/main/res/values-ms-rMY/strings.xml` agar kontrol permintaan hilang untuk `blocked_package` dengan alasan jelas dan tetap tampil untuk `time_limit_exceeded`/`downtime`. Jalankan `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, dan `./gradlew connectedDebugAndroidTest` (catat bila perangkat atau emulator tidak tersedia) untuk FR-008, FR-009, FR-015, dan SC-005. Hasil: `block_reason_blocked_package` ditambahkan di tiga bahasa; tombol dan hint disembunyikan untuk `blocked_package`; `testDebugUnitTest assembleDebug` BUILD SUCCESSFUL; `connectedDebugAndroidTest` 13 tes lulus (0 gagal) di emulator `Medium_Phone` API 37; paritas string OK; perangkat fisik belum diuji.

**Checkpoint**: Jalur backend T001–T004 siap divalidasi. T005–T009 tetap dikerjakan di sesi UI/UX terpisah setelah T004.

---

## Phase 5: User Story 3 - Dashboard menampilkan kontrol pengecualian sesuai aturan (Priority: P2)

**Goal**: Dashboard menyembunyikan atau menonaktifkan kontrol izin untuk paket blokir total dengan alasan jelas dalam tiga bahasa, sementara persetujuan batas waktu/downtime tetap tersedia.

**Independent Test**: Uji helper dan validasi UI dengan minimal tiga paket blokir total membuktikan 0 kontrol izinkan yang dapat dipakai, alasan dipahami penguji, dan jalur ke-4 SC-002 tidak mengirim permintaan.

### Tests and Implementation for User Story 3 — Sesi UI/UX (skill impeccable)

- [x] T007 [US3] Sesi UI/UX (skill impeccable): tambah uji di `code/desktop-dashboard/src/exception-controls.test.ts` (buat bila perlu) dan `code/desktop-dashboard/src/i18n.test.ts` untuk aturan kontrol paket blokir total, ketersediaan persetujuan permintaan batas waktu/downtime, dan teks alasan Indonesia, Inggris, serta Melayu. Pastikan uji gagal sebelum T008. Hasil: uji gagal karena modul `exception-controls.ts` belum ada (2 uji gagal).
- [x] T008 [US3] Sesi UI/UX (skill impeccable): implementasikan kontrol dan alasan di `code/desktop-dashboard/src/main.ts`, `code/desktop-dashboard/index.html`, `code/desktop-dashboard/src/dom-i18n.ts`, dan helper `code/desktop-dashboard/src/exception-controls.ts` bila diperlukan. Tombol "Izinkan 15 mnt" dan kontrol persetujuan permintaan untuk paket blokir total MUST disembunyikan atau dinonaktifkan dengan alasan jelas; persetujuan permintaan batas waktu/downtime MUST tetap tersedia (FR-010, FR-011, FR-015). Hasil: `TOTAL_BLOCK_REASON` dan `canGrantException`/`canApproveExceptionRequest` dipakai di `main.ts`; tidak ada tombol Izinkan yang dirender untuk paket di `get_blocked_apps` atau permintaan paket blokir total; teks alasan tersedia di id/en/ms-MY; galat persetujuan ditangkap ke `#exception-requests-status`.
- [x] T009 [US3] Sesi UI/UX (skill impeccable): validasi SC-003 dan jalur ke-4 SC-002 di dashboard dengan minimal 3 paket blokir total: 0 kontrol izinkan yang dapat dipakai, 100 persen item menampilkan alasan yang dipahami penguji, teks tersedia di tiga bahasa, dan dapat dibaca pembaca layar. Periksa `code/desktop-dashboard/src/main.ts`, `code/desktop-dashboard/src/dom-i18n.ts`, dan `code/desktop-dashboard/index.html`; jalankan `npm test` dan `npm run build`. Hasil: uji 3 paket membuktikan `canGrantException` dan `canApproveExceptionRequest` false untuk semua; `main.ts` hanya membuat tombol "Izinkan 15 mnt" di dalam penjaga `canApproveExceptionRequest`/`canGrantException`; teks alasan berupa teks DOM biasa (dibaca pembaca layar) dalam tiga bahasa; `npm test` 54 lulus (0 gagal); `npm run build` sukses.

---

## Phase 6: User Story 4 - Sinkronisasi menolak dan kebijakan tetap menutup paket blokir total (Priority: P2)

**Goal**: Membuktikan pengecualian lama yang tersimpan dan payload aturan tidak dapat membuka paket blokir total, sementara pengecualian batas waktu/downtime tetap bekerja.

**Independent Test**: Uji integrasi di `sync.rs` mengubah state dengan paket blokir total dan pengecualian lama menjadi JSON aturan, memuatnya ke `PolicyEngine`, dan membuktikan keputusan tetap `BlockedPackage`.

### Tests for User Story 4

- [x] T010 [US4] Tambah uji integrasi di `code/desktop-dashboard/src-tauri/src/sync.rs`: siapkan `SyncState` berisi paket di `blocked_packages` dan pengecualian lama aktif di `app_exceptions` dengan mengisi field `app_exceptions` langsung atau memuat fixture `app-exceptions.json` lama (jangan memanggil `grant_app_exception`); muat `rules_json(&s)` ke `opg_core::policy::PolicyEngine::replace_rules_json` dan pastikan `decide_app_at` mengembalikan `Close` dengan `DecisionReason::BlockedPackage`. Sertakan paket tidak terblokir dengan pengecualian batas waktu dan downtime yang tetap menghasilkan `Allow` (FR-012, FR-013, FR-016). Uji bergantung pada T004 untuk urutan berkas yang sama.

**Checkpoint**: Jalur state, payload aturan, dan evaluasi inti konsisten untuk backend.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Verifikasi gerbang backend, catat keputusan, dan jaga batas sesi

- [x] T011 [P] Jalankan gerbang `opg-core`: `cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check`, `cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings`, dan `cargo test --manifest-path code/opg-core/Cargo.toml`.
- [x] T012 [P] Jalankan gerbang dashboard Tauri: `cargo fmt --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all -- --check`, `cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings`, dan `cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml`.
- [x] T013 [P] Tambah entri bertanggal di `docs/decisions.md` untuk keputusan: blokir total menang atas pengecualian sementara, pengecualian hanya untuk batas waktu harian dan jadwal downtime, pemberian/persetujuan pada jalur state/sync dan dashboard ditolak, sedangkan API kebijakan inti tetap menerima dan menyimpan pengecualian tanpa pernah membukanya.
- [x] T014 Periksa `git status --short` dan `git diff --name-only` di akhir sesi backend; pastikan hanya berkas backend, uji, dokumen, dan spec yang berubah. Berkas `code/desktop-dashboard/src/main.ts`, `code/desktop-dashboard/index.html`, `code/desktop-dashboard/src/dom-i18n.ts`, `code/desktop-dashboard/src/exception-controls.ts`, `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt`, dan resource string/i18n hanya boleh berubah di sesi UI/UX terpisah.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Tidak ada task.
- **Foundational (Phase 2)**: Tidak ada task.
- **User Story 1 (Phase 3)**: T001 dapat mulai langsung dan tidak bergantung pada task lain.
- **User Story 2 (Phase 4)**: T002 dan T003 ditulis lebih dulu dan harus gagal. T004 bergantung pada T002 dan T003. T005 dan T006 dijalankan di sesi UI/UX terpisah setelah kontrak T004 tersedia; T006 bergantung pada T005.
- **User Story 3 (Phase 5)**: T007, T008, dan T009 dijalankan di sesi UI/UX terpisah. T007 gagal sebelum T008; T009 bergantung pada T006 dan T008.
- **User Story 4 (Phase 6)**: T010 bergantung pada T004 karena mengubah `sync.rs` yang sama dan memakai kontrak penolakan.
- **Polish (Phase 7)**: T011, T012, dan T013 berjalan setelah T004 dan T010. T014 terakhir di sesi backend, sebelum perubahan UI sesi terpisah.

### Within Each User Story

- Tulis uji gagal lebih dulu untuk US2 backend (T002, T003) lalu implementasikan T004.
- Tulis uji gagal lebih dulu untuk UI: T005 sebelum T006, T007 sebelum T008.
- T001 dan T010 adalah uji regresi yang membuktikan perilaku yang sudah benar; keduanya harus lulus setelah ditulis.
- Jangan menandai fitur selesai penuh sebelum T005–T009 lulus di sesi UI/UX.

### Parallel Opportunities

- T002 dan T003 dapat ditulis bersamaan di sesi backend (berkas berbeda).
- T011, T012, dan T013 dapat dijalankan bersamaan setelah T004 dan T010 (berkas berbeda).
- Di sesi UI/UX, T006 dan T008 menyentuh berkas berbeda sehingga dapat dikerjakan paralel setelah uji masing-masing gagal.

---

## Parallel Example: Backend

```bash
# Tulis uji yang diharapkan gagal secara paralel:
Task: "T002 Tambah uji unit SyncState::grant_app_exception di sync.rs"
Task: "T003 Tambah uji IPC Tauri decide_exception_request di lib.rs"

# Setelah keduanya gagal, implementasikan T004 di sync.rs.
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Selesaikan T001 untuk mengunci presedensi inti.
2. Hentikan dan validasi uji `policy::decision` lulus.

### Incremental Delivery

1. T001 → perilaku inti terbukti.
2. T002–T004 → state dan IPC backend menolak paket blokir total.
3. T010 → integrasi payload aturan dan evaluasi inti terbukti.
4. T011–T014 → gerbang backend lulus, keputusan tercatat, batas sesi bersih.
5. T005–T009 → sesi UI/UX terpisah dengan skill `impeccable` menyelesaikan kontrol dashboard dan Android, lokalisasi, serta uji aksesibilitas. Setelah itu fitur boleh dinyatakan selesai penuh.

---

## Notes

- [P] = berkas berbeda dan tidak bergantung pada task belum selesai pada sesi yang sama.
- Nomor user story mengikuti `spec.md`: US1, US2, US3, US4.
- Tidak ada perubahan format JSON, skema storage, UniFFI, atau izin perintah.
- Task T005–T009 adalah sesi UI/UX terpisah; jangan commit perubahan UI dari sesi backend.
- Matriks SC-001 ada di T001. Empat jalur SC-002 ada di T002 (jalur 1), T003 (jalur 2–3), dan T009 (jalur 4). Fixture pengecualian lama ada di T010.
