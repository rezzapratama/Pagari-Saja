# Feature Specification: Maskot Bao di README

**Feature Branch**: `022-focus-plan`

**Created**: 2026-12-23

**Status**: Draft

**Input**: User description: "Tambahkan gambar maskot Bao (ink-folk doodle) di README, di bawah badge donasi Buy Me a Coffee."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pengunjung melihat maskot dan tombol donasi (Priority: P1)

Pengunjung repository membuka README dan melihat maskot Bao tepat di bawah badge donasi Buy Me a Coffee.

**Why this priority**: Ini satu-satunya tujuan fitur. Tanpa ini, tidak ada nilai yang dikirim.

**Independent Test**: Buka README di GitHub. Badge donasi tampil lebih dulu, lalu gambar Bao.

**Acceptance Scenarios**:

1. **Given** README pada branch `022-focus-plan`, **When** dibuka di GitHub, **Then** badge donasi tampil lebih dulu, lalu gambar Bao.
2. **Given** gambar Bao tampil, **When** pengunjung mengkliknya, **Then** browser membuka `https://github.com/sponsors/rezzapratama`.

---

### Edge Cases

- Klien markdown tanpa internet: gambar eksternal tidak dimuat, tetapi teks alternatif "Maskot Bao" tetap terbaca.
- Endpoint gambar tidak tersedia: ikon rusak tampil, badge donasi tetap utuh.
- Parameter URL mengandung `&`: penulisan HTML wajib memakai `&amp;` agar URL tidak terpotong.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: README MUST memuat gambar Bao dari `https://ink-folk.vercel.app/api/v1/doodle/svg` dengan parameter `seed=Bao`, `size=256`, `shape=rounded`, `background=transparent`, `scale=88`, `face=laugh`, `hair=cap`.
- **FR-002**: Gambar MUST berada di bawah badge donasi Buy Me a Coffee.
- **FR-003**: Gambar MUST memiliki teks alternatif "Maskot Bao".
- **FR-004**: Gambar MUST menjadi tautan ke `https://github.com/sponsors/rezzapratama`.
- **FR-005**: Lebar tampil gambar MUST tidak melebihi 96 piksel.

### Key Entities

Tidak ada data baru. Fitur hanya mengubah konten README.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Gambar Bao tampil saat README dibuka di GitHub.
- **SC-002**: Klik gambar membuka halaman Sponsors dalam satu klik.
- **SC-003**: Semua parameter URL gambar utuh, tanpa karakter yang rusak.

## Assumptions

- Format SVG dipakai karena 4 KB dan tetap tajam di semua ukuran.
- Badge donasi shields.io yang sudah ada dipertahankan.
- Lebar 96 piksel dipilih agar seimbang dengan badge setinggi 32 piksel.
