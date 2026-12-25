# Tasks: Ganti CodeQL Default setup menjadi Advanced setup, 7 bahasa

**Spec**: [spec.md](spec.md) | **Plan**: [plan.md](plan.md)

## Daftar Tugas

- [ ] **T001** Buat `.github/workflows/codeql.yml` PERSIS seperti blok YAML di tasks.md bagian Detail T001 (jangan ubah matriks, flag Gradle, atau komentar).
- [ ] **T002** Tambah paragraf CodeQL di `docs/branch-protection.md` tepat setelah paragraf Security di bagian "Required check: hanya yang selalu jalan".
- [ ] **T003** Validasi: YAML ter-parse dan matriks berisi tepat 7 bahasa (actions, go, javascript-typescript, python, rust, swift, java-kotlin).
- [ ] **T003b** [agent] Validasi YAML `.github/workflows/codeql.yml` ter-parse dengan benar dan matriks berisi tepat 7 bahasa.
- [ ] **T004** [PEMILIK REPO, bukan agent] Tekan "Switch to advanced", jalankan ulang workflow di PR, pastikan analyze (java-kotlin) lulus. Jika merah, laporkan log lengkapnya tanpa menebak perbaikan.

## Detail T001 — Buat codeql.yml

Berkas: `.github/workflows/codeql.yml`

Isi:

```yaml
name: CodeQL

# Advanced setup. Menggantikan Default setup karena Kotlin wajib dibangun
# (build-mode manual); `none` untuk java-kotlin hanya mendukung Java.
# Cakupan sama dengan Default setup sebelumnya (Actions, Go, JS/TS, Python,
# Rust, Swift) ditambah Kotlin. C sengaja tidak ada: satu-satunya berkasnya
# adalah header hasil generate UniFFI (opg_coreFFI.h).

on:
  push:
    branches: [main]
  pull_request:
    branches: [main]
  schedule:
    - cron: "17 3 * * 1" # tiap Senin 03:17 UTC

permissions:
  contents: read

concurrency:
  group: codeql-${{ github.ref }}
  cancel-in-progress: true

jobs:
  analyze:
    name: analyze (${{ matrix.language }})
    runs-on: ${{ matrix.runner }}
    permissions:
      contents: read
      actions: read
      security-events: write
      packages: read
    strategy:
      fail-fast: false
      matrix:
        include:
          - { language: actions, build-mode: none, runner: ubuntu-latest }
          - { language: go, build-mode: autobuild, runner: ubuntu-latest }
          - { language: javascript-typescript, build-mode: none, runner: ubuntu-latest }
          - { language: python, build-mode: none, runner: ubuntu-latest }
          - { language: rust, build-mode: none, runner: ubuntu-latest }
          # Swift tidak mendukung `none`; butuh macOS.
          - { language: swift, build-mode: autobuild, runner: macos-latest }
          - { language: java-kotlin, build-mode: manual, runner: ubuntu-latest }
    steps:
      - uses: actions/checkout@v4

      # JDK harus terpasang SEBELUM init agar build Gradle ikut terlacak.
      - uses: actions/setup-java@v4
        if: matrix.language == 'java-kotlin'
        with:
          distribution: temurin
          java-version: "17"

      - uses: github/codeql-action/init@v4
        with:
          languages: ${{ matrix.language }}
          build-mode: ${{ matrix.build-mode }}

      # Hanya kompilasi Kotlin. Tidak perlu build Rust/NDK: libopg_core.so cuma
      # dipaketkan saat assemble, sedangkan binding UniFFI dan tsnetshim.aar
      # sudah ada di repo. --no-daemon dan --no-build-cache wajib agar task
      # kompilasi benar-benar jalan dan terlacak CodeQL.
      - name: Build Kotlin
        if: matrix.build-mode == 'manual'
        working-directory: code/android-agent
        run: ./gradlew --no-daemon --no-build-cache compileDebugKotlin

      - uses: github/codeql-action/analyze@v4
        with:
          category: "/language:${{ matrix.language }}"
```

## Detail T002 — Paragraf di docs/branch-protection.md

Tambahkan tepat setelah paragraf Security di bagian "Required check: hanya yang selalu jalan":

```
CodeQL (.github/workflows/codeql.yml) memakai advanced setup dan juga sengaja tidak diwajibkan: hasilnya peringatan, bukan penghalang merge. Cakupan: Actions, Go, JS/TS, Python, Rust, Swift, dan Kotlin. Kotlin harus dibangun (build-mode: manual, ./gradlew compileDebugKotlin di code/android-agent) karena none untuk java-kotlin hanya menganalisis Java. Bila build Android berubah (versi AGP, modul baru, task generate binding), perbarui langkah itu. Bahasa baru tidak terdeteksi otomatis: tambahkan baris di matriks. C sengaja tidak dipindai karena satu-satunya berkasnya header hasil generate UniFFI. Spec: specs/032-codeql-advanced-setup/.
```

## Detail T003 — Validasi

- Verifikasi repo tetap publik (CodeQL dan runner macOS gratis hanya untuk repo publik).
- Parse YAML `.github/workflows/codeql.yml` (gunakan parser YAML, mis. Python `yaml.safe_load`).
- Hitung entri `matrix.include`. Harus tepat 7.
- Verifikasi bahasa: actions, go, javascript-typescript, python, rust, swift, java-kotlin.
- Verifikasi entri java-kotlin: `build-mode: manual`, `runner: ubuntu-latest`.
- Verifikasi step "Build Kotlin" ada dengan `working-directory: code/android-agent` dan `run: ./gradlew --no-daemon --no-build-cache compileDebugKotlin`.
- Verifikasi C tidak ada di matriks.

## Detail T004 — Tugas pemilik repo (bukan agent)

- Tekan "Switch to advanced" di GitHub (Settings → Security → CodeQL).
- Jalankan ulang workflow di PR.
- Pastikan analyze (java-kotlin) lulus.
- Jika merah: laporkan log lengkapnya tanpa menebak perbaikan.

## Catatan

- Jangan mengubah `.specify/memory/constitution.md` atau berkas konstitusi apa pun.
- Jangan mengubah setelan repo/GitHub (Default setup, ruleset, required check).
- Jangan menjadikan CodeQL required check.
- Jangan menambah file handoff, catatan, atau draf ke repo (Prinsip XIII).
- Jangan mengubah kode aplikasi.
- Hanya berkas yang boleh berubah: `specs/032-codeql-advanced-setup/*`, `.github/workflows/codeql.yml`, dan `docs/branch-protection.md`.
- Pelacakan T004: tugas pemilik repo (bukan agent). Tekan "Switch to advanced" di GitHub, jalankan ulang workflow di PR, pastikan analyze (java-kotlin) lulus. Agent tidak boleh melakukan T004.
