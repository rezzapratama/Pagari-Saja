# Tasks: Upgrade TLS Dashboard (014)

**Input**: Design documents from `specs/014-tiny-http-tls-upgrade/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/transport.md, quickstart.md

**Tests**: Konstitusi VI mewajibkan uji untuk logika inti. Setiap perubahan handshake disertai uji di crate desktop.

**Organization**: Tugas dikelompokkan menurut user story. Setiap story berdiri sendiri dan punya kriteria uji.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Bisa paralel (berkas berbeda, tanpa dependensi pada tugas belum selesai)
- **[Story]**: US1 sampai US3
- Setiap tugas menyebut path yang tepat

## Path Conventions

- Vendor TLS: `code/desktop-dashboard/src-tauri/vendor/tiny_http/`
- Crate desktop: `code/desktop-dashboard/src-tauri/`
- Uji desktop: `code/desktop-dashboard/src-tauri/src/` dan `code/desktop-dashboard/src-tauri/tests/`

---

## Phase 1: Setup

**Purpose**: Baseline bersih dan artefak spec tersimpan.

- [x] T001 Jalankan gerbang baseline di `code/desktop-dashboard/src-tauri`: `cargo fmt --all -- --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test`, dan `npm test` di `code/desktop-dashboard`. Catat hasil di `local/ai/memory/status.md`.
- [x] T002 Commit spec dan plan 014 di cabang `014-tiny-http-tls-upgrade` sebelum patch vendor, agar rollback mudah.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Dependensi TLS baru sebelum migrasi kode.

- [x] T003 Ubah `code/desktop-dashboard/src-tauri/vendor/tiny_http/Cargo.toml`: `rustls = { version = "0.23", default-features = false, features = ["std", "tls12", "ring"] }`, `rustls-pemfile = "2"`, tambah `rustls-pki-types = "1"`. Pertahankan `zeroize`.
- [x] T004 Perbarui `code/desktop-dashboard/src-tauri/vendor/tiny_http/PATCHES.md`: catat upgrade rustls 0.21.12 ke 0.23 dan alasannya.
- [x] T005 Segarkan `code/desktop-dashboard/src-tauri/Cargo.lock` dengan `cargo update -p rustls`. Pastikan tidak ada crate lain yang berubah versi tanpa alasan.

---

## Phase 3: User Story 1 - Transport tanpa advisory (P1)

**Goal**: Stack TLS dashboard memakai versi yang tidak punya advisory vulnerability.

**Independent Test**: `cargo audit` di crate desktop tidak melaporkan vulnerability untuk `rustls` dan `rustls-webpki`.

### Tests

- [x] T006 [P] [US1] Tulis uji handshake yang gagal dulu di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: 10 koneksi berturut-turut dengan CA uji harus berhasil, dan sertifikat server yang diterima klien harus sama pada setiap koneksi.

### Implementation

- [x] T007 [US1] Migrasikan `code/desktop-dashboard/src-tauri/vendor/tiny_http/src/ssl/rustls.rs`: `rustls_pemfile::certs()` untuk rantai, `rustls_pemfile::private_key()` untuk kunci, tipe `CertificateDer<'static>` dan `PrivateKeyDer<'static>`.
- [x] T008 [US1] Di berkas yang sama, ganti `ServerConfig::builder()` dan `with_safe_defaults()` dengan `ServerConfig::builder_with_provider(Arc::new(rustls::crypto::ring::default_provider()))` lalu `with_safe_default_protocol_versions()?`.
- [x] T009 [US1] Jalankan `cargo audit` di `code/desktop-dashboard/src-tauri`. Harus 0 vulnerability untuk `rustls` dan `rustls-webpki`. Catat warning unmaintained di `local/ai/memory/status.md`.
- [x] T009b [US1] Tambah uji di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: handshake gagal (klien tanpa CA tepercaya) memicu pesan alert. Pesan tidak boleh memuat isi private key, sesi, atau token pairing.

**Checkpoint**: US1 selesai saat uji T006 lulus dan audit bersih.

---

## Phase 4: User Story 2 - Perilaku koneksi tidak berubah (P1)

**Goal**: Sertifikat server yang disajikan tetap sama, pin lama tetap cocok, dan galat tidak menjadi panic.

**Independent Test**: Uji membandingkan sertifikat yang disajikan dengan berkas sumber, dan memastikan kunci yang tidak cocok menolak start.

### Tests

- [x] T010 [P] [US2] Tambah uji di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: sertifikat yang disajikan server identik dengan berkas sertifikat sumber pada 3 koneksi berturut-turut.
- [x] T011 [P] [US2] Tambah uji di berkas yang sama: sertifikat dengan kunci privat yang tidak cocok menghasilkan `Err` dari `RustlsContext::from_pem`, bukan panic.
- [x] T012 [P] [US2] Tambah uji di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: klien yang memakai CA lain gagal handshake pada 10 percobaan.

### Implementation

- [x] T013 [US2] Di `code/desktop-dashboard/src-tauri/vendor/tiny_http/src/ssl/rustls.rs`, ganti `expect()` pada kunci PKCS#8 dan RSA dengan propagasi `Err`.
- [x] T014 [US2] Jalankan uji pairing yang ada di `code/desktop-dashboard/src-tauri/src/pairing.rs`. Semua harus lulus tanpa perubahan kode aplikasi.
- [x] T014b [US2] Tambah uji bind di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: server HTTPS pada `("0.0.0.0", 0)` menerima koneksi dari `127.0.0.1` dan dari alamat LAN host, dan port yang dipakai sama dengan port yang dilaporkan server.
- [x] T015 [US2] Opsional bila emulator tersedia: jalankan `quickstart.md` langkah 6. Tanpa emulator, tandai belum diverifikasi. (Diverifikasi 2026-12-20: dashboard menampilkan perangkat lama `sdk_gphone64_arm64` Online, filter web aktif, tanpa pairing ulang.)

**Checkpoint**: US2 selesai saat T010-T012 lulus dan uji pairing tetap hijau.

---

## Phase 5: User Story 3 - Klien nakal tetap terbatas (P2)

**Goal**: Batas body, header, baris, dan waktu tidak hilang setelah migrasi.

**Independent Test**: Kirim body palsu, header berlebih, dan koneksi menggantung. Server tetap melayani koneksi sah.

### Tests

- [x] T016 [P] [US3] Tulis uji `tls_limits_forged_content_length` di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: `Content-Length` palsu tidak mengalokasikan seluruh ukuran yang diklaim.
- [x] T017 [P] [US3] Tulis uji `tls_limits_header_count` di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: lebih dari batas header ditolak dan koneksi ditutup.
- [x] T018 [P] [US3] Tulis uji `tls_limits_idle_timeout` di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`: klien idle melewati batas waktu ditutup, server tetap menerima koneksi berikutnya.
- [x] T019 [US3] Jalankan uji adversarial berurutan di `code/desktop-dashboard/src-tauri/tests/tls_handshake.rs`. Pastikan server hidup setelah ketiga serangan.

**Checkpoint**: US3 selesai saat T016-T019 lulus.

---

## Phase 6: Polish & Cross-Cutting

- [x] T020 Perbarui `code/desktop-dashboard/src-tauri/vendor/tiny_http/PATCHES.md` dengan daftar perubahan akhir.
- [x] T021 Jalankan semua gerbang: `cargo fmt --all -- --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test`, dan `npm test`.
- [x] T022 Jalankan seluruh skenario `code/desktop-dashboard/src-tauri` di `specs/014-tiny-http-tls-upgrade/quickstart.md` dan cocokkan tabel bukti SC-001 sampai SC-006.
- [x] T023 Perbarui `local/ai/memory/status.md` dan `local/ai/memory/FACTS.md` dengan hasil akhir.
- [x] T024 Commit patch vendor dan uji, lalu buka PR yang menautkan `specs/014-tiny-http-tls-upgrade/spec.md`.

---

## Dependencies

```text
T001 → T002 → T003 → T004 → T005
T005 → T006 → T007 → T008 → T009
T009 → T009b
T009 → T010, T011, T012 → T013 → T014 → T014b → T015
T009 → T016, T017, T018 → T019
T019 → T020 → T021 → T022 → T023 → T024
```

- US1 adalah prasyarat teknis US2 dan US3.
- US2 dan US3 bisa berjalan paralel setelah US1 selesai.

## Parallel Execution Examples

```text
# Setelah T009:
T010 (uji sertifikat) || T011 (uji kunci salah) || T012 (uji CA lain)
T016 (body palsu) || T017 (header berlebih) || T018 (idle timeout)
```

## Implementation Strategy

1. **MVP**: US1. Audit bersih dan handshake dasar berjalan.
2. **P1 lengkap**: US2. Pin lama tetap cocok. Ini wajib sebelum merge.
3. **P2**: US3. Batas sumber daya tetap terjaga.
4. **Polish**: dokumentasi, gerbang penuh, PR.

## Format Validation

Semua tugas memakai format `- [ ] TNNN [P?] [US?] Deskripsi dengan path`.

## Phase 7: Convergence

- [ ] T025 Tindak lanjuti RUSTSEC-2026-0620 (curve25519-dalek 4.1.3 lewat ed25519-dalek/spake2/x25519-dalek): naikkan ke >=5.1.0 saat dependensi pendukung siap, atau catat mitigasinya, di `code/opg-core/Cargo.toml` per audit SC-001 (partial)
