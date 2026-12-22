# Research: Tautan Privasi

## 1. Lokasi halaman kebijakan

**Decision:** Halaman kebijakan ada di `docs/PRIVACY.md` di repositori, dan tautan menuju halaman GitHub-nya.

**Rationale:** Proyek belum punya situs resmi. Repo publik sudah menjadi tempat dokumen resmi, dan tautannya stabil.

**Alternatives considered:**
- Situs terpisah: ditolak karena belum ada hosting.
- Hanya di aplikasi: ditolak karena pembaca luar tidak bisa menemukannya.

## 2. Bahasa

**Decision:** Satu berkas dengan bagian Indonesia lalu Inggris. Versi lokal di Android memuat keduanya.

**Rationale:** Tidak ada mekanisme terjemahan dokumen. Dua bagian dalam satu berkas mudah diperiksa dan disalin.

**Alternatives considered:** Berkas per bahasa. Lebih rapi, tetapi menambah dua salinan lokal dan dua tautan.

## 3. Offline di Android

**Decision:** Baris privasi membuka dialog yang menampilkan salinan lokal (`res/raw/privacy.txt`). Tombol di dialog membuka browser bila ada.

**Rationale:** Spec FR-007 mewajibkan kebijakan terbaca tanpa jaringan. Dialog lokal selalu bekerja; browser tidak.

**Alternatives included:**
- Buka browser lalu Toast bila gagal: ditolak karena tidak memenuhi syarat offline.
- WebView: ditolak karena menambah permukaan berisiko.

## 4. Tautan dashboard

**Decision:** Tautan di footer dashboard memakai `openUrl` yang sudah dipakai dashboard, dengan fallback salin tautan.

**Rationale:** Pola yang ada sudah menangani kegagalan tanpa browser.

## 5. Sumber tunggal dan salinan lokal

**Decision:** `docs/PRIVACY.md` adalah sumber. `res/raw/privacy.txt` adalah salinan yang disengaja. Quickstart memeriksa kesesuaiannya.

**Rationale:** Aplikasi Android tidak dapat membaca file repo saat berjalan. Sinkronisasi manual dicatat sebagai risiko.

**Alternatives considered:** Membangkitkan resource saat build. Ditolak karena menambah langkah build untuk satu berkas.
