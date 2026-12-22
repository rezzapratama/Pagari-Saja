# Feature Specification: Kesehatan Izin Anak

**Feature Branch**: `020-kid-permission-health`

**Created**: 2026-12-22

**Status**: Draft

**Input**: User description: "Lanjutkan ide adopsi dari bedah AirDroid: checklist izin dan kesehatan izin anak, dengan status yang terlihat oleh orang tua."

## Clarifications

### Session 2026-12-22

- Q: Kemampuan mana yang berstatus inti, sehingga tombol selesai baru aktif? → A: Empat inti: aksesibilitas, tampilan di atas aplikasi lain, akses data pemakaian, akses notifikasi. Lokasi, deteksi konten sosial, dan pembatasan situs opsional.
- Q: Di mana checklist izin tampil di aplikasi anak? → A: Onboarding pertama menampilkan checklist penuh, lalu bagian Izin di layar utama menyediakan daftar yang sama.
- Q: Apa yang terjadi pada perlindungan yang sudah bisa berjalan saat mode terbatas? → A: Kemampuan yang tersedia tetap jalan. Hanya kemampuan dengan izin hilang yang dimatikan.
- Q: Apakah optimasi baterai masuk checklist? → A: Ya, sebagai baris opsional dengan tombol ke pengaturan baterai. Tidak menghalangi tombol selesai.
- Q: Seberapa rinci status izin di dashboard orang tua? → A: Ringkasan tiga status, lalu semua baris kemampuan dengan baris bermasalah di atas.
- Q: Bagaimana banner mode terbatas menyebut masalahnya? → A: Banner menyebut kemampuan inti yang tidak aktif. Tidak ada state mode baru.
- Q: US3 menyebut penyaring panggilan, padahal katalog v1 hanya 8 kemampuan? → A: Hapus contoh itu. Skenario memakai pembaca status palsu yang melaporkan "tidak didukung".
- Q: Bagaimana target 10 detik dipenuhi dengan polling 30 detik? → A: Kirim status segera setelah status izin berubah. Polling 30 detik tetap sebagai cadangan.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Anak menyelesaikan checklist izin (Priority: P1)

Seorang wali memasang aplikasi anak di perangkat baru. Anak membuka aplikasi dan melihat satu daftar kemampuan. Setiap baris menjelaskan manfaatnya, status saat ini, dan satu tombol untuk memperbaiki. Anak menyelesaikan daftar tanpa harus mencari menu pengaturan sistem sendiri.

**Why this priority**: Perlindungan tidak berfungsi tanpa izin. Layar ini adalah gerbang semua fitur lain.

**Independent Test**: Pasang aplikasi di perangkat bersih. Selesaikan daftar. Periksa bahwa setiap kemampuan berstatus aktif atau dijelaskan sebagai tidak didukung.

**Acceptance Scenarios**:

1. **Given** perangkat baru tanpa izin, **When** anak membuka aplikasi, **Then** aplikasi menampilkan daftar kemampuan dengan status tidak aktif dan alasan singkat.
2. **Given** satu izin belum diberikan, **When** anak menekan tombol perbaikan, **Then** aplikasi membuka layar sistem yang tepat untuk izin itu.
3. **Given** anak kembali dari pengaturan sistem, **When** layar daftar tampil lagi, **Then** status setiap baris diperbarui tanpa membuka ulang aplikasi.
4. **Given** semua izin inti sudah diberikan, **When** daftar diperiksa, **Then** tombol selesai aktif dan daftar menunjukkan perlindungan penuh.
5. **Given** izin inti belum lengkap, **When** anak menekan lewati, **Then** aplikasi tetap berjalan dengan mode terbatas dan menampilkan kemampuan yang mati.

---

### User Story 2 - Orang tua melihat kesehatan izin (Priority: P2)

Orang tua membuka dashboard dan melihat ringkasan kesehatan izin anak: lengkap, sebagian, atau tidak ada. Ringkasan menyebut kemampuan yang mati dan waktu perubahan terakhir.

**Why this priority**: Orang tua perlu tahu mengapa laporan kosong atau kontrol tidak bekerja. Tanpa ini, masalah tampak seperti bug.

**Independent Test**: Ubah satu izin di perangkat anak. Periksa bahwa dashboard menampilkan status baru dan kemampuan yang terdampak dalam waktu singkat.

**Acceptance Scenarios**:

1. **Given** semua izin inti aktif, **When** orang tua membuka dashboard, **Then** ringkasan menampilkan status lengkap.
2. **Given** izin aksesibilitas dicabut, **When** orang tua membuka dashboard, **Then** ringkasan menampilkan status sebagian dan menyebut kontrol aplikasi serta waktu.
3. **Given** perangkat anak offline, **When** orang tua membuka dashboard, **Then** dashboard menampilkan status terakhir dengan label waktu yang jelas.

---

### User Story 3 - Anak memperbaiki izin dari satu layar (Priority: P3)

Anak melihat baris bermasalah dengan penjelasan pendek. Anak tidak perlu memahami istilah teknis. Setiap baris menyebut apa yang berhenti bekerja jika izin tidak diberikan.

**Why this priority**: Anak adalah pengguna yang menyelesaikan daftar. Kejelasan menentukan tingkat penyelesaian.

**Independent Test**: Uji dengan pengguna awam. Minta mereka menjelaskan fungsi setiap baris setelah membaca.

**Acceptance Scenarios**:

1. **Given** izin notifikasi belum aktif, **When** anak membaca baris itu, **Then** teks menyebut bahwa orang tua tidak menerima metadata notifikasi.
2. **Given** pembaca status melaporkan sebuah kemampuan tidak didukung, **When** anak melihat baris itu, **Then** status bertulis "tidak didukung" dan bukan "gagal".
3. **Given** izin diberikan lalu dicabut lagi, **When** daftar dibuka, **Then** baris kembali berstatus tidak aktif.

---

### User Story 4 - Wali menerima peringatan saat izin dicabut (Priority: P4)

Saat izin inti dicabut, wali menerima peringatan. Peringatan menggabungkan beberapa pencabutan dalam satu kejadian.

**Why this priority**: Ini melengkapi peringatan keamanan yang sudah dijanjikan di fitur kontrol keamanan anak, dengan fokus pada kesehatan izin.

**Independent Test**: Cabut dua izin berurutan. Periksa jumlah dan isi peringatan.

**Acceptance Scenarios**:

1. **Given** izin inti dicabut, **When** perangkat masih terhubung, **Then** wali menerima satu peringatan berisi kemampuan yang terdampak.
2. **Given** dua izin dicabut dalam satu menit, **When** peringatan dikirim, **Then** wali menerima satu ringkasan gabungan.

---

### Edge Cases

- Izin dicabut saat aplikasi berjalan atau saat layanan dihentikan sistem.
- Produsen perangkat menghentikan layanan latar belakang.
- Optimasi baterai aktif dan layanan tidak dapat dimulai ulang.
- Versi sistem operasi tidak memiliki kemampuan tertentu.
- Anak menekan selesai saat izin inti masih kurang.
- Anak menolak izin lokasi sepanjang waktu dan hanya memberi saat aplikasi dipakai.
- Dua profil anak pada satu perangkat, atau satu akun di dua perangkat.
- Perangkat offline saat status berubah.
- Pembaruan aplikasi mencabut akses notifikasi.
- Layanan aksesibilitas aktif di pengaturan tetapi prosesnya berhenti.

## Requirements *(mandatory)*

### Functional Requirements

**Daftar kemampuan dan status**

- **FR-001**: Aplikasi anak MUST menampilkan satu daftar kemampuan yang relevan. Minimal: batas penggunaan aplikasi, tampilan di atas aplikasi lain, akses data pemakaian, akses notifikasi, lokasi, deteksi konten sosial, pembatasan situs, dan optimasi baterai. Aksesibilitas ditampilkan sebagai syarat untuk kemampuan yang membutuhkannya. Optimasi baterai bersifat opsional.
- **FR-002**: Setiap baris MUST memuat nama kemampuan dalam bahasa awam, alasan manfaat, status nyata, dan satu tindakan perbaikan.
- **FR-003**: Status MUST berupa salah satu dari: aktif, tidak aktif, atau tidak didukung. Status MUST dihitung dari kondisi nyata, bukan dari catatan tersimpan.
- **FR-004**: Aplikasi MUST memeriksa ulang semua status setiap kali layar dibuka kembali. Aplikasi MUST menampilkan checklist penuh pada pembukaan pertama, dan MUST menyediakan daftar yang sama dari layar utama setelahnya.
- **FR-005**: Aplikasi MUST menandai izin inti secara terpisah dari izin opsional. Inti terdiri dari aksesibilitas, tampilan di atas aplikasi lain, akses data pemakaian, dan akses notifikasi. Lokasi, deteksi konten sosial, dan pembatasan situs bersifat opsional.
- **FR-006**: Tombol selesai MUST aktif hanya saat semua izin inti aktif atau tidak didukung.
- **FR-007**: Tombol lewati MUST selalu tersedia dan MUST memindahkan aplikasi ke mode terbatas. Mode terbatas MUST NOT menghentikan kemampuan yang izinnya sudah aktif. Hanya kemampuan dengan izin hilang yang dimatikan.

**Perbaikan izin**

- **FR-008**: Setiap tindakan perbaikan MUST membuka layar sistem yang tepat untuk kemampuan itu.
- **FR-009**: Aplikasi MUST menjelaskan dampak konkret saat izin tidak diberikan. Contoh: "orang tua tidak menerima metadata notifikasi".
- **FR-010**: Aplikasi MUST NOT meminta izin tanpa penjelasan di layar yang sama.
- **FR-011**: Aplikasi MUST menampilkan panduan singkat jika perbaikan butuh dua langkah, misalnya mengaktifkan layanan aksesibilitas.
- **FR-012**: Aplikasi MUST membedakan "belum diberikan" dari "tidak didukung perangkat".

**Mode terbatas dan kesehatan**

- **FR-013**: Aplikasi anak MUST menampilkan banner selama mode terbatas aktif. Banner MUST menyebut kemampuan yang mati.
- **FR-014**: Aplikasi MUST mengirim ringkasan kesehatan izin ke perangkat orang tua: lengkap, sebagian, atau tidak ada. Pengiriman MUST terjadi segera setelah status izin berubah, bukan hanya pada jadwal polling.
- **FR-015**: Ringkasan MUST memuat kemampuan yang mati, penyebab singkat, dan waktu perubahan terakhir.
- **FR-016**: Dashboard orang tua MUST menampilkan ringkasan itu dan MUST memberi label waktu jika data bukan data langsung. Dashboard MUST menampilkan semua baris kemampuan, dengan baris bermasalah di urutan pertama.
- **FR-017**: Wali MUST menerima peringatan saat izin inti dicabut. Peringatan MUST digabung menjadi maksimal satu pesan per 60 detik.
- **FR-018**: Peringatan MUST NOT dikirim berulang untuk kondisi yang sama tanpa perubahan status.

**Batasan dan transparansi**

- **FR-019**: Fitur MUST tetap berfungsi tanpa akun cloud dan tanpa server pengembang.
- **FR-020**: Aplikasi MUST NOT mencoba menyembunyikan indikator sistem operasi atau status perlindungan.
- **FR-021**: Fitur MUST melengkapi kontrol keamanan anak yang sudah ada, dan MUST NOT menggantikan persetujuan wali yang tercatat.
- **FR-022**: Aplikasi MUST menangani perangkat yang tidak memiliki kemampuan tertentu tanpa menampilkan kegagalan palsu.

### Key Entities *(include if feature involves data)*

- **Capability**: satu kemampuan perlindungan, misalnya batas aplikasi atau lokasi. Memiliki nama, alasan, tingkat inti atau opsional, dan syarat status.
- **Permission State**: status satu kemampuan pada satu waktu: aktif, tidak aktif, atau tidak didukung, dengan waktu periksa.
- **Health Snapshot**: ringkasan status semua kemampuan untuk satu perangkat anak: lengkap, sebagian, atau tidak ada, plus daftar kemampuan mati.
- **Remediation Step**: satu tindakan yang membuka layar sistem atau panduan untuk satu kemampuan.
- **Permission Alert**: peringatan gabungan yang dikirim ke wali saat status inti berubah.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Minimal 90% pengguna uji menyelesaikan izin inti tanpa bantuan dalam waktu kurang dari 5 menit.
- **SC-002**: Status setiap baris benar pada 100% kombinasi izin uji di minimal 3 perangkat dengan versi sistem berbeda.
- **SC-003**: Dashboard orang tua menampilkan status baru dalam waktu kurang dari 10 detik di jaringan lokal.
- **SC-004**: Minimal 9 dari 10 pengguna awam dapat menjelaskan fungsi setiap baris setelah membacanya.
- **SC-005**: 0 izin diminta tanpa penjelasan yang terlihat.
- **SC-006**: Status tetap benar setelah aplikasi dibuka ulang 20 kali dan setelah satu pembaruan aplikasi.
- **SC-007**: Peringatan pencabutan sampai ke wali dalam waktu kurang dari 10 detik di jaringan lokal.
- **SC-008**: 0 kasus penyembunyian indikator sistem operasi dalam audit rilis.
- **SC-009**: Anak dapat kembali ke mode perlindungan penuh dalam waktu kurang dari 2 menit setelah semua izin diberikan.

## Assumptions

- Target v1 adalah perangkat anak Android. Dashboard orang tua berjalan di desktop dan Android. iOS anak menyusul saat perangkat uji tersedia.
- Fitur ini dibangun di atas kontrol keamanan anak yang sudah ada. Persetujuan wali, kredensial orang tua, dan larangan menyembunyikan indikator tetap berlaku.
- Produk bersifat local-first dengan pairing di jaringan lokal. Remote memakai jaringan milik pengguna. Tidak ada akun cloud atau server pengembang.
- Sebagian kemampuan hanya tersedia di versi Android tertentu atau bergantung pada produsen perangkat. Status "tidak didukung" adalah hasil yang sah.
- Pemilik perangkat memberi izin sistem operasi saat setup. Produk tidak melakukan root atau eksploitasi.
- Daftar kemampuan v1 mengikuti kemampuan yang sudah dimiliki produk, ditambah aksesibilitas, tampilan di atas aplikasi lain, dan akses data pemakaian.
- Deteksi konten sosial dan pembatasan situs dinilai opsional jika kemampuan dasarnya belum aktif.
- Ringkasan kesehatan adalah metadata. Isi pesan, URL, dan data pribadi lain tidak ikut dikirim.
