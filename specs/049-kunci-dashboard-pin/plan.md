# Implementation Plan: Kunci dashboard dengan PIN

**Branch**: `049-kunci-dashboard-pin` | **Date**: 2027-01-01 | **Spec**: [spec.md](spec.md)

## Summary

Brankas berversi di inti bersama membungkus satu kunci data dengan PIN dan kode pemulihan. Dashboard memuat rahasia lewat brankas dan menunda server sinkron sampai brankas terbuka.

## Technical Context

**Language/Version**: Rust (edisi yang dipakai tiap crate), TypeScript

**Primary Dependencies**: yang sudah ada di `opg-core` (argon2, hkdf, chacha20poly1305); baru di dashboard: `keyring`

**Storage**: satu berkas brankas di folder data; basis data berskema sama dengan nama baru, kuncinya di brankas, pengenal terbuka diganti pengenal semu di dashboard (`Storage` hanya bertambah satu fungsi `import_records`)

**Testing**: `cargo test` (`opg-core`, `src-tauri`), `npm test`

**Target Platform**: macOS, Windows, Linux

**Project Type**: desktop-app

**Performance Goals**: buka dengan PIN di bawah 3 detik

**Constraints**: tanpa server dan tanpa akun berbayar

**Scale/Scope**: satu dashboard, satu orang tua per komputer

## Constitution Check

| Principle | Pass / Violation | Note |
|---|---|---|
| I. Inti Bersama, Shim Tipis | Pass | Format brankas dan kripto di `opg-core`; dashboard hanya memanggil API sistem |
| II. Tanpa Server Developer | Pass | Semua lokal |
| III. Local-First | Pass | Tidak ada data keluar |
| IV. Enkripsi End-to-End | Pass | Transport tidak berubah |
| V. Terbuka dan Dapat Diaudit | Pass | Batas perlindungan tertulis |
| VI. Test-First untuk Logika Inti | Pass | Uji ditulis lebih dulu di tasks |
| VII. Tanpa Rahasia di Repositori | Pass | Uji memakai nilai buatan saat jalan |
| VIII. Kode Rapi dan Modular | Pass | Satu modul brankas |
| IX. Penanganan Galat Konsisten | Pass | `VaultError` dengan `thiserror`, pesan Indonesia |
| X. Kompatibilitas Terjaga | Pass | Migrasi teruji; rollback: otomatis sebelum komit; sesudahnya versi lama tidak mengubah brankas atau basis data baru, dan memasang versi baru memulihkan semua (FR-014). Wire dan UniFFI tidak berubah |
| XI. Arsitektur Beku Tanpa Persetujuan | Pass | Enkripsi data tersimpan disetujui maintainer: jawaban atas usulan "Enkripsi dengan PIN" (2027-01-01, cmsg_016kTmogb9rJ9QiMZT9oyoNK2jucgznoQ1vSbN63PZMUvB) dan pilihan "PIN + biometrik + kode pemulihan" (2027-01-01, cmsg_016kTmogb9rJ9QiMZT9oyoNK8VFSJ7NEJ2cETCpDUnrYXx). Alasan dan alternatif di research.md; migrasi di data-model.md |
| XII. Pemisahan Folder | Pass | Tidak ada folder baru |
| XIII. Kebersihan Repositori | Pass | Hanya spec dan kode |

## Project Structure

```text
code/opg-core/src/vault.rs                      # format, bungkus/buka kunci data
code/desktop-dashboard/src-tauri/src/vault.rs   # rahasia perangkat, satu penulis, pemindahan
code/desktop-dashboard/src-tauri/src/{lib,lock,access,cert,pairing,parent,sync,persist}.rs
code/desktop-dashboard/src/                     # layar kunci, setup, pengaturan
```

## Rancangan

1. `lock.rs` tetap pemilik status kunci dan jeda; pemeriksaan PIN diganti "brankas terbuka". Sebelum komit, PIN lama dan kode lama diperiksa terhadap hash lama.
2. Modul yang kini membaca berkas rahasia menerima isinya dari brankas dan menulis lewat satu objek brankas. Jalur "buat bila tidak ada" hanya untuk dashboard baru dan untuk kasus pemindahan di tabel data-model.md (FR-015).
3. Semua state berahasia (kunci pemilik, sertifikat, sesi, pairing, basis data) dan server sinkron dimuat saat buka pertama, bukan di `setup`.
4. Urutan pemindahan: migrasi JSON lama → siapkan brankas (`committed=false`) → buat basis data baru berisi catatan berpengenal semu, pengaturan retensi, tanda sumber aturan rusak, dan penanda migrasi lama → baca ulang dan bandingkan → set `committed` (titik komit) → hapus data lama: berkas JSON lama (termasuk yang rusak dan masih bernama asli, setelah disimpan di brankas), `*.migrated`, `*.tmp`, basis data lama beserta `-wal`, `-shm`, dan cadangan migrasinya. Penghapusan yang terputus dilanjutkan saat mulai: brankas mencatat HMAC berkas lama yang dipindahkan di `entries` (`migrated`), penghapusan dilanjutkan sesudah buka pertama, sehingga sisa pemindahan dihapus tanpa arsip dan tanpa pemberitahuan. Dashboard baru: brankas `committed=false` → basis data → set `committed`. Selama brankas belum komit, basis data baru beserta `-wal` dan `-shm` adalah sisa: dihapus lebih dulu, baru brankasnya. Saat mulai: tabel di spec.md.
5. Perintah baru didaftarkan di `lock.rs` (perintah terbuka dan autentikasi ulang) dan `access.rs`.
6. Fungsi pengenal semu (HMAC) ada di `opg-core` (`vault.rs`); `sync.rs` memakainya untuk `id` dan `device_id`; tempat yang membaca token dari `device_id` membacanya dari isi terenkripsi. Satu fungsi transformasi ke pengenal semu dijalankan **sebelum** penulisan oleh pemindahan, impor cadangan, dan `write_records`; pengenal terbuka tidak pernah ditulis. Di `opg-core` ditambahkan `Storage::import_records(Vec<Record>) -> ImportReport` (di luar UniFFI), berisi badan `import` yang sekarang: satu transaksi, aturan sisip/lewati/konflik yang sama, dan `import` memakainya. Impor cadangan = `storage::export::read` → transformasi → `import_records`, sehingga tetap atomik.
7. Resep pengenal semu (`device_id` tetap `local` dan `legacy` dibiarkan apa adanya): ambil token dari isi; bila isi tidak memuatnya tetapi `device_id` masih token asli, sisipkan dulu ke isi; `device_id` = HMAC(token). `id` = HMAC per jenis: domain (token, domain, waktu), lokasi (token, waktu, koordinat), pemakaian (token, hari dari `occurred_at_ms`); `state:` dan `legacy-v1:` memakai nama tetap; jenis lain HMAC(jenis, `id` lama). Semua pengenal semu berawalan tetap `p1:`; pengenal yang sudah berawalan `p1:` tidak di-HMAC ulang untuk jenis lain, sehingga impor ulang dilewati, bukan digandakan. Domain, lokasi, dan pemakaian data selalu dihitung ulang dari isi, walau sudah `p1:` (cadangan brankas lain memakai kunci lain). Catatan tanpa token di isi yang `device_id`-nya sudah pengenal semu (cadangan dari brankas lain) tidak bisa dipetakan: dilewati, dihitung, dan dilaporkan pada hasil impor.
8. Saat buka: `sync-cert.pem` ditulis dari brankas, dan hash yang ditulis versi lama ke berkas kunci layar dibuang.

## Complexity Tracking

Tidak ada pelanggaran.
