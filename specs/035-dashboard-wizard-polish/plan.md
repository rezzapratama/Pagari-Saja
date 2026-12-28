# Implementation Plan: Rapikan Tampilan Dashboard dan Wizard

**Branch**: `035-dashboard-wizard-polish` (belum dibuat) | **Date**: 2026-12-28 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/035-dashboard-wizard-polish/spec.md`

## Summary

Merapikan tampilan dashboard desktop (Tauri + TypeScript) dan wizard, termasuk layar kunci frasa sandi. Tiga hal utama: garis tepi kontrol dibuat seragam lewat satu token, kolom isi dan checklist disejajarkan dengan radius 12 px dari `DESIGN.md`, dan logo di layar kunci diperbesar dari 40 px ke 72 px. Ditambah halaman pratinjau pengembangan di `localhost:1420/preview.html` dengan data contoh, yang tidak ikut build rilis. Mekanisme kunci tidak berubah. `main.ts` sudah berisi 224 baris perubahan UI dari 36 perubahan yang ada; perubahan itu dipertahankan dan dicakup oleh uji, bukan dipisah. Ikon dan aset dikeluarkan dan dibahas di spec terpisah.

## Technical Context

**Language/Version**: TypeScript (dashboard), CSS; Vite untuk dev dan build

**Primary Dependencies**: Tidak ada dependensi baru. Vite dan Tauri sudah ada.

**Storage**: Tidak ada perubahan. Pratinjau memakai data contoh di memori.

**Testing**: `npm test` di `code/desktop-dashboard` (`node --test src/*.test.ts`), `npm run build` (`tsc && vite build`) dengan keluaran ke folder sementara, dan tinjauan visual manual di tema terang dan gelap pada lebar 960 px dan 1280 px.

**Target Platform**: Dashboard desktop Tauri. Pratinjau dibuka di browser saat pengembangan.

**Project Type**: desktop-app (Tauri + web frontend)

**Performance Goals**: Tidak ada target baru. Perubahan CSS tidak boleh menambah waktu muat yang terukur.

**Constraints**: Tidak mengubah perilaku, data, alur, mekanisme kunci, atau `main.ts`. Halaman pratinjau tidak boleh ikut build rilis.

**Scale/Scope**: Sekitar 10 berkas di `code/desktop-dashboard/` (`index.html`, `src/styles.css`, dan pendukung) ditambah berkas baru untuk pratinjau dan uji.

## Constitution Check

*GATE: Diperiksa sebelum riset dan dicek ulang setelah desain.*

| Prinsip | Status | Catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | Lulus | Tidak ada logika kripto atau protokol di perubahan ini. |
| II. Tanpa Server Developer | Lulus | Pratinjau berjalan lokal, tanpa server. |
| III. Local-First | Lulus | Data contoh hanya di memori. |
| IV. Enkripsi End-to-End | Lulus | Mekanisme kunci dan kunci E2E tidak berubah. |
| V. Terbuka dan Dapat Diaudit | Lulus | Tidak ada perubahan jejak audit. |
| VI. Test-First untuk Logika Inti | Lulus | Tidak ada logika inti. Uji regresi CSS dan mock ditulis dulu dan dijalankan oleh `npm test`. |
| VII. Tanpa Rahasia di Repositori | Lulus | Data contoh bersifat fiktif. |
| VIII. Kode Rapi dan Modular | Lulus | Modul pratinjau terpisah di `src/dev/`. |
| IX. Penanganan Galat Konsisten | Lulus | Tidak ada jalur galat baru. |
| X. Kompatibilitas Terjaga | Lulus | Tidak ada kontrak publik yang berubah. |
| XI. Arsitektur Beku | Lulus | Tidak ada perubahan arsitektur dasar. |
| XII. Pemisahan Folder | Lulus | Modul pratinjau di `src/dev/` dan `preview.html`. Uji tetap di `src/` agar ikut `npm test`. |
| XIII. Kebersihan Repositori | Lulus | Hasil build verifikasi ditulis ke folder sementara. `dist/` yang ada tidak disentuh. |

**Catatan Alur SpecKit***: Spec, checklist, plan, dan tasks sudah ada. Analyze belum direkam karena temuan CRITICAL C1 masih terbuka. Perubahan kode yang sudah ada di folder kerja (36 berkas) muncul sebelum spec 035. Ini harus dicatat di PR dan memerlukan keputusan maintainer. Lihat Complexity Tracking.

**Pemeriksaan ulang setelah desain**: Lulus.

## Project Structure

### Documentation (this feature)

```text
specs/035-dashboard-wizard-polish/
├── spec.md
├── plan.md              # Berkas ini
├── research.md          # Keputusan Phase 0
├── quickstart.md        # Panduan validasi Phase 1
├── checklists/
│   └── requirements.md
└── tasks.md             # Daftar tugas per user story
```

data-model.md tidak dibuat karena fitur ini tidak punya entitas. Contracts tidak dibuat karena tidak ada antarmuka eksternal baru.

### Source Code (repository root)

```text
code/desktop-dashboard/
├── index.html           # Ukuran logo .brand-mark di #lock-screen (baris 20), dari 40 px ke 72 px
├── preview.html         # BARU: entri pratinjau, hanya untuk dev
├── src/
│   ├── styles.css       # Token garis tepi, radius, tinggi kontrol
│   ├── main.ts          # TIDAK DIUBAH
│   ├── control-border.test.ts   # BARU: uji garis tepi, fokus, nonaktif (di src/ agar npm test menjangkaunya)
│   ├── layout-alignment.test.ts # BARU: uji radius dan tinggi
│   ├── lock-logo.test.ts        # BARU: uji ukuran logo layar kunci
│   ├── mock-invoke.test.ts      # BARU: uji cakupan mock terhadap main.ts
│   └── dev/             # BARU: hanya untuk pratinjau
│       ├── preview.ts   # Memasang __TAURI_INTERNALS__ tiruan, lalu memuat main.ts
│       └── mock-invoke.ts   # Data contoh untuk setiap perintah
../../DESIGN.md          # Di root repositori; diperbarui di PR yang sama
```

**Structure Decision**: Uji ditempatkan di `src/` agar `npm test` (`src/*.test.ts`) menjalankannya. Hanya modul pratinjau yang berada di `src/dev/`.

## Phase 0: Research

Lihat [research.md](./research.md). Ringkasan keputusan:

1. Satu token `--color-control-border` untuk semua garis tepi kontrol (baris 747 dan 760 saat ini memakai `--color-text`).
2. Radius 12 px untuk `.group`, sesuai `DESIGN.md`.
3. Logo layar kunci `.brand-mark` (40 px, `index.html` baris 20) diperbesar ke 72 px. `hero-art` tidak diubah.
4. Pratinjau memasang `window.__TAURI_INTERNALS__` tiruan lalu memuat `main.ts`. `main.ts` tidak diubah.
5. Lebar uji 960 px dan 1280 px.

## Phase 1: Design

- **Garis tepi**: Input, textarea, select, dan button memakai `--color-control-border`. Fokus (`:focus-visible`, baris 140) dan nonaktif (`button:disabled`, baris 313) tetap terbedakan (FR-005).
- **Kolom isi dan checklist**: Radius 12 px dan tepi sama. Tinggi input dan select disamakan.
- **Layar kunci**: `.brand-mark` di `#lock-screen` menjadi 72 px. Harus muat di `.lock-card` pada lebar uji.
- **Pratinjau**: `preview.html` memuat `src/dev/preview.ts`. Modul itu memasang `window.__TAURI_INTERNALS__` berisi `invoke` tiruan dari `mock-invoke.ts`, lalu memuat `main.ts` secara dinamis. Jika pengecekan IPC di `main.ts` tidak membaca global itu (verifikasi di T025), keputusan dicatat di sini untuk Rezza.
- **Pemeriksaan rilis**: Build verifikasi ditulis ke folder sementara. Hasilnya tidak boleh berisi `preview.html` maupun string dari `src/dev/`.

## Strategi branch dan PR

Keadaan sekarang: 36 perubahan belum di-commit ada di `main` pada folder kerja. Rencana yang diusulkan, belum dijalankan:

1. **Simpan keadaan sekarang tanpa menyentuh isinya.** Tidak ada stash, reset, checkout berkas, atau clean.
2. **Buat branch `035-dashboard-wizard-polish` dari `main`.** Perubahan 36 berkas ikut terbawa karena belum di-commit.
3. **Commit dokumen lebih dulu**: `specs/035-dashboard-wizard-polish/` (spec, checklist, plan, tasks, stamp).
4. **Pisahkan 36 perubahan ke tiga kelompok sebelum commit kode**:
   - Kelompok A, dashboard dan wizard: `index.html`, `styles.css`, `dom-i18n.ts`, `i18n.ts`, `main.ts` (224 baris UI: wizard, dialog pengaturan, chip status, teks tampilan), `permission-health.ts` beserta test, `wizard.ts` beserta test. Penelusuran menunjukkan tidak ada logika kunci atau izin yang berubah di `main.ts`.
   - Catatan `#remote-status`: kedua ID masih dipakai. `#remote-status` (`index.html` baris 429) dibaca di `main.ts` baris 255 dan 265. `#remote-session-status` (baris 711) dipakai `setRemoteStatus` di baris 1492. Tidak ada elemen yang mati, dan tidak perlu diubah.
   - Cadangan: 36 perubahan sudah dicadangkan ke `local/backup/035-wip/` (43 berkas, patch 2.798 baris) sebelum kode disentuh.
   - Kelompok B, ikon dan aset: 22 berkas di `public/` dan `src-tauri/icons/`, serta `ic_launcher_foreground.xml`. Dipisah ke spec sendiri.
   - Kelompok C, pendukung: `.gitignore`, `DESIGN.md`, `.coderabbit.yaml`, `anti-slop/`.
     - **Keputusan koordinator (mudah diubah, dicatat untuk koreksi Rezza)**: PR 035 hanya memuat berkas dalam cakupan spec 035. `anti-slop/`, `.coderabbit.yaml`, dan `.gitignore` tetap utuh di folder kerja dan tidak di-commit. Grup ikon masuk PR ikon terpisah. `DESIGN.md` hanya bagian border, radius, dan komponen 035 yang masuk PR ini. Bagian ikon ikut PR ikon.
5. **Pecah menjadi dua PR**, sesuai Konstitusi yang meminta refaktor dan perubahan perilaku tidak dicampur:
   - **PR 035-A**: border, checklist, dan logo layar kunci (`styles.css`, `index.html`, uji di `src/`, `DESIGN.md`). Ini murni tampilan.
   - **PR 035-B**: pratinjau pengembangan (`preview.html`, `src/dev/`). Tidak menyentuh aplikasi asli.
6. **Tidak push ke `main`.** Setiap PR lewat review.

**Status**:
- `ic_launcher_foreground.xml` masuk kelompok B (ikon dipisah), sesuai jawaban Rezza.
- Pengecualian C1 sudah diberikan Rezza sebagai pemilik repo (kartu keputusan 2026-12-27 18:09 UTC). Repo ini milik `rezzapratama`.
- Branch `035-dashboard-wizard-polish` sudah dibuat dari `main`. Langkah 1 sampai 2 sudah selesai.

## Cakupan FR-041 sampai FR-049

- **FR-041** (label PIN dan warna galat): `index.html`, `preview.html`, `styles.css` (`#lock-error`, `#lock-recovery-error`).
- **FR-042** ("Belum ada data." generik): `styles.css` (`ul:empty::after`), `main.ts` (`fillReportList`).
- **FR-043** (baris Salin tiga kolom, batas select, chip wizard satu baris): `styles.css` (`.pairing-rows`, `.wizard-dots`).
- **FR-044** (label select perangkat aturan dan jarak jauh): `index.html`, `preview.html`.
- **FR-045** (baris rata bawah dan celah sama): `styles.css` (`.row`, `p:has(...)`, `#filter-path`, `#filter-category`).
- **FR-046** (ringkasan "JSON lanjutan"): `styles.css` (`.advanced > summary`).
- **FR-047** ("Belum ada perangkat" pada select fokus): `main.ts` (`refreshFocus`, hanya tampilan).
- **FR-048** (lebar label batas waktu): `styles.css` (`#time-limit-pkg-input`).
- **FR-049** (label tanpa titik dua): `index.html`, `preview.html`, `dom-i18n.ts`, `audit-035-fixes.test.ts`.
- Android dan ikon tidak termasuk dalam rencana ini.

## Complexity Tracking

| Pelanggaran | Mengapa perlu | Alternatif yang ditolak |
|---|---|---|
| Kode sudah diedit sebelum spec 035 (36 berkas) | Pekerjaan visual dimulai sebelum alur SpecKit* diterapkan untuk fitur ini | Membuang perubahan (ditolak: karya Rezza, belum disetujui). Menunda spec (ditolak: spec sudah ada). |

**Status pengecualian (C1)**: Rezza, sebagai pemilik repo, memberi pengecualian sekali untuk fitur ini lewat kartu keputusan di obrolan proyek, pukul 2026-12-27 18:09 UTC, dengan pilihan "Ya, lanjut perbaiki kode". Pengecualian ini wajib dicatat di deskripsi PR. Kode baru dikerjakan setelah analisis bersih, dan 36 perubahan sudah dicadangkan sebelum kode disentuh.

## Draf perluasan cakupan (2026-12-28, belum melewati gate)

Draf ini menambah pendekatan untuk FR-013 sampai FR-018. Belum boleh dijalankan sebelum `record-clarify`, `gate-plan`, `gate-tasks`, dan analisis bersih.

| FR | Pendekatan | Berkas sasaran (code/desktop-dashboard/) |
|----|-----------|-------------------------------------------|
| FR-013 | Perbesar checkbox dan radio ke minimal 24 px, atau perluas area klik `label` tanpa mengubah ukuran visual | `src/styles.css` (aturan `input[type="checkbox"]`, `input[type="radio"]`, `label:has(...)`) |
| FR-014 | Susun ulang kotak ringkasan 4+1 supaya tidak ada kotak sendirian di 960 px, misalnya dengan kolom `auto-fit` yang lebar minimumnya dihitung | `src/styles.css` (`.summary-grid` atau sejenisnya) |
| FR-015 | Kurangi `padding` atas grup "Perangkat & koneksi" dan margin judul agar isi langsung mengikuti judul | `src/styles.css` (`.device-head`, ringkasan grup) |
| FR-016 | Panel ilustrasi di tema gelap memakai latar token gelap (bukan krem), gambar aset tetap | `src/styles.css` (`.hero-art`, blok token gelap) |
| FR-017 | Teks tombol "Kembali" di tema gelap memakai token teks sekunder gelap (`#A6A6A6`, rasio sekitar 5,8:1 terhadap `#2A2A2A`) | `src/styles.css` (blok token gelap, aturan `button`) |
| FR-018 | Data contoh di mock pratinjau dilengkapi (sudah selesai, hanya `src/dev/mock-invoke.ts`) | `src/dev/mock-invoke.ts` |

**Cakupan klarifikasi**: lima keputusan baru sudah tercatat di spec. Dua hal sisa adalah detail desain, bukan ambiguitas yang menggeser tugas: seberapa gelap panel ilustrasi, dan bentuk susunan kotak ringkasan. Keduanya ditetapkan di tahap ini dengan skill impeccable dan diukur dari render.

**Constitution Check (draf)**: perubahan token ke `DESIGN.md` wajib di PR yang sama (AGENTS.md). Tidak ada perubahan perilaku, sehingga FR-006 tetap berlaku. Pengecualian konstitusi untuk 36 perubahan lama tetap dicatat di Complexity Tracking.
