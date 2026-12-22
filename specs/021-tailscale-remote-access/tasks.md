# Tasks: Akses Jarak Jauh Tailscale

**Input**: Design documents from `specs/021-tailscale-remote-access/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Diuji dengan uji otomatis yang ada (JVM, Rust, Node). Uji tailnet nyata butuh perangkat.

**Organization**: Dikelompokkan per user story agar tiap bagian dapat diuji sendiri.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda, tanpa ketergantungan)
- **[Story]**: US1, US2, US3

## Phase 1: Setup

- [x] T001 Jalankan baseline uji dan catat hasilnya: `./gradlew testDebugUnitTest` di `code/android-agent`, `cargo test` di `code/desktop-dashboard/src-tauri`, dan `npm test` di `code/desktop-dashboard`.

## Phase 2: Foundational

- [x] T002 [P] Perbarui `docs/platform-notes.md`: Tailscale opsional sudah ada di agen Android (node disematkan), dashboard memakai klien Tailscale resmi; hapus kerangka "MVP LAN-only / Later".

## Phase 3: User Story 1 - Orang tua menyiapkan akses jarak jauh (P1)

**Goal**: Host dan auth key dapat disimpan dengan aman, kunci tidak pernah tampil lagi, dan konfigurasi dapat dihapus.

**Independent Test**: Isi host + kunci di dashboard, buka ulang form, lalu hapus konfigurasi.

- [x] T003 [P] [US1] Ekstrak aturan gabung konfigurasi ke fungsi murni `merge_remote_config(current, host, key)` di `code/desktop-dashboard/src-tauri/src/pairing.rs`, pakai dari `set_remote_config` di `code/desktop-dashboard/src-tauri/src/lib.rs`.
- [x] T004 [P] [US1] Tambah uji Rust `remote_config_merge_rules` di modul tests `code/desktop-dashboard/src-tauri/src/pairing.rs`: host kosong menghapus, kunci kosong mempertahankan kunci lama, host+kunci baru menimpa.
- [x] T005 [US1] Tambah uji Rust `pairing_info_never_exposes_the_key` di `code/desktop-dashboard/src-tauri/src/lib.rs`: `remote_has_key` benar dan payload tidak memuat kunci.
- [x] T006 [P] [US1] Perbarui `docs/tailscale-acl.md`: node ponsel disematkan di aplikasi Pagari (tanpa aplikasi Tailscale di ponsel), dashboard memakai klien resmi.

## Phase 4: User Story 2 - Ponsel memakai jalur jarak jauh saat LAN gagal (P2)

**Goal**: Pemicu, idle, offline, dan backoff berperilaku persis seperti kontrak.

**Independent Test**: Uji JVM supervisor untuk kombinasi tepi.

- [x] T007 [P] [US2] Uji `urgent offline` sudah tercakup `offline starts nothing` dan `offline stops a running node at once` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteSupervisorTest.kt`.
- [x] T008 [P] [US2] Tambah uji `backoff caps at five minutes` di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteSupervisorTest.kt`.
- [ ] T009 [US2] (butuh perangkat) Jalankan skenario uji perangkat: di luar LAN, SOS, dan idle 5 menit. Tetap terbuka sampai perangkat tersedia.

## Phase 5: User Story 3 - Kunci dan state aman (P3)

**Goal**: Tidak ada rahasia di log atau berkas polos; unpair menghapus semuanya.

**Independent Test**: Pemeriksaan statis log dan uji perangkat unpair.

- [x] T010 [P] [US3] Periksa semua pemakaian `authKey`/`remote_authkey` tidak masuk log, dan catat hasil pemeriksaan di `specs/021-tailscale-remote-access/quickstart.md`.
- [x] T011 [P] [US3] Perbarui `code/remote/tsnetshim/README.md`: catatan patch `netmon` konsisten dengan `SetNetworkUp` yang dipanggil agen sebelum start.
- [ ] T012 [US3] (butuh perangkat) Uji perangkat: lepas pasangan menghapus `remote-node` dan `remote-authkey` (butuh perangkat).

## Phase 6: Polish

- [x] T013 Jalankan ulang tiga suite uji dan `cargo clippy --all-targets -- -D warnings`; pastikan hijau.
- [x] T014 Jalankan `/speckit-converge` untuk 021 dan catat sisa temuan.

## Dependencies

- T001 selesai sebelum semua task.
- T002 tidak bergantung pada kode.
- US1: T003 → T004; T005, T006 paralel.
- US2: T007, T008 paralel; T009 setelah keduanya.
- US3: T010, T011 paralel; T012 perangkat.
- T013 dan T014 setelah US1–US3.

## Parallel Example

```text
# Setelah T003:
T004 (pairing.rs tests) || T005 (lib.rs tests) || T006 (docs)
T007 (supervisor test) || T008 (supervisor test)
T010 (log audit) || T011 (shim README)
```

## Implementation Strategy

MVP = US1 (konfigurasi aman). US2 sudah hampir lengkap; tinggal uji tepi. US3 sebagian butuh perangkat. Uji tailnet nyata dan penghapusan state saat unpair tidak dapat dijalankan di mesin ini.

## Phase 7: Convergence

- [x] T015 [US1] Validasi host jarak jauh sebelum dipakai: tambah helper murni `remoteHostValid` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RemoteHost.kt`, pakai di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`, dan uji JVM di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/RemoteHostTest.kt` (partial, data-model: aturan host)
- [x] T016 [US3] Ganti langkah verifikasi `nc` dari ponsel dengan langkah yang dapat dijalankan pengguna di `docs/tailscale-acl.md` (partial, AC verifikasi)

## Phase 8: Convergence

- [x] T017 CRITICAL Jalankan `./gradlew assembleDebug` di `code/android-agent` dan catat hasilnya, karena gerbang Android wajib konstitusi VI belum tercakup T013 (missing).
- [x] T018 Ekstrak predikat murni kelayakan retry jarak jauh dari `SyncClient` ke `RemotePath.kt` (LAN gagal, node menyala, host valid, token/port/pin ada), pakai kembali di `SyncClient`, dan tambah uji JVM `RemotePathTest` untuk semua kombinasi tepi (partial, FR-008).
- [x] T019 Tambah pemeriksaan otomatis anti-kebocoran auth key: skrip `code/scripts/check-authkey-logging.sh` yang memindai panggilan `Log.*` di `code/android-agent` untuk `authKey`/`remote_authkey`, pasang sebagai langkah `.github/workflows/security.yml`, dan buktikan skrip menangkap kasus positif serta lolos kasus negatif (partial, SC-004).

## Catatan cakupan uji yang sudah ada

- FR-004: `RemoteNode` memakai fake TUN dari tsnet; `VpnService` hanya dipakai `WebFilterService` dan alur consent, bukan node jarak jauh.
- FR-009/SC-005: `TlsPinningTest.sync_is_refused_until_a_cert_is_pinned` dan `pinning_refuses_a_plain_http_connection` di `code/android-agent/app/src/test`.
- FR-013: `sync.rs` menolak token kosong atau tak terpasang; uji `token_parsed_from_query`, `missing_token_is_none`, dan penolakan `set_device_rules` untuk token tak dikenal.
