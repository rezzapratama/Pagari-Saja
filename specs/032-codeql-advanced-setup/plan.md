# Implementation Plan: Ganti CodeQL Default setup menjadi Advanced setup, 7 bahasa

**Branch**: `032-codeql-advanced-setup` | **Date**: 2026-12-25 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/032-codeql-advanced-setup/spec.md`

## Summary

Fitur ini mengganti CodeQL Default setup dengan Advanced setup melalui workflow `.github/workflows/codeql.yml` yang mencakup 7 bahasa: Actions, Go, JS/TS, Python, Rust, Swift, dan Kotlin. Kotlin dibangun secara manual dengan `./gradlew --no-daemon --no-build-cache compileDebugKotlin` di `code/android-agent`. C sengaja tidak dipindai karena satu-satunya berkasnya header hasil generate UniFFI. CodeQL bukan required check; hasilnya peringatan saja. Paragraf CodeQL ditambahkan ke `docs/branch-protection.md` setelah paragraf Security.

Tidak ada perubahan kode aplikasi. Semua perubahan berupa berkas workflow CI dan paragraf dokumentasi.

## Technical Context

**Language/Version**: GitHub Actions YAML workflow. Tidak ada perubahan bahasa pemrograman aplikasi.

**Primary Dependencies**: `actions/checkout@v4`, `actions/setup-java@v4` (untuk java-kotlin), `github/codeql-action/init@v4`, `github/codeql-action/analyze@v4`. Semua sudah tersedia di GitHub Marketplace, tidak perlu dependensi baru di repo.

**Storage**: Tidak ada perubahan skema atau format. Workflow CI hanya menulis hasil analisis ke security events GitHub.

**Testing**: T003 memvalidasi YAML ter-parse dan matriks berisi tepat 7 bahasa. T004 (pemilik repo) menjalankan workflow di PR dan memastikan analyze java-kotlin lulus.

**Target Platform**: Ubuntu-latest untuk 6 bahasa, macOS-latest untuk Swift.

**Project Type**: CI workflow GitHub Actions. Tidak ada perubahan crate Rust, Kotlin, atau kode aplikasi.

**Performance Goals**: Tidak ada target performa baru. Workflow berjalan pada push ke main, PR ke main, dan jadwal Senin 03:17 UTC.

**Constraints**: CodeQL bukan required check. Default setup dan workflow buatan sendiri tidak bisa hidup bersamaan. Repo harus tetap publik agar CodeQL dan runner macOS gratis.

**Scale/Scope**: Hanya 3 berkas yang boleh berubah: `specs/032-codeql-advanced-setup/*`, `.github/workflows/codeql.yml`, dan `docs/branch-protection.md`.

### Assumptions (dipindah dari spec.md)

- Pemilik repo (bukan agent) akan menekan "Switch to advanced" di GitHub setelah PR dibuat, lalu menjalankan ulang workflow di PR dan memastikan analyze (java-kotlin) lulus. T004 adalah tugas pemilik repo, bukan agent.
- Menekan "Switch to advanced" adalah tugas pemilik repo, bukan agent.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Tidak ada logika kebijakan, kripto, atau protokol yang disalin ke platform. Workflow CI hanya memanggil tools CodeQL yang sudah ada di GitHub. |
| II. Tanpa Server Developer | PASS | Tidak ada backend atau layanan baru. CodeQL berjalan di GitHub Actions, bukan server milik pengembang. |
| III. Local-First | PASS | Tidak ada data pengguna yang terlibat. Workflow CI hanya menganalisis kode sumber, tidak mengirim data ke luar. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport, kunci, atau payload terenkripsi. |
| V. Terbuka dan Dapat Diaudit | PASS | Keputusan CodeQL advanced setup dicatat di spec ini dan `docs/branch-protection.md`. Klaim keamanan dapat diuji melalui workflow. |
| VI. Test-First untuk Logika Inti | PASS | Tidak ada perubahan logika inti. T003 dan T004 adalah uji validasi workflow. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia baru. Workflow memakai `permissions: contents: read` dan tidak menempelkan nilai rahasia. |
| VIII. Kode Rapi dan Modular | PASS | Hanya menambahkan satu berkas workflow dan satu paragraf dokumen. Tidak ada abstraksi baru. |
| IX. Penanganan Galat Konsisten | PASS | Tidak ada perubahan penanganan galat aplikasi. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada perubahan wire, storage, JSON, atau UniFFI. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak mengubah batas crate, model transport, model penyimpanan, atau permukaan FFI. |
| XII. Pemisahan Folder Bertanggung Jawab | PASS | Perubahan hanya di `specs/032-codeql-advanced-setup`, `.github/workflows/codeql.yml`, dan `docs/branch-protection.md`. |
| XIII. Kebersihan Repositori | PASS | Hanya artefak spec dan rencana yang ditambahkan. Tidak ada file draf, handoff, atau catatan pribadi di repo. |

Tidak ada pelanggaran.

## Project Structure

### Documentation (this feature)

```text
specs/032-codeql-advanced-setup/
├── spec.md
├── plan.md
├── checklists/
│   └── requirements.md
└── tasks.md              # Dibuat oleh /speckit-tasks
```

### Source Code / Configuration (repository root)

```text
.github/workflows/codeql.yml    # Advanced setup, matriks 7 bahasa
docs/branch-protection.md       # Paragraf CodeQL ditambahkan setelah paragraf Security
```

## Design Decisions

- Advanced setup dipilih karena Kotlin wajib dibangun (build-mode manual); `none` untuk java-kotlin hanya mendukung Java.
- C sengaja tidak dipindai karena satu-satunya berkasnya header hasil generate UniFFI (`opg_coreFFI.h`), tanpa satu pun `.c`.
- CodeQL bukan required check; hasilnya peringatan, bukan penghalang merge. Required check tetap hanya `fmt · clippy · test`.
- Matriks berisi tepat 7 bahasa: actions, go, javascript-typescript, python, rust, swift, java-kotlin.
- Swift memakai `macos-latest` karena tidak mendukung `none`; butuh macOS.
- JDK 17 (temurin) dipasang sebelum init untuk java-kotlin agar build Gradle ikut terlacak.
- `--no-daemon` dan `--no-build-cache` wajib untuk task kompilasi Kotlin agar benar-benar jalan dan terlacak CodeQL.
- `fail-fast: false` agar satu bahasa gagal tidak menghentikan yang lain.
- Repo harus tetap publik agar CodeQL dan runner macOS gratis. Jika repo menjadi private, asumsi ini gugur.

## Validation Matrix

### SC-001: Matriks tepat 7 bahasa

| Bahasa | build-mode | Runner |
|---|---|---|
| actions | none | ubuntu-latest |
| go | autobuild | ubuntu-latest |
| javascript-typescript | none | ubuntu-latest |
| python | none | ubuntu-latest |
| rust | none | ubuntu-latest |
| swift | autobuild | macos-latest |
| java-kotlin | manual | ubuntu-latest |

Total: 7 bahasa.

### SC-003: C tidak dipindai

C tidak ada di matriks. Komentar di workflow menjelaskan alasan: satu-satunya berkas C adalah header hasil generate UniFFI.

### SC-004: CodeQL bukan required check

Workflow tidak terdaftar sebagai required check di ruleset `main`. Hasilnya peringatan saja.

### SC-006: 0 berkas kode aplikasi berubah

Daftar berkas PR: hanya `specs/032-codeql-advanced-setup/*`, `.github/workflows/codeql.yml`, dan `docs/branch-protection.md`.

## Phase 0: Research

Tidak ada riset eksternal diperlukan. Semua konfigurasi sudah tersedia di dokumentasi GitHub CodeQL.

## Phase 1: Design

Tidak ada desain arsitektur baru. Hanya konfigurasi workflow CI dan paragraf dokumen.

## Complexity Tracking

Prinsip VI (Test-First untuk Logika Inti): T003 (validasi YAML dan matriks 7 bahasa) dan T004 (uji workflow analyze java-kotlin oleh pemilik repo) adalah uji validasi workflow. Tidak ada perubahan logika inti aplikasi, jadi Prinsip VI terpenuhi melalui T003 dan T004 tanpa pelanggaran konstitusi.

### Catatan T004

T004 adalah tugas pemilik repo, bukan agent: menekan "Switch to advanced" di GitHub, menjalankan ulang workflow di PR, dan memastikan analyze (java-kotlin) lulus. Agent tidak boleh melakukan T004.
