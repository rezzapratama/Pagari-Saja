# Tasks: Pembatalan pairing dan alasan kegagalan sesi kamera

**Input**: plan.md, spec.md, research.md, data-model.md, contracts/cancel-pair.md, quickstart.md
**Catatan**: kode awal sudah ada di cabang ini (commit `de2de98` untuk pembatalan dan `9eca0b1` untuk alasan). Kode itu dibuat sebelum spec. Tugas bertanda "sudah ada" berupa verifikasi. Tugas bertanda "tes-dulu" ditulis dan dibuktikan gagal sebelum implementasinya masuk (Prinsip VI, lihat plan.md).

## Phase 1: Setup (baseline)

- [ ] T001 Jalankan `cargo test --manifest-path code/opg-core/Cargo.toml` dan catat jumlah lulus sebagai baseline
- [ ] T002 [P] Jalankan `cargo test --lib` di `code/desktop-dashboard/src-tauri/` dan catat baseline
- [ ] T003 [P] Jalankan `npm test` di `code/desktop-dashboard/` dan catat baseline
- [ ] T004 [P] Siapkan JDK 17 untuk Gradle: pakai JBR Android Studio bila ada; bila tidak ada, pasang `openjdk@17` lewat Homebrew. Catat lokasinya di `.specify/bugs/` (lokal)

---

## Phase 2: Foundational

Tidak ada prasyarat bersama. Ketiga user story independen.

---

## Phase 3: User Story 1 - Batalkan pairing yang salah (Priority: P1) 🎯 MVP

**Goal**: dasbor menghapus pairing baru yang dibatalkan telepon, dan menolak pembatalan yang tidak sah.
**Independent Test**: pasangkan telepon, tekan BATAL, perangkat hilang dari daftar. Pembatalan untuk pairing yang sudah berjalan ditolak.

### Tes-dulu (wajib merah sebelum implementasi)

- [ ] T005 [US1] [FR-003] Tulis tes Rust `cancel_refuses_a_pairing_that_already_has_status` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`mod tests`). Jalankan dan catat merah, karena pemeriksaan status belum ada
- [ ] T006 [US1] [FR-002] Tulis tes Rust batas jendela di `code/desktop-dashboard/src-tauri/src/pairing.rs`: pada 600 detik masih diterima, pada 601 detik ditolak. Jalankan dan catat hasilnya
- [ ] T007 [US1] [FR-002] Tulis tes Rust `cancel_restores_devices_when_save_fails` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: simpan gagal menjawab 500 `cancel_not_saved` dan daftar perangkat utuh. Jalankan dan catat hasilnya
- [ ] T008 [US1] [FR-005] Tes-dulu Kotlin: jalankan `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/CancelPairingTest.kt` (sudah ada di de2de98) terhadap `PairingClient.kt` versi pra-fitur (`git show de2de98^:<path>`). Target: kompilasi gagal karena `cancel` belum ada. Catat bukti merah di `.specify/bugs/` (lokal), lalu kembalikan berkas implementasi

### Implementasi

- [ ] T009 [US1] [FR-002] [FR-003] Tambah pemeriksaan status di `cancel_pair_at` (route) dan `decide_cancel` (keputusan) di `code/desktop-dashboard/src-tauri/src/pairing.rs`: oper `SharedSyncState` ke handler (urutan kunci sync lalu pairing), tolak 409 `too_old` bila `SyncState.statuses` memuat token. Belum ada di de2de98
- [ ] T010 [US1] [FR-001] Sambungkan route `/cancel-pair` di `route()` di `code/desktop-dashboard/src-tauri/src/pairing.rs` agar meneruskan `sync` ke handler
- [ ] T011 [US1] [FR-002] Verifikasi konstanta `CANCEL_WINDOW_SECS = 600` di `cancel_pair_at` (route) dan `decide_cancel` (keputusan) (sudah ada di de2de98) dan pastikan T006 lulus
- [ ] T012 [US1] [FR-002] Di `cancel_pair_at` (route) dan `decide_cancel` (keputusan) (`code/desktop-dashboard/src-tauri/src/pairing.rs`): simpan snapshot daftar perangkat sebelum penghapusan. Bila penyimpanan gagal, kembalikan snapshot itu ke memori dan jawab 500 `cancel_not_saved`. Agar T007 lulus
- [ ] T013 [US1] [FR-004] Verifikasi tes `cancel_leaves_other_devices_alone` di `code/desktop-dashboard/src-tauri/src/pairing.rs` masih lulus setelah T009 sampai T012
- [ ] T014 [US1] [FR-002] Verifikasi tes pembatalan lama di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`cancel_removes_the_pairing_just_made`, `cancel_needs_the_release_code_of_that_pairing`, `cancel_refuses_a_pairing_older_than_the_window`, `cancel_without_credentials_is_refused`) lulus
- [ ] T015 [US1] [FR-005] Implementasi `PairingClient.cancel` dan `doCancel` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/PairingClient.kt` (sudah ada di de2de98): TLS dipin dengan `TlsPinning.applyPinned`, token dan code di-encode. Lalu T008 harus hijau
- [ ] T016 [US1] [FR-005] Verifikasi pemanggilan BATAL di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` (sudah ada di de2de98): `PairingClient.cancel(host, port, result)`
- [ ] T017 [P] [US1] [FR-005] Verifikasi `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/CancelPairingTest.kt` (sudah ada di de2de98) lulus dengan implementasi baru di CI atau JBR (T004)
- [ ] T018 [US1] [SC-001] [SC-002] Jalankan skenario pembatalan di `specs/045-cancel-pair-remote-reason/quickstart.md` bagian 3 dan catat hasilnya
- [ ] T019 [P] [US1] Jalankan `cargo clippy --all-targets -- -D warnings` dan `cargo test --lib` di `code/desktop-dashboard/src-tauri/`. Catat jumlah peringatan sebelum dan sesudah fitur. Syarat: jumlah sesudahnya tidak lebih besar dari sebelumnya

**Checkpoint**: US1 selesai bila T005 sampai T019 lulus.

---

## Phase 4: User Story 3 - Telepon dan dasbor versi lama tetap bekerja (Priority: P1)

**Goal**: kompatibilitas dua arah tidak rusak oleh field atau endpoint baru.
**Independent Test**: frame tanpa `reason` diterima. JSON tanpa `reason` sama dengan sebelumnya. Telepon lama tidak memanggil `/cancel-pair` dan tetap bisa dipasangkan.

- [ ] T020 [US3] [FR-008] Verifikasi tes `reason_is_optional_so_old_frames_still_parse` di `code/opg-core/src/events/remote.rs` (sudah ada di 9eca0b1): frame lama terbaca dan JSON tanpa alasan tidak memuat kunci `reason`
- [ ] T021 [US3] [FR-008] Verifikasi tes `remoteFrameReasonIsSentOnlyWhenSet` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/ProtocolTest.kt` (sudah ada di 9eca0b1)
- [ ] T022 [US3] [FR-008] Verifikasi bahwa `RemoteFrame` tidak memakai `uniffi::Record` di `code/opg-core/src/events/remote.rs`, sehingga binding UniFFI tidak berubah
- [ ] T023 [P] [US3] [FR-008] Periksa `code/opg-core/src/events/remote.rs` tidak memakai `deny_unknown_fields`, sehingga dasbor lama mengabaikan field `reason`
- [ ] T024 [US3] [SC-003] Verifikasi tes pasangan lama di `code/android-agent/app/src/test/java/org/openparentalguard/agent/ProtocolTest.kt` (`parseResponse` dan pair status) tetap lulus tanpa perubahan perilaku, sebagai bukti telepon lama bisa dipasangkan
- [ ] T025 [US3] [FR-009] Tambah tes Rust di `code/opg-core/src/events/remote.rs`: `audit_summary` dengan `reason` hanya memuat `reason=<kode>`, tanpa isi `data`. Jalankan merah dulu bila belum ada, lalu lulus

---

## Phase 5: User Story 2 - Tahu mengapa sesi kamera gagal (Priority: P2)

**Goal**: dasbor menampilkan alasan spesifik sesuai FR-006 dan FR-007.
**Independent Test**: notifikasi mati menampilkan alasan notifikasi, kamera tanpa izin menampilkan alasan izin.

### Tes-dulu

- [ ] T026 [US2] [FR-006] Tulis tes Kotlin `code/android-agent/app/src/test/java/org/openparentalguard/agent/remote/RemoteFailureReasonTest.kt` untuk fungsi murni baru `chooseFailureReason` (T027): urutan FR-006, `channel_blocked` hanya bila izin aplikasi aktif dan kanal mati, `camera_permission_denied` hanya untuk kamera tanpa izin. Jalankan terhadap kode pra-fitur dan catat merah (fungsi belum ada)

### Implementasi

- [ ] T027 [US2] [FR-006] Tambah `chooseFailureReason(...)` murni di `code/android-agent/app/src/main/java/org/openparentalguard/agent/remote/RemoteFailureReason.kt`, dengan urutan no_consent, expired, notifications_off, channel_blocked, camera_permission_denied, capture_failed, too_large. Lalu T026 harus hijau
- [ ] T028 [US2] [FR-006] Ubah `RemoteSessionNotice` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/remote/RemoteSessionNotice.kt` agar mengembalikan kondisi izin aplikasi dan status kanal (`NotificationManager.areNotificationsEnabled()` dan `importance == IMPORTANCE_NONE`), bukan Boolean saja (BELUM ADA). Ubah pemanggilnya di `SyncClient.kt`
- [ ] T029 [US2] [FR-006] Ganti pemetaan di `SyncClient.remoteFrame` dan `captureFailure` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` agar memakai `chooseFailureReason` (sudah ada refused dan captureFailure di 9eca0b1)
- [ ] T030 [US2] [FR-006] Verifikasi `RemoteFrame.reason` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncProtocol.kt` (sudah ada di 9eca0b1) dan sesuaikan bila T028 mengubah bentuk data
- [ ] T031 [US2] [FR-006] Verifikasi `record_remote_frame` dan audit `remote.refused` di `code/desktop-dashboard/src-tauri/src/sync.rs` (sudah ada di 9eca0b1): gagal memakai `reason=no_pending_request`
- [ ] T032 [P] [US2] [FR-007] [SC-004] Verifikasi `remoteFailureMessage` di `code/desktop-dashboard/src/remote-reason.ts` (sudah ada di 9eca0b1) dan tesnya di `code/desktop-dashboard/src/remote-reason.test.ts`: alasan tak dikenal dan null memakai pesan umum
- [ ] T033 [US2] [FR-007] Verifikasi `RemoteSessionFrame.reason` dan pemanggilan `remoteFailureMessage(frame.reason)` di `code/desktop-dashboard/src/main.ts` (sudah ada di 9eca0b1)

**Checkpoint**: US2 selesai bila T026 sampai T033 lulus.

---

### Penanda status tahan restart (FR-003, temuan keamanan)

- [ ] T041 [US1] [FR-003] (tes ditulis, merah sebelum implementasi) Tes Rust merah di `code/desktop-dashboard/src-tauri/src/pairing.rs`: `a_device_that_sent_a_status_stays_cancel_proof_after_restart`, `marking_a_status_flags_only_that_device_once`, `devices_saved_before_status_tracking_still_load`. Sudah ditulis; merah karena belum ada `status_seen` dan `mark_status_seen`
- [ ] T042 [US1] [FR-003] Implementasi `status_seen` di `PairedDevice` dan `mark_status_seen` (di `code/desktop-dashboard/src-tauri/src/pairing.rs`), pemanggilan di `handle_status` (`code/desktop-dashboard/src-tauri/src/sync.rs`) dengan simpan `devices_file`, dan pemeriksaan di `decide_cancel`. Lalu T041 hijau
- [ ] T043 [US1] [FR-004] Catat pembatalan yang berhasil di log audit (`record_audit`) di `decide_cancel`, tanpa token dan release code. Tes otomatis Rust `a_successful_cancel_writes_one_audit_line_without_secrets` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`mod tests`): merah sebelum implementasi, hijau sesudahnya

- [ ] T044 [US2] [FR-013] Tes Rust di `code/opg-core/src/events/remote.rs`: `audit_summary` hanya menulis alasan dari daftar tetap; nilai lain menjadi `reason=unknown`. Merah dulu, lalu implementasi
- [x] T045 [US1] [FR-002] Tes Rust `a_second_cancel_is_unauthorized_and_changes_nothing` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: pembatalan kedua menjawab 401 dan daftar tetap (Q4). Perilaku sudah ada, jadi tes lulus sejak awal dan tidak merah. Ditambahkan di b3d1494.
- [x] T046 [US1] [FR-001] Tes Rust `the_route_sends_cancel_pair_posts_to_cancel_and_nothing_else` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: POST `/cancel-pair` lewat `route()` membatalkan pairing, GET tidak. Perilaku sudah ada, jadi tes lulus sejak awal dan tidak merah.
- [ ] T047 [US2] [FR-011] Tes merah dulu di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/CancelPairingTest.kt`: galat di `PairingClient.doCancel` (catch `Exception`) harus tercatat lewat `LastErrorStore.record`, bukan hanya mengembalikan `false`. Commit terpisah. Tes harus gagal karena asersi (bukan kompilasi) sebelum T048.
- [ ] T048 [US2] [FR-011] Perbaiki `PairingClient.doCancel` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/PairingClient.kt`: catch mencatat galat ke `LastErrorStore` dan tetap mengembalikan `false`. Lalu T047 hijau. Commit terpisah.
- [ ] T049 [US1] [Prinsip VI] Catat pengecualian Prinsip VI di deskripsi PR 162 (Complexity Tracking di plan.md sudah mencatatnya) beserta cakupannya: hanya logika lama, pekerjaan baru tidak termasuk, dan tes doCancel dibuktikan merah lebih dulu.
- [ ] T050 [US2] [FR-006] Tes Kotlin di `code/android-agent/app/src/test/java/org/openparentalguard/agent/remote/RemoteFailureReasonTest.kt`: kondisi `IMPORTANCE_NONE` pada kanal dengan izin aplikasi aktif menghasilkan `channel_blocked`, dan izin aplikasi mati menghasilkan `notifications_off`. Merah dulu, lalu T028 hijau.
- [ ] T051 [US1] [FR-010] Tes Rust di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`mod tests`): setiap jawaban `/cancel-pair` memuat header `X-Correlation-Id` dengan nilai yang sama dengan Correlation ID di baris log. Merah dulu, lalu implementasi.
- [ ] T055 [US2] [FR-011] Tes Rust di `code/desktop-dashboard/src-tauri/src/sync.rs` (`mod tests`): jalur kegagalan sesi kamera menulis tepat satu audit `remote.refused` yang memuat `reason`. Merah dulu, lalu hijau.
- [ ] T056 [US1] [SC-005] Tes route di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`mod tests`): satu permintaan `/cancel-pair` menulis tepat satu baris log. Merah dulu, lalu hijau.
- [ ] T057 [US1] [FR-002] Tes Rust di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`mod tests`): release code berupa string kosong ditolak 401 dan daftar tidak berubah. Merah dulu, lalu hijau.

### Observabilitas dan galat (FR-010 sampai FR-012)

- [x] T038 [US1] [FR-010] Tes Rust `every_cancel_answer_carries_a_correlation_id` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: setiap jawaban punya Correlation ID 16 karakter yang berbeda. Merah (kompilasi gagal) sebelum implementasi, hijau setelahnya
- [x] T039 [US1] [FR-012] [SC-005] Tes Rust `cancel_log_line_never_contains_the_token_or_the_code` untuk `cancel_log_line(cid, peristiwa, kode)`. Merah sebelum implementasi, hijau setelahnya
- [ ] T040 [US2] [FR-011] Verifikasi manual, dicatat di sini: `grep -n -A2 catch` pada `PairingClient.kt` dan `SyncClient.kt` di cabang ini. Hasil: tidak ada blok kosong di jalur pembatalan dan sesi kamera. Ada satu temuan: `PairingClient.doCancel` (catch `Exception`) hanya mengembalikan `false` tanpa log atau `LastErrorStore.record`. Itu melanggar FR-011 dan perlu tes merah dulu, lalu perbaikan. Perbaikan dilacak di T047 dan T048.

## Final Phase: Polish & Cross-Cutting

- [ ] T034 Jalankan `cargo test`, `cargo clippy --all-targets -- -D warnings`, dan `cargo fmt --all -- --check` di `code/opg-core/`
- [ ] T035 [P] Jalankan `npx tsc --noEmit -p .` dan `npm test` di `code/desktop-dashboard/`
- [ ] T036 Jalankan `./gradlew testDebugUnitTest` di `code/android-agent/`. Jalur wajib: CI pada PR harus hijau. Jalur tambahan: JBR lokal bila tersedia (T004). Merge diblokir sampai CI PR menjalankan tes Kotlin dan lulus
- [ ] T037 Jalankan quickstart bagian 4 (alasan kamera) dan catat hasilnya di `.specify/bugs/` (lokal)

---

## Dependencies

- Setup (Phase 1) sebelum semua. T004 sebelum T015, T017, dan T036.
- Tes-dulu (T005 sampai T008, T026) sebelum implementasinya.
- Tes merah tambahan T041, T044, T047, T050, T051, T055, T056, T057 sebelum implementasinya masing-masing.
- US1, US3, dan US2 independen. US3 dicek setelah US1 dan US2.
- Final Phase setelah semua user story.

## Coverage (FR dan SC)

| Kunci | Tugas |
|-------|-------|
| FR-001 | T010, T046 |
| FR-002 | T006, T007, T011, T012, T014, T057 |
| FR-003 | T005, T009, T041, T042 |
| FR-004 | T013, T043 |
| FR-005 | T008, T015, T016, T017 |
| FR-006 | T026 sampai T031, T050 |
| FR-007 | T032, T033 |
| FR-008 | T020 sampai T023 |
| FR-009 | T025, T039 |
| FR-013 | T044 |
| FR-010 | T038, T051 |
| FR-011 | T040, T047, T048, T055 |
| FR-012 | T039 |
| SC-005 | T039, T056 |
| SC-001 | T018, T014 |
| SC-002 | T005, T006, T007, T018 |
| SC-003 | T024 |
| SC-004 | T032 |
| no_pending_request | T031 |

## Parallel Example

```text
T002 dan T003 jalan bersamaan (Phase 1).
T017, T019, T023, T032 jalan bersamaan dengan pekerjaan lain di folder berbeda.
```

## Implementation Strategy

- **MVP**: Phase 3 (US1). Pembatalan adalah risiko keamanan tertinggi.
- **Berikutnya**: Phase 4 (US3) untuk kompatibilitas, lalu Phase 5 (US2).
