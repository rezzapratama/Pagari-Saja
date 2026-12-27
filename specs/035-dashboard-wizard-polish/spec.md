# Feature Specification: Rapikan Tampilan Dashboard dan Wizard

**Feature Branch**: `035-dashboard-wizard-polish` (belum dibuat; branch dibuat saat implementasi)

**Created**: 2026-12-28

**Status**: Draft

**Input**: User description: "Perapian tampilan dashboard dan wizard desktop, dengan garis tepi (border) sebagai bagian pertama. Garis tepi kolom isian, dropdown, dan tombol belum seragam, dan kolom isi belum sejajar dengan kolom checklist. Pengguna ingin hasilnya rapi di tema terang dan gelap."

## Clarifications

### Session 2026-12-28

- Q: Apakah cakupan ini hanya dashboard dan wizard desktop? -> A: Ya. Agen Android tidak termasuk dan tetap di spec 034.
- Q: Apakah perilaku dan alur berubah? -> A: Tidak. Hanya tampilan yang dirapikan.
- Q: Apakah ikon dan aset (22 berkas ikon, ikon aplikasi, simbol Pagari) termasuk cakupan spec ini? -> A: Tidak. Dipisah ke spec lain agar perbaikan border selesai lebih dulu.
- Q: Apakah tepi kelompok checklist disamakan dengan tepi kolom isian? -> A: Ya, disamakan. Dikonfirmasi Rezza langsung di thread, 2026-12-27 18:10 UTC.
- Q: Apakah seluruh perubahan `main.ts` yang sudah ada (224 baris UI: wizard, dialog pengaturan, chip status, teks tampilan) dipertahankan di spec ini? -> A: Ya, semua dipertahankan dan diperiksa manual lewat daftar pemeriksaan visual (T031). Tidak ada yang dipisah. Dikonfirmasi Rezza langsung di thread, 2026-12-27 18:10 UTC.
- Q: Apakah pengecualian konstitusi untuk 36 perubahan yang sudah ada berlaku? -> A: Ya, sekali untuk fitur ini, dicatat di deskripsi PR. Kode dikerjakan setelah analisis bersih. Diberikan Rezza lewat kartu keputusan, 2026-12-27 18:09 UTC.
- Q: Apakah layar kunci frasa sandi ikut dirapikan? -> A: Ya. Gambar logo di bagian atas layar kunci juga diperbesar agar lebih jelas. Ini ukuran tampilan, bukan penggantian berkas ikon.
- Q: Apakah halaman pratinjau khusus pengembangan di localhost:1420 masuk rencana? -> A: Ya. Halaman menampilkan dashboard dan wizard dengan data contoh, hanya aktif saat pengembangan, dan tidak ikut build rilis. Layar kunci asli tidak berubah.

### Session 2026-12-28 (perluasan cakupan dari audit)

- Q: Apakah checkbox dan radio diperbesar atau area kliknya diperluas? -> A: Ya. Target sentuh minimal 24 px. Dikonfirmasi Rezza lewat thread, 2026-12-27 18:54 UTC.
- Q: Apakah kotak "SOS" yang sendirian di baris kedua pada lebar 960 px dirapikan? -> A: Ya. Dikonfirmasi Rezza lewat thread, 2026-12-27 18:54 UTC.
- Q: Apakah ruang kosong di bawah judul "Perangkat & koneksi" dirapikan? -> A: Ya. Dikonfirmasi Rezza lewat thread, 2026-12-27 18:54 UTC.
- Q: Apakah panel ilustrasi di tema gelap digelapkan tanpa mengubah gambarnya? -> A: Ya. Gambar aset tidak diganti. Dikonfirmasi Rezza lewat thread, 2026-12-27 18:54 UTC.
- Q: Apakah kontras teks tombol "Kembali" di tema gelap dinaikkan? -> A: Ya. Rasio sekarang 4,16:1, minimal 4,5:1 untuk teks normal. Dikonfirmasi Rezza lewat thread, 2026-12-27 18:54 UTC.
- Q: Apakah grup yang tertutup saat navigasi, "tidak tersedia" tanpa penjelasan, jam tanpa keterangan, dan pesan galat yang ramah masuk spec ini? -> A: Tidak. Masuk spec baru sesudah 035. Di 035 hanya dicatat sebagai di luar cakupan.
- Q: Apakah daftar fitur dengan tombol Matikan/Nyalakan dirapikan (satu baris per fitur, tombol rata kanan, jarak antarbaris jelas, lebar dibatasi)? -> A: Ya, lewat CSS saja untuk semua daftar yang memakai pola teks lalu tombol. Dikonfirmasi Rezza lewat thread, 2026-12-27 18:56 UTC.
- Q: Apakah status "aktif" dipisah dari nama fitur? -> A: Diusulkan, belum diputuskan. Perlu perubahan markup di `refreshCapabilities` (`main.ts`), jadi dilaporkan dulu. Tidak dikerjakan di tahap ini.
- Q: Apakah pesan galat pratinjau (data contoh) dilengkapi? -> A: Ya. Hanya `src/dev/mock-invoke.ts`. Aplikasi sungguhan tidak berubah.

## Inventaris Komponen Awal

Spec ini dimulai dari 36 perubahan yang sudah ada di folder kerja. Komponen yang sudah baik dipertahankan. Hanya bagian yang belum baik yang diperbaiki.

| Komponen | Keputusan | Alasan |
|----------|-----------|--------|
| Token warna tepi terang dan gelap (`--color-border`, #7B8FA6 dan #8A8A8A) | Dipertahankan | Sudah sesuai rencana dan bisa dipakai ulang sebagai dasar tepi kontrol |
| Token radius (`--radius-md` 12 px) | Dipertahankan | Sudah sesuai `DESIGN.md` dan sudah dipakai kelompok checklist |
| Kelompok checklist (`.group`) | Dipertahankan | Radius sudah 12 px. Tepi disamakan dengan tepi kolom isian (jawaban Q1) |
| Tepi input, select, dan button | **Diperbaiki** | Ada dua aturan yang bertentangan. Aturan awal memberi tepi transparan, dan aturan berikutnya memberi warna teks. Keduanya disatukan ke satu token |
| Logo `.brand-mark` 40 px | **Diperbaiki (dibatasi)** | Aturan ini dipakai juga oleh header dan sidebar. Ukuran baru hanya berlaku di layar kunci |
| Layar kunci (`#lock-screen`, `.lock-card`) | Dipertahankan | Mekanisme kunci tidak berubah. Kontrol mengikuti tepi yang seragam |
| Wizard Device Owner (4 langkah) | Dipertahankan | Logika langkah sudah diuji di `wizard.test.ts`, dan sambungannya ke `main.ts` sudah ada |
| Hero dashboard (`hero-art`, 132 px) | Dipertahankan | Bukan target perubahan ini |
| Lokalisasi (`dom-i18n.ts`, `i18n.ts`, uji) | Dipertahankan | Di luar cakupan visual |
| Kesehatan izin (`permission-health.ts`) | Dipertahankan | Di luar cakupan visual |
| Ikon dan aset (22 berkas, `pagari-symbol.svg`) | **Dipisah** | Dibahas di spec lain, sesuai keputusan Rezza |
| `DESIGN.md` | Dipertahankan | FR-007 mewajibkan pembaruan dokumen desain |
| Perubahan `main.ts` (224 baris) | **Pertanyaan Q2** | Belum diuji. FR-006 melarang perubahan perilaku |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Kontrol isian dan tombol mudah dikenali (Priority: P1)

Orang tua membuka dashboard atau wizard dan mengisi kolom teks, memilih dropdown, lalu menekan tombol. Semua kontrol itu tampak sebagai satu keluarga: garis tepi berwarna sama, tebal sama, dan tinggi sama. Dengan begitu, orang tua langsung tahu mana yang bisa diisi dan mana yang bisa ditekan.

**Why this priority**: Kontrol yang sulit dikenali membuat pengguna ragu, salah isi, atau melewatkan langkah penting.

**Independent Test**: Buka dashboard dan wizard di tema terang, lalu di tema gelap. Bandingkan garis tepi kolom teks, dropdown, dan tombol di layar yang sama. Semua harus tampak seragam.

**Acceptance Scenarios**:

1. **Given** dashboard terbuka di tema terang, **When** pengguna melihat kolom teks dan dropdown berdampingan, **Then** garis tepi keduanya memiliki warna, tebal, dan tinggi yang sama.
2. **Given** wizard terbuka di tema gelap, **When** pengguna melihat tombol dan kolom isian dalam satu langkah, **Then** garis tepi tombol tidak berbeda dengan kolom isian.
3. **Given** kolom sedang difokus lewat keyboard, **When** pengguna berpindah antar kontrol, **Then** fokus tetap terlihat jelas dan berbeda dari keadaan biasa.

---

### User Story 2 - Kolom isi sejajar dengan checklist (Priority: P2)

Saat pengguna membaca daftar checklist dan kolom isi di sampingnya, kedua blok memakai sudut dan tepi yang sama. Tidak ada blok yang tampak lebih bulat atau lebih tegas dari blok lain.

**Why this priority**: Ketidaksejajaran membuat layar terasa tidak rapi, tetapi tidak menghalangi pekerjaan.

**Independent Test**: Buka layar yang memuat checklist dan kolom isi. Periksa sudut dan tepi kedua blok, lalu bandingkan dengan panduan desain.

**Acceptance Scenarios**:

1. **Given** layar dengan checklist dan kolom isi, **When** dilihat berdampingan, **Then** sudut dan tepi kedua blok seragam dan sesuai panduan desain.

---

### User Story 3 - Konsistensi tema terang dan gelap (Priority: P3)

Pengguna yang berganti tema tetap mendapat garis tepi yang jelas dan konsisten, tanpa ada kontrol yang hilang batasnya di salah satu tema.

**Why this priority**: Penting untuk kualitas, tetapi bisa diverifikasi setelah dua cerita di atas selesai.

**Independent Test**: Ganti tema dan bandingkan layar yang sama. Setiap kontrol tetap punya batas yang terlihat.

**Acceptance Scenarios**:

1. **Given** tema gelap aktif, **When** pengguna melihat kontrol yang tidak difokus, **Then** batas kontrol tetap terlihat dengan jelas.

---

### User Story 4 - Layar kunci mudah dibaca (Priority: P2)

Orang tua membuka aplikasi dan langsung melihat layar kunci frasa sandi. Logo di bagian atas tampak lebih besar dan jelas, sehingga layar pertama ini terasa rapi dan mudah dikenali.

**Why this priority**: Layar kunci adalah tampilan pertama yang dilihat setiap kali aplikasi dibuka.

**Independent Test**: Buka layar kunci di tema terang dan gelap. Bandingkan ukuran logo dengan tampilan sebelum perubahan.

**Acceptance Scenarios**:

1. **Given** aplikasi dibuka dan layar kunci tampil, **When** pengguna melihat bagian atas layar, **Then** logo tampil lebih besar dan jelas dibanding sebelumnya.
2. **Given** layar kunci tampil, **When** kolom frasa sandi dan tombolnya dilihat, **Then** garis tepinya mengikuti aturan yang sama dengan dashboard dan wizard.

---

### User Story 5 - Pengembang melihat perubahan di pratinjau (Priority: P2)

Pengembang membuka halaman pratinjau lokal saat sesi pengembangan. Dashboard dan wizard tampil dengan data contoh, sehingga setiap perubahan bisa dilihat dan diperbaiki bersama tanpa frasa sandi.

**Why this priority**: Tanpa pratinjau, perbaikan visual hanya bisa dilihat lewat aplikasi penuh yang terkunci.

**Independent Test**: Jalankan server pengembangan, buka halaman pratinjau, dan pastikan dashboard serta wizard tampil dengan data contoh. Lalu jalankan build rilis dan pastikan halaman itu tidak ada di hasil build.

**Acceptance Scenarios**:

1. **Given** sesi pengembangan lokal berjalan, **When** pengembang membuka halaman pratinjau, **Then** dashboard dan wizard tampil dengan data contoh.
2. **Given** build rilis dibuat, **When** hasilnya diperiksa, **Then** halaman pratinjau dan data contohnya tidak ikut.

---

### Edge Cases

- Kontrol dalam keadaan nonaktif harus tetap terbedakan dari kontrol aktif, meski garis tepinya seragam.
- Pesan galat pada kolom isian harus tetap terlihat tanpa menutupi garis tepi.
- Jendela yang diperkecil harus tetap menjaga sejajarnya kolom isi dan checklist.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Semua kolom teks dan dropdown di dashboard dan wizard MUST memakai garis tepi yang sama dalam warna, tebal, dan tinggi.
- **FR-002**: Tombol MUST memakai garis tepi yang sejalan dengan kolom isian, dan tidak boleh berbeda karena aturan khusus.
- **FR-003**: Garis tepi kontrol MUST cukup terlihat di tema terang dan gelap.
- **FR-004**: Kolom isi dan kelompok checklist MUST memakai sudut dan tepi yang sama, sesuai panduan desain di `DESIGN.md`.
- **FR-005**: Keadaan fokus, nonaktif, dan galat MUST tetap terbedakan setelah perapian.
- **FR-006**: Perubahan MUST tidak mengubah perilaku, data, atau alur dashboard dan wizard.
- **FR-007**: Bila warna atau token berubah, `DESIGN.md` MUST diperbarui dalam PR yang sama.
- **FR-008**: Cakupan MUST terbatas pada dashboard, wizard desktop, dan layar kunci frasa sandi. Agen Android tidak termasuk.
- **FR-009**: Logo di bagian atas layar kunci MUST tampil lebih besar dari ukuran sekarang. Aturan ukuran ini hanya berlaku di layar kunci, tidak di header atau sidebar. Berkas ikon dan asetnya tidak diganti.
- **FR-010**: Layar kunci frasa sandi asli MUST tetap memakai mekanisme kunci yang sama. Perubahan hanya tampilan.
- **FR-011**: Halaman pratinjau khusus pengembangan MUST tersedia di localhost saat pengembangan, berisi dashboard dan wizard dengan data contoh, dan MUST tidak ikut dalam build rilis.
- **FR-012**: Ikon dan aset (22 berkas) berada di luar cakupan spec ini dan MUST dibahas dalam spec terpisah.
- **FR-013**: Checkbox dan radio MUST memiliki target sentuh minimal 24 px, baik lewat ukuran kontrol maupun perluasan area klik label. Perubahan ini tidak mengubah perilaku.
- **FR-014**: Kotak "SOS" di baris kedua tampilan ringkasan pada lebar 960 px MUST tidak tampil sendirian. Susunan kotak ringkasan disesuaikan tanpa mengubah isinya.
- **FR-015**: Ruang kosong di bawah judul "Perangkat & koneksi" MUST dikurangi sehingga isi grup langsung mengikuti judul.
- **FR-016**: Panel ilustrasi di tema gelap MUST digelapkan atau dibuat transparan. Berkas gambar aset MUST tidak diganti. Perubahan ini memakai token dan MUST diperbarui di `DESIGN.md`.
- **FR-017**: Teks tombol "Kembali" di tema gelap MUST memiliki kontras minimal 4,5:1 terhadap latar, dan MUST diperbarui di `DESIGN.md` bila memakai token.
- **FR-019**: Daftar yang berisi teks status lalu tombol (misalnya daftar fitur Matikan/Nyalakan) MUST tampil satu baris per item, tombol rata kanan dalam satu kolom, jarak antarbaris jelas, dan lebar daftar dibatasi. Pola yang sama MUST dipakai di semua daftar serupa. Fungsi tombol tidak berubah.
- **FR-018**: Pesan galat di pratinjau pengembangan MUST tidak tampil sebagai teks teknis karena data contoh yang kurang. Ini hanya berlaku untuk berkas mock pratinjau.

### Key Entities

Tidak ada. Perubahan ini hanya menyentuh tampilan.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pada tinjauan visual, semua kolom teks, dropdown, dan tombol di dashboard dan wizard tampak memakai garis tepi yang seragam di tema terang dan gelap.
- **SC-002**: Tidak ada tepi kolom isi yang tidak sejajar dengan checklist pada ukuran jendela yang didukung.
- **SC-003**: Garis tepi kontrol memenuhi ambang kontras yang disepakati pada kedua tema (lihat Assumptions).
- **SC-004**: Seluruh pengujian otomatis yang sudah ada untuk dashboard dan wizard tetap lulus tanpa perubahan perilaku.
- **SC-005**: Pada tinjauan visual, logo di layar kunci tampil lebih besar dibanding sebelum perubahan. Ukuran target final ditetapkan di tahap plan.
- **SC-006**: Pemeriksaan build rilis menunjukkan halaman pratinjau pengembangan tidak ikut terbawa.
- **SC-007**: Target sentuh checkbox dan radio minimal 24 px pada pengukuran render.
- **SC-008**: Tidak ada kotak ringkasan yang tampil sendirian di baris kedua pada lebar 960 px, dan tidak ada ruang kosong berlebih di bawah judul "Perangkat & koneksi".
- **SC-009**: Kontras teks tombol "Kembali" di tema gelap minimal 4,5:1 pada pengukuran render.
- **SC-011**: Pada render 1280 dan 960 px, tombol di daftar fitur sejajar di kolom kanan dan tidak menempel pada teks.
- **SC-010**: Pratinjau pengembangan memuat bagian Permintaan, Aturan, Aktivitas, dan Pengaturan tanpa baris galat yang terlihat.

## Di Luar Cakupan 035 (dicatat untuk spec berikutnya)

- Grup yang tertutup saat navigasi sidebar hanya menampilkan judul.
- Teks "tidak tersedia" pada kartu status tanpa penjelasan.
- Stempel waktu di judul grup tanpa keterangan.
- Pesan galat teknis berbahasa Inggris ditampilkan apa adanya di aplikasi sungguhan (`main.ts`, `fail()`). Diusulkan pesan yang ramah. Perubahan ini mengubah teks, jadi masuk spec baru.
- Kartu status (5) dan kapsul langkah wizard (9) dibiarkan.
- Textarea multi-baris tetap lebih tinggi karena isinya teks panjang.

## Assumptions

- Acuan awal kontras garis tepi kontrol adalah 3:1 terhadap latar, sesuai pedoman kontras untuk elemen non-teks. Angka ini dapat direvisi di tahap plan.
- Sudut 12 px dari `DESIGN.md` menjadi acuan untuk kolom isi dan checklist.
- Penentuan warna dan token dilakukan di tahap plan dengan skill impeccable, sesuai `AGENTS.md`.
- Ukuran, posisi, dan urutan elemen tidak berubah kecuali yang diperlukan untuk sejajar.
- Tepi kelompok checklist (`.group`) disamakan dengan tepi kolom isian (dikonfirmasi Rezza).
- 224 baris perubahan di `main.ts` yang sudah ada adalah perubahan tampilan dan struktur UI: wizard, dialog pengaturan dan tab keyboard, chip status perangkat, dan teks tampilan. Tidak ada logika kunci, enkripsi, atau izin yang berubah. Semua dipertahankan di spec ini dan diperiksa manual lewat T031 (dikonfirmasi Rezza). Perubahan teks dan interaksi tetap perlu ditinjau Rezza saat PR.
- Pengecekan FR-006 dan FR-010 dilakukan terhadap cadangan 36 perubahan (T002), bukan terhadap HEAD, karena `main.ts` sudah berubah sebelum spec ini.

