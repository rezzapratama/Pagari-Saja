# Tasks: Rapikan Temuan Analisis 022–026

**Input**: Design documents from `specs/027-rapikan-temuan-analisis/`

**Prerequisites**: plan.md, spec.md, research.md

**Tests**: Tidak ada logika baru. Verifikasi berupa analisis ulang dan pemeriksaan dokumen.

## Phase 1: Setup

- [x] T001 Catat baseline: `git status --short` untuk mengenali perubahan pengguna yang tidak boleh disentuh, dan daftar spec 022–026.

## Phase 2: Foundational

- [x] T002 [P] Tambah istilah resmi `Focus Mode (mode fokus)` dan `PIN (frasa sandi)` ke `docs/GLOSSARY.md`.
- [x] T003 [P] Ubah status lima spec 022–026 dari `Draft` ke `Implemented`.

## Phase 3: User Story 1 - Dokumen konsisten (P1)

- [x] T004 [P] [US1] 022: tulis ulang T025 di `tasks.md` agar merujuk `code/android-agent/app/src/main/java/uniffi/opg_core/opg_core.kt`, dan nyatakan salinan inti tidak dipakai build.
- [x] T005 [P] [US1] 022: tambah presedensi FR-009/FR-012 di `spec.md`, dan catat keputusannya di `docs/decisions.md`.
- [x] T006 [P] [US1] 023: nyatakan `lock.rs::SENSITIVE_COMMANDS` sebagai sumber FR-007 di `spec.md`, dan tambah task bukti untuk FR-004, FR-005, FR-010, FR-012, SC-003 di `tasks.md`.
- [x] T007 [P] [US1] 024: selaraskan skenario Android dengan dialog lokal, tambah fallback salin, batasi salinan lokal ke Android, dan tetapkan satu URL di `spec.md`. Tambah task bukti di `tasks.md`.
- [x] T008 [P] [US1] 025: ganti judul dan ruang lingkup, nyatakan SC-004 per platform di `spec.md`, dan tambah task bukti format tanggal di `tasks.md`.
- [x] T009 [P] [US1] 026: rujuk ambang klasifikasi, tentukan lokasi catatan bukti, dan tambah task pemeriksaan janji fitur serta tanpa pihak ketiga di `tasks.md`. Jalankan pemeriksaan itu.

## Phase 4: User Story 2 - Setiap temuan punya keputusan (P1)

- [x] T010 [US2] Tambah entri `docs/decisions.md` "Temuan analisis 022–026" yang mendaftar item ditunda, alasan, dan pemicu tinjau.

## Phase 5: User Story 3 - Analisis ulang bersih (P2)

- [x] T011 Jalankan `/speckit-analyze` ulang atas 022–027, lalu catat jumlah temuan HIGH (target 0).
- [x] T012 Jalankan `/speckit-converge` dan pastikan 0 task terbuka selain uji perangkat 022.

## Phase 6: Polish

- [x] T013 Verifikasi `git diff --stat` hanya menyentuh `specs/` dan `docs/`, lalu jalankan `code/scripts/check-strings-parity.sh`.

## Dependencies

- T001 → T002/T003 → T004–T009 → T010 → T011 → T012 → T013.

## Parallel Example

```text
T004 (022) || T005 (022) || T006 (023) || T007 (024) || T008 (025) || T009 (026)
```

## Implementation Strategy

MVP = T004 + T009: dua temuan HIGH. Sisanya menutup temuan MEDIUM dengan bukti atau catatan tunda.
