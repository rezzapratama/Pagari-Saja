# Quickstart: Dukungan TalkBack

## 1. Build dan uji JVM

```bash
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug
```

## 2. Aktifkan TalkBack di emulator

1. Buka Settings, lalu Accessibility.
2. Pilih TalkBack, lalu aktifkan.
3. Bila TalkBack belum ada, pasang dari Play Store. Jangan menyalin repo.

## 3. Walkthrough lima layar

Untuk setiap layar: Pasangkan, Beranda, Blokir, Laporan, Tentang.

1. Buka layar dengan TalkBack aktif.
2. Geser fokus dari elemen pertama sampai terakhir.
3. Catat: label terbaca, urutan, aksi yang berhasil, dan jebakan fokus.
4. Buka dan tutup satu dialog. Periksa fokus kembali ke pemicu.

Catat hasil di `docs/ACCESSIBILITY.md` dengan format: layar, langkah, hasil (lulus, gagal, terblokir), severity.

## 4. Kriteria lulus

- Setiap elemen interaktif punya label.
- Urutan fokus cocok dengan urutan visual.
- Tidak ada jebakan fokus.
- Dialog mengembalikan fokus.
- Tidak ada salinan TalkBack di APK.

## 5. Batas

TalkBack tidak berjalan di uji JVM. Walkthrough butuh emulator atau perangkat.
