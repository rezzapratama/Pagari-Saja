# Feature Specification: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Feature Branch**: cabang spec 036

**Created**: 2026-12-29

**Status**: Draft

**Input**: User description: "Spec 036 - Jalur koneksi cerdas untuk pairing dan sinkron lewat Wi-Fi, backend saja."

## Ringkasan Lingkup

Fitur ini membuat perangkat anak dan dasbor orang tua memilih jalur koneksi sendiri: jaringan lokal (LAN) lebih dulu, lalu Tailscale bila LAN gagal, dan memilih ulang saat jaringan berganti. Lingkup spec ini hanya backend. Tampilan jalur di dasbor menyusul di spec terpisah setelah referensi layar tersedia.

Tampilan baru di spec ini ada empat, ditambah satu tombol pemicu, semuanya di layar yang sudah ada:
1. Baris peringatan kunci Tailscale ditolak (FR-013).
2. Tanda jalur remote tidak dibawa (FR-006).
3. Baris pesan sertifikat dasbor tidak cocok (FR-005).
4. Dialog konfirmasi pairing ulang (FR-007).
5. Tombol "Pasangkan ulang tanpa Tailscale" (FR-007), pemicu dialog itu. Disetujui maintainer lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW (2027-01-02 10:42:39 UTC, pilihan A: tombol terpisah dari "Kode baru"). Tugasnya T180 dan T181.

Tidak ada layar baru. Teks status pendukung di layar yang sudah ada (Koneksi tertahan, FR-010; pesan jaringan tidak ada, FR-011) bukan tampilan baru. "Koneksi tertahan" adalah baris status di layar utama HP yang tampil sejak percobaan LAN pertama gagal sampai sinkron berhasil (R4-M8, tes JVM bernama T177, sebelum T027).

Sebagian pemilihan jalur sudah ada di perangkat Android. Yang baru di spec ini: pemantauan perubahan jaringan, pemilihan jalur di sisi backend, dan perlindungan agar pairing ulang tidak menghapus jalur jarak jauh tanpa konfirmasi.

## Clarifications

### Session 2026-12-29

Catatan: keputusan bertanda "Keputusan agen" atau "Keputusan koordinator" belum disetujui Rezza dan bisa dikoreksi. Keputusan lain bertanda "Disetujui" di plan, Complexity Tracking.

- Q: Kapan jalur dievaluasi ulang setelah jaringan berganti? → A: Saat ada peristiwa perubahan jaringan dari sistem, dan saat sinkron berikutnya dimulai. Tidak ada timer polling.
- Q: Siapa yang mengonfirmasi penghapusan jalur jarak jauh saat pairing ulang? → A: Orang tua di dasbor, bukan perangkat anak.
- Q: Apa yang terjadi setelah tiga kali coba ulang gagal di kedua jalur? → A: Perangkat ditandai offline dengan alasan tetap. Percobaan berikutnya dimulai saat sinkron berikutnya, bukan dengan timer.
- Q: Siapa yang memutuskan jalur, inti bersama atau Android? → A: inti bersama memutuskan jalur. Android menjalankan koneksi Tailscale dan melaporkan statusnya ke inti bersama. Penempatan kode ada di plan. Kontrak ada di kontrak jalur dan peristiwa. (Keputusan koordinator, 2026-12-29.)
- Q: Berapa batas waktu satu percobaan koneksi? → A: Batas sambung 3 detik per percobaan. Batas baca tetap 5 detik dari kode. Jeda coba ulang tetap 2, 5, dan 10 detik.
- Q: Berapa jarak minimum antara dua pemilihan jalur? → A: Dihapus 2027-01-02 (H6). Pola pemanggilan membuat aturan ini tidak pernah aktif. Nomor FR-014 dan R7 tidak dipakai ulang.
- Q: Apa yang terjadi bila shim Tailscale belum punya kunci atau gagal berjalan? → A: Jalur Tailscale dianggap tidak tersedia dengan alasan alasan Tailscale tidak ada. Sinkron lewat LAN dan kebijakan tersimpan tetap berjalan (FR-010, FR-012).
- Q: Apa yang terjadi bila Tailscale menolak kunci sekali pakai? → A: Hanya galat kunci tidak valid dari Tailscale yang menjadi alasan status kunci ditolak (A1, 2027-01-02; teks lain menjadi alasan Tailscale tidak ada), dengan satu pesan tetap yang meminta orang tua membuat kunci baru lalu memasangkan ulang dari dasbor (FR-013). Tidak ada percobaan ulang diam-diam. (Kartu asal 2026-12-31 03:15 UTC, cmsg_016kTmogb9rJ9QiMZT9oyoNKBZsxfyFGK87UxZGtyvUKym, dicabut karena perangkat dihapus. Berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt, 2027-01-02 04:57 UTC; id lain tidak berlaku.)

### Session 2027-01-02 (revisi kedua, dari analisa resmi 85bdfca)

Catatan: keputusan bertanda "Keputusan koordinator" berasal dari analisa resmi, bukan persetujuan Rezza. Jawaban di bawah menggantikan jawaban analisa sebelumnya bila bertentangan.

- Q: Berapa percobaan LAN dalam satu siklus? → A: Empat, yaitu satu percobaan awal dan tiga coba ulang dengan jeda 2, 5, dan 10 detik. Maksimum 29 detik tanpa waktu baca (contracts bagian 2a). (Keputusan agen.)
- Q: Apa arti "percobaan gagal"? → A: Tidak tersambung, sidik TLS tidak cocok dengan pin, atau tidak ada respons HTTP sampai batas baca. Respons HTTP dengan status galat berarti jalur terjangkau (contracts bagian 2a). (Keputusan koordinator, U4.)
- Q: Kapan Android menjalankan node Tailscale? → A: Node hanya dijalankan (a) saat pairing dengan konfigurasi remote, untuk pendaftaran di latar belakang, atau (b) setelah percobaan LAN pertama gagal, termasuk untuk SOS. Node dijalankan di luar thread sinkron, dan membaca status tidak menunggu start. Sinkron yang berhasil lewat LAN pada percobaan pertama tidak menyalakan node. Node yang dinyalakan untuk pendaftaran berhenti setelah pendaftaran selesai, atau ditutup bila melewati 30 detik (M1). Node yang dinyalakan untuk sinkron berhenti setelah 5 menit tanpa kebutuhan, seperti aturan RemoteSupervisor yang sudah ada. Kebutuhan berarti percobaan LAN gagal atau lalu lintas Tailscale berhasil. Pemeriksaan dilakukan di setiap sinkron, tanpa timer baru. (Keputusan koordinator, I2, C2, U1, AMB-21 direvisi 2027-01-02 04:49 UTC.)
- Q: Berapa batas pendaftaran tailnet saat pairing? → A: 30 detik, di latar belakang. Pairing tidak menunggu pendaftaran. Hasilnya dicatat catatan pendaftaran tailnet. (Keputusan koordinator, A2.)
- Q: Kapan gerbang node terbuka? → A: alamat jarak jauh ada dan (auth key ada atau penanda "sudah terdaftar" tersimpan). Penanda ditulis hanya setelah pendaftaran berhasil, bukan dari keberadaan folder state. HP lama yang punya alamat jarak jauh dan state tanpa auth key ditandai sudah terdaftar oleh migrasi satu kali (T174, M5). (Keputusan koordinator, I3.)
- Q: Apa yang terjadi bila sinkron terputus karena jaringan berganti (R8)? → A: penanda sinkron terputus aktif langsung menghasilkan jalur offline dengan alasan = alasan jaringan berganti dan baris catatan pindah jaringan dengan result terputus. Sinkron berikutnya mulai dari LAN setelah jeda 1000 ms. (Keputusan koordinator, A2 analisa pertama, dipertahankan.)
- Q: Apa yang diuji T058 untuk kunci ditolak? → A: inti bersama menguji jenis jalur = LAN dan alasan = alasan LAN dipilih saat LAN berhasil dengan status tailnet = status kunci ditolak. Android yang menurunkan alasan jalur dari status tailnet yang ia laporkan; keputusan jalur tidak ditambah field. Penghapusan alamat jarak jauh dan kunci diuji di Android (T107). (Keputusan koordinator, I4 dan A3.)
- Q: Apa yang ditunggu T066? → A: Tidak ada yang ditunggu. T066 memakai pembangkit nomor pelacakan dari T005 di inti bersama, dan tidak ada ekspor jembatan inti baru (R5-M2).
- Q: Kapan HP boleh menghapus jalur remote lama setelah pairing ulang? → A: Hanya bila respons pairing membawa konfigurasi baru, atau konfirmasi penghapusan jalur remote aktif. Tanpa keduanya, jalur lama tetap. (Keputusan koordinator, C1.)
- Q: Kapan dialog konfirmasi muncul, dan apa arti "Batal"? → A: Dialog muncul saat orang tua menekan "Pasangkan ulang tanpa Tailscale". Tombol itu hanya tampil bila dasbor tidak punya konfigurasi remote dan ada HP terpasang dengan catatan tanda jalur remote terbawa aktif (H3). Data lama tanpa catatan dianggap tidak diketahui, sehingga tombol tidak tampil dan tidak ada yang dihapus. "Kode baru" tidak membuka dialog dan selalu mempertahankan jalur lama (H2). Kode dan QR tetap tampil. "Batal" berarti kode tidak diganti dan pengaturan utuh. Konfirmasi melekat pada kode baru itu (H2). Teks dialog ada di contracts bagian 5a. (Keputusan koordinator, U2 dan H1.)
- Q: Bagaimana SOS memilih jalur? → A: SOS langsung dikirim. Sambungan langsung dicoba sekali (3 detik). Bila gagal dan Tailscale sudah up, Tailscale dipakai. Bila belum up, percobaan LAN lanjut dan jalur diputuskan ulang di setiap percobaan. Tekan SOS memicu sinkron segera, tidak menunggu siklus 30 detik. Bila Tailscale gagal setelah dipilih, sisa percobaan LAN dilanjutkan dalam sinkron yang sama (M3). (Disetujui Rezza lewat cmsg_016kTmogb9rJ9QiMZT9oyoNKXtB1cdTfmK6SupvX7853yU, pilihan A "SOS punya jalur cepat". Kemampuannya diperbarui kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt, 2027-01-02 04:57 UTC, pilihan A; nama field berasal dari persetujuan pertama.)
- Q: Kapan penanda penanda SOS mendesak bernilai true? → A: Selama antrean SOS tidak kosong. Di luar itu penanda SOS mendesak nonaktif. (Keputusan koordinator, A1.)
- Q: Apa yang terjadi bila SOS ditekan saat sinkron lain sedang berjalan? → A: Jeda coba ulang dihentikan dan keputusan berikutnya memakai penanda SOS mendesak. Bila data sedang dikirim, sinkron baru dimulai segera sesudahnya. (Keputusan koordinator, U1.)
- Q: Kapan SMS cadangan SOS dikirim? → A: Setelah percobaan LAN pertama gagal, seperti sekarang, dan tidak menunggu siklus penuh. (Keputusan koordinator, U3.)
- Q: Kapan penemuan lokal (penemuan jaringan lokal) dijalankan, dan berapa lama? → A: Sekali per siklus setelah percobaan pertama gagal, paling lama 3000 ms, berjalan bersamaan dengan jeda 2000 ms. Kandidat dipakai pada percobaan berikutnya bila sudah ada. Penemuan tidak menambah waktu siklus. SOS tidak menunggunya. (Keputusan koordinator, U5.)
- Q: Apa nama pengumuman dasbor di jaringan? → A: awalan pagari- ditambah id acak yang dibuat sekali saat pemasangan dasbor. Bila pengumuman gagal, kejadian dicatat dan dasbor tetap berjalan. (Keputusan koordinator, U6.)
- Q: Apa yang terjadi bila kunci baru datang saat state lama ada? → A: Bila alamat jarak jauh sama dan HP sudah terdaftar, state dipertahankan; kunci baru mengikuti aturan tunggal (R3-H6). Bila alamat jarak jauh berbeda atau kunci pernah ditolak, state lama dihapus sebelum mendaftar. Bila node yang sudah terdaftar meminta login ulang, state dihapus dan kunci baru dari pairing dipakai (M2). Aturan tunggal kunci baru (H6, R3-H6): kunci baru selalu disimpan terenkripsi, lalu node dicoba sekali selama 30 detik. Node menyala: kunci dibuang dan state dipertahankan. status perlu login ulang: state dihapus dan kunci dipakai. Gagal jaringan: kunci tetap disimpan. Selama status perlu login ulang, status tailnet = status belum siap. (Keputusan koordinator, U7, M2, dan H6.)
- Q: Kapan status status kunci ditolak disimpan dan dihapus? → A: Disimpan sampai ada kunci baru atau node berhasil up. Hanya teks server galat kunci tidak valid dari Tailscale yang dihitung status kunci ditolak (A1, 2027-01-02). Galat backend lain menjadi alasan Tailscale tidak ada, kunci tetap, dan dicatat tanpa teks mentah. (Keputusan koordinator, U8.)
- Q: Berapa keputusan akhir per sinkron yang dicatat? → A: Setiap keputusan menghasilkan satu baris log. Baris terakhir dalam satu sinkron adalah hasil akhir: catatan pemilihan jalur, catatan jalur offline, atau catatan pindah jaringan (R8). Istilah "reselected" dihapus. (Keputusan koordinator, I10 dan H1.)
- Q: Apa yang dihitung sebagai satu percobaan? → A: Dari permintaan pertama ke dasbor pada percobaan itu (contracts bagian 2a). Galat setelah respons HTTP tidak mengubah hasil, karena jalur sudah terjangkau. Galat lain sebelum respons dihitung gagal. (Keputusan koordinator, M4.)
- Q: Kapan penegakan kebijakan dan pemeriksaan izin berjalan? → A: Tidak menunggu siklus jaringan. Diuji di T161. (Keputusan koordinator, M5.)
- Q: Kapan SOS punya id? → A: SOS sudah punya id (ID unik di antrean SOS, dikirim sebagai ID), dan dasbor sudah menolak id ganda. Tidak ada field baru (H5, 2027-01-02); tes penjaga di T157.

### Session 2027-01-02 (revisi keempat, dari analisa resmi b869c4d)

Catatan: keputusan bertanda "Keputusan koordinator" berasal dari analisa dan keputusan teknis koordinator, bukan persetujuan Rezza. Jawaban sesi ini menggantikan jawaban sebelumnya bila bertentangan.

- Q: Bagaimana Correlation ID dipakai dalam satu sinkron? → A: nomor pelacakan kosong pada panggilan pertama. inti bersama membangkitkan cid, dan sisa sinkron memakai cid dari keputusan pertama. catatan pendaftaran tailnet memakai cid permintaan pairing (16 hex, dibuat Android per permintaan). catatan sertifikat tidak cocok memakai cid sinkron yang sedang berjalan (R3-M2). Tidak ada FFI tambahan (M2).
- Q: Kapan tanda jalur remote terbawa bernilai true? → A: Bila HP masih memegang jalur: respons membawa konfigurasi, atau catatan lama dengan ID anak sama bernilai true dan penghapusan tidak dikonfirmasi. Catatan itu diperbarui setiap pairing (H3).
- Q: Bagaimana jeda sinkron setelah gagal dan setelah SOS? → A: Sinkron data biasa tetap berjalan tiap 30 detik tanpa backoff (R4-H1, keputusan koordinator; backoff hanya untuk menyalakan node Tailscale). SOS langsung mencoba tanpa menunggu; selama antrean SOS belum kosong, jeda tetap 30 detik. Node pendaftaran tidak dihentikan saat sinkron memakainya (M4).
- Q: Kapan penanda terdaftar ditulis untuk HP lama? → A: Migrasi satu kali saat versi baru pertama jalan menulis penanda yang menyimpan alamat jarak jauh yang dipakai mendaftar. Sesudah itu hanya penanda atau auth key yang dihitung (M5, M6).
- Q: Kapan pesan "Tidak ada jaringan lokal" tampil? → A: Hanya bila tidak ada antarmuka LAN aktif. Wi-Fi lokal tanpa internet tetap diterima (M9).
- Q: Apa yang terjadi pada nama node lama setelah nama acak diterapkan? → A: Nama acak berlaku pada start berikutnya, juga untuk node lama, bila shim menerima nama di setiap start (M11; bukti T170).
- Q: Teks server mana yang menjadi status kunci ditolak? → A: Hanya galat kunci tidak valid dari Tailscale (terbukti, T104). galat kunci kedaluwarsa dan galat kunci dicabut menjadi alasan Tailscale tidak ada dan kunci tetap disimpan sampai terbukti (A1). Ambiguitas A1 dari analisa ditutup dengan keputusan ini.
- Q: Kapan status butuh login dipakai? → A: Shim melaporkan status perlu login ulang untuk node yang sudah terdaftar dan diminta login ulang. Status itu berbeda dari status kunci ditolak (M2, H6; tes T172).

### Session 2027-01-02 (revisi kelima, dari analisa resmi 07cd88a)

Catatan: keputusan bertanda "Keputusan koordinator" berasal dari analisa dan keputusan teknis koordinator, bukan persetujuan Rezza. Jawaban sesi ini menggantikan jawaban sebelumnya bila bertentangan.

- Q: Di mana logika pairing ulang dan pelepasan ditulis? → A: Di inti bersama (pairing) sebagai fungsi murni, setelah PR-0 spec 045 masuk main. Adaptor dasbor hanya menyimpan hasil. Tidak ada ekspor jembatan inti baru, karena dasbor memakai crate inti bersama langsung (keputusan koordinator 2027-01-02, R7-1).
- Q: Apakah catatan lama ber-ID anak sama dihapus saat pairing ulang? → A: Tidak. Catatan lama tetap ada (FR-012 spec 045). Dialog, tombol, dan tanda jalur remote terbawa hanya membaca catatan terbaru per ID anak; ID anak kosong tidak pernah dianggap sama; tanpa penundaan sampai status pertama. Bila BATAL menghapus catatan baru, catatan lama menjadi yang terbaru lagi. Terbaru berarti posisi terakhir di daftar; unpair menulis salah pada catatan lain tanpa menghapusnya (R3-H3, R5-H1, R6-M3; menggantikan jawaban sebelumnya). Sampai spec 045 masuk main, BATAL belum ada dan kasusnya diuji di uji gabungan (R6-M2).
- Q: Bagaimana sinkron data setelah gagal? → A: Tetap tiap 30 detik tanpa backoff. Backoff hanya untuk menyalakan node Tailscale (R4-H1).
- Q: Apakah HP anak menampilkan pesan pasang ulang? → A: Tidak. HP hanya mengirim alasan jalur, dan pesannya tampil di dasbor (R4-H2).
- Q: Apa yang terjadi bila nama acak tidak bisa berubah? → A: State node tidak dihapus. HP mencoba lagi pada start berikutnya dan mencatat kode alasan. Bila uji menunjukkan nama tidak bisa berubah tanpa daftar ulang, hal itu dilaporkan ke koordinator (R3-M11).
- Q: Di mana skrip build AAR? → A: skrip pembangun AAR, sesuai Prinsip XII (R4-C1).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Sinkron lewat jaringan lokal (Priority: P1)

Orang tua dan perangkat anak berada di jaringan Wi-Fi yang sama. Sistem menyambung lewat jaringan lokal tanpa bergantung pada layanan pihak ketiga.

**Why this priority**: Ini jalur tercepat dan tidak butuh pihak ketiga. Tanpa ini, fitur tidak punya nilai.

**Independent Test**: Dengan dua perangkat di satu jaringan dan Tailscale dimatikan, sinkron berjalan dan jalur yang dipakai tercatat sebagai lokal.

**Acceptance Scenarios**:

1. **Given** perangkat anak dan dasbor di satu jaringan lokal, **When** sinkron dimulai, **Then** jalur lokal dipilih dan tercatat dengan Correlation ID.
2. **Given** percobaan LAN pertama berhasil, **When** sinkron selesai, **Then** node Tailscale tidak dinyalakan baru dan sinkron tidak mengirim permintaan ke layanan Tailscale. Satu-satunya kontak lain ke layanan itu adalah pendaftaran saat pairing dengan konfigurasi remote. Bila node sudah hidup dari siklus sebelumnya, ia tetap hidup sampai 5 menit tanpa kebutuhan habis. Itu sisa waktu sesudah LAN gagal, dan selama itu Tailscale hanya dipakai bila sinkron memilihnya.

---

### User Story 2 - Pindah ke Tailscale saat LAN gagal (Priority: P1)

Jaringan lokal terlihat sama, tetapi koneksi tertahan atau gagal. Sistem mencoba ulang beberapa kali, lalu memakai Tailscale bila tersedia.

**Why this priority**: Ini yang membuat sinkron tetap berjalan saat jaringan tidak ideal.

**Independent Test**: Blokir koneksi lokal antara dua perangkat dengan Tailscale aktif, lalu pastikan sinkron berhasil lewat Tailscale.

**Acceptance Scenarios**:

1. **Given** koneksi lokal gagal empat kali (satu percobaan awal dan tiga coba ulang) dengan jeda bertingkat, **When** Tailscale aktif, **Then** sistem memakai Tailscale dan mencatat alasan pindah. Untuk SOS, aturan FR-018 berlaku.
2. **Given** koneksi lokal gagal dan Tailscale tidak aktif, **When** percobaan habis, **Then** perangkat ditandai offline dengan alasan yang jelas, tanpa kegagalan diam-diam.

---

### User Story 3 - Memilih ulang saat jaringan berganti (Priority: P2)

Perangkat pindah dari Wi-Fi ke seluler atau ke Wi-Fi lain. Sistem memilih jalur ulang tanpa perlu dibuka ulang oleh pengguna.

**Why this priority**: Pergantian jaringan sering terjadi di perangkat anak. Tanpa ini, sinkron putus sampai aplikasi dibuka ulang.

**Independent Test**: Ganti jaringan saat sesi aktif, lalu pastikan jalur dipilih ulang dan sinkron pulih.

**Acceptance Scenarios**:

1. **Given** sinkron lewat jalur lokal, **When** jaringan berganti, **Then** jalur dievaluasi ulang tanpa polling terus-menerus.
2. **Given** jaringan baru tidak mendukung jalur lokal, **When** jalur dievaluasi ulang, **Then** sistem memakai Tailscale bila tersedia.

---

### User Story 4 - Pairing ulang tidak menghapus jalur jarak jauh diam-diam (Priority: P1)

Orang tua memasangkan ulang perangkat. Bila pairing ulang tidak membawa konfigurasi jalur jarak jauh, sistem memberi tanda dan meminta konfirmasi sebelum jalur lama dihapus.

**Why this priority**: Penghapusan diam-diam membuat perangkat tidak bisa dijangkau lagi tanpa penjelasan. Ini masalah yang sudah terbukti di kode.

**Independent Test**: Pasangkan ulang tanpa konfigurasi jalur jarak jauh, lalu pastikan jalur lama tetap ada sampai dikonfirmasi.

**Acceptance Scenarios**:

1. **Given** jalur jarak jauh tersimpan di HP, **When** pairing ulang tidak membawa konfigurasi jalur, **Then** jalur lama tidak dihapus dan sistem memberi tanda "jalur jarak jauh tidak dibawa".
2. **Given** tanda itu tampil dan orang tua sudah mengonfirmasi di dialog yang dibuka lewat tombol "Pasangkan ulang tanpa Tailscale", **When** pairing berikutnya selesai, **Then** jalur lama dihapus di HP. Pencatatan kejadian (catatan jalur remote hilang) memakai pembangkit nomor pelacakan dari T005 dan tidak menunggu PR 170 (L5, R5-M2). konfigurasi jarak jauh dasbor di dasbor tidak dihapus oleh alur ini.

---

### User Story 5 - Penemuan dasbor tanpa mengetik alamat (Priority: P1)

Perangkat anak menemukan dasbor di jaringan lokal secara otomatis. Alamat IP yang berubah tidak memutus identitas.

**Why this priority**: Alamat IP sering berubah karena DHCP. Identitas harus tetap valid.

**Independent Test**: Ubah alamat IP dasbor, lalu pastikan perangkat anak menemukannya lagi dan mengenali identitasnya.

**Acceptance Scenarios**:

1. **Given** dasbor sudah dipasangkan, **When** alamat IP-nya berubah, **Then** perangkat anak menemukan dasbor lewat penemuan lokal dan tetap mengenalinya.
2. **Given** alamat IP berubah dan penemuan lokal gagal, **When** sinkron dicoba, **Then** jalur Tailscale dipakai.
3. **Given** penemuan lokal menemukan kandidat alamat, **When** sambungan TLS ke kandidat itu tidak cocok dengan pin sertifikat tersimpan, **Then** token tidak dikirim, kandidat diabaikan, dan host tersimpan tidak berubah.

---

### Edge Cases

- Jaringan berganti di tengah sinkron: sinkron itu selesai dengan jalur offline dan alasan alasan jaringan berganti (kontrak bagian 3, R8). Sinkron berikutnya mulai dari LAN lagi (R1) setelah jeda 1000 ms, dan bila LAN gagal, Tailscale dipakai (R2 sampai R4).
- Dua jalur sama-sama gagal: perangkat ditandai offline, kebijakan terakhir tetap berlaku.
- QR pairing lama (tanpa penanda baru) masih dipindai: harus tetap diterima.
- Dasbor versi lama yang tidak mengirim Correlation ID: harus tetap bisa sinkron.
- Perangkat sudah dipasangkan sebelumnya: sinkron berjalan tanpa pairing ulang.
- Penemuan lokal menemukan dua dasbor dengan nama sama: sidik sertifikat yang menentukan, bukan nama.
- Shim Tailscale gagal saat sinkron sedang berjalan: jalur lokal tetap dipakai, dan pemilihan berikutnya memakai alasan alasan Tailscale tidak ada (FR-012).
- Tailscale terpilih tetapi sambungannya gagal di tengah sinkron: sisa percobaan LAN dilanjutkan dalam sinkron yang sama (R3). Bila sisa habis, sinkron gagal dengan alasan alasan Tailscale tidak ada (kontrak bagian 3, R5 dan R9). Data tetap di HP dan dicoba lagi pada sinkron berikutnya, yang mulai dari LAN (R1).
- SOS ditekan saat sinkron lain sedang menunggu jeda: jeda dihentikan dan keputusan berikutnya memakai penanda SOS mendesak (kontrak bagian 4). Bila sinkron sedang mengirim data, SOS dikirim segera sesudahnya.
- Kunci Tailscale ditolak saat sinkron LAN berhasil: sinkron tetap lewat LAN, dan peringatan FR-013 tetap tampil.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Sistem MUST memilih jalur lokal terlebih dahulu, lalu Tailscale bila jalur lokal gagal dan Tailscale tersedia (status shim aktif, lihat kontrak jalur dan peristiwa bagian 1). Untuk SOS berlaku FR-018.
- **FR-002**: Sistem MUST mencoba ulang jalur lokal tiga kali (empat percobaan termasuk percobaan awal) dengan jeda 2, 5, dan 10 detik dan batas sambung 3 detik per percobaan (batas baca 5 detik dari kode), sebelum pindah atau menandai offline. Untuk SOS berlaku FR-018.
- **FR-003**: Sistem MUST mengevaluasi ulang jalur saat ada peristiwa perubahan jaringan dari sistem, dan saat sinkron berikutnya dimulai. Peristiwa jaringan menandai jalur lama usang dan memicu satu sinkron dengan jeda 1000 ms agar peristiwa beruntun digabung. Pemilihan jalur terjadi di dalam sinkron. Tidak ada timer polling.
- **FR-004**: Sistem MUST mengenali dasbor dari sidik sertifikat (pin TLS), bukan dari alamat IP atau ID dari penemuan jaringan lokal.
- **FR-005**: Sistem MUST menemukan dasbor di jaringan lokal secara otomatis bila alamat IP berubah. Kandidat hanya dipakai setelah sambungan TLS cocok dengan pin sertifikat tersimpan; token tidak dikirim sebelum itu. Urutannya: pin TLS, lalu token. ID dari penemuan jaringan lokal tidak dipakai sebagai bukti identitas, karena sertifikat dasbor dibuat sekali dan dipakai terus. Bila sertifikat berganti dan pin tidak cocok, HP tidak pernah menerima pin baru otomatis. Pesan "Sertifikat dasbor tidak cocok. Pasangkan ulang bila dasbor baru dipasang ulang." tampil di baris status HP untuk host tersimpan, hanya bila penemuan juga gagal, dan hilang saat sinkron berhasil. Peristiwanya dicatat tanpa nilai pin. Kandidat penemuan jaringan lokal yang tidak cocok cukup diabaikan. Perangkat tanpa pin sertifikat tersimpan tidak memakai penemuan otomatis.
- **FR-006**: Respons pairing MUST memberi tanda bila konfigurasi jalur jarak jauh tidak dibawa, dan dasbor MUST menampilkan tanda itu di daftar status perangkat.
- **FR-007**: Pairing ulang MUST NOT menghapus konfigurasi jalur jarak jauh yang tersimpan di HP tanpa konfirmasi eksplisit dari orang tua di dasbor. Dialog konfirmasi muncul saat orang tua menekan "Pasangkan ulang tanpa Tailscale", bila dasbor tidak punya konfigurasi remote dan ada HP terpasang dengan catatan tanda jalur remote terbawa aktif. Kode dan QR tetap tampil. "Batal" berarti kode tidak diganti dan semua pengaturan tetap utuh. Konfirmasi melekat pada kode baru itu; tanpa konfirmasi, pairing ulang mempertahankan jalur lama. "Kode baru" tidak membuka dialog dan selalu mempertahankan jalur lama (H2). HP hanya menghapus alamat jarak jauh dan kunci bila respons pairing membawa konfigurasi baru atau konfirmasi penghapusan jalur remote aktif (kontrak bagian 6). Alur ini tidak pernah menghapus konfigurasi jarak jauh dasbor di dasbor.
- **FR-008**: Setiap keputusan akhir jalur MUST dicatat dengan Correlation ID dan alasan hasilnya, tanpa token, kode pairing, atau data anak di log.
- **FR-009**: Perubahan MUST bersifat aditif terhadap protokol. QR dan respons pairing dari versi sebelumnya MUST tetap diterima.
- **FR-010**: Kegagalan jalur MUST tetap membiarkan sinkronisasi kebijakan yang sudah tersimpan lokal berjalan. Teks "Koneksi tertahan" (kontrak 5a) tampil selama jalur gagal, tanpa layar baru.
- **FR-011**: Sistem MUST tidak menganggap alamat IP dalam QR sebagai satu-satunya tujuan. Pesan "Tidak ada jaringan lokal..." (kontrak 5a) tampil hanya bila tidak ada antarmuka LAN aktif; Wi-Fi lokal tanpa internet tetap diterima (M9).
- **FR-012**: Kegagalan shim Tailscale (belum punya kunci, tidak bisa dijalankan, atau gagal tersambung) MUST tetap membiarkan jalur lokal berjalan. Kegagalan itu dilaporkan sebagai alasan alasan Tailscale tidak ada.
- **FR-013**: Bila Tailscale menolak kunci sekali pakai dengan alasan status kunci ditolak, dasbor MUST menampilkan satu pesan tetap yang meminta orang tua membuat kunci baru lalu memasangkan ulang dari dasbor. Pesan itu tampil kapan pun shim melaporkan status kunci ditolak, termasuk saat sinkron lewat LAN berhasil, sebagai baris peringatan di daftar status per perangkat yang sudah ada. Android MUST melaporkan penolakan itu lewat status sinkron. Penolakan itu MUST NOT menghapus jalur LAN, kebijakan tersimpan, atau konfigurasi jalur jarak jauh di dasbor.
- **FR-014**: (dihapus 2027-01-02, H6). Jarak minimum antarpemilihan tidak pernah aktif. Nomor tidak dipakai ulang.
- **FR-015**: Unggahan log klien ke layanan Tailscale MUST dimatikan sebelum node berjalan. Nama node MUST berbentuk awalan pagari- diikuti id acak yang disimpan di HP dan tidak diturunkan dari model perangkat, nama anak, atau id perangkat. Dasbor menampilkan nama HP seperti biasa. Cara mematikan unggahan dan bentuk nama ada di plan, bagian Rincian teknis. Nama acak berlaku pada start berikutnya, juga untuk node lama, bila shim menerima nama di setiap start (M11; bukti T170, T164). Bila T170 gagal, state node tidak dihapus: HP mencoba lagi pada start berikutnya dan mencatat kode alasan (R3-M11). Dibuktikan lewat tes (T078, T080, T081).
- **FR-016**: Jalur Tailscale MUST nonaktif secara bawaan. Jalur diaktifkan oleh pairing dengan konfigurasi remote (AMB-16). Tanpa konfigurasi remote, tidak ada koneksi ke layanan koordinasi Tailscale, dan LAN tetap berjalan. Gerbang node terbuka bila alamat jarak jauh ada dan (auth key ada atau penanda "sudah terdaftar" tersimpan). Penanda ditulis hanya setelah pendaftaran berhasil. HP lama dimigrasikan sekali saat versi baru pertama jalan; sesudah itu hanya penanda atau auth key yang dihitung (M5, M6). Node dijalankan hanya (a) saat pendaftaran pairing, di latar belakang dengan batas 30 detik dan tanpa ditunggu pairing, atau (b) setelah percobaan LAN pertama gagal. Node yang dinyalakan untuk pendaftaran berhenti setelah pendaftaran selesai, atau ditutup bila melewati 30 detik (M1). Node yang dinyalakan untuk sinkron berhenti setelah 5 menit tanpa kebutuhan (percobaan LAN gagal atau lalu lintas Tailscale berhasil), diperiksa di setiap sinkron. Tes: T092, T120, dan T123.
- **FR-017**: Pagari MUST NOT mengirim lokasi GPS atau data lokasi anak ke Tailscale, termasuk lewat metadata node, nama node, dan log. Pagari tidak mengisi kolom lokasi node (bukti: research.md). Perkiraan lokasi dari alamat IP dilakukan layanan Tailscale dan tidak bisa dicegah dari sisi Pagari; ini dinyatakan jujur di Assumptions (tes: T096).
- **FR-018**: Sinkron yang dipicu SOS MUST memakai jalur cepat: sambungan langsung dicoba sekali; bila gagal dan Tailscale up, Tailscale dipakai pada percobaan itu juga (kontrak bagian 3, R3a). Bila Tailscale belum up, percobaan LAN lanjut dan jalur diputuskan ulang di setiap percobaan. Tekan SOS memicu sinkron segera. Penanda penanda SOS mendesak bernilai true selama antrean SOS tidak kosong, sehingga SOS yang gagal terkirim tetap memakai jalur cepat saat dicoba lagi. SMS cadangan SOS dikirim setelah percobaan LAN pertama gagal, seperti sekarang. Pemicu lain tidak memakai jalur cepat. Setiap SOS sudah punya id (ID unik di antrean SOS, dikirim sebagai ID), dan dasbor menolak id ganda, sehingga SOS yang dicoba ulang tidak tercatat dua kali (M4, H5; tes T157).
- **FR-019**: Dasbor MUST mengumumkan diri di jaringan lokal lewat penemuan jaringan lokal dengan nama awalan pagari- ditambah id acak yang dibuat sekali saat pemasangan dasbor. Bila pengumuman gagal, kejadian dicatat dan dasbor tetap berjalan.
- **FR-020**: Kunci sekali pakai MUST mengikuti aturan berikut. Bila alamat jarak jauh sama dan HP sudah terdaftar, state dipertahankan; kunci baru mengikuti aturan tunggal (R3-H6). Bila alamat jarak jauh berbeda atau kunci pernah ditolak, state lama dihapus sebelum mendaftar. Kunci yang ditolak dibuang meskipun start gagal. Status status kunci ditolak tersimpan sampai ada kunci baru atau node berhasil up. Hanya teks server galat kunci tidak valid dari Tailscale yang dihitung status kunci ditolak (A1). galat kunci kedaluwarsa, galat kunci dicabut, dan galat lain (termasuk pembatasan laju) menjadi alasan Tailscale tidak ada; kunci tetap disimpan, dan galat dicatat tanpa teks mentah (kontrak bagian 4, H9). Bila node yang sudah terdaftar meminta login ulang, state dihapus dan kunci baru dari pairing dipakai (M2). Aturan tunggal kunci baru (H6, R3-H6): kunci baru selalu disimpan terenkripsi, lalu node dicoba sekali selama 30 detik. Node menyala: kunci dibuang dan state dipertahankan. status perlu login ulang: state dihapus dan kunci dipakai. Gagal jaringan: kunci tetap disimpan. Selama status perlu login ulang, status tailnet = status belum siap.

### Key Entities *(include if feature involves data)*

- **Jalur koneksi**: cara sambung yang dipilih untuk satu sinkron, bisa lokal atau Tailscale, dengan alasan dan waktu pemilihan.
- **Konfigurasi jalur jarak jauh**: alamat dan kunci Tailscale yang dikirim orang tua, disimpan terpisah dari identitas perangkat.
- **Identitas dasbor**: pin sertifikat (sidik sertifikat) yang dipakai untuk mengenali dasbor. Alamat IP dan nama penemuan jaringan lokal bukan bukti identitas.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Sinkron dua perangkat di jaringan lokal yang sama berhasil pada 10 dari 10 percobaan uji tiruan Android (T162), tanpa Tailscale aktif. Uji loopback di opg-net hanya menyimulasikan aturan (M10).
- **SC-002**: Saat jalur lokal diblokir dan Tailscale aktif, sinkron non-SOS pertama yang memakai Tailscale berhasil setelah empat percobaan lokal gagal (satu percobaan awal dan tiga coba ulang dengan jeda 2, 5, 10 detik, batas sambung 3 detik per percobaan). Diukur pada 10 dari 10 percobaan uji tiruan Android (T163). Bukti fisik di perangkat Android fisik menunggu T073 dan Phase 12.
- **SC-003**: Setiap keputusan menghasilkan satu baris log; baris terakhir per sinkron adalah hasil akhir (catatan pemilihan jalur, catatan jalur offline, atau catatan pindah jaringan). Baris itu memuat Correlation ID yang sama untuk satu sinkron (nomor pelacakan) dan alasan, tanpa data sensitif.
- **SC-004**: Pairing ulang tanpa konfigurasi jalur jarak jauh tidak menghapus konfigurasi lama di HP dalam 100% percobaan uji.
- **SC-005**: Pairing Wi-Fi ke perangkat Android fisik berhasil dan tercatat, dengan 10 dari 10 percobaan pemindaian berhasil. Menunggu Phase 12.
- **SC-006**: SOS memakai Tailscale setelah satu percobaan LAN gagal bila Tailscale up. Diukur pada 10 dari 10 percobaan uji tiruan Android (T163).

### Rujukan persetujuan untuk jawaban di atas

- **Penempatan keputusan jalur di Rust dan FFI:** **diperbarui oleh kartu** cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A, setelah perangkat dikeluarkan). Persetujuan asal (dicabut karena approves_nothing): "Ya setuju" pada 2026-12-29 18:04 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKEYV9TQbCoKkeCGWh7EV3YS) dan "Ya saya setuju. Itu yang dibutuhkan" pada 2026-12-29 17:00 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKRg9Zjsnrq9HuB5Xpouz7cm). Kedua pesan ditandai approves_nothing setelah perangkat dihapus. Pembaruan: pilihan "Ya, keempatnya masih berlaku" pada kartu cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2027-01-01 07:28 UTC).
- **Jalur Tailscale nonaktif secara bawaan, dan pengecualian Prinsip II:** persetujuan asal lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6pqbMojWvSPZvv4fcUh1Ce (2026-12-31, dicabut karena approves_nothing) **disetujui ulang** lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A). Pembaruan yang terbaca: "Ya" atas rekomendasi A pada cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco (2027-01-01 23:42 UTC). Prinsip II dirujuk ke cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco, dengan penyimpangan yang disetujui: Tailscale dipakai walau LAN berada di Wi-Fi yang sama, sehingga syarat "jaringan berbeda" di teks Prinsip II tidak dipenuhi. Pengecualian Prinsip VIII (kode Wi-Fi di Android) disetujui lewat cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18 ("Ya opsi A", 2027-01-02 00:18 UTC, asal; berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt, 2027-01-02 04:57 UTC). Catatan ini tercatat di plan, Complexity Tracking; perkiraan lokasi IP (Prinsip IV) tidak perlu pengecualian karena konstitusi 2.2.0 sudah mengizinkannya. Konstitusi 2.2.0 tidak memuat pengecualian Wi-Fi itu.
- **Penanda `urgent` untuk SOS:** **disetujui Rezza** lewat cmsg_016kTmogb9rJ9QiMZT9oyoNKXtB1cdTfmK6SupvX7853yU (2027-01-02 04:31 UTC, pilihan A, asal), dan berlaku: kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A).
- **Nomor pelacakan (`cid`) di `PathInputs`:** **disetujui Rezza** lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A). Nomor ini bukan data anak; hanya menyatukan catatan satu sinkron.
- **Tombol "Pasangkan ulang tanpa Tailscale" (FR-007, pemicu dialog):** **disetujui Rezza** lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW (2027-01-02 10:42:39 UTC, pilihan "A. Ya, tombol terpisah"). Tombol ini tidak membuka dialog dari "Kode baru".
- **Orang tua mengonfirmasi penghapusan jalur remote di dasbor:** keputusan koordinator, bukan persetujuan Rezza. Anak tidak boleh menjadi pihak yang mengonfirmasi.
- Jawaban teknis lain di sesi ini (batas waktu, jeda, alasan `no_tailscale` dan `key_rejected`, koneksi LAN, pendaftaran 30 detik, penemuan lokal, Correlation ID sementara) adalah keputusan koordinator atau agen, bukan persetujuan Rezza.

## Assumptions

Jawaban untuk ambiguitas hasil analisa (AMB-01 sampai AMB-22), ditulis di spec, bukan hanya di laporan:

- AMB-01 (arti "netral" untuk nama node): nama berbentuk awalan pagari- diikuti id acak yang disimpan di HP. Tidak memuat model perangkat, nama anak, atau id perangkat. Keputusan koordinator.
- AMB-02 (format sidik): SHA-256 dari sertifikat DER, hex huruf kecil, dibandingkan utuh. Bukan PIN.
- AMB-03 (tempat auth key dan host di Android): memakai penyimpanan yang sudah dipakai kunci jarak jauh. Tidak pernah dicatat.
- AMB-04 (waktu pilihan sebelumnya): dihapus bersama R7 (2027-01-02, H6).
- AMB-05 (R7 pada keputusan awal dan fallback): dihapus bersama R7 (2027-01-02, H6).
- AMB-06 (jumlah percobaan selesai saat peristiwa jaringan): peristiwa jaringan menandai jalur lama usang dan memicu satu sinkron dengan jeda 1000 ms. Jeda ini ada di Android, karena inti bersama tidak punya timer. Bila sinkron sedang berjalan, sinkron itu dihentikan (alasan jaringan berganti) dan sinkron baru dimulai setelah jeda. Keputusan koordinator; jeda 1000 ms keputusan agen.
- AMB-07 (kapan status kunci ditolak dihapus): saat ada kunci baru atau node berhasil up (FR-020, kontrak bagian 4). Sinkron LAN yang sukses saja tidak menghapusnya. Keputusan koordinator, U8.
- AMB-08 (sumber waktu di Android): jam monotonik perangkat, hanya untuk jeda debounce 1000 ms. inti bersama tidak punya jam sendiri.
- AMB-09 (sinkron berikutnya setelah penanda sinkron terputus): mulai dari LAN lagi (R1), lalu Tailscale bila LAN gagal. Keputusan koordinator.
- AMB-10 (auth key setelah pendaftaran): dihapus dari penyimpanan setelah pendaftaran tailnet berhasil, karena Prinsip IV mengizinkannya hanya saat pendaftaran. Keputusan agen, mudah dibalik.
- AMB-11 (peristiwa jaringan tanpa sinkron berjalan): peristiwa itu memulai satu sinkron setelah jeda 1000 ms, sesuai AMB-06. Tidak ada keputusan ditunda. Keputusan koordinator.
- AMB-12 (pemicu dialog FR-007): dialog pairing ulang dibuka dari tombol "Pasangkan ulang tanpa Tailscale" dan dibuat di T119, karena belum ada di dasbor. Keputusan koordinator (H2, 2027-01-02).
- AMB-13 (alasan dan alasan jalur saat LAN sukses dengan status kunci ditolak): alasan tetap alasan LAN dipilih. Android menurunkan alasan jalur = status kunci ditolak dari status tailnet yang ia laporkan. keputusan jalur tidak punya field itu. Keputusan koordinator, I4.
- AMB-14 (batas 3000 ms): berlaku untuk setiap percobaan sambungan LAN, termasuk sambungan TLS ke kandidat penemuan. Penemuan penemuan jaringan lokal punya batas waktu sendiri (AMB-15). Keputusan agen.
- AMB-15 (penemuan penemuan jaringan lokal): sekali per siklus setelah percobaan pertama gagal, paling lama 3000 ms, berjalan bersamaan dengan jeda dan tidak menambah waktu siklus. Keputusan koordinator, U5.
- AMB-16 (aktivasi Tailscale): aktif saat pairing dengan konfigurasi remote, dan mati tanpa konfigurasi itu. Sakelar ada di spec terpisah. Keputusan agen.
- AMB-17 (kapan status kunci ditolak dilaporkan): shim melaporkan saat pendaftaran atau saat sinkron. Penolakan setelah pendaftaran sukses hanya dilaporkan bila shim mengembalikan status itu. Keputusan agen.
- AMB-18 (auth key yang ditolak): dibuang meskipun start gagal (FR-020). Keputusan koordinator, U7 dan M7.
- AMB-19 (pemicu sinkron): sinkron yang sudah dijadwalkan aplikasi, bukan timer baru. Modul jalur tidak punya timer. Keputusan agen.
- AMB-20 (perubahan jenis transport): dipakai bila jenis transport berubah, misalnya Wi-Fi ke seluler. Keputusan agen.
- AMB-21 (kapan node berhenti): node untuk sinkron berhenti setelah 5 menit tanpa kebutuhan, diperiksa di setiap sinkron, sesuai aturan RemoteSupervisor yang sudah ada. Node untuk pendaftaran berhenti setelah pendaftaran selesai. Keputusan koordinator (2027-01-02 04:49 UTC), menggantikan keputusan agen sebelumnya.
- AMB-22 (arti penanda SOS mendesak): true selama antrean SOS tidak kosong. Keputusan koordinator, A1.

Ketergantungan, bukan ambiguitas (perilaku sudah jelas; tombol pemicu sudah disetujui maintainer, kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW): diagnosis sambungan fisik di perangkat Android (T073, SC-002, SC-005); pembangkit Correlation ID dari T005 (T066, T067, T112; tidak menunggu PR 170, R5-M2); tampilan dasbor untuk jalur, di spec terpisah. Potongan 1, 2, 3a, dan 4 bisa dibangun tanpa 045; Potongan 3b menunggu PR-0 045 (R7-M5); yang digabung belakangan menggabungkan (merge) cabang utama ke branch-nya, tanpa rebase dan tanpa force push, lalu membangkitkan ulang bindings; uji BATAL dijalankan di uji gabungan setelah 045 masuk main (R5-M3, R6-M1, R6-M2).

- Kode alasan jalur dan teks tetapnya didefinisikan di kontrak jalur dan peristiwa bagian 5 dan 5a. Keadaan status tailnet ada di bagian 1.
- Istilah: "jalur remote" dan "Tailscale" merujuk ke jalur yang sama. Nama berkas dan kunci teknis ada di plan.
- Model perangkat: Prinsip IV mengizinkan model atau arsitektur perangkat sebagai informasi klien. Bahwa model perangkat tidak ikut terkirim ke layanan Tailscale baru terbukti setelah T097 lulus; sampai itu, statusnya "berdasarkan kode" (rincian di plan).
- Lokasi: Pagari tidak mengisi lokasi GPS atau data lokasi anak, dan tidak mengisi kolom lokasi node (FR-017). Layanan Tailscale bisa memperkirakan lokasi dari alamat IP publik; itu di luar kendali Pagari dan dinyatakan di Prinsip IV.
- Metadata yang diterima layanan koordinasi Tailscale, menurut dokumentasi resmi: kunci publik node dan mesin, alamat IP, versi klien, sistem operasi, model perangkat, perkiraan lokasi dari alamat IP (bukan GPS), dan log koneksi antarperangkat (pasangan node dan alamat IP publik). Log klien tidak diunggah ke log.tailscale.com (FR-015).
- Jalur Tailscale nonaktif secara bawaan dan hanya aktif setelah HP anak masuk tailnet dengan kunci sekali pakai saat pairing. Yang dikirim ke layanan koordinasi Tailscale (pihak ketiga) adalah kunci sekali pakai dan metadata node. Catatan terenkripsi tidak dikirim ke sana. Ketergantungan ini pernah disetujui Rezza (2026-12-31 03:31 UTC). Persetujuan itu dicabut karena perangkat dihapus, lalu **disetujui ulang** lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC). Tailscale tertanam di HP anak; dasbor desktop tetap memakai Tailscale terpisah (cmsg_016kTmogb9rJ9QiMZT9oyoNKUsEJvKpFXt7kEg3sjNU2qt, 2027-01-02 00:43 UTC), di luar lingkup jalur HP spec ini.
- Urutan jalur LAN lalu Tailscale dipilih karena jalur lokal paling cepat dan tidak melibatkan pihak ketiga.
- Angka coba ulang 3 kali dengan jeda 2, 5, dan 10 detik dikunci sebagai nilai tetap di contracts bagian 1, tidak dikonfigurasi dari luar. Keputusan agen.
- Alamat IP tidak dipakai sebagai identitas. Pemilihan memakai sidik (pin TLS).
- Izin lokasi di Android tidak diminta untuk membaca jaringan Wi-Fi. Pesan koneksi tertahan memakai teks umum.
- Kunci sekali pakai dikonsumsi saat HP anak mendaftar ke tailnet saat pairing. Penolakan kunci (kedaluwarsa, sudah dipakai, atau dicabut) bisa terjadi saat pendaftaran itu atau saat sinkron berikutnya, dan hanya galat kunci tidak valid dari Tailscale yang dilaporkan sebagai status kunci ditolak (FR-013, A1). Teks lain dilaporkan sebagai alasan Tailscale tidak ada. Aplikasi tidak menebak masa berlakunya.
- UI tampilan jalur, sakelar, dan layar baru ada di spec terpisah dan tidak masuk spec ini.
- Konfirmasi penghapusan jalur jarak jauh (FR-007) memakai dialog pairing ulang di dasbor, dibuka dari tombol "Pasangkan ulang tanpa Tailscale", dibuat di T119. Judul dan isi dialog ada di contracts bagian 5a, memakai istilah "Pasangkan" dari glosarium. Tombol "Batal" tidak mengganti kode dan membiarkan konfigurasi utuh. Keputusan koordinator yang ditetapkan sebagai keputusan final tanpa menunggu maintainer; bisa diubah.
- Diagnosis sambungan antar-perangkat di perangkat Android fisik belum selesai. Pengujian fisik SC-005 bergantung pada hasil diagnosis itu. Dikerjakan Rezza (T073), hasilnya dicatat di catatan riset lokal.
- Correlation ID dan larangan data di log mengikuti spec 045.
- Spec fondasi Correlation ID untuk seluruh repo menyusul setelah spec ini.
- Pemilik koneksi LAN adalah Android. Batas 3000 ms diterapkan Android dari nilai kontrak. Keputusan agen dari kode yang ada.
- Peristiwa jaringan (FR-003) adalah perubahan status jaringan dari sistem Android: tersedia, hilang, atau jenis transport berubah. Keputusan agen.
- Bukti kode untuk penemuan dan pin dipindah ke plan, bagian Rincian teknis.
