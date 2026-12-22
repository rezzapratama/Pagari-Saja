# Quickstart: Focus Mode dan Pengingat 5 Menit

## Prasyarat

- Dashboard dan ponsel Android sudah dipasangkan.
- Ponsel anak memakai agen versi yang memuat fitur ini.
- Untuk uji blokir penuh, ponsel dalam Device Owner atau aksesibilitas aktif.

## 1. Uji otomatis (tanpa perangkat)

```bash
# Inti Rust
cargo test --manifest-path code/opg-core/Cargo.toml
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings

# Dashboard Rust
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings

# Android
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug

# UI
cd code/desktop-dashboard && npm test
```

Hasil yang diharapkan: semua lulus.

## 2. Mulai sesi

1. Buka dashboard, pilih ponsel anak, buka bagian Focus Mode.
2. Pilih 10 menit dan satu aplikasi, lalu tekan Mulai.
3. Buka aplikasi itu di ponsel. Aplikasi harus tertahan dan layar menyebut sisa waktu.
4. Periksa dashboard menampilkan status berjalan dan sisa waktu.

## 3. Pengingat

1. Mulai sesi 10 menit.
2. Tunggu sampai sisa waktu 5 menit.
3. Periksa satu notifikasi pengingat muncul.
4. Tunggu satu menit. Pengingat tidak boleh muncul lagi.

## 4. Penghentian

1. Tekan Hentikan di dashboard.
2. Aplikasi harus dapat dibuka kembali dalam satu tick.

## 5. Ketahanan

1. Mulai sesi, matikan jaringan. Blokir harus tetap berlaku.
2. Restart ponsel. Sesi dan sisa waktu harus pulih.
3. Majukan jam ponsel 1 jam. Sesi tidak boleh bertambah panjang.
4. Coba hentikan dari ponsel anak. Tidak boleh berhasil.

## 6. Keselamatan

1. Selama sesi, buka Pengaturan dan panggilan darurat. Keduanya harus tetap dapat dibuka.
2. Kirim SOS uji. Pesan harus tetap keluar.

## 7. Bahasa dan tampilan

1. Ganti bahasa ponsel ke Inggris. Teks sisa waktu dan pengingat harus ikut berubah.
2. Putar layar. Sisa waktu tetap terbaca dan tidak terpotong.
