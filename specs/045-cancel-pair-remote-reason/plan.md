# Implementation Plan: Pembatalan pairing dari telepon

**Branch**: `claude/spec-045-ulang` | **Date**: 2026-12-29 | **Spec**: [spec.md](./spec.md)

## Summary

Dasbor menerima `POST /cancel-pair` dengan token dan release code, lalu menghapus pairing yang baru dibuat dan belum pernah menerima status. Penanda "sudah menerima status" disimpan ke disk sebelum diubah di memori. Alasan kegagalan sesi kamera (`reason`) dipisah ke spec 046. Cabang ini dimulai ulang dari `origin/main` (`6ddc0fe`). Tidak ada kode lama yang dibawa. Setiap perubahan kode ditulis setelah tes merah.

## Technical Context

**Language/Version**: Rust 2021 (desktop src-tauri); Kotlin (Android, minSdk 26, JDK 17)
**Primary Dependencies**: tiny_http (TLS), serde, rustls-pki-types (desktop); `TlsPinning` (Android)
**Storage**: `paired-devices.json` (berkas pairing dasbor). Tidak ada migrasi: field baru memakai `#[serde(default)]`
**Testing**: `cargo test --lib` (desktop src-tauri), `./gradlew testDebugUnitTest` (Android)
**Target Platform**: dasbor desktop (Tauri), telepon Android
**Project Type**: monorepo multi-platform
**Performance Goals**: pembatalan selesai dalam satu permintaan lokal (tidak diukur secara numerik; batas waktu tidak ditetapkan di spec)
**Constraints**: kontrak aditif; tanpa server developer; tanpa rahasia di log
**Scale/Scope**: satu endpoint baru, satu penanda baru di pairing, satu panggilan di aplikasi telepon

## Constitution Check

*GATE: lulus sebelum Phase 0. Dicek ulang setelah Phase 1.*

| Prinsip | Status | Catatan |
|---------|--------|---------|
| I. Inti Bersama, Shim Tipis | Lulus | Aturan pembatalan (jendela, status, release code) ada di handler pairing dasbor (Rust), sama seperti pairing yang sudah ada. Telepon hanya memanggil dan mencatat galat. Tidak ada aturan bisnis di Kotlin. |
| II. Tanpa Server Developer | Lulus | Semua lewat LAN. Tidak ada layanan baru. |
| III. Local-First | Lulus | Tidak ada data baru yang keluar dari perangkat. |
| IV. Enkripsi End-to-End | Lulus | Pembatalan lewat TLS yang dipin ke sertifikat pairing. Token dan code di body JSON, bukan query string. |
| V. Terbuka dan Dapat Diaudit | Lulus | Pembatalan yang berhasil dicatat di log audit tanpa rahasia. |
| VI. Test-First untuk Logika Inti | Lulus | Setiap perubahan kode didahului tes merah. Tidak ada pengecualian. |
| VII. Tanpa Rahasia di Repositori | Lulus | Tes memakai nilai contoh. Tidak ada rahasia baru. |
| VIII. Kode Rapi dan Modular | Lulus | Satu tujuan: pembatalan pairing. Alasan kamera dipisah ke spec 046. |
| IX. Penanganan Galat Konsisten | Lulus | `doCancel` mencatat galat ke `LastErrorStore` lalu mengembalikan `false` (T023 sampai T024). Penyimpanan penanda gagal dijawab 500 dan state lama tetap utuh, dengan urutan simpan sebelum mutasi lain (T007, T008). |
| X. Kompatibilitas Terjaga | Lulus | Perubahan aditif. Telepon lama tidak memanggil endpoint baru. Regresi `/status` (T004). Pairing lama tanpa release code tetap terbaca dan ditolak 401 (T028). |
| XI. Arsitektur Beku | Lulus | `RemoteFrame` dan UniFFI tidak diubah. Tidak ada ekspor FFI baru. |
| XII. Pemisahan Folder | Lulus | Berkas berada di folder yang sudah ada. |
| XIII. Kebersihan Repositori | Lulus | Laporan uji lokal tetap di `.specify/bugs/` yang diabaikan git. |

**Hasil**: semua prinsip lulus. Complexity Tracking kosong.

## Keputusan Desain

- **Penanda tahan restart (FR-003)**: `PairedDevice` mendapat `#[serde(default)] status_seen: bool`. Urutan saat `/status` pertama diterima: (1) salin daftar perangkat dan set penanda di salinan, (2) simpan ke `paired-devices.json`, (3) bila berhasil, ganti daftar di memori dan catat status, lalu jawab 200. Bila (2) gagal, memori tidak berubah dan jawabannya 500 `status_not_saved`.
- **Pemeriksaan pembatalan**: `decide_cancel` menolak 409 `too_old` bila `status_seen` atau bila `SyncState.statuses` memuat token. Kedua sumber dicek agar pengaman di memori tetap berlaku.
- **Simpan gagal saat batal**: salinan daftar dibuat sebelum penghapusan. Bila simpan gagal, daftar di memori dikembalikan dan jawabannya 500 `cancel_not_saved`.
- **Galat di telepon (FR-009)**: `PairingClient.doCancel` menangkap `Exception`, mencatat kode tetap ke `LastErrorStore.record`, lalu mengembalikan `false`. Tidak ada blok kosong.
- **Sisi telepon saat `/status` gagal (FR-006)**: `pushStatus` melempar galat non-2xx dan dicoba ulang pada tick berikutnya. Pairing di telepon tidak berubah. Diverifikasi pada T027. Usulan awal bahwa telepon "tidak menganggap dirinya terpasang" ditarik: tidak sesuai kode dan tidak diperlukan, karena penanda dan penolakan ada di dasbor.
- **Hubungan dengan `unpair` yang ada (H-03)**: pola simpan-lalu-pulihkan sama dengan `PairingState::unpair` dan dipakai ulang bentuknya. Perbedaan yang disengaja: `unpair` menulis entri di `released` agar telepon menerima 410 dan melepas diri. Pembatalan tidak menulis `released`, karena pairing yang dibatalkan tidak perlu dilepas oleh telepon dan FR-004 hanya mengizinkan perubahan pada satu perangkat. Helper tidak dibagi, karena bentuk kedua fungsi berbeda di langkah tambahan itu.
- **Pemicu pembatalan (FR-005)**: tombol BATAL di dialog konfirmasi setelah pairing berhasil. Fungsi murni `shouldSendCancel` (T025 sampai T026) memastikan hanya kasus itu yang memanggil `cancel`. Kabel UI di `MainActivity` tidak diuji unit dan diverifikasi manual di quickstart bagian 3 (H-A).
- **Kunci tunggal (H-D)**: `handle_status` dan `decide_cancel` memegang kunci pairing sepanjang cek token, salin, simpan, dan ganti daftar. Tidak ada jeda di antara keduanya, sehingga `handle_pair` atau `unpair` tidak bisa menyisipkan perubahan di tengah. Rollback saat simpan gagal dilakukan di bawah kunci yang sama.
- **Satu baris log saat simpan gagal (H-B)**: jalur pembatalan dan `/status` memakai varian simpan yang tidak mencetak sendiri, sehingga galat hanya tercatat sebagai satu baris dari handler. Varian ini adalah tugas kode yang harus dibuat dan diuji lewat T011 dan T007.
- **Utang yang dicatat (M3)**: `/release` dan `/rules` masih memakai token dan code di query string. Itu di luar spec ini dan dicatat sebagai utang untuk spec berikutnya (Prinsip V).
- **Alasan kamera**: tidak ada di spec ini. Dipindah ke spec 046 (`reason`, `chooseFailureReason` di inti, pesan dasbor). Nomor 046 dicek belum dipakai di repo dan `opg-notes/drafts`.

## Project Structure

### Documentation (this feature)

```text
specs/045-cancel-pair-remote-reason/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/cancel-pair.md
├── checklists/requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
code/desktop-dashboard/src-tauri/src/pairing.rs   # PairedDevice.status_seen, mark_status_seen, decide_cancel, cancel_pair_at, route /cancel-pair
code/desktop-dashboard/src-tauri/src/sync.rs      # handle_status: simpan penanda dulu, lalu memori
code/android-agent/app/src/main/java/org/openparentalguard/agent/
  pairing/PairingClient.kt                        # cancel, doCancel
  MainActivity.kt                                 # panggil cancel saat BATAL
  report/LastErrorStore.kt                        # dipakai doCancel (sudah ada)
```

**Structure Decision**: tetap pada batas folder yang ada. Tidak ada modul baru.

## Catatan Tambahan: Observabilitas (FR-008, FR-010)

- Belum ada fondasi Correlation ID di repo. Dasbor membuat Correlation ID per permintaan pembatalan, mengembalikannya di header `X-Correlation-Id`, dan memakainya di baris log. Fungsi murni `cancel_log_line(cid, peristiwa, kode)` membentuk baris log tanpa token atau release code.
- Log memakai `eprintln!` sesuai pola yang ada.
- Penerapan ke seluruh repo berada di spec terpisah.

## Catatan Tambahan: Risiko Residual (D6, C1)

- Token dan release code dikirim di body JSON, bukan query string. Query string tercatat di log akses dan proxy LAN, sehingga melanggar Prinsip IV. Keputusan koordinator 2026-12-30, menjawab C-02 analisis kedua. Endpoint ini baru, sehingga tidak ada kompatibilitas yang harus dijaga.
- Jaringan putus saat BATAL: pairing tetap ada di dasbor sampai orang tua menghapusnya manual. Risiko residual yang diterima (lihat Edge Cases di spec).

## Catatan Tambahan: Istilah `too_old` (B3)

Kode 409 `too_old` juga dipakai untuk pairing yang sudah menerima status. Nama dipertahankan karena kontrak ini aditif dan belum dirilis. Teks respons menjelaskan penyebab.

## Catatan Tambahan: Urutan Tahap (D4)

Spec ini dimulai dari `origin/main` `6ddc0fe`. Kode dari cabang lama `claude/spec-045-redo` tidak dibawa. Cabang lama dan PR 162 dibiarkan apa adanya. Urutan yang berlaku: spec, clarify, plan, tasks, analyze (subagent, hanya baca), gate dari laporan asli, tes merah, implementasi.

## Complexity Tracking

Tidak ada pelanggaran prinsip. Tidak ada pengecualian yang dicatat.
