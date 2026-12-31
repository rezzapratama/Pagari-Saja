# Tasks: Pembatalan pairing dari perangkat anak

**Input**: plan.md, spec.md, research.md, data-model.md, contracts/cancel-pair.md, quickstart.md
**Catatan**: cabang dimulai dari `origin/main` `6ddc0fe`. Tidak ada kode lama. Setiap tugas implementasi didahului tes merah, dibuktikan gagal (karena asersi, atau karena kompilasi bila metodenya belum ada), dan dicatat di `.specify/bugs/` (lokal). Tes regresi ditandai khusus.

## Phase 1: Setup (baseline)

- [ ] T001 Jalankan `cargo test --lib` di `code/desktop-dashboard/src-tauri/` dan `cargo test` di `code/opg-core/` (ANL-06), lalu catat jumlah lulus sebagai baseline
- [ ] T002 [P] Siapkan JDK 17 untuk Gradle: pakai JBR Android Studio bila ada, bila tidak pasang `openjdk@17`. Catat lokasinya di `.specify/bugs/` (lokal)
- [ ] T003 [P] Catat baseline `./gradlew testDebugUnitTest` di `code/android-agent/`. Bila lokal tidak bisa, CI pada PR menjadi bukti

---

## Phase 3: User Story 1 - Batalkan pairing yang salah (Priority: P1) 🎯 MVP

**Goal**: dashboard orang tua menghapus pairing baru yang dibatalkan perangkat anak, dan menolak pembatalan yang tidak sah.
**Independent Test**: pasangkan perangkat anak, tekan BATAL, perangkat hilang dari daftar. Pembatalan untuk pairing yang sudah berjalan ditolak.

### Regresi penjaga (ditulis dan lulus sebelum perubahan)

- [ ] T004 [US1] [SC-003] Tes regresi `status_from_a_device_without_cancel_still_gets_200` di `code/desktop-dashboard/src-tauri/src/sync.rs` (`mod tests`): `/status` dengan token pairing yang valid tetap menjawab 200 dan tidak berubah. Lulus sebelum T008 dan sesudahnya

### Migrasi dan penanda status (FR-007, FR-003)

- [ ] T005 [US1] [FR-007] Tes merah naik-versi di `pairing.rs` (`mod tests`): (a) berkas versi lama tanpa `status_seen` dibuka kode baru dengan `status_seen == false`; (b) disimpan ulang, lalu dibuka lagi dan semua field lama tetap lengkap; (c) arah rollback: berkas yang ditulis versi baru (memuat `status_seen`) dibaca struct lama (fixture tanpa field itu) tanpa galat, karena field tak dikenal diabaikan dan tidak ada `deny_unknown_fields`. Merah karena field belum ada (koordinator 2026-12-31, nomor 3).
- [ ] T006 [US1] [FR-003] Tes merah `a_device_that_sent_a_status_stays_cancel_proof_after_restart` di `pairing.rs`: setelah `status_seen_transition` dan simpan, muat ulang berkas dan pembatalan ditolak. Merah karena belum ada
- [ ] T007 [SC-005] [US1] [FR-003] Tes merah `handle_status_saves_the_marker_before_it_changes_memory` di `code/desktop-dashboard/src-tauri/src/sync.rs` (`mod tests`): dengan simpan gagal, jawaban 500 `status_not_saved`, `status_seen` tetap `false`, `statuses` tidak bertambah, dan `weekly_usage`, lokasi, komunikasi, SOS, keyword alert, kunjungan domain, zona, serta audit tidak berubah. Merah karena alur belum ada. Uji simpan gagal memakai direktori di tempat berkas data (A2)

### Implementasi penanda

- [ ] T008 [SC-005] [US1] [FR-003] [FR-007] Implementasi: `status_seen` dengan `#[serde(default)]` di `PairedDevice` (`pairing.rs`), dan perbarui dua literal konstruksi `PairedDevice { ... }` di `src-tauri/src` (`pairing.rs:690` dan `1076`, R9-08), fungsi murni `status_seen_transition` di `code/opg-core/src/cancel_pair.rs`, dan alur di `handle_status` (`sync.rs`): cek token, simpan salinan dengan penanda, baru ubah memori, lalu mutasi state lain. Lalu T004, T005, T006, T007 hijau

### Pembatalan (FR-001, FR-002, FR-004)

Semua tes di bagian ini memakai `cancel_transition` yang mengembalikan daftar langkah berurutan. Adaptor menulis tepat satu baris log per permintaan dari hasil langkah, sehingga jumlah baris log tepat satu (SC-004).

- [ ] T009 [SC-002] [US1] [FR-002] Tes merah `cancel_refuses_a_pairing_that_already_has_status` di `pairing.rs`: pairing dengan `status_seen` atau token di `statuses` ditolak 409 `too_old`, daftar utuh. Merah karena pemeriksaan belum ada
- [ ] T009a [US1] [FR-003] Tes merah `cancel_and_status_race_keeps_the_status_marker` di `pairing.rs` dan `sync.rs`: pembatalan dan `/status` pertama yang berjalan bersamaan tidak menghasilkan pairing terhapus yang tetap menerima status (H-02). Urutan kunci sync lalu pairing
- [ ] T010 [SC-002] [US1] [FR-002] Tes merah `cancel_window_accepts_600_seconds_and_refuses_601` di `pairing.rs`. Merah karena fungsi belum ada
- [ ] T011 [SC-002] [US1] [FR-002] Tes merah `cancel_refuses_missing_or_wrong_code_and_empty_code` di `pairing.rs`: body tanpa `code`, `code` salah, dan `code` kosong menjawab 401 `unauthorized`, daftar utuh, dan urutan cek mengikuti contracts (401 sebelum 409). Body JSON rusak dan body yang bukan UTF-8 juga 401 `unauthorized` dengan tanda pengenal dan tepat satu baris log tanpa isi body (H-F, C-02). Pembaca body khusus pembatalan, bukan `read_body` yang menjawab 400 (MED-3). Assert memakai baris log yang dikembalikan, bukan `eprintln!` (MED-5)
- [ ] T012 [US1] [FR-002] Tes merah `cancel_restores_devices_when_save_fails` di `pairing.rs`: simpan gagal menjawab 500 `cancel_not_saved` dan daftar di memori sama seperti sebelum permintaan
- [ ] T012a [US1] [FR-010] Tes merah `a_failed_save_writes_exactly_one_log_line` di `pairing.rs`: saat simpan gagal, tepat satu baris log tercatat dan tidak ada baris cetak kedua dari fungsi simpan (H-B). Merah karena varian `save_json_quiet` belum ada
- [ ] T012b [US1] [FR-010] Implementasi `save_json_quiet` (`pub(crate)`, tanpa `eprintln!`, mengembalikan galat) di `code/desktop-dashboard/src-tauri/src/persist.rs`, dipakai jalur pembatalan dan jalur status. Lalu T012a hijau (C-01)
- [ ] T013 [US1] [FR-004] Tes merah `a_successful_cancel_writes_two_audit_entries_without_secrets` di `pairing.rs`: `record_audit` ditulis dua kali (`cancel.requested` sebelum komit, `cancel.ok` sesudah komit), dan baris log tidak memuat token atau code (ANL-01)
- [ ] T013b [US1] [FR-004] Tes merah `orphan_device_rules_are_removed_on_load` di `sync.rs`: saat dashboard orang tua dimuat, aturan per perangkat yang tokennya tidak ada di daftar pairing dihapus (FR-004, H8-01). Tambahkan tes merah `orphan_rules_kept_when_pairing_file_unreadable` (R9-01). Fungsi `remove_device_rules` di `sync.rs`, dipanggil dari `setup` di `lib.rs` setelah kedua state dimuat (R9-13). Lalu implementasi
- [ ] T013c [US1] [FR-004] Tes merah `cancel_refuses_pairing_with_parent_grant_with_409` di `pairing.rs`: pairing yang punya ParentGrant ditolak 409 tanpa mengubah pairing, grant, atau aturan. Pesan 409 berbahasa Indonesia menyebut pelepasan lewat aplikasi orang tua yang memegangnya (HI-01, opsi A koordinator).
- [ ] T013d [US1] [FR-004] Tes merah `failed_pairing_save_leaves_state_intact` di `pairing.rs`: bila simpan daftar pairing (komit) gagal, daftar pairing, aturan, dan audit `cancel.ok` tidak berubah, dan jawaban 500 `cancel_not_saved` (keputusan koordinator 2026-12-31). `cancel.ok` tidak tercatat saat komit gagal (keputusan koordinator 2026-12-31, F-09).
- [ ] T013e [US1] [FR-004] Tes merah `failed_requested_audit_answers_500_before_commit` di `pairing.rs`: bila audit `cancel.requested` gagal, pairing tidak berubah dan jawaban 500. Tes `failed_ok_audit_after_commit_still_succeeds`: bila audit `cancel.ok` gagal, pembatalan tetap sah dan galat masuk log dengan Correlation ID. Tidak ada tes rollback karena rollback dihapus (HI-03, keputusan koordinator). Jalur `record_audit` yang mengembalikan `Result` untuk pembatalan (F-03).
- [ ] T013f [US1] [FR-004] Tes merah `failed_rule_removal_after_commit_is_inert` di `sync.rs`: bila penghapusan aturan gagal setelah komit, jawaban tetap sukses, aturan yatim tidak dipakai untuk token itu, dan dibersihkan saat dashboard orang tua dimuat (HI-02).
- [ ] T013g [US1] [FR-005] Tes merah `phone_without_cert_pin_sends_no_cancel` dan `phone_without_release_code_sends_request_and_gets_401` di `CancelPairingTest.kt`: tanpa `certPin` tidak ada permintaan jaringan; tanpa `releaseCode` permintaan tetap dikirim dan jawaban 401 dicatat di `LastErrorStore`, `LastErrorStore` terisi, dan pesan AMB-1 (AM-07, ANL-10).
- [ ] T013h [US1] [FR-002] Tes merah `cancel_failures_use_separate_counter` di `pairing.rs`: 401 pembatalan memakai penghitung terpisah dari `/pair`, sehingga percobaan pembatalan yang salah tidak bisa mengunci pairing baru (koordinator 2026-12-31, nomor 4; AM-06 direvisi). Ambang 5 kegagalan per sumber, kunci 60 detik, dan reset setelah kunci berakhir (F-04).
- [ ] T013i [US1] [FR-010] Tes merah `status_save_failure_logs_once_and_sets_last_error` di `pairing.rs` atau `sync.rs`: gagal menyimpan penanda menghasilkan tepat satu baris log dan `last_error` = `status_not_saved` (ME-02).
- [ ] T013j [US1] [FR-002] Tes merah `backwards_clock_treated_as_zero_age` di `pairing.rs`: `now` lebih kecil dari `paired_at` tidak panik dan tidak membuat umur negatif (ME-01).
- [ ] T013k [US1] [FR-004] Tes merah `unreadable_pairing_file_skips_orphan_cleanup` di `sync.rs`: file hilang, kosong, atau rusak melewati pembersihan aturan (AM-01, R9-01).
- [ ] T013l [US1] [FR-004] Tes merah `repaired_phone_gets_no_old_rules` di `sync.rs`: setelah pembatalan lalu pairing ulang perangkat anak yang sama (token baru), aturan lama untuk token lama tidak berlaku pada token baru. Pembersihan saat dimuat tetap berjalan (K-1).
- [ ] T013a [US1] [FR-004] Tes merah di `pairing.rs` dan `sync.rs` (C-2, keputusan koordinator 2026-12-31): (a) `cancel_removes_device_rules_after_pairing_save`: pembatalan yang berhasil menghapus aturan per perangkat untuk token itu setelah pairing tersimpan; (b) `failed_rule_removal_keeps_cancel_and_logs_without_token`: bila penghapusan aturan gagal, pembatalan tetap berhasil dan tepat satu baris log tanpa token; (c) `orphan_rules_never_apply_to_cancelled_token`: aturan yatim tidak berlaku untuk token yang sudah dibatalkan; log perangkat tidak dihapus. Lalu implementasi di `pairing.rs` dan `sync.rs`
- [ ] T014 [US1] [FR-001] Tes merah `the_route_reads_cancel_from_a_json_body_and_only_for_post` di `pairing.rs`: POST `/cancel-pair` dengan body JSON membatalkan, GET tidak, dan token di query string tidak diterima. GET menjawab 404 tanpa tanda pengenal dan tanpa baris log (A-01)
- [ ] T015 [SC-002] [US1] [FR-002] Tes merah `a_second_cancel_is_unauthorized_and_changes_nothing` di `pairing.rs`: pembatalan kedua menjawab 401 dan daftar tidak berubah. Setelah pembatalan berhasil, token itu tidak valid lagi: `/status` dan `/rules` dengan token tersebut dijawab 401 (M-02)
- [ ] T016 [US1] [FR-004] Tes merah `cancel_leaves_other_devices_alone` di `pairing.rs`: dua perangkat, satu dibatalkan, perangkat lain identik
- [ ] T016a [US1] [FR-001] Tes merah di `code/opg-core/src/cancel_pair.rs` (`mod tests`): fungsi murni `cancel_transition` memetakan jendela 600 detik, release code salah (401), status diterima (409), izin orang tua (409), dan jam mundur (umur nol) tanpa I/O. Merah karena modul belum ada (opsi B, Rezza 2026-12-31).
- [ ] T016b [US1] [FR-003] Tes merah `status_seen_transition_marks_only_the_given_token` di `code/opg-core/src/cancel_pair.rs` (`mod tests`): fungsi murni menandai `status_seen` hanya untuk token yang cocok, mengembalikan `None` untuk token yang tidak dikenal, dan tidak mengubah perangkat lain. Merah karena fungsi belum ada (kompilasi).
- [ ] T017 [SC-001] [SC-004] [US1] [FR-001] Implementasi `cancel_transition` dan `CancelError` (`thiserror`, sudah ada di `opg-core`) di `code/opg-core/src/cancel_pair.rs`. Hijau juga: T013c, T013d, T013e, T013f, T013g, T013h, T013i, T013j, T013k (ANL-07). Lalu route `/cancel-pair` di `pairing.rs` sebagai adaptor saja: baca body JSON, panggil `cancel_transition`, simpan, tulis audit, dan jawab, dengan galat dipetakan ke HTTP di adaptor. Tanpa dependensi baru di `code/desktop-dashboard/src-tauri/Cargo.toml`. Kembalikan daftar langkah berurutan (Prinsip IX, M-4). Lalu T009, T009a, T010, T011, T012, T012a, T012b, T013, T013b, T013c, T013d, T013e, T013f, T013g, T013h, T013i, T013j, T013k, T013l, T013a, T014, T015, T016 hijau, termasuk T009a, T013a, dan T028a yang tidak punya langkah hijau terpisah (M-06, M-2) Ubah `record_audit` di `sync.rs` (baris 2178) menjadi mengembalikan `Result` untuk jalur pembatalan, tanpa `let _ =` (F-03).

### Correlation ID dan log (FR-008, FR-010)

- [ ] T018 [SC-004] [US1] [FR-008] Tes merah `every_cancel_answer_carries_a_correlation_id` di `pairing.rs` (ID juga memenuhi `^[0-9a-f]{16}$`, R9-07): header `X-Correlation-Id` pada setiap jawaban sama dengan ID di baris log
- [ ] T019 [SC-004] [US1] [FR-010] Tes merah `cancel_log_line_never_contains_the_token_or_the_code` di `pairing.rs`: fungsi `cancel_log_line(cid, peristiwa, kode)` tidak memuat token atau code. Tambahkan: body JSON yang rusak tidak membuat isi body masuk log
- [ ] T020 [US1] [FR-008] [FR-010] Implementasi Correlation ID dan `cancel_log_line`. Lalu T018 dan T019 hijau

### Perangkat anak Android (FR-005, FR-009)

- [ ] T021 [US1] [FR-005] Tes merah `cancelPostsTokenAndCodeAsJsonBody` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/CancelPairingTest.kt`. Merah karena `cancel` belum ada (kompilasi)
- [ ] T022 [US1] [FR-005] Implementasi `PairingClient.cancel(host, port, token, releaseCode, certPin)` dan `doCancel` (pin dari `PairingResult.certPin`, H-1; pola `pair`: Thread, lalu callback di main thread, M-6) di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/PairingClient.kt`: body JSON, `TlsPinning.applyPinned`. Lalu T021 hijau
- [ ] T023 [US1] [FR-009] Tes merah `cancelFailureIsRecordedInLastErrorStore` di `CancelPairingTest.kt`: pin tidak cocok (`"00".repeat(32)`) membuat `doCancel` mengembalikan `false`, dan `LastErrorStore.read()` tidak null. Tambahkan respons non-2xx (404 dari dashboard orang tua lama, 401, 500) yang juga mencatat `cancel_failed` (H-F). Merah karena asersi (catch belum mencatat) Tambahkan asersi jumlah `Log.w` tepat satu kali (F-08).
- [ ] T024 [US1] [FR-009] Perbaiki `doCancel`: catch mencatat `cancel_failed` ke `LastErrorStore.record` dan tetap mengembalikan `false`. Lalu T023 hijau
- [ ] T025 [US1] [FR-005] Tes merah `shouldSendCancelOnlyForNegativeButton` di `CancelPairingTest.kt` untuk fungsi murni `shouldSendCancel(choice: ConsentChoice): Boolean`: `true` hanya bila `choice` adalah `NEGATIVE_BUTTON` (H-03, H-04). Merah karena fungsi belum ada (kompilasi)
- [ ] T025b [US1] [FR-005] Tes merah `consent_callback_maps_negative_button_only` di `CancelPairingTest.kt`: callback dialog membawa `ConsentChoice.NEGATIVE_BUTTON` atau `ConsentChoice.DISMISSED` (enum kecil di sisi UI, menggantikan dua boolean). Merah karena enum belum ada (H-03, H-04)
- [ ] T025c [US1] [FR-005] Tes merah `cancel_failure_shows_indonesian_not_done_message` di `CancelPairingTest.kt`: saat `doCancel` mengembalikan `false`, teks yang tampil adalah pesan Indonesia bahwa pembatalan belum berhasil dan pairing perlu dihapus dari dashboard orang tua. Teks "Pairing dibatalkan" tidak tampil (AMB-1). Tampilan Android tetap, hanya teks yang berubah
- [ ] T026 [US1] [FR-005] Implementasi `shouldSendCancel` di `PairingClient.kt`, lalu panggil dari `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` saat BATAL. Lalu T025 hijau. Kabel `MainActivity` menerima `ConsentChoice` dari callback (T025b). Wiring itu diverifikasi manual di quickstart bagian 3 (H-A). Panggilan `cancel` hanya dari tombol negatif BATAL, tidak dari jalur dialog yang ditutup paksa (H-04)

### Perangkat anak saat `/status` gagal (FR-006)

- [ ] T026a [US1] [FR-005] Tes merah lalu implementasi `ConsentChoice` (`NEGATIVE_BUTTON`, `DISMISSED`) dan `askParentConsent` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` (sekitar baris 448 sampai 460): tombol negatif memberi `NEGATIVE_BUTTON`, jalur `isFinishing` memberi `DISMISSED`, dan `onChoice(false)` diganti (H-4). `DISMISSED` menampilkan pesan K-4 (lihat T026b), bukan "Pairing dibatalkan." (R9-12)
- [ ] T026b [US1] [FR-005] Tes merah lalu implementasi string galat Indonesia di `code/android-agent/app/src/main/res/values/strings.xml`: pesan gagal baru untuk pembatalan, `pair_cancelled` tetap untuk sukses. Juga di `values-en/strings.xml` dan `values-ms-rMY/strings.xml` (M-4) dengan terjemahan, bukan teks Indonesia: en: "Cancellation did not succeed. Pairing is still active. Try again, or remove the pairing from the parent app that holds it."; ms: "Pembatalan belum berjaya. Pemasangan masih aktif. Cuba lagi, atau lepaskan pemasangan melalui aplikasi ibu bapa yang memegangnya." Untuk K-4 di tiga berkas: en "Pairing is still active. Remove it from the parent app if you do not want it."; ms "Pemasangan masih aktif. Lepaskan melalui aplikasi ibu bapa jika tidak diingini." Pesan persis: "Pembatalan belum berhasil. Pairing masih aktif. Coba lagi, atau lepas pairing lewat aplikasi orang tua yang memegangnya." (H-4, AMB-1, A-3) Juga string netral K-4 untuk `DISMISSED`: "Pairing masih aktif. Lepas lewat aplikasi orang tua bila tidak diinginkan." (F-02)
- [ ] T027 [US1] [FR-006] Verifikasi `pushStatus` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`: non-2xx dilempar dan dicoba ulang di tick berikutnya. Hasilnya dicatat di `.specify/bugs/` (lokal). Bila tidak sesuai, tulis tes merah dulu, lalu perbaiki
- [ ] T027a [US1] [FR-010] Tes merah pemetaan teks per kode (401, 409, 500) di panel pairing dashboard orang tua, pola tes frontend yang ada (M-3). Pesan Indonesia di panel pairing dashboard orang tua untuk kegagalan pembatalan, sesuai D-02 (opsi 2): 409 dan 500 `cancel_not_saved` menampilkan pesan spesifik, 401 menampilkan pesan umum tanpa alasan (AMB-2). Berkas sasaran: `code/desktop-dashboard/src/main.ts` dan `code/desktop-dashboard/src/dom-i18n.ts` (panel pairing), serta `DESIGN.md` di root. Kerjakan dengan skill impeccable, cocokkan dengan DESIGN.md, dan perbarui DESIGN.md di PR yang sama (HIGH-1, AGENTS.md) Teks 409 `parent_grant`: "Pairing ini punya izin orang tua. Lepas lewat aplikasi orang tua yang memegangnya." Pemetaan per kode, bukan per status HTTP (F-09).

### Kompatibilitas pairing lama (FR-007, SC-003)

- [ ] T028 [US1] [FR-002] Tes merah `old_device_without_release_code_gets_401_and_stays` di `pairing.rs`: pairing lama tanpa release code ditolak 401 dan tetap ada. Merah karena `cancel_transition` belum ada
- [ ] T028a [US1] [FR-003] [FR-006] Tes merah `failed_status_then_retry_then_cancel_is_refused` di `sync.rs` dan `pairing.rs`: `/status` pertama gagal disimpan (500), `/status` berikutnya tersimpan (200), lalu pembatalan ditolak 409 `too_old`. Merah karena alur penanda belum ada. Skenario ini menjadi acceptance scenario 6 di spec
- [ ] T028b [US1] [SC-003] Tes regresi `pair_response_wire_format_matches_agent_parser` (sudah ada di `pairing.rs`) dijalankan eksplisit sebagai bukti perangkat anak lama bisa dipasangkan (M-05). Lulus sebelum dan sesudah perubahan

- [ ] T028c [US1] [FR-007] Tes merah `status_reply_carries_status_protocol_version` di `sync.rs`: jawaban sukses `/status` memuat `"status_protocol": 2`; jawaban dengan galat tidak memuatnya (Prinsip X, keputusan Rezza 2026-12-31)
- [ ] T028d [US1] [FR-007] Implementasi field `status_protocol` di jawaban sukses `handle_status` dalam `sync.rs`. Lalu T028c hijau. Perangkat anak tidak diubah kecuali T027 menemukan galat; bila diubah, perbaikannya masuk PR-1 dan catatan ini direvisi (F-23). Rollback: hapus field
- [ ] T027b [US1] [FR-006] Tes merah `status_non2xx_is_retried_next_tick_without_losing_state` di tes unit sinkron Android (sasaran: `sync/SyncClient.kt`): jawaban non-2xx dari `/status` dicatat sebagai galat, sinkronisasi tidak ditandai berhasil, dan dicoba lagi pada tick berikutnya tanpa kehilangan state lokal (K-2, bukti `SyncClient.kt` baris 179 dan 366).

## Final Phase: Polish & Verifikasi

- [ ] T029 [SC-001] [SC-002] Jalankan quickstart bagian 3 (termasuk uji simpan gagal). Hasilnya bukti manual, bukan gate CI (M-07) dan catat hasilnya di `.specify/bugs/` (lokal)
- [ ] T030 Jalankan `cargo test --lib`, `cargo clippy --all-targets -- -D warnings`, dan `cargo fmt --all -- --check` di `code/desktop-dashboard/src-tauri/`, serta `cargo test`, `cargo clippy --all-targets -- -D warnings`, dan `cargo fmt --all -- --check` di `code/opg-core/` (ANL-06), dan `npm test` di `code/desktop-dashboard/` (M8-02). Bandingkan dengan baseline T001
- [ ] T031 Jalankan `./gradlew testDebugUnitTest assembleDebug` di `code/android-agent/` (konstitusi mewajibkan assembleDebug juga). Jalur wajib: CI pada PR hijau. Jalur tambahan: JBR lokal bila tersedia (T002)
- [ ] T032 Periksa `git diff --stat` dan pastikan tidak ada berkas di luar daftar Source Code di plan.md
- [ ] T033 [US1] [FR-005] Tes merah `cancel_request_times_out_after_5000_ms` di `CancelPairingTest.kt`: `doCancel` memakai batas 5000 ms; bila tidak dijawab, galat masuk `LastErrorStore` tanpa token (F-16).
- [ ] T034 [US1] [FR-002] Tes merah `cancel_body_over_limit_is_refused` di `pairing.rs`: body di atas batas `MAX_BODY` dijawab sesuai kontrak dan daftar pairing tidak berubah (F-16).
- [ ] T035 [US1] [FR-006] Tes merah `sos_sms_sent_once_across_repeated_status_failures` di `SosSenderTest.kt`: `sendSmsFallback` untuk satu SOS tertunda hanya menghasilkan satu `sendTextMessage` walau `/status` berulang menjawab 500 (Prinsip III, F-05).
- [ ] T036 [US1] [FR-002] Tes merah `re_pairing_keeps_old_entry_and_cancel_targets_only_new` di `pairing.rs`: pairing ulang menambah entri baru tanpa menghapus entri lama, dan pembatalan entri baru tidak mengubah entri lama (`handle_pair`, keputusan koordinator 2026-12-31).
- [ ] T037 [US1] [FR-005] Tes merah `consent_token_saved_only_after_positive_choice` di `CancelPairingTest.kt`: token baru disimpan ke preferensi hanya setelah dialog disetujui, sehingga pembatalan pairing pertama tidak pernah membawa token yang belum tersimpan (`MainActivity.kt` baris 203 sampai 215; `SyncClient.kt` baris 142).

---

## Dependencies

- Setup (Phase 1) sebelum semua. T002 sebelum T022 dan T031.
- T004 (regresi) sebelum T008. T005, T006, T007, T016b sebelum T008.
- T009, T009a, T010, T011, T012, T012a, T012b, T013, T013b, T013c, T013d, T013e, T013f, T013g, T013h, T013i, T013j, T013k, T013l, T013a, T014, T015, T016 dan T028 sebelum T017 (T028 ditulis merah sebelum implementasinya). T028a ada di PR-2 dan dijalankan setelah T017 (butuh rute 409 `too_old`), bukan sebelum T008. T017 sebelum T020 dan T028 hijau.
- T018, T019 sebelum T020. T021 sebelum T022. T023 sebelum T024. T025 sebelum T026.
- T027 sebelum finalisasi Android.
- T012b sebelum T008 dan T017 (T012a hijau setelah T012b). T026a sebelum T026b dan T026. T027a setelah T017.
- T009a deterministik: thread status menahan kunci sync sampai thread batal mencoba masuk, dengan `Barrier` (MED-8).
- Final Phase setelah semua.

## Coverage (FR dan SC)

| Kunci | Tugas (dibuat ulang dari tag dan referensi di baris tugas, F-07) |
|-------|-------|
| FR-001 | T014, T016a, T017 |
| FR-002 | T009, T010, T011, T012, T013h, T013j, T015, T028, T034, T036 |
| FR-003 | T006, T007, T008, T009a, T028a |
| FR-004 | T013, T013b, T013c, T013d, T013e, T013f, T013k, T013l, T013a, T016 |
| FR-005 | T013g, T021, T022, T025, T025b, T025c, T026, T026a, T026b, T033, T037 |
| FR-006 | T027, T028a, T027b, T035 |
| FR-007 | T005, T008, T028c, T028d |
| FR-008 | T018, T020 |
| FR-009 | T023, T024 |
| FR-010 | T012a, T012b, T013i, T019, T020, T027a |
| SC-001 | T017, T029 |
| SC-002 | T009, T010, T011, T015, T029 |
| SC-003 | T004, T028b |
| SC-004 | T017, T018, T019 |
| SC-005 | T007, T008 |

## Parallel Example

```text
T002 dan T003 jalan bersamaan (Phase 1).
Tes Rust dan tes Kotlin (T021, T022, T023, T024, T025, T025b, T025c, T026) berada di berkas berbeda dan boleh ditulis bersamaan.
```

## Implementation Strategy

- **MVP**: Phase 3 (US1). Pembatalan adalah risiko keamanan tertinggi.
- **Berikutnya**: alasan kamera di spec 046 (terpisah, setelah 045 merge).


## Pembagian PR (ME-04, keputusan koordinator 2026-12-31)

- **PR-1 (jawaban gagal `/status` dan versi protokol):** T001, T002, T003, T004, T005, T007, T008, T016b, T012a, T012b, T013i, T027b, T028b, T028c, T028d, T035. Lulus `cargo test`, `cargo clippy`, `cargo fmt`, dan `./gradlew testDebugUnitTest assembleDebug` sendiri (F-13).
- **PR-2 (pembatalan pairing dan pembersihan aturan):** T006, T036, T037, T009, T009a, T010, T011, T012, T013, T013a, T013b, T013c, T013d, T013e, T013f, T013g, T013h, T013j, T013k, T013l, T014, T015, T016, T016a, T017, T018, T019, T020, T021, T022, T023, T024, T025, T025b, T025c, T026, T026a, T026b, T027, T027a, T028, T028a, T029, T030, T031, T032, T033, T034. Bergantung pada PR-1. T009a dicatat di deskripsi PR karena memakai dua sisi sekaligus.

## Urutan pengerjaan: Core dulu, lalu Android dan dashboard orang tua paralel (instruksi proyek 2026-12-31 09:08 UTC)

Istilah mengikuti `docs/GLOSSARY.md`. Repo harus selalu bisa di-build dan diuji setelah tiap potongan. ID tugas tidak berubah, hanya urutan eksekusinya.

1. **Setup:** T001, T002, T003.
2. **Core (`opg-core`), dengan gerbangnya sendiri:** T016a (tes merah `cancel_transition`), lalu bagian `opg-core` pada T017 (fungsi murni dan `CancelError`). Gerbang: `cargo test`, `cargo clippy --all-targets -- -D warnings`, `cargo fmt --all -- --check` di `code/opg-core/`. Potongan ini selesai dulu sebelum dua jalur berikutnya dimulai.
3. **Paralel setelah Core, dua jalur:**
   - **Android:** T013g, T021, T022, T023, T024, T025, T025b, T025c, T026, T026a, T026b, T027, T027b. Tes memakai kontrak dan server tiruan (MockWebServer yang sudah ada di `PairingClientE2ETest`). Gerbang: `./gradlew testDebugUnitTest assembleDebug`.
   - **Dashboard orang tua (Rust dan TypeScript):** sisa T004, T005, T006, T007, T008, T009, T009a, T010, T011, T012, T012a, T012b, T013, T013a, T013b, T013c, T013d, T013e, T013f, T013h, T013i, T013j, T013k, T013l, T014, T015, T016, T016a, T017, T018, T019, T020, T027a, T028, T028a, T028b, T028c, T028d, dan adaptor `pairing.rs` pada T017. Gerbang: `cargo test --lib`, `cargo clippy`, `cargo fmt`, `npm test`.

Catatan ketergantungan:
- Tidak ada tugas yang tidak bisa dibalik. T028a, yang menguji alur penuh dashboard orang tua dan perangkat anak, ditaruh di jalur dashboard orang tua karena ia menguji kedua sisi sekaligus.
- PR-1 (`/status`) dan PR-2 (pembatalan) tetap sesuai pembagian di atas. Di dalam tiap PR, Core dulu bila ada, lalu Android dan dashboard orang tua paralel.
- Prinsip IX dan X lulus dengan catatan di plan (Complexity Tracking). Rujukan persetujuan Rezza: cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA (catatan nomor 2 dan jalur migrasi F-02 opsi A). Urutan ini tidak mengubah keputusan itu.
