# Feature Specification: Focus Mode dan Pengingat 5 Menit

**Feature Branch**: `022-focus-mode-pengingat`

**Created**: 2026-12-23

**Status**: Implemented

**Input**: User description: "Q3 Focus Mode dan pengingat 5 menit"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Orang tua memulai sesi fokus (Priority: P1)

Orang tua memilih satu ponsel anak, menyalakan Focus Mode, dan menentukan durasi. Selama sesi, aplikasi yang dipilih diblokir dan anak melihat sisa waktu.

**Why this priority**: Tanpa memulai sesi, Focus Mode tidak punya nilai. Ini satu-satunya tindakan orang tua yang wajib.

**Independent Test**: Nyalakan sesi 25 menit untuk satu ponsel, lalu buka aplikasi yang diblokir. Aplikasi harus tertahan, dan ponsel menampilkan sisa waktu.

**Acceptance Scenarios**:

1. **Given** ponsel anak terpasang dan online, **When** orang tua menyalakan Focus Mode 25 menit, **Then** ponsel menerima sesi dan aplikasi yang dipilih diblokir.
2. **Given** sesi sedang berjalan, **When** orang tua mengakhiri sesi lebih awal, **Then** blokir berhenti dalam waktu satu tick sinkronisasi.
3. **Given** sesi sedang berjalan, **When** durasi habis, **Then** blokir berhenti sendiri tanpa tindakan orang tua.

---

### User Story 2 - Anak melihat sisa waktu dan pengingat (Priority: P2)

Anak melihat sisa waktu sesi. Lima menit sebelum selesai, anak menerima satu pengingat. Bila durasi sesi lima menit atau kurang, pengingat muncul saat sesi mulai.

**Why this priority**: Anak perlu tahu kapan fokus berakhir agar tidak mengira ponsel rusak.

**Independent Test**: Mulai sesi 10 menit, tunggu sampai sisa 5 menit, lalu periksa notifikasi pengingat muncul tepat sekali.

**Acceptance Scenarios**:

1. **Given** sesi 25 menit berjalan, **When** sisa waktu mencapai 5 menit, **Then** satu notifikasi pengingat muncul.
2. **Given** sesi 3 menit dimulai, **When** sesi mulai, **Then** pengingat muncul sekali.
3. **Given** pengingat sudah muncul, **When** waktu terus berjalan, **Then** pengingat tidak diulang.

---

### User Story 3 - Sesi bertahan saat ponsel offline atau restart (Priority: P3)

Sesi tetap berjalan dengan waktu berakhir yang tersimpan. Ponsel tidak perlu server untuk menegakkan sesi.

**Why this priority**: Anak dapat mematikan jaringan. Sesi yang bergantung jaringan tidak dapat dipercaya.

**Independent Test**: Mulai sesi, matikan jaringan, restart ponsel, lalu periksa blokir dan sisa waktu tetap benar.

**Acceptance Scenarios**:

1. **Given** sesi berjalan, **When** jaringan dimatikan, **Then** blokir tetap berlaku sampai waktu berakhir.
2. **Given** sesi berjalan, **When** ponsel restart, **Then** sesi dan sisa waktu dipulihkan.
3. **Given** sesi berjalan, **When** anak mencoba menonaktifkannya, **Then** sesi tidak dapat dihentikan dari ponsel anak.

---

### Edge Cases

- Jam ponsel diubah anak: sisa waktu dihitung dari waktu berakhir yang disimpan, dan perubahan jam tidak memperpanjang sesi.
- Zona waktu berubah: durasi tetap, tampilan menyesuaikan.
- Panggilan darurat atau SOS: tetap diizinkan, tidak diblokir Focus Mode.
- Sesi dimulai saat ponsel offline: sesi menunggu sampai ponsel tersambung, lalu berlaku dengan sisa waktu penuh.
- Dua sesi bertumpuk: sesi baru menggantikan sesi lama, dan orang tua diberi tahu.
- Aplikasi sistem penting (telepon, Pengaturan, aksesibilitas) tidak pernah diblokir.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Orang tua MUST dapat menyalakan Focus Mode untuk satu ponsel anak dengan durasi pilihan (5 sampai 120 menit, bawaan 25 menit).
- **FR-002**: Selama sesi, sistem MUST memblokir aplikasi yang dipilih orang tua, dan MUST memakai mekanisme batas aplikasi yang sudah ada.
- **FR-003**: Ponsel anak MUST menampilkan sisa waktu sesi yang berjalan.
- **FR-004**: Sistem MUST menampilkan satu pengingat lima menit sebelum sesi berakhir. Bila durasi lima menit atau kurang, pengingat muncul saat sesi mulai.
- **FR-005**: Orang tua MUST dapat mengakhiri sesi lebih awal, dan MUST melihat status sesi berjalan.
- **FR-006**: Focus Mode MUST NOT memblokir panggilan darurat, SOS, Pengaturan, atau aksesibilitas.
- **FR-007**: Sesi MUST berjalan tanpa jaringan setelah diterima, dan MUST bertahan setelah restart.
- **FR-008**: Ponsel anak MUST NOT dapat menghentikan atau memperpendek sesi.
- **FR-009**: Bila ponsel offline saat sesi dimulai, sesi MUST berlaku saat tersambung kembali dengan durasi penuh.
- **FR-010**: Sistem MUST mencatat mulai, selesai, dan berhenti paksa di riwayat aktivitas tanpa isi aplikasi lain.
- **FR-011**: Sesi baru MUST menggantikan sesi lama, dan orang tua MUST menerima pemberitahuan penggantian.
- **FR-012**: Perubahan jam atau zona waktu di ponsel anak MUST NOT memperpanjang sesi.

**Presedensi**: Bila sesi tiba setelah waktu mulai (offline), FR-009 menang. Waktu berakhir ditambatkan ke waktu terima ditambah durasi. Perlindungan FR-012 berlaku selama waktu berakhir asli diketahui dan jam monoton tersedia.

### Key Entities

- **Sesi fokus**: perangkat anak, waktu mulai, waktu berakhir, aplikasi yang diblokir, status.
- **Status sesi**: berjalan, selesai, dihentikan orang tua, diganti.
- **Riwayat sesi**: catatan singkat per sesi untuk laporan orang tua.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Orang tua dapat memulai sesi dalam waktu kurang dari 15 detik dari menekan tombol sampai blokir berlaku.
- **SC-002**: Pengingat lima menit muncul dalam 30 detik dari titik waktunya, tepat satu kali.
- **SC-003**: 100 persen aplikasi di luar daftar blokir tetap dapat dibuka selama sesi.
- **SC-004**: Sesi bertahan pada 100 persen percobaan restart dan pemutusan jaringan.
- **SC-005**: 0 sesi dapat dihentikan dari ponsel anak.

## Assumptions

- Orang tua dan anak berada dalam satu pasangan yang sah.
- Aplikasi yang diblokir dipilih orang tua; bawaan adalah aplikasi kategori hiburan dan sosial. Dashboard memperluas kategori menjadi daftar paket sebelum sesi dikirim.
- Notifikasi pengingat memakai saluran notifikasi aplikasi yang sudah ada.
- Durasi maksimum 120 menit untuk v1.
- Focus Mode tidak menggantikan batas waktu harian; keduanya dapat berlaku bersamaan.
