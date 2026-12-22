# Tasks: Pairing QR, Aturan per Perangkat, dan Autentikasi Multi-Orang Tua

**Input**: Design documents from `specs/016-pairing-qr-multiparent/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`

**Tests**: Tes disertakan karena kontrak keamanan dan gerbang konstitusi mewajibkan `cargo test`, `npm test`, dan `testDebugUnitTest`.

**Organization**: Tugas dikelompokkan per user story agar setiap cerita dapat diuji sendiri.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel. Berkas berbeda, tanpa ketergantungan pada tugas yang belum selesai.
- **[Story]**: US1, US2, US3, atau US4.
- Setiap tugas menyebut path berkas lengkap.

## Path Conventions

- Inti Rust: `code/opg-core/src/`
- Transport: `code/opg-net/src/`
- Dashboard: `code/desktop-dashboard/`
- Android: `code/android-agent/app/src/main/java/org/openparentalguard/agent/`
- CLI: `code/opg-cli/src/main.rs`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Siapkan modul dan dependensi dasar.

- [x] T001 Buat kerangka modul `pairing_qr.rs`, `roles.rs`, `audit.rs`, dan `policy.rs`, lalu daftarkan di `code/opg-core/src/lib.rs`
- [x] T002 [P] Tambah dependensi CameraX dan `com.google.zxing:core` di `code/android-agent/app/build.gradle.kts` dan `code/android-agent/gradle/libs.versions.toml`
- [x] T003 [P] Daftarkan `QrScannerActivity` dan `uses-feature` kamera di `code/android-agent/app/src/main/AndroidManifest.xml`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Infrastruktur yang dipakai semua cerita.

**⚠️ CRITICAL**: Tidak ada user story yang dimulai sebelum fase ini selesai.

- [x] T004 [P] Implementasikan parse dan format URI `pagari://pair/1` dengan validasi `purpose` dan batas 512 byte di `code/opg-core/src/pairing_qr.rs`
- [x] T005 Tambah uji parser untuk seluruh contoh valid dan tidak valid dari kontrak di `code/opg-core/src/pairing_qr.rs`
- [x] T006 [P] Implementasikan record `ParentDevice`, `ParentGrant`, dan `PairingTicket` di `code/opg-core/src/storage/pairing_records.rs`
- [x] T007 [P] Implementasikan matriks peran `owner`, `admin`, `viewer` beserta ujinya di `code/opg-core/src/roles.rs`
- [x] T008 [P] Implementasikan penulis log audit dan model entri beserta ujinya di `code/opg-core/src/audit.rs`
- [x] T009 Expose perintah Tauri `get_pairing_info`, `new_pairing_code`, `list_paired_devices`, dan `accept_invite_uri` di `code/desktop-dashboard/src-tauri/src/lib.rs` dan `code/desktop-dashboard/src-tauri/src/pairing.rs`
- [x] T010 Regenerasi binding UniFFI Kotlin untuk `pairing_qr` di `code/android-agent/app/src/main/java/uniffi/opg_core/`

**Checkpoint**: Parser, penyimpanan, peran, audit, dan jembatan platform siap. Cerita dapat dimulai.

---

## Phase 3: User Story 1 - Pairing perangkat anak dengan QR (Priority: P1) 🎯 MVP

**Goal**: Orang tua menampilkan QR. Anak memindai atau mengetik manual. Anak terpasang dan muncul di dashboard dalam 3 detik.

**Independent Test**: Pasangkan satu perangkat anak dengan QR. Lalu ulangi dengan kamera ditolak. Keduanya berhasil atau memberi pesan yang benar.

- [x] T011 [US1] Tampilkan panel pairing anak: QR, kode 6 digit, alamat, port, dan tombol salin di `code/desktop-dashboard/index.html` dan `code/desktop-dashboard/src/pairing.ts`
- [x] T012 [US1] Tambah hitung mundur, tanda kedaluwarsa, dan tombol "Kode baru" tanpa putar otomatis di `code/desktop-dashboard/src/pairing.ts`
- [x] T013 [US1] Sembunyikan bagian remote sampai satu perangkat anak terpasang di `code/desktop-dashboard/index.html` dan `code/desktop-dashboard/src/main.ts`
- [x] T014 [US1] Segarkan daftar perangkat tiap 3 detik selama panel pairing terlihat di `code/desktop-dashboard/src/main.ts`
- [x] T015 [P] [US1] Buat `QrScannerActivity` dengan CameraX dan ZXing, termasuk izin ditolak dan jalur manual, di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/QrScannerActivity.kt`
- [x] T016 [US1] Tambah formulir nama perangkat: wajib, prefill model, 1-64 karakter, dan akhiran identitas saat nama ganda di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T017 [US1] Modelkan enam keadaan pairing dengan ikon, kata, warna, dan pesan galat di `code/android-agent/app/src/main/java/org/openparentalguard/agent/MainActivity.kt`
- [x] T018 [US1] Teruskan `purpose=child` dan nama perangkat dari `PairingClient` ke fungsi `opg-core` tanpa menyusun URI di Kotlin, lalu simpan kredensial hanya setelah berhasil di `code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/PairingClient.kt`
- [x] T019 [US1] Implementasikan siklus tiket: buat, tukar, kedaluwarsa, putar, dan lockout 5/60 detik, di `code/desktop-dashboard/src-tauri/src/pairing.rs`
- [x] T020 [US1] Tambah uji ujung-ke-ujung pairing Android di `code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/E2EPairingTest.kt`
- [x] T021 [US1] Tambah uji dashboard untuk format QR, hitung mundur, dan segar otomatis di `code/desktop-dashboard/src/pairing.test.ts`

**Checkpoint**: US1 berfungsi sendiri. MVP siap divalidasi dengan `quickstart.md` Skenario 1 sampai 3.

---

## Phase 4: User Story 2 - Aturan kebijakan per perangkat anak (Priority: P1)

**Goal**: Orang tua memberi aturan berbeda ke tiap anak. Anak hanya menerima aturannya sendiri.

**Independent Test**: Pasangkan dua anak. Blokir satu aplikasi untuk anak A. Periksa anak B tidak berubah.

- [x] T022 [US2] Implementasikan `PolicyProfile` dan versi compare-and-swap di `code/opg-core/src/policy.rs` beserta ujinya
- [x] T023 [US2] Terapkan kebijakan di perangkat anak, kirim ack versi, dan tolak versi harapan yang tidak cocok di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/`
- [x] T024 [US2] Tambah pemilih perangkat dan editor aturan per anak di `code/desktop-dashboard/index.html` dan `code/desktop-dashboard/src/main.ts`
- [x] T058 [US2] Migrasikan state satu perangkat ke skema 2: profil perangkat pertama, profil awal untuk perangkat lain, cadangan `migration_backup_v1`, dan idempoten di `code/opg-core/src/storage/migrate.rs`
- [x] T025 [US2] Kirim perubahan hanya ke anak yang dipilih di `code/desktop-dashboard/src-tauri/src/sync.rs`
- [x] T026 [US2] Tambah uji dua anak dengan dua aturan berbeda di `code/opg-core/src/policy.rs`
- [x] T049 [US2] Catat audit `policy_update` setelah setiap perubahan kebijakan di `code/opg-core/src/policy.rs`

**Checkpoint**: US1 dan US2 berfungsi sendiri dan bersama.

---

## Phase 5: User Story 3 - Perangkat orang tua kedua dengan peran (Priority: P2)

**Goal**: Pemilik mengundang orang tua kedua. Peran dipilih sebelum QR. Grant aktif setelah bukti kunci.

**Independent Test**: Undang satu dashboard penonton. Periksa penonton bisa melihat dan tidak bisa memblokir.

- [x] T027 [US3] Tambah pemilihan anak dan peran, lalu tampilkan QR undangan `purpose=parent`, di `code/desktop-dashboard/src/main.ts`
- [x] T028 [US3] Tambah input tempel URI dan manual host, port, kode di `code/desktop-dashboard/src/pairing.ts`
- [x] T029 [US3] Implementasikan amplop `pagari-invite-v1`: grant, alamat anak, port anak, fingerprint anak, dan verifikasi `child_id`, di `code/opg-core/src/pairing.rs`
- [x] T030 [US3] Implementasikan uji tantangan-tanggapan `pagari-parent-hello-v1` dan status `activated_at` di `code/opg-core/src/pairing.rs`
- [x] T031 [US3] Tegakkan matriks peran pada perintah Tauri di `code/desktop-dashboard/src-tauri/src/lib.rs`
- [x] T054 [US3] Implementasikan provisioning kredensial per perangkat orang tua: passphrase sendiri dan hash tersimpan lokal di `code/opg-core/src/roles.rs`
- [x] T055 [US3] Tambah uji kredensial per orang tua: hash tidak dikirim ke anak atau orang tua lain di `code/opg-core/src/roles.rs`
- [x] T056 [US3] Tambah uji matriks peran: penonton ditolak untuk blokir, pelepasan, peran, kredensial, dan pemulihan di `code/desktop-dashboard/src-tauri/src/lib.rs`
- [x] T032 [US3] Tambah uji amplop salah, kunci salah, dan nonce berulang di `code/opg-core/src/pairing.rs`
- [x] T043 [US3] Implementasikan pencabutan perangkat orang tua: verifikasi tanda tangan pemilik dan set `revoked_at` di `code/opg-core/src/pairing.rs`
- [x] T044 [US3] Tambah perintah Tauri dan dialog konfirmasi pencabutan di `code/desktop-dashboard/src-tauri/src/lib.rs` dan `code/desktop-dashboard/src/main.ts`
- [x] T045 [US3] Tambah uji perangkat tercabut tidak dapat mengirim perintah di `code/opg-core/src/pairing.rs`
- [x] T050 [US3] Catat audit `grant_create`, `grant_revoke`, dan `owner_recover` di `code/opg-core/src/pairing.rs`

**Checkpoint**: Undangan orang tua berjalan tanpa kamera di dashboard kedua.

---

## Phase 6: User Story 4 - Autentikasi ulang dan versi kebijakan (Priority: P2)

**Goal**: Aksi sensitif meminta passphrase ulang. Konflik versi ditolak dengan pesan jelas.

**Independent Test**: Lepas satu perangkat. Dashboard meminta passphrase. Dua dashboard mengubah kebijakan bersamaan. Satu ditolak.

- [x] T033 [US4] Tambah gerbang autentikasi ulang untuk pelepasan, daftar blokir, kredensial, peran, dan pemulihan di `code/desktop-dashboard/src-tauri/src/lock.rs`
- [x] T034 [US4] Kembalikan `conflict` dengan versi terbaru, lalu tampilkan muat ulang dan kirim ulang di `code/desktop-dashboard/src/main.ts`
- [x] T035 [US4] Implementasikan pelepasan dari dashboard saja: `opg-core` menyusun dan memvalidasi `pagari-release-v1`; Tauri mencatat audit global dan menghapus data perangkat setelah konfirmasi; Android menghapus data setelah konfirmasi dan kembali ke pairing dengan percobaan ulang, di `code/opg-core/src/pairing.rs`, `code/desktop-dashboard/src-tauri/src/pairing.rs`, dan `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/`
- [x] T036 [US4] Tambah uji re-auth dan konflik versi di `code/opg-core/src/policy.rs`
- [x] T053 [US4] Tambah uji pembersihan data anak: digest audit, konfirmasi sebelum hapus, dan percobaan ulang di `code/android-agent/app/src/test/`
- [x] T057 [US4] Tambah uji encode dan decode `pagari-release-v1` di `code/opg-core/src/pairing.rs`
- [x] T046 [US4] Implementasikan penukaran kode pemulihan sekali pakai, pengangkatan pemilik baru, dan pencabutan pemilik lama di `code/opg-core/src/pairing.rs`
- [x] T047 [US4] Tambah alur pemulihan di `code/desktop-dashboard/src/main.ts` dan `code/desktop-dashboard/index.html`
- [x] T048 [US4] Tambah uji kode pemulihan: sekali pakai, kode salah, dan pemilik lama dicabut di `code/opg-core/src/pairing.rs`
- [x] T051 [US4] Catat audit `reauth_fail` dan `release` di `code/desktop-dashboard/src-tauri/src/lock.rs` dan `code/opg-core/src/pairing.rs`

**Checkpoint**: Semua cerita berfungsi dengan kontrol akses yang utuh.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Penyelesaian lintas cerita.

- [x] T037 [P] Tambah perintah diagnosa tiket dan kebijakan di `code/opg-cli/src/main.rs`
- [x] T038 [P] Tambah uji migrasi dari state satu perangkat lama di `code/opg-core/src/storage/`
- [x] T039 [P] Perbarui komponen pairing dan keadaan di `DESIGN.md`
- [x] T040 [P] Catat istilah baku "Kode pairing", "Alamat", "Port", "Perangkat anak", dan "Dashboard orang tua" di `docs/GLOSSARY.md`
- [x] T041 Jalankan seluruh skenario `specs/016-pairing-qr-multiparent/quickstart.md` dan catat hasilnya
- [x] T042 Periksa tidak ada koneksi keluar ke penyedia identitas cloud selama pairing di `code/opg-net/`
- [x] T052 [P] Uji setiap jenis entri audit di `code/opg-core/src/audit.rs`
- [x] T059 Jalankan skenario quickstart 1-3 di emulator `opg_root_api36` dan catat hasilnya: pairing berhasil (token dan cert pin tersimpan, dashboard mencatat perangkat yang sama), kode terpakai ditolak ("× Code does not match"), input manual tetap dipakai saat izin kamera dicabut
- [x] T060 Jalankan skenario quickstart 4-9 (multi-orang tua, undangan penonton, pemulihan frasa sandi, autentikasi ulang, pelepasan, migrasi) — SELESAI SEBAGIAN: skenario 4, 6, 8, dan 9 diverifikasi manual di dashboard; skenario 5 dan 7 tidak bisa dijalankan di UI pada satu host dan dicakup uji otomatis. Rincian di catatan bawah.
  - Skenario 6 (manual, 2026-12-21): dialog reauth muncul untuk `create_recovery_code`; Batal menutup dialog dan aksi dibatalkan (`reauth_required`). Frasa sandi salah berulang menaikkan `failed_attempts` dan `locked_until` di `dashboard-lock.json` (30 dtk, lalu 60 dtk, lalu 120 dtk). Frasa sandi benar membuat kode pemulihan sekali-tampil.
  - Skenario 8 (sebagian manual): kode pemulihan `5D83-...` memulihkan akses dan mengganti frasa sandi; frasa sandi lama ditolak; kode yang sama tidak bisa dipakai lagi (panel pemulihan hilang). Bagian "perangkat penonton menjadi pemilik" dicakup uji `recover_owner` di `code/opg-core/src/pairing.rs`.
  - Skenario 9 (manual, level penyimpanan): basis data v1 dibuka dashboard; `user_version` dan `schema_version` menjadi 2; `migration_backup_v1` dibuat; record lama utuh di cadangan.
  - Skenario 4 (manual, 2026-12-22, dua emulator): emulator A (`emulator-5554`) dan B (`emulator-5556`) dipasangkan ke satu dashboard; dashboard menampilkan "2 terpasang" dengan kedua nama perangkat. Pemblokiran aplikasi `com.android.chrome` diterapkan saat filter perangkat diset ke EmulatorAm64 dan hanya muncul di daftar perangkat itu. Batas waktu `com.android.chrome` 60 menit/hari kemudian diatur untuk EmulatorB; daftar menampilkan "com.android.chrome — 60 mnt/hari". Pelepasan pasangan A berhasil setelah frasa sandi benar: `pairing.xml` A menjadi kosong, `dpm list-owners` A menjadi `no owners`, dan `released-devices.json` dashboard menjadi `{}` setelah laporan pelepasan diterima. EmulatorB tetap terpasang dengan batas waktunya.
  - Perbaikan dari skenario 4: laporan pelepasan dari perangkat yang sudah dilepas selalu dijawab 401 karena pemeriksaan identitas mencari perangkat di daftar aktif. `handle_release` (`code/desktop-dashboard/src-tauri/src/pairing.rs`) sekarang memeriksa identitas hanya bila perangkat masih terdaftar, lalu mengandalkan kecocokan kode pelepasan. Uji regresi: `release_report_is_accepted_after_the_device_is_unpaired`.
  - Skenario 5 dan 7: tidak bisa dijalankan di UI karena port pairing dashboard tetap `48219`, sehingga dua instance dashboard tidak bisa berjalan di satu host. Cakupan otomatis: matriks peran `access.rs`, uji konflik versi kebijakan di `code/opg-core/src/policy/`, dan `device_rules_override_is_per_device_and_persisted` (`sync.rs`).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Tanpa ketergantungan.
- **Foundational (Phase 2)**: Setelah Setup. Memblokir semua cerita.
- **US1 (Phase 3)**: Setelah Foundational.
- **US2 (Phase 4)**: Setelah Foundational. Bisa berjalan paralel dengan US1 pada berkas berbeda.
- **US3 (Phase 5)**: Setelah Foundational. Membutuhkan infrastruktur pairing dari US1 untuk uji ujung-ke-ujung.
- **US4 (Phase 6)**: Setelah US1. Membutuhkan daftar perangkat dan kanal kebijakan.
- **Polish (Phase 7)**: Setelah cerita yang diinginkan selesai.

### User Story Dependencies

- **US1 (P1)**: Tidak bergantung pada cerita lain.
- **US2 (P1)**: Tidak bergantung pada US1 untuk logika inti. Integrasi dashboard memakai perangkat dari US1. Migrasi T058 berjalan setelah model kebijakan T022 dan editor T024.
- **US3 (P2)**: Bergantung pada US1 untuk kanal pairing dan daftar perangkat.
- **US4 (P2)**: Bergantung pada US1 dan US2 untuk pelepasan dan konflik versi. Pemulihan (T046–T048) bergantung pada pencabutan (T043–T045).

### Within Each User Story

- Model dan parser sebelum layanan.
- Layanan sebelum perintah Tauri atau UI.
- Tes keamanan sebelum menandai cerita selesai.

### Parallel Opportunities

- T002 dan T003.
- T004, T006, T007, dan T008.
- T015 dapat berjalan bersama T019.
- US2 dan US1 dapat berjalan paralel pada berkas berbeda setelah Foundational.
- Semua tugas Polish bertanda [P] dapat berjalan bersama.

---

## Parallel Example: User Story 1

```bash
# Kamera Android dan siklus tiket dashboard menyentuh berkas berbeda:
Task: "Buat QrScannerActivity dengan CameraX dan ZXing di code/android-agent/app/src/main/java/org/openparentalguard/agent/pairing/QrScannerActivity.kt"
Task: "Implementasikan siklus tiket di code/desktop-dashboard/src-tauri/src/pairing.rs"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Selesaikan Setup dan Foundational.
2. Selesaikan US1.
3. Hentikan dan validasi dengan `quickstart.md` Skenario 1 sampai 3.
4. Demo bila siap.

### Incremental Delivery

1. US1: pairing anak.
2. US2: aturan per perangkat.
3. US3: orang tua kedua.
4. US4: re-auth dan konflik versi.
5. Polish.

---

## Notes

- [P] berarti berkas berbeda dan tanpa ketergantungan.
- T043–T059 ditambahkan setelah analisis. Urutan eksekusi mengikuti fase, bukan urutan nomor.
- T037, T039, dan T040 adalah tugas lintas-potong tanpa FR. Bukan fitur produk.
- Label [Story] memetakan tugas ke cerita.
- Jalankan `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test`, `npm test`, dan `./gradlew testDebugUnitTest assembleDebug` pada crate yang berubah.
- Setiap cerita harus lulus uji mandiri sebelum pindah prioritas.

## Phase 8: Convergence

- [x] T061 Tampilkan identitas orang tua (host, port, sidik jari sertifikat) dan minta persetujuan eksplisit sebelum menyimpan kredensial pairing di `MainActivity.kt` per FR-004 (partial)

## Phase 9: Convergence

- [x] T062 [P] Selaraskan akses penukaran kode pemulihan untuk penonton: penonton yang berhasil menukar kode menjadi pemilik dan pemilik lama dicabut, atau perbarui spec bila gerbang hanya-pemilik disengaja, di `code/desktop-dashboard/src-tauri/src/access.rs` dan `code/opg-core/src/roles.rs` per edge case penonton menukar kode pemulihan (contradicts)
- [x] T063 [P] Tegakkan tepat satu pemilik per perangkat anak saat undangan orang tua diberikan, atau dokumentasikan pengecualiannya, di `code/desktop-dashboard/src-tauri/src/pairing.rs` per FR-013 (partial)
- [x] T064 [P] Tolak alamat IPv6 link-local tanpa zone id dengan pesan alamat tidak lengkap di `code/opg-core/src/pairing_qr.rs` per edge case QR IPv6 link-local (missing)

