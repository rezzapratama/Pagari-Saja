# Tasks: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Input**: Design documents from `/specs/036-jalur-koneksi-cerdas/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/path-events.md, quickstart.md

**Tests**: Tes ditulis lebih dulu untuk setiap FR dan harus GAGAL sebelum implementasi (Prinsip VI).

**Organization**: Dikelompokkan per user story. Lingkup backend dan pemicu Android; tidak ada UI baru.

**Dependensi eksternal**:
- Spec 045 (helper Correlation ID). T006 tidak menunggu helper: tes daftar putih memakai pembangkit sementara di `path.rs` (T067). Helper 045 hanya dipakai di T007.
- Diagnosis TCP antar-perangkat di perangkat Android fisik. Phase 10 (SC-005) menunggu hasilnya.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: bisa berjalan paralel (berkas berbeda, tanpa ketergantungan)
- **[Story]**: US1 sampai US5 sesuai spec.md. FR-011 dan FR-012 berada di phase yang paling dekat dengan kebutuhannya.

## Phase 1: Setup

- [ ] T001 Buat berkas modul kosong `code/opg-core/src/path.rs` dan daftarkan di `code/opg-core/src/lib.rs`
- [ ] T004 Tes merah: kode alasan dan nama peristiwa tetap sesuai kontrak di tes modul `code/opg-core/src/events/remote.rs`
- [ ] T002 [P] Tambahkan kode alasan jalur tetap dari `contracts/path-events.md` ke `code/opg-core/src/events/remote.rs`
- [ ] T003 [P] Buat folder uji integrasi `code/opg-net/tests/` dengan berkas kosong `sync_loopback.rs`, `sync_fallback.rs`, dan `path_events.rs`

## Phase 2: Foundational (blocking)

- [ ] T006 Tes merah: baris log menolak field di luar daftar putih (token, PIN, kode pairing, nama Wi-Fi) di `code/opg-core/src/path.rs`
- [ ] T065 [US1] Tes merah `log_line_never_drops_error_silently` di `code/opg-core/src/path.rs`, dengan asersi bahwa masukan di luar kontrak (`attempts_done` > 4) dipetakan ke `reason = unknown` dan dicatat `jalur.offline`, tidak diabaikan diam-diam (Prinsip IX). Tes harus gagal karena asersi sebelum implementasi `log_decision` ditulis. Penulisan `remote.json` diuji di T061.
- [ ] T067 Tes merah `cid_is_16_chars_hex_and_differs_per_choice` di `code/opg-core/src/path.rs`: Correlation ID pemilihan berisi 16 karakter huruf kecil hex dan berbeda untuk setiap pemilihan, dari 1000 pemanggilan tanpa duplikat, memakai sumber acak OS (keputusan agen, pembangkit sementara sampai helper spec 045 masuk)
- [ ] T005 Implementasikan fungsi murni pembentuk baris log dengan daftar putih field (`cid`, `event`, `result`, `reason`, `komponen`) dan pembangkit `cid` (T067 hijau), dengan field `reason` di `code/opg-core/src/path.rs`
- [ ] T007 Tes merah: setiap pemilihan punya Correlation ID 16 karakter yang berbeda di `code/desktop-dashboard/src-tauri/src/pairing.rs`. **Ditunda** sampai helper spec 045 ada di main (lihat Dependensi eksternal). Bila sudah ada, pakai helper itu tanpa membuat helper baru. Ketergantungan: helper Correlation ID dari spec 045 (PR 170). Selama PR 170 belum masuk main, pembangkit di `path.rs` (T067) dipakai dan tidak ada helper baru di dashboard.

**Urutan eksekusi (nomor tetap)**: T004 merah → T002 → T006 merah → T065 merah → T067 merah → T005. Setiap tes harus gagal karena asersi sebelum implementasinya.

**Checkpoint**: fondasi log siap; T004 sampai T006 dimulai dari merah. T007 bergantung pada spec 045.

## Phase 3: User Story 1 - Sinkron lewat jaringan lokal (P1) MVP

**Goal**: Sinkron lewat LAN saat Tailscale mati. Keputusan dari Rust, eksekusi di Android.

**Independent Test**: dua perangkat satu jaringan (loopback untuk logika), Tailscale mati, sinkron berjalan, jalur tercatat `lan`.

### Tes merah US1

- [ ] T008 [US1] Tes merah `path_selects_lan_first` di `code/opg-core/src/path.rs` (FR-001)
- [ ] T009 [US1] Tes merah `lan_selection_logs_cid_and_event` di `code/opg-core/src/path.rs` (FR-008): panggilan runtime `choose_path` menghasilkan `log_line` yang memuat `cid`, `event`, dan `reason`. Gagal sebelum T013 (D1).
- [ ] T010 [P] [US1] Tes merah loopback `sync_loopback_succeeds_10_of_10`, `paired_device_syncs_without_repairing`, dan `old_dashboard_without_cid_still_syncs` di `code/opg-net/tests/sync_loopback.rs` (SC-001 tanpa Tailscale; edge case perangkat sudah dipasangkan dan dasbor versi lama tanpa Correlation ID)
- [ ] T076 [P] [US1] Tes paritas merah `PathParityTest` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/PathParityTest.kt`: untuk tabel kasus R0 sampai R8 (contracts bagian 3), keputusan dari `choose_path` harus sama dengan tabel kasus tetap R0 sampai R8 yang ditulis di tes ini sebelum T015 (tidak bergantung pada kode lama yang dihapus T015). Prinsip VI mewajibkan uji paritas saat logika dipindahkan ke inti. Harus gagal sebelum T015.
- [ ] T011 [P] [US1] Tes merah `SyncPathTest.lanFirstWithoutTailnet` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt` (memanggil keputusan Rust dan tidak menyentuh shim saat LAN berhasil)

### Implementasi US1

- [ ] T012 [US1] Implementasikan pemilihan LAN pertama di `code/opg-core/src/path.rs` hingga T008 hijau
- [ ] T013 [US1] Catat `jalur.pilih` dengan `cid` di `code/opg-core/src/path.rs` hingga T009 hijau
- [ ] T014 [US1] Ekspos keputusan Rust ke Kotlin lewat jembatan `opg-core` di `code/opg-core/src/lib.rs`; `cargo test --manifest-path code/opg-core/Cargo.toml` hijau
- [ ] T014b [US1] Regenerasi binding UniFFI Kotlin (`code/android-agent/app/src/main/java/uniffi/opg_core/opg_core.kt`) dan bangun ulang native library `opg-core` untuk Android setelah T014; `./gradlew testDebugUnitTest` hijau (H6)
- [ ] T015 [US1] Hapus logika keputusan LAN lalu remote dari `RemoteSupervisor.kt` (class `RemoteSupervisor`, dipanggil dari `SyncClient.kt`) dan pakai keputusan Rust (`choose_path`) sebelum sinkron LAN di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T011 hijau. Catatan: berkas ini menggantikan sasaran lama `sync.rs` (H1)

## Phase 4: User Story 2 - Pindah ke Tailscale saat LAN gagal (P1)

**Goal**: Coba ulang tiga kali (2, 5, 10 detik), batas waktu 3 detik per percobaan, lalu pakai Tailscale atau tandai offline. Kegagalan shim tidak menghentikan LAN (FR-012).

**Independent Test**: LAN diblokir, Tailscale aktif (disimulasikan lewat shim tiruan), sinkron pulih lewat Tailscale.

### Tes merah US2

- [ ] T016 [US2] Tes merah `retries_three_times_with_2_5_10_second_backoff` di `code/opg-core/src/path.rs` (FR-002: empat percobaan, jeda 2000, 5000, dan 10000 ms; contracts 2a)
- [ ] T017 [US2] Tes merah `falls_back_to_tailscale_after_lan_fails` di `code/opg-core/src/path.rs` (FR-001, SC-002)
- [ ] T018 [US2] Tes merah `offline_when_both_paths_fail_with_reason` di `code/opg-core/src/path.rs` (edge case, FR-010). Siklus kedua dimulai dari `attempts_done` = 0 pada sinkron berikutnya (C2)
- [ ] T019 [US2] Tes merah `no_tailscale_when_shim_not_ready_lan_unaffected` di `code/opg-core/src/path.rs` (FR-012)
- [ ] T020 [P] [US2] Tes merah `connect_timeout_is_3000_ms` di `code/opg-net/src/tcp.rs` (batas waktu 3 detik per percobaan; uji loopback, socket produksi ada di Android)
- [ ] T021 [P] [US2] Tes loopback merah `sync_falls_back_to_remote_when_lan_refuses` di `code/opg-net/tests/sync_fallback.rs` (SC-002: 10 dari 10 percobaan loopback, bukan satu percobaan)
- [ ] T022 [P] [US2] Tes JVM merah `SyncPathTest.shimDownKeepsLanAndPolicy` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt` (FR-010, FR-012)
- [ ] T071 [P] [US2] Tes JVM merah `SyncPathTest.lanUsesDecisionTimeout3000` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: socket LAN memakai `connect_timeout_ms` = 3000, bukan 5000 (H6; contracts bagian 2)

### Implementasi US2

- [ ] T023 [US2] Implementasikan coba ulang bertingkat (2, 5, 10 detik) di `code/opg-core/src/path.rs` hingga T016 hijau
- [ ] T024 [US2] Implementasikan pindah ke Tailscale dan status offline dengan alasan di `code/opg-core/src/path.rs` hingga T017 dan T018 hijau
- [ ] T025 [US2] Implementasikan `no_tailscale` saat `tailnet_state` = `not_ready` atau `down` di `code/opg-core/src/path.rs` hingga T019 dan T058 hijau
- [ ] T026 [US2] Tambahkan batas waktu koneksi 3000 ms di `code/opg-net/src/tcp.rs` hingga T020 hijau (untuk loopback Rust, T021; socket LAN produksi di Android, T027 dan T071)
- [ ] T027 [US2] Jalankan sinkron Android melalui keputusan Rust, tampilkan teks tertahan contracts 5a, dan laporkan `tailnet_state` dari shim `tsnetshim` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T021, T022, dan T071 hijau; `connect_timeout_ms` diterapkan ke socket LAN
- [ ] T028 [US2] Pastikan kegagalan jalur tidak menghentikan kebijakan tersimpan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` (FR-010), hingga T022 hijau

### FR-013: kunci Tailscale ditolak (kedaluwarsa atau dicabut)

- [ ] T058 [US2] Tes merah `key_rejected_keeps_lan_and_reports_key_rejected` di `code/opg-core/src/path.rs`: setelah penolakan kunci, LAN tetap dipilih, alasan `key_rejected` (bukan `no_tailscale`) dicatat, dan `remote_host` tetap ada dan `remote_authkey` sudah dihapus (AMB-18) tetap ada (FR-013, FR-012, E1)
- [ ] T059 [P] [US2] Tes JVM merah `SyncPathTest.keyRejectedShowsRelinkMessageAndKeepsPolicy` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: pesan tetap pasang ulang tampil, kebijakan tersimpan tidak dihapus (FR-013)
- [ ] T063 [US2] Refaktor tanpa perubahan perilaku: pindahkan pembentuk bagian status dari `code/desktop-dashboard/src/main.ts` ke `code/desktop-dashboard/src/status-parts.ts`. Uji status yang sudah ada tetap hijau. Konstitusi Prinsip VIII: refaktor dipisah dari perubahan perilaku.
- [ ] T064 [US2] Tes merah `key_relink_warning_listed_in_device_status` di `code/desktop-dashboard/src/status-parts.test.ts`: baris peringatan kunci ditolak muncul di daftar status per perangkat (FR-013). Dikerjakan setelah T063 selesai.
- [ ] T060 [US2] Laporkan penolakan kunci dari Android (`SyncClient.kt`, `strings.xml`) lewat `path_reason` (contracts bagian 6) dan tampilkan teks tetap bagian 5a sebagai baris peringatan di daftar status per perangkat yang sudah ada di `code/desktop-dashboard/src/main.ts`, hingga T059 dan T064 hijau (tanpa layar baru)

**Checkpoint**: US1 dan US2 berfungsi tanpa perangkat fisik (loopback dan JVM test).

## Phase 5: User Story 4 - Pairing ulang tidak menghapus jalur jarak jauh diam-diam (P1)

**Goal**: Pairing tanpa `remote.json` memberi tanda dan menunggu konfirmasi orang tua.

**Independent Test**: pairing ulang tanpa konfigurasi jalur; jalur lama tetap ada sampai dikonfirmasi.

### Tes merah US4

- [ ] T029 [P] [US4] Tes merah `pairing_without_remote_file_marks_remote_not_carried` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (FR-006)
- [ ] T030 [P] [US4] Tes merah `reconnect_keeps_remote_until_confirmed` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (FR-007, SC-004)
- [ ] T031 [P] [US4] Tes merah `old_qr_still_parses` di `code/opg-core/src/pairing_qr.rs` (FR-009)
- [ ] T066 [P] [US4] (Ditunda bersama T007; selama itu pakai pembangkit `cid` sementara seperti T067) Tes merah `remote_hilang_event_logged_on_confirm` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: peristiwa `pairing.remote_hilang` dengan result `confirm_required` lalu `confirmed` tercatat dengan `cid` (contract bagian 7; US4 skenario 2; FR-008). Ditunda bersama T007 sampai helper spec 045 masuk (E3)
- [ ] T068 [US4] Tes merah `remote_host_removed_only_after_confirm` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: `remote_host` terhapus hanya bila `confirm_remote_removal` = true (FR-007, US4 skenario 2)

### Implementasi US4

- [ ] T032 [US4] Tambahkan field aditif `remote_carried` dan `remote_missing_reason` ke respons di `code/desktop-dashboard/src-tauri/src/pairing.rs` dan tampilkan tanda itu di daftar status perangkat dasbor (FR-006) hingga T029 hijau
- [ ] T033 [US4] Tahan penghapusan `remote_host` (jalur jarak jauh) sampai konfirmasi di `code/desktop-dashboard/src-tauri/src/pairing.rs` (`merged`, `clear_remote_config`) hingga T030 hijau. Konfirmasi lewat parameter `confirm_remote_removal` (T069)
- [ ] T034 [US4] Pastikan QR lama tetap diterima di `code/opg-core/src/pairing_qr.rs` hingga T031 hijau
- [ ] T061 [US4] Tes merah `remote_json_write_is_atomic_on_failure` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: kegagalan tulis tidak meninggalkan `remote.json` setengah jadi (konstitusi: operasi yang mengubah state bersifat atomik)
- [ ] T062 [US4] Pastikan penulisan `remote.json` memakai `write_atomic` di `code/desktop-dashboard/src-tauri/src/pairing.rs` hingga T061 hijau
- [ ] T069 [US4] Tambahkan parameter `confirm_remote_removal` di `handle_pair` (`code/desktop-dashboard/src-tauri/src/pairing.rs`) dan satu tombol "Hapus jalur jarak jauh lama" di dialog pairing ulang yang sudah ada di `code/desktop-dashboard/src/main.ts` (tanpa layar baru) hingga T068 hijau

## Phase 7: FR-011 dan QR (P1, pelengkap pairing)

**Goal**: IP dalam QR bukan satu-satunya tujuan. QR memuat ID dasbor dan sidik, lalu perangkat mencari dasbor lewat penemuan bila IP berubah.

### Tes merah FR-011

- [ ] T044 [P] [US4] Tes merah `qr_ip_is_not_sole_target` di `code/opg-core/src/pairing_qr.rs` (FR-011)

### Implementasi FR-011

- [ ] T045 [US4] Tambahkan `dashboard_id` dan sidik ke isi QR di `code/opg-core/src/pairing_qr.rs` hingga T044 hijau
- [ ] T086 [P] [FR-011] Tes merah `lan_ip_without_default_route_shows_clear_error` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: tanpa rute keluar, QR tidak memuat `127.0.0.1`; dasbor menampilkan pesan jelas bahwa jaringan tidak ada
- [ ] T087 [P] [FR-011] Tes merah `lan_ip_ignores_vpn_and_tailscale_interfaces` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: antarmuka VPN dan Tailscale (alamat 100.x) tidak dipilih sebagai alamat LAN
- [ ] T088 [P] [FR-011] Tes merah `lan_ip_picks_active_lan_with_multiple_interfaces` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: dengan lebih dari satu antarmuka, dipilih antarmuka LAN yang aktif, bukan yang mati
- [ ] T090 [P] [FR-014] Tes merah `path_failure_switch_not_deferred` di `code/opg-core/src/path.rs`: perpindahan karena kegagalan (R4, R8) dan coba ulang tidak ditahan oleh jarak 10 detik.
- [ ] T091 [P] [FR-014] Tes merah `path_voluntary_switch_deferred_within_10s` di `code/opg-core/src/path.rs`: perpindahan sukarela (misalnya kembali ke LAN) dalam 10 detik ditahan dengan `deferred_min_gap`.
- [ ] T093 [P] [FR-006] Tes merah `status_list_shows_remote_not_carried_mark` di `code/desktop-dashboard/src/main.ts` (tanda jalur tidak dibawa tampil di daftar status per perangkat).
- [ ] T094 [P] [FR-009] Tes merah `old_client_ignores_additive_fields` di `code/opg-core/src/pairing_qr.rs`: klien lama yang tidak mengenal field baru tetap menerima respons.
- [ ] T095 [FR-016] Gerbang start shim Tailscale di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`: shim tidak dimulai bila `remote.json` tidak ada. Sesudah T092 merah.
- [ ] T096 [FR-017] Tes pembuktian (bukan merah, tidak ada implementasi) `tailscale_hostinfo_has_no_location` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: setelah `Start`, `hostinfo.New()` dan Hostinfo yang dikirim tidak punya `Location` (nil). Tugas ini tidak menambah kode implementasi; bukti ada di research.md.
- [ ] T097 [FR-015] Tes pembuktian (bukan merah) `android_hostinfo_device_model_empty` di `code/remote/tsnetshim/hostinfo_android_test.go` dengan `//go:build android`: `hostinfo.New().DeviceModel` bernilai kosong. Dijalankan di emulator prototipe `opg_proto_api36` (emulator-5680), bukan emulator AirDroid. Bukti kode ada di research.md.
- [ ] T098 [FR-003] Tes merah `network_events_coalesce_within_1000ms` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/NetworkDebounceTest.kt`: peristiwa jaringan beruntun dalam 1000 ms memicu satu sinkron (H2). Debounce di Android, bukan di `opg-core`.
- [ ] T099 [FR-005] Tes merah `pin_mismatch_message_and_log_without_pin` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/PinMismatchMessageTest.kt`: pesan "Sertifikat dasbor tidak cocok..." tampil di baris status HP untuk host tersimpan, dan log tidak memuat nilai pin (H1).
- [ ] T092 [P] [FR-016] Tes merah `tailscale_off_by_default_no_coordination_contact` di `code/opg-core/src/path.rs`: tanpa konfigurasi remote, jalur Tailscale tidak aktif dan tidak ada kontak ke layanan koordinasi.
- [ ] T089 [FR-011] Ganti `local_lan_ip` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (dipakai `lib.rs:43` dan `lib.rs:153`) dengan pemilihan antarmuka tanpa rute ke 8.8.8.8, hingga T086 sampai T088 hijau

## Phase 8: User Story 5 - Penemuan dasbor tanpa mengetik alamat (P1)

**Goal**: Dasbor dikenali dari sidik sertifikat (pin), bukan IP dan bukan ID dari mDNS.

**Independent Test**: ubah IP dasbor; perangkat anak menemukannya lagi.

### Tes merah US5

- [ ] T046 [P] [US5] Tes merah `identity_uses_cert_fingerprint_not_ip_or_mdns_id` di `code/opg-net/src/mdns.rs` (FR-004; identitas hanya sidik sertifikat, bukan IP, ID mDNS, atau PIN pairing)
- [ ] T047 [P] [US5] Tes merah `rediscovers_dashboard_after_ip_change` di `code/opg-net/src/mdns.rs` (FR-005)
- [ ] T048 [P] [US5] Tes merah `duplicate_name_dashboards_resolved_by_fingerprint` di `code/opg-net/src/mdns.rs` (edge case: dua dasbor dengan nama sama)
- [ ] T072 [P] [US5] Tes merah `discovery_fails_then_tailscale_selected` di `code/opg-core/src/path.rs`: penemuan gagal, lalu keputusan memakai Tailscale (US5 skenario 2). Diimplementasikan lewat T024 (E2)

### Implementasi US5

- [ ] T049 [US5] Kenali dasbor dari sidik (pin) di `code/opg-net/src/mdns.rs`; ID hanya label hingga T046 dan T048 hijau
- [ ] T050 [US5] Cari ulang dasbor lewat mDNS saat IP berubah di `code/opg-net/src/mdns.rs` hingga T047 hijau
- [ ] T082 [P] [US5] Tes merah `android_rejects_candidate_when_pin_mismatch` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientDiscoveryTest.kt`: kandidat dengan sidik tidak cocok ke `cert_pin` gagal saat handshake, tidak ada byte token yang terkirim (diamati dengan server tiruan yang menghitung byte), host tersimpan tidak berubah (FR-004, FR-005)
- [ ] T083 [P] [US5] Tes merah `android_updates_stored_host_only_after_pin_match` dan `android_unpinned_device_skips_discovery` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientDiscoveryTest.kt`: host tersimpan diperbarui hanya setelah pin TLS cocok; ID dari mDNS tidak dipakai; perangkat tanpa `cert_pin` tidak mencari otomatis
- [ ] T084 [US5] Penemuan mDNS di Android (`NsdManager` browse `_opg._tcp`, izin jaringan dan multicast lock) di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`, hanya menghasilkan kandidat alamat. Sesudah T082 dan T083 hijau. Keputusan jalur tetap di Rust (`code/opg-core/src/path.rs`)
- [ ] T085 [US5] Simpan host baru ke prefs `host` hanya setelah pin TLS lolos, lalu teruskan hasil sebagai `lan_reachable` ke `choose_path`, di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` dan `sync/SyncClient.kt`, sesudah T083 hijau

## Phase 6: User Story 3 - Memilih ulang saat jaringan berganti (P2)

**Goal**: Evaluasi ulang pada peristiwa jaringan dan sinkron berikutnya, tanpa timer polling. Jarak minimum 10 detik antar pemilihan.

**Independent Test**: ganti jaringan saat sesi aktif, jalur dievaluasi ulang.

### Tes merah US3

- [ ] T035 [US3] Tes merah `reselects_on_network_change_event` di `code/opg-core/src/path.rs` (FR-003)
- [ ] T036 [US3] Tes merah `no_polling_timer_is_started` di `code/opg-core/src/path.rs` (FR-003, Assumptions; tes statis: modul tidak memanggil fungsi timer atau sleep)
- [ ] T037 [US3] Tes merah `min_gap_defers_switch_within_10s` di `code/opg-core/src/path.rs` (klarifikasi 10 detik, `deferred_min_gap`)
- [ ] T038 [P] [US3] Tes merah `mid_sync_network_change_fails_with_reason_then_retries` dan `one_log_line_per_switch` di `code/opg-net/tests/path_events.rs` (edge case FR-003; SC-003, tepat satu baris log per pergantian)

### Implementasi US3

- [ ] T039 [US3] Implementasikan evaluasi ulang pada peristiwa di `code/opg-core/src/path.rs` hingga T035 hijau
- [ ] T040 [US3] Implementasikan jarak minimum 10 detik di `code/opg-core/src/path.rs` hingga T037 hijau
- [ ] T074 [P] [US3] Tes JVM merah `SyncPathTest.networkCallbacksMapToEvents` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: pemetaan callback ke peristiwa perubahan jaringan (B3)
- [ ] T041 [US3] Tambahkan peristiwa perubahan jaringan dari Android (`onAvailable`, `onLost`, `onCapabilitiesChanged` bila transport berubah) di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` (hanya peristiwa; tes JVM T074)
- [ ] T075 [US3] Tes merah `r8_interrupted_sync_counts_as_lan_failure` di `code/opg-core/src/path.rs`: bila `sync_interrupted` = true, `lan_reachable` diperlakukan false. R1 sampai R6 berlaku apa adanya dan tidak ada kode alasan baru (contracts bagian 3, R8). Urutan: dikerjakan sebelum T042.
- [ ] T077 [US2] Tes merah `shim_failure_mid_sync_keeps_lan` di `code/opg-core/src/path.rs`: shim gagal saat sinkron berjalan, LAN tetap dipilih, dan pemilihan berikutnya memakai alasan `no_tailscale` (FR-012; edge case spec)
- [ ] T078 [FR-015] Tes merah `tsnet_logs_off_and_neutral_hostname` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: build tanpa logtail (`buildfeatures.HasLogTail` = false), `TS_NO_LOGS_NO_SUPPORT` aktif, dan nama node netral (FR-015). Sumber: tsnet `startLogger` hanya dilewati oleh build tag `ts_omit_logtail`; `TS_NO_LOGS_NO_SUPPORT` membuat transport logtail menjadi no-op.
- [ ] T079 [FR-015, regresi] Tes regresi (sudah hijau di main, PR 167) `log_upload_off_before_server_start` di `code/remote/tsnetshim/tsnetshim.go`: `Start` mengatur `TS_NO_LOGS_NO_SUPPORT=true` sebelum `srv.Up`, dan tes gagal bila unggahan log ke log.tailscale.com terdeteksi (FR-015). Ini perbaikan kode yang sudah ada di main, bukan kode baru (`tsnetshim.go` baris 85 sudah memanggil `disableClientLogUpload()` sebelum `srv.Up`).
- [ ] T080 [FR-015] Tes merah `build_omits_logtail` pada skrip build AAR shim (`code/remote/tsnetshim/buildtags_test.go`): AAR dibangun dengan tag `ts_omit_logtail` sehingga `buildfeatures.HasLogTail` = false (FR-015). Sumber: upstream `startLogger` dilewati oleh tag ini.
- [ ] T081 [FR-015] Tes merah `tailnet_hostname_has_random_id` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/TailnetHostnameTest.kt` (menguji `remoteHostname()` di `SyncClient.kt`): nama node dari `remoteHostname()` tidak memuat model perangkat atau data pribadi (sekarang `pagari-<model>`); ganti dengan pengenal acak netral (FR-015).
- [ ] T042 [US3] Implementasikan kegagalan sinkron di tengah dengan alasan tetap `network_changed`. Android melaporkan fakta sinkron terpotong lewat masukan `sync_interrupted` (disetujui Rezza 2026-12-29 18:04 UTC, lihat plan) dan Rust yang membentuk alasan dan log (D2), lalu percobaan baru di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T038 dan T075 hijau
- [ ] T043 [US3] Pastikan tidak ada timer di `code/opg-core/src/path.rs` hingga T036 hijau

## Phase 9: Polish & verifikasi

- [ ] T051 [P] Jalankan `cargo clippy --all-targets -- -D warnings` untuk `code/opg-core`, `code/opg-net`, dan `code/desktop-dashboard/src-tauri` (konstitusi: gerbang Rust dan gerbang dashboard)
- [ ] T052 [P] Jalankan `cargo fmt --all -- --check` untuk `code/opg-core`, `code/opg-net`, dan `code/desktop-dashboard/src-tauri` (konstitusi: gerbang Rust)
- [ ] T053 Jalankan `cargo test` untuk `opg-net` (termasuk `tests/`), `opg-core`, dan `desktop-dashboard/src-tauri`, lalu `npm test` di `code/desktop-dashboard` (termasuk T064)
- [ ] T054 Jalankan `./gradlew testDebugUnitTest` dan `./gradlew assembleDebug` di `code/android-agent` (konstitusi: gerbang Android)
- [ ] T055 Perbarui `specs/036-jalur-koneksi-cerdas/checklists/requirements.md` sesuai hasil akhir

## Phase 10: Uji fisik perangkat Android fisik (SC-002 dan SC-005, terpisah, tidak bisa diganti loopback)

**Catatan**: tugas ini hanya bisa dijalankan setelah diagnosis TCP antar-perangkat selesai dan Rezza mengizinkan pengujian fisik. Diagnosis itu memblokir SC-005.

- [ ] T056 Pasangkan perangkat Android fisik lewat Wi-Fi ke dasbor; ulangi sepuluh kali; catat `cid` tiap percobaan di `local/research` (SC-005)
- [ ] T057 Uji pindah jaringan di perangkat Android fisik dan pulihkan lewat Tailscale; izin Rezza wajib sebelum aplikasi dibuka dan ditutup berulang (SC-002, US3)
- [ ] T073 Diagnosis TCP antar-perangkat di jaringan perangkat Android fisik. Pemilik: Rezza. Hasil dicatat di `local/research` sebelum T056 dimulai (SC-005)

## Urutan per potongan (Core dulu, lalu Android dan dashboard orang tua paralel, sejak 2026-12-31 09:08 UTC)

Potongan 1 (Core) punya gerbangnya sendiri: build dan tes `opg-core` dan `opg-net` hijau sebelum potongan lain dimulai. Potongan 2 (Android) dan potongan 3 (dashboard orang tua) boleh dikerjakan paralel setelah gerbang Core lulus. iOS tidak dikerjakan, kecuali diminta secara eksplisit. Istilah mengikuti `docs/GLOSSARY.md`: "dashboard orang tua", "kode pairing", "pemulihan".

1. **Potongan 1, Core (`opg-core`, `opg-net`)**: T001 sampai T006, T065, T067, T005, T008 sampai T013, T016 sampai T026, T035 sampai T043, T058, T072, T075, T077, T090 sampai T092, T094, T020, T021, T031, T034, T044, T045, T046 sampai T050, T051 sampai T053. Build: `cargo test` dan `clippy` hijau.
2. **Potongan 2, Android dan shim tsnet, paralel dengan potongan 3**: T076 (sebelum T015), T010, T011, T014, T014b, T015, T022, T027, T028, T041, T059, T060 (bagian Android), T071, T074, T078 sampai T085, T095 sampai T099. Build: `./gradlew testDebugUnitTest` dan `assembleDebug` hijau, serta `go test ./...` di `code/remote/tsnetshim`. T076 harus gagal sebelum T015.
3. **Potongan 3, Dashboard orang tua (Tauri dan `main.ts`), paralel dengan potongan 2**: T007 (ditunda sampai PR 170 merge), T029, T030, T032, T033, T061, T062, T063, T064, T066 (ditunda bersama T007), T068, T069, T086 sampai T089, T093, T060 (bagian dasbor). Build: `cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml` dan `npm test` hijau.
Pemetaan lengkap: setiap tugas T001 sampai T099 sudah masuk salah satu potongan 1 sampai 3, potongan 4 (uji fisik), atau fase polish (T051 sampai T055). T070 tidak dipakai. T007 dan T066 tetap ditunda sampai PR 170 masuk main.
4. **Potongan 4, Uji fisik**: T056, T057, T073. Ini tidak bisa dibalik; lihat catatan di bawah.

**Tugas yang tidak bisa dibalik atau butuh izin**
- T057 (uji pindah jaringan di perangkat Android fisik dan pulih lewat Tailscale): butuh izin Rezza. Mengubah tailnet tidak bisa dibatalkan dari repo.
- T073 (diagnosis TCP di jaringan perangkat Android fisik): pemilik Rezza. Tidak ada perubahan kode.
- T015 (hapus logika `RemoteSupervisor`): bisa dibalik dengan revert, tetapi hanya setelah T076 merah dan T014 hijau. Tanpa itu, paritas tidak bisa dibuktikan.
- T061 dan T062 (tulis `remote.json`): mengubah berkas di dasbor. Tes atomik sudah ada sebelum implementasi.

## Dependencies & Execution Order

- Setup (T001 sampai T003) lalu Foundational (T004 sampai T006) harus selesai dulu. T007 ditunda dan tidak masuk hitungan fase. ID T070 tidak dipakai.
- US1 dan US2 (P1) setelah Foundational; US4 (P1) dan FR-011 paralel dengan keduanya.
- US5 (P1) setelah FR-011 (T045) selesai, karena sidik di QR dipakai untuk mengenali dasbor; ID dasbor hanya label. US3 (P2) setelah US1 dan US2.
- Phase 10 setelah semua fase implementasi dan diagnosis TCP. SC-005 diblokir sampai diagnosis itu selesai.

## Notes

- Setiap tes ditulis dan dilihat gagal dulu sebelum implementasi.
- Urutan blok fase di berkas tidak berurutan (Phase 5 dan 6 muncul sebelum Phase 7 dan 8). Eksekusi mengikuti bagian "Urutan per potongan".
- Berkas `code/opg-core/src/path.rs` dipakai banyak tugas; kerjakan berurutan.
- Sasaran sinkron adalah `SyncClient.kt` (Android), bukan `sync.rs`. Ini koreksi dari H1.
- Dependensi eksternal: T073 (diagnosis perangkat Android fisik, pemilik Rezza) dan PR 170 (spec 045). Kondisi selesai: hasil T073 tercatat di `local/research`, dan PR 170 sudah masuk main.
- Tidak ada tugas untuk layar baru. Tombol konfirmasi T069 adalah satu kontrol di dialog yang sudah ada. Referensi `000-peta-layar.md` belum ada di repo.
