# Tasks: Pembatalan pairing dari telepon

**Input**: plan.md, spec.md, research.md, data-model.md, contracts/cancel-pair.md, quickstart.md
**Catatan**: cabang dimulai dari `origin/main` `6ddc0fe`. Tidak ada kode lama. Setiap tugas kode didahului tes yang dibuktikan merah (gagal karena asersi, atau karena kompilasi bila metodenya belum ada) dan dicatat di `.specify/bugs/` (lokal).

## Phase 1: Setup (baseline)

- [ ] T001 Jalankan `cargo test --lib` di `code/desktop-dashboard/src-tauri/` dan catat jumlah lulus sebagai baseline
- [ ] T002 [P] Siapkan JDK 17 untuk Gradle: pakai JBR Android Studio bila ada, bila tidak pasang `openjdk@17`. Catat lokasinya di `.specify/bugs/` (lokal)
- [ ] T003 [P] Catat baseline `./gradlew testDebugUnitTest` di `code/android-agent/`. Bila lokal tidak bisa, CI pada PR menjadi bukti

---

## Phase 3: User Story 1 - Batalkan pairing yang salah (Priority: P1) 🎯 MVP

**Goal**: dasbor menghapus pairing baru yang dibatalkan telepon, dan menolak pembatalan yang tidak sah.
**Independent Test**: pasangkan telepon, tekan BATAL, perangkat hilang dari daftar. Pembatalan untuk pairing yang sudah berjalan ditolak.

### Penanda status tahan restart (FR-003)

- [ ] T004 [US1] [FR-003] Tes merah di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`mod tests`): `a_device_that_sent_a_status_stays_cancel_proof_after_restart` dan `devices_saved_before_status_tracking_still_load` (berkas lama tanpa `status_seen` terbaca `false`). Merah karena field belum ada
- [ ] T005 [US1] [FR-003] Tes merah di `code/desktop-dashboard/src-tauri/src/sync.rs` (`mod tests`): `handle_status_saves_the_marker_before_it_changes_memory`. Dengan simpan gagal, jawaban 500 `status_not_saved`, penanda di memori tetap `false`, dan `statuses` tidak bertambah. Merah karena belum ada
- [ ] T006 [US1] [FR-003] Implementasi: `status_seen` dengan `#[serde(default)]` di `PairedDevice`, fungsi murni `mark_status_seen`, dan alur simpan-dulu di `handle_status` (`sync.rs`). Lalu T004 dan T005 hijau

### Pembatalan (FR-001, FR-002, FR-004)

- [ ] T007 [US1] [FR-002] Tes merah `cancel_refuses_a_pairing_that_already_has_status` di `pairing.rs`: pairing yang `status_seen` atau token-nya ada di `statuses` ditolak 409 `too_old`. Merah karena pemeriksaan belum ada
- [ ] T008 [US1] [FR-002] Tes merah `cancel_window_accepts_600_seconds_and_refuses_601` di `pairing.rs`. Merah bila batas belum sesuai
- [ ] T009 [US1] [FR-002] Tes merah `cancel_rejects_an_empty_release_code` di `pairing.rs`: 401 `unauthorized` dan daftar tidak berubah
- [ ] T010 [US1] [FR-002] Tes merah `cancel_restores_devices_when_save_fails` di `pairing.rs`: simpan gagal menjawab 500 `cancel_not_saved` dan daftar utuh
- [ ] T011 [US1] [FR-004] Tes merah `a_successful_cancel_writes_one_audit_line_without_secrets` di `pairing.rs`
- [ ] T012 [US1] [FR-001] Tes merah `the_route_sends_cancel_pair_posts_to_cancel_and_nothing_else` di `pairing.rs`: POST `/cancel-pair` lewat `route()` membatalkan, GET tidak
- [ ] T013 [US1] [FR-002] Tes merah `a_second_cancel_is_unauthorized_and_changes_nothing` di `pairing.rs`: pembatalan kedua menjawab 401 (Q4)
- [ ] T014 [US1] [FR-002] Implementasi di `pairing.rs`: `decide_cancel` (jendela 600 detik, release code tidak kosong, `status_seen`/`statuses`, salinan-simpan-kembalikan), route `/cancel-pair` dengan `sync` diteruskan. Lalu T007 sampai T013 hijau
- [ ] T015 [US1] [FR-004] Verifikasi `cancel_leaves_other_devices_alone` (tes baru, merah dulu) lulus setelah T014

### Observabilitas (FR-008, FR-010, FR-012)

- [ ] T016 [US1] [FR-010] Tes merah `every_cancel_answer_carries_a_correlation_id` di `pairing.rs`: header `X-Correlation-Id` pada setiap jawaban sama dengan Correlation ID di baris log
- [ ] T017 [US1] [FR-012] Tes merah `cancel_log_line_never_contains_the_token_or_the_code` untuk `cancel_log_line(cid, peristiwa, kode)` di `pairing.rs`
- [ ] T018 [US1] [FR-010] Implementasi Correlation ID, header, dan `cancel_log_line`. Lalu T016 dan T017 hijau

### Telepon Android (FR-005, FR-009)

- [ ] T019 [US1] [FR-005] Tes merah `CancelPairingTest.cancelPostsTokenAndCodeToTheCancelEndpoint` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/CancelPairingTest.kt`. Merah karena `cancel` belum ada (kompilasi)
- [ ] T020 [US1] [FR-005] Implementasi `PairingClient.cancel` dan `doCancel` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/PairingClient.kt`, dengan `TlsPinning.applyPinned`, token dan code di-encode. Lalu T019 hijau
- [ ] T021 [US1] [FR-009] Tes merah `cancelFailureIsRecordedInLastErrorStore` di `CancelPairingTest.kt`: pin tidak cocok (`"00".repeat(32)`) membuat `doCancel` mengembalikan `false` dan `LastErrorStore.read()` tidak null. Merah karena asersi
- [ ] T022 [US1] [FR-009] Perbaiki `doCancel`: catch mencatat kode tetap ke `LastErrorStore.record` dan tetap mengembalikan `false`. Lalu T021 hijau
- [ ] T023 [US1] [FR-005] Tambahkan panggilan `PairingClient.cancel(host, port, result)` saat BATAL di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`. Tes tidak ditulis untuk kabel UI ini. Verifikasi lewat quickstart bagian 3 (T026)

### Telepon saat `/status` gagal (FR-006)

- [ ] T024 [US1] [FR-006] Verifikasi di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` apa yang terjadi saat `/status` menjawab 500: telepon mencoba lagi dan tidak menganggap dirinya terpasang sampai 200. Bila tidak sesuai, tulis tes merah lebih dulu dan perbaiki. Hasil dicatat di `.specify/bugs/` (lokal)

### Kompatibilitas (FR-008, SC-003)

- [ ] T025 [US1] [FR-008] Tes merah `old_device_without_release_code_still_loads` di `pairing.rs`: berkas pairing lama tanpa release code terbaca, dan pembatalannya ditolak 401. Merah bila field belum `#[serde(default)]`

## Final Phase: Polish & Verifikasi

- [ ] T026 Jalankan quickstart bagian 3 (pembatalan) dan catat hasilnya di `.specify/bugs/` (lokal)
- [ ] T027 Jalankan `cargo test --lib`, `cargo clippy --all-targets -- -D warnings`, dan `cargo fmt --all -- --check` di `code/desktop-dashboard/src-tauri/`. Bandingkan dengan baseline T001
- [ ] T028 Jalankan `./gradlew testDebugUnitTest` di `code/android-agent/`. Jalur wajib: CI pada PR hijau. Jalur tambahan: JBR lokal bila tersedia (T002)
- [ ] T029 Periksa `git diff --stat` dan pastikan tidak ada berkas di luar daftar Source Code di plan.md

---

## Dependencies

- Setup (Phase 1) sebelum semua. T002 sebelum T020, T028.
- Tes merah (T004, T005, T007 sampai T013, T016, T017, T019, T021, T025) sebelum implementasinya.
- T006 sebelum T014. T014 sebelum T015. T018 sebelum T016 hijau.
- T019 sebelum T020. T021 sebelum T022. T020 sebelum T023.
- Final Phase setelah semua.

## Coverage (FR dan SC)

| Kunci | Tugas |
|-------|-------|
| FR-001 | T012, T014 |
| FR-002 | T007, T008, T009, T010, T013, T014 |
| FR-003 | T004, T005, T006 |
| FR-004 | T011, T015 |
| FR-005 | T019, T020, T023 |
| FR-006 | T024 |
| FR-008 | T025 |
| FR-009 | T021, T022 |
| FR-010 | T016, T018 |
| FR-012 | T017, T018 |
| SC-001 | T026 |
| SC-002 | T007, T008, T009, T026 |
| SC-003 | T025, T028 |
| SC-005 | T011, T017 |

## Parallel Example

```text
T002 dan T003 jalan bersamaan (Phase 1).
T004 dan T005 (sync.rs dan pairing.rs) boleh ditulis bersamaan, tetapi dijalankan dan dicatat satu per satu.
```

## Implementation Strategy

- **MVP**: Phase 3 (US1). Pembatalan adalah risiko keamanan tertinggi.
- **Berikutnya**: alasan kamera di spec 046 (terpisah, setelah 045 merge).
