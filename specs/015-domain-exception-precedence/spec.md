# Feature Specification: Presedensi Pengecualian Domain

**Feature Branch**: `015-domain-exception-precedence`

**Created**: 2026-12-20

**Status**: Draft

**Input**: User description: "Pengecualian `@@` pada daftar filter domain memakai presedensi adblock: pengecualian menang atas semua blokir domain."

## Clarifications

### Session 2026-12-20

- Q: Bagaimana presedensi pengecualian `@@` terhadap aturan lain? → A: Semantik adblock penuh. Pengecualian menang atas semua blokir domain.
- Q: Ketika daftar filter tidak tersedia, apakah pengecualian tetap berlaku? → A: Tidak. Semua host diblokir dan pengecualian diabaikan (fail-closed).
- Q: Apakah pengecualian berlaku di semua jalur penyaringan domain? → A: Ya. Aksesibilitas, filter web DNS, dan browser memakai daftar aturan yang sama.
- Q: Apakah domain yang dikecualikan harus terlihat di dashboard? → A: Tidak. Cukup jumlah di laporan impor, tanpa UI baru.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pengecualian dari daftar impor membuka domain (Priority: P1)

Orang tua mengimpor daftar filter yang memuat `@@||sekolah.example^`. Anak dapat membuka `sekolah.example` dan subdomainnya, walau daftar lain memblokir domain itu.

**Why priority**: Ini inti fitur. Tanpa ini, baris `@@` tetap dibuang dan fitur tidak ada.

**Independent Test**: Impor daftar berisi blokir dan pengecualian untuk domain yang sama. Evaluasi domain itu. Hasilnya harus "tidak diblokir".

**Acceptance Scenarios**:

1. **Given** daftar memuat `||contoh.com^` dan `@@||contoh.com^`, **When** domain `contoh.com` dievaluasi, **Then** hasilnya tidak diblokir.
2. **Given** pengecualian `@@||contoh.com^`, **When** `sub.contoh.com` dievaluasi, **Then** hasilnya tidak diblokir.
3. **Given** pengecualian `@@||contoh.com^`, **When** `contoh.com.evil.net` dievaluasi, **Then** hasilnya tetap diblokir bila ada aturan yang cocok.

---

### User Story 2 - Pengecualian terlihat di laporan impor (Priority: P2)

Orang tua melihat berapa baris pengecualian yang diterima dari daftar yang diimpor. Baris itu tidak lagi dihitung sebagai "dilewati".

**Why priority**: Tanpa laporan yang jujur, orang tua tidak tahu daftar itu membuka domain tertentu.

**Independent Test**: Impor daftar dengan 3 baris pengecualian valid. Laporan harus menunjukkan 3 pengecualian, bukan 3 baris dilewati.

**Acceptance Scenarios**:

1. **Given** daftar memuat 3 baris `@@` valid, **When** impor selesai, **Then** laporan menghitung 3 pengecualian.
2. **Given** baris `@@` tidak valid, **When** impor selesai, **Then** baris itu dihitung sebagai dilewati dengan alasan.

---

### User Story 3 - Pengecualian tidak membuka domain lain (Priority: P2)

Pengecualian hanya berlaku untuk host yang cocok. Pengecualian tidak membuka domain mirip.

**Why priority**: Kesalahan pencocokan bisa membuka situs yang tidak dimaksud.

**Independent Test**: Pengecualian `@@||contoh.com^`, lalu evaluasi `bukancontoh.com` dan `contoh.com.evil.net` dengan aturan blokir aktif.

**Acceptance Scenarios**:

1. **Given** `@@||contoh.com^`, **When** `bukancontoh.com` dievaluasi, **Then** pengecualian tidak berlaku.
2. **Given** `@@||contoh.com^`, **When** `contoh.com.evil.net` dievaluasi, **Then** pengecualian tidak berlaku.

### Edge Cases

- Pengecualian untuk domain yang tidak pernah diblokir: hasil tidak berubah (no-op).
- Pengecualian ganda untuk domain yang sama: tidak mengubah hasil.
- Pengecualian untuk subdomain saat domain induk diblokir: host subdomain itu dibuka, domain induk tetap diblokir.
- Baris `@@` dengan bentuk tidak dikenal: dilewati dan dihitung.
- Daftar filter gagal dimuat: semua host diblokir dan pengecualian diabaikan.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Pengimpor MUST menyimpan baris `@@` yang valid sebagai pengecualian, bukan membuangnya.
- **FR-002**: Penentu kebijakan MUST memeriksa pengecualian sebelum memutuskan blokir domain.
- **FR-003**: Pengecualian MUST menang atas semua sumber blokir domain: daftar impor, daftar blokir orang tua, dan kategori.
- **FR-004**: Pencocokan pengecualian MUST memakai aturan suffix yang sama dengan blokir. `contoh.com` mencakup subdomainnya, tetapi bukan domain mirip.
- **FR-005**: Pengecualian untuk domain yang tidak diblokir MUST tidak mengubah hasil.
- **FR-006**: Laporan impor MUST menghitung pengecualian terpisah dari baris yang dilewati.
- **FR-007**: Baris `@@` tidak valid MUST tetap dilewati dan dihitung dengan alasan.
- **FR-008**: Riwayat domain MUST dapat mencatat bahwa sebuah host dibuka karena pengecualian.
- **FR-009**: Perubahan MUST tidak membuka host yang tidak cocok dengan pengecualian.
- **FR-010**: Data pengecualian MUST tersimpan lokal dan terenkripsi seperti aturan lain.
- **FR-011**: Ketika daftar filter tidak tersedia, sistem MUST memblokir semua host dan mengabaikan pengecualian.
- **FR-012**: Pengecualian MUST berlaku konsisten di semua jalur penegakan domain: layanan aksesibilitas, filter web DNS, dan browser.

### Key Entities

- **Pengecualian domain**: pola host dari baris `@@` yang valid, disimpan bersama aturan filter.
- **Keputusan domain**: hasil evaluasi untuk satu host: diblokir, dibuka karena pengecualian, atau dibuka normal.
- **Laporan impor**: jumlah diterima, dilewati per alasan, dan pengecualian.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Uji presedensi lulus untuk 100% kombinasi sumber blokir: daftar impor, daftar blokir orang tua, dan kategori.
- **SC-002**: 0 kasus pengecualian membuka host yang tidak cocok, diuji dengan minimal 4 domain mirip.
- **SC-003**: Jumlah pengecualian di laporan sama dengan jumlah baris `@@` valid di input pada 3 sampel daftar.
- **SC-004**: Impor daftar 10.000 baris tetap selesai di bawah 5 detik pada mesin pengembangan.
- **SC-005**: Semua uji lama lulus, atau perubahan kontraknya tercatat di `docs/decisions.md`.

## Assumptions

- Pengecualian berlaku global untuk semua daftar yang dimuat, bukan per langganan.
- Hanya bentuk `@@` yang diterima pengimpor saat ini yang disimpan, misalnya `@@||domain^`.
- Pengecualian mengalahkan daftar blokir orang tua dan kategori, sesuai keputusan pengguna.
- Daftar izin orang tua (always allowed) tetap terpisah; perilakunya tidak diubah spec ini.
- Dashboard cukup menampilkan jumlah pengecualian di laporan impor. Tidak ada UI baru.
