# Feature Specification: Polish UI/UX Android Pagari Saja

**Feature Branch**: `034-android-ui-ux-polish`

**Created**: 2026-12-25

**Status**: Draft

**Input**: User description: "Lanjutkan skenario UI/UX Android dengan tahapan @impeccable, @impeccable-design-polish, dan aturan Speckit tanpa melewatkan tahapan."

## Clarifications

### Session 2026-12-25

- Q: Apakah warna dan logo boleh berubah? -> A: Tidak. `[LOCKED_COLOR_TOKEN]` dan `[LOCKED_LOGO_ASSET]` tetap.
- Q: Apakah dashboard Tauri termasuk? -> A: Tidak. Cakupan hanya agen Android.
- Q: Bagaimana bila perangkat fisik atau tablet tidak tersedia? -> A: Perbaikan boleh merge dengan bukti emulator dan CI. Uji perangkat dicatat PARTIAL atau BLOCKED, bukan PASS.
- Q: Apakah stamp Pagari Guard boleh ditulis manual? -> A: Tidak. Hanya command gate yang sah yang boleh membuat stamp.
- Q: Apakah mode web `@impeccable-design-polish` dipakai harfiah? -> A: Tidak. Mode dipakai sebagai lensa review native Android pada artefak yang dapat dijalankan.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - State penting bertahan saat rotasi dan waktu berjalan (Priority: P1)

Anak atau orang tua memutar perangkat ketika mengisi pairing, memilih diagnostik laporan, atau melihat layar blokir fokus. Isian, pilihan, dan hitung mundur tetap benar. Layar blokir menutup tepat waktu.

**Why this priority**: Kehilangan isian atau hitung mundur yang beku membuat pengguna mengulang pekerjaan dan salah memahami sisa waktu.

**Independent Test**: Putar `MainActivity` dengan koneksi LAN terbuka dan isian terisi. Putar `ReportActivity` setelah satu diagnostik dilepas. Biarkan `BlockActivity` terbuka melewati pergantian detik. Periksa semua state dan waktu.

**Acceptance Scenarios**:

1. **Given** isian pairing dan koneksi LAN sedang terbuka, **When** perangkat diputar, **Then** host, port, kode, nama perangkat, dan status LAN tetap.
2. **Given** diagnostik telah dilepas di `ReportActivity`, **When** perangkat diputar, **Then** diagnostik itu tetap tidak tercentang dan pratinjau lama dibatalkan.
3. **Given** sesi fokus aktif dan layar blokir tampil, **When** satu detik berlalu, **Then** teks sisa waktu berubah tanpa menunggu layar dibuka ulang.
4. **Given** sesi fokus berakhir saat layar blokir tampil, **When** waktu habis, **Then** layar menutup paling lambat dua detik.

---

### User Story 2 - Pesan sistem dan privasi mengikuti bahasa pilihan (Priority: P1)

Pengguna memilih Indonesia, Inggris, atau Melayu Malaysia. Notifikasi pemantauan, pesan blokir situs, pesan dukungan Device Owner, tombol dialog, diagnostik, dan kebijakan privasi memakai bahasa pilihan itu. Nama lama "Parental Guard" tidak muncul lagi.

**Why this priority**: Pesan keamanan dan privasi yang tidak dipahami pengguna melemahkan persetujuan dan transparansi.

**Independent Test**: Ganti bahasa aplikasi ke tiga bahasa. Buka dialog privasi, dialog pembatalan, notifikasi sinkronisasi, pesan blokir situs, dan diagnostik laporan. Periksa bahasa, istilah, dan paritas string.

**Acceptance Scenarios**:

1. **Given** bahasa aplikasi Inggris atau Melayu Malaysia, **When** notifikasi pemantauan tampil, **Then** teksnya memakai bahasa itu dan istilah baku proyek.
2. **Given** situs diblokir, **When** umpan balik muncul, **Then** pesan memakai nama "Pagari Saja" dalam bahasa pilihan, bukan "Parental Guard".
3. **Given** dialog konfirmasi membutuhkan tombol batal, **When** dialog tampil, **Then** label batal mengikuti bahasa pilihan.
4. **Given** dialog privasi dibuka, **When** bahasa aplikasi berganti, **Then** dokumen yang tampil memakai bahasa itu dan tetap dapat digulir.
5. **Given** laporan menampilkan diagnostik, **When** bahasa aplikasi berganti, **Then** nilai status layanan dan izin terbaca dalam bahasa pilihan.

---

### User Story 3 - Alur pemindaian QR, pairing, izin, dan laporan jelas serta aksesibel (Priority: P2)

Pengguna memakai TalkBack dan teks besar. Status tidak disampaikan lewat warna atau glyph saja. Urutan izin masuk akal. Validasi menandai kolom yang salah. Penolakan kamera menyediakan pemulihan.

**Why this priority**: Halangan kecil pada alur pairing atau izin menghambat fitur inti bagi pengguna dengan kebutuhan aksesibilitas.

**Independent Test**: Jalankan uji instrumentasi dengan TalkBack atau pemeriksaan properti aksesibilitas. Periksa status utama, QR ditolak, validasi pairing, dan urutan kapabilitas izin.

**Acceptance Scenarios**:

1. **Given** TalkBack aktif di layar utama, **When** status pairing berubah, **Then** pembaca layar membaca teks status tanpa simbol dekoratif.
2. **Given** izin kamera ditolak atau kamera gagal, **When** pesan tampil, **Then** pesan diumumkan dan pengguna dapat mencoba lagi atau mengisi manual.
3. **Given** formulir pairing memiliki kolom kosong atau tidak valid, **When** tombol Pasangkan ditekan, **Then** kolom terkait ditandai dan status menjelaskan masalah tanpa Toast satuan.
4. **Given** layar izin dibuka, **When** semua status dirender, **Then** layar menampilkan satu judul, satu aksi utama, dan satu tombol Selesai. Tombol Lewati hanya tampil pada kunjungan pertama.
5. **Given** layar izin merender semua kapabilitas, **When** pengguna menggulir daftar, **Then** urutan menampilkan belum aktif, aktif, lalu tidak didukung.

---

### User Story 4 - Tata letak, gerak, dan tablet tetap rapi (Priority: P2)

Pengguna memakai ponsel atau tablet, mode terang atau gelap, font besar, dan pengaturan kurangi animasi. Kontrol tidak terpotong. Toolbar dan bottom sheet tidak melebar tanpa batas. Animasi dekoratif tidak berulang tanpa henti.

**Why this priority**: Tata letak yang rusak dan gerak dekoratif berulang mengganggu keterbacaan dan kenyamanan.

**Independent Test**: Jalankan emulator pada mode terang, gelap, font 1,3 atau lebih besar, dan kurangi animasi. Periksa toolbar, bottom sheet, bilah navigasi, halaman laporan, dan transisi.

**Acceptance Scenarios**:

1. **Given** mode terang, **When** aplikasi tampil pada Android yang mendukung ikon bilah navigasi gelap, **Then** ikon bilah navigasi kontras dengan latar halaman.
2. **Given** mode gelap, **When** aplikasi tampil, **Then** ikon bilah navigasi memakai tampilan terang dan tidak menghilang.
3. **Given** layar lebar, **When** toolbar atau bottom sheet tampil, **Then** lebarnya dibatasi 640 dp dan berada di tengah.
4. **Given** konten dengan font besar, **When** baris atau toolbar dirender, **Then** judul tidak menutupi kontrol dan aksi tetap dapat dijangkau.
5. **Given** pengaturan kurangi animasi aktif, **When** layar dibuka atau status berubah, **Then** tidak ada animasi berulang dan konten langsung tampil.
6. **Given** animasi aktif, **When** layar utama dibuka, **Then** logo tidak berdenyut tanpa henti.

### Edge Cases

- Rotasi terjadi saat proses pairing berjalan atau setelah pratinjau laporan tampil.
- Sesi fokus berakhir tepat pada pergantian detik atau saat perangkat diputar.
- Bahasa Melayu dipilih, tetapi string sistem tertentu tidak tersedia.
- Izin kamera ditolak permanen; pengguna harus tetap dapat mengisi manual.
- Bottom sheet dibuka saat bilah navigasi atau keyboard terlihat.
- Pengguna memilih kurangi animasi dan font sangat besar.
- Aplikasi email tidak tersedia saat mengirim laporan; laporan tetap dapat disalin.
- Perangkat API 26/28 tidak tersedia untuk uji; hasil dicatat PARTIAL.
- Perangkat fisik vivo, Tecno, atau tablet tidak terhubung; hasil dicatat BLOCKED.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: `BlockActivity` MUST memperbarui sisa waktu fokus paling lambat setiap detik selama sesi aktif.
- **FR-002**: `BlockActivity` MUST menutup paling lambat dua detik setelah sesi berakhir, tetap seperti perilaku 030.
- **FR-003**: `MainActivity` MUST mempertahankan isian pairing dan status LAN terbuka melewati rotasi.
- **FR-004**: `ReportActivity` MUST mempertahankan diagnostik yang dilepas melewati rotasi dan membatalkan pratinjau basi.
- **FR-005**: Semua pesan sistem yang terlihat pengguna MUST mengikuti bahasa aplikasi yang dipilih pada tiga locale yang didukung.
- **FR-006**: Tidak boleh ada teks pengguna yang memakai nama lama "Parental Guard" atau teks Inggris tetap pada locale Indonesia atau Melayu.
- **FR-007**: Tombol batal dialog MUST memakai string aplikasi yang terlokalisasi.
- **FR-008**: Nilai diagnostik layanan dan izin MUST ditampilkan dalam bahasa pilihan tanpa kunci Inggris mentah.
- **FR-009**: Dialog privasi MUST menampilkan dokumen sesuai bahasa pilihan dan tetap dapat digulir.
- **FR-010**: Status pairing MUST dapat dibaca TalkBack tanpa simbol dekoratif sebagai bagian ucapan.
- **FR-011**: Pesan izin kamera, kegagalan kamera, dan QR rusak MUST diumumkan melalui live region.
- **FR-012**: Penolakan atau kegagalan kamera MUST menyediakan aksi coba lagi dan aksi isi manual.
- **FR-013**: Validasi pairing MUST menandai kolom terkait dan menampilkan status yang dapat dibaca, tanpa pesan Toast sebagai satu-satunya umpan balik.
- **FR-014**: Urutan kapabilitas izin MUST menempatkan belum aktif lebih dulu, aktif setelahnya, dan tidak didukung paling bawah.
- **FR-015**: Layar izin MUST memiliki satu judul dan satu aksi utama. Tombol Selesai MUST tersedia; tombol Lewati MUST hanya tampil pada kunjungan pertama.
- **FR-016**: Toolbar dan bottom sheet MUST dibatasi 640 dp serta dipusatkan pada layar lebar.
- **FR-017**: Bottom sheet MUST menghormati inset sistem dan keyboard sehingga opsi terakhir dapat dijangkau.
- **FR-018**: Ikon bilah navigasi MUST kontras pada mode terang dan gelap sesuai dukungan API.
- **FR-019**: Animasi dekoratif logo tanpa henti MUST dihapus; kurangi animasi MUST menonaktifkan animasi masuk dan transisi.
- **FR-020**: Semua layar sekunder MUST memakai transisi yang konsisten saat dibuka dan ditutup.
- **FR-021**: Paritas string tiga locale dan pemeriksaan string yatim MUST lulus.
- **FR-022**: Perilaku blokir total 031, keamanan inti Rust, protokol, dan data pengguna MUST tidak berubah.

### Key Entities

- **State pairing sementara**: Isian host, port, kode, nama perangkat, dan status LAN terbuka. Tidak dikirim sampai pengguna menekan Pasangkan.
- **Pilihan diagnostik laporan**: Kumpulan kunci diagnostik yang dilepas pengguna. Berlaku untuk satu formulir laporan.
- **Sesi fokus**: Sumber kebenaran sisa waktu dari inti Rust; layar hanya menampilkannya.
- **Preferensi tampilan**: Mode terang atau gelap, bahasa aplikasi, skala font sistem, dan pengaturan kurangi animasi.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% skenario rotasi pairing dan laporan lulus uji instrumentasi tanpa kehilangan isian atau pilihan.
- **SC-002**: Teks sisa waktu fokus berubah dalam dua detik pengamatan tanpa membuka ulang layar; penutupan tetap 100% dalam dua detik.
- **SC-003**: 100% string UI yang diperiksa tersedia di id, en, dan ms-MY; pemeriksaan paritas keluar dengan kode 0.
- **SC-004**: Tidak ada kemunculan "Parental Guard" pada kode UI atau resource pengguna setelah perubahan.
- **SC-005**: Uji aksesibilitas status, QR, dan izin lulus di emulator; TalkBack manual dicatat terpisah.
- **SC-006**: Uji JVM dan build debug lulus; CI lulus sebelum merge.
- **SC-007**: Semua cakupan layar memiliki bukti sebelum-sesudah di emulator; perangkat fisik dan tablet berstatus jelas.

## Assumptions

- Warna dan logo terkunci. Perubahan hanya pada tata letak, state, teks, aksesibilitas, dan gerak.
- Dashboard Tauri berada di luar cakupan.
- Satu fitur Speckit `034-android-ui-ux-polish` menghasilkan empat PR bertahap.
- Inti Rust, protokol sinkronisasi, dan format data tidak berubah.
- Bukti emulator API 37 tidak membuktikan perilaku API 26 atau 28.
- Perangkat vivo, Tecno, dan tablet diuji saat tersedia; ketiadaannya tidak mengubah status BLOCKED menjadi PASS.
