# Tasks: PIN Admin Dashboard

**Input**: Design documents from `specs/023-admin-pin/`

**Prerequisites**: plan.md, spec.md, research.md, contracts/

**Tests**: Uji Rust diminta oleh konstitusi VI untuk logika inti.

**Organization**: Dikelompokkan per user story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel.
- **[Story]**: US1, US2, US3.

## Phase 1: Setup

- [x] T001 Jalankan baseline dan catat: `cargo test` di `code/desktop-dashboard/src-tauri` dan `npm test` di `code/desktop-dashboard`.

## Phase 2: Foundational

- [x] T002 Tambah uji kontrak di `code/desktop-dashboard/src-tauri/src/lock.rs`: setiap perintah yang mengubah kebijakan, kredensial, atau menghapus data ada di `SENSITIVE_COMMANDS` atau ada di daftar pengecualian dengan komentar alasan.

## Phase 3: User Story 1 - Pasang PIN (P1)

**Goal**: PIN minimal enam karakter, dashboard mulai terkunci, dan PIN angka diterima.

**Independent Test**: Buat PIN `123456`, restart, lalu buka kunci.

- [x] T003 [P] [US1] Tambah uji di `lock.rs`: PIN angka enam karakter diterima, lima karakter ditolak, dan `create` kedua kali ditolak.
- [x] T004 [P] [US1] Selaraskan teks layar kunci di `code/desktop-dashboard/index.html` menjadi "PIN atau frasa sandi" tanpa mengubah nama perintah.

## Phase 4: User Story 2 - Tindakan sensitif (P1)

**Goal**: Semua perintah berbahaya meminta konfirmasi PIN segar.

**Independent Test**: Setiap perintah di FR-007 ditolak tanpa reauth, lalu berhasil setelah reauth.

- [x] T005 [US2] Tambah ke `SENSITIVE_COMMANDS` di `lock.rs`: `set_remote_config`, `set_downtime`, `set_time_limits`, `set_always_allowed`, `set_capability`, `set_keywords`, `set_call_rules`, `grant_app_exception`, `clear_app_exceptions`, `delete_all_records`, `import_state`, `set_zones`, `set_emergency_contact`, `set_retention_days`, `set_silent_mode`, `set_chat_evidence`, `wipe_chat_evidence`, `set_message_content_consent`, `set_remote_session_consent`, `dismiss_sos`, `write_records`, `prune_records`, `delete_domain_entry`, `clear_domain_history`.
- [x] T006 [US2] Pastikan setiap perintah di T005 memanggil `require_reauth` di `code/desktop-dashboard/src-tauri/src/lib.rs`; tambahkan bila belum.
- [x] T007 [US2] Tambah uji di `lib.rs` atau `lock.rs`: perintah sensitif tanpa konfirmasi segar menghasilkan `reauth_required`, dan konfirmasi berlaku 120 detik.

## Phase 5: User Story 3 - Ganti dan pulihkan (P2)

**Goal**: Ganti PIN butuh PIN lama; kode pemulihan sekali pakai.

**Independent Test**: Ganti PIN, lalu pulihkan dengan kode.

- [x] T008 [P] [US3] Tambah uji `change` meminta PIN lama dan PIN baru tidak tersimpan bila penyimpanan gagal (perluas uji yang ada di `lock.rs`).
- [x] T009 [P] [US3] Tambah uji kode pemulihan hanya berlaku sekali dan status pemulihan hilang setelah dipakai.

## Phase 6: Polish

- [x] T010 Jalankan ulang `cargo test`, `cargo clippy --all-targets -- -D warnings` dashboard, dan `npm test`.
- [x] T011 Jalankan `/speckit-analyze` lalu `/speckit-converge` untuk 023 dan catat sisa temuan.

## Dependencies

- T001 sebelum semua.
- T002 sebelum T005.
- T003/T004 setelah T001.
- T005 → T006 → T007.
- T008/T009 paralel.
- T010 setelah semua, lalu T011.

## Parallel Example

```text
T003 (uji PIN) || T004 (teks UI)
T005 (daftar sensitif) -> T006 (reauth) -> T007 (uji)
T008 (ganti) || T009 (pemulihan)
```

## Implementation Strategy

MVP = US1 + US2, karena keamanan tindakan sensitif adalah tujuan utama. US3 sudah hampir lengkap dan tinggal uji tambahan. Sebagian besar kode ada; pekerjaan adalah melengkapi daftar dan uji.

## Phase 7: Bukti Susulan (027)

- [x] T012 [P] [US2] Tunjuk uji jeda berlipat: `wrong_passphrases_lead_to_growing_waits`, `the_wait_is_capped_at_an_hour`, `a_restart_does_not_end_the_wait` di `lock.rs` (FR-004, SC-004).
- [x] T013 [P] [US2] Tunjuk uji allowlist: `only_the_lock_screen_commands_pass_while_locked` (FR-005).
- [x] T014 [P] [US3] Tunjuk uji berkas rusak dan hash: `a_corrupt_lock_file_never_becomes_a_first_run`, `the_file_holds_a_hash_not_the_passphrase` (FR-010, SC-003).
- [x] T015 [P] [US3] Tunjuk perintah `lock_status` di `lock.rs` untuk FR-012. Uji UI status ditunda (lihat `docs/decisions.md`).
