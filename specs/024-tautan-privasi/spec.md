# Feature Specification: Tautan Privasi

**Feature Branch**: `024-tautan-privasi`

**Created**: 2026-12-23

**Status**: Implemented

**Input**: User description: "Q7 tautan privasi"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Orang tua membuka kebijakan privasi (Priority: P1)

Orang tua menemukan tautan kebijakan privasi di dashboard, di aplikasi Android, dan di README. Tautan membuka halaman kebijakan yang dapat dibaca tanpa akun.

**Why this priority**: Tanpa tautan yang dapat ditemukan, kebijakan privasi tidak berguna.

**Independent Test**: Buka dashboard, klik tautan privasi, dan pastikan halaman kebijakan terbuka.

**Acceptance Scenarios**:

1. **Given** dashboard terbuka, **When** orang tua menekan tautan privasi, **Then** halaman kebijakan privasi terbuka di browser.
2. **Given** aplikasi Android terbuka di layar Tentang, **When** orang tua menekan tautan privasi, **Then** dialog kebijakan lokal terbuka dengan tombol browser.
3. **Given** README dibuka, **When** pembaca menekan tautan privasi, **Then** halaman yang sama terbuka.

---

### User Story 2 - Kebijakan menjelaskan data dengan jujur (Priority: P1)

Kebijakan menyatakan data apa yang diproses, di mana disimpan, apa yang dikirim keluar, dan cara menghubungi proyek. Isinya harus sesuai perilaku aplikasi.

**Why this priority**: Tautan ke halaman kosong atau menyesatkan lebih buruk daripada tidak ada tautan.

**Independent Test**: Bandingkan setiap pernyataan kebijakan dengan perilaku yang tercatat di docs arsitektur.

**Acceptance Scenarios**:

1. **Given** kebijakan dibuka, **When** pembaca mencari penyimpanan data, **Then** dinyatakan bahwa data keluarga disimpan di perangkat pengguna.
2. **Given** kebijakan dibuka, **When** pembaca mencari pengiriman data, **Then** dinyatakan tidak ada server developer dan data hanya dikirim ke perangkat yang dipasangkan.
3. **Given** kebijakan dibuka, **When** pembaca mencari kontak, **Then** ada alamat surel dan tautan SECURITY.md.

---

### User Story 3 - Tautan tetap bekerja tanpa internet (Priority: P2)

Bila kebijakan dibundel di aplikasi, tautan membuka teks lokal saat offline.

**Why this priority**: Privasi tetap harus dapat dibaca di ponsel tanpa jaringan.

**Independent Test**: Matikan jaringan, lalu buka tautan privasi dari aplikasi Android.

**Acceptance Scenarios**:

1. **Given** aplikasi Android dan tanpa jaringan, **When** tautan privasi ditekan, **Then** kebijakan versi lokal tampil.

---

### Edge Cases

- Tidak ada browser di perangkat: tampilkan pilihan salin tautan, seperti menu donasi.
- Halaman utama tidak dapat dijangkau: buka salinan lokal (khusus Android; dashboard menawarkan salin tautan).
- Bahasa perangkat bukan Indonesia: kebijakan tetap tersedia dalam bahasa yang didukung; minimal Indonesia dan Inggris.
- Kebijakan berubah: versi dan tanggal diperbarui, dan aplikasi menampilkan versi lokal yang sama.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dashboard MUST menampilkan tautan kebijakan privasi di bagian bawah atau menu bantuan.
- **FR-002**: Aplikasi Android MUST menampilkan tautan privasi di layar Tentang.
- **FR-003**: README MUST memuat tautan kebijakan privasi yang sama.
- **FR-004**: Kebijakan MUST menjelaskan data yang diproses, penyimpanan lokal, pengiriman hanya ke perangkat terpasang, dan peran layanan opsional.
- **FR-005**: Kebijakan MUST menyebut alamat kontak dan tautan kebijakan keamanan.
- **FR-006**: Kebijakan MUST memiliki nomor versi dan tanggal berlaku.
- **FR-007**: Aplikasi MUST menyediakan salinan lokal kebijakan agar tetap terbaca tanpa jaringan.
- **FR-008**: Tautan MUST membuka browser sistem, dan MUST menyediakan salin tautan bila tidak ada browser.
- **FR-009**: Halaman kebijakan MUST NOT memuat pelacak pihak ketiga.
- **FR-010**: Kebijakan MUST tersedia dalam bahasa Indonesia dan Inggris.

### Key Entities

- **Dokumen kebijakan**: judul, versi, tanggal berlaku, isi per bahasa.
- **Salinan lokal**: versi yang dibundel di aplikasi.
- **Tautan**: alamat yang dipakai dashboard, aplikasi, dan README.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Tautan privasi dapat dijangkau dari tiga permukaan: dashboard, aplikasi Android, dan README.
- **SC-002**: 100 persen pernyataan kebijakan cocok dengan perilaku yang tercatat.
- **SC-003**: Kebijakan terbuka dalam waktu kurang dari 5 detik pada jaringan normal.
- **SC-004**: 0 permintaan pihak ketiga saat halaman kebijakan dibuka.
- **SC-005**: Kebijakan lokal dapat dibaca tanpa jaringan pada 100 persen percobaan.

## Assumptions

- Halaman kebijakan di-host di repositori GitHub proyek sampai ada situs resmi.
- Tidak ada data yang dikumpulkan oleh halaman kebijakan itu sendiri.
- Kebijakan bukan nasihat hukum; peninjauan hukum di luar cakupan.
- Bahasa pertama Indonesia, lalu Inggris; bahasa lain mengikuti fitur bahasa.
- Satu alamat resmi adalah `docs/PRIVACY.md`. URL yang dipakai: `https://github.com/rezzapratama/Pagari-Saja/blob/main/docs/PRIVACY.md`.
