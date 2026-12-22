# Feature Specification: Kelengkapan dan Paritas Bahasa

**Feature Branch**: `025-bahasa-baru`

**Created**: 2026-12-23

**Status**: Implemented

**Input**: User description: "Q8 bahasa baru"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pengguna memilih bahasa (Priority: P1)

Orang tua membuka daftar bahasa, memilih bahasa, dan antarmuka langsung memakai bahasa itu. Pilihan tersimpan setelah aplikasi ditutup.

**Why this priority**: Tanpa pemilih bahasa, dukungan bahasa baru tidak dapat dipakai.

**Independent Test**: Pilih Inggris, tutup dan buka aplikasi, lalu pastikan teks tetap Inggris.

**Acceptance Scenarios**:

1. **Given** bahasa saat ini Indonesia, **When** pengguna memilih Inggris, **Then** teks antarmuka berubah ke Inggris.
2. **Given** pengguna sudah memilih Melayu, **When** aplikasi dibuka ulang, **Then** bahasa Melayu tetap aktif.
3. **Given** bahasa perangkat tidak didukung, **When** aplikasi pertama kali dibuka, **Then** antarmuka memakai Indonesia.

---

### User Story 2 - Menambah bahasa tanpa mengubah kode (Priority: P2)

Kontributor menambah terjemahan dengan membuat berkas terjemahan baru dan mendaftarkannya. Kode tidak berubah selain daftar bahasa.

**Why this priority**: Biaya menambah bahasa harus rendah agar terjemahan komunitas mungkin.

**Independent Test**: Tambah satu bahasa uji dari salinan berkas yang ada, daftarkan, lalu pastikan bahasa itu muncul di pemilih.

**Acceptance Scenarios**:

1. **Given** berkas terjemahan bahasa baru lengkap, **When** bahasa didaftarkan, **Then** bahasa muncul di daftar tanpa perubahan logika lain.
2. **Given** berkas terjemahan sebagian, **When** bahasa dipilih, **Then** teks yang belum diterjemahkan kembali ke Indonesia, bukan kosong atau kunci mentah.

---

### User Story 3 - Teks yang berubah tetap konsisten (Priority: P3)

Saat teks Indonesia berubah, penerjemah dapat menemukan kunci yang belum diterjemahkan.

**Why this priority**: Terjemahan usang membuat petunjuk keselamatan menyesatkan.

**Independent Test**: Ubah satu teks Indonesia, lalu jalankan pemeriksaan kelengkapan.

**Acceptance Scenarios**:

1. **Given** satu kunci baru di berkas Indonesia, **When** pemeriksaan dijalankan, **Then** kunci yang hilang di setiap bahasa dilaporkan.
2. **Given** semua bahasa lengkap, **When** pemeriksaan dijalankan, **Then** hasilnya bersih.

---

### Edge Cases

- Teks lebih panjang di bahasa lain: tata letak tetap terbaca, tombol tidak terpotong.
- Bahasa kanan-ke-kiri: tata letak tidak rusak. Bila belum siap, bahasa itu tidak ditawarkan.
- Nama merek "Pagari Saja" tidak diterjemahkan.
- Istilah teknis dan nama aplikasi tetap bentuk aslinya.
- Format tanggal dan angka mengikuti bahasa yang dipilih.
- Bahasa berubah saat ada dialog aktif: tidak ada teks campur dalam satu layar setelah dimuat ulang.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Aplikasi MUST menyediakan daftar bahasa yang tersedia di layar pengaturan.
- **FR-002**: Pilihan bahasa MUST tersimpan dan dipakai saat aplikasi dibuka ulang.
- **FR-003**: Bahasa yang tidak tersedia MUST jatuh ke Indonesia.
- **FR-004**: Setiap kunci yang belum diterjemahkan MUST menampilkan teks Indonesia, bukan kunci mentah atau teks kosong.
- **FR-005**: Menambah bahasa MUST cukup dengan berkas terjemahan dan pendaftaran, tanpa mengubah logika fitur.
- **FR-006**: Pemeriksaan kelengkapan MUST melaporkan kunci yang hilang per bahasa.
- **FR-007**: Format tanggal dan angka MUST mengikuti bahasa aktif.
- **FR-008**: Nama merek dan istilah teknis MUST tetap seperti aslinya.
- **FR-009**: Tata letak MUST tetap terbaca untuk teks yang lebih panjang, dan bahasa kanan-ke-kiri hanya ditawarkan bila tata letaknya siap.
- **FR-010**: Dashboard dan aplikasi Android MUST memakai kumpulan bahasa yang sama, atau menjelaskan perbedaannya di dokumentasi.

### Key Entities

- **Berkas terjemahan**: bahasa, kunci, teks.
- **Daftar bahasa**: kode bahasa, nama tampilan, status (lengkap atau sebagian).
- **Bahasa aktif**: pilihan pengguna yang tersimpan.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pengguna dapat mengganti bahasa dalam waktu kurang dari 5 detik.
- **SC-002**: Pilihan bahasa bertahan pada 100 persen pembukaan ulang aplikasi.
- **SC-003**: 0 kunci mentah atau teks kosong tampil karena terjemahan hilang.
- **SC-004**: Menambah satu bahasa membutuhkan perubahan pada paling banyak satu daftar bahasa dan satu berkas terjemahan per platform (Android dan dashboard).
- **SC-005**: Pemeriksaan kelengkapan menyelesaikan seluruh kunci dalam waktu kurang dari 10 detik.

## Assumptions

- Bahasa awal: Indonesia (bawaan), Inggris, dan Melayu.
- Terjemahan disimpan di perangkat, tanpa layanan terjemahan online.
- Kualitas terjemahan ditanggung kontributor; aplikasi hanya menjamin kelengkapan.
- Bahasa kanan-ke-kiri ditunda sampai tata letak diuji.
