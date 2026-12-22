# Implementation Plan: Focus Mode dan Pengingat 5 Menit

**Branch**: `022-focus-mode-pengingat` | **Date**: 2026-12-23 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/022-focus-mode-pengingat/spec.md`

## Summary

Focus Mode adalah jendela blokir sementara yang dimulai orang tua dari dashboard untuk satu ponsel anak. Aturan sesi ikut dalam JSON aturan per perangkat yang sudah ada, dievaluasi mesin kebijakan bersama, dan ditegakkan oleh jalur penangguhan aplikasi yang sudah ada. Ponsel anak menyimpan waktu berakhir, menampilkan sisa waktu, dan mengirim satu pengingat saat tersisa lima menit. Tidak ada server developer dan tidak ada layanan baru.

## Technical Context

**Language/Version**: Rust 2021 (`opg-core`, `src-tauri` dashboard), Kotlin (agen Android), TypeScript (UI dashboard).

**Primary Dependencies**: tidak ada dependensi baru. Memakai `serde`/`uniffi`, mesin kebijakan `opg-core`, `DeviceOwnerTier`, dan notifikasi Android yang sudah ada.

**Storage**: JSON aturan per perangkat di dashboard (berkas data yang sudah ada); preferensi Android untuk salinan sesi dan status pengingat.

**Testing**: `cargo test` dan `cargo clippy --all-targets -- -D warnings` di `opg-core` dan dashboard; `./gradlew testDebugUnitTest` dan `assembleDebug` di Android; `npm test` untuk UI.

**Target Platform**: Android `minSdk 26`, `targetSdk 35`; dashboard desktop Tauri.

**Project Type**: Multi-platform. Logika sesi di inti Rust, penegakan di agen Android, kontrol di dashboard.

**Performance Goals**: Blokir berlaku dalam satu tick aksesibilitas setelah sesi diterima; pengingat muncul dalam 30 detik dari sisa lima menit.

**Constraints**: Tanpa server developer. Tanpa layanan latar baru bila layanan yang ada cukup. Sesi tidak dapat dihentikan dari ponsel anak. Jam yang diubah tidak memperpanjang sesi. Aplikasi darurat, Pengaturan, dan aksesibilitas tidak pernah diblokir.

**Scale/Scope**: Satu sesi aktif per ponsel anak; sesi baru menggantikan sesi lama. Durasi 5 sampai 120 menit.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Evaluasi sesi dan sisa waktu di `opg-core`; Kotlin hanya menyimpan dan menegakkan. |
| II. Tanpa Server Developer | PASS | Sesi dikirim lewat sinkronisasi yang sudah ada. Tidak ada layanan baru. |
| III. Local-First | PASS | Data sesi tinggal di perangkat yang dipasangkan. |
| IV. Enkripsi End-to-End | PASS | Memakai jalur sinkronisasi terenkripsi dan ter-pin yang sama. |
| V. Terbuka dan Dapat Diaudit | PASS | Kontrak dan keputusan ditulis di `specs/022-...` dan `docs/`. |
| VI. Test-First untuk Logika Inti | PASS | Uji Rust untuk evaluasi sesi dan sisa waktu; uji JVM untuk penyimpanan; uji perangkat untuk notifikasi dan blokir. |
| VII. Tanpa Rahasia di Repositori | PASS | Tidak ada rahasia baru. |
| VIII. Kode Rapi dan Modular | PASS | Modul `policy::focus` di inti; pembungkus tipis di platform. |
| IX. Penanganan Galat Konsisten | PASS | Durasi tidak sah dan waktu berakhir yang hilang ditolak dengan galat domain. |
| X. Kompatibilitas Terjaga | PASS | Field JSON baru bersifat aditif; klien lama mengabaikannya. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Memakai batas crate dan model transport yang ada; tidak ada pemindahan logika ke platform. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Perubahan di `code/opg-core`, `code/android-agent`, `code/desktop-dashboard`, `specs/022-...`. |
| XIII. Kebersihan Repositori | PASS | Tidak ada artefak kerja. |

Tidak ada pelanggaran. Complexity Tracking tidak diisi.

## Project Structure

### Documentation (this feature)

```text
specs/022-focus-mode-pengingat/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── focus-session.md
└── tasks.md
```

### Source Code (repository root)

```text
code/opg-core/src/policy/
├── model.rs        # FocusSession dan field FamilyRules.focus (aditif)
├── focus.rs        # Validasi sesi, sisa waktu, dan keputusan blokir (murni)
└── decision.rs     # Urutan keputusan memakai focus sebelum downtime

code/android-agent/app/src/main/java/org/openparentalguard/agent/
├── sync/RulesStore.kt        # Membaca sesi dari JSON aturan
├── sync/FocusStore.kt        # Salinan sesi, waktu berakhir, status pengingat
├── sync/DeviceOwnerTier.kt   # Menambah paket sesi ke penangguhan yang ada
├── sync/SyncClient.kt        # Menyimpan sesi setelah tarik aturan
├── service/                  # Notifikasi sisa waktu dan pengingat
└── ui/                       # Tampilan sisa waktu di layar anak

code/desktop-dashboard/
├── src/main.ts               # Form mulai/hentikan dan status sesi
├── index.html                # Kontrol durasi dan daftar aplikasi
└── src-tauri/src/
    ├── lib.rs                # Perintah get/start/stop focus
    ├── sync.rs               # Menyimpan sesi ke aturan perangkat
    └── access.rs             # Perintah baru masuk daftar akses
```

**Structure Decision**: Sesi adalah bagian dari aturan per perangkat, jadi tidak ada protokol baru. Inti mengevaluasi, platform menegakkan.

## Design Decisions

Rincian di [research.md](research.md). Ringkas:

- Sesi disimpan sebagai field aditif `focus` di `FamilyRules`, bukan sebagai jadwal downtime.
- Waktu berakhir disimpan sebagai waktu absolut ditambah durasi dan jam monoton. Sisa waktu memakai nilai terkecil, sehingga mengubah jam tidak memperpanjang sesi.
- Penegakan memakai jalur penangguhan `DeviceOwnerTier` dan jalur aksesibilitas yang sudah ada.
- Pengingat dikirim sekali oleh layanan latar yang ada saat sisa waktu lima menit.
- Aplikasi `always_allowed`, telepon darurat, Pengaturan, dan aksesibilitas dikecualikan.

## Phase 0: Research

Keluaran: [research.md](research.md).

## Phase 1: Design

Keluaran: [data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada layanan atau crate baru, dan kontrak JSON hanya bertambah.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
