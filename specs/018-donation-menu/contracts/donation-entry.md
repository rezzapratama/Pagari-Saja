# Kontrak: Entri Donasi

**Fitur**: [spec.md](../spec.md) | **Plan**: [plan.md](../plan.md)

## Tujuan

Menetapkan perilaku tampil yang sama di Android, iOS, dan dashboard untuk menu donasi.

## Permukaan UI

| Platform | Lokasi | Bentuk |
|---|---|---|
| Android | Grup Bantuan, tombol tepat di bawah Laporkan masalah | Dialog berjudul Donasi |
| iOS | Grup Bantuan, `NavigationLink` tepat di bawah Laporkan masalah | Layar `DonationView` |
| Dashboard | Grup Bantuan, blok tepat setelah form laporan | Subjudul Donasi dengan dua tautan |

## Isi layar

1. Judul: Donasi.
2. Teks: donasi sukarela dan semua fitur tetap tersedia tanpa donasi.
3. Pilihan berurutan: DANA, lalu PayPal.

## Tautan

| Penyedia | URL |
|---|---|
| DANA | `https://m.dana.id/n/link/minta?full_url=https://qr.dana.id/v1/281012012020070891395810` |
| PayPal | `https://www.paypal.com/ncp/payment/WRXSP6NTTDZX6` |

Aturan:

- Tautan dibuka di browser luar.
- Tautan tidak berubah karena bahasa atau state app.
- Tidak ada parameter tambahan, redirect, atau shortener.

## Perilaku galat

| Kondisi | Perilaku |
|---|---|
| Tidak ada penangan tautan | Tampilkan pesan galat dan tombol Salin tautan untuk URL yang gagal. |
| Salin berhasil | Konfirmasi singkat. Clipboard berisi URL persis. |
| Salin gagal | Pesan gagal singkat. Tidak ada crash. |
| Offline | App tidak menampilkan galat sendiri. Browser menampilkan galat jaringan. |
| Dashboard tanpa penangan browser | Tidak ada fallback di halaman. Host desktop selalu punya browser. Tautan diserahkan ke sistem. |

## Bahasa

Teks antarmuka tersedia dalam `id`, `en`, dan `ms-MY`. Nama `DANA` dan `PayPal` tidak diterjemahkan.

## Privasi

- App tidak mengirim data pengguna ke penyedia selain permintaan browser biasa.
- App tidak memasang pelacak, iklan, atau SDK pembayaran.
- App tidak membaca hasil pembayaran.

## Non-goals

- Pembayaran di dalam app.
- Nominal kustom.
- Donasi berulang.
- Kuitansi atau potongan pajak.
- Riwayat donasi.
- QR code.
