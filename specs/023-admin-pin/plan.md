# Implementation Plan: PIN Admin Dashboard

**Branch**: `023-admin-pin` | **Date**: 2026-12-23 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/023-admin-pin/spec.md`

## Summary

Dashboard sudah punya frasa sandi lokal di `code/desktop-dashboard/src-tauri/src/lock.rs`: hash Argon2, layar kunci, reauth 120 detik, jeda berlipat, dan kode pemulihan. Fitur ini menutup celah antara perilaku itu dan kontrak spec: daftar perintah sensitif dilengkapi, status dan jeda dipastikan, serta uji kontrak ditambah. Tidak ada penyimpanan atau layanan baru.

## Technical Context

**Language/Version**: Rust 2021 (dashboard Tauri), TypeScript (UI).

**Primary Dependencies**: `argon2`, `serde`, `getrandom`, Tauri 2. Tidak ada dependensi baru.

**Storage**: berkas data dashboard yang ada, berisi hash Argon2 dan penghitung kegagalan. Tidak ada PIN asli.

**Testing**: `cargo test` dan `cargo clippy --all-targets -- -D warnings` di `code/desktop-dashboard/src-tauri`; `npm test` untuk UI.

**Target Platform**: Dashboard desktop Tauri (macOS, Linux, Windows).

**Project Type**: Desktop.

**Performance Goals**: Verifikasi PIN di bawah 1 detik pada perangkat biasa. Tidak ada target jaringan.

**Constraints**: Tanpa server developer. PIN hanya di dashboard. Tidak ada PIN asli di berkas atau log. Jeda tetap setelah restart.

**Scale/Scope**: Satu PIN per dashboard, satu pengguna.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Logika kunci dan daftar perintah di Rust dashboard; UI hanya memanggil perintah. |
| II. Tanpa Server Developer | PASS | Sepenuhnya lokal. |
| III. Local-First | PASS | Hash dan penghitung tinggal di komputer orang tua. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport. |
| V. Terbuka dan Dapat Diaudit | PASS | Kontrak di `specs/023-...`; uji di `lock.rs`. |
| VI. Test-First untuk Logika Inti | PASS | Uji Rust untuk daftar sensitif, jeda, pemulihan, dan kegagalan simpan. |
| VII. Tanpa Rahasia di Repositori | PASS | Hanya hash; tidak ada PIN di repo. |
| VIII. Kode Rapi dan Modular | PASS | Satu modul `lock.rs`; tanpa abstraksi baru. |
| IX. Penanganan Galat Konsisten | PASS | `Result<T, String>` di perintah Tauri; kegagalan simpan mengembalikan galat dan mempertahankan hash lama. |
| X. Kompatibilitas Terjaga | PASS | Bentuk berkas kunci tetap; field baru memakai default. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak ada perubahan batas crate atau model transport. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Perubahan di `code/desktop-dashboard` dan `specs/023-...`. |
| XIII. Kebersihan Repositori | PASS | Tidak ada artefak kerja. |

Tidak ada pelanggaran. Complexity Tracking tidak diisi.

## Project Structure

### Documentation (this feature)

```text
specs/023-admin-pin/
├── plan.md
├── research.md
├── quickstart.md
├── contracts/
│   └── dashboard-lock.md
└── tasks.md
```

### Source Code (repository root)

```text
code/desktop-dashboard/src-tauri/src/
├── lock.rs      # PIN, hash, jeda, reauth, kode pemulihan
├── lib.rs       # Perintah Tauri dan require_reauth
└── access.rs    # Klasifikasi perintah

code/desktop-dashboard/
├── index.html   # Layar kunci dan pengaturan PIN
└── src/main.ts  # Alur kunci, reauth, dan status
```

**Structure Decision**: Semua tanggung jawab sudah ada di `lock.rs` dan pemanggilnya. Pekerjaan hanya melengkapi daftar sensitif dan uji.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- PIN adalah frasa sandi bebas dengan minimum enam karakter; angka saja valid.
- Daftar perintah sensitif menjadi satu sumber kebenaran di `lock.rs`, dan uji memastikan setiap perintah yang mengubah kebijakan atau menghapus data terdaftar atau punya alasan tertulis.
- Kode pemulihan tetap jalur reset. Pasangan ulang tidak mereset PIN.
- Jeda berlipat ganda 30 detik sampai satu jam, tersimpan.

## Phase 0: Research

Keluaran: [research.md](research.md).

## Phase 1: Design

Keluaran: [contracts/dashboard-lock.md](contracts/dashboard-lock.md), [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada dependensi, layanan, atau berkas data baru.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
