# Feature Specification: Rapikan Temuan Analisis 022–026

**Feature Branch**: `027-rapikan-temuan-analisis`

**Created**: 2026-12-23

**Status**: Draft

**Input**: Temuan `/speckit-analyze` menyeluruh atas fitur 022 sampai 026.

## Overview

Analisis menyeluruh menemukan 2 temuan HIGH, 15 MEDIUM, dan 14 LOW. Tidak ada temuan CRITICAL. Fitur ini menutup temuan yang aman dikerjakan sekarang. Fitur ini mencatat temuan lain sebagai ditunda dengan alasan dan pemicu tinjau ulang.

Fitur ini tidak mengubah perilaku aplikasi. Semua perubahan berupa dokumen, glosarium, dan task.

Daftar temuan per item ada di `specs/026-batas-fitur-lanjutan/checklists/requirements-quality.md`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Peninjau membaca dokumen yang konsisten (Priority: P1)

Peninjau membuka spec 022 sampai 026. Status, istilah, path, dan perilaku yang ditulis cocok dengan keadaan repo.

**Why priority**: Dokumen yang saling bertentangan membuat peninjau salah menilai kesiapan.

**Independent Test**: Baca FR-001 sampai FR-009 di spec ini, lalu periksa tiap berkas yang disebut.

**Acceptance Scenarios**:

1. **Given** lima spec sudah merged, **When** status dibaca, **Then** statusnya `Implemented`, bukan `Draft`.
2. **Given** glosarium dibuka, **When** istilah "Focus Mode" dan "PIN" dicari, **Then** satu istilah resmi dan sinonimnya dinyatakan.
3. **Given** tasks 022 dibuka, **When** T025 dibaca, **Then** path binding cocok dengan yang dipakai build.

---

### User Story 2 - Setiap temuan punya keputusan (Priority: P1)

Setiap temuan analisis dinyatakan diperbaiki atau ditunda. Tidak ada temuan yang hilang tanpa jejak.

**Why priority**: Temuan tanpa keputusan akan muncul lagi di analisis berikutnya.

**Independent Test**: Ambil satu temuan dari checklist, lalu cari keputusannya di dokumen fitur atau `docs/decisions.md`.

**Acceptance Scenarios**:

1. **Given** temuan HIGH, **When** ditelusuri, **Then** ada perubahan dokumen yang menutupnya.
2. **Given** temuan yang butuh keputusan produk, **When** ditelusuri, **Then** ada entri ditunda dengan alasan dan pemicu tinjau.
3. **Given** temuan yang butuh ponsel, **When** ditelusuri, **Then** tetap ditandai sebagai bukti yang belum ada.

---

### User Story 3 - Analisis ulang bersih dari temuan HIGH (Priority: P2)

Analisis dijalankan lagi atas lima fitur dan atas fitur ini. Tidak ada temuan HIGH yang terbuka.

**Why priority**: Ini bukti bahwa perapian berhasil, bukan hanya klaim.

**Independent Test**: Jalankan `/speckit-analyze` ulang, lalu hitung temuan HIGH.

**Acceptance Scenarios**:

1. **Given** perapian diterapkan, **When** analisis dijalankan ulang, **Then** jumlah temuan HIGH adalah 0.

---

### Edge Cases

- Temuan yang menuntut keputusan produk: dicatat ditunda. Spec tidak diubah diam-diam.
- Temuan yang menuntut ponsel Android: tetap ditunda sampai perangkat tersedia.
- Spec lama sudah merged: perubahan hanya dokumentasi, tanpa migrasi data.
- Dua dokumen memakai istilah berbeda: glosarium menentukan istilah resmi.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Spec 022 sampai 026 MUST menyatakan status `Implemented`, bukan `Draft`.
- **FR-002**: `docs/GLOSSARY.md` MUST memuat satu istilah resmi untuk `Focus Mode` dan untuk `PIN`, beserta sinonim yang dilarang.
- **FR-003**: Task 022 T025 MUST merujuk binding yang dipakai build, yaitu `code/android-agent/app/src/main/java/uniffi/opg_core/opg_core.kt`. Task MUST menyatakan salinan inti tidak dipakai build.
- **FR-004**: Spec 022 MUST menyatakan presedensi untuk sesi yang diterima terlambat. Waktu berakhir ditambatkan ke waktu terima. Perlindungan perubahan jam berlaku selama waktu asli diketahui dan jam monoton tersedia.
- **FR-005**: Spec 023 MUST menyatakan `SENSITIVE_COMMANDS` di `lock.rs` sebagai sumber kebenaran FR-007. Spec MUST menjelaskan perintah tambahan yang tidak disebut FR-007.
- **FR-006**: Spec 024 MUST menyatakan tautan Android membuka dialog lokal dengan tombol browser. Spec MUST menyebut fallback salin tautan. Spec MUST membatasi salinan lokal ke Android.
- **FR-007**: Spec 024 MUST menetapkan satu alamat kebijakan untuk tiga permukaan.
- **FR-008**: Spec 025 MUST menyatakan cakupannya sebagai kelengkapan dan paritas, bukan bahasa baru. Spec MUST menyatakan batas SC-004 per platform.
- **FR-009**: Spec 026 MUST merujuk ambang klasifikasi gambar ke nilai bawaan kode. Spec MUST menentukan lokasi catatan bukti. Tasks 026 MUST memuat pemeriksaan janji fitur dan pemeriksaan tanpa pihak ketiga.
- **FR-010**: Setiap temuan lain MUST punya entri keputusan: task yang selesai atau catatan ditunda dengan alasan dan pemicu tinjau.
- **FR-011**: `/speckit-analyze` ulang MUST menghasilkan 0 temuan HIGH yang terbuka.
- **FR-012**: PR perapian MUST NOT mengubah kode aplikasi.

### Key Entities

- **Temuan**: id, fitur, severity, keputusan (diperbaiki atau ditunda), bukti.
- **Catatan tunda**: alasan, pemicu tinjau ulang, pemilik.
- **Istilah resmi**: istilah, arti, sinonim terlarang.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 0 spec berstatus `Draft` di antara 022 sampai 026.
- **SC-002**: 0 temuan HIGH terbuka pada analisis ulang.
- **SC-003**: 100 persen temuan punya keputusan tertulis.
- **SC-004**: 0 berkas kode aplikasi berubah di PR perapian.
- **SC-005**: 1 istilah resmi per konsep dipakai di lima spec.

## Assumptions

- Perilaku kode yang sudah merged dianggap benar. Temuan adalah masalah dokumen atau cakupan uji.
- Keputusan produk baru di luar cakupan dan dicatat ditunda.
- Uji perangkat tetap menunggu ponsel Android.
- Salinan binding di `code/opg-core/bindings/kotlin/` tidak dipakai build.
