# Implementation Plan: Presedensi Pengecualian Domain

**Branch**: `015-domain-exception-precedence` | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/015-domain-exception-precedence/spec.md`

## Summary

Baris `@@||domain^` pada daftar filter disimpan sebagai pengecualian, bukan dibuang. Daftar pengecualian ikut ke aturan keluarga (`FamilyRules`) dan payload `/rules` ke agen Android. Pencocokan memeriksa pengecualian sebelum blokir. Pengecualian menang atas daftar impor, daftar blokir orang tua, dan kategori, kecuali saat daftar filter tidak tersedia (fail-closed).

## Technical Context

**Language/Version**: Rust 2024 (`code/opg-core`, `code/desktop-dashboard/src-tauri`), Kotlin (agen Android). Swift tidak berubah.

**Primary Dependencies**: Tidak ada dependensi baru. Memakai `serde`, `serde_json`, `thiserror`, `uniffi`, dan `HashSet` standar.

**Storage**: Berkas JSON terenkripsi yang ada: `filter-<id>.json` per langganan dan aturan keluarga di `blocked-domains.json` (oleh `SyncState`).

**Testing**: `cargo test`, `cargo fmt --check`, dan `cargo clippy --all-targets -- -D warnings` pada crate yang berubah. Gradle `testDebugUnitTest` untuk Kotlin. Uji domain memakai tabel kasus.

**Target Platform**: Android (agen anak) dan desktop (dashboard orang tua).

**Project Type**: Inti Rust bersama, shim Android tipis, dan dashboard Tauri.

**Performance Goals**: Impor 10.000 baris tetap di bawah 5 detik. Pemeriksaan per host tetap O(kedalaman label) seperti sekarang.

**Constraints**: Format payload lama tetap valid. Data lama tanpa kunci baru harus tetap terbaca. Tidak ada UI baru.

**Scale/Scope**: Satu keluarga, maksimal 10 perangkat, 4 endpoint.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **I. Inti Bersama, Shim Tipis**: PASS. Logika presedensi di `opg-core`. Kotlin hanya meneruskan daftar.
- **II. Tanpa Server Developer**: PASS. Tidak ada layanan baru.
- **III. Local-First**: PASS. Data tetap di perangkat.
- **IV. Enkripsi End-to-End**: PASS. Pengecualian ikut payload E2E yang ada.
- **V. Terbuka dan Dapat Diaudit**: PASS. Semua perubahan di repo.
- **VI. Test-First untuk Logika Inti**: PASS. Uji tabel ditulis sebelum implementasi.
- **VII. Tanpa Rahasia di Repositori**: PASS.
- **VIII. Kode Rapi dan Modular**: PASS. Parser, model, matcher, dan sync terpisah.
- **IX. Penanganan Galat Konsisten**: PASS. Baris tidak valid tetap memakai `SkipReason`.
- **X. Kompatibilitas Terjaga**: PASS. Kunci baru opsional dengan `serde(default)`.
- **XI. Arsitektur Beku Tanpa Persetujuan**: PASS. Tidak ada perubahan arsitektur.
- **XII. Pemisahan Folder Berdasarkan Tanggung Jawab**: PASS. Tidak ada pemindahan berkas.
- **XIII. Kebersihan Repositori**: PASS.

Re-check pasca-desain (Phase 1): PASS. Tidak ada prinsip yang berubah statusnya.

## Project Structure

### Documentation (this feature)

```text
specs/015-domain-exception-precedence/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── rules-payload.md
├── checklists/
│   └── requirements.md
└── spec.md
```

### Source Code (repository root)

```text
code/opg-core/src/
├── webfilter/
│   ├── filterlist.rs      # parser dan laporan impor
│   └── domain.rs          # pencocokan suffix
└── policy/
    ├── model.rs           # FamilyRules
    ├── parse.rs           # validasi payload aturan
    ├── matcher.rs         # DomainMatcher
    └── mod.rs             # PolicyEngine

code/desktop-dashboard/src-tauri/src/
└── sync.rs                # payload /rules dan penyimpanan aturan

code/android-agent/app/src/main/java/org/openparentalguard/agent/
├── sync/RulesStore.kt
└── service/
    ├── AppMonitorAccessibilityService.kt
    └── WebFilterService.kt
```

## Phases

### Phase 0: Research

Lihat [research.md](./research.md).

### Phase 1: Design

Lihat [data-model.md](./data-model.md), [contracts/rules-payload.md](./contracts/rules-payload.md), dan [quickstart.md](./quickstart.md).

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
