# Implementation Plan: Pembatalan pairing dan alasan kegagalan sesi kamera

**Branch**: `claude/spec-045-redo` | **Date**: 2026-12-29 | **Spec**: [spec.md](./spec.md)

## Summary

Dua perbaikan kontrak aditif dari uji vivo. (1) Dasbor menerima `POST /cancel-pair` dengan token dan release code, lalu menghapus pairing yang baru dibuat dan belum pernah menerima status. (2) `RemoteFrame` membawa `reason` opsional saat sesi kamera gagal, dan dasbor menampilkan pesan yang sesuai. Kode awal sudah ada di cabang ini (commit `de2de98` dan `9eca0b1`) dan dijadikan bahan rencana ini.

## Technical Context

**Language/Version**: Rust 2021 (opg-core, desktop src-tauri); Kotlin (Android, minSdk 26, JDK 17); TypeScript (dashboard Tauri)
**Primary Dependencies**: tiny_http (TLS), serde, rustls-pki-types (desktop), UniFFI (opg-core, tidak untuk RemoteFrame)
**Storage**: `paired-devices.json`, `SyncState` in-memory dan dipersistensikan; tidak ada migrasi
**Testing**: `cargo test` (opg-core, desktop src-tauri), `node --test` (dashboard), `testDebugUnitTest` dan `androidTest` (Android)
**Target Platform**: dasbor desktop (Tauri), telepon Android
**Project Type**: monorepo multi-platform, inti bersama di Rust
**Performance Goals**: pembatalan selesai dalam satu permintaan lokal (tidak diukur secara numerik; batas waktu tidak ditetapkan di spec)
**Constraints**: kontrak aditif; tanpa server developer; tanpa rahasia di log
**Scale/Scope**: satu endpoint baru, satu field baru, satu pesan UI baru

## Constitution Check

*GATE: lulus sebelum Phase 0. Dicek ulang setelah Phase 1.*

| Prinsip | Status | Catatan |
|---------|--------|---------|
| I. Inti Bersama, Shim Tipis | **Belum lulus, dicatat di Complexity Tracking** | Aturan pembatalan dan `reason` tinggal di opg-core dan handler pairing. Pemilihan alasan `chooseFailureReason` (urutan FR-006) masih di Kotlin. Lihat Complexity Tracking. |
| II. Tanpa Server Developer | Lulus | Semua lewat LAN. Tidak ada layanan baru. |
| III. Local-First | Lulus | Tidak ada data baru yang keluar dari perangkat. |
| IV. Enkripsi End-to-End | Lulus | Pembatalan lewat TLS yang dipin ke sertifikat pairing. |
| V. Terbuka dan Dapat Diaudit | Lulus | Keputusan dicatat di spec dan research. Pembatalan tercatat di audit. |
| VI. Test-First untuk Logika Inti | **Pengecualian maintainer (lihat Complexity Tracking)** | Kode awal (`de2de98`, `9eca0b1`) dibuat sebelum spec ini dan tes ditulis bersama kode. Perbaikan: tes baru ditulis lebih dulu dan dibuktikan merah (T005 sampai T008, T025, T026). Tes Kotlin pembatalan (`CancelPairingTest`) dibuktikan merah terhadap kode pra-fitur sebelum implementasi dimasukkan kembali (T008, T015). Lihat Complexity Tracking. |
| VII. Tanpa Rahasia di Repositori | Lulus | Tes memakai nilai contoh (`tok`, `rel-1`). Tidak ada rahasia baru. |
| VIII. Kode Rapi dan Modular | **Dicatat di Complexity Tracking** | Satu handler baru dan satu fungsi pemetaan. Tidak ada abstraksi baru. |
| IX. Penanganan Galat Konsisten | **Belum lulus, dilacak T047 dan T048; penanda status dicatat di Complexity Tracking** | Galat dipetakan ke kode tetap; pesan UI berbahasa Indonesia. |
| X. Kompatibilitas Terjaga | Lulus | Perubahan aditif. Uji dua arah disebut di quickstart dan data model. |
| XI. Arsitektur Beku | Lulus | Tidak ada batas crate atau model transport yang berubah. |
| XII. Pemisahan Folder | Lulus | Berkas berada di folder yang sudah ada. |
| XIII. Kebersihan Repositori | Lulus | Laporan uji lokal tetap di `.specify/bugs/` yang diabaikan git. |

**Hasil akhir**: VI lulus dengan pengecualian maintainer. I, VIII, dan IX dicatat di Complexity Tracking dengan alasan dan alternatif. IX dan I menunggu persetujuan maintainer sebelum merge.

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
code/desktop-dashboard/src-tauri/src/pairing.rs # cancel_pair_at, route /cancel-pair
code/desktop-dashboard/src-tauri/src/sync.rs    # pembacaan reason, audit remote.refused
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
- Lingkup 045: dasbor membuat Correlation ID per permintaan pembatalan (header `X-Correlation-Id` pada setiap respons; dasbor tidak membaca ID dari telepon, sesuai FR-010) dan mengembalikannya di respons. Fungsi murni `cancel_log_line(cid, peristiwa, kode)` membentuk baris log tanpa token atau release code (tasks T038, T039). Log memakai `eprintln!` sesuai pola yang ada.
- Kontrak galat seragam dicatat di `contracts/cancel-pair.md` untuk Rust, Tauri, Android, dan iOS.
- Tidak ada blok `catch` kosong di jalur 045. Namun `PairingClient.doCancel` menelan galat tanpa log sampai T048 (lihat T040, T047, T048). Baris Prinsip IX di atas mencatat ini sebagai belum lulus.
- Penerapan ke seluruh repo (pairing lama, perintah lain, iOS) berada di spec terpisah.

## Catatan Tambahan: Penanda Status Tahan Restart (FR-003)

Temuan keamanan pada `899946a`: pemeriksaan "sudah menerima status" hanya memakai `SyncState.statuses` di memori. Setelah restart, pairing yang sudah berjalan bisa dibatalkan. Perbaikan (tasks T041 sampai T043):
- `PairedDevice` mendapat `#[serde(default)] status_seen: bool`. Berkas lama tetap terbaca dengan nilai `false`.
- `handle_status` mengset penanda lewat fungsi murni `mark_status_seen(devices, token) -> bool` saat status pertama diterima, sambil memegang kunci sync lalu pairing, dan menyimpan `devices_file`.
- `decide_cancel` menolak bila `status_seen` atau bila `statuses` memuat token. Pembatalan yang berhasil dicatat di log audit.
- Bila penyimpanan gagal, penanda tetap diset di memori dan galat dicatat, sehingga pembatalan tetap tertolak sampai restart. Ini sengaja fail-closed.

## Catatan Tambahan: Urutan Alasan

Urutan tetap hanya didefinisikan di FR-006 (sumber tunggal). Keputusan untuk pasangan "atau" diambil di analyze putaran kedua (A3): untuk pasangan "atau", `notifications_off` didahulukan atas `channel_blocked`, dan `camera_permission_denied` didahulukan atas `capture_failed`.

## Complexity Tracking

**Pengecualian Prinsip VI, diberikan oleh maintainer Rezza, 2026-12-29.** Cakupan terbatas pada logika lama yang ditulis sebelum tes di PR ini, yaitu isi implementasi dari `899946a`, `dc0f831`, `de2de98`, dan `9eca0b1` yang masuk ke `66f0bab` dan `6aeca45`. Pekerjaan baru di PR ini tidak termasuk pengecualian: perbaikan `doCancel` (FR-011) wajib tes merah dulu, dibuktikan gagal karena asersi, baru perbaikan. Pengecualian ini bukan keputusan agen dan tidak berlaku untuk fitur lain.


| Pelanggaran | Mengapa diperlukan | Alternatif yang ditolak |
|-------------|--------------------|-------------------------|
| Prinsip VI: kode awal dibuat sebelum spec dan tes ditulis bersama kode | Bug uji vivo perlu cepat diperbaiki. Kode awal dari `de2de98` dan `9eca0b1` dikeluarkan dari PR 160 dan dijadikan bahan spec 045. Bukti merah dan urutan tes-dulu dikerjakan pada tahap implement (tasks T005 sampai T008, T026). | Membongkar commit dan menulis ulang dari nol (ditolak: boros, hasil sama). |
| Prinsip IX: `PairingClient.doCancel` menelan galat di blok `catch` tanpa log atau `LastErrorStore.record` (kode dari `6aeca45`, bahan `de2de98`) | Dicatat apa adanya, bukan pengecualian permanen. Pelanggaran ini ditutup oleh T047 (tes merah karena asersi) dan T048 (perbaikan) di PR yang sama sebelum merge. **Belum disetujui maintainer.** Persetujuan maintainer diperlukan sebelum merge (Governance: "Ketidakpatuhan harus dijelaskan dan disetujui sebelum merge"). | Menunda ke spec terpisah (ditolak: FR-011 wajib untuk jalur 045). Membiarkan `catch` diam sampai PR berikut (ditolak: Prinsip IX melarang menelan galat). |

## Catatan Tambahan: Urutan Tahap dan Riwayat (D4)

Spec `34587d1` mendahului semua commit kode. Kode awal `66f0bab` dan `6aeca45` berasal dari bahan pra-spec (`de2de98`, `9eca0b1`, `899946a`) dan ditulis sebelum tahap analyze terakhir. Keduanya tercatat di riwayat dan di deskripsi PR. Analyze ulang dijalankan setelah kode ada untuk memeriksa cakupan, bukan untuk membenarkan urutan lama. Penyesuaian dokumen setelah itu tercatat di commit terpisah (`40e853e`, `4f2b76e`). Stamp analyze tidak dicatat sebelum ada persetujuan maintainer, sehingga tahap implement belum diulang.

## Catatan Tambahan: Risiko Residual (D6, C1)

- Token dan release code dikirim di query string `POST /cancel-pair?token=...&code=...`. Pola ini mengikuti `parse_token_from_query` di `sync.rs`. URL bisa tercatat di log akses atau proxy LAN. Alternatif body ditolak karena kontrak aditif sudah memakai query pada pola yang sama. Risiko ini dicatat di sini dan tidak diperbaiki di spec ini.
- Jaringan putus saat BATAL: pairing tetap ada di dasbor sampai orang tua menghapusnya manual. Ini risiko residual yang diterima (lihat Edge Cases di spec).

## Catatan Tambahan: Istilah `too_old` (B3)

Kode 409 `too_old` juga dipakai untuk pairing yang sudah menerima status. Nama dipertahankan karena kontrak ini aditif dan Prinsip X melarang mengganti nama API sebelum rilis tanpa spec. Teks respons menjelaskan penyebab.

| Prinsip I: pemilihan alasan `chooseFailureReason` (urutan FR-006) masih di Kotlin (`RemoteFailureReason.kt`) | Dicatat apa adanya, belum disetujui maintainer. Logika sudah diuji di Kotlin (T026, T027). Memindahkannya ke inti butuh ekspor UniFFI baru untuk `RemoteFrame`, yang mengubah permukaan publik (Prinsip X dan XI). | Pindah ke `opg-core` dengan ekspor UniFFI baru (ditolak sementara: perlu persetujuan maintainer). Pengecualian Prinsip I untuk fitur ini (ditolak: maintainer belum memutuskan). |
| Prinsip VIII: satu PR untuk dua tujuan (pembatalan pairing dan alasan kamera) | Kedua tujuan berasal dari satu uji vivo dan kode awalnya sudah bersama. Memecah sekarang menunda FR-006 dan FR-007. | Pecah jadi dua spec (ditolak: menunda FR-006 dan FR-007). Pertahankan satu PR dengan catatan ini (dipilih, belum disetujui maintainer). |
| Prinsip IX: penanda `status_seen` tetap terset di memori saat penyimpanan gagal | Pembatalan harus tetap tertolak sampai restart. Jika penanda di-rollback, pairing yang sudah menerima status bisa dibatalkan setelah restart (melanggar FR-003). Dicatat apa adanya, belum disetujui maintainer. | Rollback penanda saat simpan gagal (ditolak: membuka celah pembatalan setelah restart). |
