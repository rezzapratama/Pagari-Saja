# Feature Specification: Sembunyikan Donasi di Build Toko

**Feature Branch**: `019-hide-donation-store`

**Created**: 2026-12-22

**Status**: Draft

**Input**: User description: "Menyembunyikan menu donasi dari build toko. Build internal tetap menampilkan. Dashboard tetap menampilkan. Dibuat sekarang atau nanti tergantung kebutuhan rilis toko."

## Clarifications

### Session 2026-12-22

- Q: Kapan fitur ini dikerjakan? → A: Sekarang, dengan build toko terpisah. Build biasa tetap menampilkan donasi.
- Q: Apa arti build toko? → A: Build yang disiapkan untuk Play Store atau App Store, bukan build debug atau sideload.
- Q: Apakah dashboard ikut disembunyikan? → A: Tidak. Dashboard hanya desktop dan selalu menampilkan donasi.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Build Toko Tanpa Donasi (Priority: P1)

Maintainer membuat build untuk Play Store atau App Store. Menu donasi tidak tampil.

**Why this priority**: Tautan pembayaran eksternal berisiko ditolak review toko. Ini tujuan utama fitur.

**Independent Test**: Buat build toko Android dan iOS, buka grup Bantuan, dan pastikan tidak ada baris Donasi.

**Acceptance Scenarios**:

1. **Given** build toko Android, **When** pengguna membuka grup Bantuan, **Then** baris Donasi tidak tampil.
2. **Given** build toko iOS, **When** pengguna membuka grup Bantuan, **Then** baris Donasi tidak tampil.
3. **Given** build toko dalam bahasa apa pun, **Then** baris Donasi tetap tidak tampil.
4. **Given** build toko, **Then** tidak ada jalur di UI untuk membuka tautan DANA atau PayPal.

---

### User Story 2 - Build Internal Tetap Menampilkan Donasi (Priority: P2)

Pengguna build debug atau sideload tetap bisa berdonasi.

**Why this priority**: Donasi tetap dibutuhkan di build di luar toko.

**Independent Test**: Buat build debug Android dan build biasa iOS, lalu buka Donasi.

**Acceptance Scenarios**:

1. **Given** build debug Android, **Then** baris Donasi tampil dan dua tautan terbuka.
2. **Given** build iOS biasa, **Then** baris Donasi tampil dan dua tautan terbuka.
3. **Given** dashboard, **Then** blok Donasi tampil.

---

### User Story 3 - Bukti Build Toko (Priority: P3)

Maintainer membuktikan build toko tidak memuat menu donasi.

**Why this priority**: Kesalahan jalur build bisa lolos tanpa terlihat.

**Independent Test**: Periksa hasil build toko dan jalankan gerbang uji.

**Acceptance Scenarios**:

1. **Given** build toko selesai, **Then** pemeriksaan hasil build menunjukkan menu donasi tidak aktif.
2. **Given** build toko, **Then** gerbang uji Android dan iOS yang ada tetap lulus.

---

### Edge Cases

- Build toko dibuat tanpa penanda toko: menu tampil. Cegah dengan nama build yang eksplisit dan perintah terdokumentasi.
- Build debug tidak boleh terpengaruh.
- Teks donasi boleh tetap ada sebagai resource, tetapi tidak boleh tampil dan tidak boleh dapat dibuka.
- Dialog galat dan aksi Salin tautan juga tidak boleh muncul di build toko.
- Grup Bantuan lain (laporan masalah, bahasa, tentang) tetap berfungsi di build toko.
- Dashboard tidak punya build toko.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Build toko Android MUST menyembunyikan baris Donasi dari grup Bantuan.
- **FR-002**: Build toko iOS MUST menyembunyikan baris Donasi dari grup Bantuan.
- **FR-003**: Build non-toko Android dan iOS MUST tetap menampilkan baris Donasi.
- **FR-004**: Dashboard MUST tetap menampilkan blok Donasi.
- **FR-005**: Build toko MUST NOT menyediakan jalur UI untuk membuka tautan DANA atau PayPal.
- **FR-006**: Build toko MUST tetap menyediakan laporan masalah, pilihan bahasa, dan bagian Tentang.
- **FR-007**: Fitur MUST NOT menambah data pengguna, pelacakan, atau SDK baru.
- **FR-008**: Build toko MUST dapat dibuat dengan perintah yang terdokumentasi dan berbeda dari build biasa.
- **FR-009**: Perilaku tersembunyi MUST berlaku di semua bahasa yang didukung.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Di build toko Android dan iOS, baris Donasi tidak terlihat di ketiga bahasa.
- **SC-002**: Di build debug Android dan build biasa iOS, baris Donasi terlihat dan membuka dua tautan.
- **SC-003**: Dashboard menampilkan blok Donasi.
- **SC-004**: Tidak ada tautan donasi yang dapat dibuka dari UI build toko.
- **SC-005**: Build toko lulus gerbang uji yang sama dengan build biasa.

## Assumptions

- Fitur 018 sudah menyediakan menu donasi di tiga app.
- Build toko adalah build terpisah yang eksplisit. Build debug dan sideload bukan build toko.
- Dashboard bukan target distribusi toko.
- Aturan detail Play Store dan App Store tidak diatur di sini. Fitur ini hanya menyiapkan pemisahan build.
- Nama perintah dan mekanisme flag diputuskan pada tahap perencanaan.
- Tidak ada perubahan pada inti Rust atau kontrak protokol.
