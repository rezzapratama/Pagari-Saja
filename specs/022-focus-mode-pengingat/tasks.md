# Tasks: Focus Mode dan Pengingat 5 Menit

**Input**: Design documents from `specs/022-focus-mode-pengingat/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Uji otomatis diminta oleh konstitusi VI untuk logika inti. Uji perangkat ditandai.

**Organization**: Dikelompokkan per user story agar tiap bagian dapat diuji sendiri.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda, tanpa ketergantungan).
- **[Story]**: US1, US2, US3.

## Phase 1: Setup

- [x] T001 Jalankan baseline dan catat hasilnya: `cargo test` di `code/opg-core`, `cargo test` di `code/desktop-dashboard/src-tauri`, `./gradlew testDebugUnitTest` di `code/android-agent`, dan `npm test` di `code/desktop-dashboard`.

## Phase 2: Foundational

- [x] T002 [P] Tambah `FocusSession` (started_at_ms, ends_at_ms, duration_ms, blocked_packages) dan field aditif `focus: Option<FocusSession>` di `code/opg-core/src/policy/model.rs`; pastikan JSON lama tetap terbaca lewat uji serde.
- [x] T003 [P] Buat `code/opg-core/src/policy/focus.rs`: validasi sesi (durasi 5..120 menit, waktu berakhir, nama paket) dan `remaining_ms(ends_at_ms, duration_ms, started_elapsed_ms, now_ms, elapsed_now_ms)` yang memakai nilai terkecil; tambah uji termasuk jam mundur dan jam maju.
- [x] T004 Tambah `DecisionReason::Focus` dan evaluasi sesi di `code/opg-core/src/policy/decision.rs` antara batas waktu dan downtime, dengan pengecualian `always_allowed`, telepon darurat, Pengaturan, dan aksesibilitas; tambah uji urutan dan pengecualian.
- [x] T005 [P] Tambah `FocusStore` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/FocusStore.kt` (simpan sesi, `started_elapsed_ms`, `reminder_sent`, `last_status`, hitung sisa waktu) dan uji JVM di `app/src/test/.../sync/FocusStoreTest.kt`.
- [x] T006 [P] Baca field `focus` dari JSON aturan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RulesStore.kt` dan tambah uji parse.

## Phase 3: User Story 1 - Orang tua memulai sesi (P1)

**Goal**: Orang tua dapat memulai dan menghentikan sesi dari dashboard, dan sesi tersimpan di aturan perangkat.

**Independent Test**: Mulai sesi 10 menit dari dashboard, lalu baca aturan perangkat dan status di UI.

- [x] T007 [P] [US1] Tambah `FocusStatus` dan penyimpanan sesi ke aturan perangkat di `code/desktop-dashboard/src-tauri/src/sync.rs`.
- [x] T008 [US1] Tambah perintah `get_focus_session`, `start_focus_session`, dan `stop_focus_session` di `code/desktop-dashboard/src-tauri/src/lib.rs` dengan validasi durasi dan penggantian sesi lama.
- [x] T009 [P] [US1] Daftarkan ketiga perintah di `code/desktop-dashboard/src-tauri/src/access.rs` dan masukkan start/stop ke `SENSITIVE_COMMANDS` di `lock.rs`.
- [x] T010 [P] [US1] Tambah uji Rust: mulai menulis sesi, sesi baru menggantikan lama, hentikan menghapus sesi, durasi tidak sah ditolak, dan riwayat sesi tercatat tanpa data aplikasi lain (di `lib.rs`/`sync.rs` modul tests).
- [x] T011 [P] [US1] Tambah form durasi, daftar aplikasi, tombol mulai/hentikan, dan status sisa waktu di `code/desktop-dashboard/index.html` serta `src/main.ts`.
- [x] T012 [P] [US1] Tambah uji UI dashboard di `code/desktop-dashboard/src/focus.test.ts` untuk validasi durasi dan tampilan status.

## Phase 4: User Story 2 - Anak melihat sisa waktu dan pengingat (P2)

**Goal**: Ponsel menampilkan sisa waktu dan mengirim tepat satu pengingat lima menit.

**Independent Test**: Mulai sesi 10 menit dan periksa notifikasi pengingat muncul sekali.

- [x] T013 [US2] Simpan sesi yang diterima ke `FocusStore` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` setelah tarik aturan berhasil. Bila ponsel offline saat sesi dimulai, tandai `waiting` dan berlaku penuh saat tersambung.
- [x] T014 [P] [US2] Tambah notifikasi tetap sisa waktu dan pengingat lima menit di layanan latar yang ada (`code/android-agent/.../service/`), dengan tanda `reminder_sent` agar tidak berulang.
- [x] T015 [P] [US2] Tambah teks layar aplikasi diblokir (sisa waktu dan jam selesai) di `code/android-agent/app/src/main/res/values/strings.xml`, tanpa kontrol berhenti di ponsel anak.
- [x] T016 [P] [US2] Tambah uji JVM: pengingat hanya sekali, sisa waktu ≤ 5 menit memicu, sesi selesai menghapus notifikasi (di `FocusStoreTest.kt`).
- [ ] T017 [US2] (butuh perangkat) Uji perangkat: blokir nyata, notifikasi sisa waktu, dan satu pengingat.

## Phase 5: User Story 3 - Sesi bertahan saat offline atau restart (P3)

**Goal**: Sesi tetap berlaku tanpa jaringan dan setelah restart, tidak dapat dihentikan anak, dan tidak diperpanjang oleh perubahan jam.

**Independent Test**: Mulai sesi, matikan jaringan, restart, majukan jam, lalu periksa hasilnya.

- [x] T018 [US3] Pakai sisa waktu terkecil di jalur penegakan Android dan hapus sesi bila waktu habis (di `SyncClient.kt`/`FocusStore.kt`).
- [x] T019 [P] [US3] Tambah paket sesi ke penangguhan di `code/android-agent/.../sync/DeviceOwnerTier.kt` dan uji fungsi murninya.
- [x] T020 [P] [US3] Pulihkan sesi setelah restart dari preferensi, tanpa jaringan (di `FocusStore.kt` dan boot flow yang ada).
- [x] T021 [P] [US3] Bersihkan sesi dan preferensi saat unpair di `code/android-agent/.../sync/SyncClient.kt` dan saat "lupakan" di dashboard.
- [ ] T022 [US3] (butuh perangkat) Uji perangkat: offline, restart, jam dimajukan, coba hentikan dari ponsel anak.

## Phase 6: Polish

- [x] T023 [P] Tambah terjemahan Inggris dan Melayu untuk semua teks baru di `values-en/strings.xml` dan `values-ms-rMY/strings.xml`.
- [x] T024 Jalankan ulang semua suite: `cargo test`/`clippy` inti dan dashboard, `testDebugUnitTest` dan `assembleDebug`, `npm test`.
- [x] T025 Pastikan binding yang dipakai build adalah `code/android-agent/app/src/main/java/uniffi/opg_core/opg_core.kt`. Salinan di `code/opg-core/bindings/kotlin/` tidak dipakai build dan tidak diselaraskan. (Semula: bangkitkan ulang binding. Diganti oleh 027 T004.)
- [x] T026 Jalankan `/speckit-analyze` lalu `/speckit-converge` untuk 022 dan catat sisa temuan.

## Dependencies

- T001 sebelum semua task.
- T002 → T003 → T004.
- T002 → T006; T005 → T013.
- US1 (T007–T012) dapat dikerjakan paralel dengan US2 setelah T004 dan T006.
- US2 (T013–T017) bergantung pada T005 dan T006.
- US3 (T018–T022) bergantung pada US2.
- T023–T026 terakhir.

## Parallel Example

```text
# Setelah T004:
T007 (dashboard sync) || T013 (Android simpan sesi) || T005 (FocusStore)

# Di dalam US1:
T007 || T009 || T011
(T008 setelah T007; T010 setelah T008; T012 setelah T011)
```

## Implementation Strategy

MVP = US1: orang tua dapat memulai dan menghentikan sesi, dan sesi tersimpan. US2 memberi nilai nyata di ponsel. US3 menutup celah keamanan dan ketahanan, lalu uji perangkat.

Uji perangkat tidak dapat dijalankan tanpa ponsel Android dan tailnet atau LAN yang sesuai.

## Phase 9: Convergence

- [x] T027 [US2] Saat ponsel pertama kali menerima sesi yang datang terlambat (offline saat mulai), tambatkan ulang waktu berakhir ke waktu terima ditambah durasi lewat helper murni di `code/opg-core/src/policy/focus.rs` (+ uji), pakai di `SyncClient.syncFocus`, dan selaraskan status `waiting` di `data-model.md` (partial, FR-009).
