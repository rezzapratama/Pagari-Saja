# Contract: Tautan Privasi

## Tautan

```text
https://github.com/rezzapratama/Pagari-Saja/blob/main/docs/PRIVACY.md
```

Nama pemilik mengikuti remote repo saat ini. Bila repo dipindah, tautan diperbarui di tiga tempat: README, dashboard, Android.

## Dokumen `docs/PRIVACY.md`

Wajib memuat:

1. Judul, nomor versi, dan tanggal berlaku.
2. Bagian Indonesia, lalu bagian Inggris.
3. Data yang diproses: lokasi, laporan, obrolan, media, pemakaian aplikasi, dan domain.
4. Penyimpanan: di perangkat keluarga, tanpa backup cloud otomatis.
5. Pengiriman: hanya ke perangkat yang dipasangkan, terenkripsi.
6. Pihak ketiga: tidak ada server developer. Layanan opsional (mis. koordinasi Tailscale) disebut dan mati secara bawaan.
7. Izin Android yang dipakai dan alasannya, ringkas.
8. Kontak: surel dukungan dan tautan `SECURITY.md`.
9. Pernyataan bahwa kebijakan bukan nasihat hukum.

## Android

```text
Baris "Kebijakan privasi" di layar Tentang
  -> dialog berisi res/raw/privacy.txt (selalu tersedia)
  -> tombol "Buka di browser" membuka tautan (bila ada browser)
```

- Label baris ada di Indonesia, Inggris, dan Melayu.
- Tidak ada pelacak.

## Dashboard

```text
Footer atau menu bantuan memuat tautan "Kebijakan privasi"
  -> openUrl(tautan)
  -> bila gagal: salin tautan dan beri tahu pengguna
```

## Uji yang diharapkan

- `assembleDebug` sukses dan resource lokal terbaca.
- Tautan yang sama muncul di README, dashboard, dan Android.
- Salinan lokal memuat dua bahasa dan versi yang sama dengan dokumen sumber.
