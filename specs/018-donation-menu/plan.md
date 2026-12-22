# Implementation Plan: Menu Donasi di Tiga App

**Branch**: `018-donation-menu` | **Date**: 2026-12-22 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/018-donation-menu/spec.md`

## Summary

Tambahkan satu baris Donasi di grup Bantuan pada Android, iOS, dan dashboard. Layar donasi menampilkan dua pilihan, DANA dan PayPal. Setiap pilihan membuka browser luar dengan URL tetap. App tidak memproses pembayaran, tidak menyimpan data donasi, dan tidak menambah SDK pihak ketiga. Jika tautan tidak dapat dibuka, app menampilkan galat dan opsi Salin tautan.

## Technical Context

**Language/Version**: Kotlin (Android, JDK 17, minSdk 26, targetSdk 35); Swift 6 (iOS 17+, macOS 14+, swift-tools 6.0); TypeScript (UI dashboard); Rust 2021 (tidak berubah)

**Primary Dependencies**: AndroidX AppCompat/Core, SwiftUI, Tauri 2. Tanpa dependensi baru.

**Storage**: Tidak ada. Tidak ada data donasi yang disimpan.

**Testing**: JUnit4 + instrumented test (Android), XCTest via `swift test` (iOS), `node --test` (dashboard), `cargo test` (tidak berubah)

**Target Platform**: Android 8.0+ (API 26), iOS 17+, desktop Tauri (macOS, Windows, Linux)

**Project Type**: aplikasi multi-platform (mobile + desktop) dengan inti Rust bersama

**Performance Goals**: Layar donasi tampil di bawah 200 ms. Pembukaan tautan diserahkan ke browser.

**Constraints**: Offline sampai tautan dibuka. Tanpa server pengembang, akun pusat, atau telemetri. Tanpa SDK pembayaran atau iklan. URL tetap dan publik. Enkripsi end-to-end tidak berubah. Kontrak tetap aditif.

**Scale/Scope**: 3 app, 2 tautan, 3 bahasa. Satu layar donasi per app.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Status | Bukti |
|---|---|---|
| I. Inti Bersama, Shim Tipis | LULUS | Tidak ada logika baru. Hanya konstanta UI dan pembukaan tautan sistem. `opg-core` tidak berubah. |
| II. Tanpa Server Developer | LULUS | App hanya menyerahkan URL ke browser. Tanpa backend. |
| III. Local-First | LULUS | Tidak ada data pengguna yang dikirim. Tidak ada pelacakan. |
| IV. Enkripsi End-to-End | LULUS | Tidak mengubah transport atau penyimpanan. |
| V. Terbuka dan Dapat Diaudit | LULUS | URL publik dan tercatat di kontrak. Perilaku diuji manual. |
| VI. Test-First untuk Logika Inti | LULUS | Tidak ada logika inti baru. Uji i18n dashboard menutup kelengkapan kunci. |
| VII. Tanpa Rahasia di Repositori | LULUS | URL donasi bersifat publik, bukan kredensial. |

Tidak ada pelanggaran.

## Project Structure

### Documentation (this feature)

```text
specs/018-donation-menu/
├── plan.md              # File ini
├── research.md          # Keputusan teknis
├── data-model.md        # Konstanta tautan dan aturan validasi
├── quickstart.md        # Panduan validasi
├── contracts/
│   └── donation-entry.md
├── checklists/
│   └── requirements.md
└── tasks.md             # Dibuat oleh /speckit-tasks
```

### Source Code (repository root)

```text
code/
├── android-agent/app/src/
│   ├── main/
│   │   ├── AndroidManifest.xml                    # Tidak berubah (dialog, bukan activity)
│   │   ├── java/org/openparentalguard/agent/
│   │   │   ├── MainActivity.kt                    # Tombol Donasi + dialog + fallback salin
│   │   │   └── ui/DonationLinks.kt                # Konstanta URL dan pembuka tautan (baru)
│   │   └── res/
│   │       ├── values/strings.xml                # Teks Indonesia
│   │       ├── values-en/strings.xml             # Teks Inggris
│   │       └── values-ms-rMY/strings.xml         # Teks Melayu
│   └── test/java/org/openparentalguard/agent/
│       └── DonationLinksTest.kt                  # Uji URL tetap (baru)
├── ios-agent/Pagari/Sources/Pagari/
│   ├── DonationLinks.swift                       # Konstanta URL (baru)
│   ├── DonationView.swift                        # Layar donasi (baru)
│   ├── HelpView.swift                            # Baris Donasi
│   └── PagariKit/HelpText.swift                   # Kunci teks tiga bahasa
└── desktop-dashboard/
    ├── index.html                                # Blok Donasi di grup Bantuan
    └── src/i18n.ts                               # Kunci teks tiga bahasa
```

**Structure Decision**: Pakai tiga akar app yang sudah ada. Tidak ada modul, service, atau dependensi baru. `opg-core` dan `opg-net` tidak disentuh karena tidak ada logika lintas platform baru.

## Complexity Tracking

Tidak ada pelanggaran konstitusi.
