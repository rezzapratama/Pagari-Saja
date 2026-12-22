# Tasks: Batas Fitur Lanjutan

**Input**: Design documents from `specs/026-batas-fitur-lanjutan/`

**Prerequisites**: plan.md, spec.md, research.md

**Tests**: Tidak ada logika baru. Uji yang ada dijalankan sebagai bukti. Bukti verifikasi dicatat di deskripsi task.

## Phase 1: Setup

- [x] T001 Jalankan baseline: `cargo test` di `code/opg-core`, `./gradlew testDebugUnitTest` di `code/android-agent`, dan `npm test` di `code/desktop-dashboard`.

## Phase 2: Foundational

- [x] T002 Catat tiga keputusan (snapshot kamera, kata kunci + klasifikasi gambar, kategori + daftar URL) di `docs/decisions.md` dengan tanggal, alasan, dan dampak.

## Phase 3: User Story 1 - Snapshot kamera (P1)

- [x] T003 [P] [US1] Verifikasi uji sesi remote (izin, indikator, satu hasil) tetap lulus dan catat nama ujinya.

## Phase 4: User Story 2 - Deteksi konten (P1)

- [x] T004 [P] [US2] Verifikasi uji deteksi kata kunci dan klasifikasi gambar tetap lulus dan catat ambang batasnya.

## Phase 5: User Story 3 - Blokir web (P1)

- [x] T005 [P] [US3] Verifikasi uji kategori, daftar URL, pengecualian, dan gagal-tertutup tetap lulus.

## Phase 6: Polish

- [x] T006 Jalankan `/speckit-analyze` lalu `/speckit-converge` untuk 026 dan catat sisa temuan.

## Dependencies

- T001 → T002 → T003/T004/T005 → T006.

## Implementation Strategy

MVP = T002: keputusan tercatat. Sisanya verifikasi singkat.

## Phase 7: Bukti Susulan (027)

- [x] T007 [P] [US1] Periksa janji fitur ditunda di UI dan dokumentasi (FR-010, SC-006). Pola: kamera live, rekam layar, mode blokir baru. Hasil: 0 janji. `docs/arsitektur.html` memakai "live view" untuk penampil diagram, bukan kamera.
- [x] T008 [P] [US2] Pastikan tidak ada dependensi atau pengiriman pihak ketiga baru untuk kemampuan yang dipertahankan (FR-011). Bukti: PR 027 hanya mengubah dokumen; gerbang `cargo-deny` dan `gitleaks` tetap wajib.
- [x] T009 [P] [US3] Tunjuk uji domain IP literal: `rejects_ip_literals_and_junk` dan `tells_ip_literals_apart_from_domains` di `code/opg-core/src/webfilter/domain.rs` (Edge Cases).
