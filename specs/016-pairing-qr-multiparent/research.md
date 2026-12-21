# Research: Pairing QR, Aturan per Perangkat, dan Autentikasi Multi-Orang Tua

**Feature**: `016-pairing-qr-multiparent` | **Date**: 2026-12-21

Semua NEEDS CLARIFICATION di Technical Context sudah diselesaikan di sini.

## 1. Pemindai QR Android

- **Decision**: CameraX (`androidx.camera:camera-camera2`, `camera-lifecycle`, `camera-view`) + `com.google.zxing:core`.
- **Cakupan**: Kamera hanya di perangkat anak. Dashboard orang tua menerima URI lewat tempel atau input manual.
- **Rationale**: Keduanya gratis dan berjalan offline. Tidak butuh Google Play Services. Tidak butuh server developer. Analyzer kecil membaca `ImageProxy` YUV, membuat `PlanarYUVLuminanceSource`, lalu `BinaryBitmap` + `HybridBinarizer` + `MultiFormatReader`.
- **Alternatives considered**:
  - ML Kit Barcode: akurat, tetapi bergantung pada Play Services dan menambah ukuran APK. Ditolak untuk perangkat tanpa Play Services.
  - `zxing-android-embedded`: cepat dipasang, tetapi membawa Activity dan tema lama yang sulit disesuaikan. Ditolak.
  - Pemindai buatan sendiri dari nol: kerja besar tanpa manfaat. Ditolak.
- **Izin**: `CAMERA` diminta saat layar pairing dibuka. Penolakan membuka input manual.

## 2. Format Payload QR

- **Decision**: URI berversi `pagari://pair/1?host=<host>&port=<port>&code=<6 digit>&purpose=<child|parent>`.
- **Rationale**: IPv6 memuat titik dua, sehingga `host:port` ambigu. URI memberi struktur, versi, dan validasi ketat. Panjang dibatasi 512 byte. `purpose` mencegah QR anak dipakai di alur orang tua dan sebaliknya.
- **Aturan validasi**:
  - Skema `pagari`, otoritas `pair`, versi `1`.
  - `host` tidak kosong. IPv4, IPv6, atau nama host. Persen-decode sekali.
  - `port` bilangan 1 sampai 65535.
  - `code` tepat 6 digit.
  - `purpose` wajib: `child` atau `parent`.
  - Parameter tidak dikenal ditolak. Versi lain ditolak dengan pesan "perbarui aplikasi".
- **Alternatives considered**:
  - Teks dua baris `Alamat: ...\nKode: ...`: tidak ambigu untuk IPv4, ambigu untuk IPv6, dan sulit diberi versi. Ditolak.
  - JSON: mudah di-parse, tetapi lebih panjang dan kurang ramah dibaca manusia. Ditolak.
- **Privasi**: QR hanya memuat alamat LAN lokal, port, kode sekali pakai, dan tujuan. Tidak ada kunci jangka panjang.

## 3. Model Kepercayaan Banyak Perangkat Orang Tua

- **Decision**: Perangkat anak menyimpan daftar `ParentGrant`. Setiap grant memuat kunci publik orang tua, peran, id anak, waktu berlaku, dan tanda tangan pemilik. Pemilik adalah akar kepercayaan per anak.
- **Alur undangan**:
  1. Dashboard pemilik memilih perangkat anak dan peran.
  2. Dashboard pemilik membuat tiket sekali pakai dengan tujuan `parent_invite` dan grant bertanda tangan. Dashboard menampilkan QR berisi alamat dashboard, port, kode, dan `purpose=parent`.
  3. Perangkat orang tua kedua memindai QR, menghubungi dashboard, dan menukar tiket lewat SPAKE2.
  4. Dashboard mengirim amplop berisi grant bertanda tangan, alamat anak, port anak, dan fingerprint anak lewat kanal terenkripsi.
  5. Perangkat orang tua kedua menyimpan grant, lalu menghubungi anak. Anak meminta bukti kepemilikan kunci privat sebelum mengaktifkan grant.
- **Pencabutan**: Pemilik mengirim grant pencabutan bertanda tangan. Anak menolak perintah dari grant yang dicabut pada perintah berikutnya.
- **Pemulihan**: Kode pemulihan ditukar di perangkat orang tua yang sudah terpasang. Perangkat itu menjadi pemilik baru. Kunci pemilik lama dicabut. Berlaku untuk peran apa pun, dengan autentikasi ulang.
- **Rationale**: Peran dan pencabutan dapat ditegakkan tanpa cloud. Anak tidak bergantung pada dashboard pemilik yang mungkin offline.
- **Alternatives considered**:
  - Semua perintah lewat dashboard pemilik: gagal saat pemilik offline, dan tidak ada peran nyata. Ditolak.
  - Satu token bersama untuk semua orang tua: tidak ada peran, tidak ada pencabutan per perangkat. Ditolak.
  - Akun cloud: melanggar Prinsip II dan III. Ditolak.
- **Default peran**: Penonton saat grant baru dibuat. Pemilik dapat memilih admin dalam dialog yang sama. Prinsip hak paling sedikit.

## 4. Versi Kebijakan: Compare-and-Swap dan Idempotensi

- **Decision**: Anak menjadi pemilik nomor versi. Orang tua mengirim `expected_version` dan `request_id`.
- **Protokol**:
  1. Orang tua membaca kebijakan dan versi saat ini.
  2. Orang tua mengirim perubahan dengan `expected_version` dan `request_id` unik.
  3. Anak memeriksa versi. Jika tidak cocok, anak menolak dan mengembalikan versi terbaru.
  4. Jika cocok, anak menerapkan, menaikkan versi satu, dan menyimpan hasil untuk `request_id`.
  5. Kiriman ulang dengan `request_id` sama mengembalikan hasil tersimpan tanpa menaikkan versi lagi.
- **Rationale**: Mencegah perubahan hilang diam-diam dan mencegah kenaikan ganda saat jaringan putus.
- **Cache idempotensi**: 32 `request_id` terakhir per anak. Cukup untuk jendela retry. Entri lebih lama dibuang.
- **Alternatives considered**:
  - Orang tua menetapkan versi tertinggi: dua perubahan offline dapat bertabrakan tanpa pemberitahuan. Ditolak.
  - Last-write-wins: perubahan hilang tanpa jejak. Ditolak.
  - Kunci di server: tidak ada server. Ditolak.

## 5. Migrasi Skema Penyimpanan

- **Decision**: Tambah record `schema_version` dan profil `policy:<child_id>`. Saat versi lama terdeteksi:
  1. Baca state lama (daftar blokir global, batas waktu, jadwal).
  2. Tulis cadangan `migration_backup_v1` secara atomik.
  3. Buat profil untuk setiap perangkat yang dikenal. Perangkat pertama menerima aturan lama. Perangkat lain menerima profil awal.
  4. Tulis `schema_version = 2` terakhir.
- **Rationale**: Penulisan terakhir menandai migrasi selesai. Kegagalan di tengah tidak menandai state baru.
- **Rollback**: Jika migrasi gagal, state lama tidak diubah. Cadangan dipakai untuk pemulihan manual. Kunci lama tetap dibaca selama satu rilis.
- **Uji**: Fixture state lama. Uji migrasi sukses, migrasi terputus, dan rollback.
- **Alternatives considered**:
  - Hapus state lama langsung: kehilangan aturan pengguna. Ditolak.
  - Tanpa versi skema: tidak ada deteksi state lama. Ditolak.

## 6. Biometrik

- **Decision**: Ditunda dari v1. FR-023 adalah MAY.
- **Rationale**: macOS Touch ID, Windows Hello, dan Android BiometricPrompt butuh integrasi berbeda. Tidak ada API platform bebas dependensi di ketiga target. Passphrase tetap menjadi faktor tunggal. Penundaan dicatat, bukan dihilangkan.
- **Alternatives considered**: Implementasi hanya Android: tidak konsisten dan tidak menguji dashboard desktop. Ditolak untuk v1.
- **Kapan ditinjau**: Setelah rilis pertama, jika pengguna meminta.

## 7. Identitas Perangkat dan Kunci Kebijakan

- **Decision**: Kebijakan dikunci pada fingerprint kunci publik perangkat anak (SHA-256), bukan token transport.
- **Rationale**: Token dapat diputar saat pairing ulang. Fingerprint tetap. Aturan tidak hilang karena rotasi token.
- **Alternatives considered**: Token sebagai kunci: aturan yatim saat token dicabut. Ditolak.

## 8. Audit

- **Decision**: Dashboard menyimpan catatan audit per anak. Anak mencatat penolakan perintah dengan alasan. Catatan bertahan sampai perangkat dilepas pasangannya.
- **Isi**: aktor, aksi, id anak, waktu, hasil, alasan singkat. Tidak ada isi notifikasi atau data pribadi.
- **Rationale**: Memenuhi FR-025 dan FR-026 tanpa mengumpulkan data berlebih.

## 9. Skala

- **Decision**: 10 perangkat anak dan 5 perangkat orang tua per keluarga. Struktur daftar sederhana.
- **Rationale**: Keluarga besar tetap terlayani. Tidak perlu pagination atau indeks baru.
- **Kapan ditinjau**: Jika pengukuran lapangan menunjukkan lebih dari 10 anak, tambahkan pagination.

## 10. Kontrak Lama

- **Decision**: Endpoint lama tetap dilayani. Jika tidak ada parameter perangkat, dashboard memakai perangkat aktif. Field baru bersifat aditif.
- **Rationale**: Memenuhi Prinsip X. Aplikasi anak versi lama tetap dapat tersambung.
- **Versi protokol**: Dinaikkan hanya jika bentuk pesan berubah. Penambahan field tidak menaikkan versi.
