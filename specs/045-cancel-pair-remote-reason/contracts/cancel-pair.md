# Kontrak: POST /cancel-pair (dasbor, port pairing 48219, TLS)

**Sifat**: aditif. Telepon lama tidak memanggilnya. Dasbor lama menjawab 404 dan telepon mengabaikannya.

## Permintaan

- Versi ini tidak membaca header Correlation ID dari telepon. Dasbor membuat ID sendiri dan mengembalikannya di header respons `X-Correlation-Id`.

- Metode: `POST`
- Path: `/cancel-pair?token=<token>&code=<release_code>`
- Body: kosong

## Respons

| Status | Body | Arti |
|--------|------|------|
| 200 | `cancelled` | pairing dihapus |
| 401 | `unauthorized` | kredensial tidak cocok, release code kosong, atau pairing tidak ditemukan |
| 409 | `too_old` | pairing lebih dari 600 detik atau sudah menerima status |
| 500 | `cancel_not_saved` | penyimpanan gagal, daftar dikembalikan ke keadaan semula |

## Kontrak galat seragam

| Kode | Arti | Dicatat sebagai |
|------|------|------------------|
| `unauthorized` | kredensial tidak cocok, release code kosong, atau pairing tidak ada | `cancel.refused` |
| `too_old` | pairing lebih dari 600 detik atau sudah menerima status | `cancel.refused` |
| `cancel_not_saved` | penyimpanan gagal, daftar dikembalikan | `cancel.error` |
| `cancelled` | pairing dihapus | `cancel.ok` |

Setiap baris log memuat Correlation ID dan nama peristiwa di atas. Tidak ada token, release code, atau data anak (FR-012).

Untuk iOS: pairing belum ada di `ios-agent`. Saat dibuat, ia wajib memakai tabel kode dan format log yang sama.

## Keamanan

- Hanya dipanggil lewat TLS yang dipin ke sertifikat pairing.
- Tidak ada perubahan pada `/pair`, `/rules`, `/release`, atau `/status`.

## Kompatibilitas

Versi protokol tidak berubah. Perubahan ini aditif sesuai Prinsip X.
