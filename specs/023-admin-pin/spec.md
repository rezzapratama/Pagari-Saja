# Feature Specification: PIN Admin

**Feature Branch**: `023-admin-pin`

**Created**: 2026-12-23

**Status**: Draft

**Input**: User description: "Q4 admin PIN"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Orang tua memasang PIN (Priority: P1)

Orang tua menetapkan PIN pada dashboard. Setelah itu, tindakan sensitif meminta PIN sebelum dijalankan.

**Why this priority**: Tanpa PIN tersimpan, tidak ada tindakan yang dapat dilindungi.

**Independent Test**: Pasang PIN, lalu coba lepas pasangan. Aplikasi harus meminta PIN lebih dulu.

**Acceptance Scenarios**:

1. **Given** belum ada PIN, **When** orang tua memasang PIN enam digit, **Then** dashboard menyimpan PIN dan menampilkan status "PIN aktif".
2. **Given** PIN aktif, **When** orang tua memasukkan PIN yang salah tiga kali, **Then** permintaan ditolak dan dicatat.
3. **Given** PIN aktif, **When** orang tua memasukkan PIN yang benar, **Then** tindakan yang diminta dijalankan.

---

### User Story 2 - Tindakan sensitif terlindungi (Priority: P1)

PIN diminta untuk tindakan yang dapat melemahkan kontrol: melepas pasangan, menghapus data, mengubah konfigurasi jarak jauh, dan mengganti atau menghapus PIN.

**Why this priority**: Perlindungan hanya berarti bila tercakup di tindakan yang berbahaya.

**Independent Test**: Coba setiap tindakan terlindungi tanpa PIN, lalu dengan PIN benar.

**Acceptance Scenarios**:

1. **Given** PIN aktif, **When** orang tua menekan "Lepas pasangan", **Then** dialog PIN muncul dan tindakan dibatalkan bila PIN salah.
2. **Given** PIN aktif, **When** orang tua mengubah host jarak jauh, **Then** PIN diminta dan konfigurasi hanya berubah dengan PIN benar.
3. **Given** PIN aktif, **When** orang tua menghapus PIN, **Then** PIN lama diminta lebih dulu.

---

### User Story 3 - PIN dapat diganti dan dipulihkan (Priority: P2)

Orang tua dapat mengganti PIN. Bila PIN lupa, pasangan ulang dari ponsel anak memulihkan akses.

**Why this priority**: PIN yang tidak dapat dipulihkan akan mengunci orang tua sendiri.

**Independent Test**: Ubah PIN, lalu lupa PIN dan lakukan pemulihan lewat pasangan ulang.

**Acceptance Scenarios**:

1. **Given** PIN aktif, **When** orang tua mengganti PIN dengan PIN lama yang benar, **Then** PIN baru berlaku segera.
2. **Given** PIN lupa, **When** orang tua memasangkan ulang ponsel anak, **Then** PIN direset dan orang tua membuat PIN baru.

---

### Edge Cases

- PIN salah berulang: jeda bertahap 30 detik, 60 detik, lalu 300 detik setelah lima kegagalan.
- Dashboard restart: PIN dan penghitung kegagalan tetap berlaku.
- PIN sangat sederhana (000000, 123456): diperingatkan, tetapi tetap boleh dengan konfirmasi.
- Ponsel anak tidak terpengaruh: PIN hanya melindungi dashboard.
- Dua dashboard: PIN berlaku per dashboard, bukan per keluarga.
- Data dashboard dicadangkan dan dipulihkan: PIN ikut dipulihkan dalam bentuk tersandi.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dashboard MUST menerima PIN enam digit dari orang tua dan MUST menyimpannya dalam bentuk tersandi, bukan teks asli.
- **FR-002**: PIN MUST diminta sebelum tindakan terlindungi: lepas pasangan, hapus data, ubah konfigurasi jarak jauh, ganti PIN, hapus PIN, dan matikan perlindungan.
- **FR-003**: Dashboard MUST menolak PIN salah dan MUST NOT menjalankan tindakan yang diminta.
- **FR-004**: Dashboard MUST membatasi percobaan PIN dengan jeda 30 detik, 60 detik, dan 300 detik setelah lima kegagalan.
- **FR-005**: PIN MUST NOT muncul di log, pesan galat, atau berkas biasa.
- **FR-006**: Orang tua MUST dapat mengganti PIN hanya dengan PIN lama yang benar.
- **FR-007**: Pasangan ulang dari ponsel anak MUST menjadi satu-satunya cara reset PIN saat PIN lupa.
- **FR-008**: Dashboard MUST menampilkan status PIN aktif atau tidak aktif.
- **FR-009**: PIN MUST tetap berlaku setelah dashboard restart.
- **FR-010**: Sistem MUST mencatat percobaan PIN gagal di riwayat aktivitas tanpa mencatat nilai PIN.

### Key Entities

- **PIN admin**: nilai tersandi, waktu dibuat, waktu diubah.
- **Status percobaan**: jumlah gagal, waktu jeda berikutnya.
- **Catatan aktivitas**: waktu, tindakan, hasil (berhasil atau ditolak).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Orang tua dapat memasang PIN dalam waktu kurang dari satu menit.
- **SC-002**: 100 persen tindakan terlindungi meminta PIN.
- **SC-003**: 0 nilai PIN muncul di log atau berkas teks biasa pada pemeriksaan otomatis.
- **SC-004**: Setelah lima kegagalan, percobaan berikutnya tertunda minimal 30 detik.
- **SC-005**: Pemulihan lewat pasangan ulang berhasil pada 100 persen percobaan.

## Assumptions

- PIN hanya melindungi dashboard orang tua, bukan ponsel anak.
- PIN disimpan per dashboard, bukan per akun pusat.
- Pinjaman sertifikat TLS tetap terpisah dari PIN admin.
- Dashboard tetap satu pengguna; PIN mencegah orang lain yang memegang perangkat.
- Dibutuhkan enam digit angka; huruf dan biometrik di luar cakupan v1.
