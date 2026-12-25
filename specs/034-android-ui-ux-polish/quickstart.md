# Quickstart: Polish UI/UX Android Pagari Saja

**Tanggal**: 2026-12-25 | **Spec**: [spec.md](spec.md)

## Prasyarat

- JDK 17 dari Android Studio:
  `export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'`
- Emulator atau perangkat Android terhubung: `adb devices -l`
- Direktori kerja perintah Gradle: `code/android-agent`

## Gerbang Otomatis

```bash
# Contoh macOS; gunakan JDK 17 sesuai host Anda.
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
cd code/android-agent
./gradlew testDebugUnitTest --console=plain
./gradlew assembleDebug --console=plain
bash ../scripts/check-strings-parity.sh

# Uji instrumentasi terarah setelah implementasi
./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=org.openparentalguard.agent.MainActivityStateTest,org.openparentalguard.agent.ui.ReportActivityTest \
  --console=plain
```

Lint lokal dapat gagal karena galat perkakas host. Jalankan CI dan catat status lokal sebagai PARTIAL atau BLOCKED; jangan mengklaim lint lulus tanpa keluaran.

## Skenario 1: Rotasi dan Fokus

1. Buka `MainActivity`. Isi host, port, kode, nama. Buka koneksi LAN lanjutan.
2. Putar perangkat. Periksa semua isian dan panel LAN tetap terbuka.
3. Buka `ReportActivity`. Isi kolom wajib, buka pratinjau, lepas satu diagnostik.
4. Putar perangkat. Periksa diagnostik tetap tidak tercentang dan pratinjau lama hilang.
5. Aktifkan sesi fokus dan buka aplikasi yang diblokir. Amati teks sisa waktu berubah tiap detik.
6. Biarkan waktu habis. Periksa layar menutup paling lambat dua detik.

## Skenario 2: Bahasa dan Privasi

1. Ganti bahasa ke Indonesia, Inggris, dan Melayu Malaysia.
2. Buka dialog privasi. Periksa judul, isi, gulir, dan tombol mengikuti bahasa.
3. Buka dialog yang memiliki tombol batal. Periksa label batal mengikuti bahasa.
4. Periksa notifikasi pemantauan, pesan blokir situs, dan teks dukungan Device Owner.
5. Buka laporan dan periksa diagnostik layanan serta izin terbaca dalam bahasa pilihan.

## Skenario 3: Aksesibilitas dan Pemulihan

1. Aktifkan TalkBack. Ubah status pairing. Periksa simbol dekoratif tidak dibacakan.
2. Buka pemindai QR. Tolak izin kamera. Periksa pesan diumumkan dan tombol coba lagi serta isi manual tampil.
3. Pada formulir pairing kosong atau tidak valid, tekan Pasangkan. Periksa error field dan status.
4. Buka layar izin pada kunjungan pertama. Periksa satu judul, satu aksi utama, tombol Selesai, tombol Lewati, dan urutan kapabilitas.
5. Buka layar izin pada kunjungan berikutnya. Periksa tombol Selesai tetap ada dan tombol Lewati tidak tampil.

## Skenario 4: Layout dan Motion

1. Uji mode terang dan gelap. Periksa ikon bilah navigasi tetap terlihat.
2. Uji font 1,3 dan lebih besar. Periksa toolbar, baris, laporan, dan sheet tidak terpotong.
3. Buka bottom sheet bahasa. Periksa lebar maksimal 640 dp dan opsi terakhir tidak tertutup.
4. Aktifkan kurangi animasi. Periksa tidak ada animasi masuk atau logo berulang.
5. Periksa transisi masuk dan keluar semua layar sekunder konsisten.

## Kriteria Lulus

- Semua uji JVM dan build debug lulus.
- Uji instrumentasi terarah lulus pada emulator yang tercatat.
- Paritas string tiga locale lulus.
- Tidak ada string "Parental Guard" pada teks pengguna.
- Pencatat mencatat setiap bukti layar sebagai PASS, PARTIAL, atau BLOCKED sesuai perangkat aktual.
