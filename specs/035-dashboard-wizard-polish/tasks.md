---
description: "Task list for Rapikan Tampilan Dashboard dan Wizard"
---

# Tasks: Rapikan Tampilan Dashboard dan Wizard

**Input**: Design documents dari `specs/035-dashboard-wizard-polish/`

**Prerequisites**: plan.md, spec.md, research.md, quickstart.md, checklists/requirements.md

**Tests**: Wajib sesuai Konstitusi VI. Tulis uji lebih dulu dan pastikan gagal sebelum implementasi. Uji regresi boleh lulus sebelum perubahan.

**Organization**: Lima user story dari spec. US1 (border) adalah MVP.

**Catatan**: C1 (pengecualian konstitusi untuk 36 perubahan) sudah dijawab Rezza sebagai pemilik repo, 2026-12-27 18:09 UTC. Pengecualian dicatat di deskripsi PR.

**Ketertelusuran (FR/SC → tugas)**: FR-001 sampai FR-006 → T006 sampai T018. FR-007 → T006 sampai T010, T016 sampai T018. FR-008 (cakupan) → T030, T031 dan pemeriksaan Constitution Check. FR-009 → T020, T021. FR-010 → T023. FR-011 → T025 sampai T028. FR-012 (ikon di luar cakup) → tidak ada tugas; ikon dibahas di spec terpisah. SC-001 sampai SC-003 → T010, T015, T018. SC-004 → T031. SC-005 → T020, T024. SC-006 → T030.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda, tidak bergantung pada tugas belum selesai)
- **[Story]**: `[US1]` sampai `[US5]`
- Semua path relatif terhadap root repositori. Kode berada di `code/desktop-dashboard/`.

## Path Conventions

- Stylesheet: `code/desktop-dashboard/src/styles.css`
- Markup: `code/desktop-dashboard/index.html`
- Logika dashboard: `code/desktop-dashboard/src/main.ts` (TIDAK DIUBAH)
- Uji (di `src/` agar `npm test` menjangkaunya): `code/desktop-dashboard/src/*.test.ts`
- Pratinjau (baru): `code/desktop-dashboard/preview.html`, `code/desktop-dashboard/src/dev/`
- Token desain: `DESIGN.md` di root repositori

---

## Phase 1: Setup

**Purpose**: Menjaga keadaan awal sebelum ada perubahan

- [ ] T001 Jalankan `npm test` dan `npm run build` di `code/desktop-dashboard/` sebagai baseline. Build keluaran ke folder sementara, bukan `dist/`. Catat hasilnya di pesan PR
- [ ] T002 Cadangkan 36 perubahan belum di-commit ke `local/backup/035-wip/` (folder gitignored) dengan `git diff HEAD` dan salinan berkasnya, tanpa stash, reset, checkout, atau clean
- [ ] T003 [P] Ukur kontras `#7B8FA6` dan nilai gelap kandidat terhadap latar tema gelap yang sebenarnya dari `code/desktop-dashboard/src/styles.css`, lalu perbarui bagian 1 `specs/035-dashboard-wizard-polish/research.md`

---

## Phase 2: Foundational

**Purpose**: Blocking prerequisite untuk semua user story

**⚠️ CRITICAL**: Tidak ada user story yang dimulai sebelum fase ini selesai

- [ ] T004 Catat tiga blok tema gelap di `code/desktop-dashboard/src/styles.css` (`@media (prefers-color-scheme: dark)`, sekitar baris 156, 946, dan 1263). Tema gelap di aplikasi ini memakai media query, bukan kelas
- [ ] T005 Verifikasi di `code/desktop-dashboard/src/main.ts` (sekitar baris 520) bahwa pengecekan "tanpa IPC Tauri" membaca `window.__TAURI_INTERNALS__`. Hasilnya menentukan apakah pratinjau bisa berjalan tanpa mengubah `main.ts` (H2). Jika tidak, berhenti dan catat keputusan terpisah di plan untuk Rezza

**Checkpoint**: Dasar sudah jelas. User story bisa dimulai.

---

## Phase 3: User Story 1 - Kontrol isian dan tombol mudah dikenali (Priority: P1) 🎯 MVP

**Goal**: Kolom teks, dropdown, dan tombol memakai garis tepi yang seragam. Fokus dan nonaktif tetap terbedakan.

**Independent Test**: Buka dashboard dan wizard di tema terang lalu gelap. Garis tepi kolom teks, dropdown, dan tombol di layar yang sama harus seragam.

### Tests for User Story 1 (tulis dulu, harus gagal)

> **NOTE: Tulis uji ini lebih dulu dan pastikan gagal sebelum T008 sampai T010**

- [ ] T006 [US1] Tulis uji `code/desktop-dashboard/src/control-border.test.ts` yang membaca `src/styles.css` dan memastikan `input`, `select`, `textarea`, dan `button` memakai `var(--color-control-border)` untuk garis tepi. Uji juga memastikan aturan `:focus-visible` (sekitar baris 140) dan `button:disabled` (sekitar baris 313) masih ada

### Implementation for User Story 1

- [ ] T007 [US1] Tambahkan token `--color-control-border` di `:root` dan di ketiga blok tema gelap pada `code/desktop-dashboard/src/styles.css`, dengan nilai dari `research.md`
- [ ] T008 [US1] Ganti `border: 1px solid var(--color-text)` pada aturan `input, select, textarea` (sekitar baris 747) menjadi `var(--color-control-border)` di `code/desktop-dashboard/src/styles.css`
- [ ] T009 [US1] Ganti `border: 1px solid var(--color-text)` pada aturan `button` (sekitar baris 760) menjadi `var(--color-control-border)` di `code/desktop-dashboard/src/styles.css`. Periksa juga `border-color: var(--color-border)` sekitar baris 948 dan samakan bila itu garis tepi kontrol
- [ ] T010 [US1] Jalankan `npm test` di `code/desktop-dashboard/` dan pastikan `control-border.test.ts` lulus

**Checkpoint**: US1 selesai dan bisa diuji sendiri. Ini adalah MVP.

---

## Phase 4: User Story 2 - Kolom isi sejajar dengan checklist (Priority: P2)

**Goal**: Kolom isi dan kelompok checklist memakai sudut 12 px dan tepi yang sama.

**Independent Test**: Buka layar dengan checklist dan kolom isi berdampingan. Sudut dan tepi kedua blok harus seragam.

### Tests for User Story 2 (tulis dulu, harus gagal)

- [ ] T011 [US2] Tulis uji `code/desktop-dashboard/src/layout-alignment.test.ts` yang memeriksa `border-radius: 12px` untuk `.group` (sekitar baris 396 sampai 418) dan tinggi input serta select yang sama

### Implementation for User Story 2

- [ ] T012 [US2] Ubah `border-radius` `.group` dari 16 px ke 12 px di `code/desktop-dashboard/src/styles.css` (verifikasi blok aturan sekitar baris 814 sampai 818 dulu)
- [ ] T013 [US2] Samakan garis tepi `.group` (`--color-border-soft`, sekitar baris 397) dengan `--color-control-border` di `code/desktop-dashboard/src/styles.css`
- [ ] T014 [US2] Samakan tinggi input dan select di `code/desktop-dashboard/src/styles.css` agar uji T011 lulus
- [ ] T015 [US2] Jalankan `npm test` di `code/desktop-dashboard/` dan pastikan `layout-alignment.test.ts` lulus

**Checkpoint**: US1 dan US2 bisa diuji sendiri.

---

## Phase 5: User Story 3 - Konsistensi tema terang dan gelap (Priority: P3)

**Goal**: Garis tepi kontrol tetap terlihat di tema gelap.

**Independent Test**: Ganti ke tema gelap dan lihat kontrol yang tidak difokus. Batasnya harus tetap terlihat.

### Tests for User Story 3 (tulis dulu, harus gagal)

- [ ] T016 [US3] Perluas `code/desktop-dashboard/src/control-border.test.ts` agar memastikan `--color-control-border` didefinisikan di ketiga blok tema gelap (T004), bukan hanya di `:root`

### Implementation for User Story 3

- [ ] T017 [US3] Isi nilai `--color-control-border` untuk ketiga blok tema gelap di `code/desktop-dashboard/src/styles.css` dengan nilai dari T003, dan pastikan kontrasnya minimal 3:1 terhadap latar gelap
- [ ] T018 [US3] Jalankan `npm test` di `code/desktop-dashboard/` dan pastikan uji T016 lulus

**Checkpoint**: US1 sampai US3 bisa diuji sendiri.

---

## Phase 6: User Story 4 - Layar kunci mudah dibaca (Priority: P2)

**Goal**: Logo `.brand-mark` di layar kunci tampil lebih besar, dari 40 px ke 72 px. Mekanisme kunci tidak berubah.

**Independent Test**: Buka aplikasi dan lihat layar kunci. Logo harus lebih besar dan muat di kartu, dan frasa sandi tetap diminta.

### Tests for User Story 4 (tulis dulu, harus gagal)

- [ ] T019 [US4] Tulis uji `code/desktop-dashboard/src/lock-logo.test.ts` yang membaca `index.html` dan memastikan `.brand-mark` di dalam `#lock-screen` (baris 20, saat ini `width="40"`) memakai ukuran 72. Uji juga memastikan `hero-art` (sekitar baris 102) tidak ikut berubah

### Implementation for User Story 4

- [ ] T020 [US4] Ubah `width` dan `height` `.brand-mark` di `#lock-screen` pada `code/desktop-dashboard/index.html` (baris 20) dari 40 ke 72. Jangan menyentuh `hero-art`
- [ ] T021 [US4] Sesuaikan aturan `.brand-mark` (sekitar baris 97) di `code/desktop-dashboard/src/styles.css` agar ukuran 72 hanya berlaku di `.lock-card`, dan pastikan logo muat di dalam kartu pada lebar uji 960 px dan 1280 px
- [ ] T022 [US4] Terapkan `var(--color-control-border)` pada kolom frasa sandi dan tombol di `.lock-card` dalam `code/desktop-dashboard/src/styles.css`
- [ ] T023 [US4] Pastikan bagian kunci di `code/desktop-dashboard/src/main.ts` (`showLockScreen`, `recoverDashboard`, alur frasa sandi) tidak berubah dibanding cadangan T002 (FR-010). Jalankan `diff` antara `main.ts` sekarang dan salinan di `local/backup/035-wip/`, lalu catat bahwa perbedaan hanya ada di bagian UI yang sudah diakui di spec
- [ ] T024 [US4] Jalankan `npm test` di `code/desktop-dashboard/` dan pastikan `lock-logo.test.ts` lulus

**Checkpoint**: US4 bisa diuji sendiri. Logo dan kunci tetap seperti semula kecuali ukuran tampilan.

---

## Phase 7: User Story 5 - Pengembang melihat perubahan di pratinjau (Priority: P2)

**Goal**: Halaman pratinjau lokal menampilkan dashboard dan wizard dengan data contoh. Halaman ini tidak ikut build rilis.

**Independent Test**: Jalankan `npm run dev`, buka halaman pratinjau, lalu periksa build verifikasi.

### Tests for User Story 5 (tulis dulu, harus gagal)

- [ ] T025 [US5] Tulis uji `code/desktop-dashboard/src/mock-invoke.test.ts` yang membaca `src/main.ts`, mengumpulkan semua nama perintah `invoke("...")`, dan memastikan setiap nama punya data contoh di `src/dev/mock-invoke.ts`

### Implementation for User Story 5

- [ ] T026 [US5] Buat `code/desktop-dashboard/src/dev/mock-invoke.ts` dengan data contoh untuk setiap perintah yang dipakai `main.ts` (sekitar 43 pemanggilan)
- [ ] T027 [US5] Buat `code/desktop-dashboard/src/dev/preview.ts` yang memasang `window.__TAURI_INTERNALS__` berisi `invoke` tiruan dari `mock-invoke.ts`, lalu memuat `main.ts` secara dinamis. `main.ts` tidak diubah. Jika T005 menunjukkan pengecekan IPC tidak membaca global itu, berhenti dan catat keputusan di plan
- [ ] T028 [US5] Buat `code/desktop-dashboard/preview.html` yang hanya memuat `src/dev/preview.ts`. Pastikan `index.html` tidak mengimpor modul dev
- [ ] T029 [US5] Jalankan `npm test` di `code/desktop-dashboard/` dan pastikan `mock-invoke.test.ts` lulus

**Checkpoint**: Pratinjau berjalan di `http://localhost:1420/preview.html`.

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Verifikasi akhir dan pemeriksaan build rilis

- [ ] T030 Jalankan build verifikasi dengan keluaran ke folder sementara, `npx vite build --outDir /private/tmp/claude-501/s/977605803935/scratchpad/dist-check --emptyOutDir`. Pastikan keluaran itu tidak berisi `preview.html` atau string dari `src/dev/` (SC-006). Jangan hapus atau timpa `dist/` yang ada
- [ ] T031 [P] Tinjau visual dua tema di pratinjau pada lebar 960 px dan 1280 px. Periksa daftar: kolom teks, dropdown, dan tombol seragam; keadaan fokus terlihat; keadaan nonaktif tetap berbeda; pesan galat tidak menutupi garis tepi; logo layar kunci muat di kartu; wizard Device Owner berpindah langkah dengan benar; dialog pengaturan bisa dinavigasi dengan tab keyboard (ArrowUp, ArrowDown, Home, End); chip status perangkat tampil dengan teks yang benar. Ambil tangkapan layar dengan `deviceScaleFactor: 2` (SC-001, SC-002, SC-003, SC-005)
- [ ] T032 [P] Tambahkan entri token `control-border` di `DESIGN.md` di root repositori, sesuai FR-007
- [ ] T033 Jalankan `quickstart.md` dari awal sampai akhir dan catat hasilnya
- [ ] T034 Buat PR 035-A (border, checklist, logo layar kunci, uji di `src/`, dan `DESIGN.md`). Commit dokumen spec dulu, lalu kode. Ikon dan aset tidak masuk PR ini
- [ ] T035 Buat PR 035-B (pratinjau: `preview.html`, `src/dev/`) setelah PR 035-A. PR ini tidak menyentuh aplikasi asli

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Tidak ada dependensi
- **Foundational (Phase 2)**: Bergantung pada Setup. Memblokir semua user story
- **User Stories (Phase 3 sampai 7)**: Bergantung pada Foundational
- **Polish (Phase 8)**: Bergantung pada semua user story yang diinginkan

### User Story Dependencies

- **US1 (P1)**: Mulai setelah Foundational. Tidak bergantung pada story lain
- **US2 (P2)**: Berbagi `styles.css` dengan US1, jadi kerjakan setelah US1 bila ada konflik
- **US3 (P3)**: Bergantung pada token dari US1 (T007)
- **US4 (P2)**: Bergantung pada token dari US1 (T007) untuk T022
- **US5 (P2)**: Bergantung pada T005. Dipakai untuk meninjau US1 sampai US4 (T031)

### Parallel Opportunities

- T003 bisa berjalan bersama T001 dan T002
- T031 dan T032 bisa berjalan paralel di Polish
- US5 (Phase 7) bisa dikerjakan paralel dengan US2 sampai US4, karena berkasnya berbeda (`src/dev/`, `preview.html`)

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Selesaikan Phase 1 dan Phase 2
2. Selesaikan Phase 3 (US1)
3. **STOP dan VALIDASI**: Uji border kontrol di dua tema
4. Lanjut ke story berikutnya bila sudah disetujui

---

## Notes

- Tugas bertanda [P] menyentuh berkas berbeda
- Nomor baris di `styles.css` dan `index.html` sudah diverifikasi terhadap repo pada 2026-12-28, tetapi tetap dicek sebelum diubah
- Hindari mengubah `main.ts` dan `dist/`
- Implementasi tidak boleh dimulai sebelum C1 dijawab

## Draf tugas perluasan (belum dijadwalkan, menunggu gate)

Nomor mulai dari T036. Tugas ini hanya dikerjakan setelah `record-clarify`, `gate-plan`, `gate-tasks`, dan analisis bersih.

- [ ] T036 [US1] Ukur target sentuh checkbox dan radio di render (1280 dan 960 px) sebagai dasar FR-013 di `code/desktop-dashboard/src/styles.css`
- [ ] T037 [P] [US1] Tulis uji yang gagal untuk target sentuh 24 px di `code/desktop-dashboard/src/control-border.test.ts` atau berkas uji baru
- [ ] T038 [US1] Perbesar checkbox dan radio atau perluas area klik label di `code/desktop-dashboard/src/styles.css` (FR-013, SC-007)
- [ ] T039 [US2] Ukur kotak ringkasan di 960 px dan catat susunan sekarang di `code/desktop-dashboard/src/styles.css`
- [ ] T040 [US2] Susun ulang kotak ringkasan supaya tidak ada kotak sendirian di baris kedua di `code/desktop-dashboard/src/styles.css` (FR-014, SC-008)
- [ ] T041 [P] [US2] Ukur ruang kosong di bawah judul "Perangkat & koneksi" di `code/desktop-dashboard/src/styles.css`
- [ ] T042 [US2] Kurangi ruang kosong itu di `code/desktop-dashboard/src/styles.css` (FR-015, SC-008)
- [ ] T043 [US3] Gelapkan panel ilustrasi di tema gelap tanpa mengganti gambar aset di `code/desktop-dashboard/src/styles.css` (FR-016)
- [ ] T044 [US3] Ukur kontras teks tombol "Kembali" di tema gelap, lalu ubah ke token gelap di `code/desktop-dashboard/src/styles.css` (FR-017, SC-009)
- [ ] T045 [P] Tulis uji kontras atau token untuk FR-016 dan FR-017 di `code/desktop-dashboard/src/control-border.test.ts`
- [ ] T046 Perbarui `DESIGN.md` di root untuk token baru (panel gelap, teks sekunder gelap, target sentuh), dalam PR yang sama (FR-007)
- [ ] T047 Ukur ulang semua kriteria SC-007 sampai SC-010 di render terang dan gelap, lalu kirim tangkapan layar ke Rezza
- [ ] T048 Jalankan `npm test`, `npx tsc --noEmit`, dan `npm run build` ke folder sementara. Jangan hapus `dist/`
- [ ] T049 [US2] Ukur daftar fitur (`#capabilities-list`) di render 1280 dan 960 px: posisi tombol zigzag dan jarak antarbaris sekarang, di `code/desktop-dashboard/src/styles.css`
- [ ] T050 [P] [US2] Cari daftar lain dengan pola teks lalu tombol (`li.textContent` diikuti `append(button)` di `code/desktop-dashboard/src/main.ts`) dan catat daftarnya, tanpa mengubah `main.ts`
- [ ] T051 [US2] Terapkan satu aturan CSS untuk `li` yang memuat tombol (`li:has(> button)`): baris rata antara teks dan tombol, tombol rata kanan, jarak antarbaris, lebar dibatasi, di `code/desktop-dashboard/src/styles.css` (FR-019, SC-011)
- [ ] T052 Ukur ulang SC-011 di 1280 dan 960 px, terang dan gelap, lalu kirim tangkapan layar ke Rezza
