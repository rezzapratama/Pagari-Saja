# Tasks: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Input**: Design documents from `/specs/036-jalur-koneksi-cerdas/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/path-events.md, quickstart.md

**Tests**: Tes ditulis lebih dulu untuk setiap FR dan harus GAGAL sebelum implementasi (Prinsip VI).

**Organization**: Dikelompokkan per user story. Lingkup backend saja; tidak ada UI baru.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: bisa berjalan paralel (berkas berbeda, tanpa ketergantungan)
- **[Story]**: US1 sampai US5 sesuai spec.md

## Phase 1: Setup

- [ ] T001 Buat berkas modul kosong `code/opg-net/src/path.rs` dan daftarkan di `code/opg-net/src/lib.rs`
- [ ] T002 [P] Tambahkan kode alasan jalur ke `code/opg-core/src/events/remote.rs` sesuai `contracts/path-events.md`

## Phase 2: Foundational (blocking)

- [ ] T003 Tulis tes merah untuk kode alasan dan nama peristiwa tetap di `code/opg-core/src/events/remote.rs` (tes modul)
- [ ] T004 Implementasikan fungsi murni pembentuk baris log dengan daftar putih field di `code/opg-net/src/path.rs` (hanya `cid`, `event`, `result`, `komponen`)
- [ ] T005 [P] Tes merah: baris log menolak field di luar daftar putih, di `code/opg-net/src/path.rs`
- [ ] T006 Tes merah: setiap jawaban punya Correlation ID 16 karakter yang berbeda, di `code/desktop-dashboard/src-tauri/src/pairing.rs` (acuan dari spec 045)

**Checkpoint**: fondasi log siap; semua tes T003 sampai T006 dimulai dari merah.

## Phase 3: User Story 1 - Sinkron lewat jaringan lokal (P1) MVP

**Goal**: Sinkron lewat LAN saat Tailscale mati.

**Independent Test**: dua perangkat satu jaringan, Tailscale mati, sinkron berjalan, jalur tercatat `lan`.

### Tes merah US1

- [ ] T007 [P] [US1] Tes merah `path_selects_lan_first` di `code/opg-net/src/path.rs` (FR-001)
- [ ] T008 [P] [US1] Tes merah `lan_selection_logs_cid_and_event` di `code/opg-net/src/path.rs` (FR-008)

### Implementasi US1

- [ ] T009 [US1] Implementasikan pemilihan LAN pertama di `code/opg-net/src/path.rs` hingga T007 hijau
- [ ] T010 [US1] Catat `jalur.pilih` dengan `cid` di `code/opg-net/src/path.rs` hingga T008 hijau
- [ ] T011 [US1] Hubungkan pemilihan jalur ke sinkron di `code/desktop-dashboard/src-tauri/src/sync.rs`

## Phase 4: User Story 2 - Pindah ke Tailscale saat LAN gagal (P1)

**Goal**: Coba ulang tiga kali (2, 5, 10 detik), lalu pakai Tailscale atau tandai offline.

**Independent Test**: LAN diblokir, Tailscale aktif, sinkron pulih lewat Tailscale.

### Tes merah US2

- [ ] T012 [P] [US2] Tes merah `retries_three_times_with_2_5_10_second_backoff` di `code/opg-net/src/path.rs` (FR-002)
- [ ] T013 [P] [US2] Tes merah `falls_back_to_tailscale_after_lan_fails` di `code/opg-net/src/path.rs` (FR-001)
- [ ] T014 [P] [US2] Tes merah `offline_when_both_paths_fail_with_reason` di `code/opg-net/src/path.rs` (edge case, FR-010)
- [ ] T015 [P] [US2] Tes loopback `sync_falls_back_to_remote_when_lan_refuses` di `code/desktop-dashboard/src-tauri/src/sync.rs`

### Implementasi US2

- [ ] T016 [US2] Implementasikan coba ulang bertingkat di `code/opg-net/src/path.rs` hingga T012 hijau
- [ ] T017 [US2] Implementasikan pindah ke Tailscale dan status offline di `code/opg-net/src/path.rs` hingga T013 dan T014 hijau
- [ ] T018 [US2] Tambahkan batas waktu koneksi di `code/opg-net/src/tcp.rs` (nilai dicatat di tugas, bukan spec)
- [ ] T019 [US2] Pastikan kegagalan jalur tidak menghentikan kebijakan tersimpan di `code/desktop-dashboard/src-tauri/src/sync.rs` (FR-010), hingga T015 hijau

**Checkpoint**: US1 dan US2 berfungsi tanpa perangkat fisik (loopback).

## Phase 5: User Story 4 - Pairing ulang tidak menghapus jalur remote diam-diam (P1)

**Goal**: Pairing tanpa `remote.json` memberi tanda dan menunggu konfirmasi orang tua.

**Independent Test**: pairing ulang tanpa konfigurasi jalur; jalur lama tetap ada sampai dikonfirmasi.

### Tes merah US4

- [ ] T020 [P] [US4] Tes merah `pairing_without_remote_file_marks_remote_not_carried` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (FR-006)
- [ ] T021 [P] [US4] Tes merah `reconnect_keeps_remote_until_confirmed` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (FR-007)
- [ ] T022 [P] [US4] Tes merah `old_qr_still_parses` di `code/opg-core/src/pairing_qr.rs` (FR-009)

### Implementasi US4

- [ ] T023 [US4] Tambahkan field aditif `remote_carried` dan `remote_missing_reason` ke respons di `code/desktop-dashboard/src-tauri/src/pairing.rs` hingga T020 hijau
- [ ] T024 [US4] Tahan penghapusan `remote_host` sampai konfirmasi di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`merged`, `clear_remote_config`) hingga T021 hijau
- [ ] T025 [US4] Pastikan QR lama tetap diterima di `code/opg-core/src/pairing_qr.rs` hingga T022 hijau

## Phase 6: User Story 3 - Memilih ulang saat jaringan berganti (P2)

**Goal**: Evaluasi ulang pada peristiwa jaringan dan sinkron berikutnya, tanpa timer polling.

**Independent Test**: ganti jaringan saat sesi aktif, jalur dievaluasi ulang.

### Tes merah US3

- [ ] T026 [P] [US3] Tes merah `reselects_on_network_change_event` di `code/opg-net/src/path.rs` (FR-003)
- [ ] T027 [P] [US3] Tes merah `no_polling_timer_is_started` di `code/opg-net/src/path.rs` (FR-003, Assumptions)

### Implementasi US3

- [ ] T028 [US3] Implementasikan evaluasi ulang pada peristiwa di `code/opg-net/src/path.rs` hingga T026 hijau
- [ ] T029 [US3] Tambahkan peristiwa perubahan jaringan dari Android di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` (hanya peristiwa, lihat Complexity Tracking)
- [ ] T030 [US3] Pastikan tidak ada timer di `code/opg-net/src/path.rs` hingga T027 hijau

## Phase 7: User Story 5 - Penemuan dasbor tanpa mengetik alamat (P2)

**Goal**: Dasbor dikenali dari ID dan sidik, bukan IP.

**Independent Test**: ubah IP dasbor; perangkat anak menemukannya lagi.

### Tes merah US5

- [ ] T031 [P] [US5] Tes merah `identity_uses_id_and_pin_not_ip` di `code/opg-net/src/mdns.rs` (FR-004)
- [ ] T032 [P] [US5] Tes merah `rediscovers_dashboard_after_ip_change` di `code/opg-net/src/mdns.rs` (FR-005)

### Implementasi US5

- [ ] T033 [US5] Kenali dasbor dari ID dan sidik di `code/opg-net/src/mdns.rs` hingga T031 hijau
- [ ] T034 [US5] Cari ulang dasbor lewat mDNS saat IP berubah di `code/opg-net/src/mdns.rs` hingga T032 hijau

## Phase 8: Polish & verifikasi

- [ ] T035 [P] Jalankan `cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings` (gerbang Prinsip VI)
- [ ] T036 [P] Jalankan `cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check`
- [ ] T037 Jalankan seluruh tes `cargo test` untuk `opg-net`, `opg-core`, dan `desktop-dashboard/src-tauri`
- [ ] T038 Perbarui `specs/036-jalur-koneksi-cerdas/checklists/requirements.md` sesuai hasil akhir

## Phase 9: Uji fisik vivo (SC-005, terpisah, tidak bisa diganti loopback)

**Catatan**: tugas ini hanya bisa dijalankan setelah diagnosis TCP antar-perangkat selesai dan Rezza mengizinkan pengujian fisik.

- [ ] T039 Pasangkan vivo lewat Wi-Fi ke dasbor; ulangi sepuluh kali; catat `cid` tiap percobaan di `local/research` (SC-005)
- [ ] T040 Uji pindah jaringan di vivo sungguhan; izin Rezza wajib sebelum aplikasi dibuka dan ditutup berulang (SC-002, US3)

## Dependencies & Execution Order

- Setup (T001 sampai T002) lalu Foundational (T003 sampai T006) harus selesai dulu.
- US1 dan US2 (P1) bisa dikerjakan setelah Foundational; US4 (P1) juga paralel.
- US3 dan US5 (P2) setelah US1 dan US2.
- Phase 9 setelah semua fase implementasi dan diagnosis TCP.

## Notes

- Setiap tes ditulis dan dilihat gagal dulu sebelum implementasi.
- Berkas `code/opg-net/src/path.rs` dipakai banyak tugas; kerjakan berurutan.
- Tidak ada tugas untuk layar baru; UI menunggu referensi (000-peta-layar).
