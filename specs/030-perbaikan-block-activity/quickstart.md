# Quickstart: Perbaikan Layar Blokir Fokus yang Tertinggal

## Prasyarat

- Dashboard dan ponsel Android sudah dipasangkan.
- Ponsel memakai agen Android versi yang memuat perbaikan ini.
- Izin aksesibilitas aktif. Uji perangkat memakai vivo V2440 Android 16/API 36 bila tersedia. Bila tidak tersedia, pakai emulator API 36 dan catat perangkat aktual.
- Dashboard dapat memulai dan menghentikan sesi fokus.

## 1. Uji otomatis

```bash
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew connectedDebugAndroidTest
```

Bila perangkat atau emulator tidak tersedia, catat `connectedDebugAndroidTest` sebagai belum dijalankan.

Hasil yang diharapkan: semua uji lulus. Uji baru mencakup:

- Helper status fokus di JVM.
- Layar fokus aktif tetap tampil, sedangkan layar fokus kedaluwarsa menutup.
- Back menutup layar dan tidak membuka `MainActivity`.
- Seluruh uji `BlockActivityAccessibilityTest` tetap lulus.

## 2. Sesi selesai saat layar blokir tampil

1. Mulai sesi fokus 10 menit untuk `com.google.android.youtube`.
2. Buka YouTube sampai layar blokir tampil.
3. Tunggu sampai sesi selesai.
4. Periksa layar blokir menutup sendiri dalam 2 detik.
5. Buka aplikasi Pagari Saja dari launcher. Layar utama tampil tanpa layar blokir lama.
6. Buka YouTube dari launcher. YouTube terbuka normal tanpa layar blokir lama.
7. Ulangi langkah 1-6 sebanyak 10 kali untuk SC-001. Semua percobaan harus lulus.

## 3. Sesi selesai saat layar blokir di latar belakang

1. Mulai sesi fokus 10 menit untuk YouTube.
2. Buka YouTube sampai layar blokir tampil, lalu tekan Home.
3. Tunggu sesi selesai.
4. Buka aplikasi Pagari Saja dan YouTube dari launcher.
5. Tidak ada layar blokir lama yang muncul.

### 3a. Sesi selesai saat layar terkunci

1. Mulai sesi fokus 10 menit untuk YouTube.
2. Buka YouTube sampai layar blokir tampil.
3. Kunci layar perangkat.
4. Tunggu sesi selesai, lalu buka kunci.
5. Periksa layar blokir lama tidak muncul dan layar utama perangkat tampil.
6. Buka aplikasi Pagari Saja dan YouTube dari launcher. Keduanya tampil normal.

## 4. Penghentian lebih awal

1. Mulai sesi fokus 10 menit untuk YouTube.
2. Buka YouTube sampai layar blokir tampil.
3. Tekan Hentikan di dashboard.
4. Periksa layar blokir menutup dalam satu tick sinkronisasi (paling lambat 30 detik).
5. Buka YouTube. Aplikasi harus dapat dibuka normal.

## 5. Tombol Back

1. Mulai sesi fokus untuk YouTube.
2. Buka YouTube sampai layar blokir tampil.
3. Tekan Back.
4. Periksa perangkat menuju layar utama perangkat.
5. Periksa YouTube dan layar utama aplikasi Pagari Saja tidak terbuka.
6. Buka YouTube lagi. Layar blokir harus tampil lagi.

## 6. Task dan pemulihan

```bash
adb shell dumpsys activity activities | grep -E "BlockActivity|MainActivity|opg"
```

Periksa `BlockActivity` tidak menjadi aktivitas teratas task `MainActivity`. Setelah sesi selesai, buka aplikasi Pagari Saja dari launcher dan pastikan tidak perlu menekan Back. Bila proses aplikasi dimulai ulang setelah sesi selesai, layar blokir lama juga tidak muncul.

## 7. Regresi

1. Buka Pengaturan, panggilan darurat, dan aplikasi selalu-diizinkan selama sesi fokus. Semuanya tetap dapat diakses.
2. Jalankan `BlockActivityAccessibilityTest`.
3. Periksa blokir batas waktu harian, downtime, dan blokir paket tetap bekerja seperti sebelumnya.
