# Feature Specification: Tinjauan 6 Temuan CodeQL Belum Jelas (spec 033)

**Feature Branch**: `033-codeql-review-temuan`

**Created**: 2026-12-25

**Status**: Draft

**Input**: Tinjau 6 temuan CodeQL yang belum jelas di security code-scanning. 13 temuan lain sudah ditetapkan pemilik repo sebagai false positive dan DILARANG disentuh. Hanya 6 temuan ini yang ditinjau. Semua dokumen berbahasa Indonesia. Nomor spec 033 (032 sudah dipakai CodeQL advanced setup).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pemilik repo melihat hasil klasifikasi 6 temuan CodeQL (Priority: P1)

Pemilik repo membuka `specs/033-codeql-review-temuan/research.md`. Tabel klasifikasi mencakup 6 temuan (#4, #5, #6, #14, #15, #16) dengan klasifikasi, lokasi `file:baris`, bukti kode, dan catatan siap tempel untuk menutup tiap temuan di UI.

**Why priority**: 18 temuan CodeQL sudah aktif; pemilik repo perlu klasifikasi yang terdokumentasi untuk menutup 6 temuan yang belum jelas tanpa menutup 13 yang sudah ditetapkan.

**Independent Test**: Buka `research.md`, hitung baris tabel. Harus tepat 6 temuan terdaftar dengan klasifikasi dan bukti `file:baris`.

**Acceptance Scenarios**:

1. **Given** research.md dibuka, **When** tabel temuan dibaca, **Then** tepat 6 temuan (#4, #5, #6, #14, #15, #16) terdaftar.
2. **Given** setiap baris tabel dibaca, **When** klasifikasi dicek, **Then** masing-masing bernilai salah satu dari: `false positive (buffer diisi OsRng)`, `false positive (kode tes)`, `disengaja (warisan)`, atau `nyata`.
3. **Given** bukti `file:baris` dicek, **Then** bukti cocok dengan isi kode, bukan hanya nomor baris.

### User Story 2 - Pemilik repo mengetahui keputusan #6 hash nol (Priority: P1)

Pemilik repo membuka research.md bagian #6. Dijelaskan apakah `derive` bisa gagal, apakah hash nol tersimpan, dan apakah kode apa pun bisa lolos verifikasi terhadap hash nol.

**Why priority**: #6 menandai potensi hash nol yang disimpan, yang relevan dengan integritas verifikasi kode pemulihan.

**Independent Test**: Buka research.md bagian #6, baca jawaban dengan bukti kode.

**Acceptance Scenarios**:

1. **Given** bagian #6 dibaca, **When** pertanyaan di tabel dijawab, **Then** terdapat bukti kode bahwa `derive` tidak gagal pada praktiknya dan hash nol tidak tersimpan.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: `research.md` MUST berisi tabel klasifikasi 6 temuan CodeQL (#4, #5, #6, #14, #15, #16) dengan klasifikasi, lokasi `file:baris`, bukti kode, dan catatan pemilik repo.
- **FR-002**: Klasifikasi MUST salah satu dari: `false positive (buffer diisi OsRng)`, `false positive (kode tes)`, `disengaja (warisan)`, atau `nyata`.
- **FR-003**: #4 diklasifikasikan `disengaja (warisan)` dengan bukti bahwa database baru memakai salt per-database, hanya database lama yang pakai salt tetap.
- **FR-004**: #5, #16 diklasifikasikan `false positive (buffer diisi OsRng)` dengan bukti `OsRng.fill_bytes`.
- **FR-005**: #14, #15 diklasifikasikan `false positive (kode tes)` dengan bukti berada di dalam `#[cfg(test)] mod tests`.
- **FR-006**: #6 (`guardian.rs:98`) dijawab dengan bukti: apakah `derive` bisa gagal, apakah hash nol tersimpan, apakah kode bisa lolos verifikasi terhadap hash nol.
- **FR-007**: Setiap baris tabel MUST sertakan catatan singkat (satu kalimat) siap tempel pemilik repo saat menutup temuan di UI.
- **FR-008**: Dilarang mengubah konstanta kripto, salt, panjang nonce, format penyimpanan, format kawat, atau antarmuka UniFFI.
- **FR-009**: Dilarang menutup (dismiss) temuan CodeQL lewat UI, `gh`, atau API.
- **FR-010**: Dilarang mengubah `.github/workflows/codeql.yml`, setelan GitHub, ruleset, atau menjadikan CodeQL required check.
- **FR-011**: Dilarang mengubah `.specify/memory/constitution.md`.
- **FR-012**: Dilarang menambah berkas catatan, draf, atau handoff ke repo (Prinsip XIII).

### Key Entities *(include if feature involves data)*

- **Tabel klasifikasi**: 6 baris temuan di `research.md`.
- **Entri docs/decisions.md**: satu entri bila #4 diklasifikasikan `disengaja (warisan)`.
- **PR**: pull request ke main dengan `.github/pull_request_template.md` bahasa Indonesia, jenis "Lainnya: tinjauan keamanan (CodeQL)".

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: `research.md` berisi tepat 6 temuan dengan klasifikasi dan bukti `file:baris`.
- **SC-002**: Setiap klasifikasi valid sesuai daftar yang diizinkan.
- **SC-003**: #4 adalah `disengaja (warisan)` dan dibenarkan bukti mekanisme salt database baru vs lama.
- **SC-004**: #5 dan #16 adalah `false positive (buffer diisi OsRng)`.
- **SC-005**: #14 dan #15 adalah `false positive (kode tes)`.
- **SC-006**: #6 dijawab dengan bukti kode, tidak ada hash nol yang tersimpan, tidak ada kode yang lolos verifikasi terhadap hash nol.
- **SC-007**: Setiap baris tabel punya catatan pemilik repo satu kalimat.
- **SC-008**: Tidak ada perubahan kode kripto, format penyimpanan, atau antarmuka UniFFI.
- **SC-009**: `cargo test --manifest-path code/opg-core/Cargo.toml` lulus.
- **SC-010**: `/speckit.analyze` selesai dengan 0 temuan HIGH.

## Assumptions

- 13 temuan CodeQL lainnya sudah ditetapkan pemilik repo sebagai false positive dan tidak diseleksi untuk diubah.
- Nomor baris dalam tabel CodeQL bisa bergeser; bukti dicocokkan dengan isi kode, bukan hanya nomor.
- Perbaikan kode hanya diizinkan untuk #6 bila terbukti nyata dan tidak mengubah format yang tersimpan (rule 3). Hasil analisis: #6 bukan nyata, jadi tidak ada perubahan kode.
