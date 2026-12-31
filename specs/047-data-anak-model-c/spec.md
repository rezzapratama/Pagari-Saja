# Feature Specification: Data Anak Tersimpan di HP Anak, Dibaca di HP Orang Tua

**Feature Branch**: `claude/spec-047-data-anak-model-c`
**Created**: 2026-12-29
**Status**: Clarify selesai (pertanyaan kunci Tailscale dijawab Rezza 2026-12-31 04:02 UTC). Menunggu commit dan push. Plan belum dibuat.
**Nomor**: 046 sudah dicadangkan untuk spec kegagalan kamera, jadi spec ini memakai 047.
**Input**: Keputusan Rezza (2026-12-29): model C. HP anak menyimpan data. Aplikasi orang tua menyimpan salinan data yang sudah diambil. Data tidak bisa dibuka di HP anak, hanya di perangkat orang tua. Fokus Android dulu. Desktop opsional untuk orang tua.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Satu aplikasi, pilih peran (Priority: P1)

Pengguna membuka aplikasi Android pertama kali dan memilih **Orang tua** atau **Anak**. Pilihan ini wajib, tanpa peran default. Satu aplikasi dipakai untuk kedua peran.

**Acceptance Scenarios**:
1. **Given** aplikasi baru dipasang, **When** dibuka, **Then** pengguna wajib memilih peran sebelum layar lain muncul.
2. **Given** perangkat sudah berperan **Anak**, **When** mencoba mengubah peran sendiri, **Then** perubahan ditolak.

### User Story 2 - HP anak menyimpan data terenkripsi untuk orang tua (Priority: P1)

HP anak mencatat data yang diawasi dan mengenkripsinya dengan kunci publik perangkat orang tua. HP anak tidak pernah memegang kunci pembukanya.

**Acceptance Scenarios**:
1. **Given** HP anak menyimpan catatan, **When** isi penyimpanannya diperiksa, **Then** tidak ada teks catatan yang terbaca.
2. **Given** HP orang tua mengambil data, **When** dekripsi, **Then** catatan terbaca hanya di HP orang tua.

### User Story 3 - Orang tua mengambil data saat membuka aplikasi (Priority: P2)

Saat aplikasi orang tua dibuka dan HP anak terjangkau (LAN lalu Tailscale), aplikasi mengambil data baru dan menyimpan salinannya sendiri.

**Acceptance Scenarios**:
1. **Given** HP anak terjangkau, **When** orang tua membuka aplikasi, **Then** data baru diambil dan disimpan sebagai salinan.
2. **Given** pengambilan terputus di tengah, **When** koneksi kembali, **Then** data tidak rusak dan tidak ada catatan ganda.

### User Story 4 - Perintah orang tua sampai ke HP anak (Priority: P2)

Perintah seperti blokir atau ubah izin dikirim dari aplikasi orang tua. Bila HP anak tidak terjangkau, perintah antre di HP orang tua dan terkirim saat tersambung.

**Acceptance Scenarios**:
1. **Given** HP anak terjangkau, **When** orang tua mengirim blokir, **Then** HP anak menerapkannya dan mengirim status ulang.
2. **Given** HP anak tidak terjangkau, **When** perintah dikirim, **Then** perintah tampil sebagai menunggu di HP orang tua, bukan berhasil.
3. **Given** perintah menunggu, **When** perintah itu sudah usang (misalnya "blokir" lalu "buka" sebelum tersambung), **Then** HP anak hanya menerima keadaan terakhir yang diinginkan, dan perintah perantara dibuang.
4. **Given** dua orang tua mengirim perintah berlawanan pada waktu hampir bersamaan, **Then** urutan ditentukan oleh nomor versi kebijakan (sejalan dengan spec 016) dan perintah yang kalah ditandai di audit.

### User Story 5 - Penegakan tetap jalan di HP anak (Priority: P1)

Aturan dan batas waktu (penegakan) terbaca di HP anak agar tetap berlaku saat offline. Riwayat dan data pemantauan tetap terenkripsi untuk orang tua.

**Acceptance Scenarios**:
1. **Given** HP anak offline, **When** batas waktu habis, **Then** penegakan tetap berjalan dari aturan terakhir.
2. **Given** riwayat dicatat, **When** isi penyimpanan diperiksa, **Then** riwayat tidak terbaca.

### Edge Cases

- Dua orang tua: masing-masing punya kunci publik sendiri. Catatan dienkripsi untuk setiap perangkat orang tua yang berhak.
- Orang tua ditambahkan belakangan: hanya catatan baru yang dienkripsi untuknya. Catatan lama tidak dibuka ulang.
- HP orang tua hilang: kunci perangkat itu dicabut dan tidak dipakai untuk catatan baru. Catatan lama yang sudah dienkripsi untuknya tetap ada di HP anak.
- **Data lama (kunci dari kunci penyimpanan lokal)**: penyimpanan sekarang (lihat catatan plan) menurunkan kunci dari kunci penyimpanan lokal yang juga dipegang HP anak, sehingga HP anak bisa membuka datanya sendiri. Data lama itu dimigrasikan atau dihapus; lihat FR-011.

## Requirements *(mandatory)*

- **FR-001**: Aplikasi Android MUST memakai satu APK untuk peran Orang tua dan Anak. Pilihan peran wajib, tanpa default.
- **FR-002**: Setiap catatan yang disimpan HP anak MUST terenkripsi dengan kunci publik setiap perangkat orang tua yang berhak. HP anak MUST NOT menyimpan kunci pembuka (privat) milik perangkat orang tua. Ini diuji dengan memeriksa isi penyimpanan HP anak.
- **FR-003**: Pembukaan catatan orang tua dari isi penyimpanan HP anak (termasuk berkas kunci yang ada di perangkat) MUST gagal untuk setiap catatan. Kontrol positif dengan kunci pembuka yang sah MUST berhasil.
- **FR-004**: Aplikasi orang tua MUST menyimpan salinan data yang sudah diambil dan MUST menghapus plaintext sementara setelah disimpan.
- **FR-005**: Status yang gagal disimpan MUST dicoba ulang. Tidak ada status yang hilang diam-diam.
- **FR-006**: Penegakan (aturan, batas waktu) MUST tetap berjalan di HP anak saat offline. Data penegakan dipisah dari riwayat sesuai klarifikasi 1.
- **FR-007**: Perintah orang tua MUST antre di HP orang tua sampai HP anak tersambung. Perintah usang dan berlawanan ditangani sesuai User Story 4.
- **FR-008**: Jalur koneksi (LAN, lalu Tailscale) MUST dipakai bersama spec 036. Tailscale MUST berjalan di dalam aplikasi lewat library tsnet, bukan daemon sistem.
- **FR-009**: Perubahan konfigurasi tailnet (tag, auth key, kebijakan) MUST NOT dilakukan tanpa persetujuan Rezza.
- **FR-010**: Desktop MUST opsional untuk orang tua. Tidak ada fitur yang hanya bisa dijalankan di desktop.
- **FR-011**: Penyimpanan lama yang kuncinya diturunkan dari kunci penyimpanan lokal MUST dimigrasikan lebih dulu: catatan dibuka di HP anak lalu dienkripsi ulang ke kunci publik setiap perangkat orang tua yang berhak. Data lama MUST dihapus hanya setelah salinan baru terverifikasi. Penghapusan tanpa migrasi hanya boleh bila migrasi gagal dan orang tua menyetujuinya. Hasil migrasi, verifikasi, dan persetujuan MUST tercatat di catatan audit. HP dengan aplikasi versi lama MUST ditandai di dasbor sebagai perlu pembaruan, tanpa kegagalan diam-diam.
- **FR-012**: Pergantian peran oleh anak MUST ditolak. Pergantian oleh orang tua MUST tercatat di audit.
- **FR-013**: HP anak MUST masuk tailnet dengan kunci sekali pakai saat pairing. Pasang ulang memerlukan kunci baru. (Keputusan Rezza, kartu 2026-12-31 03:15 UTC.)
- **FR-014**: Kunci data MUST dicadangkan dengan kode pemulihan yang dicatat orang tua. Kode pemulihan menjadi kunci cadangan: HP anak hanya menyimpan kunci publiknya, sehingga tidak ada kunci pembuka di HP anak (FR-002). Bila semua HP orang tua dan kode pemulihan hilang, data lama tidak bisa dibuka. (Keputusan Rezza, kartu 2026-12-31 03:15 UTC, dan jawaban Rezza di thread 2026-12-31 04:22 UTC.)
- **FR-015**: Bila Tailscale menolak kunci sekali pakai dengan alasan `key_rejected`, dasbor MUST menampilkan pesan tetap yang meminta orang tua membuat kunci baru lalu memasangkan ulang. (Keputusan Rezza, kartu 2026-12-31 03:15 UTC.)
- **FR-017**: Aplikasi MUST menampilkan panduan pembuatan kunci di langkah pairing, dalam bahasa Indonesia untuk orang awam. Panduan mencakup: membuat atau masuk akun Tailscale, membuka halaman kunci, mengatur kunci sekali pakai dengan masa berlaku 1 hari, menyalin lalu menempelkan kunci ke dasbor, apa yang dilakukan bila kunci ditolak atau kedaluwarsa, dan peringatan agar kunci tidak dibagikan. Nama menu dan tombol dicocokkan dengan dokumentasi resmi Tailscale saat ditulis. (Keputusan Rezza, 2026-12-31 04:02 UTC.)
- **FR-018**: Kunci dimasukkan oleh orang tua ke dasbor, tidak disimpan di aplikasi maupun di HP anak sebelum dipakai. Kunci tidak boleh muncul di log atau di alamat (sejalan dengan Prinsip IV). (Keputusan Rezza, 2026-12-31 04:02 UTC.)
- **FR-019**: Shim Tailscale MUST mematikan unggahan log ke layanan Tailscale (build tanpa `ts_omit_logtail` dan `TS_NO_LOGS_NO_SUPPORT` aktif sebelum server dijalankan). Nama node MUST netral dan tidak memuat nama anak atau data pribadi. Keduanya dibuktikan lewat tes (T029).
- **FR-016**: Jalur Tailscale MUST memakai layanan koordinasi Tailscale. Satu Wi-Fi tetap memakai LAN langsung. Catatan terenkripsi tidak dikirim ke layanan koordinasi. (Keputusan Rezza, kartu 2026-12-31 03:31 UTC.)

## Key Entities

- **Perangkat orang tua**: punya kunci publik dan kunci pembuka. Kunci pembuka tidak pernah keluar dari perangkat itu.
- **Perangkat anak**: punya kunci publik semua orang tua yang berhak, dan catatan terenkripsi.
- **Catatan**: data yang dicatat HP anak, terenkripsi untuk setiap perangkat orang tua yang berhak.
- **Perintah**: pesan dari orang tua, menunggu di antrean HP orang tua sampai diterima anak.
- **Kunci penyimpanan lokal**: kunci 32 byte yang dipakai untuk menurunkan kunci basis data di perangkat. Ada di HP anak dan di HP orang tua masing-masing. Dibuat acak dan disimpan di Android Keystore saat aplikasi pertama kali dijalankan, dan dihapus bersama basis datanya bila Keystore kehilangan kunci. Tidak sama dengan **kode pairing** (enam digit, sekali pakai, lihat docs/GLOSSARY.md) dan **tiket pairing** (izin sekali pakai, berlaku 10 menit). Istilah "rahasia pairing" di kode inti (`pairing_secret`) berarti kunci yang sama. Istilah ini dipakai di spec 047 sebagai "kunci penyimpanan lokal".

## Success Criteria *(mandatory)*

- **SC-001**: Dari 10 uji pengambilan lengkap, 10 dari 10 catatan terbaca hanya di perangkat orang tua.
- **SC-002**: Dari 10 percobaan uji, pembukaan catatan dengan isi penyimpanan HP anak (termasuk berkas kunci di perangkat) gagal untuk 10 dari 10 catatan.
- **SC-003**: Setelah pemutusan koneksi di tengah pengambilan data, 10 dari 10 percobaan pengambilan ulang menghasilkan data utuh tanpa catatan ganda, dibandingkan dengan jumlah catatan di HP anak.
- **SC-004**: Dari 10 perintah yang antre, 10 dari 10 terkirim saat tersambung lagi, dan perintah usang tidak diterapkan.

## Data per Kelompok

Pembagian ini masih usulan untuk klarifikasi 1 dan perlu dikonfirmasi Rezza.

| Kelompok | Isi | Di HP anak | Di HP orang tua |
|---|---|---|---|
| Penegakan | Aturan, batas waktu, daftar blokir, status izin | Terbaca (plaintext atau kunci terbatas) | Salinan |
| Riwayat | Riwayat domain, panggilan, notifikasi, lokasi, SOS | Terenkripsi untuk orang tua, tidak terbaca | Terbaca |
| Kunci | Kunci pembuka orang tua | Tidak ada | Ada, tidak keluar |

## Assumptions

- Metadata yang diterima layanan koordinasi Tailscale, menurut dokumentasi resmi: kunci publik node dan mesin, alamat IP, versi klien, sistem operasi, model perangkat, lokasi geografis, dan log koneksi antarperangkat (pasangan node dan alamat IP publik). Log klien tidak diunggah ke log.tailscale.com (FR-019).

- Enkripsi memakai pustaka kripto yang sudah ada di inti (lihat catatan plan). Tidak ada pustaka kripto baru.
- Desain penyimpanan sekarang tidak memenuhi FR-002 dan FR-003. Ini temuan dari kode yang ada (lihat catatan plan), bukan keputusan.
- Uji Tailscale tiruan (prototipe, folder terpisah): kunci sekali pakai valid menghasilkan Running, dan kunci salah ditolak. Uji hanya memakai kontrol dan DERP lokal. Belum ada bukti untuk jaringan nyata atau HP.
- Tailscale di aplikasi memakai pola library tsnet (lihat catatan plan). Library tsnet hanya untuk Go. Android sudah memakai shim Go (lihat catatan plan).
- Repo acuan Tailscale Android (lihat catatan plan) dijadikan acuan, tidak di-fork. Kode yang disalin wajib menyertakan lisensi BSD-3-Clause dan asal-usulnya.
- Pengujian di emulator belum membuktikan perilaku di vivo.

## Clarifications

### Session 2026-12-29

- Q: Data penegakan harus berfungsi di HP anak, tetapi FR-002 melarang HP anak membuka data. Bagaimana? → A: Pisahkan data. Aturan dan batas waktu boleh dibaca anak untuk penegakan. Riwayat tetap terenkripsi ke kunci orang tua. (Usulan koordinator, disetujui Rezza pada model C.)
- Q: Bila HP anak tidak terjangkau, perintah disimpan di mana? → A: Antre di HP orang tua sampai tersambung. Perilaku usang dan berlawanan ada di User Story 4. (Usulan koordinator, disetujui Rezza pada model C.)
- Q: Bagaimana HP anak mendapat identitas tailnet dari dalam aplikasi? → A: Kunci sekali pakai saat pairing, satu per perangkat anak (FR-013). Keputusan ini sudah disetujui Rezza pada kartu 2026-12-31 03:15 UTC. Pertanyaan lanjutan di bawah belum diputuskan.
- Q: Pembatalan pairing dan dasbor: apakah jawaban gagal dari dasbor memakai versi protokol baru? → A: Tidak di spec 047. Keputusan "tambah versi protokol" (kartu 2026-12-31 03:32 UTC) berlaku untuk spec 045 dan tidak dimasukkan ke spec ini.
- Q: Pemulihan kunci data bila HP orang tua hilang? → A: Kode pemulihan dicatat orang tua (FR-014). Keputusan Rezza, kartu 2026-12-31 03:15 UTC.
- Q: Peringatan kunci ditolak Tailscale? → A: Dasbor menampilkan pesan tetap dan meminta kunci baru (FR-015). Keputusan Rezza, kartu 2026-12-31 03:15 UTC.
- Q: Layanan koordinasi Tailscale? → A: Pakai layanan Tailscale (FR-016). Keputusan Rezza, kartu 2026-12-31 03:31 UTC.
- Q: Kode pemulihan: kunci data atau kunci cadangan? → A: Kunci cadangan. HP anak hanya menyimpan kunci publik (FR-014). Jawaban Rezza di thread, 2026-12-31 04:22 UTC.
- Q: Data lama dimigrasikan atau dihapus? → A: Dimigrasikan dulu, dihapus setelah terverifikasi (FR-011). Jawaban Rezza di thread, 2026-12-31 04:22 UTC.
- Q: HP dengan aplikasi versi lama? → A: Ditandai di dasbor (FR-011). Jawaban Rezza di thread, 2026-12-31 04:22 UTC.

#### Keputusan Rezza (2026-12-31 04:02 UTC, pesan di thread)

Rezza memilih opsi B: orang tua membuat kunci di situs Tailscale, dengan panduan di dalam aplikasi agar bisa dipahami orang tua. Masa berlaku kunci 1 hari dan sekali pakai (rekomendasi yang diterima).
- Prasyarat: pembuat kunci harus Owner, Admin, IT admin, atau Network admin di tailnet (dokumentasi Tailscale, auth keys).
- Kebutuhan baru FR-017 dan FR-018 sudah masuk ke daftar Requirements.
