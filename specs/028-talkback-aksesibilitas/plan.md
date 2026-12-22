# Implementation Plan: Dukungan TalkBack

**Branch**: `028-talkback-aksesibilitas` | **Date**: 2026-12-23 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/028-talkback-aksesibilitas/spec.md`

## Summary

Aplikasi Android memakai UI programatik di `code/android-agent`. Fitur ini menambah label aksesibilitas, penanda gambar dekoratif, urutan fokus, live region, dan penanganan fokus dialog. TalkBack yang dipakai adalah TalkBack sistem. Tidak ada kode TalkBack yang dibundel atau diubah.

Uji runtime dengan TalkBack dijalankan di emulator API 37. Layar Blokir yang tidak diekspor ditinjau dari kode.

## Technical Context

**Language/Version**: Kotlin (Android), XML resource untuk teks.

**Primary Dependencies**: Android framework `View`, `AccessibilityNodeInfo`, `AccessibilityManager`, `ViewCompat` bila sudah tersedia. Tidak ada dependensi baru.

**Storage**: preferensi yang ada. Tidak ada data baru.

**Testing**: `./gradlew testDebugUnitTest` dan `assembleDebug`. Uji runtime TalkBack di `androidTest` atau manual pada emulator.

**Target Platform**: Android `minSdk 26`, `targetSdk 35`.

**Project Type**: Mobile Android. Tanpa perubahan Rust.

**Performance Goals**: Pengumuman status tidak lebih dari satu per perubahan. Walkthrough lima layar selesai di bawah 15 menit.

**Constraints**: Tanpa membundel TalkBack. Tanpa membaca keluaran TalkBack. Tanpa data keluar perangkat. Kontrol penghentian tetap tidak ada di ponsel anak.

**Scale/Scope**: Tujuh layar: Main, Blokir, Laporan, Tentang, Izin, Pemindai QR, dan bottom sheet.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Tidak ada logika kebijakan baru. Hanya lapisan UI Android. |
| II. Tanpa Server Developer | PASS | Tidak ada layanan. |
| III. Local-First | PASS | Tidak ada data baru. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport. |
| V. Terbuka dan Dapat Diaudit | PASS | Aturan dan hasil uji dicatat di `specs/` dan `docs/`. |
| VI. Test-First untuk Logika Inti | PASS | Helper label dan dedupe pengumuman diuji di JVM. Uji TalkBack runtime masuk `androidTest` atau manual. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia. |
| VIII. Kode Rapi dan Modular | PASS | Helper aksesibilitas di `PagariViews.kt`, bukan duplikasi per layar. |
| IX. Penanganan Galat Konsisten | PASS | Bila TalkBack tidak ada, aplikasi tetap berjalan. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada kontrak yang berubah. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak ada perubahan arsitektur. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Kode di Android, dokumen di `docs/` dan `specs/`. |
| XIII. Kebersihan Repositori | PASS | Tidak ada artefak. |

Tidak ada pelanggaran. Complexity Tracking tidak diisi.

## Project Structure

### Documentation (this feature)

```text
specs/028-talkback-aksesibilitas/
├── spec.md
├── plan.md
├── research.md
├── quickstart.md
├── checklists/requirements.md
└── tasks.md

docs/ACCESSIBILITY.md   # aturan label, fokus, live region, dan panduan uji
```

### Source Code (repository root)

```text
code/android-agent/app/src/main/java/org/openparentalguard/agent/
├── MainActivity.kt                         # Beranda dan alur utama
├── ui/BlockActivity.kt                    # Layar blokir
├── ui/ReportActivity.kt                   # Laporan
├── ui/AboutActivity.kt                    # Tentang dan dialog privasi
├── ui/PagariViews.kt                      # Helper tampilan bersama
├── ui/PagariBottomSheet.kt                # Bottom sheet
├── permission/PermissionActivity.kt       # Layar izin
├── pairing/QrScannerActivity.kt           # Pemindai QR
└── service/AppMonitorAccessibilityService.kt  # Koeksistensi layanan

code/android-agent/app/src/main/res/values*/strings.xml  # label 3 bahasa
code/android-agent/app/src/test/...                       # uji JVM helper
```

**Structure Decision**: UI bersifat programatik. Helper bersama di `PagariViews.kt` mencegah label berbeda antar layar.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- TalkBack sistem dipakai apa adanya. Repo `google/talkback` hanya rujukan perilaku, lisensi Apache-2.0.
- Aplikasi tidak membaca ucapan TalkBack. Layanan aksesibilitas Pagari menerima event yang sama secara independen.
- Label memakai resource string yang ada atau kunci baru di tiga bahasa.
- Pengumuman status memakai live region dengan dedupe, bukan `announceForAccessibility` berulang.
- Uji runtime menjadi task perangkat. Panduan ada di [quickstart.md](quickstart.md).

## Phase 0: Research

Keluaran: [research.md](research.md).

## Phase 1: Design

Keluaran: [quickstart.md](quickstart.md), [tasks.md](tasks.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
