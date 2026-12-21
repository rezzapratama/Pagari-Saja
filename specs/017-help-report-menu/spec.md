# Feature Specification: Menu Bantuan, Laporan Masalah, dan Bahasa

**Feature Branch**: `017-help-report-menu`

**Created**: 2026-12-22

**Status**: Draft

**Input**: User description: "Semua app (Android, iOS, dashboard) punya menu Bantuan untuk lapor bug lewat email. Bahasa utama Indonesia di setiap app, plus pilihan bahasa opsional Inggris dan Melayu. Pakai formulir lengkap, diagnostik terredaksi, pratinjau, salin, dan unduh laporan."

## Clarifications

### Session 2026-12-22

- Q: Apakah pilihan bahasa berlaku untuk semua permukaan app atau hanya layar utama? → A: Semua permukaan. Layar utama, layar blokir, notifikasi, dialog, galat, dan laporan memakai bahasa terpilih.
- Q: Jika pengguna sudah memilih bahasa, apakah bahasa sistem masih menimpa pilihan itu? → A: Pilihan tersimpan menang. Bahasa sistem hanya dipakai saat belum ada pilihan.
- Q: Format tanggal, waktu, dan angka ikut bahasa app atau tetap format Indonesia? → A: Ikut bahasa aktif.
- Q: Varian Melayu mana yang dipakai: satu standar atau khusus Malaysia? → A: Melayu Malaysia (ms-MY).
- Q: Apakah nama perangkat ikut di laporan diagnostik? → A: Tidak. Hanya model perangkat.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Laporkan masalah lewat email (Priority: P1)

Orang tua menemukan masalah di salah satu app. Ia membuka bagian Bantuan, mengisi formulir singkat, lalu menekan Laporkan. App email terbuka dengan tujuan, subjek, dan isi laporan yang sudah terisi.

**Why this priority**: Tanpa kanal laporan, masalah pengguna tidak pernah sampai ke tim. Ini nilai inti fitur.

**Independent Test**: Buka Bantuan di tiap app, isi dua kolom wajib, tekan Laporkan, dan pastikan app email terbuka dengan isi benar. Pastikan tidak ada email terkirim tanpa tindakan pengguna.

**Acceptance Scenarios**:

1. **Given** bagian Bantuan terbuka, **When** pengguna menekan Laporkan masalah, **Then** formulir tampil dengan kolom jenis, apa terjadi, apa diharapkan, langkah reproduksi, dan dampak.
2. **Given** kolom wajib terisi, **When** pengguna menekan Kirim, **Then** app email terbuka dengan alamat tujuan, subjek bermerek Pagari, dan isi laporan.
3. **Given** kolom wajib kosong, **When** pengguna menekan Kirim, **Then** pesan galat tampil dan app email tidak terbuka.
4. **Given** app email terbuka, **When** pengguna membatalkan, **Then** app kembali ke formulir tanpa mengirim apa pun.

---

### User Story 2 - Tinjau dan redaksi diagnostik (Priority: P2)

Sebelum mengirim, pengguna melihat semua isi laporan, termasuk diagnostik otomatis. Ia dapat menghapus field yang tidak ingin dibagikan.

**Why this priority**: Laporan memuat data perangkat. Pengguna harus sadar dan bisa mengontrol isi sebelum keluar dari perangkat.

**Independent Test**: Buka pratinjau, hapus satu field diagnostik, lalu kirim. Pastikan field yang dihapus tidak muncul di app email.

**Acceptance Scenarios**:

1. **Given** pengguna menekan pratinjau, **Then** laporan tampil lengkap sebelum email dibuka.
2. **Given** pratinjau terbuka, **When** pengguna menghapus satu field, **Then** field hilang dari laporan final.
3. **Given** log memuat token pairing atau domain diblokir, **Then** nilai itu tidak muncul di pratinjau.
4. **Given** pratinjau terbuka, **Then** peringatan tampil bahwa email dikirim dari akun pengguna sendiri.

---

### User Story 3 - Salin atau unduh laporan (Priority: P3)

Pengguna tidak punya app email terpasang, atau ingin menyimpan laporan dulu. Ia menyalin teks atau mengunduh berkas laporan.

**Why this priority**: Cadangan agar laporan tetap bisa dibuat tanpa app email. Bukan jalur utama.

**Independent Test**: Tanpa app email, tekan Salin laporan dan tempel ke catatan. Di dashboard, tekan Unduh laporan dan buka berkasnya.

**Acceptance Scenarios**:

1. **Given** pratinjau terbuka, **When** pengguna menekan Salin laporan, **Then** seluruh teks laporan ada di clipboard.
2. **Given** dashboard terbuka, **When** pengguna menekan Unduh laporan, **Then** berkas laporan tersimpan.
3. **Given** isi laporan melebihi batas app email, **When** pengguna mengirim, **Then** isi ringkas terkirim dan berkas lengkap dilampirkan atau dapat diunduh.

---

### User Story 4 - Tentang dan konsistensi bahasa Indonesia (Priority: P3)

Pengguna melihat versi app dan alamat dukungan. Teks default berbahasa Indonesia, termasuk app Android yang kini masih berbahasa Inggris. Semua teks yang tampil dapat diterjemahkan.

**Why this priority**: Kepercayaan dan konsistensi. Tidak memblokir jalur laporan.

**Independent Test**: Buka Tentang di tiap app. Periksa semua layar dan pastikan tidak ada teks Inggris hardcoded yang tersisa.

**Acceptance Scenarios**:

1. **Given** bagian Bantuan terbuka, **Then** versi app dan alamat email dukungan tampil di Tentang.
2. **Given** seluruh alur, **Then** semua teks UI tampil dalam bahasa Indonesia sebagai default.
3. **Given** app Android dibuka, **Then** teks seperti status izin dan tombol berbahasa Indonesia.

---

### User Story 5 - Pilih bahasa antarmuka (Priority: P3)

Pengguna ingin memakai app dalam bahasa lain. Ia membuka Bantuan, memilih bahasa, dan antarmuka berganti. Pilihan bertahan setelah app dibuka ulang.

**Why this priority**: Kenyamanan pengguna lintas bahasa. Bukan syarat agar laporan berfungsi.

**Independent Test**: Ganti bahasa ke Inggris di tiap app, tutup, buka lagi, dan pastikan pilihan tetap. Ulangi untuk Melayu.

**Acceptance Scenarios**:

1. **Given** bagian Bantuan terbuka, **When** pengguna memilih Inggris, **Then** seluruh teks UI berganti ke Inggris tanpa memuat ulang data.
2. **Given** pengguna memilih Melayu, **Then** seluruh teks UI berganti ke Melayu.
3. **Given** pilihan bahasa tersimpan, **When** app dibuka ulang atau bahasa sistem berbeda, **Then** bahasa yang sama dipakai.
4. **Given** belum ada pilihan bahasa dan bahasa sistem tidak didukung, **Then** app memakai bahasa Indonesia.
5. **Given** formulir laporan terisi, **When** bahasa diganti, **Then** isi formulir tidak hilang.

### Edge Cases

- App email tidak terpasang: tampilkan pesan dan tombol Salin atau Unduh.
- Clipboard ditolak sistem: tampilkan pesan galat dan isi tetap terlihat di pratinjau.
- Body laporan sangat panjang: ringkas di body dan sertakan berkas.
- Perangkat belum dipasangkan: diagnostik tetap dibuat tanpa token dan tanpa status rahasia.
- Field diagnostik kosong: lewati field, jangan tampilkan nilai palsu.
- Pengguna mengubah laporan setelah pratinjau: pratinjau dibuat ulang sebelum kirim.
- Teks dari log berisi karakter tak aman: bersihkan sebelum ditampilkan.
- Bahasa sistem tidak didukung: pakai bahasa Indonesia.
- Terjemahan satu teks hilang: tampilkan teks bahasa Indonesia.
- Teks Inggris atau Melayu lebih panjang: layout tetap terbaca, tanpa teks terpotong.
- Pilihan bahasa berubah saat formulir terisi: isi formulir dipertahankan.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Setiap app MUST menampilkan bagian Bantuan berisi Laporkan masalah, Salin laporan, Tentang, dan alamat email dukungan.
- **FR-002**: Formulir laporan MUST berisi jenis laporan (Bug, Saran fitur, Data salah, Lainnya), apa terjadi, apa diharapkan, langkah reproduksi, dan dampak (tidak bisa dipakai, mengganggu, kecil).
- **FR-003**: App MUST mewajibkan kolom apa terjadi dan apa diharapkan sebelum email dibuka.
- **FR-004**: App MUST menyusun diagnostik otomatis: versi app, platform, versi sistem operasi, model perangkat, status layanan aktif, status izin, versi aturan, status pairing tanpa token, kode galat terakhir beserta waktu, dan waktu laporan.
- **FR-005**: App MUST menampilkan pratinjau laporan sebelum membuka app email.
- **FR-006**: Pengguna MUST dapat menghapus setiap field diagnostik dari laporan.
- **FR-007**: App MUST membuka app email pengguna dengan alamat dukungan resmi, subjek `[Pagari] Laporan masalah`, dan isi laporan. App MUST NOT mengirim email sendiri.
- **FR-008**: App MUST menyediakan Salin laporan ke clipboard.
- **FR-009**: Dashboard MUST menyediakan Unduh laporan sebagai berkas teks.
- **FR-010**: Jika isi laporan melebihi batas app email, app MUST mengirim ringkasan dan menyediakan berkas laporan lengkap.
- **FR-011**: App MUST menyembunyikan atau meredaksi token pairing, frasa sandi, nama anak, nama perangkat, domain atau URL diblokir, isi pesan, daftar aplikasi terpasang, dan data lokasi. Model perangkat tetap boleh disertakan.
- **FR-012**: Pratinjau MUST menampilkan peringatan bahwa email dikirim dari akun pengguna sendiri.
- **FR-013**: Halaman Tentang MUST menampilkan versi app dan alamat email dukungan.
- **FR-014**: Bahasa Indonesia MUST menjadi bahasa default untuk pengguna baru dan saat bahasa sistem tidak didukung.
- **FR-015**: App MUST mendukung bahasa antarmuka Indonesia (id), Inggris (en), dan Melayu Malaysia (ms-MY).
- **FR-016**: Pengguna MUST dapat memilih bahasa di bagian Bantuan. Pilihan MUST tersimpan dan dipakai setelah app dibuka ulang.
- **FR-017**: App MUST mengikuti bahasa sistem hanya bila pengguna belum pernah memilih bahasa. App MUST jatuh ke bahasa Indonesia bila bahasa sistem tidak didukung. Pilihan tersimpan MUST menang atas bahasa sistem.
- **FR-018**: Setiap teks yang tampil kepada pengguna MUST tersedia di ketiga bahasa. Cakupan MUST meliputi layar utama, layar blokir, notifikasi, dialog, pesan galat, dan laporan. Teks tanpa terjemahan MUST tampil dalam bahasa Indonesia.
- **FR-019**: Laporan bug MUST memakai bahasa antarmuka aktif. Subjek email tetap `[Pagari] Laporan masalah`.
- **FR-020**: Pergantian bahasa MUST NOT menghapus isi formulir laporan.
- **FR-021**: Format tanggal, waktu, dan angka MUST mengikuti bahasa antarmuka aktif.

### Key Entities

- **Laporan**: Satu laporan pengguna. Atribut: jenis, apa terjadi, apa diharapkan, langkah reproduksi, dampak, daftar diagnostik, waktu. Tidak disimpan permanen di server.
- **Item Diagnostik**: Satu baris fakta terredaksi. Atribut: label, nilai, wajib atau opsional, boleh dihapus.
- **Kanal Laporan**: Cara laporan keluar. Nilai: email, salin, unduh.
- **Preferensi Bahasa**: Pilihan bahasa antarmuka pengguna. Atribut: kode bahasa (Indonesia, Inggris, Melayu). Tersimpan di perangkat.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pengguna menyelesaikan satu laporan dari app mana pun dalam waktu kurang dari 2 menit.
- **SC-002**: Pratinjau tampil pada 100% percobaan sebelum app email dibuka.
- **SC-003**: Laporan dengan 100 baris diagnostik tetap terkirim utuh atau tersimpan sebagai berkas.
- **SC-004**: Nol temuan token, nama anak, atau domain diblokir pada seluruh laporan uji.
- **SC-005**: 100% teks UI di ketiga app tampil dalam bahasa Indonesia sebagai default.
- **SC-006**: 100% kasus tanpa app email tetap menghasilkan laporan yang bisa disalin atau diunduh.
- **SC-007**: Pengguna dapat menghapus field diagnostik dan field itu tidak muncul di laporan final pada 100% percobaan.
- **SC-008**: 100% teks UI punya terjemahan untuk ketiga bahasa, tanpa kunci yang hilang.
- **SC-009**: Pilihan bahasa bertahan setelah app dibuka ulang pada 100% percobaan.
- **SC-010**: Tidak ada teks terpotong atau tumpang tindih pada layar utama di ketiga bahasa.

## Assumptions

- Satu alamat email dukungan resmi dipakai ketiga app. Nilainya ditetapkan maintainer sebagai konstanta konfigurasi, bukan di dokumen ini, sesuai Prinsip VII konstitusi.
- Kanal hanya email. Tidak ada server pengembang, formulir pihak ketiga, atau unggahan otomatis.
- Pengguna sudah punya app email di perangkat, atau memakai Salin/Unduh.
- Diagnostik diambil dari data lokal app yang sudah ada. Fitur tidak menambah pengumpulan data baru.
- Laporan tidak disimpan di perangkat setelah dikirim, kecuali berkas yang diunduh pengguna.
- Dashboard berjalan di desktop. Email default atau unduh berkas tersedia.
- Bahasa Indonesia menjadi bahasa default. Inggris dan Melayu Malaysia (ms-MY) opsional. Bahasa lain dapat ditambah nanti tanpa mengubah perilaku.
