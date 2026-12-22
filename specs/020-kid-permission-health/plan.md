# Implementation Plan: Kesehatan Izin Anak

**Branch**: `020-kid-permission-health` | **Date**: 2026-12-22 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/020-kid-permission-health/spec.md`

## Summary

Tambahkan model kesehatan izin bersama di `opg-core`. Shim Android hanya membaca status izin sistem operasi. Satu layar `PermissionActivity` dipakai saat onboarding dan dari bagian Izin di layar utama. Ringkasan kesehatan dikirim ke orang tua sebagai record sinkronisasi baru. Status didorong segera saat izin berubah, jadi target 10 detik tetap terpenuhi walau polling tetap 30 detik. Dashboard menampilkan panel status. Tidak ada dependensi baru, server baru, atau model penyimpanan baru.

## Technical Context

**Language/Version**: Rust 2021 (`opg-core`, `opg-net`), Kotlin 2.0.21 dengan JVM 17, TypeScript 6.0.3 dan Vite di dashboard, Tauri 2, Swift untuk iOS (tidak diubah di v1).

**Primary Dependencies**: Yang sudah ada. Rust: `uniffi` 0.28, `serde`, `thiserror`. Android: AndroidX yang sudah dipakai. Dashboard: Tauri 2 dan Vite. Tidak ada dependensi baru.

**Storage**: Penyimpanan lokal terenkripsi yang sudah ada di `opg-core/src/storage`. Tambah satu `RecordKind::PermissionHealth`. Tidak ada tabel atau basis data baru.

**Testing**: Gerbang konstitusi. Rust: `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test`. Android: `./gradlew testDebugUnitTest` dan `./gradlew assembleDebug`. Perangkat: `./gradlew connectedDebugAndroidTest` di emulator. Dashboard: `cargo test` di `src-tauri` dan `npm test`.

**Target Platform**: Android anak, minSdk 26, targetSdk 35. Dashboard desktop macOS, Linux, dan Windows. iOS tidak berubah di v1.

**Project Type**: Multi-platform. Inti Rust bersama, aplikasi Android, dan dashboard Tauri.

**Performance Goals**: Status segar dalam 1 detik saat layar dibuka. Ringkasan sampai ke orang tua dalam 10 detik di jaringan lokal. Peringatan pencabutan dalam 10 detik. Payload di bawah 64 KB.

**Constraints**: Offline dan local-first. Tanpa akun cloud. Tanpa penyembunyian indikator sistem. Hanya metadata status, tanpa isi pesan atau URL. Tanpa dependensi baru. Status harus tetap benar setelah layanan dihentikan sistem.

**Scale/Scope**: 8 kemampuan. 4 inti dan 4 opsional. 1 layar anak dengan 2 titik masuk. 1 panel dashboard. 1 modul inti baru. 1 `RecordKind` baru.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Hasil | Bukti |
|---|---|---|
| I. Inti bersama, shim tipis | PASS | Katalog kemampuan, agregasi status, dan jendela peringatan tinggal di `opg-core::permission`. Android hanya membaca status izin OS. |
| II. Tanpa server developer | PASS | Memakai sinkronisasi yang sudah ada. |
| III. Local-first dan E2E | PASS | Tidak ada layanan baru. Data berjalan di jalur terpasang. |
| IV. Terenkripsi | PASS | Record memakai transport dan penyimpanan yang sudah ada. |
| V. Terbuka dan dapat diaudit | PASS | Status dan alasan ditampilkan ke anak dan orang tua. |
| VI. Uji sebelum selesai | PASS | Uji unit inti, uji JVM Android, uji instrumentasi emulator, dan uji dashboard direncanakan. |
| VII. Tanpa rahasia | PASS | Hanya status dan waktu. Tidak ada kredensial atau data pribadi. |
| VIII. Modular, satu domain | PASS | Satu modul `permission`. UI tetap tipis. |
| IX. Galat eksplisit | PASS | `PermissionError` memakai `thiserror`. Enum lintas UniFFI memakai `uniffi::Error`. |
| X. Kompatibel dan aditif | PASS | Satu varian `RecordKind` baru. Bentuk record lama tidak berubah. |
| XI. Arsitektur beku | PASS | Tanpa crate, transport, atau model penyimpanan baru. |
| XII. Tanggung jawab folder | PASS | Inti di `opg-core`, UI di `android-agent`, panel di `desktop-dashboard`. |
| XIII. Repository bersih | PASS | Tidak ada berkas alat lokal yang dikomit. |

Tidak ada pelanggaran. Bagian Complexity Tracking tidak dipakai.

## Project Structure

### Documentation (this feature)

```text
specs/020-kid-permission-health/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── permission-health.md
└── tasks.md             # dibuat nanti oleh /speckit-tasks
```

### Source Code (repository root)

```text
code/opg-core/src/
├── permission/
│   ├── mod.rs           # katalog kemampuan, status, ringkasan
│   └── alert.rs         # penggabungan peringatan 60 detik
├── lib.rs               # mod permission dan re-export
└── storage/records.rs   # RecordKind::PermissionHealth

code/android-agent/app/src/main/java/org/openparentalguard/agent/
├── permission/
│   ├── PermissionActivity.kt        # satu layar, dua titik masuk, banner
│   ├── PermissionCatalog.kt         # peta kemampuan ke status OS
│   ├── PermissionHealthStore.kt     # simpan snapshot ke storage
│   ├── PermissionMonitor.kt         # deteksi perubahan dan peringatan
│   └── PermissionStatusReader.kt    # pembacaan status sistem
├── MainActivity.kt                  # bagian Izin
├── service/SyncForegroundService.kt # dorong status segera saat izin berubah
└── sync/SyncClient.kt               # kirim record kesehatan

code/desktop-dashboard/
├── src/permission-health.ts         # susun baris dan urutan
├── src/permission-health.test.ts
└── src-tauri/src/...                # perintah baca record yang sudah ada
```

**Structure Decision**: Perluas struktur yang sudah ada. Inti di modul `permission` pada `opg-core`. Shim Android hanya membaca status OS dan menampilkan UI. Dashboard membaca record lewat perintah Tauri yang sudah ada. Tidak ada crate baru dan tidak ada aplikasi baru.

## Complexity Tracking

Tidak ada pelanggaran konstitusi. Tidak ada kompleksitas tambahan yang perlu dibenarkan.
