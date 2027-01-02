# Feature Specification: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Feature Branch**: `claude/spec-036-redo`

**Created**: 2026-12-29

**Status**: Draft

**Input**: User description: "Spec 036 - Jalur koneksi cerdas untuk pairing dan sinkron lewat Wi-Fi, backend saja."

## Ringkasan Lingkup

Fitur ini membuat perangkat anak dan dasbor orang tua memilih jalur koneksi sendiri: jaringan lokal (LAN) lebih dulu, lalu Tailscale bila LAN gagal, dan memilih ulang saat jaringan berganti. Lingkup spec ini hanya backend. Tidak ada layar baru. Tampilan jalur di dasbor menyusul di spec terpisah setelah referensi layar tersedia. Tampilan baru di spec ini hanya tiga: baris peringatan FR-013 dan tanda jalur tidak dibawa (FR-006), keduanya di daftar status per perangkat, serta dialog konfirmasi pairing ulang (FR-007) di dasbor. Tidak ada layar baru.

Sebagian pemilihan jalur sudah ada di perangkat Android. Yang baru di spec ini: pemantauan perubahan jaringan, pemilihan jalur di sisi backend, dan perlindungan agar pairing ulang tidak menghapus jalur jarak jauh tanpa konfirmasi.

## Clarifications

### Session 2026-12-29

Catatan: keputusan bertanda "Keputusan agen" atau "Keputusan koordinator" belum disetujui Rezza dan bisa dikoreksi. Keputusan lain bertanda "Disetujui" di plan, Complexity Tracking.

- Q: Kapan jalur dievaluasi ulang setelah jaringan berganti? → A: Saat ada peristiwa perubahan jaringan dari sistem, dan saat sinkron berikutnya dimulai. Tidak ada timer polling.
- Q: Siapa yang mengonfirmasi penghapusan jalur jarak jauh saat pairing ulang? → A: Orang tua di dasbor, bukan perangkat anak.
- Q: Apa yang terjadi setelah tiga kali coba ulang gagal di kedua jalur? → A: Perangkat ditandai offline dengan alasan tetap. Percobaan berikutnya dimulai saat sinkron berikutnya, bukan dengan timer.
- Q: Siapa yang memutuskan jalur, Rust atau Android? → A: Rust (`opg-core/src/path.rs`) memutuskan jalur. Shim Tailscale di Android menjalankan koneksi Tailscale dan melaporkan statusnya ke Rust. Kontrak ada di `contracts/path-events.md`. (Keputusan koordinator, 2026-12-29.)
- Q: Berapa batas waktu satu percobaan koneksi? → A: 3 detik per percobaan. Jeda coba ulang tetap 2, 5, dan 10 detik, sehingga total jeda 17 detik di luar batas waktu koneksi.
- Q: Berapa jarak minimum antara dua pemilihan jalur, agar jalur tidak bolak-balik? → A: 10 detik (dijawab agen, tidak pernah disetujui Rezza). Dihapus 2027-01-02 (H6): pola pemanggilan `choose_path` membuat aturan ini tidak pernah aktif, karena setiap sinkron mulai dari LAN. Lihat FR-014 (dihapus) dan contracts bagian 3, R7 (dihapus).
- Q: Apa yang terjadi bila shim Tailscale belum punya kunci atau gagal berjalan? → A: Jalur Tailscale dianggap tidak tersedia dengan alasan `no_tailscale`. Sinkron lewat LAN dan kebijakan tersimpan tetap berjalan (FR-010, FR-012).
- Q: Apa yang terjadi bila Tailscale menolak kunci sekali pakai karena kedaluwarsa atau dicabut? → A: Alasan `key_rejected` (revisi dari `no_tailscale`), dengan satu pesan tetap yang meminta orang tua membuat kunci baru di konsol Tailscale lalu memasangkan ulang dari dasbor (FR-013). Tidak ada percobaan ulang diam-diam dan tidak ada tebakan masa berlaku. Penempatan pesan: baris status per perangkat yang sudah ada di dasbor. (Disetujui Rezza lewat kartu keputusan 2026-12-31 03:15 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKBZsxfyFGK87UxZGtyvUKym); **disetujui ulang**, karena pesan asalnya ditandai approves_nothing setelah perangkat dihapus.)

- Q: Berapa percobaan LAN dalam satu siklus? → A: Empat, yaitu satu percobaan awal dan tiga coba ulang dengan jeda 2, 5, dan 10 detik. Maksimum 29 detik (contracts bagian 2a). (Keputusan agen.)
- Q: Apa alasan saat Tailscale menolak kunci? → A: `key_rejected`, terpisah dari `no_tailscale` (contracts bagian 5). (Keputusan agen.)
- Q: Siapa pemilik socket LAN, dan siapa yang menegakkan batas 3 detik? → A: Android memegang socket LAN, dan batas 3000 ms diberikan Rust lewat `connect_timeout_ms` (contracts bagian 2). Dipilih dari kode yang ada: `SyncClient.kt` memakai `HttpURLConnection`. (Keputusan agen.)
- Q: Dari mana Correlation ID 16 karakter saat helper spec 045 belum ada? → A: Pembangkit sementara di `path.rs` (T067), diganti helper 045 saat tersedia. (Keputusan agen.)
- Q: Bagaimana penghapusan jalur jarak jauh dikonfirmasi tanpa layar baru? → A: Parameter `confirm_remote_removal` dan satu tombol di dialog pairing ulang yang sudah ada (contracts bagian 6). (Keputusan koordinator, bukan jawaban Rezza.)

### Session 2027-01-02

Catatan: keputusan bertanda "Keputusan koordinator" berasal dari hasil analisa resmi pada commit `9691dd9` (laporan audit), bukan persetujuan Rezza.

- Q: Kapan Android menjalankan node Tailscale? → A: `RemoteSupervisor` hanya memegang siklus hidup node: mulai segera saat SOS atau peringatan mendesak, berhenti saat idle atau offline, dan backoff saat start gagal. Pendaftaran tailnet dicoba saat pairing bila ada konfigurasi remote, dengan batas waktu; kegagalannya tidak menggagalkan pairing LAN. Selain itu node mulai setelah percobaan LAN pertama gagal; bila belum up setelah percobaan keempat, hasilnya `no_tailscale`. (Keputusan koordinator, A1.)
- Q: Apa yang terjadi bila sinkron terputus karena jaringan berganti (R8)? → A: `sync_interrupted` = true langsung menghasilkan `offline` dengan `reason` = `network_changed` dan baris `jalur.pindah_jaringan` dengan result `interrupted`. Sinkron itu selesai. Sinkron berikutnya mulai dari LAN setelah jeda 1000 ms. (Keputusan koordinator, A2.)
- Q: Apa yang diuji T058 di `path.rs` untuk kunci ditolak? → A: Keputusan LAN dengan `path_reason` = `key_rejected` saat LAN berhasil. Penghapusan `remote_host` dan kunci diuji di Android (T107), karena `path.rs` tidak melihat keduanya. (Keputusan koordinator, A3.)
- Q: Apa yang ditunggu T066? → A: PR 170 dengan helper spec 045. Tidak ada pembangkit `cid` sementara di tugas itu. (Keputusan koordinator, A4.)
- Q: Kapan HP boleh menghapus jalur remote lama setelah pairing ulang? → A: Hanya bila respons pairing membawa konfigurasi baru, atau `remote_removal_confirmed` = true (orang tua sudah mengonfirmasi di dasbor). Tanpa keduanya, jalur lama tetap. (Keputusan koordinator, C1.)
- Q: Kapan dialog konfirmasi muncul, dan apa arti "Batal"? → A: Konfirmasi terjadi di dasbor sebelum pairing ulang dimulai. "Batal" berarti pairing ulang tidak dimulai dan semua pengaturan tetap utuh. Teks dialog ada di contracts bagian 5a. (Keputusan koordinator, H1.)
- Q: Berapa waktu kirim SOS terburuk, dibandingkan rancangan 29 detik? → A: Belum ditetapkan. Angka dikirim ke koordinator sebelum aturan SOS ditetapkan. Bagian lain tetap berjalan. (Menunggu keputusan koordinator.)

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Sinkron lewat jaringan lokal (Priority: P1)

Orang tua dan perangkat anak berada di jaringan Wi-Fi yang sama. Sistem menyambung lewat jaringan lokal tanpa bergantung pada layanan pihak ketiga.

**Why this priority**: Ini jalur tercepat dan tidak butuh pihak ketiga. Tanpa ini, fitur tidak punya nilai.

**Independent Test**: Dengan dua perangkat di satu jaringan dan Tailscale dimatikan, sinkron berjalan dan jalur yang dipakai tercatat sebagai lokal.

**Acceptance Scenarios**:

1. **Given** perangkat anak dan dasbor di satu jaringan lokal, **When** sinkron dimulai, **Then** jalur lokal dipilih dan tercatat dengan Correlation ID.
2. **Given** jalur lokal dipilih, **When** sinkron selesai, **Then** tidak ada permintaan yang dikirim ke layanan Tailscale.

---

### User Story 2 - Pindah ke Tailscale saat LAN gagal (Priority: P1)

Jaringan lokal terlihat sama, tetapi koneksi tertahan atau gagal. Sistem mencoba ulang beberapa kali, lalu memakai Tailscale bila tersedia.

**Why this priority**: Ini yang membuat sinkron tetap berjalan saat jaringan tidak ideal.

**Independent Test**: Blokir koneksi lokal antara dua perangkat dengan Tailscale aktif, lalu pastikan sinkron berhasil lewat Tailscale.

**Acceptance Scenarios**:

1. **Given** koneksi lokal gagal empat kali (satu percobaan awal dan tiga coba ulang) dengan jeda bertingkat, **When** Tailscale aktif, **Then** sistem memakai Tailscale dan mencatat alasan pindah.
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

Orang tua memasangkan ulang perangkat. Bila pairing ulang tidak membawa konfigurasi jalur jarak jauh, sistem memberi tanda dan meminta konfirmasi sebelum menghapus jalur lama.

**Why this priority**: Penghapusan diam-diam membuat perangkat tidak bisa dijangkau lagi tanpa penjelasan. Ini masalah yang sudah terbukti di kode.

**Independent Test**: Pasangkan ulang tanpa konfigurasi jalur jarak jauh, lalu pastikan jalur lama tetap ada sampai dikonfirmasi.

**Acceptance Scenarios**:

1. **Given** jalur jarak jauh tersimpan, **When** pairing ulang tidak membawa konfigurasi jalur, **Then** jalur lama tidak dihapus dan sistem memberi tanda "jalur jarak jauh tidak dibawa".
2. **Given** tanda itu tampil, **When** orang tua mengonfirmasi penghapusan, **Then** jalur lama dihapus dan kejadian tercatat.

---

### User Story 5 - Penemuan dasbor tanpa mengetik alamat (Priority: P1)

Perangkat anak menemukan dasbor di jaringan lokal secara otomatis. Alamat IP yang berubah tidak memutus identitas.

**Why this priority**: Alamat IP sering berubah karena DHCP. Identitas harus tetap valid.

**Independent Test**: Ubah alamat IP dasbor, lalu pastikan perangkat anak menemukannya lagi dan mengenali identitasnya.

**Acceptance Scenarios**:

1. **Given** dasbor sudah dipasangkan, **When** alamat IP-nya berubah, **Then** perangkat anak menemukan dasbor lewat penemuan lokal dan tetap mengenalinya.
2. **Given** alamat IP berubah dan penemuan lokal gagal, **When** sinkron dicoba, **Then** jalur Tailscale dipakai.
3. **Given** penemuan lokal menemukan kandidat alamat, **When** sambungan TLS ke kandidat itu tidak cocok dengan cert_pin tersimpan, **Then** token tidak dikirim, kandidat diabaikan, dan host tersimpan tidak berubah.

---

### Edge Cases

- Jaringan berganti di tengah sinkron: sinkron itu selesai dengan `offline` dan alasan `network_changed` (kontrak bagian 3, R8). Sinkron berikutnya mulai dari LAN lagi (R1) setelah jeda 1000 ms, dan bila LAN gagal, Tailscale dipakai (R2 sampai R4).
- Dua jalur sama-sama gagal dalam waktu singkat: perangkat ditandai offline, kebijakan terakhir tetap berlaku.
- QR pairing lama (tanpa penanda baru) masih dipindai: harus tetap diterima.
- Dasbor versi lama yang tidak mengirim Correlation ID: harus tetap bisa sinkron.
- Perangkat sudah dipasangkan sebelumnya: sinkron berjalan tanpa pairing ulang.
- Penemuan lokal menemukan dua dasbor dengan nama sama: sidik sertifikat yang menentukan, bukan nama.
- Shim Tailscale gagal saat sinkron sedang berjalan: jalur lokal tetap dipakai, dan pemilihan berikutnya memakai alasan `no_tailscale` (FR-012).
- Tailscale terpilih tetapi sambungannya gagal di tengah sinkron: sinkron itu gagal dengan alasan `no_tailscale` (kontrak bagian 3, R9) dan tidak pindah ke LAN dalam sinkron yang sama. Data tetap di HP dan dicoba lagi pada sinkron berikutnya, yang mulai dari LAN (R1).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Sistem MUST memilih jalur lokal terlebih dahulu, lalu Tailscale bila jalur lokal gagal dan Tailscale tersedia (status shim `up`, lihat `contracts/path-events.md` bagian 1).
- **FR-002**: Sistem MUST mencoba ulang jalur lokal tiga kali (empat percobaan termasuk percobaan awal) dengan jeda 2, 5, dan 10 detik dan batas waktu 3 detik per percobaan, sebelum pindah atau menandai offline.
- **FR-003**: Sistem MUST mengevaluasi ulang jalur saat ada peristiwa perubahan jaringan dari sistem, dan saat sinkron berikutnya dimulai. Peristiwa jaringan menandai jalur lama usang dan memicu satu sinkron dengan jeda 1000 ms agar peristiwa beruntun digabung. Pemilihan jalur tetap terjadi di dalam sinkron, tanpa evaluasi terpisah di latar. Tidak ada timer polling.
- **FR-004**: Sistem MUST mengenali dasbor dari sidik sertifikat (pin TLS), bukan dari alamat IP atau ID dari mDNS.
- **FR-005**: Sistem MUST menemukan dasbor di jaringan lokal secara otomatis bila alamat IP berubah. Kandidat hanya dipakai setelah sambungan TLS cocok dengan cert_pin tersimpan; token tidak dikirim sebelum itu. Urutannya: pin TLS, lalu token. ID dari mDNS tidak dipakai sebagai bukti identitas; bukti hanya pin, karena sertifikat dasbor dibuat sekali dan dipakai terus. Bila sertifikat berganti dan pin tidak cocok, HP tidak pernah menerima pin baru otomatis. Pesan "sertifikat dasbor tidak cocok, pasangkan ulang bila dasbor baru dipasang ulang" tampil di baris status HP untuk host tersimpan, dan peristiwanya dicatat tanpa nilai pin. Kandidat mDNS yang tidak cocok cukup diabaikan, karena bisa saja dasbor milik orang lain. Perangkat tanpa cert_pin tidak memakai penemuan otomatis.
- **FR-006**: Respons pairing MUST memberi tanda bila konfigurasi jalur jarak jauh tidak dibawa, dan dasbor MUST menampilkan tanda itu di daftar status perangkat.
- **FR-007**: Pairing ulang MUST NOT menghapus konfigurasi jalur jarak jauh yang tersimpan tanpa konfirmasi eksplisit dari orang tua di dasbor. Konfirmasi terjadi di dasbor sebelum pairing ulang dimulai (dialog pairing ulang, kontrak bagian 5a). "Batal" berarti pairing ulang tidak dimulai dan semua pengaturan tetap utuh. HP hanya menghapus atau mengganti `remote_host` dan kunci bila respons pairing membawa konfigurasi baru atau `remote_removal_confirmed` = true (kontrak bagian 6).
- **FR-008**: Setiap pemilihan dan pergantian jalur MUST dicatat dengan Correlation ID dan alasan hasilnya, tanpa token, kode pairing, atau data anak di log.
- **FR-009**: Perubahan MUST bersifat aditif terhadap protokol. QR dan respons pairing dari versi sebelumnya MUST tetap diterima.
- **FR-010**: Kegagalan jalur MUST tetap membiarkan sinkronisasi kebijakan yang sudah tersimpan lokal berjalan.
- **FR-011**: Sistem MUST tidak menganggap alamat IP dalam QR sebagai satu-satunya tujuan.
- **FR-012**: Kegagalan shim Tailscale (belum punya kunci, tidak bisa dijalankan, atau gagal tersambung) MUST tetap membiarkan jalur lokal berjalan. Kegagalan itu dilaporkan sebagai alasan `no_tailscale`.
- **FR-013**: Bila Tailscale menolak kunci sekali pakai (kedaluwarsa atau dicabut) dengan alasan `key_rejected`, bukan `no_tailscale`, dasbor MUST menampilkan satu pesan tetap yang meminta orang tua membuat kunci baru lalu memasangkan ulang dari dasbor, kapan pun shim melaporkan `key_rejected`, termasuk saat sinkron lewat LAN berhasil, sebagai baris peringatan di daftar status per perangkat yang sudah ada (tanpa layar baru), dan Android MUST melaporkan penolakan itu lewat status sinkron. Penolakan itu MUST tidak menghapus jalur LAN, kebijakan tersimpan, atau konfigurasi jalur jarak jauh.
- **FR-014**: (dihapus 2027-01-02, H6). Jarak minimum 10 detik tidak pernah aktif dengan pola pemanggilan yang ada. Nomor tidak dipakai ulang.
- **FR-015**: Shim Tailscale MUST mematikan unggahan log ke layanan Tailscale (build dengan tag `ts_omit_logtail` (`HasLogTail` = false) dan `TS_NO_LOGS_NO_SUPPORT` aktif sebelum server dijalankan). Nama node MUST berbentuk `pagari-` diikuti id acak yang tidak diturunkan dari model perangkat, nama anak, atau id perangkat. Orang tua tetap melihat nama yang mereka beri lewat pemetaan lokal di dasbor. Keduanya dibuktikan lewat tes (T078).

- **FR-016**: Jalur Tailscale MUST nonaktif secara bawaan. Jalur aktif hanya saat pairing dengan konfigurasi remote (AMB-16). Tanpa konfigurasi remote, tidak ada koneksi ke layanan koordinasi Tailscale, dan LAN tetap berjalan. Gerbang ini memakai data di HP (`remote_host` dan state node), bukan `remote.json` dasbor. State node dihapus saat konfigurasi remote dicabut atau pairing dilepas (H9). Tes: `SyncPathTest.tailscaleOffWithoutRemoteConfig` (T092) dan `SyncPathTest.tailscaleGateUsesPhoneData` (T123).
- **FR-017**: Pagari MUST NOT mengirim lokasi GPS atau data lokasi anak ke Tailscale, termasuk lewat Hostinfo, nama node, dan log. Kolom `Hostinfo.Location` tidak pernah diisi oleh klien (bukti: research.md, tailscale v1.106.6). Perkiraan lokasi dari alamat IP dilakukan layanan Tailscale dan tidak bisa dicegah dari sisi Pagari; ini dinyatakan jujur di Assumptions (tes: `tailscale_hostinfo_has_no_location`).

### Key Entities *(include if feature involves data)*

- **Jalur koneksi**: cara sambung yang dipilih untuk satu perangkat, bisa lokal atau Tailscale, dengan alasan dan waktu pemilihan.
- **Konfigurasi jalur jarak jauh**: alamat dan kunci Tailscale yang dikirim orang tua, disimpan terpisah dari identitas perangkat.
- **Identitas dasbor**: sidik sertifikat yang dipakai untuk mengenali dasbor. ID dasbor hanya label dari QR, bukan bukti identitas.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Sinkron dua perangkat di jaringan lokal yang sama berhasil pada 10 dari 10 percobaan uji loopback, tanpa Tailscale aktif.
- **SC-002**: Saat jalur lokal diblokir dan Tailscale aktif, sinkron pertama yang memakai Tailscale berhasil setelah empat percobaan lokal gagal (satu percobaan awal dan tiga coba ulang dengan jeda 2, 5, 10 detik, batas waktu 3 detik per percobaan). Diukur pada 10 dari 10 percobaan uji loopback. Bukti fisik di perangkat Android fisik menunggu T073 dan Phase 10 (risiko, lihat plan).
- **SC-003**: Setiap pergantian jalur memiliki tepat satu baris log yang memuat Correlation ID dan alasan, tanpa data sensitif.
- **SC-004**: Pairing ulang tanpa konfigurasi jalur jarak jauh tidak menghapus konfigurasi lama dalam 100% percobaan uji.
- **SC-005**: Pairing Wi-Fi ke perangkat Android fisik berhasil dan tercatat, dengan 10 dari 10 percobaan pemindaian berhasil.

### Rujukan persetujuan untuk jawaban di atas

- **Penempatan keputusan jalur di Rust dan FFI:** **disetujui ulang**. Persetujuan asal: "Ya setuju" pada 2026-12-29 18:04 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKEYV9TQbCoKkeCGWh7EV3YS) dan "Ya saya setuju. Itu yang dibutuhkan" pada 2026-12-29 17:00 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKRg9Zjsnrq9HuB5Xpouz7cm). Kedua pesan ditandai approves_nothing setelah perangkat dihapus. Pembaruan: pilihan 'Ya, keempatnya masih berlaku' pada kartu cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2027-01-01 07:28 UTC, catatan pilihan di cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW).
- **Jalur Tailscale nonaktif secara bawaan, dan pengecualian Prinsip II dan IV:** persetujuan asal lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6pqbMojWvSPZvv4fcUh1Ce (2026-12-31) **disetujui ulang** (persetujuan asal dicabut karena perangkat dihapus). Pembaruan yang terbaca: "Ya" atas rekomendasi A pada cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco (2027-01-01 23:42 UTC). Prinsip II dirujuk ke cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco, dengan penyimpangan yang disetujui: Tailscale dipakai walau LAN berada di Wi-Fi yang sama, sehingga syarat "jaringan berbeda" di teks Prinsip II tidak dipenuhi. Prinsip IV dan pengecualian Wi-Fi tertulis di konstitusi 2.2.0 (origin/main), disetujui lewat cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18 ("Ya opsi A", 2027-01-02 00:18 UTC). "Mati secara bawaan" tertulis di Prinsip II konstitusi 2.2.0.
- **Orang tua mengonfirmasi penghapusan jalur remote di dasbor:** keputusan koordinator, bukan persetujuan Rezza. Anak tidak boleh menjadi pihak yang mengonfirmasi.
- Jawaban teknis lain di sesi ini (batas waktu, jeda, alasan `no_tailscale` dan `key_rejected`, socket LAN, Correlation ID sementara) adalah keputusan koordinator atau agen, bukan persetujuan Rezza.

## Assumptions

Jawaban untuk dua puluh ambiguitas (AMB-01 sampai AMB-20) hasil analisa (ditulis di spec, bukan hanya di laporan):
- AMB-01 (arti "netral" untuk nama node): nama berbentuk `pagari-` diikuti id acak. Tidak memuat model perangkat, nama anak, atau id perangkat. Keputusan koordinator.
- AMB-02 (format sidik): SHA-256 dari sertifikat DER, hex huruf kecil, dibandingkan utuh. Bukan PIN.
- AMB-03 (tempat auth key dan host di Android): memakai penyimpanan yang sudah dipakai `remoteKey`. Tidak pernah dicatat.
- AMB-04 (`previous_chosen_at_ms`): dihapus bersama R7 (2027-01-02, H6).
- AMB-05 (R7 pada keputusan awal dan fallback): dihapus bersama R7 (2027-01-02, H6).
- AMB-06 (`attempts_done` saat peristiwa jaringan, I-01): peristiwa jaringan menandai jalur lama usang dan memicu satu sinkron dengan jeda 1000 ms. Jeda ini (debounce) ada di Android, karena Rust tidak punya timer (H2). Bila sinkron sedang berjalan, sinkron itu dihentikan (`network_changed`) dan sinkron baru dimulai setelah jeda. Keputusan koordinator; jeda 1000 ms keputusan agen.
- AMB-07 (kapan `key_rejected` dihapus): saat shim melaporkan `up`, atau sinkron berikutnya sukses dengan tailnet `up`. Sinkron LAN sukses saja tidak menghapusnya.
- AMB-08 (sumber waktu di Android): `SystemClock.elapsedRealtime()` (monotonik), hanya untuk jeda debounce 1000 ms (T110). `now_ms` dihapus bersama R7. Rust tidak punya jam sendiri.
- AMB-09 (sinkron berikutnya setelah `sync_interrupted`): mulai dari LAN lagi (R1), lalu Tailscale bila LAN gagal. Keputusan koordinator.
- AMB-10 (auth key setelah pendaftaran): dihapus dari penyimpanan setelah pendaftaran tailnet berhasil, karena Prinsip IV mengizinkannya hanya saat pendaftaran. Keputusan agen, mudah dibalik.
- AMB-11 (peristiwa jaringan tanpa sinkron berjalan): peristiwa itu memulai satu sinkron setelah jeda 1000 ms, sesuai AMB-06. Tidak ada baris `jalur.pindah_jaringan` dengan result `deferred` untuk peristiwa jaringan; R7 dihapus, sehingga tidak ada `deferred`. Keputusan koordinator.
- AMB-12 (lokasi tombol FR-007): dialog pairing ulang yang sudah ada. Ringkasan yang menyebut daftar status sudah diperbaiki. Keputusan koordinator.
- AMB-13 (`reason` dan `path_reason` saat LAN sukses dengan `key_rejected`): `reason` tetap `lan_selected`, dan `path_reason` yang membawa `key_rejected`. Keputusan agen.
- AMB-14 (batas 3000 ms): berlaku untuk setiap percobaan TCP LAN, termasuk sambungan TLS ke kandidat penemuan. Penemuan mDNS sendiri tidak punya batas waktu. Keputusan agen.
- AMB-15 (batas waktu penemuan mDNS, A4): penemuan dibatasi 3000 ms. Bila gagal, dianggap penemuan gagal dan jalur lanjut ke Tailscale. Waktu ini di luar total 29 detik sinkron. Keputusan agen.
- AMB-16 (aktivasi Tailscale, A6): aktif saat pairing dengan konfigurasi remote, dan mati tanpa konfigurasi itu. Sakelar ada di spec terpisah. Keputusan agen.
- AMB-17 (kapan `key_rejected` dilaporkan, A8): shim melaporkan saat start atau saat sinkron. Penolakan setelah pendaftaran sukses hanya dilaporkan bila shim mengembalikan status itu. Keputusan agen.
- AMB-18 (auth key yang ditolak, A9): tidak disimpan. Auth key yang diterima dihapus setelah pendaftaran (AMB-10). Keputusan agen.
- AMB-19 (pemicu sinkron, A10): sinkron yang sudah dijadwalkan aplikasi, bukan timer baru. Modul jalur tidak punya timer (T036, T043). Keputusan agen.
- AMB-20 (`onCapabilitiesChanged`, A25): dipakai bila jenis transport berubah, misalnya Wi-Fi ke seluler. Keputusan agen.
- Ketergantungan, bukan ambiguitas (perilaku sudah jelas, tugas terkait ditandai menunggu): diagnosis TCP fisik di perangkat Android (T073, SC-002, SC-005); Correlation ID dari spec 045 dan PR 170 (T007, T066, T067); tampilan dasbor untuk jalur, di spec terpisah (tidak ada UI baru di spec ini).

Bukti penemuan dan pin (kode saat ini): sambungan dipasang pin di `TlsPinning.kt` (`Pinning.checkServerTrusted`), yang gagal saat handshake bila sidik tidak cocok. Permintaan HTTP dan token ditulis setelah handshake. Sinkron memakai `cert_pin` dari `MainActivity.kt` (simpan setelah pairing).

- Kode alasan jalur dan teks tetapnya didefinisikan di `contracts/path-events.md` bagian 5 dan 5a. Keadaan `tailnet_state` ada di bagian 1.
- Istilah: "jalur remote" dan "Tailscale" merujuk ke jalur yang sama. `remote.json` dan `remote_host` adalah nama teknis yang tetap.
- Model perangkat: Prinsip IV mengizinkan model atau arsitektur perangkat sebagai informasi klien. Berdasarkan kode tsnet v1.106.6, `Hostinfo.DeviceModel` di build Android kosong, karena pengisinya hanya ada di build Linux non-Android dan Pagari tidak memanggil `SetDeviceModel`. Klaim ini baru terbukti setelah T097 lulus; sampai itu, statusnya "berdasarkan kode".
- Lokasi: Pagari tidak mengisi lokasi GPS atau data lokasi anak, dan tidak mengisi `Hostinfo.Location` (FR-017). Layanan Tailscale bisa memperkirakan lokasi dari alamat IP publik; itu di luar kendali Pagari dan dinyatakan di Prinsip IV.
- Metadata yang diterima layanan koordinasi Tailscale, menurut dokumentasi resmi: kunci publik node dan mesin, alamat IP, versi klien, sistem operasi, model perangkat, perkiraan lokasi dari alamat IP (bukan GPS), dan log koneksi antarperangkat (pasangan node dan alamat IP publik). Log klien tidak diunggah ke log.tailscale.com (FR-015).

- Jalur Tailscale nonaktif secara bawaan dan hanya aktif setelah HP anak masuk tailnet dengan kunci sekali pakai saat pairing. Yang dikirim ke layanan koordinasi Tailscale (pihak ketiga) adalah kunci sekali pakai dan metadata node. Catatan terenkripsi tidak dikirim ke sana. Ketergantungan ini disetujui Rezza (2026-12-31 03:31 UTC), tetapi persetujuan itu **disetujui ulang** (persetujuan asal dicabut karena perangkat dihapus). Pembaruan ada di bagian rujukan di atas dan di plan, Complexity Tracking. Tailscale tertanam di HP anak; dasbor desktop tetap memakai Tailscale terpisah (cmsg_016kTmogb9rJ9QiMZT9oyoNKUsEJvKpFXt7kEg3sjNU2qt, 2027-01-02 00:43 UTC), di luar lingkup jalur HP spec ini.

- Urutan jalur LAN lalu Tailscale dipilih karena jalur lokal paling cepat dan tidak melibatkan pihak ketiga.
- Angka coba ulang 3 kali dengan jeda 2, 5, dan 10 detik dikunci sebagai nilai tetap di contracts bagian 1, tidak dikonfigurasi dari luar. Keputusan agen.
- Alamat IP tidak dipakai sebagai identitas. Pemilihan memakai sidik (pin TLS).
- Izin lokasi di Android tidak diminta untuk membaca jaringan Wi-Fi. Pesan koneksi tertahan memakai teks umum.
- Kunci sekali pakai dikonsumsi saat HP anak mendaftar ke tailnet saat pairing. Penolakan kunci (kedaluwarsa, sudah dipakai, atau dicabut) bisa terjadi saat pendaftaran itu atau saat sinkron berikutnya, dan dilaporkan sebagai `key_rejected` (FR-013). Aplikasi tidak menebak masa berlakunya.
- UI tampilan jalur, sakelar, dan layar baru ada di spec terpisah dan tidak masuk spec ini.
- Konfirmasi penghapusan jalur jarak jauh (FR-007) memakai dialog pairing ulang di dasbor (dibuat dalam tugas T119, karena belum ada di `main.ts`). Tidak ada layar baru. Judul dan isi dialog ada di contracts bagian 5a, memakai istilah "Pasangkan" dari glosarium. Tombol batal membiarkan konfigurasi utuh. Keputusan koordinator yang ditetapkan sebagai keputusan final tanpa menunggu maintainer; bisa diubah.
- Diagnosis TCP antar-perangkat di perangkat Android fisik belum selesai. Pengujian fisik SC-005 bergantung pada hasil diagnosis itu.
- Correlation ID dan larangan data di log mengikuti spec 045.
- Spec fondasi Correlation ID untuk seluruh repo menyusul setelah spec ini.
- Pemilik socket LAN adalah Android (`HttpURLConnection` di `SyncClient.kt`). Batas 3000 ms diterapkan Android dari `connect_timeout_ms`. Keputusan agen dari kode yang ada.
- Teks tetap ada di contracts bagian 5a. Tombol konfirmasi FR-007 ada di dialog pairing ulang (tugas T119). Keputusan koordinator.
- Peristiwa jaringan (FR-003) adalah callback `NetworkCallback` `onAvailable`, `onLost`, dan `onCapabilitiesChanged` bila transport berubah. Keputusan agen.
- Diagnosis TCP antar-perangkat di perangkat Android fisik dikerjakan Rezza (T073). Hasilnya dicatat di `local/research`.
