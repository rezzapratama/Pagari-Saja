# Feature Specification: Pembatalan pairing dan alasan kegagalan sesi kamera

**Feature Branch**: `claude/spec-045-redo` (PR 162; cabang lama `claude/spec-045-cancel-reason` sebagai arsip)

**Created**: 2026-12-29

**Status**: Draft

**Input**: User description: "Dua perbaikan kontrak aditif dari uji vivo: pembatalan pairing dari telepon (POST /cancel-pair) dan alasan kegagalan sesi kamera jarak jauh (field reason)."

## Clarifications

### Session 2026-12-29

- Q: Kapan kanal notifikasi dianggap diblokir (channel_blocked) dan bukan notifications_off? → A: Hanya bila izin notifikasi aplikasi aktif tetapi kanal notifikasi Pagari dimatikan. Selain itu notifications_off.
- Q: Kapan izin kamera dilaporkan sebagai camera_permission_denied? → A: Untuk kamera depan atau belakang, bila izin kamera belum diberikan. Selain itu capture_failed.
- Q: Apakah pembatalan wajib memeriksa status pairing, selain jendela 600 detik? → A: Ya. Pembatalan hanya diterima bila pairing belum pernah menerima status dari telepon.
- Q: Apa jawaban untuk permintaan pembatalan kedua, atau untuk pairing yang sudah tidak ada? → A: 401 `unauthorized` (pairing tidak ditemukan), sesuai kontrak `contracts/cancel-pair.md`. Daftar tidak berubah.
- Q: Cabang mana yang dimaksud spec ini? → A: `claude/spec-045-redo`, cabang PR 162. Nama lama `claude/spec-045-cancel-reason` tinggal sebagai arsip.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Batalkan pairing yang salah (Priority: P1)

Orang tua memasangkan telepon anak dari dasbor. Setelah pairing berhasil, telepon menampilkan dialog konfirmasi dan orang tua menekan BATAL karena alamat dasbor tidak dikenali. Perangkat itu harus hilang dari daftar dasbor, sehingga dasbor tidak menyimpan kepercayaan pada pairing yang dibatalkan.

**Why this priority**: Pairing yang dibatalkan tetapi masih tersimpan di dasbor memberi akses kepada dasbor yang tidak disetujui orang tua. Ini risiko keamanan paling tinggi.

**Independent Test**: Pasangkan telepon, tekan BATAL di dialog konfirmasi, lalu periksa bahwa perangkat tidak ada di daftar dasbor dan dasbor menolak permintaan memakai token itu.

**Acceptance Scenarios**:

1. **Given** pairing baru berhasil dalam 600 detik terakhir dan belum pernah menerima status, **When** telepon mengirim pembatalan dengan token dan release code yang cocok, **Then** dasbor menghapus pairing itu dan menjawab berhasil.
2. **Given** pairing baru, **When** pembatalan dikirim tanpa release code atau dengan release code yang salah, **Then** dasbor menolak dan pairing tetap ada.
3. **Given** pairing yang sudah lebih dari 600 detik, **When** pembatalan dikirim dengan kredensial yang benar, **Then** dasbor menolak dan pairing tetap ada.
4. **Given** dua perangkat dipasangkan, **When** satu perangkat membatalkan dirinya sendiri, **Then** perangkat lain tidak berubah.
5. **Given** pairing baru yang sudah menerima status dari telepon, **When** pembatalan dikirim, **Then** dasbor menolak karena pairing itu sudah berjalan normal.

### User Story 2 - Tahu mengapa sesi kamera gagal (Priority: P2)

Orang tua meminta gambar kamera jarak jauh, tetapi sesi gagal. Dasbor harus menampilkan alasan yang bisa ditindaklanjuti, bukan hanya "menolak atau gagal menangkap".

**Why this priority**: Kegagalan tanpa penjelasan membuat orang tua mengira aplikasi rusak. Ini berdampak pada kepercayaan, tetapi tidak merusak keamanan.

**Independent Test**: Matikan notifikasi Pagari di telepon, minta sesi kamera, lalu periksa bahwa dasbor menampilkan alasan notifikasi mati.

**Acceptance Scenarios**:

1. **Given** notifikasi Pagari dimatikan di telepon, **When** sesi kamera diminta, **Then** dasbor menampilkan alasan notifikasi mati.
2. **Given** izin kamera belum diberikan, **When** sesi kamera diminta, **Then** dasbor menampilkan alasan izin kamera.
3. **Given** telepon versi lama yang tidak mengirim alasan, **When** sesi gagal, **Then** dasbor menampilkan pesan umum dan tidak error.

### User Story 3 - Telepon dan dasbor versi lama tetap bekerja (Priority: P1)

Tidak semua telepon dan dasbor diperbarui bersamaan. Telepon versi lama harus tetap bisa dipasangkan dan mengirim status. Dasbor versi lama harus tetap menerima data dari telepon baru.

**Why this priority**: Memutus telepon yang sudah terpasang akan membuat anak tidak terlindungi.

**Independent Test**: Uji kedua arah: telepon versi lama dengan dasbor baru, dan telepon baru dengan dasbor versi lama.

**Acceptance Scenarios**:

1. **Given** telepon versi lama yang tidak tahu endpoint pembatalan, **When** pairing dibuat, **Then** pairing berjalan seperti sebelumnya.
2. **Given** frame tanpa field alasan, **When** dasbor menerimanya, **Then** frame diterima tanpa error.
3. **Given** dasbor versi lama, **When** menerima frame dengan field alasan, **Then** field itu diabaikan tanpa menolak frame.

### Edge Cases

- Telepon menekan BATAL tetapi jaringan putus: pairing tetap ada di dasbor sampai orang tua menghapusnya manual. Ini diterima dan dicatat sebagai risiko residual.
- Release code kosong (perangkat lama yang dipasangkan sebelum release code ada): pembatalan ditolak.
- Permintaan pembatalan dikirim dua kali: permintaan kedua menjawab 401 `unauthorized` (pairing tidak ditemukan) dan tidak mengubah daftar.
- Notifikasi dimatikan dan izin kamera juga dicabut: hanya satu alasan yang dikirim, sesuai urutan prioritas di FR-006.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dasbor MUST menyediakan endpoint pembatalan pairing yang menerima token dan release code.
- **FR-002**: Dasbor MUST menghapus pairing hanya bila token dan release code cocok dengan pairing yang sama, release code tidak kosong, pairing dibuat tidak lebih dari 600 detik yang lalu, dan pairing itu belum pernah menerima status dari telepon.
- **FR-003**: Dasbor MUST menolak pembatalan untuk pairing yang sudah menerima status dari telepon. Penanda "sudah menerima status" MUST disimpan bersama data pairing dan tahan restart, tidak hanya di memori. Penanda itu diset saat status pertama diterima, yaitu setiap `/status` yang diterima dengan token pairing yang valid, dan disimpan bersama perubahan itu.
- **FR-004**: Dasbor MUST tidak mengubah perangkat lain saat satu pembatalan diproses. Setiap pembatalan yang berhasil MUST dicatat di log audit dasbor tanpa token dan release code.
- **FR-005**: Telepon MUST memanggil pembatalan saat orang tua menekan BATAL setelah pairing berhasil, lewat koneksi yang dipin ke sertifikat pairing.
- **FR-006**: Telepon MUST mengisi alasan kegagalan sesi kamera dengan salah satu kode tetap: no_consent, expired, notifications_off, channel_blocked, camera_permission_denied, capture_failed, too_large. channel_blocked hanya bila izin notifikasi aplikasi aktif tetapi kanal notifikasi Pagari dimatikan; selain itu notifications_off. camera_permission_denied hanya untuk kamera depan atau belakang bila izin kamera belum diberikan; selain itu capture_failed. Bila lebih dari satu kondisi berlaku, telepon mengirim alasan pertama dalam urutan tetap: no_consent, expired, notifications_off, channel_blocked, camera_permission_denied, capture_failed, too_large. Dasbor juga mengenali no_pending_request untuk frame yang datang tanpa permintaan aktif; alasan ini dicatat dasbor sendiri dan tidak dikirim telepon.
- **FR-007**: Dasbor MUST menampilkan pesan yang sesuai untuk setiap alasan, dan pesan umum untuk alasan yang tidak dikenal atau tidak ada. Teks per alasan (sumber: `code/desktop-dashboard/src/remote-reason.ts`; daftar ini salinan referensi, dan setiap kode FR-006 menampilkan teks yang sama): `no_consent`: "Izin sesi jarak jauh belum aktif di telepon anak."; `expired`: "Permintaan sudah kedaluwarsa sebelum telepon menjawab."; `notifications_off`: "Notifikasi Pagari di telepon anak dimatikan."; `channel_blocked`: "Saluran notifikasi Pagari di telepon anak diblokir."; `camera_permission_denied`: "Izin kamera belum diberikan di telepon anak."; `capture_failed`: "Telepon gagal mengambil gambar."; `too_large`: "Hasil terlalu besar untuk dikirim."; `no_pending_request`: "Tidak ada permintaan aktif saat telepon mengirim hasil."; pesan umum: "Perangkat menolak atau gagal menangkap."
- **FR-008**: Field baru MUST opsional. Frame dan pairing tanpa field baru MUST tetap diterima.
- **FR-009**: Alasan MUST tidak pernah memuat isi media atau kredensial.
- **FR-010**: Setiap permintaan pembatalan MUST membawa Correlation ID yang dibuat dasbor, dikembalikan di header respons `X-Correlation-Id`, dan dicatat di baris log untuk permintaan itu. Versi ini tidak membaca Correlation ID dari telepon; penerimaannya ditunda ke spec terpisah. Alur kegagalan sesi kamera MUST memakai alasan tetap FR-006 sebagai penanda log.
- **FR-011**: Galat MUST tidak ditelan diam-diam. Setiap jalur galat pembatalan dan sesi kamera MUST menghasilkan kode tetap (lihat kontrak) dan baris log, dan tidak boleh berakhir pada blok kosong.
- **FR-012**: Log MUST tidak memuat token, release code, PIN, atau data anak (media, lokasi, isi pesan). Log hanya memuat Correlation ID, nama peristiwa, dan kode hasil.
- **FR-013**: Dasbor MUST menerima `reason` hanya dari daftar tetap FR-006 (dan no_pending_request). Nilai lain MUST dicatat sebagai `unknown` di log audit, bukan diteruskan apa adanya.

### Key Entities

- **Pairing baru**: pasangan token dan release code yang dibuat saat pairing berhasil, dengan waktu pembuatan dan status telah-menerima-status.
- **Frame sesi jarak jauh**: potongan media dengan penanda berhasil atau gagal dan alasan opsional.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pembatalan yang sah menghapus perangkat dari daftar dasbor dalam satu permintaan.
- **SC-002**: Semua permintaan pembatalan yang tidak sah (kredensial salah, pairing lama, pairing sudah berjalan, release code kosong) ditolak tanpa mengubah daftar.
- **SC-003**: Telepon versi lama tetap berhasil dipasangkan dan mengirim status tanpa perubahan perilaku, diuji di kedua arah.
- **SC-004**: Setiap kegagalan sesi kamera menampilkan alasan yang spesifik, atau pesan umum bila alasan tidak ada.
- **SC-005**: Setiap permintaan pembatalan menghasilkan tepat satu baris log beriringan Correlation ID, dan tidak ada baris log yang memuat token atau release code.

## Assumptions

- Dasbor dan telepon berada di jaringan lokal yang sama selama pairing.
- Telepon yang dipasangkan sebelum fitur ini dibuat tidak memiliki release code dan tidak bisa membatalkan pairing lewat endpoint ini.
- Pemeriksaan "belum menerima status" memakai penanda yang disimpan di data pairing (FR-003). Catatan status sinkronisasi di memori juga diperiksa sebagai pengaman tambahan (T009).
- Uji vivo sebagai bukti dunia nyata tetap dilakukan terpisah dan tidak termasuk spec ini.
- Fondasi Correlation ID dan logging terstruktur untuk seluruh repo belum ada. Spec ini hanya menerapkannya pada alur 045 (pembatalan dan sesi kamera). Penerapan ke alur lain dicatat sebagai spec terpisah.
- Kontrak galat dan pesan berlaku sama untuk Rust, Tauri, dan Android. Ios-agent belum mengimplementasikan pairing, sehingga kontrak dicatat untuk iOS dan wajib diikuti saat pairing iOS dibuat.
