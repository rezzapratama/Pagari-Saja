# Feature Specification: Kunci dashboard dengan PIN

**Feature Branch**: `049-kunci-dashboard-pin`

**Created**: 2027-01-01

**Status**: Draft

**Input**: Keputusan maintainer: PIN + biometrik + kode pemulihan untuk dashboard desktop. Urutan (disusun koordinator di usulan yang dipilih maintainer): pengamanan kunci lebih dulu, lalu biometrik. Spec ini memuat tahap pertama: PIN, kode pemulihan, dan pemindahan.

## Tujuan

PIN dashboard saat ini menjaga layar. Fitur ini membuat PIN juga menjaga data tersimpan: salinan folder data dashboard tidak cukup untuk membaca data terlindung.

**Data terlindung**: kunci privat, token perangkat dan sesi, kode pelepasan, auth key jalur jarak jauh, kunci pembuka basis data, aturan dan pengaturan keluarga, lokasi, domain yang dikunjungi, pemakaian data, dan isi laporan. **Tetap terbuka** di basis data: jenis catatan, waktu catatan, dan pengenal semu.

## Menggantikan

Spec 023 (`specs/023-admin-pin`): FR-003 (hanya hash PIN disimpan), FR-009 (hash kode pemulihan), asumsi bahwa PIN tidak melindungi folder data, dan perilaku "berkas kunci layar rusak menolak membuka" untuk dashboard yang brankasnya sudah komit, digantikan oleh FR-001 sampai FR-008 di sini. FR-005 spec 023 diperluas: selama terkunci juga diizinkan perintah konfirmasi kode pemulihan baru, baik saat pembuatan, pemindahan, maupun pemulihan. Ketentuan lain spec 023 tetap berlaku.

## User Scenarios & Testing

### User Story 1 - Data tersimpan dibuka dengan PIN (P1)

Orang tua membuat PIN, mencatat kode pemulihan, lalu dashboard menyimpan data terlindung terenkripsi. Setiap kali aplikasi dijalankan, PIN diminta sebelum sinkron berjalan.

**Independent Test**: buat dashboard baru, pasangkan satu perangkat anak, tutup, salin folder data ke komputer lain, dan coba buka.

**Acceptance Scenarios**:

1. **Given** dashboard baru, **When** orang tua membuat PIN dan mengonfirmasi kode pemulihan, **Then** data terlindung tersimpan terenkripsi dan pairing bisa dimulai.
2. **Given** aplikasi baru dijalankan dan PIN belum dimasukkan, **When** perangkat anak mencoba sinkron, **Then** dashboard tidak menjawab, perangkat anak menyimpan antreannya, dan layar kunci menampilkan bahwa sinkron menunggu PIN.
3. **Given** dashboard sudah dibuka sekali sejak dijalankan, **When** orang tua mengunci layar, **Then** sinkron tetap berjalan sampai aplikasi ditutup.
4. **Given** penyimpanan rahasia sistem operasi tersedia saat brankas dibuat, **When** salinan folder data dibuka di komputer lain dengan PIN yang benar, **Then** data tidak terbuka; hanya kode pemulihan yang membukanya.

### User Story 2 - Pindah dari data versi lama tanpa pairing ulang (P1)

Orang tua yang sudah memakai dashboard memperbarui aplikasi, memasukkan PIN lama, mencatat kode pemulihan baru, dan perangkat anak tetap tersambung.

**Independent Test**: siapkan folder data versi lama dengan satu perangkat terpasang, jalankan versi baru, lalu sinkron.

**Acceptance Scenarios**:

1. **Given** data versi lama, **When** PIN lama benar dan kode pemulihan baru dikonfirmasi, **Then** data dipindahkan, sidik sertifikat dan pairing tetap sama, dan hanya berkas pada daftar FR-001 yang tetap terbuka.
2. **Given** pemindahan terputus di titik mana pun, **When** aplikasi dijalankan lagi, **Then** data lengkap dalam satu bentuk yang sah dan pemindahan diselesaikan atau diulang.

### User Story 3 - Lupa PIN (P1)

**Independent Test**: lupakan PIN, masukkan kode pemulihan, buat PIN baru.

**Acceptance Scenarios**:

1. **Given** kode pemulihan yang benar, **When** orang tua membuat PIN baru dan mengonfirmasi kode baru, **Then** PIN baru dan kode baru disimpan dalam satu tulisan, data tetap terbaca, dan kode lama tidak membuka brankas yang sekarang. Sebelum konfirmasi, PIN dan kode lama tetap berlaku.
2. **Given** PIN dan kode pemulihan sama-sama hilang, **Then** layar kunci menjelaskan bahwa data tidak bisa dibuka dan menunjuk panduan mulai ulang manual di README, beserta akibatnya: data dashboard dan kode pelepasan hilang, perangkat anak tetap memakai aturan terakhir sampai dipasangkan ulang. Perangkat anak yang sudah terpasang hanya menerima sertifikat lama, jadi sebelum pairing ulang data aplikasi di perangkat itu harus dihapus; pada tingkat Device Owner hal itu diblokir, sehingga perlu reset pabrik dan provisioning ulang. Sebelum komit, orang tua yang lupa PIN lama cukup menghapus berkas kunci layar (data dan pairing tetap); sesudah komit hanya kode pemulihan.

### Edge Cases

- Keadaan saat mulai:

| Brankas | Data versi lama | Tindakan |
|---|---|---|
| Tidak ada | Tidak ada | Layar buat PIN |
| Tidak ada | Ada basis data terenkripsi baru | Tolak membuka dan jelaskan; tidak membuat kunci baru di atas data lama |
| Tidak ada | Ada, PIN lama ada | Minta PIN lama (jeda berlaku), buat kode baru, pindahkan. Kode pemulihan lama tetap bisa mengganti PIN lama selama belum komit |
| Tidak ada | Ada, PIN lama tidak ada | Layar buat PIN, lalu pindahkan |
| Terbaca, `committed=false` | Ada atau tidak | Hapus basis data baru (sisa yang terputus), lalu buang brankas, ikuti baris "Tidak ada" |
| Terbaca, `committed=true` | Apa pun | Buka brankas. Berkas kunci layar yang hilang tidak memunculkan "buat PIN"; diperlakukan seperti rusak |
| Tidak bisa diurai | Apa pun | Tolak membuka dan jelaskan; tidak membuat brankas baru |
| Tidak ada | Berkas kunci layar rusak | Tolak membuka (perilaku sekarang) |
| Terbaca, `committed=true` | Berkas kunci layar rusak atau hilang | Tulis ulang berkas dengan jeda maksimum, lalu minta PIN |

- Layar kunci selalu menawarkan kode pemulihan; kode tidak memerlukan rahasia perangkat, jadi layanan yang hilang atau terus menolak tidak mengunci orang tua.
- Basis data terenkripsi hilang atau tidak bisa dibuka sesudah komit: galat, server sinkron tidak dijalankan, dan tidak dibuat basis data kosong.
- Penyimpanan rahasia tidak ada di sistem saat brankas dibuat: PIN saja, dengan peringatan bahwa PIN pendek bisa ditebak dari salinan folder. Brankas ditingkatkan pada buka berikutnya bila layanan sudah ada.
- Penyimpanan rahasia terkunci, menolak izin, atau layanannya tidak menjawab: tampilkan galat dan coba lagi; tidak dihitung sebagai PIN salah. Saat brankas dibuat, bila percobaan ulang juga gagal dengan galat apa pun, orang tua boleh memilih lanjut dengan PIN saja (peringatan yang sama), sehingga pembuatan PIN tidak berulang tanpa akhir.
- Layanan menjawab bahwa rahasia perangkat tidak ada (pasang ulang sistem, ganti komputer): minta kode pemulihan; setelah berhasil, buat rahasia perangkat baru.
- Bila saat pemulihan rahasia perangkat tidak bisa dibaca atau dibuat: PIN baru memakai PIN saja dengan peringatan yang sama seperti saat pembuatan, dan brankas ditingkatkan pada buka berikutnya bila layanan sudah ada.
- Disk penuh saat pemindahan: data lama tetap utuh dan pesan menyebut penyebabnya.
- Dashboard kedua dijalankan pada folder data yang sama: ditolak dengan pesan.
- Berkas lama yang rusak dan dulu dilewati: ikut disimpan terenkripsi, tidak dibuang; lihat FR-021.

## Requirements

- **FR-001**: Berkas yang ditulis aplikasi di folder data MUST berupa brankas, basis data (beserta berkas kerjanya) yang memenuhi FR-019, atau salah satu berkas tanpa data terlindung: sertifikat publik, hitungan jeda kunci layar, hitungan jeda pairing, dan berkas penanda satu-proses. Semua berkas aplikasi lain, termasuk salinan lama, cadangan migrasi, dan berkas sementara, MUST dipindahkan ke brankas atau dihapus setelah komit. Penyimpanan webview MUST NOT memuat data terlindung: hanya pilihan bahasa; draf isian saat layar dikunci disimpan di memori, bukan `sessionStorage`.
- **FR-002**: Isi brankas MUST dienkripsi dan diautentikasi dengan satu kunci data acak. Kunci data MUST disimpan hanya dalam bentuk terbungkus: satu untuk PIN dan satu untuk kode pemulihan. Format MUST mengizinkan pembungkus tambahan tanpa mengubah versi isi.
- **FR-003**: Pembungkus PIN MUST diturunkan dengan Argon2id (memori minimal 64 MiB, 3 putaran, salt acak), digabung dengan rahasia perangkat acak di penyimpanan rahasia sistem operasi bila ada.
- **FR-004**: PIN MUST tetap minimal enam karakter. Bila hanya angka dan kurang dari delapan digit, dashboard MUST menyarankan yang lebih panjang tanpa mewajibkan.
- **FR-005**: Setelah komit, dashboard MUST NOT menyimpan hash PIN atau hash kode pemulihan. PIN dan kode dinyatakan benar bila kunci data berhasil dibuka.
- **FR-006**: Hitungan salah dan jeda yang ada MUST tetap berlaku untuk layar kunci, autentikasi ulang, dan pemulihan.
- **FR-007**: Kode pemulihan MUST acak 128 bit, ditampilkan sekali sebagai 8 kelompok 4 karakter heksadesimal, dan dikonfirmasi dengan mengetik ulang 2 kelompok yang dipilih acak sebelum brankas dipakai. Isian kode mengabaikan besar-kecil huruf, spasi, dan tanda hubung. Kode MUST NOT tersimpan dalam bentuk terbuka.
- **FR-008**: Kode pemulihan MUST sekali pakai: pemulihan hanya selesai setelah kode baru dikonfirmasi, dan saat itu kode lama berhenti berlaku. Orang tua MUST bisa membuat kode baru setelah autentikasi ulang; kode lama berhenti berlaku saat kode baru dikonfirmasi.
- **FR-009**: Server sinkron (LAN dan jarak jauh) MUST baru berjalan setelah brankas dibuka sekali sejak aplikasi dijalankan.
- **FR-010**: Layar kunci MUST menjelaskan bahwa selama menunggu PIN: aturan baru belum terkirim, laporan dan SOS belum masuk ke dashboard, perangkat anak tetap menerapkan aturan terakhir, dan SMS SOS hanya terkirim bila nomor darurat diisi dan izin SMS ada.
- **FR-011**: Saat PIN dibuat atau data dipindahkan dan nomor darurat kosong, dashboard MUST menyarankan mengisinya.
- **FR-012**: Pemindahan MUST punya satu titik komit. Sebelum komit data lama sah; sesudahnya brankas sah. Data lama MUST baru dihapus setelah brankas dibaca ulang dan isinya sama.
- **FR-013**: Pemindahan MUST mempertahankan pairing, sidik sertifikat, dan isi basis data, termasuk data format JSON lama.
- **FR-014**: Versi lama yang dipasang kembali MUST NOT mengubah brankas atau basis data terenkripsi. Bila versi baru menemukan data versi lama di samping brankas yang sah, data itu MUST disimpan terenkripsi sebagai arsip bernama unik (arsip sebelumnya tidak ditimpa), disimpan paling lama 30 hari, dan ikut terhapus oleh tindakan hapus semua data, berkas terbukanya dihapus, dan orang tua diberi tahu.
- **FR-015**: Setelah komit, rahasia yang hilang dari brankas MUST menjadi galat; dashboard MUST NOT membuat kunci baru secara diam-diam.
- **FR-016**: Semua penulisan brankas MUST berurutan dalam satu proses dan atomik; perubahan yang bersamaan tidak boleh saling menghapus.
- **FR-017**: Teks antarmuka MUST berbahasa Indonesia untuk orang awam, memakai istilah antarmuka yang ada ("frasa sandi"), dan menyebut kode ini "kode pemulihan dashboard".
- **FR-018**: Rahasia, PIN, dan kode MUST NOT muncul di log, pesan galat, atau argumen proses.
- **FR-019**: Di basis data, pengenal catatan dan perangkat yang terbuka MUST berupa pengenal semu berkunci (HMAC-SHA256 dengan kunci di brankas) atau nama tetap tanpa data keluarga. Token, domain, dan koordinat hanya boleh ada di isi terenkripsi, dan isi catatan milik satu perangkat MUST memuat token-nya. Berlaku untuk semua jalur tulis: catatan baru, pemindahan, dan impor cadangan (pengenal semu domain, lokasi, dan pemakaian data selalu dihitung ulang dari isi; jenis lain yang sudah berpengenal semu dipertahankan).
- **FR-020**: Dashboard baru MUST membuat brankas hanya setelah kode pemulihan dikonfirmasi, dan menandainya komit hanya setelah basis datanya ada.
- **FR-021**: "Sumber aturan" adalah setiap berkas yang dimuat `sync.rs` dengan `load_rules`, ditambah `zones.json`, yang ikut dikirim di `/rules` dan MUST dimuat dengan cara yang sama. Sumber aturan yang rusak MUST tetap ditandai rusak di basis data baru, dan permintaan aturan dari perangkat anak MUST tetap dijawab gagal sampai orang tua menyimpan ulang aturan itu. Bila basis data lama tidak bisa dibuka atau migrasi mengembalikan galat, pemindahan MUST NOT komit. Saat pemindahan gagal (termasuk disk penuh), dashboard MUST menampilkan galat dengan tombol coba lagi, tidak menjalankan server sinkron, dan tidak mengubah data lama, selain migrasi JSON lama yang juga dilakukan versi lama. Berkas pairing, pelepasan, atau kunci yang tidak bisa dibaca juga menahan komit. Berkas rusak lain yang hanya dilewati migrasi tidak menahan komit: disimpan terenkripsi (dengan batas arsip FR-014) dan, bila catatan `state:<sumber>` belum ada, sumbernya ditandai rusak dengan catatan berisi objek yang gagal diurai, yang hilang saat disimpan ulang. Catatan yang sudah ada dan terbaca dipertahankan. Perilaku per berkas yang tidak ada atau rusak: tabel di data-model.md.
- **FR-022**: Pemindahan MUST mempertahankan pengaturan retensi, dan migrasi JSON lama MUST NOT berjalan lagi pada basis data baru.
- **FR-023**: Perilaku menurut keadaan aplikasi MUST sebagai berikut, tanpa menambah mode latar:
  - Layar terkunci, proses hidup, brankas sudah pernah dibuka: sinkron dan SOS tetap diterima, dan pemberitahuan sistem tetap tampil seperti sekarang.
  - Jendela ditutup: aplikasi berhenti (tidak ada proses latar), sehingga sinkron dan pemberitahuan berhenti; perangkat anak menyimpan antreannya. Jendela yang hanya diperkecil termasuk proses hidup.
  - Komputer dinyalakan ulang atau aplikasi baru dijalankan, PIN belum dimasukkan: tidak ada server, laporan, SOS, atau pemberitahuan di dashboard; jalur SMS SOS mengikuti FR-010.
- **FR-024**: Layar galat pemindahan MUST menyebut berkas penyebabnya dan menunjuk langkah di README: pulihkan berkas itu, pasang kembali versi lama (aman sebelum komit), atau mulai ulang manual beserta akibatnya.

## Key Entities

- **Brankas**: berkas berversi yang memuat kunci data terbungkus dan rahasia terenkripsi.
- **Kunci data**: 32 byte acak, hanya terbuka di memori.
- **Rahasia perangkat**: 32 byte acak di penyimpanan rahasia sistem operasi.
- **Kode pemulihan dashboard**: kode 128 bit yang dicatat orang tua.

## Success Criteria

- **SC-001**: Pencarian byte mentah di berkas aplikasi tidak menemukan satu pun token, kode, kunci, domain, atau koordinat uji.
- **SC-002**: Uji otomatis dengan kegagalan disuntikkan di setiap langkah pemindahan selalu berakhir dengan data lengkap dan pairing tetap.
- **SC-003**: Di Mac dan Windows milik maintainer, build rilis, dari menekan Buka sampai dashboard tampil di bawah 3 detik, tidak menghitung dialog sistem operasi.
- **SC-004**: 10 dari 10 uji lupa PIN dengan kode yang benar memulihkan data.

## Batas Perlindungan

- Dari salinan folder masih terlihat jenis catatan, jumlahnya, dan waktunya.
- Program di akun komputer yang sama selama aplikasi berjalan sesudah brankas dibuka (termasuk saat layar terkunci), atau yang bisa membaca penyimpanan rahasia akun itu, berada di luar perlindungan fitur ini. Akun terpisah untuk orang tua tetap disarankan.
- Mengganti PIN atau kode tidak mencabut salinan folder lama: salinan lama tetap bisa dibuka dengan PIN atau kode lama.
- Sisa teks terbuka versi lama bisa masih ada di cadangan sistem atau di sektor disk yang belum tertimpa.

## Tahap lanjutan: biometrik (di luar tasks spec ini)

Biometrik adalah bagian keputusan maintainer dan dikerjakan sebagai tahap terpisah setelah tahap ini. Format brankas sudah mengizinkannya (FR-002), sehingga tahap ini tidak diulang. Keputusan maintainer (2027-01-01, cmsg_016kTmogb9rJ9QiMZT9oyoNK16uNJcprSuHBgy5FR9wfDw): Mac memakai PIN dulu (tanpa Touch ID, karena akun Apple berbayar bertentangan dengan batasan konstitusi), dan Windows Hello tetap dibuat. Windows Hello menerima PIN Windows dan tidak bisa dibatasi ke biometrik saja, jadi siapa pun yang tahu PIN Windows akun itu bisa membuka dashboard.

Hal berikut masih terbuka dan diputuskan di spec tahap itu:

- Apakah biometrik boleh dipakai untuk mengganti PIN yang terlupa. Tujuan maintainer: memudahkan orang tua yang lupa PIN. Risikonya: di Windows, siapa pun yang tahu PIN Windows akun itu (misalnya anak) bisa memakainya untuk mengganti PIN dashboard. Sampai diputuskan, PIN yang terlupa hanya dipulihkan dengan kode pemulihan.

## Assumptions

- Dashboard di Android (peran orang tua) dan model C (spec 047) di luar cakupan.
- Ekspor terenkripsi yang ada tidak berubah.
- Banner SOS di layar kunci yang ada sekarang tidak diandalkan.

## Clarifications

### Session 2027-01-01 (keputusan teknis thread; koordinator dapat mengubahnya)

- Q: PIN pendek mudah ditebak bila hanya memakai Argon2id. → A: Gabungkan dengan rahasia perangkat (FR-003). Panjang minimum tidak diubah.
- Q: Kapan sinkron berjalan? → A: Setelah PIN pertama sejak dijalankan; kunci layar tidak menghentikannya.
- Q: Berkas mana yang boleh tetap terbuka? → A: Hanya daftar di FR-001.
- Q: PIN dan kode hilang? → A: Tidak ada tombol hapus di layar kunci; mulai ulang manual menurut README.
- Q: Apakah kunci data diganti saat PIN atau kode diganti? → A: Tidak; batasnya tertulis di Batas Perlindungan.
- Q: Rollback setelah komit? → A: Versi lama tidak bisa membaca brankas dan tidak mengubahnya; memasang versi baru lagi memulihkan semua (FR-014). Tidak ada jalan kembali ke berkas terbuka; batas ini diterima karena salinan cadangan terbuka bertentangan dengan tujuan fitur.
- Q: Hubungan dengan kode pemulihan data di spec 047? → A: Spec ini hanya mengatur kode dashboard. Spec 047 memakai kode yang sama atau mencatat alasannya sebelum implement; spec ini tidak mengubah spec 047.
- Q: Kode pemulihan lama (64 bit)? → A: Diganti kode baru saat pemindahan.
