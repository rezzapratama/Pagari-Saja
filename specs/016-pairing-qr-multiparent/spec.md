# Feature Specification: Pairing QR, Aturan per Perangkat, dan Autentikasi Multi-Orang Tua

**Feature Branch**: `016-pairing-qr-multiparent`

**Created**: 2026-12-21

**Status**: Draft

**Input**: User description: "Adopsi fitur pairing AirDroid yang kompatibel dengan arsitektur lokal: QR scan di perangkat anak, aturan per perangkat, dan autentikasi untuk perangkat orang tua kedua. Fitur akun cloud (login Google, verifikasi email, login pihak ketiga) tidak diadopsi."

## Clarifications

### Session 2026-12-21

- Q: Jika perangkat pemilik hilang, bagaimana perangkat orang tua kedua dapat memulihkan akses? → A: Kode pemulihan ditukar di perangkat orang tua yang sudah dipasangkan. Perangkat itu menjadi pemilik. Perangkat pemilik lama dicabut.
- Q: Apakah peran perangkat orang tua berlaku untuk semua perangkat anak, atau ditetapkan per anak? → A: Per anak. Satu perangkat orang tua dapat memiliki peran berbeda pada perangkat anak berbeda.
- Q: Siapa yang menetapkan nomor versi kebijakan saat dua perangkat orang tua mengirim perubahan? → A: Anak menetapkan. Orang tua mengirim versi harapan. Anak menerima jika cocok, lalu menaikkan versi.
- Q: Arah pemindaian QR mana yang wajib didukung? → A: Anak memindai QR dashboard. Input manual tetap ada.
- Q: Format isi QR? → A: URI `pagari://pair/1` sesuai [kontrak](contracts/pairing-qr.md). Tujuan dibawa sebagai parameter `purpose`: `child` atau `parent`.
- Q: Siapa yang mengisi nama perangkat? → A: Pengguna wajib mengisi. Nilai awal adalah model HP, tetapi bisa diubah. Panjang 1-64 karakter. Nama boleh sama antar perangkat.
- Q: Kapan jalur remote tampil? → A: Setelah pairing lokal berhasil untuk minimal satu perangkat anak.
- Q: Apa yang terjadi saat kode kedaluwarsa? → A: Dashboard menampilkan hitung mundur dan menandai QR kedaluwarsa. Tombol "Kode baru" menggantikan kode. Kode tidak diputar otomatis.
- Q: Apa arti "menyegarkan otomatis"? → A: Daftar perangkat diperbarui paling lambat 3 detik setelah pairing berhasil selama panel pairing terlihat.
- Q: Di mana pemilik memilih perangkat anak dan peran saat mengundang perangkat orang tua kedua? → A: Di dashboard pemilik, sebelum QR tampil. Grant ditandatangani pemilik. QR hanya membawa tiket.
- Q: Berapa batas percobaan kode pairing yang salah sebelum dashboard mengunci sementara? → A: 5 percobaan salah per alamat sumber, lalu kunci 60 detik. Hitungan bertahan setelah dashboard dimulai ulang.
- Q: Apakah perangkat anak boleh melepas pasangannya sendiri? → A: Tidak. Hanya perangkat orang tua yang boleh melepas, dengan autentikasi ulang.
- Q: Saat perangkat anak dilepas oleh orang tua, data apa yang dihapus di HP anak? → A: Hapus kredensial, profil kebijakan, cache, dan log. Kembali ke layar pairing.
- Q: Ke mana QR undangan orang tua menunjuk? → A: Ke dashboard pemilik. QR hanya membawa tiket. Grant bertanda tangan dikirim lewat kanal pairing terenkripsi setelah tiket ditukar.
- Q: Bagaimana dashboard kedua menerima undangan orang tua? → A: Tempel URI undangan, atau isi host, port, dan kode manual. Dashboard tidak memerlukan kamera.
- Q: Siapa yang memberi persetujuan pairing perangkat anak? → A: Pengguna di perangkat anak, setelah melihat identitas orang tua. Dashboard hanya menampilkan QR dan dapat membatalkan tiket.
- Q: Apa yang dikirim dashboard setelah tiket undangan ditukar? → A: Grant bertanda tangan, alamat anak, port anak, dan fingerprint identitas anak.
- Q: Bagaimana anak mengenali perangkat orang tua baru pada koneksi pertama? → A: Uji tantangan-tanggapan dengan kunci publik di grant sebelum menyimpan grant aktif.
- Q: Bagaimana audit saat perangkat dilepas? → A: Hasil pelepasan dikirim ke perangkat orang tua lebih dulu. Setelah itu log lokal anak dihapus.
- Q: Berapa batas kunci kredensial dashboard? → A: 5 percobaan gagal, kunci pertama 30 detik, berlipat ganda tiap kegagalan, maksimum 1 jam. Hitungan bertahan setelah aplikasi dimulai ulang.
- Q: Apa isi hasil pelepasan? → A: Versi, `child_id`, waktu, versi kebijakan terakhir, digest audit, dan alasan. Dashboard mencatat audit global lalu menghapus data perangkat. Anak menghapus data setelah menerima konfirmasi.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pairing perangkat anak dengan QR (Priority: P1)

Orang tua membuka dashboard. Dashboard menampilkan kode QR. Perangkat anak memindai QR dengan kamera. Anak menampilkan identitas orang tua. Anak meminta persetujuan pengguna. Pairing selesai tanpa mengetik alamat atau kode.

**Why this priority**: Pairing adalah pintu masuk semua fitur. Salah ketik alamat atau kode adalah penyebab gagal pasang paling umum. QR menghapus sumber galat itu.

**Independent Test**: Pasangkan satu perangkat anak hanya dengan pindai QR. Tanpa input manual. Pairing berhasil dan sesi terenkripsi terbentuk.

**Acceptance Scenarios**:

1. **Given** dashboard menampilkan QR yang masih berlaku, **When** anak memindai QR dan menyetujui identitas orang tua, **Then** anak dan dashboard menjadi pasangan dan sesi terenkripsi terbentuk.
2. **Given** tiket pairing sudah kedaluwarsa, **When** anak memindai QR lama, **Then** anak menampilkan pesan tiket kedaluwarsa dan tidak menyimpan kepercayaan apa pun.
3. **Given** tiket pairing sudah dipakai satu perangkat, **When** perangkat lain memindai QR yang sama, **Then** sistem menolak dan meminta tiket baru.
4. **Given** izin kamera ditolak, **When** anak membuka layar pairing, **Then** anak menampilkan input alamat dan kode manual sebagai jalur cadangan.
5. **Given** isi QR rusak atau bukan format pairing, **When** anak memindai, **Then** anak menampilkan galat jelas dan tidak menghubungi alamat apa pun.

---

### User Story 2 - Aturan kebijakan per perangkat anak (Priority: P1)

Orang tua memasang dua perangkat anak atau lebih. Orang tua memilih satu perangkat. Orang tua mengubah daftar aplikasi terblokir dan batas waktu harian. Perangkat lain tidak berubah.

**Why this priority**: Satu daftar global memaksa semua anak menerima aturan yang sama. AirDroid mengizinkan aturan berbeda per anak. Keluarga dengan anak berbeda usia membutuhkan aturan berbeda.

**Independent Test**: Pasangkan dua perangkat anak. Beri aturan berbeda pada masing-masing. Periksa bahwa tiap perangkat hanya menerima aturannya sendiri.

**Acceptance Scenarios**:

1. **Given** dua perangkat anak terpasang, **When** orang tua memblokir satu aplikasi untuk anak A saja, **Then** aplikasi itu terblokir di anak A dan tetap berjalan di anak B.
2. **Given** orang tua mengganti perangkat aktif di dashboard, **When** halaman kebijakan dibuka, **Then** dashboard menampilkan daftar blokir dan batas waktu milik perangkat aktif.
3. **Given** perangkat anak baru dipasangkan, **When** pairing selesai, **Then** perangkat itu menerima profil kebijakan awal dan tidak mewarisi aturan perangkat lain.
4. **Given** perangkat anak dilepas pasangannya, **When** orang tua mengonfirmasi, **Then** profil kebijakan dan riwayat perangkat itu dihapus dari dashboard.

---

### User Story 3 - Perangkat orang tua kedua dengan peran (Priority: P2)

Pemilik membuka undangan di dashboard pemilik. Pemilik memilih perangkat anak dan peran. Dashboard kedua menerima URI undangan lewat tempel atau input manual. Orang tua kedua memakai kredensialnya sendiri.

**Why this priority**: Spec 011 menjanjikan pemulihan lewat perangkat orang tua kedua. Satu perangkat orang tua adalah satu titik kegagalan.

**Independent Test**: Pasangkan orang tua kedua sebagai penonton. Pastikan ia dapat melihat data dan tidak dapat mengubah kebijakan.

**Acceptance Scenarios**:

1. **Given** pemilik membuka undangan perangkat orang tua, **When** pemilik memilih peran admin dan dashboard kedua menempel URI undangan, **Then** perangkat kedua dapat mengubah kebijakan.
2. **Given** perangkat orang tua berperan penonton, **When** ia mencoba memblokir aplikasi, **Then** sistem menolak dan menampilkan bahwa peran penonton tidak berhak.
3. **Given** pemilik mencabut perangkat orang tua lain, **When** perangkat itu mengirim perintah berikutnya, **Then** sistem menolak perintah dan memutus aksesnya.
4. **Given** pemilik membuat passphrase untuk perangkat kedua, **When** perangkat kedua dibuka, **Then** perangkat itu memakai kredensialnya sendiri, bukan passphrase bersama.

---

### User Story 4 - Autentikasi ulang dan versi kebijakan (Priority: P2)

Orang tua membuka dashboard dengan passphrase. Untuk aksi sensitif, dashboard meminta passphrase sekali lagi. Dua perangkat orang tua mengubah kebijakan pada waktu hampir sama. Anak menerima perubahan hanya jika versi harapannya cocok, lalu menaikkan versi.

**Why this priority**: Akses berlebih dan perintah usang dapat mengubah kebijakan anak tanpa disadari. Versi kebijakan membuat konflik terlihat dan tidak menimpa hasil terbaru.

**Independent Test**: Buka dua dashboard. Kirim dua perubahan dengan versi harapan sama. Periksa anak menerima satu dan menolak satu dengan pemberitahuan konflik.

**Acceptance Scenarios**:

1. **Given** dashboard sudah terbuka, **When** orang tua melepas perangkat anak, **Then** dashboard meminta passphrase ulang sebelum aksi berjalan.
2. **Given** dua orang tua mengubah daftar blokir saat anak offline, **When** anak kembali online, **Then** anak menerapkan perubahan yang versi harapannya cocok dan menolak yang tidak cocok.
3. **Given** anak menerima perintah dengan versi harapan yang tidak cocok, **When** perintah itu diproses, **Then** anak menolak, mengirim versi terakhir, dan mencatat penolakan di audit.
4. **Given** passphrase salah berulang kali, **When** batas percobaan tercapai, **Then** dashboard terkunci sementara dengan waktu tunggu yang naik.
5. **Given** dashboard terkunci, **When** orang tua membuka dashboard dengan passphrase, **Then** tampilan terbuka, tetapi aksi sensitif tetap meminta passphrase ulang.

---

### Edge Cases

- Kamera anak tidak tersedia atau rusak. Input manual tetap berfungsi.
- Perangkat anak memindai QR dengan tujuan yang salah, atau perangkat orang tua menempel URI dengan tujuan yang salah. Aplikasi menolak sebelum menghubungi host dan menyebut jenis QR yang benar.
- Dua perangkat memakai nama yang sama. Daftar menampilkan nama dengan akhiran identitas pendek.
- QR berisi alamat IPv6 link-local tanpa zone id. Aplikasi menolak dengan pesan alamat tidak lengkap.
- Alamat IP dashboard berubah setelah QR dibuat. Tiket gagal dan orang tua membuat tiket baru.
- Anak memindai QR milik dashboard yang salah. Anak menampilkan identitas orang tua sebelum menyimpan kepercayaan.
- Dua anak memindai tiket yang sama pada waktu bersamaan. Hanya satu yang berhasil. Yang kalah mendapat tiket baru.
- Pemilik kehilangan perangkatnya. Pemulihan memakai kode pemulihan atau perangkat orang tua kedua yang masih aktif.
- Penonton menukar kode pemulihan. Sistem meminta autentikasi ulang. Jika berhasil, penonton menjadi pemilik dan perangkat pemilik lama dicabut.
- Perangkat orang tua dicabut saat anak offline. Anak menolak perintah perangkat itu setelah online.
- Dua perintah dengan versi harapan sama dikirim. Perintah pertama diterima. Perintah kedua ditolak dengan pemberitahuan konflik.
- Perangkat anak dipasangkan ulang. Profil lama dihapus dan versi dimulai dari awal.
- Passphrase dashboard hilang dan kode pemulihan hilang. Pemulihan hanya lewat perangkat orang tua kedua yang sudah dipasangkan.

## Requirements *(mandatory)*

### Functional Requirements

**Pairing QR**

- **FR-001**: Dashboard MUST menampilkan QR yang memuat alamat LAN, port, kode pairing sekali pakai, dan tujuan, sesuai kontrak `pagari://pair/1`.
- **FR-002**: Perangkat anak MUST memindai QR dengan kamera. Perangkat orang tua MUST menerima URI yang sama lewat tempel atau input manual. Setiap perangkat MUST memeriksa skema, versi, alamat, port, kode, dan tujuan sebelum menghubungi host.
- **FR-003**: Tiket pairing MUST kedaluwarsa setelah 10 menit dan MUST hanya dapat dipakai satu kali.
- **FR-004**: Perangkat anak MUST menampilkan identitas orang tua dan MUST meminta persetujuan eksplisit sebelum menyimpan kepercayaan.
- **FR-005**: Sistem MUST menyediakan input alamat dan kode manual saat kamera tidak tersedia atau izin ditolak. Dashboard orang tua MUST menyediakan jalur tempel URI dan input manual tanpa kamera.
- **FR-006**: Sistem MUST menolak QR rusak, kedaluwarsa, atau sudah dipakai tanpa menyimpan kepercayaan sebagian.
- **FR-027**: Perangkat anak MUST meminta nama perangkat, MUST mengisi nilai awal dari model HP, dan MUST menolak nama kosong atau lebih dari 64 karakter. Nama yang sama antar perangkat MUST diizinkan dan MUST dibedakan di tampilan dengan akhiran identitas pendek.
- **FR-028**: Dashboard MUST menampilkan sisa waktu tiket. Saat tiket kedaluwarsa, dashboard MUST menandai QR tidak berlaku dan MUST menyediakan tombol "Kode baru". Dashboard MUST NOT memutar kode otomatis.
- **FR-029**: Dashboard MUST memperbarui daftar perangkat paling lambat 3 detik setelah pairing berhasil selama panel pairing terlihat.
- **FR-030**: Dashboard MUST menyembunyikan jalur remote sampai minimal satu perangkat anak berhasil dipasangkan secara lokal.
- **FR-031**: Sistem MUST membedakan QR untuk perangkat anak dari QR undangan perangkat orang tua lewat parameter tujuan. QR undangan MUST menunjuk ke dashboard pemilik. Peran dan identitas anak MUST dikirim di dalam grant bertanda tangan melalui kanal pairing terenkripsi setelah tiket ditukar, bukan di URI.
- **FR-032**: Dashboard MUST membatasi 5 percobaan kode salah per alamat sumber. Setelah itu dashboard MUST mengunci alamat itu selama 60 detik. Hitungan MUST bertahan setelah dashboard dimulai ulang.
- **FR-033**: Saat perangkat anak dilepas, aplikasi anak MUST mengirim hasil pelepasan ke perangkat orang tua. Dashboard MUST mencatat entri audit global sebelum menghapus data perangkat. Aplikasi anak MUST menghapus kredensial, profil kebijakan, cache, dan log lokal hanya setelah menerima konfirmasi. Aplikasi MUST kembali ke layar pairing.

**Aturan per perangkat**

- **FR-007**: Setiap profil kebijakan MUST dimiliki tepat satu perangkat anak.
- **FR-008**: Daftar aplikasi terblokir, daftar aplikasi diizinkan, batas waktu harian, dan jadwal downtime MUST berlaku per perangkat anak.
- **FR-009**: Dashboard MUST menampilkan perangkat aktif dan MUST memberi label perangkat pada setiap aturan.
- **FR-010**: Perangkat anak yang baru dipasangkan MUST menerima profil awal dan MUST NOT mewarisi aturan perangkat lain.
- **FR-011**: Pelepasan pasangan MUST menghapus data perangkat sesuai FR-033.

**Autentikasi orang tua**

- **FR-012**: Pemilik MUST memilih perangkat anak dan peran sebelum dashboard menampilkan QR undangan. Grant MUST ditandatangani pemilik. QR MUST hanya membawa tiket. Pemilik MUST dapat memasangkan perangkat orang tua tambahan lewat QR dari sesi pemilik. Sistem MUST NOT memakai akun cloud, verifikasi email, atau identitas pihak ketiga.
- **FR-013**: Pemilik MUST dapat menetapkan peran pemilik, admin, atau penonton untuk setiap perangkat anak. Setiap perangkat anak MUST memiliki tepat satu pemilik. Satu perangkat orang tua MAY memiliki peran berbeda pada perangkat anak berbeda.
- **FR-014**: Penonton MUST NOT mengubah kebijakan, pairing, peran, atau kredensial. Admin MUST dapat mengubah kebijakan dan MUST NOT mengubah pemilik atau kredensial orang tua lain.
- **FR-015**: Setiap perangkat orang tua MUST memakai kredensial sendiri. Sistem MUST NOT memakai satu passphrase bersama.
- **FR-016**: Pemilik MUST dapat mencabut perangkat orang tua. Pencabutan MUST berlaku pada perintah berikutnya.
- **FR-017**: Sistem MUST meminta autentikasi ulang untuk aksi sensitif: pelepasan perangkat, perubahan daftar blokir, perubahan kredensial, perubahan peran, dan penukaran kode pemulihan. Pelepasan MUST hanya dimulai dari perangkat orang tua. Perangkat anak MUST NOT dapat melepas dirinya sendiri.
- **FR-018**: Sistem MUST mengunci sementara setelah 5 percobaan kredensial gagal. Kunci pertama MUST 30 detik dan MUST berlipat ganda pada setiap kegagalan berikutnya, dengan batas maksimum 1 jam. Hitungan MUST bertahan setelah aplikasi dimulai ulang.
- **FR-019**: Setiap perubahan kebijakan MUST membawa versi harapan dari perangkat orang tua. Perangkat anak MUST menerima perubahan hanya jika versi harapan sama dengan versi terakhir yang diterapkan. Setelah menerima, anak MUST menaikkan versinya satu.
- **FR-020**: Jika versi harapan tidak cocok, perangkat anak MUST menolak perubahan dan MUST mengirim versi terakhir kembali.
- **FR-021**: Perangkat orang tua MUST melihat pemberitahuan konflik dengan versi terakhir. Orang tua MUST dapat memuat ulang kebijakan lalu mengirim ulang perubahannya.
- **FR-022**: Kode pemulihan MUST dapat ditukar di perangkat orang tua mana pun yang sudah dipasangkan. Setelah penukaran berhasil, perangkat itu MUST menjadi pemilik dan perangkat pemilik lama MUST dicabut. Kode MUST sekali pakai.
- **FR-023**: Biometrik di luar cakupan versi ini. Versi ini MUST NOT bergantung pada biometrik. Passphrase tetap wajib untuk semua aksi sensitif.
- **FR-024**: Sistem MUST NOT mengirim identitas atau data kebijakan ke Google atau penyedia identitas cloud lain.
- **FR-025**: Sistem MUST mencatat aktor, aksi, perangkat, waktu, dan hasil untuk setiap perubahan kebijakan dan autentikasi.
- **FR-026**: Catatan audit MUST tersimpan bersama data perangkat. Penghapusan dan pemindahan audit MUST mengikuti FR-033.

### Key Entities

- **Perangkat Anak**: Perangkat yang diawasi. Memiliki identitas kriptografis, nama, status pairing, dan satu profil kebijakan.
- **Perangkat Orang Tua**: Perangkat yang mengelola. Memiliki identitas, kredensial sendiri, status pencabutan, dan satu peran per perangkat anak.
- **Tiket Pairing**: Undangan sekali pakai. Memiliki alamat LAN, port, kode, waktu kedaluwarsa, dan status terpakai.
- **Profil Kebijakan**: Aturan milik satu perangkat anak. Memuat daftar blokir, daftar izin, batas waktu, jadwal downtime, dan versi.
- **Versi Kebijakan**: Penghitung per perangkat anak. Dinaikkan oleh anak setelah perubahan diterima. Dipakai untuk mendeteksi konflik.
- **Kredensial Orang Tua**: Rahasia milik satu perangkat orang tua. Memiliki status kunci dan waktu tunggu.
- **Catatan Audit**: Rekaman aktor, aksi, perangkat, waktu, dan hasil.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pengguna menyelesaikan pairing QR dalam waktu kurang dari 30 detik dari pindai sampai terpasang, pada 90% percobaan.
- **SC-002**: Dalam matriks 20 perubahan aturan pada dua perangkat anak, 100% perubahan hanya berlaku pada perangkat yang dipilih.
- **SC-003**: Perangkat berperan penonton berhasil mengubah kebijakan sebanyak 0 kali pada seluruh aksi sensitif yang diuji.
- **SC-004**: Dari 10 konflik dua orang tua, 100% konflik dilaporkan dan 0 perubahan ditimpa tanpa pemberitahuan.
- **SC-005**: Setelah pencabutan, perangkat orang tua yang dicabut berhasil mengirim perintah sebanyak 0 kali.
- **SC-006**: Pairing QR berhasil pada percobaan pertama untuk minimal 95% perangkat uji pada matriks Assumptions, dengan jalur manual tetap tersedia.
- **SC-007**: Pada uji jaringan, 0 permintaan keluar menuju penyedia identitas cloud selama pairing dan perubahan kebijakan.
- **SC-008**: Perangkat yang baru dipasangkan terlihat di dashboard dalam 3 detik atau kurang pada 100% percobaan saat panel pairing terlihat.
- **SC-009**: Kode yang sudah kedaluwarsa berhasil dipakai untuk pairing sebanyak 0 kali. Kode baru diperlukan pada 100% percobaan.
- **SC-010**: Dashboard tanpa kamera menyelesaikan undangan perangkat orang tua pada 100% percobaan dengan tempel URI atau input manual.
- **SC-011**: Setelah 5 percobaan kredensial gagal, autentikasi berhasil 0 kali sampai masa kunci berakhir. Masa kunci berlipat ganda dan tidak melewati 1 jam.

## Assumptions

- Perangkat orang tua dan anak berada di jaringan LAN yang sama saat pairing. Pairing jarak jauh lewat jaringan milik pengguna berada di luar cakupan.
- Matriks perangkat uji: Android 8, 12, 14, dan 15; macOS 13; Windows 11; Ubuntu 22.04.
- Kode pairing 6 digit dan input manual tetap tersedia sebagai jalur cadangan.
- QR hanya membawa alamat, port, kode sekali pakai, dan tujuan. QR bukan rahasia jangka panjang.
- Perangkat orang tua dianggap tepercaya secara fisik setelah pairing.
- Satu keluarga dapat memiliki banyak perangkat anak dan beberapa perangkat orang tua.
- Sertifikat klien bersama (mTLS) ditunda. Token perangkat dan pin sertifikat sudah ada.
- Fitur akun cloud AirDroid (login Google, verifikasi email/telepon, login pihak ketiga) tidak diadopsi karena melanggar Prinsip II dan III konstitusi.
- Perangkat anak memiliki kamera yang dapat dipakai, atau jalur input manual dipakai.
- Pemilik memberi izin akses kamera pada perangkat anak saat pairing.
