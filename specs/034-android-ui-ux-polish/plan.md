# Implementation Plan: Polish UI/UX Android Pagari Saja

**Branch**: `034-android-ui-ux-polish` | **Date**: 2026-12-25 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/034-android-ui-ux-polish/spec.md`

## Summary

Perbaiki temuan UI/UX Android dalam empat PR bertahap. PR 1 menjaga state rotasi, hitung mundur fokus, dan bilah sistem. PR 2 melokalkan pesan sistem, diagnostik, privasi, dan tombol dialog. PR 3 memperbaiki TalkBack, pemulihan QR, validasi, dan urutan izin. PR 4 merapikan toolbar, bottom sheet, inset, animasi, transisi, serta bukti akhir. Warna dan logo tetap terkunci. Inti Rust, protokol, dan dashboard Tauri tidak berubah.

## Technical Context

**Language/Version**: Kotlin pada agen Android; Gradle wrapper yang ada; JDK 17 dari Android Studio.

**Primary Dependencies**: AndroidX AppCompat/Core/Activity, CameraX, ZXing, dan UniFFI `opg-core` yang sudah ada. Tidak ada dependensi baru.

**Storage**: `MainActivity` dan `ReportActivity` menyimpan state sementara di `savedInstanceState`; tidak ada skema atau migrasi baru.

**Testing**: `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, uji instrumentasi terarah pada emulator, `code/scripts/check-strings-parity.sh`, tangkapan layar emulator, dan CI repositori.

**Target Platform**: Android `minSdk 26`, `targetSdk 35`; verifikasi runtime utama pada emulator API 37.

**Project Type**: Mobile app (agen anak Android).

**Performance Goals**: Hitung mundur fokus terlihat berubah tiap detik. Layar blokir tetap menutup dalam dua detik setelah sesi berakhir. Tidak ada animasi dekoratif tak berujung.

**Constraints**: Tanpa server developer, tanpa layanan baru, tanpa perubahan kripto/protokol/FFI. Warna dan logo terkunci. Tanpa perangkat fisik, status pengujian perangkat tetap PARTIAL atau BLOCKED.

**Scale/Scope**: Enam layar Android, dialog/sheet bersama, resource tiga locale, dan teks layanan sistem.

## Constitution Check

*GATE: Tim memeriksa sebelum Phase 0 dan memeriksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Logika fokus dan diagnostik tetap di inti. Perubahan hanya pada binding, tampilan, dan resource Android. |
| II. Tanpa Server Developer | PASS | Tidak ada backend, akun, atau telemetri baru. |
| III. Local-First | PASS | State baru hanya sementara di memori atau `savedInstanceState`. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport, kunci, atau pairing protokol. |
| V. Terbuka dan Dapat Diaudit | PASS | Tim mencatat perubahan di spec, plan, tasks, dan paket UI/UX lokal. |
| VI. Test-First untuk Logika Inti | PASS | Perbaikan perilaku disertai uji regresi JVM atau instrumentasi. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia atau data pribadi baru. |
| VIII. Kode Rapi dan Modular | PASS | Kode memakai ulang helper tampilan bersama; tidak ada abstraksi baru tanpa pemakai. |
| IX. Penanganan Galat Konsisten | PASS | Validasi, izin kamera, dan pengiriman laporan mempertahankan aksi pemulihan. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada perubahan wire, storage, JSON kebijakan, atau UniFFI. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak mengubah batas crate, model transport, atau penyimpanan. |
| XII. Pemisahan Folder Bertanggung Jawab | PASS | Kode di `code/android-agent`; artefak di `specs/034-android-ui-ux-polish`. |
| XIII. Kebersihan Repositori | PASS | Tim menyimpan bukti lokal di `local/`; tim tidak meng-commit berkas sementara. |

Tidak ada pelanggaran. Tim tidak mengisi Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/034-android-ui-ux-polish/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/
│   └── requirements.md
└── tasks.md
```

Fitur ini tidak membuat `contracts/` karena tidak ada kontrak eksternal yang berubah.

### Source Code (repository root)

```text
code/android-agent/app/src/main/
├── AndroidManifest.xml
├── java/org/openparentalguard/agent/
│   ├── MainActivity.kt
│   ├── pairing/QrScannerActivity.kt
│   ├── permission/PermissionActivity.kt
│   ├── report/Diagnostics.kt
│   ├── service/AppMonitorAccessibilityService.kt
│   ├── service/SyncForegroundService.kt
│   ├── service/WebFilterService.kt
│   ├── sync/Consent.kt
│   ├── sync/DeviceOwnerTier.kt
│   └── ui/{AboutActivity,BlockActivity,EdgeToEdge,PagariActivity,PagariBottomSheet,PagariViews,ReportActivity}.kt
└── res/
    ├── values/{ids,bools,strings}.xml
    ├── values-en/strings.xml
    ├── values-ms-rMY/strings.xml
    ├── raw/privacy.txt
    ├── raw-en/privacy.txt
    └── raw-ms-rMY/privacy.txt

code/android-agent/app/src/test/java/org/openparentalguard/agent/
└── ui, sync, report, permission tests

code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/
└── ui, permission tests
```

**Structure Decision**: Semua perubahan berada di agen Android dan spesifikasi fitur. Logika kebijakan tetap di inti Rust. Helper UI bersama tinggal di `PagariViews`, `PagariMotion`, `PagariBottomSheet`, dan `EdgeToEdge`.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- Simpan state sementara dengan ID view stabil dan `onSaveInstanceState`; jangan mengubah preferensi permanen.
- Hitung ulang teks fokus pada tiap tick timer yang sudah ada.
- Ambil semua teks yang terlihat dari resource tiga locale. Dokumen privasi dan nilai diagnostik juga mengikuti locale aplikasi.
- Gunakan properti aksesibilitas native, live region, dan target 48 dp; hindari glyph dekoratif dalam ucapan TalkBack.
- Batasi toolbar dan sheet 640 dp; terapkan inset sistem dan IME pada sheet.
- Hapus animasi logo tak berujung. Hormati Reduce Motion untuk transisi.
- Validasi pairing memakai error field dan status; QR yang gagal menyediakan coba lagi dan manual.
- Urutan kapabilitas: belum aktif, aktif, tidak didukung.

## Execution Slices

| PR | Cakupan | Tahap `@impeccable` | Mode `@impeccable-design-polish` |
|---|---|---|---|
| PR 1 | Fokus, rotasi, bilah sistem | audit, harden, polish | Audit, Harden |
| PR 2 | Lokalisasi, privasi, diagnostik | harden, distill, polish | Audit, Critique, Polish |
| PR 3 | TalkBack, QR, validasi, izin | critique, audit, distill | Audit, Critique, Polish, Harden |
| PR 4 | Toolbar, sheet, inset, motion, QA | adapt, polish, critique | Animate, Live, Harden, QA akhir |

Setiap PR menjalankan gate Speckit, uji fokus, gerbang Android, review CodeRabbit, lalu merge melalui CI.

## Phase 0: Research

Keluaran: [research.md](research.md). Tim mencatat semua keputusan teknis dan alternatif yang ditolak.

## Phase 1: Design

Keluaran: [data-model.md](data-model.md) dan [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada perubahan inti, protokol, skema, dependensi, atau arsitektur. Tidak ada pelanggaran untuk Complexity Tracking.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
