# Quickstart: Validasi Pairing QR, Aturan per Perangkat, dan Autentikasi Multi-Orang Tua

**Feature**: `016-pairing-qr-multiparent` | **Date**: 2026-12-21

Panduan validasi. Bukan panduan implementasi. Detail kontrak ada di [contracts/](contracts/) dan [data-model.md](data-model.md).

## Prasyarat

- Rust toolchain stabil. `cargo`, `cargo clippy`, `cargo fmt`.
- Node.js dan npm untuk dashboard.
- JDK 17 dan Android SDK 35 untuk agen Android.
- Dua perangkat Android anak, atau emulator, untuk uji aturan per perangkat.
- Satu jaringan LAN yang sama.
- Perangkat uji: Android 8, 12, 14, dan 15; macOS 13; Windows 11; Ubuntu 22.04.
- Dashboard dengan kamera tidak diperlukan. Kamera ada di perangkat anak.

## Gerbang Otomatis

```bash
# Inti Rust
cargo fmt   --manifest-path code/opg-core/Cargo.toml --all -- --check
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo test  --manifest-path code/opg-core/Cargo.toml

# Transport
cargo test  --manifest-path code/opg-net/Cargo.toml

# Dashboard
cd code/desktop-dashboard && npm test
cd code/desktop-dashboard/src-tauri && cargo clippy --all-targets -- -D warnings && cargo test

# Android
cd code/android-agent && ./gradlew testDebugUnitTest
```

Hasil yang diharapkan: semua lulus. Tidak ada peringatan clippy.

## Skenario 1: Pairing QR Berhasil

1. Jalankan dashboard.
2. Buka layar pairing. QR tampil. Bagian remote belum terlihat.
3. Di perangkat anak, buka pairing dan pilih "Pindai QR".
4. Izinkan kamera. Pindai QR.
5. Anak menampilkan identitas orang tua dan formulir nama perangkat. Kosongkan nama.

Hasil: tombol "Hubungkan" nonaktif. Isi nama, lalu tombol aktif.

6. Setujui.
7. Tunggu status "terpasang".

Hasil: anak muncul di daftar dashboard dalam 3 detik. Bagian remote muncul. Waktu dari pindai ke terpasang di bawah 30 detik.

## Skenario 2: Tiket Kedaluwarsa dan Terpakai

1. Tampilkan QR. Periksa hitung mundur berjalan.
2. Tunggu lebih dari 10 menit.

Hasil: QR ditandai kedaluwarsa. Tombol "Kode baru" muncul. Kode tidak berubah sendiri.

3. Pindai QR lama dengan perangkat lain.

Hasil: pesan "Kode sudah kedaluwarsa". Tidak ada perangkat tersimpan.

4. Tekan "Kode baru". Pasangkan satu perangkat.
5. Pindai QR yang sama dengan perangkat lain.

Hasil: pesan "Kode sudah dipakai".

## Skenario 3: Kamera Ditolak

1. Cabut izin kamera untuk aplikasi anak.
2. Buka layar pairing.

Hasil: input alamat dan kode manual muncul. Pairing manual berhasil.

## Skenario 4: Aturan per Perangkat

1. Pasangkan dua perangkat anak: A dan B.
2. Pilih A. Blokir satu aplikasi. Set batas waktu 60 menit.
3. Pilih B. Periksa kebijakan.

Hasil: aplikasi terblokir dan batas 60 menit hanya di A. B tetap memakai profil awalnya.

4. Lepas pasangan A.

Hasil: profil dan audit A terhapus. B tidak berubah.

## Skenario 5: Peran Orang Tua

Prasyarat: satu anak, satu dashboard pemilik.

1. Di dashboard pemilik, pilih anak dan peran "penonton". QR undangan tampil.
2. Di dashboard kedua, tempel URI undangan. Atau isi host, port, dan kode manual.
3. Tunggu grant diterima lewat kanal. Hubungkan ke anak. Anak meminta bukti kunci.
4. Di dashboard kedua, coba blokir aplikasi.

Hasil: ditolak dengan pesan peran tidak berhak. Penonton tetap dapat melihat.

5. Pemilik mengubah peran menjadi admin.
6. Ulangi perubahan blokir.

Hasil: berhasil.

7. Pemilik mencabut perangkat kedua.
8. Perangkat kedua mencoba mengirim perintah.

Hasil: ditolak dan akses diputus.

## Skenario 6: Autentikasi Ulang

1. Buka dashboard. Masukkan passphrase.
2. Coba lepas pasangan perangkat anak.

Hasil: dialog passphrase muncul lagi. Aksi batal jika dialog dibatalkan.

3. Masukkan passphrase salah berulang kali.

Hasil: kunci sementara. Waktu tunggu naik setiap kali.

## Skenario 7: Konflik Versi Kebijakan

1. Buka dua dashboard orang tua untuk anak yang sama.
2. Putus jaringan anak.
3. Di dashboard 1, ubah daftar blokir.
4. Di dashboard 2, ubah daftar blokir tanpa memuat ulang.
5. Sambungkan jaringan anak.

Hasil: satu perubahan diterima. Perubahan kedua menerima `conflict` dengan versi terbaru. Dashboard kedua menampilkan pemberitahuan dan dapat memuat ulang lalu mengirim ulang.

## Skenario 8: Pemulihan Pemilik

1. Siapkan satu pemilik, satu perangkat orang tua berperan penonton, dan kode pemulihan.
2. Di perangkat penonton, buka pemulihan. Masukkan kode.
3. Masukkan passphrase perangkat itu.

Hasil: perangkat itu menjadi pemilik. Perangkat pemilik lama dicabut. Audit mencatat `owner_recover`.

4. Pakai kode yang sama lagi.

Hasil: ditolak, "Kode pemulihan sudah dipakai".

## Skenario 9: Migrasi Data Lama

1. Siapkan direktori data dengan state lama: daftar blokir global dan satu perangkat.
2. Jalankan dashboard versi baru.

Hasil: aturan lama muncul sebagai profil perangkat pertama. Perangkat lain, jika ada, mendapat profil awal. `schema_version` menjadi 2. Cadangan `migration_backup_v1` ada.

3. Ulangi dengan proses dihentikan di tengah migrasi.

Hasil: state lama utuh. Migrasi dapat dijalankan ulang.

## Skenario 10: Tanpa Cloud

1. Jalankan pairing dan satu perubahan kebijakan dengan pemantau koneksi jaringan.
2. Catat semua koneksi keluar.

Hasil: hanya koneksi ke dashboard atau anak di LAN. Tidak ada koneksi ke penyedia identitas cloud.

## Di Luar v1

- Biometrik. Di luar cakupan. Passphrase tetap wajib.
- mTLS. Token perangkat dan pin sertifikat tetap dipakai.
- Akun Google, verifikasi email, login pihak ketiga.
