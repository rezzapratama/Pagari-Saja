# Implementation Plan: Maskot Bao di README

**Branch**: `029-bao-doodle-readme` | **Date**: 2026-12-23 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/029-bao-doodle-readme/spec.md`

## Summary

Tambahkan gambar maskot Bao (avatar doodle ink-folk) tepat di bawah badge donasi Buy Me a Coffee di `README.md`. Gambar ditautkan ke halaman GitHub Sponsors. Sumber gambar adalah endpoint SVG publik, bukan halaman playground HTML.

## Technical Context

**Language/Version**: Markdown dan HTML inline di `README.md`. Tanpa kode program.

**Primary Dependencies**: Tidak ada. Hanya endpoint gambar eksternal `ink-folk.vercel.app`.

**Storage**: Tidak ada.

**Testing**: Verifikasi manual di renderer GitHub, ditambah `curl` untuk memastikan endpoint mengembalikan `image/svg+xml`.

**Target Platform**: Renderer Markdown GitHub (mode terang dan gelap).

**Project Type**: Dokumentasi.

**Performance Goals**: Berkas SVG kurang dari 10 KB.

**Constraints**: Parameter URL utuh. Karakter `&` di atribut HTML ditulis `&amp;`.

**Scale/Scope**: Satu berkas (`README.md`), satu blok gambar.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Relevansi | Status |
|---|---|---|
| I. Inti Bersama, Shim Tipis | Tidak ada logika inti yang berubah | LULUS |
| II. Tanpa Server Developer | Gambar hanya aset statis di README, bukan backend atau akun pusat | LULUS |
| III. Local-First | Tidak ada data pengguna yang dikirim | LULUS |
| IV. Enkripsi End-to-End | Tidak ada jalur data baru dari aplikasi | LULUS |
| V. Terbuka dan Dapat Diaudit | Perubahan tercatat di `specs/029-bao-doodle-readme/` | LULUS |
| VI. Test-First untuk Logika Inti | Tidak ada logika inti; verifikasi manual cukup | LULUS |
| VII. Tanpa Rahasia di Repositori | Tidak ada rahasia | LULUS |
| VIII. Kode Rapi dan Modular | Hanya satu blok dokumentasi | LULUS |
| IX. Penanganan Galat Konsisten | Tidak ada kode galat | LULUS |
| X. Kompatibilitas Terjaga | Tidak ada kontrak yang berubah | LULUS |
| XI. Arsitektur Beku | Bukan perubahan arsitektur | LULUS |
| XII. Pemisahan Folder | Aset dokumen tetap di README; spec di `specs/` | LULUS |
| XIII. Kebersihan Repositori | Tidak ada berkas draf atau sementara yang ditambahkan | LULUS |

Catatan: alur kerja mewajibkan pull request, tanpa push langsung ke `main`. Implementasi dilakukan di branch `029-bao-doodle-readme`.

## Project Structure

### Documentation (this feature)

```text
specs/029-bao-doodle-readme/
├── spec.md
├── plan.md
├── research.md
├── quickstart.md
├── checklists/
│   └── requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
README.md
```

**Structure Decision**: Fitur hanya menyentuh `README.md` di akar repo. Tidak ada kode sumber baru. `data-model.md` dan `contracts/` tidak dibuat karena fitur tidak punya data atau antarmuka program.

## Complexity Tracking

Tidak ada pelanggaran konstitusi.
