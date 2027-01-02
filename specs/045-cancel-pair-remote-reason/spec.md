# Feature Specification: Pembatalan pairing dari perangkat anak

**Feature Branch**: `claude/spec-045-ulang` (dari `origin/main` 6ddc0fe)

**Created**: 2026-12-29

**Status**: Draft

**Input**: User description: "Pembatalan pairing dari perangkat anak sebagai perbaikan kontrak aditif dari uji vivo. Alasan kegagalan sesi kamera dipisah ke spec 046."

## Clarifications

### Session 2026-12-29

- Q: Apakah pembatalan wajib memeriksa status pairing, selain jendela 600 detik? → A: Ya. Pembatalan hanya diterima bila pairing belum pernah menerima status dari perangkat anak.
- Q: Apa jawaban untuk permintaan pembatalan kedua, atau untuk pairing yang sudah tidak ada? → A: Ditolak sebagai tidak sah, dan daftar tidak berubah. Rincian kode ada di kontrak.
- Q: Bagaimana jika penyimpanan penanda status gagal? → A: Penanda disimpan ke disk dulu, baru diubah di memori. Bila penyimpanan gagal, state lama tetap utuh dan permintaan status itu dijawab gagal. Keputusan koordinator, 2026-12-29.
- Q: Apakah tidak ada pairing yang menerima status tanpa tersimpan? → A: Benar, karena status dianggap diterima hanya setelah penyimpanan berhasil. Perangkat anak yang menerima jawaban gagal mencoba lagi pada tick berikutnya (lihat FR-006). Keputusan koordinator, 2026-12-29.
- Q: Cabang mana yang dimaksud spec ini? → A: `claude/spec-045-ulang`, dari `origin/main`. Cabang lama spec 045 (PR 162) dibiarkan apa adanya.
- Q: Di mana rahasia pembatalan dikirim? → A: di dalam isi permintaan, bukan di alamat yang tercatat di log akses dan proxy, sehingga melanggar Prinsip IV. Keputusan agen, disetujui koordinator, 2026-12-30.
- Q: Apa urutan cek bila lebih dari satu syarat gagal? → A: kredensial dulu (ditolak sebagai tidak sah), lalu aturan pairing (ditolak karena lewat batas atau sudah menerima status).
- Q: Apa pemicu pembatalan dari perangkat anak? → A: tombol BATAL di dialog konfirmasi setelah pairing berhasil. Tidak ada pemicu lain.

### Session 2026-12-31

- Q: Di mana aturan pembatalan (jendela 600 detik, penanda status, kode pembatalan, izin orang tua, urutan komit) ditempatkan? → A: Fungsi murni di inti bersama (modul inti), adaptor dashboard orang tua hanya adaptor. Keputusan Rezza 2026-12-31 (pilihan B).
- Q: Apa yang terjadi bila pairing punya izin orang tua (izin orang tua aktif)? → A: Ditolak karena ada izin orang tua aktif, pairing dan grant tidak berubah, dilepas lewat aplikasi orang tua yang memegangnya. Keputusan koordinator 2026-12-31 (HI-01, opsi A).
- Q: Bagaimana urutan pembatalan agar tidak ada titik tidak atomik? → A: Daftar pairing disimpan sebagai satu-satunya titik komit. Catatan audit sukses ditulis setelah komit. Tidak ada catatan audit untuk percobaan yang gagal, dan tidak ada rollback. Keputusan koordinator 2026-12-31, opsi B, menggantikan keputusan sebelumnya tentang audit saat komit gagal.
- [Sebagian digantikan D5, 2027-01-01: tidak ada panel pesan di dashboard. Pesan di HP tetap, lihat T026b.] Q: Bagaimana pesan untuk orang tua bila pembatalan gagal? → A: Pesan Indonesia yang tidak mengandaikan desktop: "lewat aplikasi orang tua yang memegangnya". Keputusan koordinator 2026-12-31.
- Q: Bagaimana perangkat anak tanpa pin sertifikat dan pembatalan dengan kredensial salah? → A: Tanpa pin sertifikat tidak ada pengiriman, galat ke penyimpanan galat terakhir, pesan AMB-1. Kredensial salah (ditolak sebagai tidak sah) memakai penghitung terpisah dari permintaan pairing, dengan ambang 5 kegagalan per sumber dan kunci 60 detik (ambang dan lama kunci sama dengan permintaan pairing), tetapi memakai penghitung sendiri dan tidak berbagi dengan permintaan pairing. Keputusan koordinator 2026-12-31 (AM-06, AM-07).
- Q: Apakah penghapusan aturan setelah komit melanggar atomisitas Prinsip IX? → A: Ya, untuk penghapusan aturan. Komit tunggal adalah simpan daftar pairing; penghapusan aturan setelah itu adalah selisih yang dicatat di Complexity Tracking dan disetujui Rezza sebagai catatan nomor 2 (lihat Q berikut). Aturan yatim tidak berlaku dan dibuktikan uji titik gagal dan uji pasangan ulang. Keputusan koordinator 2026-12-31.
- Q: Apakah perangkat anak versi lama aman saat permintaan status gagal disimpan? → A: Ya. Jawaban non-2xx dianggap galat, dicoba lagi pada tick berikutnya, tanpa kehilangan data (sinkron perangkat anak di klien sinkron Android; permintaan status dan dua alamat utang lama di plan.md, Prinsip IV; uji sinkron perangkat anak). Keputusan koordinator 2026-12-31.
- Q: Kode galat untuk izin orang tua? → A: Kode galat baru khusus izin orang tua. Keputusan koordinator 2026-12-31.
- Q: Pesan saat dialog ditutup paksa? → A: Pesan netral: "Pairing masih aktif. Lepas lewat aplikasi orang tua bila tidak diinginkan." Keputusan koordinator 2026-12-31.
- Q: Bila komit berhasil tetapi penulisan catatan audit sukses gagal, apa yang terjadi? → A: Pembatalan tetap berhasil (dijawab sukses), daftar tetap tanpa perangkat itu, dan hanya satu baris akhir gabungan dengan penanda audit gagal yang masuk log, tanpa baris galat terpisah. Tes tugas terkait. Keputusan koordinator 2026-12-31.
- Q: Kode respons berbahasa Inggris? → A: Diterima sebagai pengenal API. Pesan untuk orang tua tetap Indonesia dan menyebut kondisi gagal. Kode mesin tidak menggantikan pesan. Keputusan koordinator 2026-12-31.
- Q: Bila dashboard orang tua gagal menyimpan status, apa yang terjadi pada perangkat anak versi lama? → A: perangkat anak menerima jawaban gagal, mencoba lagi otomatis, dan datanya tidak hilang. Bila ada SOS tertunda, SMS cadangan ikut terkirim; pengecualian ini dicatat. Keputusan Rezza 2026-12-31 (opsi A, lewat koordinator).
- Q: Kapan pembatalan pairing dianggap selesai? → A: Begitu penghapusan pairing tersimpan. Aturan lama milik HP yang tersimpan di dasbor dibersihkan sesudahnya, diulang saat dashboard dimuat berikutnya bila gagal (tidak ada percobaan langsung), dan tidak berlaku lagi. Pembersihan data di HP anak tidak termasuk (K3, koordinator 2027-01-01). Keputusan Rezza 2026-12-31 (opsi A, lewat koordinator).
- Q: Apakah perangkat anak tanpa kode pembatalan tetap mengirim permintaan pembatalan? → A: Ya. Aturan kode pembatalan kosong hanya di inti (ditolak sebagai tidak sah). Pemeriksaan pin sertifikat tetap di sisi perangkat anak sebagai guard transport. Permintaan dari perangkat tanpa kode pembatalan ikut penghitung lockout per sumber, dan BATAL dipicu sekali per pairing. Keputusan koordinator 2026-12-31 (F-01 putaran 16, Prinsip I).
- Q: Apakah pembatalan yang gagal saat komit dicatat di audit? → A: Tidak. Catatan audit hanya ditulis setelah komit berhasil. Kegagalan komit tercatat di satu baris log dengan tanda pengenal permintaan, tanpa rahasia, dan state pairing tetap utuh (uji tugas terkait). Keputusan koordinator 2026-12-31, opsi B.
- Q: Apakah berkas Inggris dan berkas Melayu untuk pesan gagal pembatalan memakai teks yang sama? → A: Tidak. Tidak. Hanya berkas default Indonesia yang memuat teks pesan gagal pembatalan; tidak ada berkas en atau ms untuk teks itu (Prinsip IX). Keputusan koordinator 2026-12-31, dikunci ulang 2027-01-02.
- Q: Apa jalur migrasi perangkat anak versi lama? → A: Jalur migrasi eksplisit: perangkat versi lama menerima jawaban gagal dari permintaan status saat penanda gagal disimpan, mencoba lagi pada tick berikutnya, dan datanya tidak hilang. Bila ada SOS tertunda, SMS cadangan ikut terkirim, dan pengecualian ini dicatat di Complexity Tracking. Rujukan persetujuan per keputusan (H6, koordinator 2026-12-31): butir 1 pesan cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc, disetujui lewat cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA (2026-12-31). Keputusan koordinator 2026-12-31 (F-02, opsi A).
- Q: Apakah pembersihan aturan setelah simpan pairing melanggar atomisitas Prinsip IX? → A: Ini catatan nomor 2. Rujukan persetujuan per keputusan (H6, koordinator 2026-12-31): butir 2 pesan cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc, disetujui lewat cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA. Persetujuan itu tidak mencakup merge. Pembatalan adalah satu operasi atomik, dan pembersihan aturan adalah operasi terpisah yang bisa diulang.
- Q: Apa yang terjadi bila perangkat yang sudah terpasang dipasangkan ulang lalu BATAL ditekan? → A: Pairing ulang menambah entri baru dan tidak menghapus entri lama. BATAL hanya mencocokkan token dan kode pembatalan entri itu, sehingga pairing lama yang masih sah tidak terpengaruh. Pairing lama tetap ada di dashboard sampai dihapus manual; perangkat anak hanya menyimpan token terbaru. Keputusan koordinator 2026-12-31 (tes tugas terkait).
- Q: Apakah status pertama bisa terkirim sebelum BATAL pada pairing pertama? → A: Tidak. Token baru disimpan ke preferensi hanya setelah dialog disetujui, dan jalur kirim status membaca token dari preferensi. Keputusan koordinator 2026-12-31 (tes tugas terkait).

### Session 2027-01-01

- Q: Apakah penanda status di data pairing perlu persetujuan tambahan menurut Prinsip XI? → A: Tidak perlu persetujuan baru. Penanda termasuk tiga rincian yang disetujui Rezza lewat kartu 2026-12-31 (lihat Assumptions dan plan.md, Usulan Prinsip XI). Field opsional dengan nilai bawaan untuk data lama, tanpa migrasi.
- Q: Apakah cek lockout (kode terkunci sementara) dijalankan sebelum cek kredensial salah? → A: Ya. Saat terkunci, jawaban kode terkunci dipakai lebih dulu, seperti permintaan pairing (cek lockout di jalur pairing inti). Urutan ini sudah ditulis di "Urutan cek" kontrak sebagai langkah 0 (A1, koordinator 2026-12-31).
- Q: Apa jawaban untuk permintaan di atas batas ukuran? → A: Ditolak sebelum diproses, di luar kontrak. Jawaban dikirim sebelum routing, tanpa tanda pengenal dan tanpa baris log (kontrak pembatalan, bagian "Di luar kontrak ini"; Assumptions).
- Q: Istilah mana yang dipakai untuk pengenal permintaan pembatalan? → A: "tanda pengenal permintaan" dalam teks (FR-008). Nama teknis dan kode mesin tetap Inggris sebagai pengenal API (Assumptions, "Kode respons berbahasa Inggris"). Label bahasa Inggris di tasks.md hanya judul bagian.
- Q: Apakah masuk cakupan FR-003 atau FR-007 di tasks.md? → A: FR-003, karena bertag [FR-003] (tes penanda status), jadi masuk baris FR-003 di tabel Coverage. Tidak masuk FR-007.
- Q: Siapa yang memutuskan perilaku pembatalan yang bukan arsitektur (HI-01, lockout, AM-06/07)? → A: Koordinator, sesuai pencatatan di spec (HI-01 di Assumptions; AM-06/07 di Clarifications 2026-12-31). Persetujuan Rezza hanya untuk arsitektur dan pembatalan pairing (Prinsip XI, plan.md). Batas umum ini tertulis di `docs/decisions.md` (entri Decision Rights, 2027-01-01, D7).
- Q: Di mana fungsi murni pembatalan ditulis? → A: Di modul pairing inti (opg-core) yang sudah ada, tanpa modul baru; rincian berkas ada di plan.md. Prinsip VIII tidak perlu pengecualian (C9, koordinator 2026-12-31).
- Q: Apa peran fungsi pemetaan dialog di sisi Android? → A: Penilaian dialog ada di opg-core; Android hanya mengirim pilihan tombol. Antarmuka lintas bahasa tidak ditambah (C6, koordinator 2026-12-31).
- Q: Dari mana wewenang keputusan perilaku? → A: Dari entri Decision Rights di `docs/decisions.md` (ditulis ulang 2027-01-01, D7), yang berasal dari aturan proyek yang disetujui 2026-12-31, bukan dari konstitusi. Pengecualian prinsip dan perubahan arsitektur tetap milik Rezza (I11, koordinator 2026-12-31).
- Q: Bagaimana keadaan berkas memengaruhi pembersihan aturan, dan siapa yang memilih aturan yatim? → A: Pemilihan aturan yatim (token aturan yang tidak ada di daftar pairing) dilakukan fungsi murni di inti. Lapisan I/O dashboard hanya memuat berkas, memanggil fungsi itu, dan menghapus hasilnya. Berkas hilang, rusak, atau tidak terbaca: pembersihan dilewati dan kejadian dicatat tanpa token. Berkas valid dan kosong: pembersihan dijalankan. Bila pemuat berkas yang ada tidak bisa membedakan keadaan tanpa mengubah format simpan, pembersihan dilewati dan tidak ada perubahan format (U-4, keputusan 2027-01-01). H3, koordinator 2026-12-31 untuk keadaan berkas (A3, U1).
- Q: Apakah token di alamat pada dua permintaan utang lama (Prinsip IV) membuat 045 melanggar Prinsip IV? → A: Ya, untuk utang itu. 045 tidak mengubah dua alamat utang lama dan menunda keduanya ke spec 047. Pengecualian Prinsip IV disetujui Rezza (opsi A, rujukan tunggal H-01 `cmsg_016kTmogb9rJ9QiMZT9oyoNK9SQVtpTSeiWu9yea71xfr5`, 2027-01-01): hanya token dan kode di dua alamat utang lama yang tertulis di baris Prinsip IV plan.md (Complexity Tracking), hanya untuk spec 045, perbaikan di spec 047 (koordinator 2027-01-01, C3).
- Q: Apakah perluasan pemicu SMS cadangan (saat permintaan status gagal) menyentuh Prinsip IV? → A: Tidak menambah jalur baru. Kanal SMS ke nomor darurat sudah ada sebelum 045, dan isinya hanya peringatan SOS (nama perangkat yang disaring dan jam, dari isi peringatan SOS di inti), tanpa token, kode pembatalan, atau data lain. Batasnya: bila isi SMS suatu saat memuat token atau kode, itu pelanggaran Prinsip IV baru dan butuh keputusan baru. Pengecualian E1 (Prinsip III) tidak diubah (alasan: keputusan Rezza 2026-12-31 opsi A; keputusan 2027-01-01).
- Q: Apakah kabel UI layar utama (cabang dialog ditutup paksa dan tombol BATAL) wajib punya uji unit menurut Prinsip VI? → A: Keputusan dipindah ke fungsi murni `dialog_allows_cancel` di `opg-core` (`DialogChoice`: `NegativeButton` atau `Dismissed`). Dialog yang ditutup paksa memberi `Dismissed`, dan hanya `NegativeButton` yang memicu pembatalan. Fungsi itu diuji di Rust. Android hanya mengirim pilihan tombol. Sambungan di layar utama dites lewat tes instrumentasi di emulator, hasilnya dicatat (A1 dan K1, koordinator 2027-01-01, menggantikan C2-dialog).
- Q: Apakah uji di perangkat Android fisik menahan merge atau status selesai spec 045? → A: Tidak menahan merge. Spec 045 belum dinyatakan selesai untuk rilis sebelum lulus di HP Android fisik. Uji di emulator tetap wajib sebelum merge (alasan: keputusan koordinator 2026-12-31 dan 2027-01-01).
- Q: Apakah perubahan internal permintaan pairing mengubah kontraknya? → A: Tidak untuk jawaban sukses dan isi permintaan. Untuk galat `/pair` 500 `pairing_not_saved`, body tetap teks biasa seperti sebelumnya (C2-pair opsi B, 2027-01-01; revisi C-01 opsi B). Wire tidak berubah, sehingga tidak ada pengecualian baru. Satu perubahan perilaku internal tidak terlihat di jawaban: kode lama tetap berlaku bila simpan gagal (C1, 2027-01-01).
- Q: Apakah istilah "unpair" boleh dipakai? → A: Boleh sebagai nama kode yang sudah ada (rincian di plan.md). Prosa spec dan plan tetap memakai "pelepasan" (I7, koordinator 2026-12-31).
- Q: Apa rencana rollback? → A: Satu jalur. Kembalikan kode dashboard dan perangkat anak ke versi sebelum 045 (commit basis 6ddc0fe). Berkas versi baru dibuka kode lama tanpa galat. Tidak ada jalur jawaban sukses dengan penanda gagal dan tidak ada MED-1 (H5, koordinator 2026-12-31; H1 analisa 2027-01-01). Verifikasi: T040 dan T040b.
- Q: Bagaimana tes alur pairing pertama Android? → A: Ditambah tes end-to-end dengan server uji tiruan yang sudah ada di dependensi tes Android (rincian di plan.md). Tanpa dependensi baru (G2, koordinator 2026-12-31).
- Q: Apakah 045 mengubah dua alamat utang lama? → A: Tidak. Keduanya utang lama di luar 045, ditunda ke spec 047, dan risikonya dicatat di plan (C-ALAMAT, koordinator 2026-12-31).
- Q: Apakah pembatalan dan pembersihan aturan satu operasi? → A: Tidak. Pembatalan atomik (simpan daftar pairing). Pembersihan aturan operasi terpisah yang bisa diulang. Aturan tanpa pairing tidak berlaku. Format berkas tidak berubah (C3, koordinator 2026-12-31).
- Q: Apakah pemuat berkas membedakan keadaan? → A: Pemuat hanya melaporkan keadaan (valid, kosong, hilang, rusak), tanpa mengubah format (U10, koordinator 2026-12-31).
- Q: Apakah pesan galat berbahasa Indonesia ada di respons? → A: Ya. Respons galat memuat kode mesin dan pesan Indonesia. Kode mesin tetap sebagai pengenal (C4, koordinator 2026-12-31). Bentuk isi galat per permintaan ada di kontrak (keputusan agen 2027-01-01).
- Q: Apakah lockout dipakai bersama permintaan pairing? → A: Ya. Fungsi murni di inti dipakai permintaan pairing dan permintaan pembatalan, dan adaptor hanya menyimpan penghitung dan waktu. Refaktor di PR-0 dengan tes paritas (C5, koordinator 2026-12-31).
- Q: Apa yang berubah pada penanganan pairing? → A: Simpan ke disk dulu, baru ubah memori. Tes merah lebih dulu (H3, koordinator 2026-12-31).
- Q: Bagaimana rotasi kode pairing saat penyimpanan gagal? → A: Kode baru dihitung di salinan, disimpan ke disk, baru memori diganti, semuanya dalam satu penguncian bersama cek kode. Simpan gagal: kode lama tetap berlaku dan perangkat tidak terdaftar (tes). Dua permintaan bersamaan dengan kode sama: hanya satu yang berhasil. Ini menggantikan keputusan 2027-01-01 sebelumnya yang membiarkan rotasi sebelum simpan. Prinsip IX terpenuhi tanpa pengecualian, dan kode tetap sekali pakai (koordinator 2027-01-01, C1 pilihan B).

- Q: Apakah FR-002 perlu menyebut izin orang tua aktif, seperti FR-004? → A: Ya (keputusan koordinator 2027-01-01). Syarat "tidak punya izin orang tua aktif" ditambahkan ke FR-002 agar sama dengan FR-004 langkah (2): pairing dengan izin orang tua aktif ditolak karena izin itu dan tidak berubah. Tidak ada perubahan perilaku.
- Q: Apakah Clarifications dan Assumptions boleh memakai istilah umum? → A: Ya (keputusan koordinator 2027-01-01, opsi A dengan syarat dari B). Makna keputusan, batas pengecualian, tanggal, dan id pesan tidak berubah. Nama berkas dan fungsi dipindah lebih dulu ke plan.md atau kontrak, lalu diganti istilah umum. Nama endpoint dalam pengecualian tetap disebut persis di plan.md.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Batalkan pairing yang salah (Priority: P1)

Orang tua memasangkan perangkat anak dari dashboard orang tua. Setelah pairing berhasil, perangkat anak menampilkan dialog konfirmasi dan orang tua menekan BATAL karena alamat dashboard orang tua tidak dikenali. Perangkat itu harus hilang dari daftar dashboard orang tua, sehingga dashboard orang tua tidak menyimpan kepercayaan pada pairing yang dibatalkan.

**Why this priority**: Pairing yang dibatalkan tetapi masih tersimpan di dashboard orang tua memberi akses kepada dashboard orang tua yang tidak disetujui orang tua. Ini risiko keamanan paling tinggi.

**Independent Test**: Pasangkan perangkat anak, tekan BATAL di dialog konfirmasi, lalu periksa bahwa perangkat tidak ada di daftar dashboard orang tua dan dashboard orang tua menolak permintaan memakai token itu.

**Acceptance Scenarios**:

1. **Given** pairing baru berhasil dalam 600 detik terakhir dan belum pernah menerima status, **When** perangkat anak mengirim permintaan pembatalan dengan token dan kode pembatalan yang cocok, **Then** dashboard orang tua menghapus pairing itu dan menjawab berhasil.
2. **Given** pairing baru, **When** permintaan pembatalan dikirim tanpa kode pembatalan atau dengan kode pembatalan yang salah, **Then** dashboard orang tua menolak dan pairing tetap ada.
3. **Given** pairing yang sudah lebih dari 600 detik, **When** permintaan pembatalan dikirim dengan kredensial yang benar, **Then** dashboard orang tua menolak dan pairing tetap ada.
4. **Given** dua perangkat dipasangkan, **When** satu perangkat membatalkan dirinya sendiri, **Then** perangkat lain tidak berubah.
5. **Given** pairing baru yang sudah menerima status dari perangkat anak, **When** permintaan pembatalan dikirim, **Then** dashboard orang tua menolak karena pairing itu sudah berjalan normal.
6. **Given** permintaan status pertama gagal disimpan, **When** perangkat anak mencoba lagi pada tick berikutnya dan kali ini tersimpan, **Then** permintaan pembatalan berikutnya ditolak karena pairing sudah menerima status.
7. **Given** pairing yang sudah menerima status, **When** dasbor dinyalakan ulang lalu permintaan pembatalan dikirim, **Then** dashboard tetap menolak karena pairing sudah menerima status (syarat Rezza, koordinator 2027-01-01).

### User Story 2 - Perangkat anak dan dashboard orang tua versi lama tetap bekerja (Priority: P1)

Tidak semua perangkat anak dan dashboard orang tua diperbarui bersamaan. Perangkat anak versi lama harus tetap bisa dipasangkan dan mengirim status.

**Why this priority**: Memutus perangkat anak yang sudah terpasang akan membuat anak tidak terlindungi.

**Independent Test**: Perangkat anak versi lama yang tidak tahu permintaan pembatalan tetap dipasangkan dan mengirim status ke dashboard orang tua baru.

**Acceptance Scenarios**:

1. **Given** perangkat anak versi lama yang tidak tahu permintaan pembatalan, **When** pairing dibuat, **Then** pairing berjalan seperti sebelumnya.
2. **Given** pairing yang disimpan sebelum fitur ini ada, **When** dashboard orang tua membaca datanya, **Then** pairing itu tetap terbaca. Penanda yang belum terisi diperlakukan sudah pernah melapor, sehingga pembatalan dari HP ditolak (H1, koordinator 2026-12-31).

### Edge Cases

- Perangkat anak menekan BATAL tetapi jaringan putus: pairing tetap ada di dashboard orang tua sampai orang tua menghapusnya manual lewat tombol hapus pairing yang sudah ada di dashboard orang tua. Ini diterima sebagai risiko residual (lihat plan.md, Catatan Risiko Residual).
- BATAL ditekan setelah 600 detik sejak pairing: dashboard orang tua menolak (terlalu lama), pairing tetap ada, dan perangkat anak tidak menyimpan token. Pairing itu tinggal di dashboard orang tua dan dihapus manual lewat tombol hapus pairing yang sudah ada. Ini risiko residual yang dicatat di plan.md. Keputusan koordinator, 2026-12-29: risiko ini diterima (opsi A).
- Pembatalan ditolak atau gagal: perangkat anak tidak menampilkan "Pairing dibatalkan". Perangkat anak menampilkan pesan Indonesia bahwa pembatalan belum berhasil dan pairing perlu dilepas lewat aplikasi orang tua yang memegangnya (AMB-1, keputusan koordinator 2026-12-29). Teks tampilan ada di berkas string perangkat anak; padanan per kode ada di kontrak (D6, 2027-01-01). Tidak ada panel pesan di dashboard orang tua (D5).
- Pembersihan aturan yatim saat dashboard orang tua dimuat (R9-01, R9-13): hanya dijalankan bila daftar pairing terbaca dan terurai, dan aturan per perangkat tidak rusak. Bila salah satunya rusak, pembersihan dilewati dan aturan tetap ada. Berkas aturan per perangkat yang hilang tidak menjadi galat: tidak ada yang dihapus dan tidak ada yang dicatat (M-8). Pembersihan dijalankan saat dashboard orang tua dimuat, setelah daftar pairing dan aturan terbaca.
- Perangkat anak tanpa kode pembatalan (pasangan dashboard orang tua lama, R9-14): permintaan tetap dikirim tanpa kode pembatalan. Dashboard orang tua menolak dengan galat kredensial dan pairing tetap ada. Aturan kode pembatalan kosong hanya di inti (Prinsip I). Perangkat anak mencatat galat ke penyimpanan galat terakhir dan menampilkan pesan AMB-1.
- Batas ukuran permintaan pembatalan: sama dengan batas yang dipakai permintaan pairing dan permintaan status.
- tanda pengenal permintaan pembatalan (A8-01, keputusan koordinator 2026-12-31): dibuat dashboard orang tua untuk setiap permintaan pembatalan sebagai 16 karakter hex huruf kecil acak. Dikembalikan kepada pemanggil sebagai tanda pengenal permintaan dan muncul di baris log sebagai tanda pengenal permintaan. Tidak pernah diturunkan dari token atau kode pembatalan. Tidak mengubah protokol permintaan status atau permintaan pairing. Nama tanpa rujukan kode lama, karena repo belum punya tanda pengenal permintaan.
- Di perangkat anak, satu galat pembatalan menghasilkan tepat satu panggilan catatan log dan satu pencatatan galat terakhir. Yang dihitung sebagai baris log adalah panggilan catatan log itu.
- ID dokumen seperti C-*, H-*, M-*, L-*, A-*, AMB-*, D-*, F-*, K-*, R9-*, ANL-*, AM-*, HI-*, ME-*, H8-*, dan H-* adalah label peninjauan. Label itu tidak dipakai di produk dan tidak perlu didefinisikan di kode.
- Teks dan nilai yang ditetapkan (A-1 sampai A-4) (teks pesan ada di kontrak, D6, 2027-01-01): Tanda pengenal permintaan pembatalan adalah 16 karakter hex acak yang dibuat dashboard orang tua; batas ukuran permintaan sama dengan pairing; timeout fungsi pembatalan 5000 ms seperti pairing; teks sukses di perangkat anak tetap "Pairing dibatalkan."
- Dialog ditutup paksa setelah pairing dibuat: pairing tetap ada di dashboard orang tua dan perangkat anak tidak memanggil pembatalan. Risiko residual yang sama dengan BATAL setelah 600 detik (keputusan koordinator 2026-12-29, opsi A, M-5).
- Pairing lama tanpa kode pembatalan tidak bisa dibatalkan dari perangkat anak. Penghapusannya juga lewat tombol hapus pairing di dashboard orang tua.
- Kode pembatalan kosong (perangkat lama yang dipasangkan sebelum kode pembatalan ada): pembatalan ditolak. Pairing yang dibuat sebelum kolom kode pembatalan ada dibaca dengan kode kosong dan diuji T028 (I2, 2027-01-01).
- Permintaan pembatalan dikirim dua kali: permintaan kedua ditolak sebagai tidak sah dan tidak mengubah daftar.
- Penyimpanan penanda status gagal saat permintaan status diterima: permintaan itu dijawab gagal, state lama utuh, dan perangkat anak mencoba lagi.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dashboard orang tua MUST menyediakan permintaan pembatalan pairing yang menerima token dan kode pembatalan di dalam isi permintaan, bukan di alamat, agar rahasia tidak tercatat di log akses (Prinsip IV). Bentuk permintaan ada di kontrak.
- **FR-002**: Dashboard orang tua MUST menghapus pairing hanya bila token dan kode pembatalan cocok dengan pairing yang sama, kode pembatalan tidak kosong, pairing dibuat tidak lebih dari 600 detik yang lalu, dan pairing itu belum pernah menerima status dari perangkat anak, dan tidak punya izin orang tua aktif (ditolak sesuai FR-004). Jawaban untuk permintaan yang tidak memenuhi syarat sesuai kontrak.
- **FR-003**: Penanda "sudah menerima status" MUST disimpan bersama data pairing dan tahan restart. Penanda diset saat permintaan status pertama diterima dengan token yang valid. Urutannya MUST: (1) cek token, (2) simpan data pairing dengan penanda ke disk sebelum state lain dari permintaan status itu diubah, (3) bila berhasil, ubah penanda dan state di memori, lalu jawab sukses. Bila penyimpanan gagal, penanda dan seluruh state lain (usage, lokasi, komunikasi, SOS, keyword alert, kunjungan domain, zona, audit) MUST tetap seperti semula, dan permintaan itu dijawab gagal sesuai kontrak. Dengan begitu tidak ada status yang dianggap diterima tanpa tersimpan. Pairing ber-penanda `None` (dibuat sebelum kolom penanda ada) tidak pernah diset oleh /status dan tetap ditolak pembatalannya.
- **FR-004**: Dashboard orang tua MUST tidak mengubah perangkat lain saat satu pembatalan diproses. Urutan MUST: (1) cek token, kode pembatalan, jendela waktu, dan penanda status (FR-002); (2) bila pairing punya izin orang tua aktif, tolak karena izin orang tua dan jangan ubah apa pun; (3) simpan daftar pairing tanpa entri perangkat yang dibatalkan. Simpan daftar pairing ini adalah satu-satunya komit pembatalan. Penghapusan aturan di langkah (5) adalah simpan kedua yang dicatat, bukan komit pembatalan. Pembatalan adalah satu operasi atomik; pembersihan aturan adalah operasi terpisah yang bisa diulang. Aturan tanpa pairing tidak berlaku (C3, koordinator 2026-12-31). Bila gagal, catat satu baris log tanpa rahasia, jawab galat pembatalan tidak tersimpan, dan pairing tetap utuh; (4) setelah komit berhasil, catat catatan audit sukses. Tidak ada catatan audit untuk percobaan yang gagal. Bila penulisan catatan audit gagal, pembatalan tetap sah dan satu baris log dengan tanda pengenal permintaan memuat penanda audit gagal; (5) hapus aturan per perangkat untuk token itu dengan simpan terpisah. Bila gagal, pembatalan tetap sah, galat dicatat tanpa token, dan aturan yatim tidak berlaku karena token sudah tidak dikenal, lalu dibersihkan saat dashboard orang tua dimuat. Tidak ada pemulihan (rollback) daftar pairing. Setiap titik gagal MUST punya tes otomatis. Aturan yatim tidak pernah berlaku untuk token yang dibatalkan.
- **FR-005**: Perangkat anak MUST memanggil pembatalan saat orang tua menekan BATAL setelah pairing berhasil, lewat koneksi yang dipin ke sertifikat pairing.
- **FR-006**: Perangkat anak yang menerima jawaban gagal untuk permintaan status (lihat FR-003) MUST mencoba lagi pada siklus sinkronisasi berikutnya (interval yang sudah ada, lihat Assumptions). Pairing dan token di perangkat anak tidak berubah. Penolakan pembatalan tidak bergantung pada perangkat anak, karena penanda disimpan di dashboard orang tua (FR-003).
- **FR-007**: Dashboard orang tua MUST menyimpan penanda status bersama data pairing. Pairing baru MUST menulis penanda dengan nilai "belum menerima status" secara eksplisit. Data tanpa penanda (belum terisi) MUST tetap terbaca dan diperlakukan sudah pernah melapor, sehingga pembatalan ditolak (H1, koordinator 2026-12-31).
- **FR-008**: Setiap permintaan pembatalan MUST menghasilkan tanda pengenal permintaan yang dibuat dashboard orang tua sendiri (perangkat anak tidak mengirim ID), dikembalikan kepada pemanggil, dan dicatat di tepat satu baris log untuk permintaan itu.
- **FR-009**: Galat MUST tidak ditelan diam-diam. Setiap jalur galat pembatalan MUST menghasilkan kode tetap (lihat kontrak) dan tepat satu baris log, dan tidak boleh berakhir pada blok kosong.
- **FR-010**: Log MUST tidak memuat token, kode pembatalan, atau data anak (nama dan id anak, isi pesan atau notifikasi, lokasi; L-01). Log hanya memuat tanda pengenal permintaan, nama peristiwa, kode hasil, dan penanda audit gagal bila catatan audit tidak tertulis (M3, 2027-01-01). Setiap permintaan pembatalan menghasilkan tepat satu baris log, termasuk saat penyimpanan gagal. Field kode hasil berisi salah satu kode hasil dari kontrak (daftar dan artinya ada di tabel galat seragam kontrak). Sukses juga menghasilkan satu baris. Catatan audit hanya memuat aksi pembatalan yang sukses (kode aksi sukses) tanpa rahasia (FR-004), dan bukan pengganti baris log. Permintaan yang ditolak sebelum diproses (ukuran isi berlebih, panjang tidak diketahui) bukan permintaan pembatalan dan tidak menghasilkan baris log (U-5, 2027-01-01).
- **FR-011**: Rotasi kode pairing MUST atomik: kode baru dihitung di salinan, disimpan ke disk, baru memori diganti, dalam satu penguncian bersama cek kode. Simpan gagal: kode lama tetap berlaku dan perangkat tidak terdaftar (Clarifications 2027-01-01, M-02).
- **FR-012**: Pairing ulang MUST menambah entri baru dan tidak menghapus entri lama. Pembatalan MUST hanya menyentuh entri yang token dan kode pembatalannya cocok (Clarifications 2026-12-31, M-02).
- **FR-013**: Token baru perangkat anak MUST disimpan ke preferensi hanya setelah dialog disetujui. Jalur kirim status MUST membaca token dari preferensi (Clarifications 2026-12-31, M-02).

### Key Entities

- **Pairing baru**: pasangan token dan kode pembatalan yang dibuat saat pairing berhasil, dengan waktu pembuatan dan penanda status-sudah-diterima.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pembatalan yang sah menghapus perangkat dari daftar dashboard orang tua dalam satu permintaan.
- **SC-002**: Semua permintaan pembatalan yang tidak sah (kredensial salah, pairing lama, pairing sudah berjalan, kode pembatalan kosong) ditolak tanpa mengubah daftar.
- **SC-003**: Perangkat anak versi lama tetap berhasil dipasangkan dan mengirim status tanpa perubahan perilaku pada jalur sukses. Diuji dua arah: (a) perangkat anak versi lama dengan dashboard baru; (b) perangkat anak baru dengan dashboard lama, pembatalan tidak diterima dan pairing di perangkat tetap utuh. Pada jalur penyimpanan gagal, perilaku mengikuti keputusan Rezza 2026-12-29 (opsi A): jawaban gagal untuk semua perangkat anak (sumber keputusan: plan.md, D2).
- **SC-004**: Setiap permintaan pembatalan (permintaan lain tidak termasuk) menghasilkan tepat satu baris log yang memuat tanda pengenal permintaan yang sama dengan jawabannya, dan tidak ada baris log yang memuat token atau kode pembatalan.
- **SC-005**: Setiap permintaan status yang gagal disimpan dijawab gagal dan tidak mengubah penanda di memori.

## Assumptions

- "Pesan untuk orang tua" berarti teks yang tampil di dasbor orang tua. Teks yang tampil di layar perangkat anak disebut "teks layar anak" dan tidak disebut pesan untuk orang tua.
- Dashboard orang tua dan perangkat anak berada di jaringan LAN yang sama selama pairing (satu subnet, tanpa rute antar-subnet). Permintaan pembatalan hanya lewat LAN, tidak lewat Tailscale, dalam 045.
- Pairing yang dibuat sebelum field `release_code` ada dibaca dengan kode kosong dan tidak bisa dibatalkan lewat permintaan ini (M6, I2).
- Pemeriksaan "belum menerima status" memakai penanda yang disimpan di data pairing (FR-003), dan catatan status di memori diperiksa sebagai pengaman tambahan.
- "Terpasang" di perangkat anak berarti token tersimpan di preferensi aplikasi. Di jalur BATAL, token belum disimpan (preferensi ditulis setelah persetujuan), sehingga keadaan "terpasang" tidak berubah oleh pembatalan, baik berhasil maupun gagal. Dijaga tes tugas terkait.
- Tiga rincian pembatalan (penanda pernah-melapor yang melarang pembatalan sendiri setelah perangkat anak pernah melapor, kode pembatalan di isi permintaan, dan simpan ke disk sebelum dianggap berhasil) disetujui Rezza lewat kartu keputusan, 2026-12-31 03:12:06Z, sebagai bagian dari persetujuan pembatalan pairing.
- Jawaban sukses permintaan status memuat versi protokol status 2 (keputusan Rezza 2026-12-31, "Tambah versi protokol", Prinsip X). Dashboard orang tua lama tanpa field ini dianggap versi 1 (tanpa route `/cancel-pair`, jawaban 404). Perangkat anak versi lama adalah APK yang tidak membaca field versi protokol. Ukurannya adalah field itu dan kode galat, bukan nomor versi aplikasi (A1, 2027-01-01).
- Penyimpanan penanda yang gagal menjawab gagal untuk semua perangkat anak, termasuk efek SMS SOS tertunda seperti dijelaskan di plan.md. Keputusan Rezza, 2026-12-29, opsi A.
- Permintaan yang ditolak sebelum diproses (bukan pembatalan, isi terlalu besar, panjang tidak diketahui) berada di luar "permintaan pembatalan" dan tidak wajib punya tanda pengenal atau baris log.
- Permintaan pembatalan baru disetujui maintainer Rezza (Prinsip XI, 2026-12-29), hanya untuk permintaan ini. Rencana rollback ada di plan.md.
- "Tick berikutnya" berarti interval sinkronisasi yang sudah ada di perangkat anak: 30 detik (L1, konstanta dan berkas ada di plan.md). Tidak ada batas percobaan ulang tambahan.
- Uji di perangkat Android fisik tidak menahan merge spec ini. Namun spec 045 belum dinyatakan selesai untuk rilis sebelum lulus di HP Android fisik. Status: menunggu perangkat fisik.
- Fondasi tanda pengenal permintaan dan logging terstruktur untuk seluruh repo belum ada. Spec ini hanya menerapkannya pada alur pembatalan. Penerapan ke alur lain dicatat sebagai spec terpisah.
- Alasan kegagalan sesi kamera dipisah ke spec 046.

- Keputusan koordinator 2026-12-31 (bukan persetujuan Rezza): pairing dengan izin orang tua ditolak karena izin orang tua dan hanya bisa dilepas lewat aplikasi orang tua yang memegangnya (HI-01, opsi A). Pesan penolakan memberi tahu orang tua untuk melepas pairing lewat aplikasi orang tua yang memegangnya.
- Daftar pairing hilang, rusak, atau tidak terbaca: pembersihan aturan yatim dilewati dan kejadian itu dicatat tanpa token. Daftar pairing yang valid tetapi kosong: pembersihan tetap dijalankan, agar aturan sisa dari pembatalan terakhir yang gagal dibersihkan (A3, koordinator 2026-12-31).
- Penambahan field penanda pernah-melapor diuji dengan uji naik-versi tugas terkait: berkas lama dibuka dengan penanda belum terisi, disimpan ulang tanpa penanda lalu dibuka lagi tetap belum terisi, dan arah rollback diuji tanpa galat. Penanda belum terisi diperlakukan sudah pernah melapor (H1, koordinator 2026-12-31).
- Kode pembatalan: kode rahasia yang dibuat dashboard orang tua saat pairing dibuat dan diserahkan ke perangkat anak. Bentuk dan panjangnya: 32 karakter heksadesimal dari RNG OS, sama dengan kode pairing yang sudah ada; 045 tidak mengubahnya.
- Istilah: "pembatalan" hanya berlaku dalam 600 detik sejak pairing dan tidak menandai pairing pernah berjalan. Setelah itu berlaku "pelepasan" (glosarium) lewat tombol hapus pairing di dashboard orang tua. Istilah "unpair" hanya nama kode yang sudah ada (lihat Clarifications dan plan.md), dan "hapus perangkat" tidak dipakai.
- Lockout permintaan pembatalan: saat terkunci, dashboard menjawab terkunci sementara. Kode dan teks pesannya hanya ditentukan kontrak (keputusan koordinator 2027-01-01; U1, 2026-12-31). Sumber adalah alamat IP pemanggil. Penghitung pembatalan terpisah dari penghitung permintaan pairing: 5 kegagalan kredensial salah per sumber, kunci 60 detik sejak kegagalan kelima. Yang dihitung: setiap 401 (kode kosong, kode salah, token tidak dikenal, body rusak atau bukan UTF-8). Jawaban 429 tidak dihitung dan tidak memperpanjang kunci. Jawaban 409 dan 500 juga tidak dihitung (A3 dan A4, 2027-01-01). Setelah kunci berakhir, penghitung dihapus. Pembatalan yang sukses tidak menghapus penghitung (U12, koordinator 2026-12-31). Penghitung disimpan ke disk seperti berkas kunci penghitung pairing, sehingga bertahan setelah dasbor dinyalakan ulang (L-02). Kode pembatalan 32 karakter heksadesimal (128 bit) dari RNG sistem operasi yang kriptografis; bentuk ini sama dengan kode pairing yang sudah ada (L-03). Tebakan 7.200 per hari tidak realistis, sehingga tidak ada backoff baru (D3, 2027-01-01).
- Kunci izin orang tua: izin orang tua aktif (tanpa tanda waktu pencabutan) dengan id orang tua sama dengan id anak perangkat. Grant yang sudah dicabut tidak dihitung. Kode galat izin orang tua.
- Dashboard orang tua hanya berbahasa Indonesia untuk pesan pembatalan. Tidak ada varian Inggris di kamus teks dashboard orang tua. Teks Android hanya berkas Indonesia (`values/strings.xml`).
- Perangkat anak tanpa pin sertifikat tidak mengirim pembatalan, mencatat galat ke penyimpanan galat terakhir, dan menampilkan pesan AMB-1.
- Jam mundur (waktu sekarang lebih kecil dari waktu pairing) dihitung dengan pengurangan jenuh, sehingga umur pairing nol.
- Gagal menyimpan penanda status di dashboard orang tua menghasilkan tepat satu baris log dan mengisi galat terakhir dengan kode galat status tidak tersimpan.
- Dialog BATAL hanya dipakai untuk pairing anak. Pairing orang tua tidak menampilkan BATAL; pengecekan tampilan ini termasuk uji manual tugas terkait.
- Kode respons berbahasa Inggris diterima sebagai pengenal API. Pesan untuk orang tua tetap Indonesia.
- Lockout berlaku untuk permintaan pembatalan dengan penghitung terpisah dari permintaan pairing (A-4, D-7 opsi a, keputusan koordinator 2026-12-31; saran koordinator).
- Teks galat izin orang tua memakai kalimat di contracts/cancel-pair.md (keputusan koordinator 2026-12-31).
- Di luar cakupan 045 (keputusan koordinator 2027-01-01): host LAN yang tidak diperbarui saat IP berubah, dan cara pengambilan alamat QR. Keduanya masuk spec 036, bukan 045.

## Riwayat klarifikasi (usang, M-08)

Bagian ini menyimpan jawaban yang sudah digantikan. Jawaban aktif ada di Clarifications di atas.

- Q: Apakah kode galat untuk pairing yang sudah menerima status dipertahankan? → A: Ya. Kontrak ini aditif dan belum dirilis. Kode respons tetap; penjelasan untuk orang tua ada di aplikasi orang tua yang memegangnya. [Digantikan oleh keputusan D5, 2027-01-01: tidak ada panel pesan di dashboard.]
- Q: Bagaimana pemisahan PR? → A: PR-1 jawaban gagal permintaan status dan versi protokol, PR-2 pembatalan pairing dan pembersihan aturan. Keputusan koordinator 2026-12-31. [Digantikan oleh keputusan 2027-01-01: PR-0, PR-1, PR-1b, PR-2; lihat Session 2027-01-01, dan riwayat ini tetap disimpan.]
- Q: Bagaimana pemisahan PR setelah temuan C-1? → A: PR-0 refaktor penghitung kegagalan dan kunci tanpa perubahan perilaku; PR-1 jawaban gagal permintaan status dan versi protokol; PR-1b rotasi kode pairing atomik, dipisah dari pembatalan karena komit pembatalan menyalin daftar yang harus sudah benar; PR-2 pembatalan pairing dan pembersihan aturan. Setiap PR punya satu tujuan (Prinsip VIII), tanpa pengecualian. Keputusan koordinator 2027-01-01 (C-1, opsi 1). Menggantikan pembagian dua PR 2026-12-31.
