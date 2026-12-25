# Feature Specification: Ganti CodeQL Default setup menjadi Advanced setup, 7 bahasa

**Feature Branch**: `032-codeql-advanced-setup`

**Created**: 2026-12-25

**Status**: Draft

**Input**: Ganti CodeQL Default setup menjadi Advanced setup, 7 bahasa (Actions, Go, JS/TS, Python, Rust, Swift, Kotlin). Kerjakan lewat alur speckit repo ini: specify, plan, tasks, implement.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pemilik repo melihat workflow CodeQL Advanced setup mencakup 7 bahasa (Priority: P1)

Pemilik repo membuka `.github/workflows/codeql.yml`. Workflow memakai advanced setup dengan matriks 7 bahasa. Cakupan: Actions, Go, JS/TS, Python, Rust, Swift, dan Kotlin. Kotlin dibangun secara manual dengan Gradle di code/android-agent. C tidak dipindai. CodeQL hasilnya peringatan, bukan penghalang merge.

**Why priority**: Ini inti fitur. Tanpa advanced setup, Kotlin tidak bisa dicakupi karena build-mode `none` untuk java-kotlin hanya menganalisis Java.

**Independent Test**: Buka `.github/workflows/codeql.yml`, hitung entri matriks language. Harus tepat 7: actions, go, javascript-typescript, python, rust, swift, java-kotlin.

**Acceptance Scenarios**:

1. **Given** workflow CodeQL dibuka, **When** matriks language dihitung, **Then** tepat 7 bahasa terdaftar.
2. **Given** entri java-kotlin dibaca, **When** build-mode dicek, **Then** bernilai manual dengan langkah `./gradlew --no-daemon --no-build-cache compileDebugKotlin` di code/android-agent.
3. **Given** entri C tidak ada, **When** alasan dicari, **Then** komentar menyebut C sengaja tidak dipindai karena satu-satunya berkasnya header hasil generate UniFFI.

### User Story 2 - PR tidak mengubah kode aplikasi dan CodeQL bukan required check (Priority: P1)

Reviewer membuka PR. Jenis perubahan adalah CI keamanan (CodeQL). Tidak ada berkas kode aplikasi yang berubah. CodeQL tidak terdaftar sebagai required check; hasilnya peringatan saja.

**Why priority**: Prinsip FR-012 spec 027 dan keputusan proteksi main: PR ini tidak boleh mengubah kode aplikasi, dan CodeQL tidak boleh jadi required check.

**Independent Test**: Buka daftar berkas yang berubah di PR. Harus hanya `specs/032-codeql-advanced-setup/*`, `.github/workflows/codeql.yml`, dan `docs/branch-protection.md`.

**Acceptance Scenarios**:

1. **Given** daftar berkas PR dibuka, **When** berkas kode aplikasi dicari, **Then** 0 berkas kode aplikasi berubah.
2. **Given** required check di repo dicek, **When** CodeQL dicari, **Then** CodeQL tidak terdaftar sebagai required check.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Berkas workflow `.github/workflows/codeql.yml` MUST dibuat dengan advanced setup dan matriks tepat 7 bahasa: actions, go, javascript-typescript, python, rust, swift, java-kotlin.
- **FR-002**: Entri java-kotlin MUST memakai `build-mode: manual` dan menjalankan `./gradlew --no-daemon --no-build-cache compileDebugKotlin` di `code/android-agent`.
- **FR-003**: C MUST NOT ada di matriks. Komentar dalam workflow MUST menjelaskan C sengaja tidak dipindai karena satu-satunya berkasnya header hasil generate UniFFI (`opg_coreFFI.h`).
- **FR-004**: CodeQL MUST NOT menjadi required check. Hasilnya peringatan, bukan penghalang merge. Required check tetap hanya `fmt · clippy · test`.
- **FR-005**: Paragraf CodeQL MUST ditambahkan ke `docs/branch-protection.md` tepat setelah paragraf Security di bagian "Required check: hanya yang selalu jalan".
- **FR-006**: PR MUST dibuka ke main. Tidak ada push langsung ke main.
- **FR-007**: 0 berkas kode aplikasi MAYA berubah di PR.
- **FR-008**: `/speckit.analyze` MUST dijalankan sebelum PR dibuka, target 0 temuan HIGH.

### Key Entities *(include if feature involves data)*

- **Workflow CodeQL**: berkas `.github/workflows/codeql.yml` dengan advanced setup, matriks 7 bahasa, dan langkah build Kotlin manual.
- **Paragraf dokumen**: paragraf CodeQL dalam `docs/branch-protection.md` bagian required check.
- **PR**: pull request ke main dengan template bahasa Indonesia, jenis perubahan "Lainnya: CI keamanan (CodeQL)".

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Matriks workflow CodeQL berisi tepat 7 bahasa: actions, go, javascript-typescript, python, rust, swift, java-kotlin.
- **SC-002**: Entri java-kotlin memakai build-mode manual dengan perintah Gradle yang benar di code/android-agent.
- **SC-003**: C tidak ada di matriks workflow; komentar penjelasan tersedia.
- **SC-004**: CodeQL tidak terdaftar sebagai required check; hasilnya peringatan saja.
- **SC-005**: Paragraf CodeQL ditambahkan ke docs/branch-protection.md setelah paragraf Security.
- **SC-006**: 0 berkas kode aplikasi berubah di PR.
- **SC-007**: `/speckit.analyze` selesai dengan 0 temuan HIGH sebelum PR dibuka.

## Assumptions

- Build Kotlin dengan `./gradlew --no-daemon --no-build-cache compileDebugKotlin` di code/android-agent belum terbukti sampai workflow dijalankan sekali. Catat sebagai asumsi yang harus diverifikasi.
- Repo tetap publik. CodeQL dan runner macOS (untuk Swift) gratis hanya selama repo publik. Syarat ini terkait dengan aturan "tanpa akun berbayar". Jika repo menjadi private, asumsi ini gugur.
- Default setup dan workflow CodeQL buatan sendiri tidak bisa hidup bersamaan.
