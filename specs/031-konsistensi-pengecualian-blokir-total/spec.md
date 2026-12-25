# Feature Specification: Konsistensi Pengecualian untuk Aplikasi yang Diblokir Total

**Feature Branch**: `031-konsistensi-pengecualian-blokir-total`

**Created**: 2026-12-25

**Status**: Draft

**Input**: User description: "Perbaiki inkonsistensi pengecualian untuk aplikasi yang diblokir total. Blokir total menang atas pengecualian sementara."

## Clarifications

### Session 2026-12-25

- Q: Apakah pengecualian sementara dapat membuka paket yang diblokir total? → A: Tidak. Blokir total menang atas pengecualian sementara.
- Q: Blokir apa saja yang dapat dilewati pengecualian sementara? → A: Hanya batas waktu harian dan jadwal downtime.
- Q: Apa yang dilakukan dashboard pada tombol Izinkan 15 mnt untuk paket blokir total? → A: Sembunyikan atau nonaktifkan tombol dan tampilkan alasan yang jelas.
- Q: Apa yang terjadi saat orang tua mencoba menyetujui permintaan pengecualian paket blokir total? → A: Persetujuan ditolak dengan alasan jelas.
- Q: Apakah sinkronisasi menerima pemberian pengecualian untuk paket blokir total? → A: Tidak. Sinkronisasi menolak dan tidak menyimpan pengecualian.
- Q: Apakah larangan pemberian pengecualian untuk paket yang diblokir total hanya berlaku pada jalur state/sync dashboard, atau juga pada API kebijakan inti? → A: Hanya jalur state/sync dan perintah dashboard. API kebijakan inti tetap dapat menerima pengecualian, tetapi keputusan inti selalu menutup paket blokir total.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Blokir total menang atas pengecualian sementara (Priority: P1)

Orang tua memblokir total satu aplikasi. Anak tidak dapat membuka aplikasi itu, walau ada pengecualian sementara yang masih aktif. Pengecualian sementara hanya membuka blokir akibat batas waktu harian dan jadwal downtime.

**Why priority**: Ini aturan inti. Tanpa aturan ini, arti blokir total bergantung pada jalur dan waktu.

**Independent Test**: Siapkan kebijakan dengan paket di daftar blokir total. Beri pengecualian sementara yang aktif. Evaluasi paket itu. Hasilnya harus tetap ditutup dengan alasan blokir total.

**Acceptance Scenarios**:

1. **Given** paket ada di daftar blokir total, **When** paket dievaluasi tanpa pengecualian, **Then** paket ditutup dengan alasan blokir total.
2. **Given** paket ada di daftar blokir total dan punya pengecualian sementara aktif, **When** paket dievaluasi, **Then** paket tetap ditutup dengan alasan blokir total.
3. **Given** paket ada di daftar blokir total dan punya pengecualian sementara kedaluwarsa, **When** paket dievaluasi, **Then** paket tetap ditutup dengan alasan blokir total.
4. **Given** paket tidak ada di daftar blokir total, **When** paket melewati batas waktu harian dan punya pengecualian sementara aktif, **Then** paket diizinkan sampai pengecualian berakhir.
5. **Given** paket tidak ada di daftar blokir total, **When** paket berada di jadwal downtime dan punya pengecualian sementara aktif, **Then** paket diizinkan sampai pengecualian berakhir.
6. **Given** paket punya pengecualian sementara aktif, **When** orang tua menambahkan paket ke daftar blokir total, **Then** paket langsung ditutup dengan alasan blokir total.

---

### User Story 2 - Permintaan pengecualian paket blokir total ditolak dengan alasan jelas (Priority: P1)

Anak tidak melihat kontrol untuk meminta pengecualian saat aplikasi diblokir total. Layar blokir menjelaskan bahwa blokir total tidak dapat dikecualikan. Orang tua tidak dapat menyetujui permintaan pengecualian untuk aplikasi yang diblokir total. Persetujuan yang dicoba lewat dashboard atau jalur lain ditolak dengan alasan jelas.

**Why priority**: Anak dan orang tua harus melihat aturan yang sama. Kontrol yang tampil tanpa hasil membuat orang tua mengira aplikasi sudah diizinkan.

**Independent Test**: Buat permintaan pengecualian untuk paket di daftar blokir total. Periksa layar blokir anak, lalu coba setujui permintaan di dashboard. Periksa juga pemberian langsung. Semua upaya persetujuan harus ditolak dan tidak ada pengecualian aktif yang tersimpan.

**Acceptance Scenarios**:

1. **Given** paket diblokir total, **When** anak melihat layar blokir, **Then** kontrol permintaan pengecualian tidak tersedia dan alasan blokir total tampil jelas.
2. **Given** paket diblokir karena batas waktu harian atau downtime, **When** anak melihat layar blokir, **Then** kontrol permintaan pengecualian tetap tersedia seperti sebelumnya.
3. **Given** permintaan pengecualian tertunda untuk paket blokir total, **When** orang tua membuka dashboard, **Then** kontrol persetujuan tidak dapat dipakai dan alasan yang jelas tampil.
4. **Given** orang tua mencoba menyetujui permintaan pengecualian paket blokir total, **When** persetujuan diproses, **Then** sistem menolak dengan alasan jelas dan tidak menyimpan pengecualian aktif.
5. **Given** orang tua mencoba memberi pengecualian langsung untuk paket blokir total, **When** permintaan diproses, **Then** sistem menolak dengan alasan jelas dan tidak menyimpan pengecualian aktif.
6. **Given** permintaan pengecualian tertunda untuk paket blokir total, **When** orang tua menolak permintaan, **Then** permintaan ditutup tanpa membuat pengecualian.

---

### User Story 3 - Dashboard menampilkan kontrol pengecualian sesuai aturan (Priority: P2)

Orang tua membuka daftar aplikasi diblokir dan daftar permintaan pengecualian di dashboard. Tombol "Izinkan 15 mnt" untuk paket blokir total tidak aktif atau tidak tampil. Alasan yang jelas tampil di dekat item itu. Permintaan dari blokir batas waktu atau downtime tetap dapat disetujui.

**Why priority**: Dashboard adalah tempat orang tua mengambil keputusan. Kontrol yang menyesatkan membuat aturan tampak tidak konsisten.

**Independent Test**: Buka dashboard dengan minimal satu paket blokir total dan satu permintaan pengecualian. Periksa kontrol untuk tiap item. Tombol izinkan untuk paket blokir total harus tidak dapat dipakai dan alasannya tampil.

**Acceptance Scenarios**:

1. **Given** paket ada di daftar aplikasi diblokir total, **When** dashboard menampilkan daftar itu, **Then** tombol "Izinkan 15 mnt" disembunyikan atau dinonaktifkan untuk paket itu.
2. **Given** paket ada di daftar aplikasi diblokir total, **When** dashboard menampilkan item itu, **Then** alasan yang jelas menyebut blokir total tidak dapat dikecualikan.
3. **Given** permintaan pengecualian tertunda berasal dari blokir batas waktu atau downtime, **When** dashboard menampilkan permintaan itu, **Then** tombol persetujuan tetap dapat dipakai.
4. **Given** permintaan pengecualian tertunda untuk paket blokir total, **When** dashboard menampilkan permintaan itu, **Then** tombol persetujuan disembunyikan atau dinonaktifkan dan alasannya tampil.
5. **Given** daftar berisi campuran paket blokir total dan permintaan lain, **When** dashboard dirender, **Then** status tiap item mengikuti paketnya masing-masing.

---

### User Story 4 - Sinkronisasi menolak dan kebijakan tetap menutup paket blokir total (Priority: P2)

Jalur sinkronisasi dan dashboard yang memberi atau menyimpan pengecualian sementara menolak paket blokir total. API kebijakan inti boleh menerima pengecualian, tetapi pengecualian itu tidak membuka paket. Pengecualian lama yang masih tersimpan tidak membuka paket itu. Perubahan kebijakan yang datang lewat sinkronisasi tidak dapat membuka paket blokir total dengan pengecualian.

**Why priority**: Perbaikan hanya di satu layar tidak cukup. Jalur dashboard, permintaan, dan sinkronisasi harus memberi hasil yang sama.

**Independent Test**: Kirim pemberian pengecualian untuk paket blokir total lewat setiap jalur dashboard dan sinkronisasi yang tersedia. Periksa galat dan daftar pengecualian. Lalu terapkan kebijakan yang memuat pengecualian untuk paket itu dan evaluasi paket. Hasilnya harus tetap ditutup.

**Acceptance Scenarios**:

1. **Given** paket ada di daftar blokir total, **When** jalur sinkronisasi menerima pemberian pengecualian untuk paket itu, **Then** jalur itu menolak dengan alasan jelas dan tidak menyimpan pengecualian.
2. **Given** pengecualian lama yang masih aktif tersimpan untuk paket yang kini diblokir total, **When** kebijakan diterapkan di perangkat anak, **Then** paket tetap ditutup dengan alasan blokir total.
3. **Given** kebijakan dari sinkronisasi memuat pengecualian untuk paket blokir total, **When** paket dievaluasi, **Then** pengecualian tidak mengubah keputusan blokir total.
4. **Given** pengecualian untuk paket yang hanya kena batas waktu atau downtime, **When** pengecualian disinkronkan ke perangkat anak, **Then** pengecualian berlaku untuk alasan itu sampai kedaluwarsa.

### Edge Cases

- Paket masuk daftar blokir total saat pengecualian sementara masih aktif.
- Paket keluar dari daftar blokir total saat pengecualian lama masih aktif. Pengecualian itu hanya berlaku untuk batas waktu dan downtime bila belum kedaluwarsa.
- Paket blokir total juga punya batas waktu harian atau jadwal downtime. Alasan yang tampil harus blokir total.
- Paket blokir total juga ada di daftar selalu-diizinkan. Blokir total tetap menang.
- Beberapa permintaan tertunda untuk paket blokir total yang sama. Tidak ada yang dapat disetujui.
- Permintaan pengecualian untuk paket blokir total sudah tertunda saat aturan berubah.
- Pemberian pengecualian ditolak karena blokir total. Permintaan tetap dapat ditolak, dan tidak ada pengecualian yang tersimpan.
- Nama paket kosong pada permintaan atau layar blokir. Perilaku yang ada tidak berubah.
- Blokir fokus tetap menang atas pengecualian sementara sesuai perilaku yang ada.
- Bahasa antarmuka Indonesia, Inggris, atau Melayu. Alasan yang jelas harus tampil dalam bahasa yang dipilih.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Sistem MUST menjadikan blokir total alasan tertinggi untuk menutup paket aplikasi.
- **FR-002**: Paket yang diblokir total MUST tetap ditutup walau ada pengecualian sementara yang aktif.
- **FR-003**: Pengecualian sementara MUST hanya mengubah keputusan untuk batas waktu harian dan jadwal downtime. Pengecualian itu MUST NOT mengubah keputusan untuk blokir total, blokir fokus, atau alasan blokir lain.
- **FR-004**: Saat orang tua menambahkan paket dengan pengecualian sementara aktif ke daftar blokir total, sistem MUST langsung menutup paket itu dengan alasan blokir total.
- **FR-005**: Jalur pemberian dari state/sync dan perintah dashboard MUST menolak pemberian pengecualian untuk paket yang diblokir total. Penolakan MUST menyebut alasan yang jelas dan MUST NOT menyimpan pengecualian baru. API kebijakan inti yang ada tetap boleh menerima dan menyimpan pengecualian untuk paket itu, tetapi pengecualian MUST NOT membuka paket.
- **FR-006**: Permintaan pengecualian untuk paket blokir total MUST NOT dapat disetujui. Persetujuan MUST ditolak dengan alasan jelas dan MUST NOT membuat pengecualian.
- **FR-007**: Orang tua MUST tetap dapat menolak permintaan pengecualian untuk paket blokir total.
- **FR-008**: Layar blokir untuk paket blokir total MUST NOT menampilkan kontrol permintaan pengecualian yang dapat dipakai. Layar itu MUST menjelaskan bahwa blokir total tidak dapat dikecualikan.
- **FR-009**: Layar blokir untuk batas waktu harian dan jadwal downtime MUST tetap menampilkan kontrol permintaan pengecualian seperti sebelumnya.
- **FR-010**: Dashboard MUST menyembunyikan atau menonaktifkan tombol "Izinkan 15 mnt" untuk paket blokir total. Dashboard MUST menampilkan alasan yang jelas pada item paket itu.
- **FR-011**: Dashboard MUST menyembunyikan atau menonaktifkan kontrol persetujuan pada permintaan pengecualian untuk paket blokir total. Dashboard MUST menampilkan alasan yang jelas pada item permintaan itu.
- **FR-012**: Jalur sinkronisasi MUST menolak pemberian pengecualian untuk paket blokir total dan MUST NOT menyimpan pengecualian itu.
- **FR-013**: Pengecualian lama yang masih tersimpan untuk paket blokir total MUST NOT membuka paket itu di perangkat anak.
- **FR-014**: Pengecualian sementara untuk batas waktu harian dan jadwal downtime MUST tetap berlaku sampai masa berakhirnya, dengan batas durasi yang berlaku sekarang, maksimal 60 menit.
- **FR-015**: Alasan penolakan dan alasan blokir MUST tersedia dalam bahasa Indonesia, Inggris, dan Melayu. Teks itu MUST dapat dibaca pembaca layar.
- **FR-016**: Keputusan blokir total MUST konsisten di semua jalur: evaluasi kebijakan di perangkat anak, layar blokir, dashboard, persetujuan permintaan, dan sinkronisasi.

### Key Entities

- **Paket blokir total**: Nama paket aplikasi yang ada di daftar blokir total orang tua.
- **Pengecualian sementara**: Izin berbatas waktu untuk satu paket aplikasi. Pengecualian hanya melewati batas waktu harian dan jadwal downtime. Pengecualian disimpan dengan waktu mulai dan waktu kedaluwarsa.
- **Permintaan pengecualian**: Permintaan dari perangkat anak untuk satu paket aplikasi. Permintaan membawa alasan blokir. Permintaan untuk paket blokir total tidak dapat disetujui.
- **Keputusan aplikasi**: Hasil evaluasi untuk satu paket: diizinkan atau ditutup, beserta alasannya.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100 persen kombinasi uji (minimal 8 kombinasi) paket blokir total dengan pengecualian tanpa, aktif, kedaluwarsa, atau dari aturan menghasilkan keputusan tertutup. Paket terbuka 0 kali.
- **SC-002**: 100 persen percobaan memberi atau menyetujui pengecualian untuk paket blokir total (minimal 4 jalur) ditolak dengan alasan jelas. Pengecualian baru tersimpan 0 buah.
- **SC-003**: 100 persen paket blokir total yang diuji (minimal 3 paket) tidak menampilkan kontrol izinkan yang dapat dipakai. 100 persen item menampilkan alasan yang dipahami penguji.
- **SC-004**: 100 persen uji regresi pengecualian untuk batas waktu harian dan downtime lulus. Aplikasi tetap terbuka sampai pengecualian berakhir.
- **SC-005**: Semua uji perilaku kebijakan, sinkronisasi, dan aksesibilitas yang ada lulus tanpa regresi.

## Assumptions

- Keputusan "blokir total menang atas pengecualian sementara" adalah keputusan tetap. Spec ini menyelaraskan semua lapisan dengan perilaku evaluasi kebijakan yang sudah ada.
- Pengecualian sementara hanya berlaku untuk batas waktu harian dan jadwal downtime. Blokir fokus tetap menang atas pengecualian sementara sesuai perilaku yang ada.
- Pemberian lewat API kebijakan inti yang sudah ada tidak diubah; pengecualian itu tetap tidak dapat membuka paket blokir total.
- Spec ini melengkapi FR-023 pada spec 011 tanpa menambah jenis pengecualian baru.
- Batas durasi pengecualian sementara tetap 60 menit.
- Pilihan untuk menyembunyikan atau menonaktifkan tombol ditentukan saat implementasi. Alasan yang jelas harus selalu tampil.
- Format data, protokol sinkronisasi, dan kompatibilitas dengan perangkat lama tidak berubah.
- Keputusan ini dicatat di `docs/decisions.md` saat implementasi.
