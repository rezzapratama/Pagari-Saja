# Quickstart: Bahasa Baru

## 1. Uji otomatis

```bash
code/scripts/check-strings-parity.sh
cd code/android-agent && JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug
cd code/desktop-dashboard && npm test
```

## 2. Ganti bahasa

1. Buka Tentang di Android, pilih Bahasa, lalu English.
2. Teks harus berubah tanpa teks mentah atau kosong. Catat waktunya: harus kurang dari 5 detik.
3. Tutup dan buka aplikasi. Bahasa Inggris harus tetap aktif.
4. Ulangi untuk Melayu.
5. Putar layar ke lanskap saat memakai Melayu. Teks panjang harus tetap terbaca, tidak terpotong.
6. Cabut pilihan (atau hapus data aplikasi). Bahasa harus kembali ke Indonesia.

## 3. Dashboard

1. Ganti bahasa di dashboard ke English.
2. Bagian Bantuan dan laporan harus berbahasa Inggris.
3. Kunci yang belum diterjemahkan harus tampil dalam Indonesia, bukan kunci mentah.

## 4. Paritas kunci

1. Jalankan `code/scripts/check-strings-parity.sh`. Harus lulus.
2. Hapus satu baris `<string>` dari `values-en/strings.xml` di salinan sementara.
3. Jalankan lagi. Harus gagal dan menyebut kunci itu.
4. Kembalikan salinan.

## 5. Menambah bahasa

Ikuti `docs/i18n.md`: tambah resource Android, daftar bahasa, kamus dashboard, lalu jalankan semua uji.
