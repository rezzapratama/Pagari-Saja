# Quickstart: Tautan Privasi

## 1. Uji otomatis

```bash
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug

cd code/desktop-dashboard && npm test && npm run build
```

## 2. Tautan

1. Buka README. Tautan "Kebijakan privasi" harus menuju `docs/PRIVACY.md`.
2. Buka dashboard. Tautan privasi harus ada dan membuka browser.
3. Buka layar Tentang di Android. Baris "Kebijakan privasi" harus ada.

## 3. Offline

1. Matikan jaringan ponsel.
2. Buka layar Tentang, lalu baris kebijakan privasi.
3. Dialog harus menampilkan teks kebijakan lengkap.
4. Tombol browser boleh gagal dengan pesan yang jelas.

## 4. Kesesuaian salinan

1. Bandingkan versi dan tanggal di `docs/PRIVACY.md` dengan `res/raw/privacy.txt`.
2. Keduanya harus sama, dan keduanya memuat bagian Indonesia dan Inggris.

## 5. Isi

1. Periksa tidak ada klaim yang bertentangan dengan `docs/architecture.md` dan `docs/decisions.md`.
2. Periksa ada kontak dan tautan `SECURITY.md`.
