# Feature Specification: Pembatalan pairing dari telepon

**Feature Branch**: `claude/spec-045-ulang` (dari `origin/main` 6ddc0fe)

**Created**: 2026-12-29

**Status**: Draft

**Input**: User description: "Pembatalan pairing dari telepon (POST /cancel-pair) sebagai perbaikan kontrak aditif dari uji vivo. Alasan kegagalan sesi kamera dipisah ke spec 046."

## Clarifications

### Session 2026-12-29

- Q: Apakah pembatalan wajib memeriksa status pairing, selain jendela 600 detik? → A: Ya. Pembatalan hanya diterima bila pairing belum pernah menerima status dari telepon.
- Q: Apa jawaban untuk permintaan pembatalan kedua, atau untuk pairing yang sudah tidak ada? → A: 401 `unauthorized` (pairing tidak ditemukan), sesuai kontrak `contracts/cancel-pair.md`. Daftar tidak berubah.
- Q: Bagaimana jika penyimpanan penanda status gagal? → A: Penanda disimpan ke disk dulu, baru diubah di memori. Bila penyimpanan gagal, state lama tetap utuh dan permintaan `/status` itu dijawab gagal (500 `status_not_saved`). Keputusan koordinator, 2026-12-29.
- Q: Apakah tidak ada pairing yang menerima status tanpa tersimpan? → A: Benar, karena status dianggap diterima hanya setelah penyimpanan berhasil. Telepon yang menerima 500 mencoba lagi pada tick berikutnya (lihat FR-006). Keputusan koordinator, 2026-12-29.
- Q: Apakah nama `too_old` untuk pairing yang sudah menerima status dipertahankan? → A: Ya. Kontrak ini aditif dan belum dirilis. Teks respons menjelaskan penyebab.
- Q: Cabang mana yang dimaksud spec ini? → A: `claude/spec-045-ulang`, dari `origin/main`. Cabang lama `claude/spec-045-redo` (PR 162) dibiarkan apa adanya.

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
6. **Given** `/status` pertama gagal disimpan (500 `status_not_saved`), **When** telepon mencoba lagi pada tick berikutnya dan kali ini tersimpan, **Then** pembatalan berikutnya ditolak 409 `too_old`.

### User Story 2 - Telepon dan dasbor versi lama tetap bekerja (Priority: P1)

Tidak semua telepon dan dasbor diperbarui bersamaan. Telepon versi lama harus tetap bisa dipasangkan dan mengirim status.

**Why this priority**: Memutus telepon yang sudah terpasang akan membuat anak tidak terlindungi.

**Independent Test**: Telepon versi lama yang tidak tahu endpoint pembatalan tetap dipasangkan dan mengirim status ke dasbor baru.

**Acceptance Scenarios**:

1. **Given** telepon versi lama yang tidak tahu endpoint pembatalan, **When** pairing dibuat, **Then** pairing berjalan seperti sebelumnya.
2. **Given** pairing yang disimpan sebelum fitur ini ada, **When** dasbor membaca berkasnya, **Then** pairing itu tetap terbaca dengan penanda status belum diset.

### Edge Cases

- Telepon menekan BATAL tetapi jaringan putus: pairing tetap ada di dasbor sampai orang tua menghapusnya manual lewat tombol hapus pairing yang sudah ada di dasbor. Ini diterima sebagai risiko residual (lihat plan.md, Catatan Risiko Residual).
- Pairing lama tanpa release code tidak bisa dibatalkan dari telepon (401). Penghapusannya juga lewat tombol hapus pairing di dasbor.
- Release code kosong (perangkat lama yang dipasangkan sebelum release code ada): pembatalan ditolak.
- Permintaan pembatalan dikirim dua kali: permintaan kedua menjawab 401 `unauthorized` (pairing tidak ditemukan) dan tidak mengubah daftar.
- Penyimpanan penanda status gagal saat `/status` diterima: `/status` dijawab 500 `status_not_saved`, state lama utuh, dan telepon mencoba lagi.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Dasbor MUST menyediakan endpoint `POST /cancel-pair` yang menerima token dan release code dalam body, bukan di query string, agar rahasia tidak tercatat di log akses (Prinsip IV). Bentuk body ada di kontrak.
- **FR-002**: Dasbor MUST menghapus pairing hanya bila token dan release code cocok dengan pairing yang sama, release code tidak kosong, pairing dibuat tidak lebih dari 600 detik yang lalu, dan pairing itu belum pernah menerima status dari telepon. Jawaban untuk permintaan yang tidak memenuhi syarat sesuai `contracts/cancel-pair.md`.
- **FR-003**: Penanda "sudah menerima status" MUST disimpan bersama data pairing dan tahan restart. Penanda diset saat `/status` pertama diterima dengan token pairing yang valid. Urutannya MUST: (1) cek token, (2) simpan data pairing dengan penanda ke disk sebelum state lain di handler `/status` diubah (usage, lokasi, komunikasi, audit, dan lainnya), (3) bila berhasil, ubah penanda dan state di memori, lalu jawab sukses. Bila penyimpanan gagal, penanda dan state di memori MUST tetap seperti semula, dan `/status` MUST dijawab 500 `status_not_saved`. Dengan begitu tidak ada status yang dianggap diterima tanpa tersimpan.
- **FR-004**: Dasbor MUST tidak mengubah perangkat lain saat satu pembatalan diproses. Setiap pembatalan yang berhasil MUST dicatat di log audit dasbor tanpa token dan release code.
- **FR-005**: Telepon MUST memanggil pembatalan saat orang tua menekan BATAL setelah pairing berhasil, lewat koneksi yang dipin ke sertifikat pairing.
- **FR-006**: Telepon yang menerima `/status` berjawab 500 `status_not_saved` MUST mencoba lagi pada tick berikutnya, sesuai perilaku `pushStatus` yang sudah ada (galat non-2xx dilempar dan dicoba ulang). Pairing dan token di telepon tidak berubah. Penolakan pembatalan tidak bergantung pada telepon, karena penanda disimpan di dasbor (FR-003).
- **FR-007**: Dasbor MUST menyimpan pairing dengan penanda status di berkas data pairing yang sama dengan daftar perangkat. Berkas lama tanpa penanda MUST tetap terbaca dengan penanda belum diset.
- **FR-008**: Setiap permintaan pembatalan MUST membawa Correlation ID yang dibuat dasbor, dikembalikan di header respons `X-Correlation-Id`, dan dicatat di tepat satu baris log untuk permintaan itu.
- **FR-009**: Galat MUST tidak ditelan diam-diam. Setiap jalur galat pembatalan MUST menghasilkan kode tetap (lihat kontrak) dan baris log, dan tidak boleh berakhir pada blok kosong.
- **FR-010**: Log MUST tidak memuat token, release code, PIN, atau data anak. Log hanya memuat Correlation ID, nama peristiwa, dan kode hasil. Setiap permintaan pembatalan menghasilkan tepat satu baris log, termasuk saat penyimpanan gagal. Catatan audit hanya untuk pembatalan yang berhasil (FR-004), dan bukan pengganti baris log.

### Key Entities

- **Pairing baru**: pasangan token dan release code yang dibuat saat pairing berhasil, dengan waktu pembuatan dan penanda status-sudah-diterima.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Pembatalan yang sah menghapus perangkat dari daftar dasbor dalam satu permintaan.
- **SC-002**: Semua permintaan pembatalan yang tidak sah (kredensial salah, pairing lama, pairing sudah berjalan, release code kosong) ditolak tanpa mengubah daftar.
- **SC-003**: Telepon versi lama tetap berhasil dipasangkan dan mengirim status tanpa perubahan perilaku, diuji di kedua arah.
- **SC-004**: Setiap permintaan pembatalan menghasilkan tepat satu baris log beriringan Correlation ID, dan tidak ada baris log yang memuat token atau release code.
- **SC-005**: Setiap `/status` yang gagal disimpan dijawab 500 dan tidak mengubah penanda di memori.

- Q: Di mana token dan release code dikirim? → A: di body JSON. Query string tercatat di log akses dan proxy, sehingga melanggar Prinsip IV. Keputusan agen, disetujui koordinator, 2026-12-30.
- Q: Apa urutan cek bila lebih dari satu syarat gagal? → A: kredensial dulu (401: kredensial salah, release code kosong, pairing tidak ada), lalu aturan pairing (409: lebih dari 600 detik atau sudah menerima status).
- Q: Apa pemicu pembatalan dari telepon? → A: tombol BATAL di dialog konfirmasi setelah pairing berhasil. Tidak ada pemicu lain.

## Assumptions

- Dasbor dan telepon berada di jaringan lokal yang sama selama pairing.
- Telepon yang dipasangkan sebelum fitur ini dibuat tidak memiliki release code dan tidak bisa membatalkan pairing lewat endpoint ini.
- Pemeriksaan "belum menerima status" memakai penanda yang disimpan di data pairing (FR-003), dan catatan status di memori diperiksa sebagai pengaman tambahan.
- "Terpasang" di telepon berarti token pairing tersimpan di preferensi aplikasi (yang dibaca `isPaired`). Di jalur BATAL, token belum disimpan (preferensi ditulis setelah persetujuan), sehingga keadaan "terpasang" tidak berubah oleh pembatalan, baik berhasil maupun gagal.
- Permintaan yang dijawab sebelum routing (GET, body terlalu besar 413, panjang tidak diketahui 411) berada di luar "permintaan pembatalan" dan tidak wajib punya Correlation ID atau baris log.
- Penetapan endpoint baru oleh koordinator belum disetujui maintainer (Prinsip XI). Menunggu keputusan Rezza.
- "Tick berikutnya" berarti interval sinkronisasi yang sudah ada di telepon. Tidak ada batas percobaan ulang tambahan.
- Uji vivo sebagai bukti dunia nyata dilakukan terpisah dan tidak termasuk spec ini.
- Fondasi Correlation ID dan logging terstruktur untuk seluruh repo belum ada. Spec ini hanya menerapkannya pada alur pembatalan. Penerapan ke alur lain dicatat sebagai spec terpisah.
- Alasan kegagalan sesi kamera (`reason`) dipisah ke spec 046.
