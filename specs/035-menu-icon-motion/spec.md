# Feature Specification: Tambah Ikon Menu dan Motion Android

**Feature Branch**: `035-menu-icon-motion`

**Created**: 2026-12-28

**Status**: Draft

**Input**: User description: "saya mau tambahkan icon di setiap menu seperti aplikasi airdroid parental control, dan sesuaikan motion seperti skeleton sceen, optimaistic ui, dan lengkapi motion2 lainnya"

## Clarifications

### Session 2026-12-28

- Q: Berapa waktu maksimal respons visual optimistic UI harus tampil setelah tombol ditekan? → A: Maksimal 100 ms (standar responsif umum)
- Q: Easing curve apa yang harus digunakan untuk animasi motion agar terasa "halus"? → A: Ease-out (dimulai cepat, diakhiri lambat)
- Q: Dari mana asal usul ikon menu? → A: Custom drawable XML di res/drawable/ (tidak ada dependensi baru)

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Setiap menu memiliki ikon visual (Priority: P1)

Pengguna membuka layar utama, izin, laporan, dan tentang. Setiap baris menu menampilkan ikon di sebelah kiri judul, seperti aplikasi kontrol orang tua AirDroid. Ikon membantu pengguna mengenali fungsi setiap menu tanpa harus membaca teks terlebih dahulu.

**Why this priority**: Tanpa ikon, setiap menu terlihat sama dan pengguna butuh waktu lebih lama untuk menemukan fungsi yang diinginkan. Ikon mempercepat pengenalan visual dan mengurangi kognitif beban, terutama bagi orang tua yang tidak terbiasa dengan aplikasi teknis.

**Independent Test**: Buka layar utama dan layar izin. Periksa setiap baris menu memiliki ikon di sebelah kiri judul. Ikon skalanya 24 dp dan warna mengikuti tema terang/gelap.

**Acceptance Scenarios**:

1. **Given** layar utama ditampilkan, **When** pengguna melihat daftar menu, **Then** setiap baris menu menampilkan ikon 24 dp di sebelah kiri judul.
2. **Given** layar izin dibuka, **When** daftar kapabilitas izin ditampilkan, **Then** setiap kapasitas memiliki ikon sesuai fungsi (misalnya kamera, lokasi, aksesibilitas).
3. **Given** layar tentang dibuka, **When** menu informasi ditampilkan, **Then** setiap item memiliki ikon pendamping.

---

### User Story 2 - Layar menampilkan skeleton screen saat memuat (Priority: P2)

Pengguna membuka layar yang membutuhkan waktu memuat (misalnya laporan diagnostik atau ringkasan izin di layar utama). Alih-alih layar kosong atau teks statis, layar menampilkan skeleton screen — placeholder animasi berbentuk batang baris yang menunjukkan konten akan segera muncul.

**Why this priority**: Layar kosong saat memuat membuat pengguna merasa aplikasi beku atau tidak merespons. Skeleton screen memberikan umpan balik visual bahwa aplikasi sedang bekerja dan konten akan segera hadir.

**Independent Test**: Buka layar laporan diagnostik dan layar utama. Periksa skeleton screen tampil selama memuat, lalu hilang saat konten siap.

**Acceptance Scenarios**:

1. **Given** pengguna membuka layar laporan, **When** data diagnostik sedang dimuat, **Then** layar menampilkan skeleton screen (batang baris beranimasi).
2. **Given** data siap ditampilkan, **When** pemuatan selesai, **Then** skeleton screen hilang dan diganti konten asli.
3. **Given** pengguna membuka layar utama, **When** ringkasan izin sedang dimuat, **Then** skeleton screen tampil di bagian ringkasan izin.

---

### User Story 3 - Aksi pengguna memberikan respons segera (optimistic UI) (Priority: P2)

Pengguna menekan tombol aksi (misalnya simpan pengaturan, terima izin, blokir aplikasi). Alih-alih menunggu respons server atau sistem, layar memberikan respons segera — tombol berubah warna, centang muncul, atau status berubah instan. Jika aksi gagal, layar kembali ke state sebelumnya dengan pesan kesalahan.

**Why this priority**: Menunggu respons sistem membuat aplikasi terasa lambat. Optimistic UI memberikan rasa responsif dan instan, meningkatkan pengalaman pengguna saat berinteraksi dengan aplikasi kontrol orang tua.

**Independent Test**: Tekan tombol simpan atau tombol aksi utama. Periksa layar memberikan respons visual segera (tidak ada jeda terlihat) sebelum sistem memproses di latar belakang.

**Acceptance Scenarios**:

1. **Given** pengguna menekan tombol aksi, **When** tombol ditekan, **Then** layar memberikan respons visual segera (warna berubah, centang muncul, atau status berubah instan).
2. **Given** aksi berhasil diproses, **When** sistem mengonfirmasi, **Then** respons visual tetap dan konten diperbarui.
3. **Given** aksi gagal, **When** sistem mengembalikan kesalahan, **Then** layar kembali ke state sebelumnya dan menampilkan pesan kesalahan yang jelas.

---

### User Story 4 - Motion transisi halus antar layar (Priority: P3)

Pengguna pindah antar layar (pairing, izin, laporan, tentang). Setiap transisi menggunakan motion yang halus dan konsisten — fade atau slide — bukan perpindahan tiba-tiba. Motion dihentikan saat pengaturan "kurangi animasi" aktif.

**Why this priority**: Transisi tiba-tiba membuat aplikasi terasa kasar dan tidak menyatu. Motion halus memberikan kesan aplikasi yang premium dan terpadu, sesuai dengan pengalaman aplikasi kontrol orang tua komersial.

**Independent Test**: Pindah dari layar utama ke layar izin, lalu ke laporan, dan kembali. Periksa setiap transisi menggunakan animasi yang halus dan konsisten.

**Acceptance Scenarios**:

1. **Given** pengguna pindah layar, **When** transisi dimulai, **Then** layar menggunakan animasi fade/slide yang halus dan konsisten.
2. **Given** pengaturan kurangi animasi aktif, **When** pengguna pindah layar, **Then** transisi tidak menggunakan animasi dan konten langsung tampil.
3. **Given** pengguna kembali ke layar sebelumnya, **When** tombol kembali ditekan, **Then** transisi kembali menggunakan animasi yang sama dengan pembuka.

---

### User Story 5 - Ikon menampilkan status dinamis (Priority: P2)

Pengguna melihat menu izin atau pengaturan. Setiap ikon menampilkan warna sesuai status aktual fungsi itu — hijau saat aktif, merah saat nonaktif, abu-abu saat tidak didukung. Pengguna tidak perlu membuka detail untuk mengetahui status setiap fungsi.

**Why this priority**: Ikon statis tanpa informasi status membuat pengguna buka layar detail hanya untuk mengecek apakah fitur aktif atau tidak. Ikon dinamis memberikan informasi status sekilas.

**Independent Test**: Buka layar izin. Periksa setiap ikon berwarna hijau untuk kapasitas aktif, merah untuk nonaktif, dan abu-abu untuk tidak didukung.

**Acceptance Scenarios**:

1. **Given** layar izin ditampilkan, **When** pengguna melihat daftar kapasitas, **Then** setiap ikon berwarna sesuai status (hijau/merah/abu-abu).
2. **Given** status izin berubah (misalnya dari aktif menjadi nonaktif), **When** layar di-refresh, **Then** warna ikon berubah sesuai status baru.

---

### User Story 6 - Skeleton screen meniru tata letak konten asli (Priority: P2)

Pengguna membuka layar yang memuat data. Skeleton screen tidak hanya garis acak, tetapi meniru tata letak area konten asli — jumlah baris placeholder sesuai jumlah baris tetap per layar dan posisi elemen — sehingga perpindahan dari skeleton ke konten asli terasa mulus.

**Why this priority**: Skeleton acak membuat perpindahan ke konten asli terasa kekakuan dan mengganggu. Skeleton yang meniru tata letak asli memberikan pengalaman muatan yang natural.

**Independent Test**: Buka layar laporan diagnostik. Periksa skeleton screen memiliki jumlah baris dan posisi elemen yang sama dengan konten asli saat selesai dimuat.

**Acceptance Scenarios**:

1. **Given** pengguna membuka layar pemuatan, **When** skeleton screen ditampilkan, **Then** tata letak skeleton memakai jumlah baris tetap per layar (6 diagnostik, 2 ringkasan izin) dan posisi elemen yang sama dengan konten asli.
2. **Given** konten asli ditampilkan, **When** perpindahan dari skeleton terjadi, **Then** elemen muncul pada posisi yang sama dengan skeleton.

---

### User Story 7 - Optimistic UI dengan penanganan conflict (Priority: P2)

Pengguna menekan tombol aksi saat data sedang berubah di latar belakang. Optimistic UI memberikan respons segera, namun jika data di belakang berubah saat optimistic state aktif, sistem menangani conflict dengan bijak — prioritas pembaruan terbaru atau meminta konfirmasi pengguna, bukan menimpa tanpa peringatan.

**Why this priority**: Conflict antara optimistic state dan data aktual dapat menyebabkan data hilang atau tidak sinkron. Penanganan conflict mencegah kehilangan data dan kebingungan pengguna.

**Independent Test**: Aktifkan optimistic UI pada aksi, lalu ubah data di belakang sebelum konfirmasi datang. Periksa sistem menangani conflict tanpa kehilangan data.

**Acceptance Scenarios**:

1. **Given** optimistic state aktif dan data berubah di belakang, **When** konfirmasi sistem datang, **Then** sistem menangani conflict dengan prioritas yang bijak.
2. **Given** conflict terdeteksi, **When** sistem meminta konfirmasi, **Then** pengguna diberikan opsi memilih data mana yang dipertahankan.

---

### User Story 8 - Motion enter dan exit layar (Priority: P3)

Pengguna membuka atau menutup layar. Setiap layar memiliki animasi masuk (enter) saat pertama kali ditampilkan dan animasi keluar (exit) saat ditutup, bukan hanya transisi antar layar. Motion dihentikan saat pengaturan "kurangi animasi" aktif.

**Why this priority**: Layar yang muncul atau hilang tiba-tiba tanpa animasi membuat aplikasi terasa kasar. Animasi enter/exit memberikan kesan aplikasi yang premium dan terpadu.

**Independent Test**: Buka dan tutup layar izin. Periksa animasi masuk saat layar muncul dan animasi keluar saat layar ditutup.

**Acceptance Scenarios**:

1. **Given** pengguna membuka layar, **When** layar pertama kali ditampilkan, **Then** animasi masuk (enter) halus ditampilkan.
2. **Given** pengguna menutup layar, **When** layar hilang, **Then** animasi keluar (exit) halus ditampilkan.
3. **Given** pengaturan kurangi animasi aktif, **When** layar muncul atau hilang, **Then** animasi tidak digunakan.

---

### User Story 9 - Ikon dengan deskripsi aksesibilitas (Priority: P1)

Pengguna menggunakan TalkBack. Setiap ikon menu memiliki contentDescription yang menjelaskan fungsi ikon, bukan hanya nama ikon. TalkBack membaca fungsi ikon dengan jelas saat pengguna fokus pada ikon.

**Why this priority**: Tanpa contentDescription, pengguna TalkBack hanya mendengar nama ikon (misalnya "image") tanpa tahu fungsinya. Deskripsi aksesibilitas membuat aplikasi dapat digunakan oleh pengguna dengan kebutuhan khusus.

**Independent Test**: Aktifkan TalkBack. Fokus pada setiap ikon menu. Periksa TalkBack membaca deskripsi fungsi, bukan hanya nama ikon.

**Acceptance Scenarios**:

1. **Given** TalkBack aktif, **When** pengguna fokus pada ikon menu, **Then** TalkBack membaca deskripsi fungsi ikon (misalnya "izin kamera", "blokir aplikasi").
2. **Given** ikon tidak memiliki deskripsi, **When** TalkBack membaca ikon, **Then** sistem memberikan deskripsi default yang bermakna.

---

### User Story 10 - Loading state gabungan skeleton dan optimistic UI (Priority: P3)

Pengguna melakukan aksi yang memuat data sambil optimistic UI aktif. Skeleton screen dan optimistic UI bekerja bersama — optimistic UI memberikan respons segera pada tombol, sementara skeleton screen menampilkan bagian yang masih memuat data. Kedua state tidak bentrokan.

**Why this priority**: Ketika aksi dan pemuatan data terjadi bersamaan, hanya salah satu state yang aktif akan membuat antarmuka terasa tidak utuh. Keduanya bersama memberikan pengalaman yang konsisten.

**Independent Test**: Tekan tombol aksi yang memuat data. Periksa optimistic UI memberikan respons segera sementara skeleton tampil di bagian memuat.

**Acceptance Scenarios**:

1. **Given** pengguna menekan aksi pemuatan, **When** optimistic UI aktif dan data masih memuat, **Then** skeleton screen tampil di bagian memuat sementara tombol sudah berubah respons.
2. **Given** data siap, **When** optimistic state dikonfirmasi, **Then** skeleton hilang dan diganti konten asli.

---

### Edge Cases

- Ikon tidak tersedia untuk fungsi tertentu; gunakan ikon generik placeholder.
- Skeleton screen tetap tampil terlalu lama karena jaringan lambat; batasi durasi maksimal.
- Optimistic UI berubah sebelum sistem mengonfirmasi; pastikan rollback ke state sebelumnya saat gagal.
- Motion transisi berulang saat pengguna cepat-cepat menekan tombol; debounce atau batasi frequensi.
- Ikon di layar lebar (tablet) tidak terpotong atau terlalu kecil.
- Warna ikon tidak kontras pada mode terang atau gelap.
- Skeleton screen tidak hilang saat konten gagal dimuat; tampilkan pesan kesalahan.
- Conflict data antara optimistic UI dan pembaruan latar belakang; tangani dengan bijak.
- TalkBack tidak membaca contentDescription ikon; berikan deskripsi fallback.
- Loading state gabungan tidak sinkron; pastikan skeleton dan optimistic UI tidak bentrokan.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Setiap baris menu di layar utama MUST menampilkan ikon 24 dp di sebelah kiri judul.
- **FR-002**: Setiap kapasitas izin di layar izin MUST menampilkan ikon sesuai fungsi (kamera, lokasi, aksesibilitas, dll.).
- **FR-003**: Setiap item menu di layar tentang MUST menampilkan ikon pendamping.
- **FR-004**: Setiap ikon menu MUST skalanya 24 dp dan warna mengikuti tema terang/gelap.
- **FR-005**: Setiap ikon menu MUST berubah warna sesuai status (hijau aktif, merah nonaktif, abu-abu tidak didukung).
- **FR-006**: Setiap ikon menu MUST memiliki contentDescription untuk aksesibilitas TalkBack.
- **FR-007**: Layar yang memuat data MUST menampilkan skeleton screen selama pemuatan berlangsung.
- **FR-008**: Skeleton screen MUST meniru tata letak konten asli (jumlah baris tetap per layar: 6 baris diagnostik, 2 baris ringkasan izin; posisi elemen).
- **FR-009**: Skeleton screen MUST hilang dan diganti konten asli saat pemuatan selesai.
- **FR-010**: Skeleton screen MUST berhenti dan diganti pesan kesalahan saat pemuatan gagal.
- **FR-011**: Tombol aksi utama MUST memberikan respons visual segera saat ditekan (optimistic UI).
- **FR-012**: Respons visual optimistic UI MUST berupa perubahan warna, centang, atau status instan.
- **FR-013**: Jika aksi optimistic UI gagal, layar MUST kembali ke state sebelumnya dan menampilkan pesan kesalahan.
- **FR-014**: Jika data berubah di belakang saat optimistic state aktif, sistem MUST menangani conflict dengan bijak.
- **FR-015**: Setiap layar MUST memiliki animasi masuk (enter) saat pertama kali ditampilkan.
- **FR-016**: Setiap layar yang ditutup lewat kontrol dalam aplikasi MUST menjalankan animasi keluar (exit).
- **FR-017**: Semua transisi antar layar MUST menggunakan animasi fade/slide yang halus dan konsisten.
- **FR-018**: Semua animasi MUST dihentikan saat pengaturan kurangi animasi aktif.
- **FR-019**: Skeleton screen dan optimistic UI MUST dapat bekerja bersama tanpa bentrokan saat aksi dan pemuatan terjadi bersamaan.
- **FR-020**: Ikon menu pada layar lebar/tablet MUST tidak terpotong dan ukurannya tetap proporsional.
- **FR-021**: Warna ikon menu MUST kontras dengan latar pada mode terang dan gelap.

### Key Entities

- **Menu Item**: Baris menu dengan judul, ikon, dan opsi aksi. Ikon adalah elemen visual yang membantu pengenalan fungsi.
- **Status Icon**: Ikon yang berubah warna sesuai status fungsi (hijau aktif, merah nonaktif, abu-abu tidak didukung).
- **Accessible Icon**: Ikon dengan contentDescription yang menjelaskan fungsi untuk TalkBack.
- **Skeleton Screen**: Placeholder animasi berupa baris persegi panjang yang meniru area konten asli selama pemuatan.
- **Optimistic UI State**: State antarmuka yang berubah segera saat pengguna menekan aksi, sebelum konfirmasi sistem.
- **Conflict Handler**: Mekanisme penanganan saat data berubah di belakang saat optimistic state aktif.
- **Motion Transition**: Animasi halus (fade/slide) saat pindah antar layar.
- **Enter/Exit Motion**: Animasi masuk saat layar muncul dan animasi keluar saat layar ditutup.
- **Combined Loading State**: Kombinasi skeleton screen dan optimistic UI yang bekerja bersama.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% baris menu di layar utama, izin, dan tentang memiliki ikon 24 dp yang terlihat.
- **SC-002**: 100% ikon menu memiliki contentDescription untuk TalkBack.
- **SC-003**: Skeleton screen tampil dalam 0 detik (instan) saat memulai pemuatan dan hilang maksimal 5 detik setelah konten siap.
- **SC-004**: Skeleton screen menempati area konten dengan jumlah baris tetap per layar (6 baris diagnostik, 2 baris ringkasan izin) dan urutan elemen yang sama.
- **SC-005**: Respons visual optimistic UI tampil maksimal 100 ms setelah tombol ditekan.
- **SC-006**: Transisi antar layar menyelesaikan animasi maksimal 300 ms.
- **SC-007**: Tidak ada ikon yang terpotong atau ukuran tidak proporsional pada layar tablet.
- **SC-008**: Semua ikon memiliki kontras warna yang cukup pada mode terang dan gelap.
- **SC-009**: Conflict data antara optimistic UI dan latar belakang ditangani tanpa kehilangan data.
- **SC-010**: Skeleton dan optimistic UI bekerja bersama tanpa bentrokan saat loading gabungan.
- **SC-011**: Uji JVM dan build debug lulus; CI lulus sebelum merge.

## Assumptions

- Warna dan logo terkunci (sesuai keputusan fitur 034). Ikon baru menggunakan warna tema yang ada.
- Inti Rust, protokol sinkronisasi, dan data pengguna tidak berubah.
- Dashboard Tauri berada di luar cakupan.
- Skeleton screen, optimistic UI, dan motion diterapkan pada layar yang memuat data atau memiliki aksi utama.
- Bukti emulator API 37 tidak membuktikan perilaku API 26 atau 28.
- Perangkat fisik vivo, Tecno, dan tablet diuji saat tersedia; ketiadaannya tidak mengubah status BLOCKED menjadi PASS.
