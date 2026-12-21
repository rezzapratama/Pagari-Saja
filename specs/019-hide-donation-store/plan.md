# Implementation Plan: Sembunyikan Donasi di Build Toko

**Branch**: `019-hide-donation-store` | **Date**: 2026-12-22 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/019-hide-donation-store/spec.md`

## Summary

Pisahkan build toko dari build internal. Android memakai build type `store` dengan `BuildConfig.SHOW_DONATION = false`. iOS memakai define `STORE_BUILD` yang diaktifkan dari environment `PAGARI_STORE_BUILD=1`. Build biasa tetap menampilkan donasi. Dashboard tidak berubah. Tidak ada dependensi baru dan tidak ada perubahan inti Rust.

## Technical Context

**Language/Version**: Kotlin (Android, JDK 17, minSdk 26, targetSdk 35); Swift 6 (iOS 17+, macOS 14+, swift-tools 6.0); TypeScript (dashboard); Rust 2021 (tidak berubah)

**Primary Dependencies**: Android Gradle Plugin, SwiftPM, xtool, Tauri 2. Tanpa dependensi baru.

**Storage**: Tidak ada.

**Testing**: JUnit4 (Android), XCTest via `swift test` (iOS), `node --test` (dashboard), inspeksi artefak build

**Target Platform**: Android 8.0+, iOS 17+, desktop Tauri

**Project Type**: aplikasi multi-platform dengan inti Rust bersama

**Performance Goals**: Tidak berubah. Flag dibaca saat build atau saat kompilasi.

**Constraints**: Build toko harus eksplisit. Build debug dan sideload tidak berubah. Tanpa data pengguna baru. Tanpa SDK baru.

**Scale/Scope**: 2 build type Android, 1 define iOS, 0 perubahan dashboard.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Status | Bukti |
|---|---|---|
| I. Inti Bersama, Shim Tipis | LULUS | Hanya konfigurasi build dan UI. `opg-core` tidak berubah. |
| II. Tanpa Server Developer | LULUS | Tidak ada layanan baru. |
| III. Local-First | LULUS | Tidak ada data pengguna yang dikirim. |
| IV. Enkripsi End-to-End | LULUS | Tidak mengubah transport atau penyimpanan. |
| V. Terbuka dan Dapat Diaudit | LULUS | Perintah build dan hasil verifikasi tercatat. |
| VI. Test-First untuk Logika Inti | LULUS | Tidak ada logika inti baru. Gerbang uji yang ada tetap berlaku. |
| VII. Tanpa Rahasia di Repositori | LULUS | Tidak ada kredensial baru. |

Tidak ada pelanggaran.

## Project Structure

### Documentation (this feature)

```text
specs/019-hide-donation-store/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── store-build.md
├── checklists/
│   └── requirements.md
└── tasks.md             # Dibuat oleh /speckit-tasks
```

### Source Code (repository root)

```text
code/
├── android-agent/app/
│   ├── build.gradle.kts                         # Build type store + BuildConfig
│   └── src/main/java/org/openparentalguard/agent/
│       └── MainActivity.kt                      # Tombol donasi dijaga flag
└── ios-agent/Pagari/
    ├── Package.swift                           # Define STORE_BUILD dari environment
    └── Sources/Pagari/
        ├── HelpView.swift                      # Baris donasi dijaga #if
        ├── DonationLinks.swift                 # Isi dijaga #if
        └── DonationView.swift                  # Isi dijaga #if
```

**Structure Decision**: Tidak ada modul baru. Perubahan tersebar di konfigurasi build dan titik tampil donasi yang sudah ada.

## Complexity Tracking

Tidak ada pelanggaran konstitusi.
