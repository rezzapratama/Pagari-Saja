# Feature Specification: Pembatalan pairing dari perangkat anak

**Feature Branch**: cabang kerja spec 045 (dari cabang utama 6ddc0fe)

**Created**: 2026-12-29

**Status**: Draft

**Input**: User description: "Pembatalan pairing dari perangkat anak sebagai perbaikan kontrak aditif dari uji vivo. Alasan kegagalan sesi kamera dipisah ke spec 046."

## Clarifications

### Session 2026-12-29

- Q: Apakah pembatalan wajib memeriksa status pairing, selain jendela 600 detik? → A: Ya. Pembatalan hanya diterima bila pairing belum pernah menerima status dari perangkat anak.
- Q: Apa jawaban untuk permintaan pembatalan kedua, atau untuk pairing yang sudah tidak ada? → A: Ditolak sebagai tidak sah, dan daftar tidak berubah. Rincian kode ada di kontrak.
- Q: Bagaimana jika penyimpanan penanda status gagal? → A: Penanda disimpan ke disk dulu, baru diubah di memori. Bila penyimpanan gagal, state lama tetap utuh dan permintaan status itu dijawab gagal. Keputusan koordinator, 2026-12-29.
- Q: Apakah tidak ada pairing yang menerima status tanpa tersimpan? → A: Benar, karena status dianggap diterima hanya setelah penyimpanan berhasil. Perangkat anak yang menerima jawaban gagal mencoba lagi pada tick berikutnya (lihat FR-006). Keputusan koordinator, 2026-12-29.
- Q: Apakah kode galat untuk pairing yang sudah menerima status dipertahankan? → A: Ya. Kontrak ini aditif dan belum dirilis. Kode respons tetap; penjelasan untuk orang tua ada di panel dashboard orang tua (D-02).
- Q: Cabang mana yang dimaksud spec ini? → A: cabang kerja spec 045, dari cabang utama. Cabang lama spec 045 (PR 162) dibiarkan apa adanya.
- Q: Di mana rahasia pembatalan dikirim? → A: di dalam body permintaan, bukan di path URL. Path URL tercatat di log akses dan proxy, sehingga melanggar Prinsip IV. Keputusan agen, disetujui koordinator, 2026-12-30.
- Q: Apa urutan cek bila lebih dari satu syarat gagal? → A: kredensial dulu (ditolak sebagai tidak sah), lalu aturan pairing (ditolak karena lewat batas atau sudah menerima status).
- Q: Apa pemicu pembatalan dari perangkat anak? → A: tombol BATAL di dialog konfirmasi setelah pairing berhasil. Tidak ada pemicu lain.

### Session 2026-12-31

- Q: Di mana aturan pembatalan (jendela 600 detik, penanda status, release code, izin orang tua, urutan komit) ditempatkan? → A: Fungsi murni di inti bersama (modul inti), adaptor dashboard orang tua hanya adaptor. Keputusan Rezza 2026-12-31 (pilihan B).
- Q: Apa yang terjadi bila pairing punya izin orang tua (izin orang tua aktif)? → A: Ditolak 409, pairing dan grant tidak berubah, dilepas lewat aplikasi orang tua yang memegangnya. Keputusan koordinator 2026-12-31 (HI-01, opsi A).
- Q: Bagaimana urutan pembatalan agar tidak ada titik tidak atomik? → A: Catatan audit percobaan dicatat sebelum komit, daftar pairing disimpan sebagai satu-satunya titik komit, lalu catatan audit sukses dan penghapusan aturan dilakukan setelah komit, tanpa rollback. Keputusan koordinator 2026-12-31 (HI-02, HI-03).
- Q: Bagaimana pesan untuk orang tua bila pembatalan gagal? → A: Pesan Indonesia yang tidak mengandaikan desktop: "lewat aplikasi orang tua yang memegangnya". Keputusan koordinator 2026-12-31.
- Q: Bagaimana pemisahan PR? → A: PR-1 jawaban gagal permintaan status dan versi protokol, PR-2 pembatalan pairing dan pembersihan aturan (ME-04). Keputusan koordinator 2026-12-31.
- Q: Bagaimana perangkat anak tanpa pin sertifikat dan pembatalan dengan kredensial salah? → A: Tanpa pin sertifikat tidak ada pengiriman, galat ke penyimpanan galat terakhir, pesan AMB-1. Kredensial salah (401) memakai penghitung terpisah dari permintaan pairing, dengan ambang 5 kegagalan per sumber dan kunci 60 detik (ambang dan lama kunci sama dengan permintaan pairing), tetapi memakai penghitung sendiri dan tidak berbagi dengan permintaan pairing (F04). Keputusan koordinator 2026-12-31 (AM-06, AM-07).
- Q: Apakah penghapusan aturan setelah komit melanggar atomisitas Prinsip IX? → A: Ya, untuk penghapusan aturan. Komit tunggal adalah simpan daftar pairing; penghapusan aturan setelah itu adalah selisih yang dicatat di Complexity Tracking dan disetujui Rezza sebagai catatan nomor 2 (lihat Q berikut). Aturan yatim tidak berlaku dan dibuktikan uji titik gagal dan uji pasangan ulang. Keputusan koordinator 2026-12-31 (K-1).
- Q: Apakah perangkat anak versi lama aman saat permintaan status menjawab 500? → A: Ya. Jawaban non-2xx dianggap galat, dicoba lagi pada tick berikutnya, tanpa kehilangan data (sinkron perangkat anak baris 179 dan 366; uji sinkron perangkat anak). Keputusan koordinator 2026-12-31 (K-2).
- Q: Kode galat untuk izin orang tua? → A: Kode baru kode galat izin orang tua dengan 409. Keputusan koordinator 2026-12-31 (K-3).
- Q: Pesan saat dialog ditutup paksa? → A: Pesan netral: "Pairing masih aktif. Lepas lewat aplikasi orang tua bila tidak diinginkan." Keputusan koordinator 2026-12-31 (K-4).
- Q: Bila catatan audit sukses gagal dicatat, berapa baris log? → A: Satu baris akhir gabungan, tanpa baris galat terpisah (F-04). Keputusan koordinator 2026-12-31 (K-5).
- Q: Kode respons berbahasa Inggris? → A: Diterima sesuai Batasan Teknis. Pesan untuk orang tua tetap Indonesia. Keputusan koordinator 2026-12-31 (K-6).
- Q: Bila dashboard orang tua gagal menyimpan status, apa yang terjadi pada perangkat anak versi lama? → A: perangkat anak menerima jawaban gagal, mencoba lagi otomatis, dan datanya tidak hilang. Bila ada SOS tertunda, SMS cadangan ikut terkirim; pengecualian ini dicatat. Keputusan Rezza 2026-12-31 (opsi A, lewat koordinator).
- Q: Kapan pembatalan pairing dianggap selesai? → A: Begitu penghapusan pairing tersimpan. Aturan lama di perangkat anak dibersihkan sesudahnya, diulang bila gagal, dan tidak berlaku lagi. Keputusan Rezza 2026-12-31 (opsi A, lewat koordinator).
- Q: Apakah perangkat anak tanpa release code tetap mengirim permintaan pembatalan? → A: Ya. Aturan release code kosong hanya di inti (jawaban 401). Pemeriksaan pin sertifikat tetap di sisi perangkat anak sebagai guard transport. Permintaan dari perangkat tanpa release code ikut penghitung lockout per sumber, dan BATAL dipicu sekali per pairing. Keputusan koordinator 2026-12-31 (F-01 putaran 16, Prinsip I).
- Q: Apakah catatan audit percobaan yang sudah tercatat dihapus bila komit pairing gagal? → A: Tidak. Audit mencatat percobaan, bukan state pairing. State pairing tetap utuh (uji T013d). Keputusan koordinator 2026-12-31 (F12).
- Q: Apakah berkas Inggris dan berkas Melayu untuk pesan gagal pembatalan memakai teks yang sama? → A: Tidak. Kedua berkas memakai terjemahan, sesuai pola teks pembatalan yang sudah ada. Teks Indonesia hanya di berkas default. Terjemahan di T026b. Keputusan koordinator 2026-12-31 (F16).
- Q: Apa jalur migrasi perangkat anak versi lama? → A: Jalur migrasi eksplisit: perangkat versi lama menerima 500 dari permintaan status saat penanda gagal disimpan, mencoba lagi pada tick berikutnya, dan datanya tidak hilang. Bila ada SOS tertunda, SMS cadangan ikut terkirim, dan pengecualian ini dicatat di Complexity Tracking. Rujukan persetujuan Rezza: cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA. Keputusan koordinator 2026-12-31 (F-02, opsi A).
- Q: Apakah pembersihan aturan setelah simpan pairing melanggar atomisitas Prinsip IX? → A: Ini catatan nomor 2 yang disetujui Rezza (cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA): pembatalan selesai begitu penghapusan pairing tersimpan, lalu aturan dibersihkan dan diulang bila gagal. Selisih dari Prinsip IX: pembersihan aturan adalah perubahan state kedua dan tidak atomik dengan komit pertama. Selisih ini dicatat di Complexity Tracking; tidak ada persetujuan di luar catatan nomor 2 (F-03).
- Q: Apa yang terjadi bila perangkat yang sudah terpasang dipasangkan ulang lalu BATAL ditekan? → A: Pairing ulang menambah entri baru dan tidak menghapus entri lama. BATAL hanya mencocokkan token dan release code entri itu, sehingga pairing lama yang masih sah tidak terpengaruh. Pairing lama tetap ada di dashboard sampai dihapus manual; perangkat anak hanya menyimpan token terbaru. Keputusan koordinator 2026-12-31 (tes T037).
- Q: Apakah status pertama bisa terkirim sebelum BATAL pada pairing pertama? → A: Tidak. Token baru disimpan ke preferensi hanya setelah dialog disetujui, dan jalur kirim status membaca token dari preferensi. Keputusan koordinator 2026-12-31 (tes T038).


## User Scenarios & Testing *(mandatory)*

### User Story 1 - Batalkan pairing yang salah (Priority: P1)

Orang tua memasangkan perangkat anak dari dashboard orang tua. Setelah pairing berhasil, perangkat anak menampilkan dialog konfirmasi dan orang tua menekan BATAL karena alamat dashboard orang tua tidak dikenali. Perangkat itu harus hilang dari daftar dashboard orang tua, sehingga dashboard orang tua tidak menyimpan kepercayaan pada pairing yang dibatalkan.

**Why this priority**: Pairing yang dibatalkan tetapi masih tersimpan di dashboard orang tua memberi akses kepada dashboard orang tua yang tidak disetujui orang tua. Ini risiko keamanan paling tinggi.

**Independent Test**: Pasangkan perangkat anak, tekan BATAL di dialog konfirmasi, lalu periksa bahwa perangkat tidak ada di daftar dashboard orang tua dan dashboard orang tua menolak permintaan memakai token itu.

**Acceptance Scenarios**:

1. **Given** pairing baru berhasil dalam 600 detik terakhir dan belum pernah menerima status, **When** perangkat anak mengirim permintaan pembatalan dengan token dan release code yang cocok, **Then** dashboard orang tua menghapus pairing itu dan menjawab berhasil.
2. **Given** pairing baru, **When** permintaan pembatalan dikirim tanpa release code atau dengan release code yang salah, **Then** dashboard orang tua menolak dan pairing tetap ada.
3. **Given** pairing yang sudah lebih dari 600 detik, **When** permintaan pembatalan dikirim dengan kredensial yang benar, **Then** dashboard orang tua menolak dan pairing tetap ada.
4. **Given** dua perangkat dipasangkan, **When** satu perangkat membatalkan dirinya sendiri, **Then** perangkat lain tidak berubah.
5. **Given** pairing baru yang sudah menerima status dari perangkat anak, **When** permintaan pembatalan dikirim, **Then** dashboard orang tua menolak karena pairing itu sudah berjalan normal.
6. **Given** permintaan status pertama gagal disimpan, **When** perangkat anak mencoba lagi pada tick berikutnya dan kali ini tersimpan, **Then** permintaan pembatalan berikutnya ditolak karena pairing sudah menerima status.

### User Story 2 - Perangkat anak dan dashboard orang tua versi lama tetap bekerja (Priority: P1)

Tidak semua perangkat anak dan dashboard orang tua diperbarui bersamaan. Perangkat anak versi lama harus tetap bisa dipasangkan dan mengirim status.

**Why this priority**: Memutus perangkat anak yang sudah terpasang akan membuat anak tidak terlindungi.

**Independent Test**: Perangkat anak versi lama yang tidak tahu permintaan pembatalan tetap dipasangkan dan mengirim status ke dashboard orang tua baru.

**Acceptance Scenarios**:

1. **Given** perangkat anak versi lama yang tidak tahu permintaan pembatalan, **When** pairing dibuat, **Then** pairing berjalan seperti sebelumnya.
2. **Given** pairing yang disimpan sebelum fitur ini ada, **When** dashboard orang tua membaca datanya, **Then** pairing itu tetap terbaca dengan penanda status belum diset.

### Edge Cases

- Perangkat anak menekan BATAL tetapi jaringan putus: pairing tetap ada di dashboard orang tua sampai orang tua menghapusnya manual lewat tombol hapus pairing yang sudah ada di dashboard orang tua. Ini diterima sebagai risiko residual (lihat plan.md, Catatan Risiko Residual).
- BATAL ditekan setelah 600 detik sejak pairing: dashboard orang tua menolak (409), pairing tetap ada, dan perangkat anak tidak menyimpan token. Pairing itu tinggal di dashboard orang tua dan dihapus manual lewat tombol hapus pairing yang sudah ada. Ini risiko residual yang dicatat di plan.md. Keputusan koordinator, 2026-12-29: risiko ini diterima (opsi A).
- Pembatalan ditolak atau gagal: perangkat anak tidak menampilkan "Pairing dibatalkan". Perangkat anak menampilkan pesan Indonesia bahwa pembatalan belum berhasil dan pairing perlu dihapus dari dashboard orang tua (AMB-1, keputusan koordinator 2026-12-29). Teks persis: "Pembatalan belum berhasil. Pairing masih aktif. Coba lagi, atau lepas pairing lewat aplikasi orang tua yang memegangnya." (A-3). Teks dashboard orang tua untuk 401: "Pembatalan belum berhasil. Pairing tidak diubah." (M8-01).
- Pembersihan aturan yatim saat dashboard orang tua dimuat (R9-01, R9-13): hanya dijalankan bila daftar pairing terbaca dan terurai, dan aturan per perangkat tidak rusak. Bila salah satunya rusak, pembersihan dilewati dan aturan tetap ada. Fungsi hapus bernama penghapusan aturan per perangkat di modul sinkronisasi, dipanggil dari tahap pemuatan awal di berkas inisialisasi setelah kedua state dimuat.
- Perangkat anak tanpa release code (pasangan dashboard orang tua lama, R9-14): permintaan tetap dikirim tanpa release code. Dashboard orang tua menjawab 401 kode galat kredensial dan pairing tetap ada. Aturan release code kosong hanya di inti (Prinsip I). Perangkat anak mencatat galat ke penyimpanan galat terakhir dan menampilkan pesan AMB-1.
- Batas body pembatalan (R9-15): sama dengan 1 MiB yang dipakai permintaan pairing dan permintaan status.
- Correlation ID pembatalan (A8-01, keputusan koordinator 2026-12-31): dibuat dashboard orang tua untuk setiap permintaan pembatalan sebagai 16 karakter hex huruf kecil acak. Dikembalikan di header respons tanda pengenal permintaan dan muncul di baris log sebagai tanda pengenal permintaan. Tidak pernah diturunkan dari token atau kode pembatalan. Tidak mengubah protokol permintaan status atau permintaan pairing. Nama tanpa rujukan kode lama, karena repo belum punya Correlation ID.
- Di perangkat anak, satu galat pembatalan menghasilkan tepat satu panggilan catatan log dan satu pencatatan galat terakhir (A8-03). Yang dihitung sebagai baris log adalah panggilan catatan log itu.
- ID dokumen seperti C-*, H-*, M-*, L-*, A-*, dan AMB-* adalah label peninjauan. Label itu tidak dipakai di produk dan tidak perlu didefinisikan di kode (A8-01).
- Teks dan nilai yang ditetapkan (A-1 sampai A-4): 409 dashboard orang tua menampilkan "Pairing ini sudah terlalu lama atau sudah menerima status. Lepas pairing lewat aplikasi orang tua yang memegangnya."; 500 kode galat pembatalan tidak tersimpan menampilkan "Pembatalan belum tersimpan. Pairing masih ada. Coba lagi."; ID pembatalan adalah 16 karakter hex acak yang dibuat dashboard orang tua; batas body 1 MiB; timeout fungsi pembatalan 5000 ms seperti pairing; teks sukses di perangkat anak tetap "Pairing dibatalkan."
- Dialog ditutup paksa setelah pairing dibuat: pairing tetap ada di dashboard orang tua dan perangkat anak tidak memanggil pembatalan. Risiko residual yang sama dengan BATAL setelah 600 detik (keputusan koordinator 2026-12-29, opsi A, M-5).
- Pairing lama tanpa release code tidak bisa dibatalkan dari perangkat anak. Penghapusannya juga lewat tombol hapus pairing di dashboard orang tua.
- Release code kosong (perangkat lama yang dipasangkan sebelum release code ada): pembatalan ditolak.
- Permintaan pembatalan dikirim dua kali: permintaan kedua ditolak sebagai tidak sah dan tidak mengubah daftar.
- Penyimpanan penanda status gagal saat permintaan status diterima: permintaan itu dijawab gagal, state lama utuh, dan perangkat anak mencoba lagi.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dashboard orang tua MUST menyediakan permintaan pembatalan pairing yang menerima token dan release code di dalam body permintaan, bukan di path URL, agar rahasia tidak tercatat di log akses (Prinsip IV). Bentuk permintaan ada di kontrak.
- **FR-002**: Dashboard orang tua MUST menghapus pairing hanya bila token dan release code cocok dengan pairing yang sama, release code tidak kosong, pairing dibuat tidak lebih dari 600 detik yang lalu, dan pairing itu belum pernah menerima status dari perangkat anak. Jawaban untuk permintaan yang tidak memenuhi syarat sesuai kontrak.
- **FR-003**: Penanda "sudah menerima status" MUST disimpan bersama data pairing dan tahan restart. Penanda diset saat permintaan status pertama diterima dengan token yang valid. Urutannya MUST: (1) cek token, (2) simpan data pairing dengan penanda ke disk sebelum state lain dari permintaan status itu diubah, (3) bila berhasil, ubah penanda dan state di memori, lalu jawab sukses. Bila penyimpanan gagal, penanda dan seluruh state lain (usage, lokasi, komunikasi, SOS, keyword alert, kunjungan domain, zona, audit) MUST tetap seperti semula, dan permintaan itu dijawab gagal sesuai kontrak. Dengan begitu tidak ada status yang dianggap diterima tanpa tersimpan.
- **FR-004**: Dashboard orang tua MUST tidak mengubah perangkat lain saat satu pembatalan diproses. Urutan MUST: (1) cek token, release code, jendela waktu, dan penanda status (FR-002); (2) bila pairing punya izin orang tua (izin orang tua aktif), tolak 409 dan jangan ubah apa pun (HI-01, opsi A); (3) catat audit aksi catatan audit percobaan (permintaan diterima); bila gagal, jawab 500 kode galat pembatalan tidak tersimpan dan pairing tetap utuh; (4) simpan daftar pairing tanpa token. Simpan ini adalah satu-satunya titik komit. Bila gagal, catat galat tanpa token, jawab 500, dan pairing tetap utuh; (5) setelah komit, catat audit aksi catatan audit sukses. Bila gagal, pembatalan tetap sah, galat masuk log dengan Correlation ID; (6) hapus aturan per perangkat untuk token itu dengan simpan terpisah. Bila gagal, pembatalan tetap sah, galat dicatat tanpa token, dan aturan yatim tidak berlaku karena token sudah tidak dikenal, lalu dibersihkan saat dashboard orang tua dimuat. Tidak ada pemulihan (rollback) daftar pairing. Setiap titik gagal MUST punya tes otomatis. Aturan yatim tidak pernah berlaku untuk token yang dibatalkan.
- **FR-005**: Perangkat anak MUST memanggil pembatalan saat orang tua menekan BATAL setelah pairing berhasil, lewat koneksi yang dipin ke sertifikat pairing.
- **FR-006**: Perangkat anak yang menerima jawaban gagal untuk permintaan status (lihat FR-003) MUST mencoba lagi pada tick berikutnya, sesuai perilaku pengiriman status yang sudah ada. Pairing dan token di perangkat anak tidak berubah. Penolakan pembatalan tidak bergantung pada perangkat anak, karena penanda disimpan di dashboard orang tua (FR-003).
- **FR-007**: Dashboard orang tua MUST menyimpan penanda status bersama data pairing yang sudah ada. Data lama tanpa penanda MUST tetap terbaca dengan penanda belum diset.
- **FR-008**: Setiap permintaan pembatalan MUST menghasilkan tanda pengenal permintaan (Correlation ID) yang dibuat dashboard orang tua sendiri (perangkat anak tidak mengirim ID), dikembalikan kepada pemanggil, dan dicatat di tepat satu baris log untuk permintaan itu.
- **FR-009**: Galat MUST tidak ditelan diam-diam. Setiap jalur galat pembatalan MUST menghasilkan kode tetap (lihat kontrak) dan tepat satu baris log, dan tidak boleh berakhir pada blok kosong.
- **FR-010**: Log MUST tidak memuat token, release code, PIN, atau data anak. Log hanya memuat tanda pengenal permintaan, nama peristiwa, dan kode hasil. Setiap permintaan pembatalan menghasilkan tepat satu baris log, termasuk saat penyimpanan gagal. Field kode hasil berisi salah satu kode dari kontrak: kode sukses, kode kredensial, kode terlalu lama, kode galat izin orang tua, kode galat pembatalan tidak tersimpan, kode galat pembersihan aturan, kode galat status tidak tersimpan, atau kode terkunci sementara. Sukses juga menghasilkan satu baris. Catatan audit hanya memuat aksi pembatalan (percobaan dan sukses) tanpa rahasia (FR-004), dan bukan pengganti baris log.

### Key Entities

- **Pairing baru**: pasangan token dan release code yang dibuat saat pairing berhasil, dengan waktu pembuatan dan penanda status-sudah-diterima.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pembatalan yang sah menghapus perangkat dari daftar dashboard orang tua dalam satu permintaan.
- **SC-002**: Semua permintaan pembatalan yang tidak sah (kredensial salah, pairing lama, pairing sudah berjalan, release code kosong) ditolak tanpa mengubah daftar.
- **SC-003**: Perangkat anak versi lama tetap berhasil dipasangkan dan mengirim status tanpa perubahan perilaku pada jalur sukses, diuji di kedua arah. Pada jalur penyimpanan gagal, perilaku mengikuti D-04 (A8-04).
- **SC-004**: Setiap permintaan POST pembatalan (GET tidak termasuk, A-1) menghasilkan tepat satu baris log beriringan tanda pengenal permintaan, dan tidak ada baris log yang memuat token atau release code.
- **SC-005**: Setiap permintaan status yang gagal disimpan dijawab gagal dan tidak mengubah penanda di memori.

## Assumptions

- Dashboard orang tua dan perangkat anak berada di jaringan lokal yang sama selama pairing.
- Perangkat anak yang dipasangkan sebelum fitur ini dibuat tidak memiliki release code dan tidak bisa membatalkan pairing lewat permintaan ini.
- Pemeriksaan "belum menerima status" memakai penanda yang disimpan di data pairing (FR-003), dan catatan status di memori diperiksa sebagai pengaman tambahan.
- "Terpasang" di perangkat anak berarti token tersimpan di preferensi aplikasi. Di jalur BATAL, token belum disimpan (preferensi ditulis setelah persetujuan), sehingga keadaan "terpasang" tidak berubah oleh pembatalan, baik berhasil maupun gagal. Dijaga tes T038.
- Tiga rincian pembatalan (penanda pernah-melapor yang melarang pembatalan sendiri setelah perangkat anak pernah melapor, kode pembatalan di isi permintaan, dan simpan ke disk sebelum dianggap berhasil) disetujui Rezza lewat kartu keputusan, 2026-12-31 03:12:06Z, sebagai bagian dari persetujuan pembatalan pairing.
- Jawaban sukses permintaan status memuat versi protokol status 2 (keputusan Rezza 2026-12-31, "Tambah versi protokol", Prinsip X). Dashboard orang tua lama tanpa field ini dianggap versi 1.
- Penyimpanan penanda yang gagal menjawab gagal untuk semua perangkat anak, termasuk efek SMS SOS tertunda seperti dijelaskan di plan.md. Keputusan Rezza, 2026-12-29, opsi A.
- Permintaan yang ditolak sebelum diproses (bukan pembatalan, body terlalu besar, panjang tidak diketahui) berada di luar "permintaan pembatalan" dan tidak wajib punya tanda pengenal atau baris log.
- Permintaan pembatalan baru disetujui maintainer Rezza (Prinsip XI, 2026-12-29), hanya untuk permintaan ini. Rencana rollback ada di plan.md.
- "Tick berikutnya" berarti interval sinkronisasi yang sudah ada di perangkat anak. Tidak ada batas percobaan ulang tambahan.
- Uji di perangkat nyata sebagai bukti dunia nyata dilakukan terpisah dan tidak termasuk spec ini.
- Fondasi tanda pengenal permintaan dan logging terstruktur untuk seluruh repo belum ada. Spec ini hanya menerapkannya pada alur pembatalan. Penerapan ke alur lain dicatat sebagai spec terpisah.
- Alasan kegagalan sesi kamera dipisah ke spec 046.

- Keputusan koordinator 2026-12-31 (bukan persetujuan Rezza): pairing dengan izin orang tua ditolak 409 dan hanya bisa dilepas lewat aplikasi orang tua yang memegangnya (HI-01, opsi A). Pesan 409 memberi tahu orang tua untuk melepas pairing lewat aplikasi orang tua yang memegangnya.
- Daftar pairing hilang, kosong, atau tidak terurai (AM-01): pembersihan aturan yatim dilewati, dan kejadian itu dicatat tanpa token.
- Penambahan field penanda pernah-melapor diuji dengan uji naik-versi T005 (berkas lama dibuka, disimpan ulang, lalu dibuka lagi; arah rollback di T005c). Field baru bernilai salah bila tidak ada di berkas lama. Status protokol di jawaban permintaan status tidak mengubah berkas data (AM-03).
- Release code (F-21): kode rahasia yang dibuat dashboard orang tua saat pairing dibuat dan diserahkan ke perangkat anak. Bentuk dan panjangnya mengikuti kode yang sudah ada; 045 tidak mengubahnya.
- Istilah (F-19): "pembatalan" hanya berlaku dalam 600 detik sejak pairing dan tidak menandai pairing pernah berjalan. Setelah itu berlaku "pelepasan" (glosarium) lewat tombol hapus pairing di dashboard orang tua. Istilah "unpair" dan "hapus perangkat" tidak dipakai.
- Lockout permintaan pembatalan (F-04): saat terkunci, jawaban memakai kode terkunci sementara seperti permintaan pairing. Sumber adalah alamat IP pemanggil. Penghitung 5 kegagalan, kunci 60 detik, dan reset setelah kunci berakhir (T013h).
- Kunci izin orang tua (K-3): izin orang tua aktif (tanpa tanda waktu pencabutan) dengan id orang tua sama dengan id anak perangkat. Grant yang sudah dicabut tidak dihitung. Kode galat izin orang tua (409).
- Dashboard orang tua hanya berbahasa Indonesia untuk pesan pembatalan (D-02). Tidak ada varian Inggris di kamus teks dashboard orang tua (AM-05). Teks Android untuk berkas Inggris dan Melayu mengikuti pola teks pembatalan yang sudah ada.
- Permintaan pembatalan dengan token atau code salah (401) memakai penghitung terpisah dari permintaan pairing, sehingga percobaan yang salah tidak bisa mengunci pairing baru (AM-06, saran koordinator).
- Perangkat anak tanpa pin sertifikat tidak mengirim pembatalan, mencatat galat ke penyimpanan galat terakhir, dan menampilkan pesan AMB-1 (AM-07).
- Jam mundur (waktu sekarang lebih kecil dari waktu pairing) dihitung dengan pengurangan jenuh, sehingga umur pairing nol (ME-01).
- Gagal menyimpan penanda status di dashboard orang tua menghasilkan tepat satu baris log dan mengisi galat terakhir dengan kode galat status tidak tersimpan (ME-02).
- Bila catatan audit sukses gagal dicatat, hanya satu baris akhir gabungan (F-04) yang masuk log, tanpa baris galat terpisah, dan pembatalan tetap sah (K-5). Ini sesuai SC-004.
- Dialog BATAL hanya dipakai untuk pairing anak. Pairing orang tua tidak menampilkan BATAL (AMB-06, asumsi yang perlu dicek di uji vivo).
- Kode respons berbahasa Inggris diterima sebagai bentuk teknis (K-6). Pesan untuk orang tua tetap Indonesia.
- Satu permintaan pembatalan menghasilkan satu baris log akhir dengan field hasil gabungan (F-04, D-4 opsi a, keputusan koordinator 2026-12-31). Ini menjaga SC-004.
- Lockout berlaku untuk permintaan pembatalan dengan penghitung terpisah dari permintaan pairing (A-4, D-7 opsi a, keputusan koordinator 2026-12-31; saran koordinator).
- Teks 409 kode galat izin orang tua memakai kalimat di T027a (F-09, D-9 opsi a, keputusan koordinator 2026-12-31).
