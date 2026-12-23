# Quickstart: Maskot Bao di README

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

Panduan validasi. Bukan panduan implementasi.

## Prasyarat

- Akses internet.
- Browser untuk membuka README di GitHub.

## 1. Cek aset gambar

```bash
file assets/brand/pagari-saja/mascot/bao.png
```

Harapan: `PNG image data, 256 x 256, 8-bit/color RGBA, non-interlaced`.

## 2. Cek README

```bash
grep -n 'mascot/bao' README.md
```

Harapan: satu baris `img` dengan `src="assets/brand/pagari-saja/mascot/bao.png"`.

## 3. Cek tampilan

1. Buka `README.md` di GitHub pada branch fitur.
2. Pastikan badge donasi tampil lebih dulu.
3. Pastikan gambar Bao tampil di bawahnya.
4. Klik gambar. Browser harus membuka `https://github.com/sponsors/rezzapratama`.

## 4. Cek mode gelap

Ubah tema GitHub ke gelap. Latar transparan harus mengikuti warna halaman tanpa kotak putih.
