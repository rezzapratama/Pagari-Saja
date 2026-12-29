# Implementation Plan: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Branch**: `claude/spec-036-jalur-koneksi` | **Date**: 2026-12-29 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/036-jalur-koneksi-cerdas/spec.md`

## Summary

Backend memilih jalur sambung untuk pairing dan sinkron: jaringan lokal (LAN) lebih dulu, lalu Tailscale bila LAN gagal, dengan tiga kali coba ulang (jeda 2, 5, 10 detik). Jalur dievaluasi ulang saat ada peristiwa perubahan jaringan dan saat sinkron berikutnya dimulai. Pairing ulang tidak menghapus jalur jarak jauh tanpa konfirmasi orang tua. Perubahannya aditif terhadap protokol. Android hanya dipakai sebagai pemberi peristiwa jaringan bila sistem tidak bisa memberikannya dari sisi Rust.

## Technical Context

**Language/Version**: Rust 2021 (`opg-core`, `opg-net`), Rust 2024 (`desktop-dashboard/src-tauri`)

**Primary Dependencies**: `mdns-sd 0.13` (penemuan), `thiserror 1` (galat), `tiny_http` vendor dengan rustls (dasbor), `rustls 0.23` (TLS)

**Storage**: berkas lokal di profil dasbor (`devices.json`, `remote.json` beside it) dan penyimpanan terenkripsi `opg-core/src/storage`

**Testing**: `cargo test` untuk `opg-core`, `opg-net`, dan `desktop-dashboard/src-tauri`; `cargo clippy -D warnings` dan `cargo fmt --check` sebagai gerbang

**Target Platform**: macOS dan Windows untuk dasbor (Tauri); Android sebagai klien yang sudah ada

**Project Type**: library Rust (`opg-core`, `opg-net`) dan aplikasi desktop Tauri

**Performance Goals**: pemilihan jalur selesai dalam sekitar 17 detik total dari tiga percobaan dengan jeda, lalu status offline (ditetapkan dari jeda FR-002)

**Constraints**: tanpa server Pagari (Prinsip II); E2E tetap (Prinsip IV); aditif terhadap protokol (Prinsip X); tanpa izin lokasi Android untuk membaca Wi-Fi

**Scale/Scope**: satu dasbor dan beberapa perangkat anak per profil; lingkup spec ini hanya backend

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Status | Catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | Lulus | Pemilihan jalur ditulis di Rust (`opg-net`), bukan di Kotlin. Shim Android hanya memberi peristiwa jaringan. |
| II. Tanpa Server Developer | Lulus | Hanya LAN dan Tailscale yang sudah opsional. Tidak ada relay Pagari. |
| III. Local-First | Lulus | Penemuan, kebijakan, dan status jalur tetap lokal. |
| IV. Enkripsi End-to-End | Lulus | Semua jalur memakai kanal terenkripsi yang sama. Tidak ada jalur baru tanpa enkripsi. |
| V. Terbuka dan Dapat Diaudit | Lulus | Setiap pemilihan dan pergantian jalur dicatat (FR-008). |
| VI. Test-First untuk Logika Inti | Lulus | Logika pemilihan jalur dan coba ulang diuji dulu (lihat `tasks.md`). Uji vivo fisik ditandai terpisah. |
| VII. Tanpa Rahasia di Repositori | Lulus | Kunci Tailscale tidak masuk log dan tidak masuk repo. |
| VIII. Kode Rapi dan Modular | Lulus | Logika jalur dipisah dari penemuan (`mdns.rs`) dan dari TCP (`tcp.rs`). |
| IX. Penanganan Galat Konsisten | Lulus | Kode galat jalur masuk peta galat yang sudah ada. Tidak ada `catch` diam. |
| X. Kompatibilitas Terjaga | Lulus | QR dan respons pairing lama tetap diterima (FR-009). Field baru bersifat aditif. |
| XI. Arsitektur Beku Tanpa Persetujuan | Lulus | Tidak mengubah arsitektur dasar. Penambahan modul pemilihan jalur di `opg-net` tidak mengubah lapisan. |
| XII. Pemisahan Folder Berdasarkan Tanggung Jawab | Lulus | Modul jalur di `opg-net`; pairing tetap di `pairing.rs`. |
| XIII. Kebersihan Repositori | Lulus | Hanya berkas `specs/036-*` dan berkas yang disebut tugas. Perubahan Rezza yang belum di-commit tidak ikut. |

Hasil gerbang: **lulus tanpa pelanggaran**. Complexity Tracking tidak perlu diisi.

## Project Structure

### Documentation (this feature)

```text
specs/036-jalur-koneksi-cerdas/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
├── checklists/
│   └── requirements.md
└── tasks.md             # Phase 2 output (speckit-tasks)
```

### Source Code (repository root)

```text
code/opg-net/src/
├── mdns.rs              # penemuan lokal (sudah ada) + pemberian peristiwa
├── tcp.rs               # koneksi (sudah ada)
├── discovery.rs         # isi TXT (sudah ada)
└── path.rs              # BARU: pemilihan jalur, coba ulang, evaluasi ulang

code/opg-core/src/
├── pairing_qr.rs        # tanda jalur remote tidak dibawa (aditif)
└── events/              # kode alasan jalur (aditif)

code/desktop-dashboard/src-tauri/src/
├── pairing.rs           # merged / clear_remote_config / handle_pair: konfirmasi sebelum hapus
└── sync.rs              # pemanggilan pemilihan jalur saat sinkron

code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/
└── SyncClient.kt        # hanya peristiwa jaringan bila dibutuhkan (lihat Complexity Tracking)
```

**Structure Decision**: logika pemilihan jalur baru ditaruh di `opg-net/src/path.rs` agar bisa diuji tanpa perangkat dan dipakai oleh dasbor dan agen. Pairing tetap di `pairing.rs`. Android tidak diubah di luar peristiwa jaringan.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Modul baru `opg-net/src/path.rs` | Pemilihan jalur harus bisa diuji tanpa perangkat dan dipakai dua sisi | Menaruhnya di `sync.rs` membuat logika sulit diuji dan menggandakan kode di Android |
| Peristiwa jaringan dari Android (`NetworkCallback`) | Sistem Rust tidak melihat perubahan Wi-Fi di Android. Ini satu-satunya cara memenuhi FR-003 tanpa polling | Timer polling ditolak karena spec melarangnya (FR-003) |

## Phase 0: Research (ringkas)

- **Decision**: urutan LAN lalu Tailscale; coba ulang 3 kali (2, 5, 10 detik); evaluasi ulang pada peristiwa dan sinkron berikutnya.
  **Rationale**: sesuai spec dan draf koordinator; `RemoteSupervisor` sudah memakai pola ini.
  **Alternatives**: Tailscale lebih dulu (ditolak, ada pihak ketiga yang tidak perlu).
- **Decision**: identitas dasbor memakai ID dan sidik, IP hanya petunjuk.
  **Rationale**: IP berubah karena DHCP. `DiscoveredPeer` di `mdns.rs` sudah membawa nama instans.
  **Alternatives**: IP sebagai identitas (ditolak).
- **Decision**: penambahan field pada respons pairing dan kode alasan baru, tanpa versi protokol baru.
  **Rationale**: Prinsip X dan FR-009.
  **Alternatives**: naikkan versi protokol (ditolak, memutus perangkat lama tanpa perlu).
- **Decision**: uji loopback untuk logika; uji vivo fisik untuk SC-005.
  **Rationale**: loopback tidak membuktikan Wi-Fi nyata (permintaan koordinator).

## Phase 1: Design (ringkas)

- **Data**: lihat `data-model.md` (jalur sambung, konfigurasi jalur remote, identitas dasbor).
- **Kontrak**: penambahan aditif pada respons pairing (`remote_carried: bool`, `remote_missing_reason`), dan alasan jalur di log. Detail di `contracts/path-events.md`.
- **Verifikasi**: langkah jalankan di `quickstart.md`.
