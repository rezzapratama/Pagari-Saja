# Implementation Plan: Menu Bantuan, Laporan Masalah, dan Bahasa

**Branch**: `017-help-report-menu` | **Date**: 2026-12-22 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/017-help-report-menu/spec.md`

## Summary

Pengguna dapat melaporkan masalah lewat email dari Android, iOS, dan dashboard. Laporan berisi diagnostik otomatis yang diredaksi, ditampilkan di pratinjau, dan dapat dihapus per field. Ketiga app juga mendapat pemilih bahasa Indonesia, Inggris, dan Melayu Malaysia. Penyusunan teks laporan dan aturan redaksi tinggal di `opg-core` sebagai logika bersama. Shim platform hanya mengumpulkan data perangkat, menyimpan preferensi bahasa, dan membuka app email.

## Technical Context

**Language/Version**: Kotlin (Android, JDK 17, minSdk 26, targetSdk 35); Swift (iOS 17+, macOS 14+, swift-tools 6.0, target `PolicyCore` memakai mode bahasa Swift 5); TypeScript (UI dashboard); Rust 2021 (`opg-core` dan perintah Tauri)

**Primary Dependencies**: AndroidX AppCompat/Core, SwiftUI, Tauri 2, UniFFI `opg-core`. Tanpa dependensi baru.

**Storage**: SharedPreferences (Android), UserDefaults (iOS), `localStorage` (dashboard). Hanya preferensi bahasa. Laporan tidak disimpan.

**Testing**: JUnit4 + instrumented test (Android), XCTest via `swift test` (iOS), `cargo test` (`opg-core` dan Tauri), `node --test` (dashboard)

**Target Platform**: Android 8.0+ (API 26), iOS 17+, desktop Tauri (macOS, Windows, Linux)

**Project Type**: aplikasi multi-platform (mobile + desktop) dengan inti Rust bersama

**Performance Goals**: Bagian Bantuan tampil di bawah 200 ms. Laporan disusun di bawah 100 ms tanpa jaringan.

**Constraints**: Offline. Tanpa server pengembang, akun pusat, atau telemetri. Enkripsi end-to-end tidak berubah. Tanpa rahasia di repo. Kontrak tetap aditif.

**Scale/Scope**: 3 app, 3 bahasa, satu laporan per tindakan pengguna. Data perangkat satu keluarga.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Status | Bukti |
|---|---|---|
| I. Inti Bersama, Shim Tipis | LULUS | Penyusunan dan redaksi laporan di `opg-core`. Shim hanya kumpulkan diagnostik dan buka email. |
| II. Tanpa Server Developer | LULUS | Hanya `mailto`/share sheet. Tanpa backend. |
| III. Local-First | LULUS | Laporan disusun di perangkat. Tidak dikirim kecuali oleh pengguna lewat app email. |
| IV. Enkripsi End-to-End | LULUS | Tidak mengubah transport. Tidak menambah jalur data otomatis. |
| V. Terbuka dan Dapat Diaudit | LULUS | Redaksi dapat diuji. Keputusan dicatat di spec dan plan. |
| VI. Test-First untuk Logika Inti | LULUS | Uji redaksi dan format di `opg-core`. Uji shim per platform. |
| VII. Tanpa Rahasia di Repositori | LULUS | Alamat dukungan menjadi konstanta konfigurasi resmi, bukan rahasia. Tidak ada token di laporan maupun uji. |
| VIII. Kode Rapi dan Modular | LULUS | Modul `report` baru di `opg-core`. String UI di sumber daya terjemahan. |
| IX. Penanganan Galat Konsisten | LULUS | Enum galat `ReportError` dengan `thiserror::Error`. Pesan berbahasa Indonesia. |
| X. Kompatibilitas Terjaga | LULUS | Aditif: modul baru, fungsi FFI baru, tanpa perubahan field lama. |
| XI. Arsitektur Beku Tanpa Persetujuan | LULUS | Tidak mengubah batas crate, transport, storage, atau FFI yang ada. Hanya menambah fungsi. |
| XII. Pemisahan Folder Tanggung Jawab | LULUS | Inti di `opg-core`, shim di `android-agent`/`ios-agent`, UI dashboard di `desktop-dashboard`. |
| XIII. Kebersihan Repositori | LULUS | Tidak ada berkas draf atau hasil alat di repo. |

## Project Structure

### Documentation (this feature)

```text
specs/017-help-report-menu/
├── plan.md              # File ini
├── research.md          # Keputusan teknis
├── data-model.md        # Entitas dan validasi
├── quickstart.md        # Panduan validasi
├── contracts/
│   ├── report-format.md
│   └── language-preference.md
└── tasks.md             # Dibuat oleh /speckit-tasks
```

### Source Code (repository root)

```text
code/
├── opg-core/
│   ├── src/
│   │   ├── lib.rs              # Tambah modul report
│   │   └── report.rs           # Tipe, ReportError, susun laporan, redaksi
├── android-agent/app/src/
│   ├── main/
│   │   ├── AndroidManifest.xml            # localeConfig, FileProvider
│   │   ├── java/org/openparentalguard/agent/
│   │   │   ├── MainActivity.kt            # Bagian Bantuan + pemilih bahasa
│   │   │   ├── ui/ReportActivity.kt       # Formulir, pratinjau, kirim
│   │   │   ├── ui/LanguageStore.kt        # Simpan pilihan bahasa
│   │   │   ├── report/Diagnostics.kt      # Kumpulkan diagnostik perangkat
│   │   │   └── report/LastErrorStore.kt   # Simpan galat terakhir
│   │   ├── res/values/config.xml          # Alamat email dukungan
│   │   ├── res/values/ids.xml             # ID stabil isian formulir
│   │   ├── res/values/strings.xml         # Indonesia (default)
│   │   ├── res/values-en/strings.xml      # Inggris
│   │   ├── res/values-ms-rMY/strings.xml  # Melayu Malaysia
│   │   ├── res/xml/locales_config.xml
│   │   └── res/xml/file_paths.xml
│   └── test/java/...                     # Uji unit
├── ios-agent/Pagari/
│   ├── Sources/Pagari/
│   │   ├── HomeView.swift                # Section Bantuan
│   │   ├── HelpView.swift                # Daftar, Tentang, pemilih bahasa
│   │   ├── ReportView.swift              # Formulir + pratinjau
│   │   ├── LanguageStore.swift
│   │   ├── Diagnostics.swift
│   │   └── SupportContact.swift
│   ├── Sources/PagariKit/LanguagePreference.swift   # Logika murni, dapat diuji
│   ├── Sources/PagariKit/HelpText.swift             # Kamus id/en/ms-MY
│   └── Tests/PagariKitTests/             # Uji resolusi bahasa dan format
└── desktop-dashboard/
    ├── index.html                       # Grup Bantuan
    └── src/
        ├── i18n.ts                      # Kamus id/en/ms-MY
        ├── dom-i18n.ts                  # Terjemahan teks DOM
        ├── report.ts                    # Merakit laporan dari diagnostik
        ├── help-report.ts               # Alur Bantuan dan laporan
        ├── main.ts
        ├── i18n.test.ts
        ├── help-report.test.ts
        └── report.test.ts
```

## Complexity Tracking

Tidak ada pelanggaran konstitusi. Tidak ada penyimpangan yang perlu dijustifikasi.
