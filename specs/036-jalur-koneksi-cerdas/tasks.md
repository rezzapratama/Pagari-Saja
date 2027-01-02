# Tasks: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Input**: Design documents from `/specs/036-jalur-koneksi-cerdas/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/path-events.md, quickstart.md

**Tests**: Tes ditulis lebih dulu untuk setiap perilaku dan harus GAGAL karena asersi sebelum implementasi (Prinsip VI). Tes penjaga (regresi) yang sudah hijau ditandai eksplisit. Bila fungsi, field, atau modul belum ada, tes merah boleh memakai stub bertanda tangan benar yang mengembalikan nilai salah (R8-L1).

**Organization**: Dikelompokkan per user story, lalu fase pendukung dan SOS. Lingkup backend dan pemicu Android; tidak ada layar baru. Satu dialog baru (T119) dan satu tombol baru (T180, T181), empat tampilan (FR-005, FR-006, FR-007, FR-013).

**Perubahan revisi kedelapan (keputusan koordinator 2027-01-02, pemindahan pairing 045; R7-1)**: tugas pairing dasbor pindah ke Potongan 3b dan menunggu PR-0 spec 045 masuk main. Aturan pairing ditulis di `code/opg-core/src/pairing.rs` sebagai fungsi murni, adaptor dasbor hanya menyimpan.

**Perubahan revisi ketujuh (analisa resmi 5f967f3, 2027-01-02)**: T178 dihapus (R6-H2), T179 baru (R6-M7); T069, T118, T119, T141, dan T142 ditahan (R6-H1) sampai tombol disetujui; lihat revisi kesembilan. Penggabungan `main` memakai merge, tanpa rebase (R6-L8).

**Perubahan revisi keenam (analisa resmi c0fb1aa, 2027-01-02)**: T177 dan T178 baru; T133 dipecah menjadi T133a dan T133b; T007, T066, dan T112 tidak lagi menunggu PR 170; catatan pairing lama tidak dihapus (R3-H3, R5-H1).

**Perubahan revisi kelima (analisa resmi 07cd88a, 2027-01-02)**: tugas baru T176 (Phase 15). Tugas Go dan Kotlin dipisah (T106b, T160b, T173b). Backoff sinkron dihapus (R4-H1). Skrip AAR pindah ke `code/scripts/` (R4-C1).

**Perubahan revisi keempat (analisa resmi b869c4d, 2027-01-02)**: tugas baru T166 sampai T175 (Phase 15). T158 dihapus (H5) dan tidak dipakai ulang. Tugas lain diperbarui sesuai analisa.

**Perubahan revisi ketiga (analisa resmi 7eb8fe9, 2027-01-02)**: tugas baru T150 sampai T165. Urutan tes merah sebelum implementasi dirapikan di bagian Urutan per potongan (M11). Peristiwa jaringan dan penemuan diuji di Android, bukan di `path.rs` (M12).

**Perubahan 2027-01-02 (revisi kedua, analisa resmi 85bdfca)**: ID tidak dipakai, dan tidak boleh dipakai ulang: T037, T040, T044 sampai T050, T070, T090, T091, T094, T121, T122, T124, T135, T140, T145, T148. Tugas baru: T136, T137, T138, T139, T141, T142, T143, T144, T146, T147, T149.

**Dependensi eksternal**:
- Correlation ID: pembangkit `cid` dibuat T005 di `path.rs`. T066 dan T112 memakainya dan tidak menunggu PR 170 (R5-M2). Uji gabungan BATAL dijalankan setelah 045 masuk main (R5-M3, R6-M2).
- Diagnosis TCP antar-perangkat di perangkat Android fisik: Phase 12 (SC-005) menunggu hasilnya.
- Sinyal penolakan kunci di tsnet v1.106.6: sudah dibuktikan (T104, research.md). T105 sampai T106 dikerjakan setelah gerbang analisa.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: bisa berjalan paralel (berkas berbeda, tanpa ketergantungan)
- **[Story]**: US1 sampai US5 sesuai spec.md. Phase pendukung dan SOS tidak memakai label story.

## Phase 1: Setup

- [ ] T001 Buat berkas modul `code/opg-core/src/path.rs` dan daftarkan di `code/opg-core/src/lib.rs` dengan tipe `PathInputs`, `PathDecision`, `TailnetState`, `PathKind`, dan stub `choose_path` yang belum berfungsi, agar tes merah T006 sampai T009 bisa dikompilasi (R6-M6)
- [ ] T004 Tes merah: kode alasan tetap, nama peristiwa (termasuk `pairing.tailnet_daftar` dan `dasbor.pin_tidak_cocok`), dan kode `pin_mismatch` dan `remote_registered` sesuai kontrak di tes modul `code/opg-core/src/path.rs`
- [ ] T002 [P] Tambahkan kode alasan jalur tetap dari `contracts/path-events.md` bagian 5 ke `code/opg-core/src/path.rs` (L5)
- [ ] T003 [P] Tambah berkas kosong `sync_loopback.rs`, `sync_fallback.rs`, dan `path_events.rs` di folder `code/opg-net/tests/` yang sudah ada (berisi `e2e_loopback.rs`, R6-L7)

## Phase 2: Foundational (blocking)

- [ ] T006 Tes merah: baris log menolak field di luar daftar putih (token, PIN, kode pairing, nama Wi-Fi) di `code/opg-core/src/path.rs`
- [ ] T065 [US1] Tes merah `log_line_never_drops_error_silently` di `code/opg-core/src/path.rs`: masukan di luar kontrak (`attempts_done` > 4) dipetakan ke `reason = unknown` dan dicatat `jalur.offline`, tidak diabaikan diam-diam (Prinsip IX). Gagal karena asersi sebelum `log_decision` ditulis.
- [ ] T067 Tes merah `cid_is_16_chars_hex_and_differs_per_choice` di `code/opg-core/src/path.rs`: Correlation ID berisi 16 karakter huruf kecil hex dan berbeda untuk setiap sinkron tanpa `PathInputs.cid`, dari 1000 pemanggilan tanpa duplikat, memakai sumber acak OS (keputusan agen; menguji pembangkit yang dibuat T005, R5-M2)
- [ ] T005 Implementasikan fungsi murni pembentuk baris log dengan daftar putih field (`cid`, `event`, `result`, `reason`, `komponen`) dan pembangkit `cid` (hingga T067 hijau), di `code/opg-core/src/path.rs`, diekspor dengan `pub use` agar dasbor bisa memakai keduanya (R8-L9)
- [ ] T007 Digabung ke T066 (R6-L4); tidak ada tugas terpisah.

**Urutan eksekusi (nomor tetap)**: T001 → T004 merah → T002 → T006 merah → T065 merah → T067 merah → T005. Setiap tes harus gagal karena asersi sebelum implementasinya.

**Checkpoint**: fondasi log siap. T066 memakai pembangkit T005 (R5-M2).

## Phase 3: User Story 1 - Sinkron lewat jaringan lokal (P1) MVP

**Goal**: Sinkron lewat LAN saat Tailscale mati. Keputusan dari Rust, eksekusi di Android. Node tidak dijalankan bila percobaan LAN pertama berhasil.

**Independent Test**: dua perangkat satu jaringan (loopback untuk logika), Tailscale mati, sinkron berjalan, jalur tercatat `lan`.

### Tes merah US1

- [ ] T008 [US1] Tes merah `path_selects_lan_first` di `code/opg-core/src/path.rs` (FR-001)
- [ ] T009 [US1] Tes merah `lan_selection_logs_cid_and_event` di `code/opg-core/src/path.rs` (FR-008): panggilan `choose_path` menghasilkan `log_line` yang memuat `cid`, `event`, dan `reason`.
- [ ] T010 [P] [US1] Tes merah loopback `sync_loopback_succeeds_10_of_10`, `paired_device_syncs_without_repairing`, dan `old_dashboard_without_cid_still_syncs` di `code/opg-net/tests/sync_loopback.rs` (SC-001, edge case). Hanya simulasi aturan; bukti kode produk di T162 (M10)
- [ ] T076 [P] [US1] **Tes penjaga** `PathParityTest` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/PathParityTest.kt`: untuk tabel kasus R0 sampai R6, R8, R3a, dan R9 (contracts bagian 3), keputusan dari `choose_path` harus sama dengan tabel tetap di tes ini. Sudah hijau setelah pemilihan Rust lengkap (R3-M8); dijaga sampai checkpoint Phase 6.
- [ ] T011 [P] [US1] Tes merah `SyncPathTest.lanFirstWithoutTailnet` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: memanggil keputusan Rust dan tidak menyentuh shim saat LAN berhasil
- [ ] T120 [P] [US1] Tes JVM merah di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteSupervisorTest.kt` (berkas ada, diperbarui): (a) node tidak dijalankan bila percobaan LAN pertama berhasil (C2, US1 skenario 2); (b) node dijalankan setelah percobaan LAN pertama gagal, termasuk untuk SOS; (c) start berjalan di luar thread sinkron, dan membaca status tidak menunggu start (U1); (d) node sinkron berhenti setelah 5 menit tanpa kebutuhan, diperiksa di setiap sinkron; kebutuhan = percobaan LAN gagal atau lalu lintas Tailscale berhasil (AMB-21); node pendaftaran berhenti setelah pendaftaran selesai; (e) sinkron data tetap tiap 30 detik tanpa backoff; SOS tanpa backoff; selama antrean SOS belum kosong jeda tetap 30 detik; node pendaftaran tidak dihentikan saat sinkron memakainya (M4, R4-H1). Tes ini menjaga siklus hidup node, bukan keputusan jalur (H5).

### Implementasi US1

- [ ] T012 [US1] Implementasikan pemilihan LAN pertama di `code/opg-core/src/path.rs` (R0, R1, R2) hingga T008 dan T065 hijau (R4-M9)
- [ ] T013 [US1] Catat `jalur.pilih` dengan `cid` di `code/opg-core/src/path.rs` hingga T009 hijau
- [ ] T014 [US1] Ekspos keputusan Rust ke Kotlin lewat jembatan `opg-core` di `code/opg-core/src/lib.rs`; `cargo test --manifest-path code/opg-core/Cargo.toml` hijau. Permukaan FFI hanya `choose_path`, `PathInputs`, `PathDecision`, `TailnetState`, `PathKind` (contracts bagian 8).
- [ ] T014b [US1] Regenerasi binding UniFFI Kotlin (`code/android-agent/app/src/main/java/uniffi/opg_core/opg_core.kt`) dan bangun ulang native library `opg-core` untuk Android setelah T014 dan T133a dan T133b; `./gradlew testDebugUnitTest` hijau (H6)
- [ ] T015 [US1] Panggil `choose_path` sebelum sinkron LAN di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`, dan hapus logika LAN-vs-remote dari `RemoteSupervisor.kt` (H5). Hapus juga `RemotePath.kt` beserta tesnya (`remoteRetryTarget`, M3). Hingga T011 hijau; T120 hijau lewat T136 (R8-L6). T076 dijaga sebelum tugas ini dan hijau di checkpoint Phase 6.
- [ ] T136 [US1] Implementasikan siklus hidup node di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RemoteSupervisor.kt` dan `RemoteNode.kt` hingga T120 dan T168 hijau (R5-L1): start node setelah percobaan LAN pertama gagal (ambang dua kegagalan di kode diganti satu, I2), di luar thread sinkron; status dibaca tanpa menunggu start; node sinkron berhenti setelah 5 menit tanpa kebutuhan, diperiksa tiap sinkron, dan node pendaftaran berhenti setelah pendaftaran; start gagal kena backoff (C2, U1, AMB-21; sinkron data tanpa backoff, R4-H1); argumen `urgent` lama di `RemoteSupervisor.tick` dihapus (M3)

## Phase 4: User Story 2 - Pindah ke Tailscale saat LAN gagal (P1)

**Goal**: Coba ulang tiga kali (2, 5, 10 detik), batas sambung 3 detik per percobaan, lalu pakai Tailscale atau tandai offline. Kegagalan shim tidak menghentikan LAN (FR-012).

**Independent Test**: LAN diblokir, Tailscale aktif (disimulasikan lewat shim tiruan), sinkron pulih lewat Tailscale.

### Tes merah US2

- [ ] T016 [US2] Tes merah `retries_three_times_with_2_5_10_second_backoff` di `code/opg-core/src/path.rs` (FR-002: empat percobaan, jeda 2000, 5000, dan 10000 ms; contracts 2a)
- [ ] T017 [US2] Tes merah `falls_back_to_tailscale_after_lan_fails` di `code/opg-core/src/path.rs` (FR-001, SC-002)
- [ ] T018 [US2] Tes merah `offline_when_both_paths_fail_with_reason` di `code/opg-core/src/path.rs` (edge case, FR-010). Siklus kedua dimulai dari `attempts_done` = 0 pada sinkron berikutnya.
- [ ] T019 [US2] Tes merah `no_tailscale_when_shim_not_ready_lan_unaffected` di `code/opg-core/src/path.rs` (FR-012)
- [ ] T127 [US2] Tes merah `r9_exhausted_returns_no_tailscale_and_logs` di `code/opg-core/src/path.rs`: `choose_path` dengan `attempts_done` = 4, `lan_reachable` = false, dan `tailnet_state` = `down` menghasilkan `kind` = `offline`, `reason` = `no_tailscale`, dan baris log `jalur.offline` (contracts bagian 3, R5 dan R9).
- [ ] T165 [US2] Tes merah `r9_urgent_resumes_lan_with_attempts_left` di `code/opg-core/src/path.rs`: `urgent` = true, `attempts_done` = 1, `lan_reachable` = false, dan `tailnet_state` = `down` menghasilkan `retry_lan` (R3), sehingga sisa percobaan LAN dilanjutkan dalam sinkron yang sama (M3)
- [ ] T020 [P] [US2] Tes merah `connect_timeout_is_3000_ms` di `code/opg-net/src/tcp.rs` (batas sambung 3 detik per percobaan, konstanta `CONNECT_TIMEOUT`, uji loopback; socket produksi ada di Android, R8-L2)
- [ ] T021 [P] [US2] Tes loopback merah `sync_falls_back_to_remote_when_lan_refuses` di `code/opg-net/tests/sync_fallback.rs` (SC-002: 10 dari 10 percobaan loopback). Hanya simulasi aturan; bukti produk di T163 (M10)
- [ ] T022 [P] [US2] Tes JVM merah `SyncPathTest.shimDownKeepsLanAndPolicy` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt` (FR-010, FR-012)
- [ ] T071 [P] [US2] Tes JVM merah `SyncPathTest.lanUsesDecisionTimeout3000` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: socket LAN memakai `connect_timeout_ms` = 3000 (contracts bagian 2)
- [ ] T137 [P] [US2] Tes JVM merah `SyncPathTest.httpErrorStatusCountsAsReachable` dan `SyncPathTest.timeoutBeforeResponseCountsAsFailed` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: status HTTP galat dihitung `lan_reachable` = true; tidak tersambung, pin tidak cocok, atau tidak ada respons sampai batas baca dihitung gagal (U4, contracts 2a)
- [ ] T077 [US2] Tes merah `shim_failure_mid_sync_keeps_lan` di `code/opg-core/src/path.rs`: shim gagal saat sinkron berjalan, LAN tetap dipilih, dan pemilihan berikutnya memakai alasan `no_tailscale` (FR-012; edge case spec)

### Implementasi US2

- [ ] T023 [US2] Implementasikan coba ulang bertingkat (2, 5, 10 detik) di `code/opg-core/src/path.rs` hingga T016 hijau
- [ ] T024 [US2] Implementasikan pindah ke Tailscale dan status offline dengan alasan di `code/opg-core/src/path.rs` hingga T017 dan T018 hijau
- [ ] T025 [US2] Implementasikan `no_tailscale` saat `tailnet_state` = `not_ready` atau `down`, dan `key_rejected` untuk R5 di `code/opg-core/src/path.rs` hingga T019, T077, dan T058 hijau
- [ ] T128 [US2] Pastikan R9 dihitung di `code/opg-core/src/path.rs` saja, tanpa fungsi FFI baru, hingga T127 dan T165 hijau. Android memanggil `choose_path` sekali lagi dengan keadaan R9.
- [ ] T026 [US2] Tambahkan batas waktu koneksi 3000 ms di `code/opg-net/src/tcp.rs` hingga T020 hijau (untuk loopback Rust, T021; socket LAN produksi di Android, T027 dan T071)
- [ ] T027 [US2] Jalankan sinkron Android melalui keputusan Rust, terapkan definisi percobaan gagal (T137), tampilkan teks tertahan contracts 5a sebagai baris status layar utama di `MainActivity.kt` (teks EN/MS di `values/strings.xml`, `values-en/strings.xml`, dan `values-ms-rMY/strings.xml`), diuji T177 (R4-M8), dan laporkan `tailnet_state` dari shim `tsnetshim` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T022, T071, T137, T162, T163, dan T177 hijau (T021 tidak dipakai di sini, L4/M10)
- [ ] T028 [US2] Pastikan kegagalan jalur tidak menghentikan kebijakan tersimpan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` (FR-010) dan pastikan shim yang gagal di tengah sinkron hanya memengaruhi pemilihan berikutnya (T077), hingga T022 dan T161 hijau; penegakan kebijakan dipisah dari siklus jaringan (R8-L4)

### FR-013 dan FR-020: kunci Tailscale ditolak dan penyimpanan kunci

- [ ] T058 [US2] Tes merah `key_rejected_keeps_lan_and_reports_key_rejected` di `code/opg-core/src/path.rs` (A3, I4): bila LAN berhasil dengan `tailnet_state` = `key_rejected`, keputusannya `kind` = `lan` dan `reason` = `lan_selected`. Tes ini juga memastikan `PathDecision` tidak punya field `path_reason`. Bila hasilnya `offline` dengan `tailnet_state` = `key_rejected`, `reason` = `key_rejected` (R5, R6). Penurunan `path_reason` di Android diuji di T059.
- [ ] T059 [P] [US2] Tes JVM merah `SyncPathTest.keyRejectedSetsPathReasonAndKeepsPolicy` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: `path_reason` = `key_rejected` diturunkan dari `tailnet_state` yang dilaporkan (I4); HP hanya mengirim `path_reason`, pesan tampil di dasbor (R4-H2); kebijakan tersimpan tidak dihapus (FR-013)
- [ ] T104 [US2] (selesai, lihat research.md bagian "Sinyal kunci ditolak (H3, T104 ditutup 2027-01-02)") Pembuktian sumber dan tes dengan server kontrol tiruan.
- [ ] T105 [US2] Tes merah `TestStartClassifiesKeyRejected` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: galat `invalid authkey` menghasilkan `key_rejected`; `authkey expired`, `authkey revoked`, `rate limited`, dan galat backend lain menghasilkan `no_tailscale` dan kunci tetap; teks galat mentah tidak muncul di log (A1, H9, FR-020). Sinyal: `tsnet.Up: backend: invalid authkey` (terbukti di T104). Hanya `invalid authkey` yang terbukti (T104); expired dan revoked dicek di sini dan tetap `no_tailscale` (A1).
- [ ] T106 [US2] (Go) Kembalikan `key_rejected` dari `code/remote/tsnetshim/tsnetshim.go` hingga T105 hijau (FR-013, H3, R3-H8)
- [ ] T106b [US2] (Kotlin) Pakai `key_rejected` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RemoteNode.kt` setelah AAR dibangun ulang (T109) hingga tes Go T105 hijau; tes JVM `RemoteNodeErrorMappingTest.onlyReasonCodeLogged` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteNodeErrorMappingTest.kt` hijau: Kotlin hanya menulis kode alasan, tanpa teks galat mentah (R4-M3, R5-M5)
- [ ] T138 [P] [US2] Tes JVM merah `RemoteStateRulesTest` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteStateRulesTest.kt`: (a) `remote_host` sama dan sudah terdaftar, state dipertahankan; kunci baru mengikuti aturan tunggal (U7, R3-H6); (b) `remote_host` berbeda, state lama dihapus sebelum mendaftar (U7); (c) `key_rejected` tersimpan sampai kunci baru atau node up (U8); (d) galat backend lain menjaga kunci dan tidak menjadi `key_rejected` (U8); (e) node terdaftar yang meminta login ulang: state dihapus dan kunci baru dari pairing dipakai (M2); (f) kunci baru disimpan terenkripsi dan node dicoba sekali 30 detik: tersambung berarti kunci dibuang, gagal jaringan berarti kunci tetap (H6); (g) pembanding `remote_host` memakai nilai di penanda (M6)
- [ ] T107 [US2] Tes JVM merah `SyncPathTest.rejectedKeyDiscardedEvenIfStartFails` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: kunci yang ditolak dibuang dari penyimpanan meski start gagal (AMB-18), dan `remote_host` tetap ada (M7, A3)
- [ ] T108 [US2] Buang kunci yang ditolak di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` (`RemoteKeyStore`) hingga T107 hijau. Kunci dibuang saat ditolak, tidak menunggu start berhasil (M7).
- [ ] T139 [US2] Implementasikan aturan FR-020 di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` dan `RemoteKeyStore`, hingga T138 hijau: pembanding `remote_host` dan penanda terdaftar (ditulis hanya setelah pendaftaran berhasil), serta penyimpanan `key_rejected` yang bertahan dan penghapusan state saat login ulang diminta (M2)
- [ ] T063 [US2] Refaktor tanpa perubahan perilaku: pindahkan pembentuk bagian status dari `code/desktop-dashboard/src/main.ts` ke `code/desktop-dashboard/src/status-parts.ts`. Uji status yang sudah ada tetap hijau. Konstitusi Prinsip VIII: refaktor dipisah dari perubahan perilaku.
- [ ] T064 [US2] Tes merah `key_relink_warning_listed_in_device_status` di `code/desktop-dashboard/src/status-parts.test.ts`: baris peringatan kunci ditolak muncul di daftar status per perangkat (FR-013). Dikerjakan setelah T063.
- [ ] T060 [US2] Bagian Android: kirim `path_kind` dan `path_reason` (contracts bagian 6, diturunkan dari `tailnet_state`) lewat `SyncProtocol.statusBody` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`, hingga T059 hijau (R4-M1, R4-H2: tanpa pesan di HP). Bagian dasbor: tampilkan teks tetap bagian 5a sebagai baris peringatan di `code/desktop-dashboard/src/main.ts`, hingga T064 hijau (tanpa layar baru).

**Checkpoint**: US1 dan US2 berfungsi tanpa perangkat fisik (loopback dan JVM test).

## Phase 5: User Story 4 - Pairing ulang tidak menghapus jalur jarak jauh diam-diam (P1)

**Goal**: Pairing tanpa `remote.json` memberi tanda dan menunggu konfirmasi orang tua di dasbor. HP hanya menghapus jalur lama bila respons membawa konfigurasi baru atau `remote_removal_confirmed` = true. Alur ini tidak pernah menghapus `remote.json` di dasbor.

**Independent Test**: pairing ulang tanpa konfigurasi jalur; jalur lama tetap ada sampai dikonfirmasi.

### Tes merah US4

- [ ] T029 [P] [US4] Tes merah `pairing_without_remote_file_marks_remote_not_carried` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (FR-006)
- [ ] T030 [P] [US4] Tes penjaga `reconnect_keeps_remote_until_confirmed` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (FR-007, SC-004): pairing ulang tidak mengubah `remote.json` dasbor dan tidak mengirim penghapusan ke HP tanpa konfirmasi.
- [ ] T031 [P] [US4] Tes regresi `old_qr_still_parses` di `code/opg-core/src/pairing_qr.rs` (FR-009). **Tes penjaga: sudah hijau sejak awal**, karena parser QR tidak berubah. Dijalankan untuk mengunci Prinsip X.
- [ ] T068 [US4] Tes penjaga `remote_json_untouched_by_pairing` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: pairing ulang, dengan atau tanpa parameter konfirmasi, tidak menghapus `remote.json` dasbor (FR-007, contracts 6)
- [ ] T141 [US4] Tes merah `remote_dialog_required_when_device_had_remote_carried` di `code/opg-core/src/pairing.rs` (`mod tests`, R7-1): dialog diperlukan saat tombol "Pasangkan ulang tanpa Tailscale" ditekan, bila dasbor tidak punya `remote.json` dan ada HP dengan `remote_carried` = true; catatan lama tanpa field dianggap tidak diketahui (dialog tidak muncul); dialog tidak diperlukan bila dasbor punya konfigurasi remote (U2, H3)
- [ ] T061 [US4] **Tes penjaga** `remote_json_write_is_atomic_on_failure` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: kegagalan tulis tidak meninggalkan `remote.json` setengah jadi (konstitusi: operasi yang mengubah state bersifat atomik)
- [ ] T114 [US4] Tes JVM merah `RemoteRetentionTest` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/RemoteRetentionTest.kt`: unit produksi fungsi murni keputusan hapus konfigurasi di `MainActivity.kt` (R8-L3); pairing tanpa `remote_host` baru dan tanpa `remote_removal_confirmed` = true tidak menghapus `remote_host` dan kunci di HP (FR-007, SC-004, C1)
- [ ] T116 [US4] Tes merah `remote_removal_confirmed_on_pair` di `code/opg-core/src/pairing.rs` (`mod tests`, R7-H1): fungsi murni mengembalikan true hanya bila ketiga syarat contracts bagian 6 terpenuhi. Tes adaptor `pair_response_carries_remote_removal_confirmed` di `code/desktop-dashboard/src-tauri/src/pairing.rs` menunggu fungsi itu
- [ ] T118 [US4] Tes merah `remote-dialog.test.ts` di `code/desktop-dashboard/src/remote-dialog.test.ts` (tanpa DOM, R7-M2): fungsi murni `onNewCodeClick(openDialog)` tidak memanggil `openDialog` (H2); `onPairAgainClick(openDialog)` memanggilnya tepat sekali; `onDialogChoice` dengan pilihan "Batal" tidak mengganti kode pairing; pilihan "Pasangkan ulang" meminta kode baru dengan `confirm_remote_removal` = true (FR-007, H2, kontrak 5a)

### Implementasi US4

- [ ] T032 [US4] Tambahkan field aditif `remote_carried` dan `remote_missing_reason` ke respons di `code/desktop-dashboard/src-tauri/src/pairing.rs` dan tampilkan tanda itu di daftar status perangkat dasbor (FR-006); baca `remote_missing_reason` dan `remote_carried` dari `PairedDevice` lewat perintah daftar perangkat (R4-M2) hingga T029 hijau. Tes T093 hijau lewat tugas ini.
- [ ] T033 [US4] Jangan ubah `set_remote_config`. `handle_pair` tetap hanya membaca `remote.json`; pastikan pairing ulang tidak memanggil `merged` atau `clear_remote_config` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (H4). Tes T030 (bagian `remote.json`) dan T068 menjadi tes penjaga.
- [ ] T034 [US4] Pastikan QR lama tetap diterima di `code/opg-core/src/pairing_qr.rs` hingga T031 hijau (regresi; tidak ada perubahan parser)
- [ ] T062 [US4] Verifikasi saja: pastikan penulisan `remote.json` memakai `write_atomic` di `code/desktop-dashboard/src-tauri/src/pairing.rs` hingga T061 hijau
- [ ] T069 [US4] Tambahkan parameter `confirm_remote_removal: Option<bool>` (R4-M4; `None` sama dengan `false`) ke perintah dasbor "Kode baru" (`new_pairing_code` di `code/desktop-dashboard/src-tauri/src/lib.rs`, adaptor di `pairing.rs`; aturannya di opg-core, R7-1): nilainya melekat pada kode baru itu dan habis bersama kode itu (contracts bagian 6), pemanggil ikut diperbarui: `main.ts` (tombol Kode baru), `access.rs` (peran perintah), `dom-i18n.ts` (teks EN/MS); hingga T116 hijau (R6-L9). Tes merah untuk flag bernama (`confirm_remote_removal` melekat pada kode) ditulis di `code/desktop-dashboard/src-tauri/src/pairing.rs` sebelum implementasi (R8-M2). Bukan parameter `handle_pair` dan bukan permintaan dari HP.
- [ ] T142 [US4] Implementasikan fungsi murni `remote_dialog_required` di `code/opg-core/src/pairing.rs` (R7-1; dipindah dari T156 sesuai R7-H2, sehingga T141 merah lebih dulu), lalu panggil dari perintah Tauri baru `remote_dialog_status` (nama dipakai T181 dan balasan tiruan di `code/desktop-dashboard/src/dev/mock-invoke.ts`) di `code/desktop-dashboard/src-tauri/src/pairing.rs` dan `lib.rs` serta peran di `access.rs`, dengan `pub use` di `code/opg-core/src/lib.rs` (R7-M4), hingga T141 hijau (L4, R4-M4): perintah yang mengembalikan kebutuhan dialog, berdasarkan `remote.json` dasbor dan catatan `remote_carried` = true pada HP terpasang
- [ ] T117 [US4] Implementasikan `remote_removal_confirmed_on_pair` di `code/opg-core/src/pairing.rs`, diekspor dengan `pub use` di `lib.rs`, hingga T116 hijau, lalu tambahkan field `remote_removal_confirmed` ke respons pairing di `code/desktop-dashboard/src-tauri/src/pairing.rs` yang hanya memanggil fungsi itu (field aditif, FR-009).
- [ ] T115 [US4] Di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` (baris 216 sampai 221, kini menghapus `remote_host` dan kunci tanpa syarat), hapus `remote_host` dan kunci hanya bila respons membawa konfigurasi baru atau `remote_removal_confirmed` = true, hingga T114 hijau (C1). Baca `remote_removal_confirmed` di `PairingClient`/`PairingProtocol` (R4-M4)
- [ ] T119 [US4] Buat dialog pairing ulang baru di `code/desktop-dashboard/src/remote-dialog.ts` dengan teks kontrak 5a ("Pasangkan ulang HP anak?", isi, tombol "Batal" dan "Pasangkan ulang"). Di modul yang sama tulis fungsi murni `onNewCodeClick`, `onPairAgainClick`, `applyPairAgainVisibility`, dan `onDialogChoice(choice, newCode)` (tanpa DOM; H2, R7-M2). Pemasangan tombol di `main.ts` dan `index.html` dikerjakan T181 (hingga T118 dan T180 hijau). Ikuti skill `impeccable` dan cocokkan dengan `DESIGN.md`, perbarui bila berubah (AGENTS.md, R7-L1). Dialog ini belum ada di `main.ts`. Tombol lama "Hapus jalur jarak jauh lama" tidak dipakai. Teks dialog EN/MS masuk `dom-i18n.ts` (R4-M4).
- [ ] T180 [US4] [FR-007] Tes merah `remote-pair-button.test.ts` di `code/desktop-dashboard/src/remote-pair-button.test.ts` (berkas baru): fungsi murni `applyPairAgainVisibility(button, answer)` di `remote-dialog.ts` (dari T119): selama jawaban `remote_dialog_status` belum diterima, tombol `hidden`; bila jawaban menyatakan tampil, tombol tampil; bila tidak, `hidden`. Tes memakai objek tombol tiruan tanpa DOM. Klik memanggil `onPairAgainClick` dari T119. Hijau setelah T119.
- [ ] T181 [US4] [FR-007] Buat tombol "Pasangkan ulang tanpa Tailscale" di `code/desktop-dashboard/src/main.ts` dekat `#new-code-btn`, dengan teks EN dan MS di `code/desktop-dashboard/src/dom-i18n.ts`. Tombol memakai `applyPairAgainVisibility` dan `onPairAgainClick` dari T119, serta jawaban `remote_dialog_status` dari T142. Tombol `hidden` sampai jawaban itu diterima, termasuk saat data dasbor masih dimuat (R7-M3). Pasang di `index.html` dekat `#new-code-btn`, `main.ts`, `preview.html`, dan balasan tiruan di `code/desktop-dashboard/src/dev/mock-invoke.ts` (R7-M4). Ikuti skill `impeccable`, cocokkan dengan `DESIGN.md`, dan perbarui `DESIGN.md` dalam PR yang sama (AGENTS.md). Gerbang: `npm run build` hijau.

### Pairing dan pendaftaran tailnet (A1, A2)

- [ ] T125 [US4] Tes JVM merah `SyncPathTest.pairingRegistersRemoteWithTimeout` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: bila pairing membawa konfigurasi remote, pendaftaran dicoba di latar belakang dengan batas 30 detik; pairing tidak menunggu; hasil dicatat `pairing.tailnet_daftar` (ok, timeout, failed, key_rejected) dengan cid permintaan pairing (16 hex, dibuat Android per permintaan, M2); kegagalan tidak menggagalkan pairing LAN (A1, A2)
- [ ] T126 [US4] Jalankan pendaftaran tailnet saat pairing di latar belakang dengan batas 30 detik di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` dan `sync/SyncClient.kt`, hingga T125 hijau. Node pendaftaran berhenti setelah pendaftaran selesai, atau ditutup bila melewati 30 detik (M1).

## Phase 6: User Story 3 - Memilih ulang saat jaringan berganti (P2)

**Goal**: Evaluasi ulang pada peristiwa jaringan dan sinkron berikutnya, tanpa timer polling. Sinkron yang terputus karena jaringan berganti selesai dengan `offline` (R8).

**Independent Test**: ganti jaringan saat sesi aktif, jalur dievaluasi ulang.

### Tes merah US3

- [ ] T035 [US3] Tes merah `networkEventMarksPathStale` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt` (FR-003). Dipindah dari `path.rs` karena peristiwa jaringan hidup di Android (M12)
- [ ] T036 [US3] **Tes penjaga** `no_polling_timer_is_started` di `code/opg-core/src/path.rs` (FR-003, Assumptions; tes statis di `path.rs`: tidak ada pemanggilan timer atau sleep; tes pembuktian, M12)
- [ ] T075 [US3] Tes merah `r8_interrupted_sync_returns_offline_network_changed` di `code/opg-core/src/path.rs`: `sync_interrupted` = true menghasilkan `kind` = `offline`, `reason` = `network_changed`, dan baris `jalur.pindah_jaringan` dengan result `interrupted` (contracts bagian 3, R8; A2).
- [ ] T038 [P] [US3] Tes merah `mid_sync_network_change_returns_interrupted` dan `last_log_line_is_final_per_sync` di `code/opg-net/tests/path_events.rs` (edge case FR-003; SC-003)
- [ ] T074 [P] [US3] Tes JVM merah `SyncPathTest.networkCallbacksMapToEvents` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: pemetaan callback ke peristiwa perubahan jaringan (B3)
- [ ] T098 [P] [US3] Tes JVM merah `NetworkDebounceTest.networkEventsCoalesceWithin1000ms` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/NetworkDebounceTest.kt`: peristiwa jaringan beruntun dalam 1000 ms memicu satu sinkron (H2). Debounce di Android, bukan di `opg-core`.

### Implementasi US3

- [ ] T039 [US3] Implementasikan penandaan jalur usang pada peristiwa di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T035 hijau (M12)
- [ ] T041 [US3] Tambahkan peristiwa perubahan jaringan dari Android (`onAvailable`, `onLost`, `onCapabilitiesChanged` bila transport berubah) di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T074 hijau (hanya peristiwa)
- [ ] T042 [US3] Implementasikan R8 di `code/opg-core/src/path.rs` hingga T075 dan T038 hijau, dan di Android: melaporkan `sync_interrupted` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`. Sinkron berikutnya mulai dari LAN (R1) setelah jeda debounce. Tes merah `SyncPathTest.interruptedSyncReportsSyncInterrupted` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt` (R8-L7) ditulis sebelum implementasi, termasuk penghentian sinkron yang sedang jalan.
- [ ] T110 [US3] Debounce 1000 ms peristiwa jaringan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T098 hijau (FR-003, H8)
- [ ] T043 [US3] Pastikan tidak ada timer di `code/opg-core/src/path.rs` hingga T036 hijau

**Checkpoint Phase 6**: T076 (`PathParityTest`) harus hijau setelah T023 sampai T025, T039, T042, dan T133b. Baru setelah itu T015 dinyatakan selesai.

## Phase 7: FR-011 dan QR (P1, pelengkap pairing)

**Goal**: IP dalam QR bukan satu-satunya tujuan. QR tidak berubah. Penemuan dasbor di Android.

### Tes merah FR-011

- [ ] T086 [P] [FR-011] Tes merah `lan_ip_without_active_interface_shows_clear_error` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: tanpa antarmuka LAN aktif, QR tidak memuat `127.0.0.1`; dasbor menampilkan pesan jelas bahwa jaringan tidak ada; Wi-Fi tanpa internet tetap diterima (M9)
- [ ] T087 [P] [FR-011] Tes merah `lan_ip_ignores_vpn_and_tailscale_interfaces` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: antarmuka VPN dan Tailscale (alamat 100.x) tidak dipilih sebagai alamat LAN
- [ ] T088 [P] [FR-011] Tes merah `lan_ip_picks_active_lan_with_multiple_interfaces` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: dengan lebih dari satu antarmuka, dipilih antarmuka LAN yang aktif, bukan yang mati
- [ ] T093 [P] [FR-006] Tes merah `status_list_shows_remote_not_carried_mark` di `code/desktop-dashboard/src/status-parts.test.ts` (tanda jalur tidak dibawa tampil di daftar status per perangkat). Dikerjakan setelah T063.

### Implementasi FR-011

- [ ] T089 [FR-011] Ganti `local_lan_ip` di `code/desktop-dashboard/src-tauri/src/pairing.rs` (dipakai `lib.rs:43` dan `lib.rs:153`) dengan pemilihan antarmuka LAN aktif yang tidak bergantung rute keluar ke 8.8.8.8 (M9; dependensi `if-addrs`, lihat plan), hingga T086 sampai T088 hijau

## Phase 8: User Story 5 - Penemuan dasbor tanpa mengetik alamat (P1)

**Goal**: Dasbor dikenali dari sidik sertifikat (pin), bukan IP dan bukan ID dari mDNS. Dasbor mengumumkan diri lewat mDNS selama server berjalan.

**Independent Test**: ubah IP dasbor; perangkat anak menemukannya lagi.

**Catatan**: identitas dijalankan di Android. `opg-net/src/mdns.rs` hanya dipakai dasbor untuk mengumumkan diri (T101).

### Tes merah US5

- [ ] T072 [P] [US5] **Tes penjaga** `SyncClientDiscoveryTest.discoveryFailureLeadsToTailscale` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientDiscoveryTest.kt`: penemuan gagal, lalu keputusan `choose_path` memakai Tailscale (US5 skenario 2; dipindah dari `path.rs`, M12)
- [ ] T082 [P] [US5] Tes merah `android_rejects_candidate_when_pin_mismatch` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientDiscoveryTest.kt`: kandidat dengan sidik tidak cocok ke `cert_pin` gagal saat handshake, tidak ada byte token yang terkirim (FR-004, FR-005)
- [ ] T083 [P] [US5] Tes merah `android_updates_stored_host_only_after_pin_match` dan `android_unpinned_device_skips_discovery` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientDiscoveryTest.kt`: host tersimpan diperbarui hanya setelah pin TLS cocok; ID dari mDNS tidak dipakai; perangkat tanpa `cert_pin` tidak mencari otomatis
- [ ] T146 [P] [US5] Tes JVM merah `SyncClientDiscoveryTest.discoveryRunsOncePerCycleWithin3000ms` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientDiscoveryTest.kt`: penemuan dijalankan sekali per siklus setelah percobaan pertama gagal, paling lama 3000 ms, tidak menambah waktu siklus, kandidat dipakai pada percobaan berikutnya bila ada, dan SOS tidak menunggunya (U5)
- [ ] T100 [P] [US5] Tes merah `dashboard_advertises_mdns_while_running` di `code/desktop-dashboard/src-tauri/src/lib.rs`: selama server dasbor berjalan, `mdns::advertise` dipanggil dengan `_opg._tcp` dan nama `pagari-` ditambah id acak (C2, FR-019)
- [ ] T143 [P] [US5] Tes merah `advertise_failure_is_logged_and_dashboard_keeps_running` di `code/desktop-dashboard/src-tauri/src/lib.rs`: kegagalan pengumuman dicatat sebagai galat terstruktur, dasbor tetap berjalan (FR-019, U6)
- [ ] T102 [P] [US5] Tes merah `status_request_accepts_path_fields` di `code/desktop-dashboard/src-tauri/src/sync.rs`: `StatusRequest` menerima `path_kind` dan `path_reason` opsional; status tanpa field tetap diterima (FR-009, FR-013, H2)
- [ ] T099 [US5] Tes merah `pin_mismatch_message_and_log_without_pin` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/PinMismatchMessageTest.kt`: unit produksi fungsi murni `pinMismatchLine(host, penemuanGagal, sinkronOk)` di `MainActivity.kt` (nama usulan, R8-L3); pesan "Sertifikat dasbor tidak cocok..." tampil di baris status HP untuk host tersimpan hanya bila penemuan juga gagal, hilang saat sinkron berhasil (M6), dan log `dasbor.pin_tidak_cocok` tidak memuat nilai pin (H1, FR-005)

### Implementasi US5

- [ ] T084 [US5] Penemuan mDNS di Android (`NsdManager` browse `_opg._tcp`, izin jaringan, dan multicast lock dengan izin `CHANGE_WIFI_MULTICAST_STATE` di `code/android-agent/app/src/main/AndroidManifest.xml`, R4-M4) di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`, hanya menghasilkan kandidat alamat, dijalankan sekali per siklus dengan batas 3000 ms, hingga T082, T083, dan T146 hijau. Keputusan jalur tetap di Rust.
- [ ] T085 [US5] Simpan host baru ke prefs `host` hanya setelah pin TLS lolos, lalu teruskan hasil sebagai `lan_reachable` ke `choose_path`, di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` dan `sync/SyncClient.kt`, hingga T083 hijau
- [ ] T144 [US5] Pesan "Sertifikat dasbor tidak cocok..." di baris status HP untuk host tersimpan (hanya bila penemuan juga gagal; hilang saat sinkron berhasil, M6) dan pencatatan `dasbor.pin_tidak_cocok` tanpa nilai pin di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` dan `SyncClient.kt`, serta teks di tiga `strings.xml` (`values`, `values-en`, `values-ms-rMY`), hingga T099 hijau (C1, FR-005)
- [ ] T101 [US5] Panggil `mdns::advertise` dengan nama `pagari-` ditambah id acak yang dibuat sekali saat pemasangan dasbor, saat server dasbor dimulai dan lepaskan saat berhenti, di `code/desktop-dashboard/src-tauri/src/lib.rs`. Kegagalan dicatat dan dasbor tetap berjalan, hingga T100 dan T143 hijau (C2, FR-019)
- [ ] T103 [US5] Tambahkan field opsional `path_kind` dan `path_reason` ke `StatusRequest` dan simpan ke status per perangkat di `code/desktop-dashboard/src-tauri/src/sync.rs`, hingga T102 hijau (H2).

## Phase 9: FR-015 dan FR-017 (kerahasiaan Tailscale, tsnet)

**Goal**: Log upload mati, nama node acak, tidak ada lokasi yang dikirim.

- [ ] T078 [FR-015] **Tes penjaga** `tsnet_logs_off_and_neutral_hostname` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: build dengan tag `ts_omit_logtail` (`buildfeatures.HasLogTail` = false), `TS_NO_LOGS_NO_SUPPORT` aktif, dan nama node netral (FR-015). Perintah uji wajib `go test -tags ts_omit_logtail ./...` (I5).
- [ ] T079 [FR-015] **Tes penjaga (regresi, sudah hijau di main, PR 167)** `TestStartDisablesLogUploadBeforeUp` di `code/remote/tsnetshim/tsnetshim_logs_test.go` (baris 34): `Start` mengatur `TS_NO_LOGS_NO_SUPPORT=true` sebelum `srv.Up`.
- [ ] T080 [FR-015] Tes merah `build_omits_logtail` di `code/remote/tsnetshim/buildtags_test.go`: skrip `code/scripts/build-tsnetshim-aar.sh` ada dan memakai tag `ts_omit_logtail`; isi skrip diperiksa tanpa menjalankan gomobile (FR-015, M12). Diimplementasikan di T167
- [ ] T081 [FR-015] Tes merah `tailnet_hostname_has_random_id` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/TailnetHostnameTest.kt` (menguji `remoteHostname(id)` yang `internal` di `SyncClient.kt`, R5-L2): nama node berbentuk `pagari-` ditambah id acak yang disimpan di HP; tidak memuat model perangkat atau data pribadi
- [ ] T096 [FR-017] Tes pembuktian (bukan merah, tidak ada implementasi) `tailscale_hostinfo_has_no_location` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: setelah `Start`, Hostinfo tidak punya `Location` (nil). Bukti ada di research.md.
- [ ] T097 [FR-015] Tes pembuktian (bukan merah) `android_hostinfo_device_model_empty` di `code/remote/tsnetshim/hostinfo_android_test.go` dengan `//go:build android`: `hostinfo.New().DeviceModel` bernilai kosong. Dijalankan di emulator prototipe `opg_proto_api36` (emulator-5680), bukan emulator AirDroid.
- [ ] T109 [FR-015] Bangun ulang dan commit AAR shim lewat `code/scripts/build-tsnetshim-aar.sh` (T167) sesudah semua perubahan Go (T106, T160, T173), hingga T080 hijau; sebelum bagian Kotlin (T106b, T160b, T173b). Perbarui perintah `gomobile bind` di `code/remote/tsnetshim/README.md` dengan tag yang sama (H8, M12). T109 dan T160b masuk satu commit/PR karena T109 mengubah tanda tangan `Start` (R7-L5).
- [ ] T164 [FR-015] Tes JVM merah `TailnetHostnameTest.existingNodeGetsNewNameOnNextStart` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/TailnetHostnameTest.kt`: node yang sudah terdaftar menerima nama baru pada start berikutnya, juga untuk node lama, bila shim menerima nama di setiap start (M11, L6; bukti T170)
- [ ] T113 [FR-015] Jadikan `remoteHostname(id)` `internal` dengan parameter id di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`; id acak node disimpan di HP, hingga T081 dan T164 hijau (H8, R5-L2). Ganti `pagari-<model>` dengan `pagari-` ditambah id acak netral.

## Phase 10: FR-016 dan gerbang Tailscale di HP

**Goal**: Tailscale nonaktif secara bawaan. Gerbang memakai data HP, bukan `remote.json` dasbor (H9, M4).

- [ ] T092 [P] [FR-016] Tes JVM penjaga `SyncPathTest.tailscaleOffWithoutRemoteConfig` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: tanpa konfigurasi remote di HP, shim tidak dimulai dan tidak ada kontak ke layanan koordinasi (M4).
- [ ] T123 [FR-016] Tes JVM merah `SyncPathTest.tailscaleGateUsesPhoneData` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: gerbang terbuka hanya bila `remote_host` ada dan (auth key ada atau penanda terdaftar tersimpan). Penanda ditulis hanya setelah pendaftaran berhasil. HP lama dengan `remote_host` dan state tanpa auth key ditandai terdaftar oleh migrasi satu kali (T174) (I3). Penanda dihapus saat konfigurasi remote dicabut atau pairing dilepas (H9).
- [ ] T095 [FR-016] Gerbang start shim Tailscale di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` memakai `remote_host` dan penanda terdaftar di HP, hingga T092 dan T123 hijau. Hapus penanda saat konfigurasi remote dicabut.

## Phase 11: Polish & verifikasi

- [ ] T051 [P] Jalankan `cargo clippy --all-targets -- -D warnings` untuk `code/opg-core`, `code/opg-net`, dan `code/desktop-dashboard/src-tauri` (konstitusi: gerbang Rust dan gerbang dashboard)
- [ ] T052 [P] Jalankan `cargo fmt --all -- --check` untuk `code/opg-core`, `code/opg-net`, dan `code/desktop-dashboard/src-tauri` (konstitusi: gerbang Rust)
- [ ] T053 Jalankan `cargo test` untuk `opg-net` (termasuk `tests/`), `opg-core`, dan `desktop-dashboard/src-tauri`, `npm test` di `code/desktop-dashboard` (termasuk T064, T093, T118, dan T180), dan `go test -tags ts_omit_logtail ./...` di `code/remote/tsnetshim` (termasuk T078 sampai T080 dan T105); `gofmt -l` dan `go vet` di sana; `npm run build` di `code/desktop-dashboard` (AGENTS.md)
- [ ] T054 Jalankan `./gradlew testDebugUnitTest` `./gradlew assembleDebug`, dan `./gradlew lint` (AGENTS.md) di `code/android-agent` (konstitusi: gerbang Android; R3-L7), dan `bash code/scripts/check-strings-parity.sh` (R6-H2), termasuk T076, T120, T137, T138, T146, T099, T166, dan T174
- [ ] T055 Perbarui `specs/036-jalur-koneksi-cerdas/checklists/requirements.md` sesuai hasil akhir. Centang hanya butir yang benar-benar terpenuhi (M6).

## Phase 12: Uji fisik perangkat Android fisik (SC-002 dan SC-005, terpisah, tidak bisa diganti loopback)

**Catatan**: tugas ini hanya bisa dijalankan setelah diagnosis TCP antar-perangkat selesai dan Rezza mengizinkan pengujian fisik.

- [ ] T056 Pasangkan perangkat Android fisik lewat Wi-Fi ke dasbor; ulangi sepuluh kali; catat `cid` tiap percobaan di `local/research` (SC-005)
- [ ] T057 Uji pindah jaringan di perangkat Android fisik dan pulihkan lewat Tailscale; izin Rezza wajib sebelum aplikasi dibuka dan ditutup berulang (SC-002, US3)
- [ ] T073 Diagnosis TCP antar-perangkat di jaringan perangkat Android fisik. Pemilik: Rezza. Hasil dicatat di `local/research` sebelum T056 dimulai (SC-005)

## Log `pairing.remote_hilang` (tanpa menunggu PR 170, R5-M2)

- [ ] T066 [P] [US4] Tes merah `remote_hilang_event_logged_on_confirm` di `code/desktop-dashboard/src-tauri/src/pairing.rs`: peristiwa `pairing.remote_hilang` dengan result `confirm_required` lalu `confirmed` tercatat dengan `cid` dari pembangkit T005 (R5-M2). Tanpa pembangkit sementara (A4). Juga menguji dasbor tidak memilih jalur (L4, dari T007).
- [ ] T112 [US4] Catat `pairing.remote_hilang` dengan `cid` di `code/desktop-dashboard/src-tauri/src/pairing.rs`, hingga T066 hijau (H8). Result `confirm_required` dicatat saat dialog diperlukan, `confirmed` saat pairing dengan flag (R8-L9).

## Phase 13: SOS jalur cepat (FR-018, keputusan Rezza 2027-01-02)

**Goal**: SOS langsung dikirim. Sambungan langsung dicoba sekali (3 detik), lalu Tailscale bila up. `urgent` true selama antrean SOS tidak kosong. Penanda `urgent` adalah satu field bool aditif di `PathInputs`.

**Prasyarat**: T001, T012, T023 sampai T025, dan T042 selesai (file `path.rs` dan logika R1 sampai R5 sudah ada). T133a dikecualikan dari prasyarat ini (ditulis sebelum T129, R3-M7). Tugas SOS lainnya dikerjakan setelah prasyarat itu, bukan sebelumnya.

### Tes merah SOS

- [ ] T129 [P] [FR-018] Tes merah `sos_urgent_picks_tailscale_after_first_lan_failure` di `code/opg-core/src/path.rs`: `urgent` = true, `attempts_done` = 1, `lan_reachable` = false, dan `tailnet_state` = `up` menghasilkan `tailscale` dengan `tailscale_selected` (contracts bagian 3, R3a).
- [ ] T130 [P] [FR-018] Tes merah `sos_urgent_reevaluates_each_attempt_when_tailnet_down` di `code/opg-core/src/path.rs`: `urgent` = true dengan `tailnet_state` = `not_ready` menghasilkan `retry_lan`; pada percobaan berikutnya dengan `tailnet_state` = `up`, keputusannya `tailscale`.
- [ ] T131 [P] [FR-018] Tes merah `non_sos_urgent_false_keeps_normal_rules` di `code/opg-core/src/path.rs`: dengan `urgent` = false, `attempts_done` = 1, dan `tailnet_state` = `up`, keputusannya tetap `retry_lan` (R3).
- [ ] T132 [P] [FR-018] Tes JVM merah `SyncPathTest.sosPressTriggersSyncNow` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: menekan SOS memicu sinkron segera, tidak menunggu siklus 30 detik, dan `urgent` = true hanya selama antrean SOS tidak kosong (peringatan lain tetap `false` bila antrean kosong).
- [ ] T149 [P] [FR-018] Tes JVM merah `SyncPathTest.sosInterruptsBackoffAndUrgentWhileQueue` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: SOS yang ditekan saat sinkron menunggu jeda menghentikan jeda dan keputusan berikutnya memakai `urgent`; bila sinkron sedang mengirim data, sinkron baru dimulai segera sesudahnya; SOS yang gagal tetap tersimpan dan `urgent` tetap true selama antrean belum kosong (U1, A1, FR-018).
- [ ] T147 [P] [FR-018] **Tes penjaga** `SyncPathTest.smsFallbackAfterFirstLanFailure` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: SMS cadangan SOS dikirim tepat sekali setelah percobaan LAN pertama gagal, dan tidak menunggu siklus penuh (U3). Hijau bila perilaku sekarang sudah benar; dijalankan untuk mengunci perilaku itu.

### Implementasi SOS

- [ ] T133a [FR-018] Tambah field `urgent` ke `PathInputs` di `code/opg-core/src/path.rs` tanpa aturan R3a, sebelum T129 sampai T131 ditulis (R3-M7). Regenerasi binding sesuai T014b.
- [ ] T133b [FR-018] Tambah aturan R3a di `code/opg-core/src/path.rs`, hingga T129 sampai T131 hijau (R3-M7).
- [ ] T134 [FR-018] Tekan SOS memicu sinkron segera, menghentikan jeda coba ulang yang sedang berjalan, dan meneruskan `urgent` = true selama antrean SOS tidak kosong di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` dan `SosSender.kt`, hingga T132 dan T149 hijau. SOS yang gagal terkirim tetap tersimpan dan dicoba lagi. Tes SOS setelah satu percobaan LAN gagal (SC-006, sebelumnya di T163) ikut di sini, karena penerusan `urgent` dikerjakan di tugas ini (R8-M3).

## Phase 14: Revisi ketiga (analisa resmi 7eb8fe9)

Tugas di bagian ini menutup H1, H3, M1, M4, M5, M10. Setiap tes merah ditulis sebelum implementasinya.

- [ ] T150 [US1] Tes JVM merah `SyncPathTest.writesEveryDecisionLogLine` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: setiap keputusan menghasilkan satu baris `log_line` yang ditulis Android ke log; baris terakhir per sinkron adalah hasil akhir, termasuk LAN berhasil setelah kegagalan (`choose_path` dipanggil sekali lagi, H1, SC-003)
- [ ] T151 [US1] Tulis `log_line` dari setiap keputusan di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T150 hijau. Rust hanya membentuk baris; Android yang menulisnya (H1)
- [ ] T152 [US1] Tes merah `cid_shared_by_one_sync` di `code/opg-core/src/path.rs`: `PathInputs.cid` yang diisi dipakai apa adanya untuk semua keputusan satu sinkron; bila kosong, Rust membangkitkan cid (H1; disetujui kartu 2027-01-02 04:57 UTC)
- [ ] T153 [US1] Tambahkan field opsional `cid` ke `PathInputs` di `code/opg-core/src/path.rs` dan ekspos di `code/opg-core/src/lib.rs` hingga T152 hijau; regenerasi binding lewat T014b
- [ ] T154 [US1] Android mengirim `cid` yang sama untuk satu sinkron di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` hingga T150 hijau (H1)
- [ ] T155 [US4] Tes merah `paired_device_remote_carried_defaults_unknown` di `code/opg-core/src/pairing.rs` (`mod tests`, setelah PR-0 045 masuk main; R7-1) untuk fungsi murni keputusan `remote_carried`, dan di `code/desktop-dashboard/src-tauri/src/pairing.rs` untuk penyimpanan field saja: data lama tanpa field `remote_carried` dibaca sebagai tidak diketahui (dialog tidak muncul, tidak ada yang dihapus); pairing baru menulis nilai sesuai respons (H3, FR-007). Pairing dua kali dengan `child_id` sama: kedua catatan tetap ada, dialog dan `remote_carried` hanya membaca catatan terbaru (posisi terakhir) per `child_id`, dan `child_id` kosong tidak pernah dianggap sama (R3-H3, R5-H1, R6-M3). Tanpa konfigurasi baru dan tanpa konfirmasi, nilai catatan terbaru diwarisi; pairing pertama tanpa konfigurasi menulis `false`; `None` hanya untuk data lama (R5-M1, R6-M3). Unpair menulis `false` pada catatan lain ber-`child_id` sama tanpa menghapusnya (R6-M3). Pairing `purpose=parent` tidak menulis `remote_carried` (R6-M4). Kasus BATAL tidak diuji di sini; dipindah ke uji gabungan setelah spec 045 masuk main (R6-M2). Uji simpan dan muat `remote_missing_reason` (R4-M2).
- [ ] T156 [US4] Tambahkan field opsional `remote_carried` (serde default, ditulis saat pairing) fungsi murni `remote_carried_on_pair` dan `remote_carried_on_unpair` di `code/opg-core/src/pairing.rs` hingga T155 hijau (R7-1; `remote_dialog_required` ada di T142, R7-H2), diekspor lewat `code/opg-core/src/lib.rs` (`pub use`, tanpa simbol UniFFI; R7-M4); lalu field opsional `remote_carried` (serde default) ke struct `PairedDevice` di `code/desktop-dashboard/src-tauri/src/pairing.rs` yang hanya menyimpan hasil fungsi itu; catatan migrasi di `data-model.md` (H3). `handle_pair` menambah catatan baru dan tidak menghapus catatan lama ber-`child_id` sama (R3-H3, R5-H1); `remote_missing_reason` ikut disimpan per perangkat (R4-M2)
- [ ] T157 [FR-018] Tes penjaga `sos_dedup_by_existing_id` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SosSenderTest.kt` dan `code/desktop-dashboard/src-tauri/src/sync.rs`: SOS yang dicoba ulang dengan `id` yang sama tidak tercatat dua kali. Id sudah ada di `SosSender.kt` (UUID, field `id`), jadi tidak ada field baru (M4, H5). Bagian `sync.rs` dikerjakan di Potongan 3a (R8-L3)
- [ ] T159 [US2] Tes Go merah `TestStartHonorsTimeoutParam` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: `Start` menerima batas waktu dari parameter (M1). Tes status dipindah ke JVM (T168).
- [ ] T160 [US2] (Go) Ganti batas 90 detik tetap di `Start` pada `code/remote/tsnetshim/tsnetshim.go` dengan parameter batas waktu, hingga T159 hijau (M1)
- [ ] T160b [US2] (Kotlin) Tutup node pendaftaran yang melewati batas di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RemoteNode.kt` setelah AAR dibangun ulang (T109), hingga tes Go T159 dan tes JVM T184 hijau (M1); pelepasan kunci bersama dipindah ke T136 bersama T168 (R5-L1). Pemanggil di `androidTest` (`RemoteNodeTest.kt`, `RemotePairingLiveTest.kt`) ikut diperbarui (R4-M4). Masuk satu commit/PR dengan T109 (R7-L5)
- [ ] T161 [US2] Tes JVM merah `SyncPathTest.policyEnforcementNotBlockedByNetworkCycle` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncPathTest.kt`: penegakan kebijakan tersimpan dan pemeriksaan izin tetap berjalan saat siklus jaringan menunggu; diuji dengan batas waktu (M5, FR-010)
- [ ] T162 [P] [US1] **Tes penjaga** `SyncLanLoopbackTest.lanSucceeds10Of10` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncLanLoopbackTest.kt`: `SyncClient` memakai `MockWebServer` dengan `okhttp-tls`, bukan `ServerSocket` polos (R3-H7) dan berhasil 10 dari 10 kali tanpa Tailscale; bukti SC-001 pada kode produk (M10)
- [ ] T163 [P] [US2] Tes JVM merah `SyncLanLoopbackTest.lanBlocked10Of10UsesTailnetWhenUp` di `SyncLanLoopbackTest.kt`: LAN ditolak (port tertutup), shim tiruan `up`, MockWebServer dengan okhttp-tls (R3-H7); 10 dari 10 sinkron memakai Tailscale setelah empat percobaan (SC-002) (M10). Kasus SOS (SC-006) diuji di T134 (R8-M3)

## Phase 15: Revisi keempat (analisa resmi b869c4d, 2027-01-02)

Tugas di bagian ini menutup H5, H6, H7, H8, M2, M3, M5, M6, M9, M11, dan A1 yang belum tertutup tugas lain. Setiap tes merah ditulis sebelum implementasinya.

- [ ] T166 Refaktor tanpa perubahan perilaku: pindahkan siklus sinkron di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` ke kelas murni dengan transport, jam, shim, antarmuka penyimpanan (`RemoteKeyStore`), folder state, antrean SOS (`SosSender`), pengirim SMS, penegakan kebijakan, dan penemuan mDNS yang disuntik, dan penampung log suntikan untuk T151 (R5-M4, R6-M5, R8-L3). Bila PR ini terlalu besar, pecah per antarmuka. Dikirim sebagai PR tersendiri sebelum tes Android (H7). Tes Android yang sudah ada tetap hijau. `RemoteNode` menerima antarmuka shim yang disuntik (R3-H7). MockWebServer dan okhttp-tls sudah ada di dependensi tes `code/android-agent/app/build.gradle.kts` (R4-L2), jadi tidak ditambah.
- [ ] T167 [FR-015] Buat skrip `code/scripts/build-tsnetshim-aar.sh` yang membangun AAR dengan tag `ts_omit_logtail`, hingga T080 hijau (M12).
- [ ] T168 [US2] Tes JVM merah `RemoteNodeStatusTest.statusDoesNotWaitForStart` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteNodeStatusTest.kt`: membaca status tidak menunggu start, dan kunci bersama tidak dipegang selama start (M1, U1). Dipindah dari tes Go (T159); dijaga bersama pelepasan kunci di T136 (R5-L1).
- [ ] T169 [FR-011] Tes merah `noLanMessageOnlyWithoutActiveInterface` di `code/desktop-dashboard/src/status-parts.test.ts`: pesan "Tidak ada jaringan lokal..." hanya muncul bila tidak ada antarmuka LAN aktif; Wi-Fi tanpa internet tidak memicu pesan (M9). Dikerjakan setelah T063.
- [ ] T170 [FR-015] Tes pembuktian Go `TestHostnameAppliedEveryStart` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: nama dari setiap `Start` dipakai, termasuk untuk node yang sudah ada. Hasilnya menentukan T164 (M11). Bila gagal, state node tidak dihapus: HP mencoba lagi pada start berikutnya dan mencatat kode alasan (R3-M11).
- [ ] T171 [FR-011] Tampilkan pesan "Tidak ada jaringan lokal..." di `code/desktop-dashboard/src/main.ts` hanya bila tidak ada antarmuka LAN aktif, hingga T169 hijau (M9). Sinyal ada-tidaknya antarmuka LAN aktif datang dari backend (`pairing.rs` lewat `lib.rs`); teks baru masuk `dom-i18n.ts` (EN/MS) (R4-M4).
- [ ] T172 [US2] Tes Go merah `TestStatusReportsNeedsLogin` di `code/remote/tsnetshim/tsnetshim_logs_test.go`: node terdaftar yang diminta login ulang dilaporkan sebagai status `needs_login`, berbeda dari `key_rejected` (M2, H6).
- [ ] T173 [US2] (Go) Implementasikan status `needs_login` di `code/remote/tsnetshim/tsnetshim.go` hingga T172 hijau. `tailnet_state` = `not_ready` selama status itu (M2, H6, R3-H6)
- [ ] T173b [US2] (Kotlin) Petakan `needs_login` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RemoteNode.kt` setelah AAR dibangun ulang (T109). Android menghapus state lama dan memakai kunci baru (M2). Selesai bila tes JVM `RemoteNodeNeedsLoginTest.needsLoginClearsStateAndUsesNewKey` dan `RemoteNodeErrorMappingTest.onlyReasonCodeLogged` hijau (R5-M5)
- [ ] T174 [FR-016] Tes JVM merah `RemoteMigrationTest.oneShotMigrationWritesMarker` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteMigrationTest.kt`: HP lama dengan `remote_host` dan state tanpa auth key ditandai terdaftar sekali saat versi baru pertama jalan; penanda menyimpan `remote_host` yang dipakai mendaftar; sesudah itu hanya penanda atau auth key yang dihitung (M5, M6).
- [ ] T175 [FR-016] Implementasikan migrasi satu kali dan penanda di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` dan `RemoteKeyStore` hingga T174 hijau (M5, M6).
- [ ] T176 [FR-013] Catat keputusan di `docs/decisions.md` dan tandai FR-005 spec 021 (`specs/021-tailscale-remote-access/spec.md`) digantikan spec 036, dan ganti 'Hysteresis dua kegagalan' di `specs/021-tailscale-remote-access/contracts/remote-node.md` (R4-M5), juga `docs/platform-notes.md` dan aturan 'dua kegagalan' atau 'mendesak' di `specs/021-tailscale-remote-access/spec.md`, `plan.md`, dan `research.md` (R6-L6).
- [ ] T177 [US2] Tes JVM merah `SyncStatusTest.tertahanTampilSejakGagalSampaiSinkron` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncStatusTest.kt`: baris 'Koneksi tertahan' (contracts 5a) tampil sejak percobaan LAN pertama gagal dan hilang saat sinkron berhasil. Unit produksi: fungsi murni `tertahanStatus(pathReason, syncOk)` di `SyncClient.kt`, dibaca `MainActivity.kt`. Ditulis sebelum T027 (R4-M8).
- [ ] T179 [FR-008] Jalankan `code/ios-agent/scripts/build-core.sh` di Mac untuk membangkitkan ulang binding Swift yang di-commit, sesudah ekspor UniFFI bertambah (T014b, T133a, T133b). Hanya binding; pekerjaan iOS lain tidak termasuk (R6-M7).
- [ ] T182 [US2] Tes JVM merah `RemoteNodeErrorMappingTest.onlyReasonCodeLogged` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteNodeErrorMappingTest.kt`: kode alasan saja yang dicatat dari shim suntikan (T166), tanpa teks galat mentah. Ditulis sebelum T106b dan T109 (R8-M4).
- [ ] T183 [US2] Tes JVM merah `RemoteNodeNeedsLoginTest.needsLoginClearsStateAndUsesNewKey` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteNodeNeedsLoginTest.kt` dengan shim suntikan (T166): status `needs_login` menghapus state lama dan memakai kunci baru. Ditulis sebelum T173b dan T109 (R8-M4).
- [ ] T184 [US2] Tes JVM merah `RemoteNodeStartLimitTest.startPassesLimitAndClosesAfterLimit` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteNodeStartLimitTest.kt` dengan shim suntikan (T166): `start` untuk node pendaftaran meneruskan batas waktu dari Android (30 detik, bukan 90 detik tetap di Go), dan node yang melewati batas ditutup dan dilaporkan sebagai galat `no_tailscale`. Ditulis sebelum T160 (Go) dan T160b (M1, R8 sisa).

## Urutan per potongan (tes merah dulu, lalu implementasi)

Setiap potongan hanya menyentuh modulnya sendiri. Dalam potongan, tes merah ditulis dan dilihat gagal sebelum implementasinya (M2, M11). Urutan di bawah adalah urutan eksekusi. ID yang dihapus tetap tidak dipakai: T037, T040, T044 sampai T050, T070, T090, T091, T094, T121, T122, T124, T135, T140, T145, T148, dan T158. ID T150 sampai T179 dipakai revisi ketiga sampai ketujuh; T106b, T160b, dan T173b dipakai revisi kelima; T133a, T133b, dan T177 dipakai revisi keenam; T178 dipakai lalu dihapus (R6-H2); T179 dipakai revisi ketujuh.

Potongan 1, Core (`opg-core`, `opg-net`): T001, T004, T002, T003, T006, T065, T067, T005, T008, T009, T016, T017, T018, T019, T127, T133a, T165, T077, T129, T130, T131, T075, T038, T058, T020, T010, T021, T012, T023, T024, T025, T128, T026, T013, T152, T153, T042 (bagian core), T133b, T014, T036, T043, T031, T034, T051 sampai T053 (bagian Rust). Build: `cargo test` dan `clippy` hijau.

Potongan 2, Android dan shim tsnet, paralel dengan potongan 3: T166 (refaktor dulu, sebelum T015, T151, T154, T162, dan T163), T014b, T179 (di Mac), T011, T076, T120, T168, T015, T136, T137, T071, T022, T162, T163, T177, T027, T161, T028, T059, T060 (bagian Android), T107, T138, T108, T139, T174, T175, T035, T039, T072, T074, T098, T041, T110, T042 (bagian Android), T082, T083, T146, T084, T085, T099, T144, T125, T126, T092, T123, T095, T078, T079, T080, T081, T096, T097, T170, T164, T113, T105, T106 (Go), T159, T184 (merah), T160 (Go), T172, T173 (Go), T167, T182, T183, T109 (AAR, sesudah semua perubahan Go), T160b, T106b, T173b (Kotlin), T184 merah dulu sebelum T160 (Go), T114, T115, T150, T151, T154, T157, T132, T149, T147, T134. Build: `./gradlew testDebugUnitTest` dan `assembleDebug` hijau, serta `go test -tags ts_omit_logtail ./...` di `code/remote/tsnetshim`.

Potongan 3a, Dashboard tanpa pairing (Tauri dan `main.ts`), paralel dengan potongan 2: T063, T064, T086, T087, T088, T089, T100, T143, T102, T101, T103, T060 (dasbor), T169, T171, T176, T157 (bagian sync.rs). Build: `cargo clippy` di `code/desktop-dashboard/src-tauri`, `npm test`, dan `npm run build` di `code/desktop-dashboard` hijau (R8-L8).

Potongan 3b, pairing dasbor, menunggu PR-0 spec 045 masuk main (R7-1): T030, T061, T062, T068, T029, T093, T033, T116, T155, T156, T032, T141, T142, T069, T117, T066, T112, T118, T180, T119, T181. Tes merah dulu: T029, T093, T116, T155, T141, T118, dan T180 dilihat gagal sebelum implementasinya. Build: `cargo test` di `code/opg-core`, `cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml`, `npm test` dan `npm run build` di `code/desktop-dashboard`, serta `cargo clippy` di `code/desktop-dashboard/src-tauri` hijau (R7-L2, R8-L8).

Potongan 4, Uji fisik: T073, T056, T057. Gerbang akhir: T051 sampai T055, sesudah potongan 2 dan 3.

**ID yang dihapus 2027-01-02**: T158 (H5, id SOS sudah ada), T037 dan T040 (jarak minimum, FR-014, R7), T044 dan T045 (QR dan `dashboard_id`, C3), T046 sampai T050 (identitas di `mdns.rs`, M3), T090 dan T091 (FR-014), T094 (QR lama, C3). ID T070, T121, T122, T124, T135, T140, T145, dan T148 tidak dipakai.

## Dependencies & Execution Order

- Setup (T001 sampai T003) lalu Foundational (T004 sampai T006, T065, T067) harus selesai dulu.
- US1 dan US2 (P1) setelah Foundational. US4 (P1) dan FR-011 paralel dengan keduanya.
- T015 dinyatakan selesai hanya setelah T011 hijau; T120 hijau lewat T136 (R8-L6). T076 hijau di checkpoint Phase 6.
- US5 (P1) setelah FR-011 (T089) selesai. US3 (P2) setelah US1 dan US2.
- Phase 13 (SOS) setelah T001, T012, T023 sampai T025, dan T042, kecuali T133a (R3-M7). T134 setelah T132 dan T149 hijau.
- Revisi ketiga: T152 sebelum T153; T150 sebelum T151 dan T154; T155 sebelum T156; T159 sebelum T160; T161 sebelum T028 (bagian penegakan kebijakan).
- Revisi kesebelas: analisa fe0a841 (R8-M1 sampai M6, R8-L1 sampai L9, sisa R7 dan R6). T012 pindah sebelum T023; T117 sesudah T069; SOS di T163 pindah ke T134; T182, T183, dan T184 baru sebelum T109 dan T160 (Go); T160b sebelum T106b; bagian `sync.rs` T157 ke 3a; gerbang 3a dan 3b dilengkapi. Kontrak bagian 4a (nilai shim) dan 6a (tanda tangan) ditambah. Nama berkas, field, dan API dipindah dari spec ke plan dan kontrak. Tidak ada simbol UniFFI baru.
- Revisi kesepuluh: analisa f8c83d2 (R7-H1, R7-H2, R7-M1 sampai M6, R7-L1 sampai L5, sisa R6-L7 dan R6-L9). Tugas dashboard pairing dipindah dari Potongan 3a ke 3b. `remote_dialog_required` pindah dari T156 ke T142 agar T141 merah lebih dulu. Syarat `remote_removal_confirmed` jadi fungsi murni di opg-core (T116, T117). Urutan tombol: T118 dan T180 merah, lalu T119 (modul), lalu T181 (tombol). T179 pindah ke Potongan 2. Tidak ada simbol UniFFI baru.
- Revisi kesembilan: tombol "Pasangkan ulang tanpa Tailscale" disetujui (kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW, 2027-01-02 10:42:39 UTC, pilihan A). T180 dan T181 baru. T069, T118, T119, T141, dan T142 tidak lagi ditahan untuk tombol.
- Revisi kedelapan: tugas pairing dasbor (Potongan 3b) menunggu PR-0 spec 045 masuk main; aturan pairing ada di `opg-core/src/pairing.rs` (keputusan koordinator 2027-01-02, R7-1). Tidak ada ekspor UniFFI baru.
- Revisi ketujuh: T179 sesudah T014b dan T133b; T069, T118, T119, T141, dan T142 ditahan (R6-H1) sampai tombol disetujui; T178 dihapus.
- Revisi keenam: T133a sebelum T129; T133b sesudah T042 (bagian core) dan T129 sampai T131 hijau; T162 dan T163 sebelum T027; T177 sebelum T027; T007, T066, dan T112 memakai T005 dan tidak menunggu PR 170; uji BATAL setelah 036 dan 045 ada di main (R5-M3).
- Revisi kelima: T166 sebelum T015, T151, T154, T162, dan T163; T106b, T160b, dan T173b sesudah T109; T176 tidak bergantung pada tugas lain. Revisi keempat: T166 sebelum T015, T151, T154, T162, dan T163; T169 sebelum T171; T172 sebelum T173; T174 sebelum T175; T170 sebelum T164; T080 merah sebelum T167; T167 sebelum T109; T109 sesudah T106, T160, dan T173 (bagian Go), dan sebelum T106b, T160b, dan T173b (bagian Kotlin).
- T104 selesai. T105 dan T106 menunggu gerbang analisa (dikerjakan setelah gerbang, sesuai catatan koordinator).
- Potongan 1, 2, 3a, dan 4 bisa dibangun tanpa 045 (termasuk T066 dan T112). Potongan 3b menunggu PR-0 045 (R7-M5). Yang digabung belakangan menggabungkan (merge) `main` ke branch-nya, tanpa rebase dan tanpa force push, lalu membangkitkan ulang bindings (R5-M3, R6-M1).
- Phase 12 setelah semua fase implementasi dan diagnosis TCP. SC-005 diblokir sampai diagnosis itu selesai.

## Notes

- Setiap tes ditulis dan dilihat gagal dulu sebelum implementasi, kecuali tes penjaga dan tes pembuktian yang ditandai.
- Berkas `code/opg-core/src/path.rs` dipakai banyak tugas; kerjakan berurutan.
- Sasaran sinkron adalah `SyncClient.kt` (Android), bukan `sync.rs`. `sync.rs` hanya menerima field status baru (T102 sampai T103).
- Tidak ada tugas untuk layar baru. Dialog konfirmasi T119 adalah satu dialog baru, sesuai keputusan FR-007.
- Empat tampilan baru (FR-005, FR-006, FR-007, FR-013) semuanya berada di layar yang sudah ada.
- Referensi `000-peta-layar.md` belum ada di repo.
