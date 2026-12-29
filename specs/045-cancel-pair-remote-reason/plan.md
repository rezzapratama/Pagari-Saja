# Implementation Plan: Pembatalan pairing dan alasan kegagalan sesi kamera

**Branch**: `claude/spec-045-cancel-reason` | **Date**: 2026-12-29 | **Spec**: [spec.md](./spec.md)

## Summary

Dua perbaikan kontrak aditif dari uji vivo. (1) Dasbor menerima `POST /cancel-pair` dengan token dan release code, lalu menghapus pairing yang baru dibuat dan belum pernah menerima status. (2) `RemoteFrame` membawa `reason` opsional saat sesi kamera gagal, dan dasbor menampilkan pesan yang sesuai. Kode awal sudah ada di cabang ini (commit `de2de98` dan `9eca0b1`) dan dijadikan bahan rencana ini.

## Technical Context

**Language/Version**: Rust 2021 (opg-core, desktop src-tauri); Kotlin (Android, minSdk 26, JDK 17); TypeScript (dashboard Tauri)
**Primary Dependencies**: tiny_http (TLS), serde, rustls-pki-types (desktop), UniFFI (opg-core, tidak untuk RemoteFrame)
**Storage**: `paired-devices.json`, `SyncState` in-memory dan dipersistensikan; tidak ada migrasi
**Testing**: `cargo test` (opg-core, desktop src-tauri), `node --test` (dashboard), `testDebugUnitTest` dan `androidTest` (Android)
**Target Platform**: dasbor desktop (Tauri), telepon Android
**Project Type**: monorepo multi-platform, inti bersama di Rust
**Performance Goals**: pembatalan selesai dalam satu permintaan lokal
**Constraints**: kontrak aditif; tanpa server developer; tanpa rahasia di log
**Scale/Scope**: satu endpoint baru, satu field baru, satu pesan UI baru

## Constitution Check

*GATE: lulus sebelum Phase 0. Dicek ulang setelah Phase 1.*

| Prinsip | Status | Catatan |
|---------|--------|---------|
| I. Inti Bersama, Shim Tipis | Lulus | Aturan pembatalan dan `reason` tinggal di opg-core dan handler pairing. Shim Android hanya memanggil dan memetakan alasan. |
| II. Tanpa Server Developer | Lulus | Semua lewat LAN. Tidak ada layanan baru. |
| III. Local-First | Lulus | Tidak ada data baru yang keluar dari perangkat. |
| IV. Enkripsi End-to-End | Lulus | Pembatalan lewat TLS yang dipin ke sertifikat pairing. |
| V. Terbuka dan Dapat Diaudit | Lulus | Keputusan dicatat di spec dan research. Pembatalan tercatat di audit. |
| VI. Test-First untuk Logika Inti | **Sebagian, diperbaiki** | Kode awal (`de2de98`, `9eca0b1`) dibuat sebelum spec ini dan tes ditulis bersama kode. Perbaikan: tes baru ditulis lebih dulu dan dibuktikan merah (T005 sampai T008, T025, T026). Tes Kotlin pembatalan (`CancelPairingTest`) dibuktikan merah terhadap kode pra-fitur sebelum implementasi dimasukkan kembali (T008, T015). Lihat Complexity Tracking. |
| VII. Tanpa Rahasia di Repositori | Lulus | Tes memakai nilai contoh (`tok`, `rel-1`). Tidak ada rahasia baru. |
| VIII. Kode Rapi dan Modular | Lulus | Satu handler baru dan satu fungsi pemetaan. Tidak ada abstraksi baru. |
| IX. Penanganan Galat Konsisten | Lulus | Galat dipetakan ke kode tetap; pesan UI berbahasa Indonesia. |
| X. Kompatibilitas Terjaga | Lulus | Perubahan aditif. Uji dua arah disebut di quickstart dan data model. |
| XI. Arsitektur Beku | Lulus | Tidak ada batas crate atau model transport yang berubah. |
| XII. Pemisahan Folder | Lulus | Berkas berada di folder yang sudah ada. |
| XIII. Kebersihan Repositori | Lulus | Laporan uji lokal tetap di `.specify/bugs/` yang diabaikan git. |

**Hasil awal**: lulus, dengan satu pelanggaran VI yang dijustifikasi.

## Project Structure

### Documentation (this feature)

```text
specs/045-cancel-pair-remote-reason/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/cancel-pair.md
├── checklists/requirements.md
└── tasks.md          # dibuat oleh /speckit-tasks
```

### Source Code (repository root)

```text
code/opg-core/src/events/remote.rs              # field reason, audit_summary
code/desktop-dashboard/src-tauri/src/pairing.rs # handle_cancel_pair, route /cancel-pair
code/desktop-dashboard/src-tauri/src/sync.rs    # pembacaan reason, audit remote.refused
code/desktop-dashboard/src-tauri/src/lib.rs     # CertPin (sudah ada), pairing info
code/desktop-dashboard/src/remote-reason.ts     # pesan per alasan
code/desktop-dashboard/src/main.ts              # caption sesi gagal
code/android-agent/app/src/main/java/org/openparentalguard/agent/
  pairing/PairingClient.kt                      # cancel, doCancel
  MainActivity.kt                               # panggil cancel saat BATAL
  sync/SyncClient.kt                            # refused(reason), captureFailure
  sync/SyncProtocol.kt                          # RemoteFrame.reason
  remote/RemoteSessionNotice.kt                 # kondisi izin dan kanal (R3)
  remote/RemoteFailureReason.kt                 # chooseFailureReason, fungsi murni urutan FR-006
```

**Structure Decision**: tetap pada batas folder yang ada. Tidak ada modul baru.

## Catatan Tambahan: Observabilitas dan Kontrak Galat (FR-010 sampai FR-012)

- Belum ada fondasi Correlation ID atau logging terstruktur di repo (dicek: tidak ada referensi di `code/`). Pairing memakai `eprintln!`.
- Lingkup 045: dasbor membuat Correlation ID per permintaan pembatalan (header `X-Correlation-Id`, bila tidak ada) dan mengembalikannya di respons. Fungsi murni `cancel_log_line(cid, peristiwa, kode)` membentuk baris log tanpa token atau release code (tasks T038, T039). Log memakai `eprintln!` sesuai pola yang ada.
- Kontrak galat seragam dicatat di `contracts/cancel-pair.md` untuk Rust, Tauri, Android, dan iOS.
- Tidak ada blok `catch` kosong di jalur 045 (tasks T040).
- Penerapan ke seluruh repo (pairing lama, perintah lain, iOS) berada di spec terpisah.

## Catatan Tambahan: Penanda Status Tahan Restart (FR-003)

Temuan keamanan pada `899946a`: pemeriksaan "sudah menerima status" hanya memakai `SyncState.statuses` di memori. Setelah restart, pairing yang sudah berjalan bisa dibatalkan. Perbaikan (tasks T041 sampai T043):
- `PairedDevice` mendapat `#[serde(default)] status_seen: bool`. Berkas lama tetap terbaca dengan nilai `false`.
- `handle_status` mengset penanda lewat fungsi murni `mark_status_seen(devices, token) -> bool` saat status pertama diterima, sambil memegang kunci sync lalu pairing, dan menyimpan `devices_file`.
- `decide_cancel` menolak bila `status_seen` atau bila `statuses` memuat token. Pembatalan yang berhasil dicatat di log audit.
- Bila penyimpanan gagal, penanda tetap diset di memori dan galat dicatat, sehingga pembatalan tetap tertolak sampai restart. Ini sengaja fail-closed.

## Catatan Tambahan: Urutan Alasan

Urutan tetap di FR-006 (no_consent, expired, notifications_off, channel_blocked, camera_permission_denied, capture_failed, too_large) diputuskan di analyze putaran kedua (A3): untuk pasangan "atau", `notifications_off` didahulukan atas `channel_blocked`, dan `camera_permission_denied` didahulukan atas `capture_failed`.

## Complexity Tracking

| Pelanggaran | Mengapa diperlukan | Alternatif yang ditolak |
|-------------|--------------------|-------------------------|
| Prinsip VI: kode awal dibuat sebelum spec dan tes ditulis bersama kode | Bug uji vivo perlu cepat diperbaiki. Kode awal dari `de2de98` dan `9eca0b1` dikeluarkan dari PR 160 dan dijadikan bahan spec 045. Bukti merah dan urutan tes-dulu dikerjakan pada tahap implement (tasks T005 sampai T008, T026). | Membongkar commit dan menulis ulang dari nol (ditolak: boros, hasil sama). |
