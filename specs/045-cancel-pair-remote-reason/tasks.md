# Tasks: Pembatalan pairing dari perangkat anak

**Input**: plan.md, spec.md, research.md, data-model.md, contracts/cancel-pair.md, quickstart.md
**Nama baris log** mengikuti `contracts/cancel-pair.md` bagian "Daftar nama baris log" (cancel.ok, cancel.refused, cancel.error, status.error, cancel_failed, rules_cleanup_failed, status_not_saved). Kunci JSON `code` di kontrak memetakan ke field internal `release_code`. Header `X-Correlation-Id` memetakan ke parameter `cid`.

**Konvensi berkas**: `pairing.rs` tanpa awalan crate adalah `code/desktop-dashboard/src-tauri/src/pairing.rs`, kecuali tertulis `opg-core`. `PairingClientE2ETest.kt` ditulis T043a (PR-1b) lebih dulu; T038 (PR-2) menambah ke berkas yang sama setelah PR-1b.

**Catatan**: cabang dimulai dari `origin/main` `6ddc0fe`. Tidak ada kode lama. Setiap tugas implementasi didahului tes merah termasuk T026c (instrumentasi, merah sebelum T026a, K2 koordinator 2027-01-01), dibuktikan gagal (karena asersi, atau karena kompilasi bila metodenya belum ada), dan dicatat: ringkasan hasil tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal, diabaikan git). Tes regresi ditandai khusus. Respons galat `/cancel-pair` memuat kode mesin dan pesan Indonesia (C4); jawaban `/status` selain 500 baru dan `/pair` tetap body teks polos. Tes memeriksa kode mesin.

## Phase 1: Setup (baseline)

- [ ] T001 Jalankan `cargo test --lib` di `code/desktop-dashboard/src-tauri/` dan `cargo test` di `code/opg-core/`, lalu catat jumlah lulus sebagai baseline
- [ ] T002 [P] Siapkan JDK 17 untuk Gradle: pakai JBR Android Studio bila ada, bila tidak pasang `openjdk@17`. Catat lokasinya di folder lokal di luar repo (lokal)
- [ ] T003 [P] Catat baseline `./gradlew testDebugUnitTest` di `code/android-agent/`. Bila lokal tidak bisa, bukti manual dicatat di `uji/` dan di PR, memuat hash commit dan nama perangkat atau emulator (A2, 2027-01-02)

---

## Phase 3: User Story 1 - Batalkan pairing yang salah (Priority: P1) 🎯 MVP

**Goal**: dashboard orang tua menghapus pairing baru yang dibatalkan perangkat anak, dan menolak pembatalan yang tidak sah.
**Independent Test**: pasangkan perangkat anak, tekan BATAL, perangkat hilang dari daftar. Pembatalan untuk pairing yang sudah berjalan ditolak.

### Regresi penjaga (ditulis dan lulus sebelum perubahan)

- [ ] T004 [US1] [SC-003] Tes regresi `status_from_a_device_without_cancel_still_gets_200` di `code/desktop-dashboard/src-tauri/src/sync.rs` (`mod tests`): `/status` dengan token pairing yang valid tetap menjawab 200 dan tidak berubah. Lulus sebelum T008 dan sesudahnya

### Migrasi dan penanda status (FR-007, FR-003)

- [ ] T005 [US1] [FR-007] Tes merah naik-versi di `pairing.rs` (`mod tests`): (b) disimpan ulang tanpa penanda, lalu dibuka lagi tetap `None`; (c) arah rollback: berkas yang ditulis versi baru dibaca struct lama tanpa galat, karena field tak dikenal diabaikan dan tidak ada `deny_unknown_fields`; (d) pairing baru menulis `Some(false)`. PR-1. Merah karena field belum ada (koordinator 2026-12-31, nomor 3, H1).
- [ ] T005a [US1] [FR-007] Tes merah `legacy_file_without_marker_refuses_cancel` di `pairing.rs` (`mod tests`): berkas lama tanpa `status_seen` dibuka sebagai `None`, lalu pembatalan ditolak 409 (sudah pernah melapor). PR-2, karena bergantung pada `cancel_transition` (T017) (H2, 2027-01-01).
- [ ] T006 [US1] [FR-003] PR-1 (dipindah dari PR-2, H-2 2027-01-01; tidak bergantung pada `cancel_transition`). Tes merah `status_marker_survives_restart` di `pairing.rs`: setelah `status_seen_transition` dan simpan, muat ulang berkas dan penanda tetap `Some(true)`. Penolakan pembatalan setelah muat ulang diuji di T045. Merah karena belum ada
- [ ] T007 [SC-005] [US1] [FR-003] Tes merah `handle_status_saves_the_marker_before_it_changes_memory` di `code/desktop-dashboard/src-tauri/src/sync.rs` (`mod tests`): dengan simpan gagal, jawaban 500 `status_not_saved`, `status_seen` tetap `false`, `statuses` tidak bertambah, dan `weekly_usage`, lokasi, komunikasi, SOS, keyword alert, kunjungan domain, zona, serta audit tidak berubah. Merah karena alur belum ada. Uji simpan gagal memakai direktori di tempat berkas data

### Implementasi penanda

- [ ] T008 [SC-005] [US1] [FR-003] [FR-007] Implementasi: `status_seen: Option<bool>` dengan `#[serde(default)]` eksplisit di `PairedDevice` (`pairing.rs`), dan perbarui dua literal konstruksi `PairedDevice { ... }` di `src-tauri/src` (dua literal `PairedDevice { ... }` di `pairing.rs`, dicari dengan grep, R9-08), fungsi murni `status_seen_transition` di `code/opg-core/src/pairing.rs`, dan alur di `handle_status` (`sync.rs`): cek token, simpan salinan dengan penanda, baru ubah memori, lalu mutasi state lain. Lalu T004, T005, T006, T007 hijau Body JSON 500 `status_not_saved` (`code` dan `message` Indonesia sesuai kontrak) diimplementasi di `handle_status`; T008a hijau (C1, d214bc5).
- [ ] T008a [FR-003] PR-1 (D2, koordinator 2027-01-01). Tes merah `status_500_body_is_json_with_indonesian_message` di `pairing.rs`: body 500 `/status` (`status_not_saved`) memuat `code` dan `message` Indonesia sesuai kontrak. Tes `old_phone_treats_status_500_as_failure_without_reading_body` di `SyncClientTest.kt`: perangkat lama tetap menganggap 500 sebagai gagal tanpa membaca body.

### Pembatalan (FR-001, FR-002, FR-004)

Semua tes di bagian ini memakai `cancel_transition` yang mengembalikan daftar langkah berurutan. Adaptor menulis tepat satu baris log per permintaan dari hasil langkah, sehingga jumlah baris log tepat satu (SC-004).

- [ ] T009 [SC-002] [US1] [FR-002] Tes merah `cancel_refuses_a_pairing_that_already_has_status` di `pairing.rs`: pairing dengan `status_seen` atau token di `statuses` ditolak 409 `too_old`, daftar utuh, dan tepat satu baris log (G2). Merah karena pemeriksaan belum ada
- [ ] T009a [US1] [FR-003] Tes merah `cancel_and_status_race_keeps_the_status_marker` di `pairing.rs` dan `sync.rs`: pembatalan dan `/status` pertama yang berjalan bersamaan tidak menghasilkan pairing terhapus yang tetap menerima status. Urutan kunci sync lalu pairing
- [ ] T010 [SC-002] [US1] [FR-002] Tes merah `cancel_window_accepts_600_seconds_and_refuses_601` di `pairing.rs`. Merah karena fungsi belum ada
- [ ] T011 [SC-002] [US1] [FR-002] Tes merah `cancel_refuses_missing_or_wrong_code_and_empty_code` di `pairing.rs`: body tanpa `code`, `code` salah, dan `code` kosong menjawab 401 `unauthorized`, daftar utuh, dan urutan cek mengikuti contracts (401 sebelum 409). Body JSON rusak dan body yang bukan UTF-8 juga 401 `unauthorized` dengan tanda pengenal dan tepat satu baris log tanpa isi body (H-F, C-02). Pembaca body khusus pembatalan, bukan `read_body` yang menjawab 400. Assert memakai baris log yang dikembalikan, bukan `eprintln!`
- [ ] T012 [US1] [FR-002] Tes merah `cancel_restores_devices_when_save_fails` di `pairing.rs`: simpan gagal menjawab 500 `cancel_not_saved` dan daftar di memori sama seperti sebelum permintaan
- [ ] T012a [US1] [FR-010] Tes merah `a_failed_save_writes_exactly_one_log_line` di `pairing.rs`: saat simpan gagal, tepat satu baris log tercatat dan tidak ada baris cetak kedua dari fungsi simpan. Merah karena varian `save_json_quiet` belum ada
- [ ] T012b [US1] [FR-010] Implementasi `save_json_quiet` (`pub(crate)`, tanpa `eprintln!`, mengembalikan galat) di `code/desktop-dashboard/src-tauri/src/persist.rs`, dipakai jalur pembatalan dan jalur status. Lalu T012a hijau
- [ ] T012c [US1] Gerbang PR-1 (M6, 2027-01-01): `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, dan `cargo test` di `code/opg-core` dan `code/desktop-dashboard/src-tauri`, serta `./gradlew testDebugUnitTest assembleDebug`. Semua hijau sebelum PR-1 dibuka. PR-1.
- [ ] T013 [US1] [FR-004] Tes merah `a_successful_cancel_writes_one_audit_entry_without_secrets` di `pairing.rs`: `record_audit` ditulis sekali setelah komit (`cancel.ok`), dan baris log tidak memuat token atau kode pembatalan
- [ ] T013a [US1] [FR-004] Tes merah di `pairing.rs` dan `sync.rs` (C-2, keputusan koordinator 2026-12-31): (a) `cancel_removes_device_rules_after_pairing_save`: pembatalan yang berhasil menghapus aturan per perangkat untuk token itu setelah pairing tersimpan; (b) `failed_rule_removal_keeps_cancel_and_logs_without_token`: bila penghapusan aturan gagal, pembatalan tetap berhasil dan tepat satu baris log tanpa token; (c) `orphan_rules_never_apply_to_cancelled_token`: aturan yatim tidak berlaku untuk token yang sudah dibatalkan; log di dashboard tidak dihapus. Lalu implementasi di `pairing.rs` dan `sync.rs`
- [ ] T013b [US1] [FR-004] Tes merah `orphan_device_rules_are_removed_on_load` di `sync.rs`: saat dashboard orang tua dimuat, aturan per perangkat yang tokennya tidak ada di daftar pairing dihapus (FR-004, H8-01). Pemilihan aturan yatim dilakukan fungsi murni `orphan_rule_tokens` di `pairing.rs` opg-core (H3, 2027-01-01). `remove_device_rules` di `sync.rs` hanya I/O: menghapus hasil fungsi itu, dipanggil dari `setup` di `lib.rs` setelah kedua state dimuat. Lalu implementasi
- [ ] T013c [US1] [FR-004] Tes merah `cancel_refuses_pairing_with_parent_grant_with_409` di `pairing.rs`: pairing yang punya ParentGrant ditolak 409 tanpa mengubah pairing, grant, atau aturan, dan tepat satu baris log (G2). Pesan 409 berbahasa Indonesia menyebut pelepasan lewat aplikasi orang tua yang memegangnya (HI-01, opsi A koordinator). Tes `parent_grant_matches_legacy_device_by_token`: perangkat lama tanpa child_id dicocokkan lewat token, dan grant tetap terdeteksi sehingga jawaban 409 (U-2, 2027-01-01). Tes `revoked_grant_does_not_block_cancel`: grant yang sudah dicabut tidak dihitung, pembatalan diterima (C-01, 2027-01-01).
- [ ] T013d [US1] [FR-004] Tes merah `failed_pairing_save_leaves_state_intact` di `pairing.rs`: bila simpan daftar pairing (komit) gagal, daftar pairing, aturan, dan audit `cancel.ok` tidak berubah, dan jawaban 500 `cancel_not_saved` (keputusan koordinator 2026-12-31). `cancel.ok` tidak tercatat saat komit gagal (keputusan koordinator 2026-12-31).
- [ ] T013e [US1] [FR-004] Tes merah `no_audit_written_when_commit_fails` di `pairing.rs`: bila komit gagal, tidak ada catatan audit yang ditulis dan tepat satu baris log dengan tanda pengenal permintaan tercatat. Tes `failed_ok_audit_after_commit_still_succeeds`: bila penulisan `cancel.ok` gagal setelah komit berhasil, pembatalan tetap 200, daftar tanpa perangkat itu, dan satu baris log memuat audit=gagal. Tidak ada tes rollback. Jalur `record_audit` yang mengembalikan `Result` untuk pembatalan.
- [ ] T013f [US1] [FR-004] Tes merah `failed_rule_removal_after_commit_is_inert` di `sync.rs`: bila penghapusan aturan gagal setelah komit, jawaban tetap sukses, aturan yatim tidak dipakai untuk token itu, dan dibersihkan saat dashboard orang tua dimuat.
- [ ] T013g [US1] [FR-005] Tes merah `phone_without_cert_pin_sends_no_cancel` dan `phone_without_release_code_sends_request_and_gets_401` di `CancelPairingTest.kt`: tanpa `certPin` tidak ada permintaan jaringan; tanpa `releaseCode` permintaan tetap dikirim dan jawaban 401 dicatat di `LastErrorStore`, `LastErrorStore` terisi, dan teks galat Android (kontrak) (AM-07, ANL-10).
- [ ] T013h [US1] [FR-002] Tes merah `cancel_failures_use_separate_counter` di `pairing.rs`: 401 pembatalan memakai penghitung terpisah dari `/pair`, sehingga percobaan pembatalan yang salah tidak bisa mengunci pairing baru (koordinator 2026-12-31, nomor 4; AM-06 direvisi). Ambang 5 kegagalan per sumber, kunci 60 detik, dan reset setelah kunci berakhir. Asersi tambahan (L-05, M-06): penghitung tidak dihapus saat pembatalan sukses; penghitung kosong setelah dashboard restart (risiko diterima, spec Assumptions); jendela 600 detik tetap dihitung dari waktu pembuatan pairing tersimpan; ukuran penghitung dibatasi 1024 sumber, entri tertua dibuang.
- [ ] T013i [US1] [FR-010] Tes merah `status_save_failure_logs_once_and_sets_last_error` di `pairing.rs` atau `sync.rs`: gagal menyimpan penanda menghasilkan tepat satu baris log dan `last_error` = `status_not_saved`.
- [ ] T013j [US1] [FR-002] Tes merah `backwards_clock_treated_as_zero_age` di `pairing.rs`: `now` lebih kecil dari `paired_at` tidak panik dan tidak membuat umur negatif.
- [ ] T013k [US1] [FR-004] Tes merah `unreadable_pairing_file_skips_orphan_cleanup` di `sync.rs`: file hilang, nol byte (tidak terurai), atau rusak melewati pembersihan aturan (AM-01, R9-01). JSON valid tanpa entri tidak termasuk (dibersihkan, lihat T042). Asersi tambahan: tepat satu baris log tanpa token untuk tiap keadaan itu.
- [ ] T013l [US1] [FR-004] Tes merah `repaired_phone_gets_no_old_rules` di `sync.rs`: setelah pembatalan lalu pairing ulang perangkat anak yang sama (token baru), aturan lama untuk token lama tidak berlaku pada token baru. Pembersihan saat dimuat tetap berjalan.
- [ ] T014 [US1] [FR-001] Tes merah `the_route_reads_cancel_from_a_json_body_and_only_for_post` di `pairing.rs`: POST `/cancel-pair` dengan body JSON membatalkan, GET tidak, dan token di query string tidak diterima. GET dijawab sebelum routing tanpa tanda pengenal dan tanpa baris log
- [ ] T015 [SC-002] [US1] [FR-002] Tes merah `a_second_cancel_is_unauthorized_and_changes_nothing` di `pairing.rs`: pembatalan kedua menjawab 401 dan daftar tidak berubah. Setelah pembatalan berhasil, token itu tidak valid lagi: `/status` dan `/rules` dengan token tersebut dijawab 401
- [ ] T016 [US1] [FR-004] Tes merah `cancel_leaves_other_devices_alone` di `pairing.rs`: dua perangkat, satu dibatalkan, perangkat lain identik
- [ ] T016a [US1] [FR-001] Tes merah di `code/opg-core/src/pairing.rs` (`mod tests`): fungsi murni `cancel_transition` memetakan jendela 600 detik, kode pembatalan salah (401), status diterima (409), izin orang tua (409), dan jam mundur (umur nol) tanpa I/O. Merah karena fungsi belum ada (opsi B, maintainer 2026-12-31). Tes merah juga untuk `cancel_pair_body` (body JSON `{token, code}`) dan `parse_cancel_response(status, body)` (D1 opsi A, Kartu D1 cmsg_016kTmogb9rJ9QiMZT9oyoNKBe8pVejnvHL8LA9mc6foHF (maintainer memilih A "Pindahkan ke inti Rust", 2027-01-02 04:56 UTC)).
- [ ] T016b [US1] [FR-003] Tes merah `status_seen_transition_marks_only_the_given_token` di `code/opg-core/src/pairing.rs` (`mod tests`): fungsi murni menandai `status_seen` hanya untuk token yang cocok, mengembalikan `None` untuk token yang tidak dikenal, dan tidak mengubah perangkat lain. Merah karena fungsi belum ada (kompilasi).
- [ ] T017 [SC-001] [SC-004] [US1] [FR-001] Implementasi `cancel_transition` dan `CancelError` (`thiserror`, sudah ada di `opg-core`) di `code/opg-core/src/pairing.rs`. Hijau juga: T013c, T013d, T013e, T013f, T013g, T013h, T013j. Lalu route `/cancel-pair` di `pairing.rs` sebagai adaptor saja: baca body JSON, panggil `cancel_transition`, simpan, tulis audit, dan jawab, dengan galat dipetakan ke HTTP di adaptor. Tanpa dependensi baru di `code/desktop-dashboard/src-tauri/Cargo.toml`. Kembalikan daftar langkah berurutan (Prinsip IX, M-4). Tambahkan `cancel_pair_body`, `parse_cancel_response`, dan `CancelOutcome` (`uniffi::Record`) untuk permukaan FFI D1 opsi A. Lalu T009, T009a, T010, T011, T012, T012a, T012b, T013, T013c, T013d, T013e, T013f, T013g, T013h, T013i, T013j, T013a, T014, T015, T016 hijau, termasuk T009a, T013a, dan T028a yang tidak punya langkah hijau terpisah (M-06, M-2) Ubah `record_audit` di `sync.rs` () menjadi mengembalikan `Result` untuk jalur pembatalan, tanpa `let _ =`.

### Tanda pengenal permintaan dan log (FR-008, FR-010)

- [ ] T018 [SC-004] [US1] [FR-008] Tes merah `every_cancel_answer_carries_a_correlation_id` di `pairing.rs` (ID juga memenuhi `^[0-9a-f]{16}$`, R9-07): header `X-Correlation-Id` pada setiap jawaban sama dengan ID di baris log
- [ ] T019 [SC-004] [US1] [FR-010] Tes merah `cancel_log_line_never_contains_the_token_or_the_code` di `pairing.rs`: fungsi `cancel_log_line(cid, peristiwa, kode, audit)` tidak memuat token atau kode pembatalan. Tambahkan: body JSON yang rusak tidak membuat isi body masuk log. Tambahkan: data anak (nama dan id anak) tidak muncul di baris log (U5, FR-010). Data anak di sini: nama dan id anak, isi pesan atau notifikasi, lokasi (L-01).
- [ ] T020 [US1] [FR-008] [FR-010] Implementasi tanda pengenal permintaan dan `cancel_log_line`. Lalu T018 dan T019 hijau

### Perangkat anak Android (FR-005, FR-009)

- [ ] T021 [US1] [FR-005] Tes merah `cancelPostsTokenAndCodeAsJsonBody` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/CancelPairingTest.kt`. Merah karena `cancel` belum ada (kompilasi)
- [ ] T022 [US1] [FR-005] Implementasi `PairingClient.cancel(host, port, token, releaseCode, certPin)` dan `doCancel` (pin dari `PairingResult.certPin`, H-1; pola `pair`: Thread, lalu callback di main thread, M-6) di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/PairingClient.kt`: body JSON, `TlsPinning.applyPinned`. Lalu T021 hijau Body dan pembacaan jawaban memakai `cancel_pair_body` dan `parse_cancel_response` dari inti (D1 opsi A, 2027-01-02).
- [ ] T023 [US1] [FR-009] Tes merah `cancelFailureIsRecordedInLastErrorStore` di `CancelPairingTest.kt`: pin tidak cocok (`"00".repeat(32)`) membuat `doCancel` mengembalikan `false`, dan `LastErrorStore.read()` tidak null. Tambahkan respons non-2xx (404 dari dashboard orang tua lama, 401, 500) yang juga mencatat `cancel_failed`. Merah karena asersi (catch belum mencatat) Tambahkan asersi jumlah `Log.w` tepat satu kali. Tambahkan asersi: pairing tetap utuh setelah galat (SC-003 b, L-06).
- [ ] T024 [US1] [FR-009] Perbaiki `doCancel`: catch mencatat `cancel_failed` ke `LastErrorStore.record` dan tetap mengembalikan `false`. Tes jalur galat: pesan galat tidak boleh kosong (FR-009, U6). Lalu T023 hijau
- [ ] T025 [US1] [FR-005] Tes merah `dialog_allows_cancel_only_for_negative_button` di `code/opg-core/src/pairing.rs` (`mod tests`) untuk fungsi murni `dialog_allows_cancel(choice: DialogChoice) -> bool`: `true` hanya bila `choice` adalah `NegativeButton` (K1, koordinator 2027-01-01). Merah karena fungsi belum ada (kompilasi)
- [ ] T025b [US1] [FR-005] Tes merah `dialog_choice_dismissed_never_cancels` di `code/opg-core/src/pairing.rs` (`mod tests`): `DialogChoice::Dismissed` (dialog ditutup paksa) memberi `false`; `NegativeButton` memberi `true`. Merah karena fungsi belum ada (H-03, H-04; C2 koordinator 2027-01-01).
- [ ] T025c [US1] [FR-005] Tes merah `cancel_failure_shows_indonesian_not_done_message` di `CancelPairingTest.kt`: saat `doCancel` mengembalikan `false`, teks yang tampil sama persis dengan teks di contracts/cancel-pair.md (bagian "Teks galat Android"). Teks "Pairing dibatalkan" tidak tampil. Tampilan Android tetap, hanya teks yang berubah
- [ ] T025d [US1] [FR-005] Tes paritas merah lebih dulu (gagal karena fungsi belum ada, kompilasi), hijau setelah T026 dan sebelum T026a (Prinsip VI): `dialog_decision_matches_old_is_finishing_branch` di `CancelPairingTest.kt`: tabel keputusan lama dari cabang `isFinishing` di `MainActivity.kt` (dialog ditutup paksa tidak membatalkan; tombol negatif membatalkan) sama dengan `dialog_allows_cancel`.
- [ ] T026 [US1] [FR-005] Implementasi `dialog_allows_cancel` dan `DialogChoice` di `code/opg-core/src/pairing.rs` (`pub`, diekspor lewat UniFFI; bindings Kotlin dibangkitkan ulang). Lalu T025 dan T025b hijau. Di `PairingClient.kt`, tambahkan pemetaan tombol ke `DialogChoice` saja; pemanggil `cancel` hanya `MainActivity` (T026a). Kotlin tidak menilai sendiri. Sambungan dites lewat T026c (A1, K1 2027-01-01).

### Perangkat anak saat `/status` gagal (FR-006)

- [ ] T026c [US1] [FR-005] [M4] PR-2 (H-3, 2027-01-01). Tes instrumentasi `MainActivityConsentWiringTest` (ditulis dan dibuktikan merah sebelum T026a, hijau setelah T026a; bukti hijau dicatat manual; K2 koordinator 2027-01-01) di `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/MainActivityConsentWiringTest.kt` (pola `MainActivityStateTest.kt`): (a) tombol BATAL memanggil `cancel` sekali dan permintaan ke dashboard terkirim; (b) dialog ditutup paksa (`isFinishing`) tidak memanggil `cancel`, dan pesan K-4 tampil; (c) setelah pembatalan berhasil, BATAL berikutnya untuk pairing yang sama tidak mengirim permintaan kedua. Hasil diharapkan: ketiga kasus hijau di emulator, dicatat: ringkasan hasil tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal, diabaikan git). Tanpa dependensi baru. Tes ini tidak dijalankan CI (A1, 2027-01-01). Tes rotasi `cert_pin_survives_rotation` (A1, 2027-01-02): `certPin` tetap ada setelah layar diputar. Asersi tambahan (C1, 2027-01-02): token dan kode pembatalan tidak ada di state penyimpanan layar (Bundle) selama dialog.
- [ ] T026a [US1] [FR-005] Implementasi wiring `MainActivity`: callback dialog mengirim `DialogChoice` ke pemetaan di `PairingClient.kt` (T026). Tombol BATAL di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt` memanggil `cancel` hanya bila `dialog_allows_cancel` bernilai true. Tombol negatif mengirim `NegativeButton`; jalur ditutup paksa mengirim `Dismissed`. `DISMISSED` menampilkan pesan K-4 (lihat T026b), bukan "Pairing dibatalkan.". Tes wiring ada di T026c (instrumentasi, emulator; A1 koordinator 2027-01-01 menggantikan C2-dialog).
- [ ] T026d [US1] [FR-005] PR-2 (M-7, 2027-01-01). Uji manual tampilan: pairing orang tua tidak menampilkan BATAL (spec, Assumptions). Hasil di `uji/` (terlacak). Prasyarat T026c.
- [ ] T026e [US1] [FR-005] Bangun `.so` per ABI dan komit manual sesuai Batasan Teknis konstitusi (`cargo-ndk` belum ada). T026c dan T031 bergantung pada ini (C2, d214bc5). Juga memuat `cancel_pair_body`, `parse_cancel_response`, `CancelOutcome`, `dialog_allows_cancel`, dan `DialogChoice` (D1 opsi A).
- [ ] T026b [US1] [FR-005] Tes merah lalu implementasi string galat Indonesia di `code/android-agent/app/src/main/res/values/strings.xml`: pesan gagal baru untuk pembatalan, `pair_cancelled` tetap untuk sukses. Hanya `values/strings.xml` (Indonesia), tanpa terjemahan en atau ms (Prinsip IX). Untuk K-4 hanya teks Indonesia. Teks Indonesia persis ada di kontrak (`contracts/cancel-pair.md`), sumber teks tunggal (D6) Juga string netral K-4 untuk `DISMISSED`: "Pairing masih ada di dashboard orang tua. Lepas lewat aplikasi orang tua bila tidak diinginkan."
- [ ] T027 [US1] [FR-006] PR-1 (dipindah dari PR-2, H-2 2027-01-01). Verifikasi `pushStatus` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`: non-2xx dilempar dan dicoba ulang di tick berikutnya. Hasilnya dicatat: ringkasan hasil tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal, diabaikan git). Bila tidak sesuai, tulis tes merah dulu, lalu perbaiki

### Kompatibilitas pairing tanpa kolom (FR-007, SC-003)

- [ ] T028 [US1] [FR-002] Tes merah `old_device_without_release_code_gets_401_and_stays` di `pairing.rs`: pairing tanpa kolom tanpa kode pembatalan ditolak 401 dan tetap ada. Merah karena `cancel_transition` belum ada
- [ ] T028a [US1] [FR-003] [FR-006] Tes merah `failed_status_then_retry_then_cancel_is_refused` di `sync.rs` dan `pairing.rs`: `/status` pertama gagal disimpan (500), `/status` berikutnya tersimpan (200), lalu pembatalan ditolak 409 `too_old`. Merah karena `/cancel-pair` belum ada. Skenario ini menjadi acceptance scenario 6 di spec
- [ ] T028b [US1] [SC-003] PR-1b (dipindah dari PR-1, 2027-01-01). Tes regresi `pair_response_wire_format_matches_agent_parser` (sudah ada di `pairing.rs`) dijalankan eksplisit sebagai bukti perangkat anak lama bisa dipasangkan. Lulus sebelum dan sesudah perubahan. Asersi `status_protocol` (M-07) dipindah ke T028d di PR-1 (SC-003 a)

- [ ] T028c [US1] [FR-007] Tes merah `status_reply_carries_status_protocol_version` di `sync.rs`: jawaban sukses `/status` memuat `"status_protocol": 2`; jawaban dengan galat tidak memuatnya (Prinsip X, keputusan maintainer 2026-12-31)
- [ ] T028d [US1] [FR-007] Asersi M-07 (jawaban 200 `/status` yang memuat `status_protocol` diterima perangkat lama tanpa perubahan perilaku) ada di tes ini. Implementasi field `status_protocol` di jawaban sukses `handle_status` dalam `sync.rs`. Lalu T028c hijau. Perangkat anak tidak diubah kecuali T027 menemukan galat; bila diubah, perbaikannya masuk PR-1 dan catatan ini direvisi. Rollback: hapus field
- [ ] T027b [US1] [FR-006] Tes merah `status_non2xx_is_retried_next_tick_without_losing_state` di tes unit sinkron Android (sasaran: `sync/SyncClient.kt`): jawaban non-2xx dari `/status` dicatat sebagai galat, sinkronisasi tidak ditandai berhasil, dan dicoba lagi pada tick berikutnya tanpa kehilangan state lokal (K-2, bukti `SyncClient.kt` baris 179 dan 366).

## Final Phase: Polish & Verifikasi

- [ ] T029 [SC-001] [SC-002] Uji pembatalan di emulator Android: adb, tes instrumentasi `./gradlew connectedDebugAndroidTest`, dan tangkapan layar, sesuai quickstart bagian 3. Wajib sebelum merge. Hasilnya bukti manual, bukan gate CI, dicatat: ringkasan hasil tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal, diabaikan git). Perangkat vivo sudah tidak ada; hasil uji lama di vivo tetap apa adanya (koordinator 2026-12-31).
- [ ] T029b [SC-001] [SC-002] Uji di perangkat Android fisik, hanya untuk perilaku yang tidak bisa dibuktikan emulator (penutupan paksa oleh sistem pabrikan tertentu, Wi-Fi nyata antar perangkat). Status: MENUNGGU PERANGKAT FISIK. Tidak dinyatakan lulus dari emulator. T029b tidak menahan merge spec 045, tetapi spec 045 belum dinyatakan selesai untuk rilis sebelum T029b lulus di HP Android fisik (koordinator 2026-12-31).
- [ ] T030 Jalankan `cargo test --lib`, `cargo clippy --all-targets -- -D warnings`, dan `cargo fmt --all -- --check` di `code/desktop-dashboard/src-tauri/`, serta `cargo test`, `cargo clippy --all-targets -- -D warnings`, dan `cargo fmt --all -- --check` di `code/opg-core/`, dan `npm test` di `code/desktop-dashboard/`. Bandingkan dengan baseline T001 Ulangi T028b dan T043 (regresi jawaban `/pair`, M-9).
- [ ] T030b Gerbang PR-2b (pembersihan aturan yatim): `cargo test --lib` dan `cargo clippy --all-targets -- -D warnings` serta `cargo fmt --all -- --check` di `code/desktop-dashboard/src-tauri/`, bandingkan dengan baseline T001.
- [ ] T031 Jalankan `./gradlew testDebugUnitTest assembleDebug` di `code/android-agent/` (konstitusi mewajibkan assembleDebug juga). Jalur wajib: CI pada PR hijau. Bukti tes instrumentasi (A2): dicatat manual di `uji/` dan di PR, memuat hash commit dan nama perangkat atau emulator. Jalur tambahan: JBR lokal bila tersedia (T002)
- [ ] T032 Periksa `git diff --stat` dan pastikan tidak ada berkas di luar daftar Source Code di plan.md
- [ ] T033 [FR-005] Tes merah `cancel_request_times_out_after_5000_ms` di `CancelPairingTest.kt`: `doCancel` memakai batas 5000 ms; bila tidak dijawab, galat masuk `LastErrorStore` tanpa token.
- [ ] T034 [FR-002] Tes merah (route `/cancel-pair` baru) `cancel_body_over_limit_is_refused` di `pairing.rs`: body di atas batas `MAX_BODY` (1 MiB) dijawab 413 tanpa tanda pengenal dan tanpa baris log, dan daftar pairing tidak berubah (U2). Asersi tambahan (U-6): body tanpa panjang yang diketahui (411) dijawab sebelum routing, tanpa tanda pengenal dan tanpa baris log.
- [ ] T035 [FR-006] Tes regresi (hijau untuk perilaku lama) `sos_sms_sent_once_across_repeated_status_failures` di `SosSenderTest.kt` (berkas baru, L-04): `sendSmsFallback` untuk satu SOS tertunda hanya menghasilkan satu `sendTextMessage` walau `/status` berulang menjawab 500 (Prinsip III, F-05). Asersi tambahan (U-3, 2027-01-01): tanpa izin SMS tidak ada `sendTextMessage`; tanpa nomor darurat yang diisi tidak ada `sendTextMessage`.
- [ ] T036 [FR-012] PR-1b. Tes regresi (hijau sejak awal, perilaku sudah ada; tidak ada perubahan logika) `re_pairing_keeps_old_entry` di `pairing.rs` (dashboard, mod tests): pairing ulang menambah entri baru tanpa menghapus entri lama (`handle_pair`, keputusan koordinator 2026-12-31). Bagian pembatalan dipindah ke T036b.
- [ ] T036b [FR-012] PR-2. Tes merah `cancel_targets_only_the_new_entry` di `pairing.rs` (dashboard, mod tests): pembatalan entri baru tidak mengubah entri lama.
- [ ] T037 [FR-005] Tes merah `consent_token_saved_only_after_positive_choice` di `CancelPairingTest.kt`: token baru disimpan ke preferensi hanya setelah dialog disetujui, sehingga pembatalan pairing pertama tidak pernah membawa token yang belum tersimpan (blok konsen di `MainActivity.kt`; fungsi sinkron di `SyncClient.kt`).

- [ ] T038 [US1] [FR-005] [FR-013] Tes regresi (hijau untuk perilaku lama) `first_pairing_flow_end_to_end` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/PairingClientE2ETest.kt`: pasangkan, setujui dialog, lalu status terkirim, dengan MockWebServer yang sudah ada di dependensi tes. Alur pairing pertama lama tetap berurutan (G2, koordinator 2026-12-31). PR-2 (H3: butuh T037 dari PR-2).
- [ ] T039 [US1] [FR-010] Tes merah `a_successful_cancel_writes_exactly_one_log_line` di `pairing.rs` (desktop): jalur sukses menghasilkan tepat satu baris log (G1, koordinator 2026-12-31). PR-2.
- [ ] T040 [US1] [FR-007] Verifikasi rollback (PR-1: rollback perubahan 500; H1, 2027-01-01; rollback 045 penuh di T040b): ekspor kode basis 6ddc0fe lewat `git archive` ke folder scratchpad (bukan worktree), lalu `cargo test` di `code/desktop-dashboard/src-tauri` hijau pada kode lama, dan berkas hasil T005 bagian (c) dibuka tanpa galat. Hasilnya dicatat: ringkasan hasil tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal, diabaikan git) (G3, koordinator 2026-12-31; H1, 2027-01-01). PR-1.
- [ ] T040b [US1] [FR-007] PR-2. Verifikasi rollback seluruh 045: ekspor kode basis 6ddc0fe lewat `git archive` ke folder scratchpad, lalu `cargo test` di `code/desktop-dashboard/src-tauri` hijau pada kode lama, dan berkas hasil T005 bagian (c) dibuka tanpa galat. Hasilnya dicatat di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal). Dijalankan setelah T043 dan T028a.
- [ ] T041 PR-1. Dokumentasi: tambah entri `docs/decisions.md` untuk perubahan 500 `/status` (H1, 2027-01-01). Glosarium `docs/GLOSSARY.md` dikerjakan di PR terpisah di luar 045 (C10, AGENTS.md, koordinator 2026-12-31).
- [ ] T041b PR-2. Dokumentasi: entri `docs/decisions.md` untuk pengecualian prinsip di Complexity Tracking (H1, 2027-01-01).
- [ ] T042 [US1] [FR-004] Tes merah `pairing_file_states_decide_orphan_cleanup` di `code/opg-core/src/pairing.rs` (`mod tests`): fungsi murni menerima keadaan berkas (valid berisi entri, valid kosong, hilang, rusak, tidak terbaca) dan memutuskan: valid, termasuk kosong, dibersihkan; keadaan lain dilewati (A3, U1). Pemuat berkas yang ada hanya melaporkan keadaan, tanpa mengubah format simpan. Fungsi murni `orphan_rule_tokens(rule_tokens, paired_tokens)` juga di sini, mengembalikan token aturan yang tidak ada di daftar pairing, dengan tes: token tanpa pairing dihapus, token dengan pairing dipertahankan, daftar kosong (H3, 2027-01-01). Bila tidak bisa, pembersihan dilewati (U-4, 2027-01-01). PR-2b.
- [ ] T042a [US1] [FR-004] Tes merah `unreadable_rules_skip_orphan_cleanup` di `sync.rs` (U-1, 2027-01-01): berkas aturan per perangkat rusak atau tidak terbaca. Tes `missing_rules_file_is_no_error` (M-8): berkas hilang tidak menjadi galat, tidak ada yang dihapus, dan tidak ada yang dicatat. Hasil yang diharapkan: pembersihan dilewati, tidak ada berkas aturan yang ditulis ulang, kejadian dicatat tanpa token, dan dashboard tetap termuat tanpa galat fatal. PR-2b.

- [ ] T043 [US1] [FR-011] Tes merah di `pairing.rs`: (a) `pairing_save_failure_leaves_no_device_in_memory`: simpan pairing yang gagal tidak menyisakan perangkat di memori; (b) `pairing_save_failure_keeps_old_code_usable`: simpan gagal setelah kode dihitung di salinan, kode lama masih bisa dipakai dan perangkat tidak terdaftar; (c) `concurrent_pairs_with_same_code_only_one_succeeds`: dua permintaan bersamaan dengan kode sama, hanya satu yang berhasil. Lalu implementasi dalam satu penguncian: cek kode, hitung kode baru di salinan, simpan ke disk, baru ganti memori (C1, koordinator 2027-01-01 pilihan B). Alasan PR (C-1, koordinator 2027-01-01, opsi 1): komit pembatalan menyalin daftar dari memori, jadi daftar itu harus sudah benar sebelum PR-2. Tanpa perbaikan ini, salinan pembatalan bisa memuat perangkat yang gagal tersimpan. Prinsip VIII terjaga karena PR ini hanya untuk rotasi kode pairing, tanpa pengecualian (I-7, M7, C-1). PR-1b.
- [ ] T043a [FR-009] PR-1b (C2-pair opsi B, koordinator 2027-01-01; revisi C-01 opsi B). Tes regresi (hijau sejak awal, tidak ada perubahan logika) `pair_save_failure_body_stays_plain_text` di `pairing.rs`: 500 `/pair` (`pairing_not_saved`) tetap berbody teks biasa, sama seperti sebelum 045. Tes `old_phone_treats_pair_500_as_failure` di `PairingClientE2ETest.kt`: perangkat lama tetap menganggap 500 sebagai gagal.
- [ ] T044 [US1] [FR-001] Tes paritas lebih dulu (hijau sebelum refaktor, M-04): `lockout_parity_matches_pair_mechanism` di `pairing.rs` menguji kunci 60 detik dan 5 kegagalan seperti `/pair` yang ada. Refaktor paritas: pindahkan penghitung kegagalan dan kunci ke fungsi murni (paritas hanya logika hitung dan kunci; persistensi tidak termasuk, penghitung `/cancel-pair` hanya di memori) di `code/opg-core/src/pairing.rs`, dipakai `/pair` dan `/cancel-pair`. Mekanisme yang dipakai: yang sekarang dipakai `/pair` (5 kegagalan, kunci tetap 60 detik, per sumber, disimpan ke berkas kunci di adaptor `code/desktop-dashboard/src-tauri/src/pairing.rs`). Bukan `PairingAttempts` di opg-core (backoff berlipat; utang terpisah di plan). Hitungan `/pair` dan `/cancel-pair` tetap terpisah sesuai spec (Assumptions, lockout). Tes paritas memastikan perilaku `/pair` yang ada (5 kegagalan, 60 detik, reset) tidak berubah sebelum dan sesudah (C5, koordinator 2026-12-31). PR-0. C3 (koordinator 2027-01-02): di PR-0 hapus `PairingAttempts` dan tesnya (tidak dipakai kode produksi), ganti dengan satu mekanisme hasil pindahan dari dasbor (5 kegagalan, 60 detik, per sumber), dan ubah komentar modul baris 7 di `pairing.rs`. Perilaku `/pair` tidak berubah.
- [ ] T044a [FR-001] PR-0. Tes perilaku `/pair` lebih dulu, hijau sebelum pemindahan: kode HTTP dan isi jawaban untuk sukses, simpan gagal, dan tiap galat; lockout 5 kegagalan dan 60 detik; pairing ulang. Di `code/desktop-dashboard/src-tauri/src/pairing.rs` (mod tests). Keputusan koordinator 2027-01-02.
- [ ] T044b [FR-001] PR-0. Tes perilaku `/release` lebih dulu, hijau sebelum pemindahan: kode HTTP dan isi jawaban, termasuk 410 untuk token tanpa pasangan kode. Di `code/desktop-dashboard/src-tauri/src/pairing.rs` (mod tests).
- [ ] T044c [FR-001] PR-0. Tes HP versi lama lebih dulu, hijau sebelum pemindahan: perangkat tanpa kode pembatalan dan `/status` tanpa penanda tetap menerima jawaban yang sama. Di `code/desktop-dashboard/src-tauri/src/sync.rs` dan `pairing.rs` (mod tests).
- [ ] T044d [FR-001] PR-0. Tes T044a sampai T044c lulus sebelum dan sesudah pemindahan tanpa diubah sama sekali. Bila perlu diubah, itu perubahan perilaku: pekerjaan berhenti dan dilaporkan.
- [ ] T044e [FR-001] PR-0. Pindahkan `handle_pair`, `handle_release`, dan Lockout ke `code/opg-core/src/pairing.rs` sebagai fungsi murni. Adaptor `code/desktop-dashboard/src-tauri/src/pairing.rs` tetap memegang HTTP, penyimpanan ke disk, waktu (`now_secs`), dan log, lalu memanggil inti. Tanpa simbol UniFFI baru, tanpa perubahan format data atau protokol. Bila terlalu besar, pecah menjadi PR-0a (pairing) dan PR-0b (pelepasan). Kontrak nama, masukan, keluaran, dan galat ada di plan.md, bagian "Kontrak pemindahan PR-0 ke inti".
- [ ] T045 [US1] [FR-003] Tes merah `pairing_without_marker_is_refused_until_a_status_arrives` di `pairing.rs`: `None` ditolak 409 `too_old`, `Some(false)` diizinkan, dan `Some(true)` ditolak (H1, koordinator 2026-12-31). Juga `/status` pada pairing `None` dijawab 200 setelah status tersimpan (penanda menjadi sudah melapor), dan 500 `status_not_saved` bila simpan gagal, tanpa 409 (A2, koordinator 2027-01-02; menggantikan G1). PR-2, karena bergantung pada `cancel_transition` (H2, 2027-01-01).
- [ ] T045b [US1] [FR-003] PR-2 (syarat maintainer, koordinator 2027-01-01). Tes merah `status_seen_refuses_cancel_after_restart` di `pairing.rs` (dashboard, mod tests): pairing yang sudah menerima status, disimpan lalu dimuat ulang dari berkas, menolak pembatalan 409 `too_old`.
- [ ] T046 [US1] [FR-002] Tes merah `locked_try_later_is_not_success_on_the_phone` di `CancelPairingTest.kt` dan `cancel_lockout_answers_429_with_error_body` di `pairing.rs`: jawaban 429 `locked_try_later` dibaca HP sebagai gagal, tidak pernah sebagai sukses. Route `/cancel-pair` menjawab 429 dengan body `{code, message}`; teks `message` dicocokkan dengan kontrak (satu sumber teks: kontrak, koordinator 2027-01-01), dan `/pair` tetap 200 (U1, koordinator 2026-12-31). PR-2. Jawaban 429 juga menghasilkan tepat satu baris log (G2).
- [ ] T046a [US1] [FR-002] Tes merah `lockout_checked_before_credentials` di `pairing.rs` (mod tests): sumber yang terkunci dijawab 429 baik kredensial benar maupun salah, dan daftar pairing tidak berubah (G1, urutan cek kontrak langkah 0).
- [ ] T046b [FR-002] Tes merah `cancel_code_is_32_hex_from_os_rng` di `pairing.rs` (mod tests): kode pembatalan 32 karakter heksadesimal, tidak kosong, dari RNG OS (G2).
- [ ] T046c [FR-004] Tes regresi `rules_and_release_keep_token_in_path` di `pairing.rs` (mod tests): `/rules` dan `/release` tetap menerima token di path dan jawabannya tidak berubah (utang ditunda ke spec 047, pengecualian IV). Hijau sejak awal.
- [ ] T046d [FR-007] Tes merah `orphan_rules_do_not_apply_to_repaired_device` di `pairing.rs` (mod tests): aturan per perangkat dengan token lama tidak berlaku untuk pairing ulang yang memakai token baru (keamanan PR-2 berdiri sendiri, plan Lampiran).

---

## Dependencies

- Urutan PR tetap: PR-0, lalu PR-1, lalu PR-1b, lalu PR-2, lalu PR-2b. Tidak ada tugas yang bergantung pada PR sesudahnya. Dependensi di bawah berlaku di dalam satu PR atau ke PR sebelumnya (I-6, 2027-01-01; lihat Tabel PR).
- Setup (Phase 1) sebelum semua. T002 sebelum T022 dan T031.
- T004 (regresi) sebelum T008. T005, T007, T016b sebelum T008. T042 sebelum T013b dan T013k.
- T009, T009a, T010, T011, T012, T012a, T012b, T013, T013c, T013d, T013e, T013f, T013g, T013h, T013i, T013j, T013a, T014, T015, T016 dan T028 sebelum T017 (T028 ditulis merah sebelum implementasinya). T028a ada di PR-2 dan dijalankan setelah T017 (butuh rute 409 `too_old`), bukan sebelum T008. T017 sebelum T020 dan T028 hijau.
- T018, T019 sebelum T020. T021 sebelum T022. T023 sebelum T024. T025 sebelum T026.
- T027 sebelum finalisasi Android.
- T012b sebelum T008 dan T017 (T012a hijau setelah T012b). T026 sebelum T026a. T026c ditulis dan dibuktikan merah sebelum T026a, lalu hijau sesudahnya (I2). T026b hanya bergantung pada T025c.
- T009a deterministik: thread status menahan kunci sync sampai thread batal mencoba masuk, dengan `Barrier`.
- Final Phase setelah semua.

## Coverage (FR dan SC)

| Kunci | Tugas (dibuat ulang dari tag dan referensi di baris tugas, F-07) |
|-------|-------|
| FR-001 | T014, T016a, T017, T044 |
| FR-002 | T009, T010, T011, T012, T013h, T013j, T015, T028, T034, T046, T046a, T046b |
| FR-003 | T006, T007, T008, T009a, T016b, T028a, T045, T045b, T008a |
| FR-004 | T013, T013b, T042a, T013c, T013d, T013e, T013f, T013k, T013l, T013a, T016, T042, T046c |
| FR-005 | T013g, T021, T022, T025, T025b, T025c, T026, T026a, T026b, T026d, T033, T037, T038, T025d, T026c, T026e |
| FR-006 | T027, T028a, T027b, T035 |
| FR-007 | T005, T005a, T008, T028c, T028d, T040, T040b, T046d |
| FR-008 | T018, T020 |
| FR-009 | T011, T012, T013d, T013e, T023, T024, T043a, T046 |
| FR-010 | T012a, T012b, T013i, T019, T020, T039 |
| FR-011 | T043 |
| FR-012 | T036, T036b |
| FR-013 | T037, T038 |
| SC-001 | T017, T029, T029b (manual) |
| SC-002 | T009, T010, T011, T015, T029 |
| SC-003 | T004, T023, T028b |
| SC-004 | T017, T018, T019, T039 |
| SC-005 | T007, T008 |

## Parallel Example

```text
T002 dan T003 jalan bersamaan (Phase 1).
Tes Rust dan tes Kotlin (T021, T022, T023, T024, T025, T025b, T025c, T026) berada di berkas berbeda dan boleh ditulis bersamaan.
```

## Implementation Strategy

- **MVP**: Phase 3 (US1). Pembatalan adalah risiko keamanan tertinggi.
- **Berikutnya**: alasan kamera di spec 046 (terpisah, setelah 045 merge).


## Tabel PR (keputusan koordinator 2027-01-01)

Urutan tetap: **PR-0 → PR-1 → PR-1b → PR-2 → PR-2b**. Setiap tugas ada di tepat satu PR. Tidak ada tugas yang bergantung pada PR sesudahnya. Setiap PR punya satu tujuan dan gerbangnya sendiri.

| PR | Tujuan | Gerbang |
|---|---|---|
| PR-L | Prasyarat di luar 045: PR #177 (`claude/fix-log-token`), merge sebelum PR-1 (keputusan koordinator 2027-01-02) | — | — |
| PR-0 | Refaktor penghitung kegagalan dan kunci, tanpa perubahan perilaku | `cargo test --lib` (src-tauri), `cargo test` (opg-core), tes paritas `/pair` dan T044a sampai T044d hijau, `cargo clippy`, `cargo fmt --check` |
| PR-1 | Jawaban gagal `/status` dan versi protokol | T012c: `cargo fmt`, `clippy`, dan `test` di opg-core dan src-tauri, `./gradlew testDebugUnitTest assembleDebug` |
| PR-1b | Rotasi kode pairing atomik (C-1) dan alur `/pair` yang tetap | `cargo test` (src-tauri dan opg-core), `cargo clippy`, `cargo fmt --check`, `./gradlew testDebugUnitTest assembleDebug` |
| PR-2 | Pembatalan pairing dan penghapusan aturan per perangkat | T030, T031, T032. T029 (emulator) wajib sebelum merge. T029b tidak menahan merge |
| PR-2b | Pembersihan aturan yatim (keputusan koordinator 2027-01-02) | T030b. Dikerjakan setelah PR-2, tidak dipakai PR-2 |

**Legenda berkas.** `core/` = `code/opg-core/src/`. `dash/` = `code/desktop-dashboard/src-tauri/src/`. `ui/` = `code/desktop-dashboard/src/`. `android/` = `code/android-agent/app/src/main/java/org/openparentalguard/agent/`. `test/` = `code/android-agent/app/src/test/java/org/openparentalguard/agent/`. `androidTest/` = `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/`. `res/` = `code/android-agent/app/src/main/res/`. Berkas mengikuti teks tugas dan plan; dicek ulang saat implementasi.

| Tugas | PR | Prasyarat | Berkas yang disentuh |
|---|---|---|---|
| T001 | PR-0 | - | tanpa berkas kode (catatan baseline) |
| T002 | PR-0 | - | tanpa berkas kode (catatan JDK, lokal) |
| T003 | PR-0 | - | tanpa berkas kode (baseline Gradle) |
| T044 | PR-0 | T001 | core/pairing.rs, dash/pairing.rs |
| T004 | PR-1 | T001 | dash/sync.rs |
| T005 | PR-1 | T001 | dash/pairing.rs |
| T006 | PR-1 | T005 | dash/pairing.rs |
| T007 | PR-1 | T004 | dash/sync.rs |
| T012a | PR-1 | T001 | dash/pairing.rs |
| T012b | PR-1 | T012a | dash/persist.rs |
| T016b | PR-1 | T001 | core/pairing.rs |
| T008 | PR-1 | T004, T005, T007, T012b, T016b | core/pairing.rs, dash/pairing.rs, dash/sync.rs |
| T008a | PR-1 | T008, T027b | dash/pairing.rs, test/sync/SyncClientTest.kt |
| T013i | PR-1 | T008, T012b | dash/sync.rs, dash/pairing.rs |
| T027 | PR-1 | T001 | android/sync/SyncClient.kt |
| T027b | PR-1 | T027 | test/sync/SyncClientTest.kt, android/sync/SyncClient.kt |
| T035 | PR-1 | T027 | test/sync/SosSenderTest.kt |
| T028c | PR-1 | T008 | dash/sync.rs |
| T028d | PR-1 | T028c | dash/sync.rs |
| T040 | PR-1 | T028d | uji/ (ringkasan, terlacak) |
| T041 | PR-1 | T028d | docs/decisions.md |
| T012c | PR-1 | T004 s.d. T008, T012a, T012b, T013i, T016b, T027, T027b, T028c, T028d, T035, T040, T041 | gerbang, tanpa berkas |
| T036 | PR-1b | T001 | dash/pairing.rs |
| T028b | PR-1b | T001 | dash/pairing.rs |
| T043 | PR-1b | T001 | dash/pairing.rs |
| T043a | PR-1b | T043 | dash/pairing.rs, test/pairing/PairingClientE2ETest.kt |
| T038 | PR-2 | T037 | test/pairing/PairingClientE2ETest.kt |
| T016a | PR-2 | T001 | core/pairing.rs |
| T009 | PR-2 | T016a | core/pairing.rs |
| T009a | PR-2 | T016a, T008 | dash/pairing.rs, dash/sync.rs |
| T010 | PR-2 | T016a | core/pairing.rs |
| T011 | PR-2 | T016a | dash/pairing.rs |
| T012 | PR-2 | T016a, T012b | dash/pairing.rs |
| T013 | PR-2 | T016a | dash/pairing.rs, dash/sync.rs |
| T013a | PR-2 | T016a | dash/pairing.rs, dash/sync.rs |
| T013b | PR-2b | T042 | dash/sync.rs, dash/lib.rs, core/pairing.rs |
| T013c | PR-2 | T016a | dash/pairing.rs |
| T013d | PR-2 | T016a, T012b | dash/pairing.rs |
| T013e | PR-2 | T016a, T013 | dash/pairing.rs |
| T013f | PR-2 | T013a | dash/sync.rs |
| T013g | PR-2 | T002 | test/pairing/CancelPairingTest.kt |
| T013h | PR-2 | T044 | core/pairing.rs, dash/pairing.rs |
| T013j | PR-2 | T016a | core/pairing.rs |
| T013k | PR-2b | T042 | dash/sync.rs |
| T013l | PR-2b | T013b | dash/sync.rs |
| T014 | PR-2 | T016a | dash/pairing.rs |
| T015 | PR-2 | T016a | dash/pairing.rs |
| T016 | PR-2 | T016a | dash/pairing.rs |
| T018 | PR-2 | T016a | dash/pairing.rs |
| T019 | PR-2 | T016a | dash/pairing.rs |
| T042 | PR-2b | T016a | core/pairing.rs |
| T042a | PR-2b | T042 | dash/sync.rs |
| T028 | PR-2 | T016a | dash/pairing.rs |
| T017 | PR-2 | T009, T009a, T010, T011, T012, T013, T013a, T013c, T013d, T013e, T013f, T013h, T013j, T014, T015, T016, T016a, T028, T044 | core/pairing.rs, dash/pairing.rs, dash/sync.rs |
| T020 | PR-2 | T017, T018, T019 | core/pairing.rs, dash/pairing.rs |
| T005a | PR-2 | T005, T017 | dash/pairing.rs |
| T028a | PR-2 | T008, T017 | dash/sync.rs, dash/pairing.rs |
| T034 | PR-2 | T017 | dash/pairing.rs |
| T039 | PR-2 | T017, T020 | dash/pairing.rs |
| T045 | PR-2 | T017 | dash/pairing.rs |
| T045b | PR-2 | T017, T006 | dash/pairing.rs |
| T046 | PR-2 | T013h, T017 | test/pairing/CancelPairingTest.kt, dash/pairing.rs |
| T046a | PR-2 | T013h, T017 | dash/pairing.rs |
| T046b | PR-2 | T017 | dash/pairing.rs |
| T046c | PR-2 | T017 | dash/pairing.rs |
| T046d | PR-2 | T017 | dash/pairing.rs |
| T036b | PR-2 | T036, T017 | dash/pairing.rs |
| T021 | PR-2 | T002 | test/pairing/CancelPairingTest.kt |
| T022 | PR-2 | T002, T017, T021, T026e | android/pairing/PairingClient.kt |
| T023 | PR-2 | T022 | test/pairing/CancelPairingTest.kt |
| T024 | PR-2 | T023 | android/pairing/PairingClient.kt, android/report/LastErrorStore.kt |
| T025 | PR-2 | T001 | opg-core/src/pairing.rs |
| T025b | PR-2 | T025 | opg-core/src/pairing.rs |
| T025c | PR-2 | T002 | test/pairing/CancelPairingTest.kt |
| T025d | PR-2 | T026 | test/pairing/CancelPairingTest.kt |
| T026b | PR-2 | T025c | res/values/strings.xml |
| T026 | PR-2 | T025, T025b | opg-core/src/pairing.rs, opg-core/src/lib.rs, android/uniffi/opg_core/, android/pairing/PairingClient.kt, android/MainActivity.kt |
| T026a | PR-2 | T025b, T026, T026c | android/MainActivity.kt |
| T026c | PR-2 | T026, T026b, T026e | androidTest/MainActivityConsentWiringTest.kt |
| T026e | PR-2 | T026 | android/jniLibs |
| T026d | PR-2 | T026c | uji/ (ringkasan, terlacak) |
| T033 | PR-2 | T022 | test/pairing/CancelPairingTest.kt, android/pairing/PairingClient.kt |
| T037 | PR-2 | T026 | test/pairing/CancelPairingTest.kt, android/MainActivity.kt, android/sync/SyncClient.kt |
| T029 | PR-2 | T026c, T031, T037 | uji/ (ringkasan), folder lokal di luar repo (lokal) |
| T029b | PR-2 | T029 | uji/ (bukti manual, tidak menahan merge) |
| T040b | PR-2 | T017, T043, T028a, T034 | uji/ (ringkasan, terlacak) |
| T041b | PR-2 | T017 | docs/decisions.md |
| T030 | PR-2 | T017, T028a, T036b, T045, T046 | gerbang Rust, tanpa berkas |
| T030b | PR-2b | T042a | gerbang Rust, tanpa berkas |
| T031 | PR-2 | T024, T026a, T026b, T033, T037, T026e | gerbang Android, tanpa berkas |
| T032 | PR-2 | T030, T031 | periksa `git diff --stat` terhadap daftar plan |

**Urutan eksekusi.** PR-0, PR-1, PR-1b, PR-2, lalu PR-2b. Di dalam PR-2: inti (T016a, T017) dulu, lalu Android dan dashboard berjalan paralel.

**Koreksi dari analisa b4b520d.** C-1 ditutup dengan T043 di PR-1b (opsi 1 koordinator). H-2 ditutup dengan T006 di PR-1. H-3 ditutup dengan T026c di PR-2. H-6 ditutup dengan berkas uji dan dokumen di daftar plan. H-1 ditutup dengan body JSON `{code, message}` untuk `/cancel-pair` di kontrak.

