# Implementation Plan: Konsistensi Pengecualian untuk Aplikasi yang Diblokir Total

**Branch**: `031-konsistensi-pengecualian-blokir-total` | **Date**: 2026-12-25 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/031-konsistensi-pengecualian-blokir-total/spec.md`

## Summary

Inti kebijakan sudah menutup paket yang diblokir total walau ada pengecualian sementara. Inkonsistensi ada di lapisan penyimpanan dan antarmuka: state dashboard masih menerima pemberian pengecualian untuk paket blokir total, dan persetujuan permintaan masih dapat mencoba menyimpannya. Plan ini hanya mengerjakan sisi backend: tolak pemberian pengecualian untuk paket blokir total di state dan sinkronisasi, pastikan persetujuan permintaan ikut ditolak dengan galat jelas, dan kunci perilaku inti dengan uji regresi. UI/UX dashboard dan layar blokir Android dikerjakan di sesi terpisah memakai skill `impeccable`. Klarifikasi 2026-12-25 menegaskan API kebijakan inti tidak diubah: API itu boleh menerima dan menyimpan pengecualian untuk paket blokir total, tetapi keputusan inti selalu menutup paket.

## Technical Context

**Language/Version**: Rust 2021 untuk `opg-core`; Rust edition 2024 untuk crate Tauri `desktop-dashboard`.

**Primary Dependencies**: Crate yang sudah ada. Tidak ada dependensi baru. Memakai `opg_core::policy::exception::TemporaryException`, `tauri::test` untuk uji IPC, dan `StateStore` yang sudah ada.

**Storage**: Tidak ada perubahan skema atau format JSON. Tetap memakai berkas state yang sudah ada: `rules.json` untuk `blocked_packages`, `app-exceptions.json` untuk pengecualian, dan `exception-requests.json` untuk permintaan tertunda.

**Testing**: `cargo test` dan `cargo clippy --all-targets -- -D warnings` pada `code/opg-core` dan `code/desktop-dashboard/src-tauri`; `cargo fmt --check` pada crate yang berubah. Uji IPC Tauri memakai `tauri::test` mock yang sudah ada.

**Target Platform**: Backend dashboard desktop Tauri dan inti kebijakan bersama Rust. Tidak ada perubahan khusus platform.

**Project Type**: Desktop app backend (Tauri) dengan inti kebijakan Rust bersama.

**Performance Goals**: Tidak ada target performa baru. Pemeriksaan paket terblokir adalah pencarian daftar sederhana pada jalur pemberian pengecualian.

**Constraints**: Bentuk JSON aturan, protokol sinkronisasi, dan permukaan UniFFI tidak berubah. Paket yang sudah diblokir total menang atas pengecualian sementara. Pengecualian hanya berlaku untuk batas waktu harian dan jadwal downtime, dengan batas 60 menit yang sudah ada. Pesan galat baru berbahasa Indonesia sesuai konstitusi. FR-005 dibatasi ke jalur state/sync dan perintah dashboard; API kebijakan inti `PolicyEngine::grant_exception` tetap seperti sekarang.

**Scale/Scope**: Tiga berkas kode/uji utama: `opg-core/src/policy/decision.rs` (uji), `desktop-dashboard/src-tauri/src/sync.rs`, dan `desktop-dashboard/src-tauri/src/lib.rs` (uji IPC). UI/UX ditunda ke sesi lain.

**Pembagian sesi**: Plan ini hanya backend. FR-008 sampai FR-011, FR-015, dan bagian UI dari FR-016 dikerjakan di sesi UI/UX terpisah dengan skill `impeccable`. Risiko antara: kontrol UI lama masih tampil sampai sesi itu selesai.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Aturan presedensi tetap di `opg-core` (`decide_app_at`). State Tauri hanya memeriksa prasyarat penyimpanan sebelum memberi pengecualian. Tidak ada logika kebijakan disalin ke Kotlin atau TypeScript. |
| II. Tanpa Server Developer | PASS | Tidak ada layanan atau backend baru. |
| III. Local-First | PASS | Semua data tetap di store lokal dashboard dan perangkat yang dipasangkan. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport, kunci, atau payload terenkripsi. |
| V. Terbuka dan Dapat Diaudit | PASS | Keputusan presedensi dicatat di `research.md`. `docs/decisions.md` diperbarui saat implementasi. |
| VI. Test-First untuk Logika Inti | PASS | Uji inti untuk batas waktu, downtime, dan blokir total; uji state untuk penolakan grant; uji IPC Tauri untuk persetujuan dan penolakan permintaan. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia baru. Uji memakai passphrase placeholder. |
| VIII. Kode Rapi dan Modular | PASS | Perubahan kecil di state sync dan uji. Tidak ada abstraksi atau lapisan baru. |
| IX. Penanganan Galat Konsisten | PASS | Penolakan memakai `Result<(), String>` yang sudah ada. Pesan galat berbahasa Indonesia dan menyebut kondisi gagal, "diblokir total". State lama tetap utuh saat galat. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada perubahan JSON, wire, storage, atau UniFFI. Pengecualian lama tetap terbaca dan tetap diabaikan oleh inti untuk paket blokir total. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak mengubah batas crate, model transport, model penyimpanan, atau permukaan FFI. |
| XII. Pemisahan Folder Bertanggung Jawab | PASS | Perubahan hanya di `code/opg-core`, `code/desktop-dashboard/src-tauri`, dan `specs/031-konsistensi-pengecualian-blokir-total`. |
| XIII. Kebersihan Repositori | PASS | Hanya artefak spec dan rencana yang ditambahkan. |

Tidak ada pelanggaran. Complexity Tracking tidak diisi.

## Project Structure

### Documentation (this feature)

```text
specs/031-konsistensi-pengecualian-blokir-total/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── contracts/
│   └── exceptions.md
├── quickstart.md
├── checklists/
│   └── requirements.md
└── tasks.md              # Dibuat oleh /speckit-tasks
```

### Source Code (repository root)

```text
code/opg-core/src/policy/
└── decision.rs                    # uji regresi presedensi dan pengecualian

code/desktop-dashboard/src-tauri/src/
├── sync.rs                        # tolak grant untuk paket blokir total + uji
└── lib.rs                         # uji IPC persetujuan/penolakan permintaan

# Ditunda ke sesi UI/UX terpisah (skill impeccable):
code/desktop-dashboard/src/main.ts
code/desktop-dashboard/index.html
code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt
```

**Structure Decision**: Plan backend menyentuh inti `opg-core` hanya untuk uji regresi. Penolakan pemberian pengecualian tinggal di state sync Tauri, yang memegang daftar paket terblokir dan berkas pengecualian. Perintah Tauri `decide_exception_request` sudah meneruskan galat dari `grant_app_exception`, jadi cukup ditambah uji IPC. UI/UX tidak disentuh di plan ini dan menjadi tugas sesi terpisah.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- Presedensi tetap di inti: `BlockedPackage` dikembalikan sebelum pengecualian dapat membuka paket. Pengecualian hanya membuka `TimeLimitExceeded` dan `Downtime`; fokus tetap menang atas pengecualian.
- Klarifikasi FR-005: penolakan berlaku pada state/sync (`SyncState::grant_app_exception`) dan perintah dashboard (`grant_app_exception`, `decide_exception_request`). API inti `PolicyEngine::grant_exception` tetap menerima dan menyimpan pengecualian untuk paket blokir total; entri runtime itu tidak pernah membuka paket.
- `SyncState::grant_app_exception` menolak paket yang ada di `blocked_packages` sebelum membuat atau menyimpan pengecualian. Galat: `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.`
- `decide_exception_request` dengan `approve=true` meneruskan galat yang sama. Permintaan tetap tertunda dan tidak ada audit persetujuan palsu. `approve=false` tetap menutup permintaan.
- Tidak ada pembersihan pengecualian lama. Pengecualian lama tetap tersimpan, tidak membuka paket saat masih diblokir, dan kembali berlaku untuk batas waktu/downtime bila paket keluar dari daftar blokir sebelum kedaluwarsa.
- Tidak mengubah `PolicyEngine::grant_exception`, `TemporaryException::grant`, bentuk JSON, atau perintah/akses yang ada.
- Lingkup UI: dashboard dan layar blokir Android ditunda ke sesi `impeccable`. Kontrak terkait ada di [contracts/exceptions.md](contracts/exceptions.md).

## Validation Matrix

### SC-001: Minimal 8 Kombinasi Paket Blokir Total

Matriks diuji untuk dua paket blokir total (`com.block.a` dan `com.block.b`). Setiap baris berlaku untuk kedua paket, sehingga ada 8 kasus.

| Keadaan pengecualian | Sumber | Hasil yang diharapkan |
|---|---|---|
| Tanpa pengecualian | Tidak ada | `Close` dengan `BlockedPackage` |
| Aktif | Runtime `grant_exception` | `Close` dengan `BlockedPackage` |
| Kedaluwarsa | Runtime `grant_exception`, dievaluasi setelah `expires_at_ms` | `Close` dengan `BlockedPackage` |
| Dari aturan | `rules.app_exceptions` dalam payload JSON | `Close` dengan `BlockedPackage` |

Paket yang terbuka harus 0 kali. Uji regresi terpisah tetap membuktikan pengecualian membuka `TimeLimitExceeded` dan `Downtime` untuk paket yang tidak diblokir total.

### SC-002: Empat Jalur Penolakan

| Jalur | Cara uji | Sesi |
|---|---|---|
| 1. State/sync `SyncState::grant_app_exception` | Uji unit langsung di `sync.rs` | Backend |
| 2. IPC dashboard `grant_app_exception` | Uji IPC Tauri mock di `lib.rs` | Backend |
| 3. IPC dashboard `decide_exception_request` dengan `approve=true` | Uji IPC Tauri mock di `lib.rs` | Backend |
| 4. Kontrol UI dashboard untuk paket blokir total | Uji UI/QA: kontrol tidak dapat dipakai dan alasan jelas tampil; tidak ada pengecualian tersimpan | UI/UX (`impeccable`) |

Setiap jalur backend mengembalikan galat `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.` dan menyimpan 0 pengecualian baru.

### SC-005: Regresi Aksesibilitas

- Backend: gerbang Rust di `opg-core` dan `desktop-dashboard/src-tauri` (T011/T012).
- UI/UX: uji Android, termasuk `BlockActivityAccessibilityTest`, dan uji dashboard dijalankan di sesi `impeccable`; perintah ada di [quickstart.md](quickstart.md).

### Fixture Pengecualian Lama

Untuk uji integrasi payload, pengecualian lama untuk paket blokir total disiapkan dengan mengisi `SyncState.app_exceptions` langsung atau memuat `app-exceptions.json` lama. Jangan memanggil `grant_app_exception` karena jalur itu sudah menolak paket blokir total.

## Phase 0: Research

Keluaran: [research.md](research.md). Semua keputusan teknis dan alternatif yang ditolak tercatat di sana.

## Phase 1: Design

Keluaran: [data-model.md](data-model.md), [contracts/exceptions.md](contracts/exceptions.md), dan [quickstart.md](quickstart.md).

## Deferred Scope: Sesi UI/UX (skill `impeccable`)

Sesi ini tidak mengubah UI. Sesi UI/UX terpisah mengerjakan:

- FR-008: layar blokir paket blokir total tidak menawarkan permintaan pengecualian dan menjelaskan sebabnya.
- FR-009: layar blokir batas waktu dan downtime tetap menawarkan permintaan pengecualian.
- FR-010: dashboard menyembunyikan atau menonaktifkan tombol "Izinkan 15 mnt" untuk paket blokir total dan menampilkan alasan.
- FR-011: dashboard menyembunyikan atau menonaktifkan persetujuan permintaan untuk paket blokir total dan menampilkan alasan.
- FR-015: teks alasan dalam bahasa Indonesia, Inggris, dan Melayu serta dapat dibaca pembaca layar.
- FR-016 bagian UI: pesan dan kontrol konsisten dengan kontrak backend.

- Uji Android (`./gradlew testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` termasuk `BlockActivityAccessibilityTest`) serta uji dashboard (`npm test`, `npm run build`) dijalankan di sesi itu.

Sampai sesi itu selesai, fitur belum boleh ditandai selesai penuh. Kontrol UI lama masih tampil dan akan menerima galat dari backend.

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada perubahan inti yang mengubah arsitektur, skema, protokol, atau dependensi. Tidak ada pelanggaran yang perlu dicatat di Complexity Tracking.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
