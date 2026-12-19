# Feature Specification: Upgrade TLS Dashboard

**Feature Branch**: `014-tiny-http-tls-upgrade`

**Created**: 2026-12-20

**Status**: Draft

**Input**: User description: "Upgrade TLS tiny_http: patch vendor dari rustls 0.21 ke 0.23 dan webpki 0.103, atau ganti server."

## Clarifications

### Session 2026-12-20

- Q: Patch vendor atau ganti server HTTP? → A: Patch vendor `tiny_http`. Kode sudah vendored, dan uji dashboard yang ada menjadi jaring pengaman.
- Q: Apakah cakupan spec ini hanya server TLS dashboard desktop, atau juga klien TLS agen Android? → A: Hanya server TLS dashboard desktop.
- Q: Saat menghitung "0 advisory" untuk pustaka TLS, apakah peringatan "unmaintained" ikut dihitung? → A: Hanya vulnerability yang menjadi gerbang; unmaintained dicatat dan ditinjau.
- Q: Bukti apa yang wajib sebelum spec ini boleh ditutup? → A: Uji otomatis dashboard saja. Emulator dan perangkat fisik opsional.
- Koreksi 2026-12-20 dari inspeksi kode: server dashboard hanya menyajikan sertifikat server (`src/pairing.rs:323-327`, `with_no_client_auth()`). Pin sertifikat ada di sisi klien. Server juga bind ke `0.0.0.0`. FR lama tentang mTLS dan bind lokal diganti.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Transport dashboard tanpa advisory yang diketahui (Priority: P1)

Pemilik produk menjalankan dashboard. Pemeriksaan dependensi tidak lagi melaporkan advisory keamanan pada pustaka TLS dashboard.

**Why this priority**: Advisory TLS adalah risiko yang tercatat di `status.md`. Menutupnya menghapus satu item blokir.

**Independent Test**: Jalankan pemeriksaan advisory pada crate dashboard. Tidak ada advisory untuk pustaka TLS yang dipakai.

**Acceptance Scenarios**:

1. **Given** dashboard dibangun dari kode saat ini, **When** pemeriksaan advisory dijalankan, **Then** pustaka TLS tidak muncul.
2. **Given** versi lama masih tersimpan, **When** pemeriksaan diulang, **Then** hasilnya tetap bersih setelah cache dibersihkan.

---

### User Story 2 - Perilaku koneksi tidak berubah (Priority: P1)

Perangkat yang sudah dipasangkan tetap bisa terhubung ke dashboard. Sertifikat server yang disajikan tetap sama, jadi pin di perangkat lama tetap cocok.

**Why this priority**: Upgrade keamanan tidak boleh merusak pairing atau memaksa pairing ulang.

**Independent Test**: Bandingkan sertifikat server sebelum dan sesudah perubahan. Hubungkan perangkat uji yang sudah dipasangkan.

**Acceptance Scenarios**:

1. **Given** perangkat terpasang dengan pin lama, **When** perangkat menghubungi dashboard, **Then** sesi berjalan seperti sebelumnya.
2. **Given** sertifikat server sebelum perubahan, **When** sertifikat sesudah perubahan dibaca, **Then** keduanya identik.
3. **Given** kunci privat hilang atau tidak cocok, **When** dashboard mulai, **Then** server menolak start dan mencatat kesalahan.

---

### User Story 3 - Perlindungan terhadap klien nakal tetap ada (Priority: P2)

Klien jahat tidak bisa menghentikan dashboard dengan body raksasa, header berlebihan, atau koneksi menggantung.

**Why this priority**: Patch sebelumnya menambah batas ukuran dan waktu. Upgrade tidak boleh menghapus batas itu.

**Independent Test**: Kirim body dengan `Content-Length` palsu, header sangat banyak, dan koneksi idle. Dashboard tetap hidup dan tetap menerima koneksi sah.

**Acceptance Scenarios**:

1. **Given** klien mengirim `Content-Length` palsu, **When** body dibaca, **Then** proses tidak berhenti dan memori tetap terbatas.
2. **Given** klien mengirim lebih dari 100 header, **When** permintaan dibaca, **Then** koneksi ditutup.
3. **Given** klien diam lebih dari 10 detik, **When** batas waktu lewat, **Then** koneksi ditutup dan dashboard tetap melayani.

### Edge Cases

- Sertifikat server kedaluwarsa atau salah nama.
- Perangkat lama dengan sertifikat yang masih di-pin.
- Koneksi ditutup sepihak saat handshake.
- `close_notify` dikirim di tengah handshake.
- Dua perangkat terhubung bersamaan.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dashboard MUST memakai pustaka TLS yang tidak memiliki advisory keamanan terbuka pada saat rilis.
- **FR-002**: Dashboard MUST tetap menyajikan sertifikat server yang sama seperti sekarang.
- **FR-003**: Dashboard MUST tetap memakai kunci privat yang sama, agar pin di perangkat lama tetap cocok.
- **FR-004**: Dashboard MUST gagal aman bila sertifikat atau kunci privat tidak valid: server tidak start dan kesalahan dicatat.
- **FR-005**: Dashboard MUST tetap membatasi ukuran body, jumlah header, panjang baris, dan waktu baca/tulis seperti sekarang.
- **FR-006**: Dashboard MUST tetap mendengarkan pada antarmuka dan port yang sama seperti sekarang, termasuk akses LAN untuk pairing.
- **FR-007**: Perubahan MUST tidak mengubah format pesan, cara pairing, atau data tersimpan.
- **FR-008**: Dashboard MUST mencatat kegagalan handshake tanpa menuliskan rahasia sesi.

### Key Entities

- **Sesi dashboard**: koneksi TLS antara dashboard dan perangkat terpasang, dengan identitas perangkat terverifikasi.
- **Sertifikat perangkat**: identitas klien yang di-pin saat pairing.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pemeriksaan advisory melaporkan 0 temuan untuk pustaka TLS dashboard.
- **SC-002**: 100% uji dashboard yang ada lulus, termasuk uji koneksi dan uji batas sumber daya.
- **SC-003**: Handshake sah berhasil 100% pada 10 percobaan berturut-turut.
- **SC-004**: Sertifikat server yang disajikan identik 100% dengan versi sebelum perubahan pada 3 pemeriksaan berturut-turut.
- **SC-005**: Dashboard tetap melayani koneksi sah setelah 3 serangan klien nakal (body palsu, header berlebih, koneksi menggantung).
- **SC-006**: Tidak ada perubahan pada data pairing yang tersimpan; perangkat lama tetap terhubung tanpa pairing ulang.

## Assumptions

- Kode vendor `tiny_http` tetap dipakai; server tidak diganti.
- Cakupan hanya server TLS dashboard desktop. Klien TLS di agen Android dan transport remote tidak diubah.
- Versi pustaka TLS ditentukan di tahap plan, bukan di spec ini.
- Pin sertifikat dan format pesan tidak berubah, jadi perangkat lama tidak perlu pairing ulang.
- Bukti wajib adalah uji otomatis dashboard. Bukti emulator atau perangkat fisik bersifat opsional.
