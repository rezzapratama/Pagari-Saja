# Tasks: Maskot Bao di README

**Input**: Design documents from `specs/029-bao-doodle-readme/`

**Prerequisites**: plan.md, spec.md, research.md, quickstart.md

**Tests**: Tidak ada uji otomatis. Fitur dokumentasi; verifikasi memakai langkah manual di quickstart.md.

**Organization**: Satu user story (P1).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Bisa berjalan paralel (berkas berbeda, tanpa dependensi)
- **[Story]**: User story terkait (US1)
- Setiap tugas menyebut path berkas.

## Path Conventions

- Dokumentasi: `README.md` di akar repo.
- Artefak fitur: `specs/029-bao-doodle-readme/`.

---

## Phase 1: Setup

**Purpose**: Siapkan branch kerja sesuai alur konstitusi (tanpa push langsung ke `main`).

- [x] T001 Buat dan pindah ke branch `029-bao-doodle-readme` dari `main` di repo `/Users/mac/open-parental-guard`

---

## Phase 2: Foundational (Blocking Prerequisites)

Tidak ada prasyarat fondasi. Fitur hanya menyentuh satu berkas dokumentasi.

**Checkpoint**: Branch siap, implementasi bisa dimulai.

---

## Phase 3: User Story 1 - Pengunjung melihat maskot dan tombol donasi (Priority: P1) 🎯 MVP

**Goal**: Gambar Bao tampil di bawah badge donasi dan menaut ke halaman Sponsors.

**Independent Test**: Buka `README.md` di GitHub; badge tampil lebih dulu, lalu gambar Bao; klik gambar membuka halaman Sponsors.

### Implementation for User Story 1

- [x] T002 [US1] Sisipkan blok `<p align="center">` berisi tautan dan `<img>` Bao di `README.md`, tepat setelah baris badge Buy Me a Coffee
- [x] T003 [US1] Pastikan `src` memuat semua parameter (`seed=Bao`, `size=256`, `shape=rounded`, `background=transparent`, `scale=88`, `face=laugh`, `hair=cap`) dengan `&amp;` sebagai pemisah di `README.md`
- [x] T004 [US1] Pastikan `alt="Maskot Bao"`, `width="96"`, dan `href="https://github.com/sponsors/rezzapratama"` ada di `README.md`

### Verification for User Story 1

- [x] T005 [P] [US1] Verifikasi endpoint gambar mengembalikan `200 image/svg+xml` dengan perintah `curl` dari `quickstart.md`
- [x] T006 [P] [US1] Verifikasi `grep -n 'ink-folk' README.md` menampilkan tepat satu baris dengan parameter lengkap

**Checkpoint**: User Story 1 selesai dan bisa diverifikasi mandiri.

---

## Phase 4: Polish & Cross-Cutting Concerns

**Purpose**: Validasi akhir dan pengiriman.

- [ ] T007 Jalankan langkah tampilan di `quickstart.md` (renderer GitHub, klik tautan, mode gelap)
- [ ] T008 Commit perubahan `README.md` dan `specs/029-bao-doodle-readme/` di branch `029-bao-doodle-readme`, lalu push

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Tanpa dependensi.
- **Foundational (Phase 2)**: Kosong.
- **User Story 1 (Phase 3)**: Bergantung pada T001.
- **Polish (Phase 4)**: Bergantung pada T002-T006.

### Within User Story 1

- T002 harus selesai sebelum T003 dan T004.
- T005 dan T006 [P] bisa berjalan bersamaan setelah T002.

### Parallel Opportunities

- T005 dan T006 berbeda berkas dan bisa berjalan bersamaan.

---

## Implementation Strategy

### MVP First

1. Selesaikan T001.
2. Selesaikan T002-T004.
3. Validasi dengan T005-T006.
4. Lanjut T007-T008.

---

## Notes

- [P] = tugas paralel.
- Tidak ada kode program; tidak ada uji otomatis.
- Verifikasi tampilan GitHub (T007) membutuhkan branch yang sudah di-push.
