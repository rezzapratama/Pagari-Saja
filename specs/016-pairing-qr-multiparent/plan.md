# Implementation Plan: Pairing QR, Aturan per Perangkat, dan Autentikasi Multi-Orang Tua

**Branch**: `016-pairing-qr-multiparent` | **Date**: 2026-12-21 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/016-pairing-qr-multiparent/spec.md`

## Summary

Tiga penambahan pada alur yang sudah ada:

1. QR pairing satu arah. Dashboard menampilkan QR. Perangkat anak memindai QR dengan kamera. Dashboard orang tua kedua menerima URI yang sama lewat tempel atau input manual, tanpa kamera. Tiket tetap sekali pakai dan kedaluwarsa 10 menit. Input manual tetap ada.
2. Kebijakan per perangkat anak. Daftar blokir, daftar izin, batas waktu, dan downtime dikunci per identitas anak. Dashboard menampilkan pemilih perangkat.
3. Otorisasi banyak perangkat orang tua. Setiap perangkat orang tua punya kredensial sendiri dan peran per anak. Aksi sensitif minta passphrase ulang. Perubahan kebijakan memakai versi harapan (compare-and-swap).

Tanpa akun cloud. Tanpa verifikasi email. Tanpa login pihak ketiga.

## Technical Context

**Language/Version**: Rust 2021 (`opg-core`, `opg-net`, dashboard Tauri backend), Kotlin (agen Android), TypeScript (UI dashboard).

**Primary Dependencies**: `spake2` 0.4, `serde`, `argon2` 0.6, `tiny_http` + rustls, Tauri 2, `uqr` untuk render QR. Pemindai QR Android memakai CameraX + ZXing core. Semua gratis dan tanpa server developer.

**Storage**: `opg-core::storage::Storage` menyimpan record bernama (JSON) di direktori data. Dashboard menyimpan state Tauri di direktori data aplikasi. Tidak ada basis data baru.

**Testing**: `cargo test` dan `cargo clippy --all-targets -- -D warnings` untuk crate Rust yang berubah. `node --test src/*.test.ts` untuk UI dashboard. `./gradlew testDebugUnitTest` untuk agen Android.

**Target Platform**: Anak Android `minSdk 26`, `targetSdk 35`. Dashboard desktop Tauri (macOS, Linux, Windows).

**Project Type**: Multi-platform. Inti Rust bersama, aplikasi Android, dashboard desktop.

**Performance Goals**: Pairing QR selesai di bawah 30 detik untuk 90% percobaan. Perubahan kebijakan diterapkan di bawah 2 detik setelah perangkat online.

**Constraints**: Hanya LAN atau jaringan milik pengguna. Tanpa cloud. Tanpa akun berbayar. Kontrak lama harus tetap berjalan selama migrasi. Semua pesan kebijakan tetap terenkripsi end-to-end.

**Scale/Scope**: Asumsi awal 10 perangkat anak dan 5 perangkat orang tua per keluarga. Daftar tetap sederhana, tanpa pagination.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Parsing QR, kebijakan, peran, dan versi tinggal di `opg-core`. Android hanya kamera dan UI. Dashboard hanya UI dan panggilan Tauri. |
| II. Tanpa Server Developer | PASS | Tidak ada layanan baru. QR dan kebijakan berjalan di LAN. |
| III. Local-First | PASS | State tinggal di perangkat orang tua dan anak. Tidak ada sinkronisasi cloud. |
| IV. Enkripsi End-to-End | PASS | Perintah orang tua tetap memakai sesi terenkripsi yang ada. Tidak ada data kebijakan baru yang dikirim terbuka. |
| V. Terbuka dan Dapat Diaudit | PASS | Audit aktor, aksi, perangkat, waktu, hasil. Kode tetap MPL-2.0. |
| VI. Test-First untuk Logika Inti | PASS | Uji Rust untuk CAS versi, matriks peran, tiket sekali pakai, dan migrasi data. Uji Kotlin untuk parsing QR. |
| VII. Tanpa Rahasia di Repositori | PASS | Kode QR dibuat saat jalan. Tidak ada kunci atau kredensial di repo. |
| VIII. Kode Rapi dan Modular | PASS | Modul baru kecil: `pairing_qr`, `policy`, `roles`, `audit`. |
| IX. Penanganan Galat Konsisten | PASS | Galat baru masuk enum yang ada (`PairingError`, `StorageError`). Pesan bahasa Indonesia. |
| X. Kompatibilitas Terjaga | PASS | Kontrak lama tetap dilayani. Field baru aditif. Versi protokol naik jika ada perubahan yang memutus. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak ada perpindahan logika ke platform. Tidak ada crate baru. Skema record diperluas di dalam `Storage` yang ada, dengan migrasi dan rollback. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Perubahan di `code/opg-core`, `code/desktop-dashboard`, `code/android-agent`, dan `specs/016-...`. |
| XIII. Kebersihan Repositori | PASS | Artefak build tidak dikomit. |

Tidak ada pelanggaran. Bagian Complexity Tracking tidak diisi.

## Project Structure

### Documentation (this feature)

```text
specs/016-pairing-qr-multiparent/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
│   ├── pairing-qr.md
│   ├── parent-grant.md
│   └── policy-sync.md
└── tasks.md             # Phase 2 output (/speckit-tasks)
```

### Source Code (repository root)

```text
code/opg-core/src/
├── pairing.rs           # Tiket, peran, undangan orang tua, amplop grant, pencabutan, pemulihan, uji kunci
├── pairing_qr.rs        # Format dan parsing QR (BARU)
├── policy.rs            # Profil per perangkat, versi CAS (BARU)
├── roles.rs             # Matriks otorisasi peran (BARU)
├── audit.rs             # Catatan audit (BARU)
├── guardian.rs          # Kredensial dan kode pemulihan (diperluas)
└── storage/             # Record baru + migrasi

code/opg-net/
└── ...                  # Sinkronisasi kebijakan dengan versi harapan

code/desktop-dashboard/
├── src/
│   ├── pairing.ts       # Render QR, hitung mundur, tempel URI undangan, panggil perintah Rust
│   └── main.ts          # Pemilih perangkat, layar peran, re-auth, segar otomatis
└── src-tauri/src/
    ├── pairing.rs       # Undangan orang tua, tiket, lockout, panggil opg-core
    ├── sync.rs          # Kebijakan per perangkat
    ├── lock.rs          # Re-auth dan lockout
    └── lib.rs           # Perintah Tauri baru

code/android-agent/app/src/main/java/org/openparentalguard/agent/
├── pairing/
│   ├── PairingClient.kt
│   ├── PairingProtocol.kt
│   └── QrScannerActivity.kt   # CameraX + ZXing (BARU)
└── ...

code/opg-cli/src/main.rs   # Alat diagnosa tiket dan kebijakan
```

## Design Decisions

Rincian dan alternatif ada di [research.md](research.md). Ringkas:

- Format QR memakai URI berversi, bukan teks dua baris. Alasan: alamat IPv6 tidak ambigu, mudah divalidasi, dan dapat memuat versi.
- QR membawa `purpose`. QR `parent` menunjuk ke dashboard pemilik. Grant dikirim lewat kanal setelah tiket ditukar.
- Nama perangkat wajib diisi pengguna. Nama ganda dibedakan dengan akhiran identitas.
- Dashboard menampilkan hitung mundur. Saat kedaluwarsa, QR ditandai dan tombol "Kode baru" muncul. Kode tidak diputar otomatis.
- Daftar perangkat diperbarui paling lambat 3 detik setelah pairing berhasil selama panel terlihat.
- Jalur remote tersembunyi sampai satu perangkat anak berhasil dipasangkan secara lokal.
- Lockout pairing 5 percobaan salah per alamat sumber, 60 detik, sudah ada di `pairing.rs`. Spec kini mencatatnya.
- Perangkat anak tidak dapat melepas dirinya sendiri. Saat dilepas, data lokal anak dihapus dan aplikasi kembali ke layar pairing.
- Dashboard kedua tidak memakai kamera. Undangan diterima lewat tempel URI atau input manual host, port, dan kode.
- Setelah tiket undangan ditukar, dashboard mengirim grant, alamat anak, port anak, dan fingerprint anak dalam amplop `pagari-invite-v1`.
- Grant belum aktif sampai perangkat orang tua membuktikan kepemilikan kunci privat lewat uji tantangan-tanggapan ke anak.
- Audit pelepasan: anak mengirim `pagari-release-v1` dengan digest audit. Dashboard mencatat audit global sebelum menghapus data perangkat. Anak menghapus data setelah konfirmasi.
- Kotlin hanya meneruskan string ke `opg-core`. Penyusunan URI, payload pelepasan, dan verifikasi grant tetap di Rust.
- Biometrik ditunda. Passphrase tetap wajib untuk semua aksi sensitif.
- Setiap perangkat orang tua memakai passphrase sendiri. Hash disimpan lokal dan tidak dikirim ke anak atau orang tua lain.
- Parsing dan pembentukan QR tinggal di `opg-core`, diekspor ke Android dan dashboard. Satu implementasi.
- Perangkat anak menyimpan kumpulan kunci publik orang tua yang berwenang, bukan satu token dashboard.
- Undangan orang tua kedua ditandatangani pemilik. Anak memverifikasi tanda tangan sebelum menambah kunci.
- Versi kebijakan dinaikkan anak. Orang tua mengirim `expected_version` dan `request_id`.
- Data lama (daftar blokir global) dimigrasikan ke profil perangkat pertama. Cadangan dibuat sebelum migrasi.

## Phase 0: Research

Keluaran: [research.md](research.md). Semua NEEDS CLARIFICATION terselesaikan. Topik:

1. Pemindai QR Android tanpa layanan berbayar.
2. Format payload QR yang aman dan dapat berkembang.
3. Model kepercayaan banyak perangkat orang tua.
4. Compare-and-swap dan idempotensi kebijakan.
5. Migrasi skema record tanpa kehilangan data.
6. Cakupan biometrik: ditunda. Passphrase tetap wajib.

## Phase 1: Design

Keluaran: [data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada crate baru. Tidak ada perpindahan logika inti ke platform. Skema record diperluas dengan migrasi. Kontrak lama tetap dilayani.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
