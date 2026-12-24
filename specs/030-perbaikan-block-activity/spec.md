# Feature Specification: Perbaikan Layar Blokir Fokus yang Tertinggal

**Feature Branch**: `030-perbaikan-block-activity`

**Created**: 2026-12-24

**Status**: Implemented

**Input**: User description: "BlockActivity lama masih muncul saat aplikasi dibuka setelah sesi fokus selesai; tombol Back menutupnya. Cek detail dan lebih dalam dulu untuk menentukan langkah perbaikan."

## Clarifications

### Session 2026-12-24

- Q: Saat sesi fokus selesai, aplikasi mana yang harus langsung menampilkan layar utama tanpa layar blokir lama? → A: C — aplikasi Pagari Saja dan aplikasi yang diblokir.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Layar blokir fokus hilang setelah sesi selesai (Priority: P1)

Anak membuka aplikasi yang diblokir selama sesi fokus. Layar blokir menjelaskan alasan dan sisa waktu. Saat sesi selesai, layar blokir itu tidak boleh bertahan. Anak dapat membuka aplikasi Pagari Saja maupun aplikasi yang diblokir tanpa melihat layar blokir lama.

**Why this priority**: Layar blokir yang tertinggal membuat anak mengira sesi masih berjalan. Anak juga dapat melihat layar yang seharusnya sudah tidak berlaku.

**Independent Test**: Mulai sesi fokus 10 menit untuk satu aplikasi. Buka aplikasi itu sampai layar blokir tampil. Tunggu sesi selesai. Periksa layar blokir hilang. Buka aplikasi dari launcher. Periksa layar utama tampil tanpa layar blokir lama.

**Acceptance Scenarios**:

1. **Given** sesi fokus berjalan dan layar blokir tampil, **When** sesi fokus mencapai waktu selesai, **Then** layar blokir menutup sendiri tanpa tindakan anak.
2. **Given** sesi fokus selesai saat layar blokir berada di latar belakang, **When** anak membuka aplikasi Pagari Saja atau aplikasi yang diblokir dari launcher, **Then** layar utama aplikasi yang dibuka tampil langsung dan layar blokir lama tidak muncul.
3. **Given** orang tua mengakhiri sesi fokus lebih awal, **When** tick sinkronisasi berikutnya selesai (paling lambat 30 detik), **Then** layar blokir fokus menutup.
4. **Given** sesi fokus diganti dengan sesi yang tidak memblokir aplikasi itu, **When** perubahan sesi diterapkan, **Then** layar blokir lama menutup.
5. **Given** sesi fokus sudah selesai dan proses aplikasi dimulai ulang, **When** anak membuka aplikasi, **Then** layar blokir lama tidak muncul.

---

### User Story 2 - Tombol Back tidak membuka aplikasi di balik layar blokir (Priority: P1)

Saat layar blokir aktif, anak menekan tombol Back. Perangkat harus kembali ke layar utama perangkat. Perangkat tidak boleh membuka aplikasi yang diblokir atau layar utama aplikasi orang tua.

**Why this priority**: Tombol Back tidak boleh menjadi jalan pintas untuk melihat aplikasi yang diblokir. Perilaku Back yang salah juga menjadi gejala layar blokir lama menutupi layar utama aplikasi.

**Independent Test**: Mulai sesi fokus. Buka aplikasi yang diblokir sampai layar blokir tampil. Tekan Back. Periksa perangkat berada di layar utama perangkat, bukan di aplikasi yang diblokir atau layar utama aplikasi orang tua.

**Acceptance Scenarios**:

1. **Given** layar blokir fokus aktif, **When** anak menekan Back, **Then** perangkat menampilkan layar utama perangkat.
2. **Given** layar blokir fokus aktif, **When** anak menekan Back, **Then** aplikasi yang diblokir tetap tidak terbuka.
3. **Given** layar blokir fokus aktif, **When** anak menekan Back, **Then** layar utama aplikasi orang tua tidak terbuka.
4. **Given** layar blokir fokus aktif, **When** anak menekan Back lalu membuka aplikasi yang diblokir lagi, **Then** layar blokir aktif tampil kembali.

---

### Edge Cases

- Sesi fokus berakhir saat layar perangkat mati atau terkunci. Setelah anak membuka kunci, layar blokir lama tidak muncul.
- Sesi fokus berakhir tepat saat anak membuka aplikasi dari launcher.
- Anak menekan Back berulang kali pada layar blokir aktif.
- Anak berpindah aplikasi atau menekan Home saat layar blokir tampil, lalu membuka aplikasi lagi setelah sesi selesai.
- Aplikasi sistem penting, panggilan darurat, dan Pengaturan tetap dapat diakses selama sesi fokus sesuai perilaku 022.
- Aplikasi yang diblokir keluar dari daftar blokir karena sesi baru atau aturan baru.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Saat sesi fokus berakhir, layar blokir fokus MUST menutup sendiri paling lambat 2 detik setelah waktu berakhir saat perangkat aktif.
- **FR-002**: Saat orang tua mengakhiri sesi fokus lebih awal, layar blokir fokus MUST menutup paling lambat dalam satu tick sinkronisasi (paling lambat 30 detik).
- **FR-003**: Setelah sesi fokus berakhir, membuka aplikasi Pagari Saja atau aplikasi yang diblokir dari launcher MUST langsung menampilkan layar utama aplikasi yang dibuka. Layar blokir lama MUST NOT muncul.
- **FR-004**: Setelah anak meninggalkan layar blokir, layar itu MUST NOT muncul kembali saat aplikasi dibuka, walaupun blokir sudah berakhir.
- **FR-005**: Saat layar blokir aktif, tombol Back MUST membawa anak ke layar utama perangkat. Tombol Back MUST NOT membuka aplikasi yang diblokir atau layar utama aplikasi orang tua.
- **FR-006**: Tombol Back MUST NOT menjadi cara yang diperlukan untuk membersihkan layar blokir lama setelah sesi fokus selesai.
- **FR-007**: Saat sesi fokus diganti atau aplikasi keluar dari daftar blokir, layar blokir milik sesi lama MUST menutup.
- **FR-008**: Ponsel yang terkunci atau proses aplikasi yang dimulai ulang MUST NOT memunculkan layar blokir fokus yang sudah kedaluwarsa.
- **FR-009**: Layar blokir MUST tetap menampilkan alasan, sisa waktu, jam selesai, dan tombol permintaan pengecualian. Dukungan pembaca layar 028 MUST tetap lulus.
- **FR-010**: Perilaku blokir untuk batas waktu harian, downtime, dan blokir paket MUST tetap seperti semula.

### Key Entities

- **Sesi fokus**: Sesi milik orang tua untuk perangkat anak. Sesi menyimpan daftar aplikasi yang diblokir, waktu mulai, dan waktu berakhir.
- **Layar blokir**: Penjelasan blokir untuk satu aplikasi. Layar menampilkan alasan, sisa waktu, dan tombol permintaan pengecualian. Layar hanya berlaku selama alasan blokirnya aktif.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100 persen percobaan (minimal 10 kali) dengan sesi selesai saat layar blokir tampil menutup layar blokir dalam 2 detik tanpa tindakan anak.
- **SC-002**: 100 persen percobaan membuka aplikasi Pagari Saja atau aplikasi yang diblokir dari launcher setelah sesi selesai menampilkan layar utama aplikasi yang dibuka langsung. Layar blokir lama muncul 0 kali.
- **SC-003**: 100 persen percobaan menekan Back saat layar blokir aktif menuju layar utama perangkat. Aplikasi yang diblokir dan layar utama aplikasi orang tua terbuka 0 kali.
- **SC-004**: 100 persen penghentian sesi lebih awal dari dashboard menutup layar blokir dalam satu tick sinkronisasi (paling lambat 30 detik).
- **SC-005**: Semua uji perilaku fokus 022 dan aksesibilitas layar blokir 028 tetap lulus tanpa regresi.

## Assumptions

- Fitur Focus Mode 022 tetap sumber kebenaran untuk sesi fokus. Sesi berakhir saat sisa waktu nol, orang tua menghentikannya, atau sesi baru menggantikannya.
- Fokus perbaikan hanya temuan terpisah ini. Temuan lain dari pengujian perangkat ditangani di spec terpisah.
- Lapisan aturan, format sinkronisasi, dan kontrak data tidak perlu berubah karena perbaikan ini.
- Uji perangkat memakai vivo V2440 dengan Android 16/API 36 bila tersedia. Uji otomatis dipakai untuk perilaku yang dapat diuji tanpa perangkat.
- Ponsel tetap mematuhi perilaku sistem saat layar mati, terkunci, atau proses aplikasi dimulai ulang.
