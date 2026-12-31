# Feature Specification: Data Anak Tersimpan di HP Anak, Dibaca di HP Orang Tua

**Feature Branch**: `claude/spec-047-data-anak-model-c`
**Created**: 2026-12-29
**Status**: Draf. Clarify belum selesai: dua pertanyaan menunggu keputusan Rezza (lihat Clarifications). Plan menunggu keputusan itu.
**Nomor**: 046 sudah dicadangkan untuk spec kegagalan kamera, jadi spec ini memakai 047.
**Input**: Keputusan Rezza (2026-12-29): model C. HP anak menyimpan data. Aplikasi orang tua menyimpan salinan data yang sudah diambil. Data tidak bisa dibuka di HP anak, hanya di perangkat orang tua. Fokus Android dulu. Desktop opsional untuk orang tua.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Satu aplikasi, pilih peran (Priority: P1)

Pengguna membuka aplikasi Android pertama kali dan memilih **Orang tua** atau **Anak**. Pilihan ini wajib, tanpa peran default. Satu aplikasi dipakai untuk kedua peran.

**Acceptance Scenarios**:
1. **Given** aplikasi baru dipasang, **When** dibuka, **Then** pengguna wajib memilih peran sebelum layar lain muncul.
2. **Given** perangkat sudah berperan **Anak**, **When** mencoba mengubah peran sendiri, **Then** perubahan ditolak.

### User Story 2 - HP anak menyimpan data terenkripsi untuk orang tua (Priority: P1)

HP anak mencatat data yang diawasi dan mengenkripsinya dengan kunci publik perangkat orang tua. HP anak tidak pernah memegang kunci pembukanya.

**Acceptance Scenarios**:
1. **Given** HP anak menyimpan catatan, **When** isi penyimpanannya diperiksa, **Then** tidak ada teks catatan yang terbaca.
2. **Given** HP orang tua mengambil data, **When** dekripsi, **Then** catatan terbaca hanya di HP orang tua.

### User Story 3 - Orang tua mengambil data saat membuka aplikasi (Priority: P2)

Saat aplikasi orang tua dibuka dan HP anak terjangkau (LAN lalu Tailscale), aplikasi mengambil data baru dan menyimpan salinannya sendiri.

**Acceptance Scenarios**:
1. **Given** HP anak terjangkau, **When** orang tua membuka aplikasi, **Then** data baru diambil dan disimpan sebagai salinan.
2. **Given** pengambilan terputus di tengah, **When** koneksi kembali, **Then** data tidak rusak dan tidak ada catatan ganda.

### User Story 4 - Perintah orang tua sampai ke HP anak (Priority: P2)

Perintah seperti blokir atau ubah izin dikirim dari aplikasi orang tua. Bila HP anak tidak terjangkau, perintah antre di HP orang tua dan terkirim saat tersambung.

**Acceptance Scenarios**:
1. **Given** HP anak terjangkau, **When** orang tua mengirim blokir, **Then** HP anak menerapkannya dan mengirim status ulang.
2. **Given** HP anak tidak terjangkau, **When** perintah dikirim, **Then** perintah tampil sebagai menunggu di HP orang tua, bukan berhasil.
3. **Given** perintah menunggu, **When** perintah itu sudah usang (misalnya "blokir" lalu "buka" sebelum tersambung), **Then** HP anak hanya menerima keadaan terakhir yang diinginkan, dan perintah perantara dibuang.
4. **Given** dua orang tua mengirim perintah berlawanan pada waktu hampir bersamaan, **Then** urutan ditentukan oleh nomor versi kebijakan (sejalan dengan spec 016) dan perintah yang kalah ditandai di audit.

### User Story 5 - Penegakan tetap jalan di HP anak (Priority: P1)

Aturan dan batas waktu (penegakan) terbaca di HP anak agar tetap berlaku saat offline. Riwayat dan data pemantauan tetap terenkripsi untuk orang tua.

**Acceptance Scenarios**:
1. **Given** HP anak offline, **When** batas waktu habis, **Then** penegakan tetap berjalan dari aturan terakhir.
2. **Given** riwayat dicatat, **When** isi penyimpanan diperiksa, **Then** riwayat tidak terbaca.

### Edge Cases

- Dua orang tua: masing-masing punya kunci publik sendiri. Catatan dienkripsi untuk setiap perangkat orang tua yang berhak.
- Orang tua ditambahkan belakangan: hanya catatan baru yang dienkripsi untuknya. Catatan lama tidak dibuka ulang.
- HP orang tua hilang: kunci perangkat itu dicabut dan tidak dipakai untuk catatan baru. Catatan lama yang sudah dienkripsi untuknya tetap ada di HP anak.
- **Data lama (kunci dari `pairing_secret`)**: penyimpanan sekarang (`opg-core/src/storage/crypto.rs`) menurunkan kunci dari `pairing_secret` yang juga dipegang HP anak, sehingga HP anak bisa membuka datanya sendiri. Data lama itu dimigrasikan atau dihapus; lihat FR-011.

## Requirements *(mandatory)*

- **FR-001**: Aplikasi Android MUST memakai satu APK untuk peran Orang tua dan Anak. Pilihan peran wajib, tanpa default.
- **FR-002**: HP anak MUST mengenkripsi catatan dengan kunci publik perangkat orang tua. HP anak MUST NOT memegang kunci pembuka catatan orang tua.
- **FR-003**: Isi penyimpanan HP anak, termasuk kunci yang ada di perangkat, MUST NOT cukup untuk membuka catatan orang tua.
- **FR-004**: Aplikasi orang tua MUST menyimpan salinan data yang sudah diambil dan MUST menghapus plaintext sementara setelah disimpan.
- **FR-005**: Status yang gagal disimpan MUST dicoba ulang. Tidak ada status yang hilang diam-diam.
- **FR-006**: Penegakan (aturan, batas waktu) MUST tetap berjalan di HP anak saat offline. Data penegakan dipisah dari riwayat sesuai klarifikasi 1.
- **FR-007**: Perintah orang tua MUST antre di HP orang tua sampai HP anak tersambung. Perintah usang dan berlawanan ditangani sesuai User Story 4.
- **FR-008**: Jalur koneksi (LAN, lalu Tailscale) MUST dipakai bersama spec 036. Tailscale MUST berjalan di dalam aplikasi lewat library tsnet, bukan daemon sistem.
- **FR-009**: Perubahan konfigurasi tailnet (tag, auth key, kebijakan) MUST NOT dilakukan tanpa persetujuan Rezza.
- **FR-010**: Desktop MUST opsional untuk orang tua. Tidak ada fitur yang hanya bisa dijalankan di desktop.
- **FR-011**: Penyimpanan lama yang kuncinya diturunkan dari `pairing_secret` MUST dimigrasikan ke model kunci publik, atau dihapus dengan persetujuan orang tua. Migrasi tercatat di audit.
- **FR-012**: Pergantian peran oleh anak MUST ditolak. Pergantian oleh orang tua MUST tercatat di audit.
- **FR-013**: HP anak MUST masuk tailnet dengan kunci sekali pakai saat pairing. Pasang ulang memerlukan kunci baru. (Keputusan Rezza, kartu 2026-12-31 03:15 UTC.)
- **FR-014**: Kunci data MUST dicadangkan dengan kode pemulihan yang dicatat orang tua. Bila semua HP orang tua dan kode pemulihan hilang, data lama tidak bisa dibuka. (Keputusan Rezza, kartu 2026-12-31 03:15 UTC.)
- **FR-015**: Bila Tailscale menolak kunci sekali pakai dengan alasan `key_rejected`, dasbor MUST menampilkan pesan tetap yang meminta orang tua membuat kunci baru lalu memasangkan ulang. (Keputusan Rezza, kartu 2026-12-31 03:15 UTC.)
- **FR-016**: Jalur Tailscale MUST memakai layanan koordinasi Tailscale. Satu Wi-Fi tetap memakai LAN langsung. Catatan terenkripsi tidak dikirim ke layanan koordinasi. (Keputusan Rezza, kartu 2026-12-31 03:31 UTC.)

## Key Entities

- **Perangkat orang tua**: punya kunci publik dan kunci pembuka. Kunci pembuka tidak pernah keluar dari perangkat itu.
- **Perangkat anak**: punya kunci publik semua orang tua yang berhak, dan catatan terenkripsi.
- **Catatan**: data yang dicatat HP anak, terenkripsi untuk setiap perangkat orang tua yang berhak.
- **Perintah**: pesan dari orang tua, menunggu di antrean HP orang tua sampai diterima anak.

## Success Criteria *(mandatory)*

- **SC-001**: Dari 10 uji pengambilan lengkap, 10 dari 10 catatan terbaca hanya di perangkat orang tua.
- **SC-002**: Isi penyimpanan HP anak, termasuk kuncinya, tidak membuka satu catatan pun dari 10 percobaan.
- **SC-003**: Setelah pemutusan di tengah, 10 dari 10 percobaan pengambilan ulang tidak menghasilkan data rusak atau ganda.
- **SC-004**: Dari 10 perintah yang antre, 10 dari 10 terkirim saat tersambung lagi, dan perintah usang tidak diterapkan.

## Data per Kelompok

Pembagian ini masih usulan untuk klarifikasi 1 dan perlu dikonfirmasi Rezza.

| Kelompok | Isi | Di HP anak | Di HP orang tua |
|---|---|---|---|
| Penegakan | Aturan, batas waktu, daftar blokir, status izin | Terbaca (plaintext atau kunci terbatas) | Salinan |
| Riwayat | Riwayat domain, panggilan, notifikasi, lokasi, SOS | Terenkripsi untuk orang tua, tidak terbaca | Terbaca |
| Kunci | Kunci pembuka orang tua | Tidak ada | Ada, tidak keluar |

## Assumptions

- Enkripsi memakai pustaka yang sudah ada di `opg-core` (`x25519-dalek`, `chacha20poly1305`, `hkdf`). Tidak ada pustaka kripto baru.
- Desain penyimpanan sekarang tidak memenuhi FR-002 dan FR-003. Ini temuan dari `opg-core/src/storage/crypto.rs`, bukan keputusan.
- Uji Tailscale tiruan (prototipe, folder terpisah): kunci sekali pakai valid menghasilkan Running, dan kunci salah ditolak. Uji hanya memakai kontrol dan DERP lokal. Belum ada bukti untuk jaringan nyata atau HP.
- Tailscale di aplikasi memakai pola tsnet (`.agents/skills/tailscale/references/tsnet.md`). Library tsnet hanya untuk Go. Android sudah memakai shim Go lewat `RemoteNode.kt`.
- Repo `tailscale/tailscale-android` (commit `a160125`) dijadikan acuan, tidak di-fork. Kode yang disalin wajib menyertakan lisensi BSD-3-Clause dan asal-usulnya.
- Pengujian di emulator belum membuktikan perilaku di vivo.

## Clarifications

### Session 2026-12-29

- Q: Data penegakan harus berfungsi di HP anak, tetapi FR-002 melarang HP anak membuka data. Bagaimana? → A: Pisahkan data. Aturan dan batas waktu boleh dibaca anak untuk penegakan. Riwayat tetap terenkripsi ke kunci orang tua. (Usulan koordinator, disetujui Rezza pada model C.)
- Q: Bila HP anak tidak terjangkau, perintah disimpan di mana? → A: Antre di HP orang tua sampai tersambung. Perilaku usang dan berlawanan ada di User Story 4. (Usulan koordinator, disetujui Rezza pada model C.)
- Q: Bagaimana HP anak mendapat identitas tailnet dari dalam aplikasi? → A: Kunci sekali pakai saat pairing, satu per perangkat anak (FR-013). Keputusan ini sudah disetujui Rezza pada kartu 2026-12-31 03:15 UTC. Pertanyaan lanjutan di bawah belum diputuskan.
- Q: Pembatalan pairing dan dasbor: apakah jawaban gagal dari dasbor memakai versi protokol baru? → A: Tidak di spec 047. Keputusan "tambah versi protokol" (kartu 2026-12-31 03:32 UTC) berlaku untuk spec 045 dan tidak dimasukkan ke spec ini.
- Q: Pemulihan kunci data bila HP orang tua hilang? → A: Kode pemulihan dicatat orang tua (FR-014). Keputusan Rezza, kartu 2026-12-31 03:15 UTC.
- Q: Peringatan kunci ditolak Tailscale? → A: Dasbor menampilkan pesan tetap dan meminta kunci baru (FR-015). Keputusan Rezza, kartu 2026-12-31 03:15 UTC.
- Q: Layanan koordinasi Tailscale? → A: Pakai layanan Tailscale (FR-016). Keputusan Rezza, kartu 2026-12-31 03:31 UTC.

#### Keputusan Rezza yang masih dibutuhkan (belum dijawab)

Dua hal ini menyangkut akun Tailscale dan kredensial, jadi tidak saya putuskan sendiri:

1. **Siapa yang membuat kunci sekali pakai, tanpa server developer?**
   - A. Dasbor orang tua menyimpan OAuth client Tailscale bertag dan membuat kunci sendiri. Kelebihan: otomatis. Kekurangan: kredensial OAuth tersimpan di HP orang tua.
   - B. Orang tua membuat kunci di konsol Tailscale lalu menempelkannya ke dasbor. Kelebihan: tidak ada kredensial tersimpan di aplikasi. Kekurangan: manual dan rawan salah tempel.
   - C. Orang tua membuat kunci di konsol Tailscale untuk setiap pairing lewat tautan singkat. Kelebihan: kunci sekali pakai dan tidak tersimpan. Kekurangan: lebih banyak langkah.
   - **Rekomendasi: B.** Kredensial tidak tersimpan di aplikasi, dan jalurnya paling sederhana untuk tahap prototipe. Ini mengubah cara kerja dan butuh persetujuan.
2. **Masa berlaku kunci sekali pakai?** Pilihannya: 1 jam, 24 jam, atau sampai dipakai. Rekomendasi: sampai dipakai, dengan batas 1 jam bila tidak dipakai. Ini menentukan kapan pairing harus selesai.

