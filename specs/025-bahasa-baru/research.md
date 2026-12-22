# Research: Bahasa Baru

## 1. Kumpulan bahasa

**Decision:** Tetap `id` (bawaan), `en`, dan `ms-MY`. Tidak ada bahasa baru di PR ini.

**Rationale:** Ketiganya sudah ada di Android (`LanguageStore.SUPPORTED`) dan dashboard (`LANGUAGES`). Menambah bahasa tanpa penutur yang meninjau terjemahan menghasilkan kualitas rendah.

**Alternatives considered:** Menambah bahasa uji (mis. `fr`) untuk membuktikan mekanisme. Ditolak karena menambah resource permanen; panduan dan uji paritas cukup.

## 2. Sumber daftar bahasa

**Decision:** Android memakai `LanguageStore.SUPPORTED`; dashboard memakai `LANGUAGES` di `i18n.ts`. Keduanya harus memuat kode yang sama.

**Rationale:** Satu daftar per platform, tanpa konfigurasi baru.

**Alternatives considered:** Satu berkas konfigurasi bersama. Ditolak karena dua platform berbeda bahasa dan tidak berbagi build.

## 3. Fallback

**Decision:** Indonesia selalu menjadi fallback. Android memakai resource default; dashboard memakai kamus `id` lalu kunci asli.

**Rationale:** Perilaku sudah ada dan diuji (`i18n.test.ts`: "kunci hilang jatuh ke Indonesia").

## 4. Paritas kunci Android

**Decision:** Skrip `code/scripts/check-strings-parity.sh` membandingkan `name=` di `values`, `values-en`, dan `values-ms-rMY`, mengabaikan kunci `translatable="false"`, dan dijalankan di `.github/workflows/android.yml`.

**Rationale:** Tiga kunci sudah hilang tanpa terdeteksi (`web_filter_*`). Skrip kecil mencegah pengulangan tanpa plugin Gradle.

**Alternatives considered:** Uji JVM membaca XML resource. Ditolak karena bergantung pada direktori kerja Gradle dan menambah dependensi XML.

## 5. Bahasa kanan-ke-kiri

**Decision:** Ditunda. Tidak ada bahasa RTL yang ditawarkan sampai tata letak diuji.

**Rationale:** Spec mensyaratkannya. Menawarkan bahasa yang rusak lebih buruk daripada tidak menawarkannya.

## 6. Tata letak teks panjang

**Decision:** Gunakan resource string yang ada tanpa mengubah ukuran teks. Verifikasi manual pada bahasa Melayu dan Inggris memakai `assembleDebug`.

**Rationale:** Tidak ada keluhan terpotong saat ini, dan uji tata letak otomatis tidak tersedia.
