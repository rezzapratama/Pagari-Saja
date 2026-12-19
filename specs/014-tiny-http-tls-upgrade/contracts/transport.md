# Contract: Transport Dashboard

**Feature**: `014-tiny-http-tls-upgrade`

Kontrak ini tidak berubah oleh upgrade TLS. Dokumen ini menjadi patokan bahwa perilaku luar tetap sama.

## Endpoint HTTP

| Method | Path | Perilaku |
|--------|------|----------|
| GET | `/ping` | Balasan hidup |
| POST | `/pair` | Pairing perangkat dengan kode |
| GET | `/rules` | Aturan untuk perangkat terpasang |
| POST | `/status` | Status dari perangkat |

Sumber: `code/desktop-dashboard/src-tauri/src/pairing.rs:415-431`.

## Kontrak TLS

| Aspek | Kontrak |
|-------|---------|
| Sertifikat server | Sama seperti sebelum perubahan. Pin perangkat lama tetap cocok |
| Kunci privat | Sama seperti sebelum perubahan |
| Autentikasi klien TLS | Tidak diminta (`with_no_client_auth`) |
| Versi TLS | 1.2 dan 1.3 |
| Bind | `0.0.0.0` pada port pairing selama fase pairing |
| Otorisasi aplikasi | Token pairing, tidak berubah |

## Invarian

1. Format pesan dan isi payload tidak berubah.
2. Data pairing di perangkat lama tetap valid tanpa pairing ulang.
3. Batas ukuran dan waktu tetap berlaku.
4. Sertifikat atau kunci yang tidak valid menghentikan server dengan galat, bukan panic.

## Perubahan yang Dilarang

- Mengubah tipe sertifikat, kunci, atau kode pairing.
- Menambah endpoint atau memindahkan port.
- Menambah autentikasi klien TLS.
