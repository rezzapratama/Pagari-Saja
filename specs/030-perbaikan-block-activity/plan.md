# Implementation Plan: Perbaikan Layar Blokir Fokus yang Tertinggal

**Branch**: `030-perbaikan-block-activity` | **Date**: 2026-12-24 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/030-perbaikan-block-activity/spec.md`

## Summary

Layar blokir fokus masih muncul setelah sesi selesai karena dua sebab. Pertama, layar itu memakai task yang sama dengan `MainActivity`. Kedua, layar itu tidak pernah ditutup saat sesi fokus berakhir. Perbaikan mengisolasi task layar blokir, menutupnya saat sesi fokus tidak berlaku, dan mempertahankan tombol Back menuju HOME. Tidak ada perubahan pada inti Rust, protokol sinkronisasi, format aturan, atau dashboard.

## Technical Context

**Language/Version**: Kotlin (agen Android), Gradle Android plugin 8.7, Kotlin 2.0.21, JDK 17.

**Primary Dependencies**: Tidak ada dependensi baru. Memakai AndroidX Activity/AppCompat yang sudah ada, `FocusStore`, helper `opg-core` yang sudah diekspor (`focusRemainingMs`, `focusEffectiveNow`), dan `FocusNotice` yang sudah berjalan.

**Storage**: Tidak ada perubahan skema. Layar membaca preferensi `focus` yang sudah ada lewat `FocusStore`.

**Testing**: Uji JVM `./gradlew testDebugUnitTest`, build `./gradlew assembleDebug`, uji instrumentasi `./gradlew connectedDebugAndroidTest`, dan skenario perangkat di [quickstart.md](quickstart.md).

**Target Platform**: Android `minSdk 26`, `targetSdk 35`; verifikasi perangkat vivo V2440 Android 16/API 36.

**Project Type**: Mobile app (agen anak Android).

**Performance Goals**: Layar blokir fokus menutup sendiri paling lambat 2 detik setelah sesi berakhir saat perangkat aktif. Penghentian lebih awal menutup layar dalam satu tick sinkronisasi (paling lambat 30 detik).

**Constraints**: Tanpa server developer. Tanpa dependensi atau layanan baru. Perilaku blokir batas waktu, downtime, dan blokir paket tidak berubah. Isi layar dan dukungan TalkBack tetap. Argumen `focus` tetap memakai perhitungan waktu inti Rust.

**Scale/Scope**: Satu layar blokir aktif per upaya blokir. Perubahan hanya pada siklus hidup layar blokir fokus dan penempatan task-nya.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Perbaikan hanya shim Android. Sisa waktu dan waktu efektif tetap memakai fungsi inti Rust yang sudah ada. |
| II. Tanpa Server Developer | PASS | Tidak ada layanan atau backend baru. |
| III. Local-First | PASS | Tidak ada data baru. Layar hanya membaca preferensi fokus lokal. |
| IV. Enkripsi End-to-End | PASS | Tidak menyentuh transport atau kunci. |
| V. Terbuka dan Dapat Diaudit | PASS | Keputusan dicatat di `research.md` dan `docs/decisions.md` bila perlu. |
| VI. Test-First untuk Logika Inti | PASS | Uji JVM untuk helper status fokus, uji instrumentasi untuk siklus hidup dan Back, uji perangkat untuk tumpukan task. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia baru. |
| VIII. Kode Rapi dan Modular | PASS | Perubahan kecil di `BlockActivity`, `FocusStore`, `FocusNotice`, dan `SyncClient`. |
| IX. Penanganan Galat Konsisten | PASS | Aktivitas tertutup aman saat preferensi hilang, rusak, atau sesi sudah nol. |
| X. Kompatibilitas Terjaga | PASS | Tidak ada perubahan JSON aturan, protokol, atau permukaan UniFFI. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak mengubah batas crate, model transport, penyimpanan, atau FFI. |
| XII. Pemisahan Folder Bertanggung Jawab | PASS | Perubahan di `code/android-agent` dan `specs/030-perbaikan-block-activity`. |
| XIII. Kebersihan Repositori | PASS | Tidak ada artefak kerja yang ditambahkan. |

Tidak ada pelanggaran. Complexity Tracking tidak diisi.

## Project Structure

### Documentation (this feature)

```text
specs/030-perbaikan-block-activity/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/
│   └── requirements.md
└── tasks.md              # Dibuat oleh /speckit-tasks
```

Direktori `contracts/` tidak dibuat karena tidak ada kontrak eksternal atau protokol yang berubah.

### Source Code (repository root)

```text
code/android-agent/app/src/main/
├── AndroidManifest.xml                         # taskAffinity, noHistory, excludeFromRecents
└── java/org/openparentalguard/agent/
    ├── sync/FocusStore.kt                      # helper status fokus yang dapat diuji JVM
    ├── sync/FocusNotice.kt                     # tutup layar saat sisa waktu nol
    ├── sync/SyncClient.kt                      # tutup layar saat sesi dihapus/diganti
    └── ui/BlockActivity.kt                     # validasi onResume, timer, penutupan task

code/android-agent/app/src/test/java/org/openparentalguard/agent/
    └── sync/FocusStoreTest.kt                  # uji helper status fokus

code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/
    ├── BlockActivityAccessibilityTest.kt       # regresi TalkBack dan Back
    └── BlockActivityFocusLifecycleTest.kt      # layar fokus aktif vs kedaluwarsa
```

**Structure Decision**: Semua perubahan tinggal di agen Android. Sisa waktu dan waktu efektif sudah dihitung `opg-core`; layar hanya membaca hasilnya. Tidak ada logika kebijakan baru di Kotlin.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- `BlockActivity` memakai `taskAffinity` unik, `noHistory`, dan `excludeFromRecents`. Layar tidak berbagi task dengan `MainActivity` dan selesai saat ditinggalkan.
- `BlockActivity` memeriksa ulang sesi fokus di `onCreate`/`onResume` dan memasang timer pada sisa waktu fokus. Layar menutup dengan `finishAndRemoveTask()` saat sesi hilang, habis, atau diganti.
- `FocusNotice` menutup layar aktif saat sisa waktu nol. `SyncClient` menutup layar aktif saat sesi dihapus atau diganti.
- Tombol Back dan tombol kembali ke perangkat tetap membuka HOME lalu menutup task layar blokir.
- Validasi otomatis hanya berlaku untuk alasan fokus. Alasan blokir lain tidak berubah perilakunya.

## Phase 0: Research

Keluaran: [research.md](research.md). Semua keputusan teknis dan alternatif yang ditolak tercatat di sana.

## Phase 1: Design

Keluaran: [data-model.md](data-model.md) dan [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada perubahan inti Rust, protokol, skema, atau dependensi. Tidak ada pelanggaran yang perlu dicatat di Complexity Tracking.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
