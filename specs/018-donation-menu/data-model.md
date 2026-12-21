# Data Model: Menu Donasi di Tiga App

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

## Entitas persisten

Tidak ada. Fitur ini tidak menyimpan data, tidak menulis berkas, dan tidak mengirim data pengguna.

## Konstanta: DonationLink

| Field | Tipe | Aturan |
|---|---|---|
| `id` | tetap: `dana` atau `paypal` | Unik. Urutan tampil: `dana`, lalu `paypal`. |
| `label` | teks tampil | `DANA` dan `PayPal`. Tidak diterjemahkan. |
| `url` | teks | Skema `https`. Host persis. Nilai persis seperti tabel di bawah. |

### Nilai tetap

| Id | Label | URL |
|---|---|---|
| `dana` | DANA | `https://m.dana.id/n/link/minta?full_url=https://qr.dana.id/v1/281012012020070891395810` |
| `paypal` | PayPal | `https://www.paypal.com/ncp/payment/WRXSP6NTTDZX6` |

## Aturan validasi

1. URL wajib memakai `https`.
2. URL tidak boleh berasal dari masukan pengguna, deep link, atau data remote.
3. URL tidak boleh diubah oleh pilihan bahasa.
4. Kedua URL wajib identik di ketiga app.

## Transisi status

Tidak ada. Layar donasi bersifat tanpa state. Satu-satunya aksi adalah serah tautan ke browser.

## Penyimpanan dan retensi

Tidak ada. Clipboard hanya diisi saat pengguna memilih Salin tautan.

## Uji yang diturunkan

- Android: uji unit `DonationLinksTest` memeriksa dua URL persis, skema `https`, dan urutan.
- Dashboard: uji i18n memastikan kunci donasi ada di `id`, `en`, dan `ms-MY`.
- Manual: periksa paritas URL di ketiga app sesuai quickstart.
