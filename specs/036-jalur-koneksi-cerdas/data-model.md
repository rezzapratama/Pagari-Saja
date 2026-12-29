# Data Model: Jalur Koneksi Cerdas (036)

## Jalur sambung
- `kind`: `lan` atau `tailscale`
- `chosen_at`: waktu pemilihan
- `reason`: kode hasil tetap (lihat `contracts/path-events.md`)
- `cid`: Correlation ID pemilihan

Aturan: pemilihan baru menggantikan pemilihan lama hanya setelah jalur baru berhasil atau gagal tiga kali.

## Konfigurasi jalur jarak jauh (`remote.json`)
- `remote_host`: alamat Tailscale dari orang tua
- `remote_authkey`: kunci sekali pakai

Aturan: pairing ulang tanpa berkas ini tidak menghapus nilai lama. Penghapusan hanya setelah konfirmasi orang tua di dasbor (FR-007).

## Identitas dasbor
- `dashboard_id`: ID tetap
- `cert_pin`: sidik sertifikat
- `last_ip`: petunjuk saja, tidak dipakai sebagai identitas (FR-004)

## Status jalur
- `up` | `retrying` | `offline`
- `offline` berisi alasan tetap. Percobaan berikutnya dimulai saat sinkron berikutnya.
