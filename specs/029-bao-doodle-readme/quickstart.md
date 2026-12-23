# Quickstart: Maskot Bao di README

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

Panduan validasi. Bukan panduan implementasi.

## Prasyarat

- Akses internet.
- Browser untuk membuka README di GitHub.

## 1. Cek endpoint gambar

```bash
curl -sS -o /dev/null -w '%{http_code} %{content_type}\n' \
  'https://ink-folk.vercel.app/api/v1/doodle/svg?seed=Bao&size=256&shape=rounded&background=transparent&scale=88&face=laugh&hair=cap'
```

Harapan: `200 image/svg+xml; charset=utf-8`.

## 2. Cek README

```bash
grep -n 'ink-folk' README.md
```

Harapan: satu baris `img` dengan seluruh parameter (`seed`, `size`, `shape`, `background`, `scale`, `face`, `hair`) dan `&amp;` sebagai pemisah.

## 3. Cek tampilan

1. Buka `README.md` di GitHub pada branch fitur.
2. Pastikan badge donasi tampil lebih dulu.
3. Pastikan gambar Bao tampil di bawahnya.
4. Klik gambar. Browser harus membuka `https://github.com/sponsors/rezzapratama`.

## 4. Cek mode gelap

Ubah tema GitHub ke gelap. Latar transparan harus mengikuti warna halaman tanpa kotak putih.
