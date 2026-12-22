# Implementation Plan: Batas Fitur Lanjutan

**Branch**: `026-batas-fitur-lanjutan` | **Date**: 2026-12-23 | **Spec**: [spec.md](spec.md)

## Summary

Menetapkan dan mencatat cakupan tiga kemampuan yang sudah ada: snapshot kamera (bukan live view), deteksi kata kunci dan klasifikasi gambar, serta blokir web per kategori dan daftar URL. Pekerjaan repo hanya menambah catatan keputusan dan memverifikasi uji yang ada. Tidak ada kode aplikasi baru.

## Technical Context

**Language/Version**: Rust 2021 (`opg-core`), Kotlin (Android), TypeScript (dashboard). Tidak ada perubahan bahasa.

**Primary Dependencies**: tidak ada dependensi baru.

**Storage**: tidak ada data baru.

**Testing**: `cargo test` di `opg-core`; `./gradlew testDebugUnitTest`; `npm test`. Uji yang ada menjadi bukti cakupan.

**Target Platform**: Android dan dashboard desktop.

**Project Type**: Multi-platform, perubahan dokumentasi.

**Performance Goals**: tidak berubah.

**Constraints**: Tanpa server developer. Tanpa pengiriman data ke pihak ketiga. Perluasan yang ditunda tidak boleh dijanjikan di UI.

**Scale/Scope**: Tiga keputusan cakupan.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Tidak ada logika baru. |
| II. Tanpa Server Developer | PASS | Keputusan menegaskan batas ini. |
| III. Local-First | PASS | Tidak berubah. |
| IV. Enkripsi End-to-End | PASS | Tidak berubah. |
| V. Terbuka dan Dapat Diaudit | PASS | Keputusan dicatat di `docs/decisions.md`. |
| VI. Test-First untuk Logika Inti | PASS | Tidak ada logika baru; uji yang ada dijalankan. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia. |
| VIII. Kode Rapi dan Modular | PASS | Hanya dokumentasi. |
| IX. Penanganan Galat Konsisten | PASS | Tidak berubah. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada kontrak yang berubah. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak ada perubahan arsitektur. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Dokumentasi di `docs/` dan `specs/`. |
| XIII. Kebersihan Repositori | PASS | Tidak ada artefak. |

Tidak ada pelanggaran.

## Project Structure

```text
docs/decisions.md              # catatan tiga keputusan cakupan
specs/026-batas-fitur-lanjutan/
├── plan.md
├── research.md
├── quickstart.md
└── tasks.md
```

**Structure Decision**: Tidak ada kontrak antarmuka baru. Keputusan dicatat sebagai ADR ringan di `docs/decisions.md`, sesuai kebiasaan proyek.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- Snapshot lebih dipilih daripada live video karena privasi, baterai, dan indikator yang sederhana.
- Kata kunci dan klasifikasi gambar dipertahankan karena menangkap jenis isi yang berbeda.
- Kategori dan daftar URL dipertahankan karena menangkap dua cara orang tua memblokir.
- Semua perluasan dicatat sebagai ditunda, bukan dihapus dari kemungkinan.

## Phase 0 / Phase 1

Keluaran: [research.md](research.md), [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
