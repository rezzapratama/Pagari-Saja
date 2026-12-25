# Implementation Plan: Tinjauan 6 Temuan CodeQL Belum Jelas (spec 033)

**Branch**: `033-codeql-review-temuan` | **Date**: 2026-12-25 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/033-codeql-review-temuan/spec.md`

## Summary

Fitur ini meninjau dan melaporkan klasifikasi 6 temuan CodeQL yang belum jelas (#4, #5, #6, #14, #15, #16) tanpa mengubah kode kripto. Hasilnya ditulis di `research.md` sebagai tabel klasifikasi dengan bukti `file:baris` dan catatan pemilik repo. Satu entri `docs/decisions.md` ditambahkan bila #4 diklasifikasikan disengaja (warisan). Tidak ada perubahan kode aplikasi, konstanta kripto, salt, panjang nonce, format penyimpanan, format kawat, atau antarmuka UniFFI. Tidak ada temuan yang ditutup oleh agent.

Tidak ada perubahan kode aplikasi. Semua perubahan berupa berkas spesifikasi dan satu paragraf dokumentasi.

## Technical Context

**Language/Version**: Rust (code/opg-core). Tidak ada perubahan bahasa pemrograman.

**Primary Dependencies**: `code/opg-core/src/storage/crypto.rs`, `code/opg-core/src/guardian.rs`, `code/opg-core/src/storage/export.rs`, `code/opg-core/src/storage/mod.rs`, `code/opg-core/src/storage/schema.rs`. Semua sudah ada di repo.

**Storage**: Tidak ada perubahan skema atau format. Hanya dokumentasi temuan CodeQL.

**Testing**: `cargo test --manifest-path code/opg-core/Cargo.toml` untuk memastikan tidak ada regresi. `/speckit.analyze` untuk konfirmasi 0 temuan HIGH.

**Target Platform**: Tidak ada perubahan platform.

**Project Type**: Dokumen spesifikasi dan penelitian keamanan. Tidak ada perubahan crate Rust, Kotlin, atau kode aplikasi.

**Performance Goals**: Tidak ada target performa baru.

**Constraints**: CodeQL bukan required check. Tidak ada push langsung ke main. Tidak ada perubahan konstitusi. Hanya berkas yang boleh berubah: `specs/033-codeql-review-temuan/*`, `docs/decisions.md` (satu entri).

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Tidak ada logika kebijakan, kripto, atau protokol yang disalin ke platform. Hanya tinjauan kode yang sudah ada. |
| II. Tanpa Server Developer | PASS | Tidak ada backend atau layanan baru. |
| III. Local-First | PASS | Tidak ada data pengguna yang terlibat. Hanya menganalisis kode sumber lokal. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport, kunci, atau payload terenkripsi. |
| V. Terbuka dan Dapat Diaudit | PASS | Keputusan tinjauan CodeQL dicatat di `research.md` dan `docs/decisions.md`. Klaim dapat diuji melalui bukti kode. |
| VI. Test-First untuk Logika Inti | PASS | Tidak ada perubahan logika inti. Bila ada perubahan #6, uji gagal ditulis dulu. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia baru. Tidak ada nilai rahasia ditempel. |
| VIII. Kode Rapi dan Modular | PASS | Hanya menambahkan berkas spesifikasi dan satu paragraf dokumen. Tidak ada abstraksi baru. |
| IX. Penanganan Galat Konsisten | PASS | Tidak ada perubahan penanganan galat aplikasi. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada perubahan format penyimpanan, format kawat, atau UniFFI. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak mengubah batas crate, model transport, model penyimpanan, atau permukaan FFI. |
| XII. Pemisahan Folder Bertanggung Jawab | PASS | Perubahan hanya di `specs/033-codeql-review-temuan` dan `docs/decisions.md`. |
| XIII. Kebersihan Repositori | PASS | Hanya artefak spec dan rencana yang ditambahkan. Tidak ada file draf, handoff, atau catatan pribadi di repo. |

Tidak ada pelanggaran.

## Project Structure

### Documentation (this feature)

```text
specs/033-codeql-review-temuan/
├── spec.md
├── plan.md
├── checklists/
│   └── requirements.md
├── research.md           # Hasil tinjauan 6 temuan CodeQL
└── tasks.md              # Dibuat oleh /speckit-tasks
```

### Source Code / Configuration (repository root)

```text
docs/decisions.md         # Satu entri bila #4 disengaja (warisan)
```

## Design Decisions

- Tidak ada perubahan kode; hanya tinjauan dan pelaporan temuan CodeQL.
- Klasifikasi berdasarkan inspeksi kode langsung, bukan sekadar nomor baris.
- #4 disengaja (warisan): database baru pakai salt per-database, database lama pakai salt tetap untuk kompatibilitas mundur.
- #5 dan #16 false positive: buffer diisi OsRng, bukan nilai tetap.
- #14 dan #15 false positive: berada di dalam kode uji `#[cfg(test)]`.
- #6 false positive: `derive` tidak gagal pada praktiknya, hash nol tidak tersimpan, tidak ada kode yang lolos verifikasi terhadap hash nol.

## Validation Matrix

### SC-001 s.d. SC-007: Tabel klasifikasi 6 temuan

| Temuan | Klasifikasi | Lokasi | Bukti |
|---|---|---|---|
| #4 | disengaja (warisan) | crypto.rs:21, mod.rs:48-49 | Salt tetap hanya saat kdf_salt None (database lama) |
| #5 | false positive (buffer diisi OsRng) | guardian.rs:52-53 | OsRng.fill_bytes(&mut salt) |
| #14 | false positive (kode tes) | crypto.rs:207 | Dalam #[cfg(test)] mod tests |
| #15 | false positive (kode tes) | crypto.rs:217 | Dalam #[cfg(test)] mod tests |
| #16 | false positive (buffer diisi OsRng) | export.rs:77-78 | OsRng.fill_bytes(&mut salt) |
| #6 | false positive (tidak bisa terjadi) | guardian.rs:98 | derive selalu sukses untuk code+salt valid |

### SC-008: Tidak ada perubahan kripto

Tidak ada konstanta kripto, salt, panjang nonce, format penyimpanan, format kawat, atau antarmuka UniFFI yang diubah.

### SC-009: cargo test lulus

Divalidasi dengan `cargo test --manifest-path code/opg-core/Cargo.toml`.

### SC-010: /speckit.analyze 0 HIGH

Divalidasi dengan menjalankan `/speckit.analyze`.

## Phase 0: Research

Selesai: kode di `code/opg-core/src/storage/crypto.rs`, `code/opg-core/src/guardian.rs`, `code/opg-core/src/storage/export.rs`, `code/opg-core/src/storage/mod.rs`, dan `code/opg-core/src/storage/schema.rs` sudah dibaca dan dianalisis.

## Phase 1: Design

Tidak ada desain arsitektur baru. Hanya dokumentasi temuan CodeQL.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi. Semua prinsip terpenuhi.
