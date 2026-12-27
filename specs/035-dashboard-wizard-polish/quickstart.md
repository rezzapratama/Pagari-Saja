# Quickstart: Validasi Perapian Dashboard dan Wizard

Panduan ini membuktikan bahwa fitur bekerja dari ujung ke ujung. Detail implementasi ada di `tasks.md` (belum dibuat).

## Prasyarat

- macOS dengan Node.js dan dependensi sudah terpasang di `code/desktop-dashboard/`.
- Tidak ada server lain di port 1420, atau server yang ada memang milik Anda.

## 1. Uji otomatis

```bash
cd code/desktop-dashboard
npm test
npm run build
```

Hasil yang diharapkan: seluruh test lulus (SC-004), dan build selesai tanpa galat.

## 2. Pratinjau di browser (pengembangan)

```bash
cd code/desktop-dashboard
npm run dev
```

Buka `http://localhost:1420/preview.html`. Yang diharapkan:

- Dashboard dan wizard tampil dengan data contoh.
- Layar kunci asli di `http://localhost:1420/` tetap tampil dalam mode baca saja, tidak berubah.

## 3. Tinjauan visual (SC-001, SC-002, SC-003, SC-005)

Di pratinjau, periksa dua tema:

1. Kolom teks, dropdown, dan tombol di layar yang sama memakai garis tepi yang seragam.
2. Kolom isi dan checklist sejajar, dengan radius 12 px.
3. Garis tepi tetap terlihat di tema gelap.
4. Logo di layar kunci tampil lebih besar dibanding sebelum perubahan.

Ambil tangkapan layar dengan `deviceScaleFactor: 2` untuk peninjauan.

## 4. Pemeriksaan build rilis (SC-006)

```bash
cd code/desktop-dashboard
npm run build
ls dist/
grep -rl "preview" dist/ || echo "tidak ada rujukan pratinjau"
```

Hasil yang diharapkan: tidak ada `preview.html` di `dist/`, dan tidak ada rujukan ke `src/dev/` atau data contoh.

## 5. Pemeriksaan kunci (FR-010)

Jalankan aplikasi Tauri (`npm run tauri dev`) dan pastikan layar kunci frasa sandi tetap meminta frasa sandi. Mekanisme dan urutannya tidak boleh berubah.

## Catatan

- Angka kontras di tema gelap harus diukur terhadap latar yang sebenarnya, bukan dari perkiraan.
- Jika pemeriksaan 4 atau 5 gagal, perubahan tidak boleh di-merge.
