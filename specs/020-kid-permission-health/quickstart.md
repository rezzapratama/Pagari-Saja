# Quickstart: Kesehatan Izin Anak

Panduan ini membuktikan fitur berjalan dari ujung ke ujung. Detail bentuk data ada di [data-model.md](data-model.md) dan [contracts/permission-health.md](contracts/permission-health.md).

## Prasyarat

- Rust toolchain dan Android SDK.
- Emulator atau perangkat Android dengan adb, minSdk 26.
- Node 20 atau lebih untuk dashboard.
- Aplikasi anak dan dashboard sudah dipasangkan di jaringan lokal.

## 1. Gerbang inti Rust

```bash
cargo fmt --all -- --check
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo test --manifest-path code/opg-core/Cargo.toml permission
```

Hasil yang diharapkan:

- Pemetaan `active`, `inactive`, `unsupported` lulus.
- `overall` menghasilkan `complete`, `partial`, `none` sesuai aturan.
- Dua pencabutan dalam 60 detik menghasilkan satu `PermissionAlert`.
- Payload contoh di kontrak lolos validasi, dan payload di atas 64 KB ditolak.

## 2. Gerbang Android

```bash
cd code/android-agent
./gradlew testDebugUnitTest assembleDebug
```

Uji JVM memakai pembaca izin palsu. Uji memeriksa katalog, tingkat inti atau opsional, dan teks dampak.

Uji perangkat:

```bash
./gradlew connectedDebugAndroidTest
```

Hasil yang diharapkan:

- Checklist tampil saat pertama dibuka.
- Bagian Izin di layar utama membuka daftar yang sama.
- Menekan tombol perbaikan membuka layar sistem yang tepat.
- Kembali dari pengaturan memperbarui status tanpa membuka ulang aplikasi.
- Tombol selesai hanya aktif saat empat izin inti aktif atau tidak didukung.
- Lewati menampilkan banner mode terbatas. Kemampuan lain tetap berjalan.

## 3. Dashboard

```bash
cd code/desktop-dashboard
npm test
cd src-tauri && cargo test
```

Hasil yang diharapkan:

- Ringkasan lengkap, sebagian, dan tidak ada tampil benar.
- Baris bermasalah tampil lebih dulu.
- Status lama diberi label waktu.
- Kemampuan `unsupported` tidak dianggap gagal.

## 4. Validasi manual

1. Pasang aplikasi anak di emulator bersih. Buka aplikasi.
2. Pastikan semua baris tampil dengan alasan dan dampak.
3. Berikan satu izin. Kembali. Pastikan hanya baris itu berubah.
4. Tekan lewati. Pastikan filter web dan kemampuan lain yang berizin tetap berjalan.
5. Cabut izin aksesibilitas. Pastikan status dashboard berubah dalam kurang dari 10 detik. Peringatan boleh datang menyusul, maksimal satu per 60 detik.
6. Buka dashboard. Pastikan status berubah menjadi sebagian dan aksesibilitas ada di atas.
7. Berikan lagi semua izin inti. Pastikan status kembali lengkap dalam kurang dari 10 detik.
8. Minta satu pengguna awam menjelaskan fungsi setiap baris. Catat istilah yang membingungkan.

## 5. Batas yang diperiksa

- Tidak ada penyembunyian indikator sistem.
- Payload tidak memuat isi pesan, URL, atau nama aplikasi.
- Tidak ada panggilan ke layanan cloud.
- Aplikasi tetap berjalan tanpa jaringan.

## 6. Bukti rilis

Simpan:

- Keluaran perintah uji.
- Tangkapan layar checklist dan dashboard.
- Payload contoh yang sudah divalidasi.
