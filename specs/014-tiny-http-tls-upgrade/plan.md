# Implementation Plan: Upgrade TLS Dashboard

**Branch**: `014-tiny-http-tls-upgrade` | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/014-tiny-http-tls-upgrade/spec.md`

## Summary

Patch `tiny_http` yang di-vendor di `code/desktop-dashboard/src-tauri/vendor/tiny_http` agar memakai `rustls` 0.23 dan `rustls-webpki` 0.103. Ini menutup RUSTSEC-2026-0346, RUSTSEC-2026-0349, RUSTSEC-2026-0098, RUSTSEC-2026-0099, RUSTSEC-2026-0104, dan advisory terkait pada stack TLS dashboard. Sertifikat server, kunci privat, endpoint HTTP, dan cara bind tidak berubah.

## Technical Context

**Language/Version**: Rust 2024 (`code/desktop-dashboard/src-tauri`, `code/opg-core`). Kotlin/Swift tidak berubah.

**Primary Dependencies**: `tauri` 2, `tiny_http` 0.12.0 (vendored), `rustls` 0.23.x, `rustls-pemfile` 2.x, `rustls-pki-types` 1.x, `rcgen` 0.14, `zeroize` 1.

**Storage**: SQLite `state.db` di direktori aplikasi (tidak berubah).

**Testing**: `cargo test`, `cargo fmt --check`, dan `cargo clippy --all-targets -- -D warnings` di crate desktop. `npm test` untuk TypeScript dashboard. `cargo audit` untuk gerbang advisory.

**Target Platform**: Desktop macOS, Windows, Linux (dashboard orang tua).

**Project Type**: Aplikasi desktop Tauri dengan inti Rust bersama dan agen Android.

**Performance Goals**: Latensi handshake diamati dan dicatat, tanpa target keras. Batas body, header, panjang baris, dan waktu baca/tulis tetap sama.

**Constraints**: Sertifikat dan kunci privat server tetap. Pin perangkat lama tetap cocok. Endpoint `/ping`, `/pair`, `/rules`, `/status` tetap. Bind tetap `0.0.0.0:PORT` selama pairing LAN.

**Scale/Scope**: Satu keluarga, maksimal 10 perangkat, 4 endpoint.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **I. Inti Bersama, Shim Tipis**: PASS. Perubahan ada di crate dashboard, bukan duplikasi logika ke platform lain. `opg-core` tidak diubah.
- **II. Tanpa Server Developer**: PASS. Tidak ada layanan pusat atau telemetri baru.
- **III. Local-First**: PASS. Data tetap di perangkat.
- **IV. Enkripsi End-to-End**: PASS. Transport TLS hanya diperbarui; E2E payload tidak berubah.
- **V. Terbuka dan Dapat Diaudit**: PASS. Kode vendor tetap di repo dengan catatan patch.
- **VI. Test-First untuk Logika Inti**: PASS. Uji handshake dan batas sumber daya ditulis sebelum patch.
- **VII. Tanpa Rahasia di Repositori**: PASS. Hanya sertifikat uji sementara di direktori sementara.
- **VIII. Kode Rapi dan Modular**: PASS. Perubahan terbatas pada modul SSL vendor.
- **IX. Penanganan Galat Konsisten**: PASS. Galat sertifikat menjadi kegagalan start yang tercatat.
- **X. Kompatibilitas Terjaga**: PASS. Format pesan dan data pairing tidak berubah.
- **XI. Arsitektur Beku Tanpa Persetujuan**: PASS. Tidak ada perubahan arsitektur.
- **XII. Pemisahan Folder Berdasarkan Tanggung Jawab**: PASS. Tidak ada pemindahan berkas.
- **XIII. Kebersihan Repositori**: PASS. Tidak ada artefak build baru yang dilacak.

Re-check pasca-desain (Phase 1): PASS. Tidak ada prinsip yang berubah statusnya.

## Project Structure

### Documentation (this feature)

```text
specs/014-tiny-http-tls-upgrade/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── transport.md
├── checklists/
│   └── requirements.md
└── spec.md
```

### Source Code (repository root)

```text
code/desktop-dashboard/src-tauri/
├── Cargo.toml
├── vendor/tiny_http/
│   ├── Cargo.toml
│   ├── PATCHES.md
│   └── src/ssl/rustls.rs
└── src/
    ├── cert.rs
    └── pairing.rs
```

**Structure Decision**: Perubahan hanya di `vendor/tiny_http` dan `Cargo.toml` crate desktop. Kode aplikasi (`cert.rs`, `pairing.rs`) tidak berubah kecuali diperlukan oleh API baru.

## Phases

### Phase 0: Research

Lihat [research.md](./research.md).

### Phase 1: Design

Lihat [data-model.md](./data-model.md), [contracts/transport.md](./contracts/transport.md), dan [quickstart.md](./quickstart.md).

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
