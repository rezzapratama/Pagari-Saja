# Implementation Plan: Tambah Ikon Menu dan Motion Android

**Branch**: `035-menu-icon-motion` | **Date**: 2026-12-28 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/035-menu-icon-motion/spec.md`

## Summary

Tambah ikon visual 24 dp di setiap baris menu layar utama, izin, dan tentang, seperti aplikasi kontrol orang tua AirDroid. Sertakan skeleton screen saat memuat data, optimistic UI untuk respons segera pada aksi utama, motion transisi halus antar layar (fade/slide), dan animasi enter/exit layar. Setiap ikon berwarna sesuai status (hijau/merah/abu-abu) dan memiliki contentDescription untuk TalkBack. Ikon berupa VectorDrawable XML lokal di `res/drawable/` (path Lucide ISC, tanpa dependensi baru). Warna dan logo terkunci sesuai keputusan fitur 034.

## Technical Context

**Language/Version**: Kotlin pada agen Android; Gradle wrapper yang ada; JDK 17 (CI memakai Temurin 17; lingkungan lokal tanpa JDK 17 mencatat lint BLOCKED).

**Primary Dependencies**: AndroidX AppCompat/Core/Activity, CameraX, ZXing, dan UniFFI `opg-core` yang sudah ada. Tidak ada dependensi baru. Ikon custom drawable XML di `res/drawable/`.

**Storage**: `savedInstanceState` untuk state sementara layar; tidak ada skema atau migrasi baru.

**Testing**: `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, uji instrumentasi terarah pada emulator API 37, `code/scripts/check-strings-parity.sh`, tangkapan layar emulator, dan CI repositori.

**Target Platform**: Android `minSdk 26`, `targetSdk 35`; verifikasi runtime utama pada emulator API 37.

**Project Type**: Mobile app (agen anak Android).

**Performance Goals**: Respons visual optimistic UI maksimal 100 ms setelah tombol ditekan. Transisi antar layar menyelesaikan animasi maksimal 300 ms. Skeleton screen tampil instan saat memulai pemuatan dan hilang maksimal 5 detik setelah konten siap.

**Constraints**: Tanpa server developer, tanpa layanan baru, tanpa perubahan kripto/protokol/FFI. Warna dan logo terkunci. Tanpa perangkat fisik, status pengujian perangkat tetap PARTIAL atau BLOCKED. Ikon berupa VectorDrawable XML lokal di `res/drawable/`; path Lucide (ISC) dari Iconify dikonversi offline tanpa dependensi runtime atau library eksternal.

**Scale/Scope**: Enam layar Android (utama, izin, laporan, tentang, blokir fokus, pemindai QR), dialog/sheet bersama, resource tiga locale, ikon menu 25 item, skeleton screen pada 2 layar pemuatan (laporan diagnostik dan ringkasan izin layar utama), optimistic UI pada tombol aksi utama.

## Constitution Check

*GATE: Tim memeriksa sebelum Phase 0 dan memeriksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Logika fokus dan diagnostik tetap di inti Rust. Perubahan hanya pada binding, tampilan, dan resource Android. Ikon drawable XML lokal tidak menyentuh inti. |
| II. Tanpa Server Developer | PASS | Tidak ada backend, akun, atau telemetri baru. |
| III. Local-First | PASS | State baru hanya sementara di memori atau `savedInstanceState`. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport, kunci, atau pairing protokol. |
| V. Terbuka dan Dapat Diaudit | PASS | Tim mencatat perubahan di spec, plan, tasks, dan paket UI/UX lokal. |
| VI. Test-First untuk Logika Inti | PASS | Perbaikan perilaku disertai uji regresi JVM atau instrumentasi. Setiap FR punya acceptance scenario yang teruji. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia atau data pribadi baru. Ikon drawable XML lokal tidak berisi rahasia. |
| VIII. Kode Rapi dan Modular | PASS | Kode memakai ulang helper tampilan bersama (`PagariViews`, `PagariMotion`). Tidak ada abstraksi baru tanpa pemakai. |
| IX. Penanganan Galat Konsisten | PASS | Optimistic UI gagal menyediakan rollback ke state sebelumnya dengan pesan kesalahan. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada perubahan wire, storage, JSON kebijakan, atau UniFFI. Ikon drawable XML lokal aditif. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak mengubah batas crate, model transport, atau penyimpanan. |
| XII. Pemisahan Folder Bertanggung Jawab | PASS | Kode di `code/android-agent`; artefak di `specs/035-menu-icon-motion`. |
| XIII. Kebersihan Repositori | PASS | Tim menyimpan bukti lokal di `local/`; tim tidak meng-commit berkas sementara. |

Tidak ada pelanggaran. Tim tidak mengisi Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/035-menu-icon-motion/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/
│   └── requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
code/android-agent/app/src/main/java/org/openparentalguard/agent/
├── MainActivity.kt
├── pairing/QrScannerActivity.kt
├── permission/PermissionActivity.kt
├── report/Diagnostics.kt
├── service/AppMonitorAccessibilityService.kt
├── service/WebFilterService.kt
├── sync/Consent.kt
├── sync/DeviceOwnerTier.kt
└── ui/{AboutActivity,BlockActivity,EdgeToEdge,PagariActivity,PagariBottomSheet,PagariViews,ReportActivity}.kt
code/android-agent/app/src/main/res/
├── drawable/
│   ├── ic_arrow_back.xml
│   ├── ic_chevron_right.xml
│   ├── ic_more_vert.xml
│   ├── ic_notification.xml
│   ├── ic_pagari_symbol.xml
│   └── [ikon custom baru per menu]
├── anim/
│   ├── pagari_fade_in.xml
│   ├── pagari_fade_out.xml
│   └── [animasi enter/exit baru]
├── values/
│   ├── ids.xml
│   ├── strings.xml
│   ├── colors.xml
│   ├── dimens.xml
│   ├── styles.xml
│   └── themes.xml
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

**Structure Decision**: Semua perubahan berada di agen Android dan spesifikasi fitur. Logika kebijakan tetap di inti Rust. Helper UI bersama tinggal di `PagariViews`, `PagariMotion`, `PagariBottomSheet`, dan `EdgeToEdge`. Ikon drawable XML lokal ditempatkan di `res/drawable/`. Animasi baru ditempatkan di `res/anim/`.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- Ikon VectorDrawable XML lokal di `res/drawable/` (path Lucide ISC dari Iconify dikonversi offline, tanpa dependensi runtime).
- Ease-out easing curve untuk animasi motion.
- Respons visual optimistic UI maksimal 100 ms.
- Skeleton screen meniru tata letak konten asli (jumlah baris, posisi elemen).
- Animasi enter/exit pada setiap layar yang ditutup lewat kontrol dalam aplikasi.
- Setiap ikon memiliki contentDescription untuk TalkBack.
- Ikon berwarna sesuai status (`ACTIVE` hijau, `INACTIVE` merah, `UNSUPPORTED` abu-abu).
- Skeleton dan optimistic UI bekerja bersama tanpa bentrokan.

## Phase 0: Research

Keluaran: [research.md](research.md). Tim mencatat semua keputusan teknis dan alternatif yang ditolak.

## Phase 1: Design

Keluaran: [data-model.md](data-model.md) dan [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada perubahan inti, protokol, skema, dependensi, atau arsitektur. Tidak ada pelanggaran untuk Complexity Tracking.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
