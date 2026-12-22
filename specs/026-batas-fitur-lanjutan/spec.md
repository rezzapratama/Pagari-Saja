# Feature Specification: Batas Fitur Lanjutan (Live View, Deteksi Konten, Blokir Web)

**Feature Branch**: `026-batas-fitur-lanjutan`

**Created**: 2026-12-23

**Status**: Implemented

**Input**: User description: "Kelanjutan Q1: tunda live view atau pertahankan snapshot kamera. Q2: kata kunci saja, klasifikasi gambar, atau tunda. Q5: kategori, daftar URL, atau tunda."

## Overview

Keputusan cakupan untuk tiga kemampuan yang sudah ada. Tujuannya menetapkan apa yang dipertahankan, apa yang ditunda, dan apa yang tidak boleh dijanjikan ke pengguna. Fitur ini tidak menambah kemampuan baru.

- **Q1**: Pertahankan snapshot kamera. Live view video ditunda.
- **Q2**: Pertahankan kata kunci dan klasifikasi gambar lokal. Deteksi konten media sosial tambahan ditunda.
- **Q5**: Pertahankan blokir web per kategori dan daftar URL. Mode blokir lain ditunda.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Orang tua memakai snapshot kamera (Priority: P1)

Orang tua meminta satu potret kamera dari ponsel anak selama sesi yang disetujui. Anak melihat indikator sesi. Tidak ada video berkelanjutan.

**Why this priority**: Snapshot sudah ada dan cukup untuk memeriksa keadaan. Video berkelanjutan menambah beban baterai, privasi, dan risiko penyalahgunaan.

**Independent Test**: Mulai sesi kamera, terima satu potret, lalu pastikan sesi berakhir dan indikator hilang.

**Acceptance Scenarios**:

1. **Given** orang tua dan anak terhubung, **When** orang tua meminta potret kamera, **Then** satu potret diterima dan sesi berakhir.
2. **Given** anak belum memberi izin sesi, **When** potret diminta, **Then** permintaan ditolak dan tidak ada potret diambil.
3. **Given** sesi berjalan, **When** anak melihat layar, **Then** indikator kamera aktif tampil.

---

### User Story 2 - Deteksi memakai kata kunci dan klasifikasi gambar (Priority: P1)

Orang tua menerima peringatan untuk kata kunci yang dipilih dan untuk gambar yang melewati ambang klasifikasi. Deteksi berjalan di perangkat.

**Why this priority**: Keduanya sudah ada dan saling melengkapi: kata kunci menangkap teks, klasifikasi menangkap gambar. Menghapus salah satu akan menurunkan perlindungan.

**Independent Test**: Kirim teks dengan kata kunci, lalu gambar uji. Keduanya harus menghasilkan peringatan yang sesuai.

**Acceptance Scenarios**:

1. **Given** kata kunci "judi" aktif, **When** teks "judi online" terlihat, **Then** peringatan kata kunci tercatat.
2. **Given** klasifikasi gambar aktif, **When** gambar melewati ambang, **Then** temuan gambar tercatat tanpa menyimpan isi gambar.
3. **Given** daftar kata kunci kosong, **When** teks apa pun terlihat, **Then** tidak ada peringatan kata kunci.

---

### User Story 3 - Blokir web per kategori dan daftar URL (Priority: P1)

Orang tua memblokir domain per kategori dan menambah atau mengecualikan URL tertentu. Halaman yang diblokir menampilkan alasan.

**Why this priority**: Ini cara utama membatasi web. Keduanya sudah ada dan saling melengkapi.

**Independent Test**: Blokir kategori dewasa dan satu domain khusus, lalu buka keduanya di browser.

**Acceptance Scenarios**:

1. **Given** kategori dewasa diblokir, **When** domain berkategori dewasa dibuka, **Then** halaman diblokir dan kategori tampil.
2. **Given** satu domain ditambahkan ke daftar blokir, **When** subdomainnya dibuka, **Then** permintaan diblokir.
3. **Given** domain dikecualikan orang tua, **When** domain itu dibuka, **Then** permintaan diizinkan meski cocok kategori.
4. **Given** daftar filter tidak tersedia, **When** domain apa pun dibuka, **Then** akses gagal-tertutup kecuali domain yang selalu diizinkan.

---

### Edge Cases

- Potret kamera gagal: orang tua menerima pesan galat, sesi tetap berakhir, dan indikator hilang.
- Klasifikasi gambar tidak yakin: hasil di bawah ambang tidak memicu peringatan.
- Model klasifikasi tidak tersedia: deteksi kata kunci tetap berjalan.
- Domain IP literal tanpa nama domain: dibiarkan sesuai aturan yang ada.
- Domain yang dikecualikan tetap diblokir bila daftar filter tidak tersedia.
- Bahasa tampilan halaman blokir mengikuti bahasa aplikasi.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Sistem MUST mempertahankan pengambilan potret kamera satu kali selama sesi berizin, dan MUST NOT menyediakan video kamera berkelanjutan.
- **FR-002**: Setiap sesi potret MUST menampilkan indikator sistem kepada anak, dan MUST berakhir setelah satu potret atau galat.
- **FR-003**: Sistem MUST NOT mengambil potret tanpa izin sesi yang aktif.
- **FR-004**: Sistem MUST mendeteksi kata kunci yang dipilih orang tua pada teks yang terlihat, dan MUST menyimpan hanya peringatan, bukan isi lengkap.
- **FR-005**: Sistem MUST mengklasifikasi gambar di perangkat dan MUST mencatat temuan di atas ambang tanpa menyimpan isi gambar. Ambang merujuk `DetectThresholds::flag` di `code/opg-core/src/detect/mod.rs`.
- **FR-006**: Bila model klasifikasi tidak tersedia, deteksi kata kunci MUST tetap berjalan.
- **FR-007**: Sistem MUST memblokir domain berdasarkan kategori yang dipilih orang tua, daftar URL, dan langganan filter.
- **FR-008**: Pengecualian domain dari orang tua MUST menang atas semua sumber blokir.
- **FR-009**: Tanpa daftar filter, sistem MUST gagal-tertutup, kecuali domain yang selalu diizinkan dan IP literal.
- **FR-010**: Perluasan berikut MUST ditunda dan MUST NOT dijanjikan di antarmuka atau dokumentasi: video live, perekaman layar berkelanjutan, deteksi isi media sosial di luar klasifikasi gambar, dan mode blokir web lain.
- **FR-011**: Semua kemampuan yang dipertahankan MUST tetap tanpa server developer dan tanpa pengiriman data ke pihak ketiga.

### Key Entities

- **Sesi potret**: perangkat, jenis kamera, izin, status, satu hasil.
- **Peringatan**: jenis (kata kunci atau gambar), aplikasi, waktu, tanpa isi.
- **Aturan web**: kategori diblokir, domain diblokir, domain dikecualikan, langganan filter.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100 persen sesi potret berakhir setelah satu hasil atau galat.
- **SC-002**: 0 potret diambil tanpa izin sesi aktif.
- **SC-003**: 0 isi gambar atau teks lengkap tersimpan di berkas peringatan.
- **SC-004**: Kata kunci tetap menghasilkan peringatan pada 100 persen percobaan saat model gambar tidak tersedia.
- **SC-005**: 100 persen permintaan ke domain diblokir ditolak, termasuk lewat subdomain.
- **SC-006**: 0 janji live view, perekaman layar berkelanjutan, atau mode blokir baru di antarmuka dan dokumentasi.

## Assumptions

- Ketiga kemampuan yang dipertahankan sudah diimplementasikan dan diuji di repo.
- Live view video, perekaman layar berkelanjutan, dan deteksi media sosial tambahan bukan prioritas v1.
- Klasifikasi gambar adalah model lokal terbatas, bukan deteksi seluruh isi media sosial.
- Blokir web bergantung pada daftar filter yang disediakan pengguna atau proyek.
- Keputusan tunda dicatat di `docs/decisions.md` saat diimplementasikan.
