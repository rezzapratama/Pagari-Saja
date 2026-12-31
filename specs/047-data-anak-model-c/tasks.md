# Tasks: Data Anak Tersimpan di HP Anak, Dibaca di HP Orang Tua

**Input**: `plan.md`, `spec.md`. **Catatan teknis**: `plan-notes.md`.
**Aturan**: setiap bagian dimulai dari tes merah. Tugas bertanda **[BLOCKED-EXC]** menunggu persetujuan pengecualian Tailscale (Prinsip II dan IV) dan tidak dikerjakan sebelum itu.

## Phase 1: Fondasi (tes merah dulu)

- [ ] T001 Tes merah `encrypt_to_parent_pubkey_roundtrip` di `code/opg-core/src/storage/crypto.rs`: catatan terenkripsi ke kunci publik orang tua dibuka oleh kunci privat orang tua, dan gagal dibuka oleh kunci lain (FR-002)
- [ ] T002 Tes merah `child_storage_cannot_open_records` di `code/opg-core/src/storage/mod.rs`: membuka basis data dengan isi penyimpanan HP anak (termasuk kunci penyimpanan lokal) gagal untuk setiap catatan, dengan kontrol positif yang berhasil (FR-003, SC-002)
- [ ] T003 [P] Tes merah `storage_key_is_random_per_device` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/StorageKeyTest.kt`: dua pemanggilan `loadOrCreate` menghasilkan kunci berbeda dan kunci tidak masuk log (Prinsip VII)

## Phase 2: Model kunci publik per perangkat orang tua

- [ ] T004 Implementasi enkripsi catatan ke kunci publik orang tua di `code/opg-core/src/storage/crypto.rs` hingga T001 hijau
- [ ] T005 Implementasi penyimpanan kunci publik orang tua yang berhak di `code/opg-core/src/storage/mod.rs` hingga T002 hijau
- [ ] T006 [P] Tes merah `penegakan_readable_offline` di `code/opg-core/src/policy/mod.rs`: aturan dan batas waktu terbaca di HP anak saat offline, dan riwayat tidak terbaca (FR-006, US5)
- [ ] T007 Implementasi pemisahan data penegakan dan riwayat di `code/opg-core/src/storage/mod.rs` hingga T006 hijau

## Phase 3: Pengambilan data orang tua (US3, FR-004, FR-005)

- [ ] T008 Tes merah `parent_keeps_copy_and_deletes_plaintext` di `code/opg-core/src/storage/export.rs`: salinan tersimpan, plaintext sementara dihapus (FR-004)
- [ ] T009 [P] Tes merah `failed_status_is_retried_not_dropped` di `code/opg-core/src/storage/retention.rs`: status yang gagal disimpan dicoba ulang, tidak hilang diam-diam (FR-005)
- [ ] T010 Implementasi pengambilan dan penyimpanan salinan di `code/opg-core/src/storage/export.rs` hingga T008 dan T009 hijau
- [ ] T011 Tes instrumentasi merah `parent_pull_full_roundtrip` di `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/sync/PullTest.kt`: pengambilan lengkap menghasilkan 10 dari 10 catatan terbaca hanya di perangkat orang tua (SC-001)

## Phase 4: Perintah antre dan pemutusan (US4, FR-007, SC-003, SC-004)

- [ ] T012 Tes merah `commands_queue_until_child_online` di `code/opg-core/src/storage/mod.rs`: perintah antre di HP orang tua, lalu terkirim saat tersambung (FR-007, SC-004)
- [ ] T013 Tes merah `stale_command_not_applied` di `code/opg-core/src/policy/mod.rs`: perintah usang tidak diterapkan (US4)
- [ ] T014 Tes merah `interrupted_pull_resumes_intact` di `code/opg-core/src/storage/export.rs`: pemutusan di tengah pengambilan lalu pengambilan ulang menghasilkan data utuh (SC-003)
- [ ] T015 Implementasi antrean dan pengambilan ulang di `code/opg-core/src/storage/export.rs` hingga T012 sampai T014 hijau

## Phase 5: Migrasi dan HP versi lama (FR-011, keputusan Rezza 04:22 UTC)

- [ ] T016 Tes merah `migrate_before_delete_and_audit` di `code/opg-core/src/storage/migrate.rs`: catatan lama dibuka di HP anak, dienkripsi ulang, salinan baru terverifikasi, baru data lama dihapus; hasil tercatat di audit (FR-011)
- [ ] T017 Tes merah `delete_without_migration_only_on_parent_consent` di `code/opg-core/src/storage/migrate.rs`: penghapusan tanpa migrasi hanya jika migrasi gagal dan orang tua menyetujui (FR-011)
- [ ] T018 Implementasi migrasi di `code/opg-core/src/storage/migrate.rs` hingga T016 dan T017 hijau
- [ ] T019 [P] Tes merah `old_app_version_flagged_in_dashboard` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: HP versi lama ditandai perlu pembaruan, tanpa kegagalan diam-diam (FR-011)

## Phase 6: Kode pemulihan sebagai kunci cadangan (FR-014, keputusan Rezza 04:22 UTC)

- [ ] T020 Tes merah `recovery_code_is_128_bit_and_checksummed` di `code/opg-core/src/storage/crypto.rs`: kode acak minimal 128 bit, dalam kelompok, dengan karakter pemeriksa; tidak disimpan dan tidak masuk log (FR-014)
- [ ] T021 Tes merah `child_holds_only_recovery_public_key` di `code/opg-core/src/storage/mod.rs`: HP anak hanya menyimpan kunci publik pemulihan, tanpa kunci pembuka (FR-002, FR-014)
- [ ] T022 Implementasi kode pemulihan di `code/opg-core/src/storage/crypto.rs` hingga T020 dan T021 hijau

## Phase 7: Pengecualian Tailscale (FR-008, FR-013, FR-015, FR-016, FR-017, FR-018)

- [ ] T023 [BLOCKED-EXC] Tes merah `auth_key_never_in_logs_or_repo` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: kunci tidak masuk log, repo, atau berkas sementara (FR-018, Prinsip VII)
- [ ] T024 [BLOCKED-EXC] Tes merah `key_rejected_shows_fixed_message` di `code/desktop-dashboard/src/main.ts`: penolakan kunci menampilkan pesan tetap dan meminta kunci baru (FR-015)
- [ ] T025 [BLOCKED-EXC] Tes merah `tailscale_path_off_by_default_lan_works` di `code/opg-core/src/path.rs`: jalur Tailscale nonaktif secara bawaan dan LAN tetap berjalan (FR-008, Prinsip II)
- [ ] T026 [BLOCKED-EXC] Implementasi jalur Tailscale lewat tsnet di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RemoteNode.kt` hingga T023 sampai T025 hijau

## Phase 8: Penutup

- [ ] T027 Uji fisik di vivo (SC-002 dan SC-001 di perangkat nyata): belum diuji, dicatat sebagai batasan di plan. Pemilik: Rezza
- [ ] T028 Verifikasi lint dan build: `cargo test --manifest-path code/opg-core/Cargo.toml`, `cargo clippy ... -D warnings`, dan `./gradlew testDebugUnitTest` hijau
- [ ] T029 [BLOCKED-EXC] Tes merah `tsnet_logs_off_and_neutral_hostname` di `code/remote/tsnetshim/`: build tanpa logtail, `TS_NO_LOGS_NO_SUPPORT` aktif, dan nama node netral (FR-019)

## Urutan per potongan (Core dulu, lalu Android dan dashboard orang tua paralel, sejak 2026-12-31 09:08 UTC)

Potongan 1 (Core) punya gerbangnya sendiri: build dan tes `opg-core` hijau sebelum potongan lain dimulai. Potongan 2 (Android) dan potongan 3 (dashboard orang tua) boleh paralel setelah gerbang Core lulus. iOS tidak dikerjakan, kecuali diminta. Istilah mengikuti `docs/GLOSSARY.md`.

1. **Potongan 1, Core (`opg-core`)**: T001, T002, T004, T005, T006, T007, T008 (dengan T010 untuk ekspor), T009, T010, T011 (Android uji instrumentasi, ikut potongan 2), T012 sampai T016 sampai T018 (migrasi), T020 sampai T022 (kode pemulihan). Build: `cargo test` hijau.
2. **Potongan 2, Android (aplikasi orang tua dan anak), paralel dengan potongan 3**: T003, T011, T029 (bila Tailscale), T026 (`RemoteNode.kt`, BLOCKED-EXC). Build: `./gradlew testDebugUnitTest` dan `assembleDebug` hijau.
3. **Potongan 3, Dashboard orang tua, paralel dengan potongan 2**: T019 (migrasi tanda versi lama), T023, T024 (BLOCKED-EXC).
4. **Potongan 4, Uji fisik**: T027 (vivo). Pemilik Rezza. Tidak bisa dibalik.

**Tugas yang butuh izin atau tidak bisa dibalik**: T027 (uji fisik), T023 sampai T026 (Tailscale, BLOCKED-EXC sampai amandemen konstitusi di-merge), dan migrasi T016 sampai T018 (mengubah data penyimpanan lama; dijalankan hanya setelah catatan audit dan salinan terverifikasi, FR-011).

## Dependensi

- Fase 1 sebelum fase lain. Fase 2 sampai 6 bisa berurutan tanpa pengecualian. Fase 7 **[BLOCKED-EXC]** menunggu persetujuan pengecualian.
- Analisa (`speckit.analyze`) belum dijalankan. Ditahan sampai jawaban Rezza soal pengecualian masuk, karena teks pengecualian mengubah spec dan plan.
