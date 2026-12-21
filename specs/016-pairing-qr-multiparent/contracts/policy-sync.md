# Contract: Sinkronisasi Kebijakan dan Otorisasi Peran

**Feature**: `016-pairing-qr-multiparent` | **Versi**: 1

## Transport

Pesan berjalan di sesi terenkripsi yang sudah ada antara perangkat orang tua dan anak. Tidak ada endpoint cloud. Kontrak ini mendefinisikan isi pesan, bukan teknologi jaringan.

## Dokumen Kebijakan Kanonik

```text
PolicyDocument
  blocked_apps   : daftar string, diurutkan, unik, panjang tiap string di-prefix u16
  allowed_apps   : daftar string, diurutkan, unik, panjang tiap string di-prefix u16
  daily_limit    : u32 big-endian, 0xFFFFFFFF berarti tanpa batas
  downtime_count : u16
  downtime[i]    : days u8 (bitmask Senin..Minggu), start u16 (menit), end u16 (menit)
```

- Hari dan menit divalidasi. `start < end`, atau `start > end` untuk jendela yang melewati tengah malam.
- Batas waktu 0 sampai 1440 menit.
- Daftar aplikasi maksimum 512 entri. Panjang nama paket 1 sampai 255.

`policy_digest` = SHA-256 atas `PolicyDocument`.

## Permintaan Perubahan

| Field | Tipe | Aturan |
|---|---|---|
| `request_id` | 16 byte | UUID v4. Unik per kiriman. |
| `child_id` | 32 byte | |
| `parent_public_key` | 32 byte | Pengirim. |
| `expected_version` | u64 | Versi yang dibaca pengirim. |
| `policy_document` | bytes | Bentuk kanonik di atas. |
| `signature` | 64 byte | Ed25519. |

### Pesan yang Ditandatangani

```text
"pagari-policy-v1" || child_id || parent_public_key || request_id ||
expected_version || policy_digest
```

### Pemrosesan Anak (Atomik)

1. Verifikasi tanda tangan dan grant aktif.
2. Periksa peran. Hanya `owner` atau `admin`.
3. Cari `request_id` di cache.
   - Ada: kembalikan hasil tersimpan. Tidak ada perubahan.
   - Tidak ada: lanjut.
4. Bandingkan `expected_version` dengan `version` sekarang.
   - Tidak sama: tolak. Kembalikan `current_version`.
   - Sama: terapkan dokumen, `version += 1`, simpan hasil, simpan `request_id`.
5. Tulis audit `policy_update`.
6. Masukkan `request_id` ke cache 32 terakhir. Buang yang paling lama.

## Respon

| Status | Field | Arti |
|---|---|---|
| `accepted` | `request_id`, `version` | Perubahan diterapkan. |
| `conflict` | `request_id`, `current_version`, `current_digest` | Versi harapan tidak cocok. Tidak ada perubahan. |
| `replayed` | `request_id`, `stored_status`, `stored_version` | Permintaan ulang. Hasil lama. |
| `unauthorized` | `reason` | Grant tidak aktif atau peran tidak berhak. |
| `invalid` | `reason` | Dokumen atau tanda tangan salah. |
| `rate_limited` | `retry_after_secs` | Terlalu banyak permintaan gagal. |

## Matriks Peran

| Aksi | Pemilik | Admin | Penonton |
|---|---|---|---|
| Lihat kebijakan dan audit | Ya | Ya | Ya |
| Ubah kebijakan | Ya | Ya | Tidak |
| Tambah atau cabut perangkat orang tua | Ya | Tidak | Tidak |
| Ubah peran | Ya | Tidak | Tidak |
| Lepas pasangan perangkat anak | Ya | Tidak | Tidak |
| Tukar kode pemulihan | Ya | Ya | Ya |
| Ubah kredensial sendiri | Ya | Ya | Ya |
| Ubah kredensial orang tua lain | Tidak | Tidak | Tidak |

- Setiap perangkat orang tua hanya dapat mengubah kredensialnya sendiri.
- Penukaran kode pemulihan oleh peran apa pun menjadikannya pemilik, setelah autentikasi ulang.

## Autentikasi Ulang

Wajib untuk: lepas pasangan, ubah daftar blokir, ubah kredensial, ubah peran, tukar kode pemulihan.

- Kredensial diperiksa di perangkat orang tua sendiri.
- Kegagalan menambah penghitung. Setelah batas, kunci sementara dengan waktu tunggu naik.
- Keberhasilan mengatur ulang penghitung.
- Kegagalan dicatat di audit sebagai `reauth_fail` tanpa rahasia.

## Galat dan Tepi

| Kondisi | Hasil |
|---|---|
| Grant dicabut setelah permintaan dikirim | `unauthorized` |
| Dua permintaan dengan `request_id` sama | Satu diterapkan, satu `replayed` |
| Dua permintaan berbeda dengan `expected_version` sama | Satu diterima, satu `conflict` |
| Anak offline | Orang tua menampilkan status "menunggu perangkat online" |
| Anak memasang ulang | Versi mulai 0, profil lama dihapus |
| Dokumen melebihi batas ukuran | `invalid` |

## Uji Wajib

- Pemilik dan admin dapat mengubah. Penonton ditolak.
- `expected_version` salah menghasilkan `conflict`, tanpa perubahan.
- Kiriman ulang `request_id` sama tidak menaikkan versi dua kali.
- Cache 33 mengeluarkan entri tertua.
- Tanda tangan salah ditolak.
- Grant dicabut ditolak pada perintah berikutnya.
- Dokumen dengan aplikasi duplikat dinormalisasi atau ditolak secara konsisten.
- Jendela downtime melewati tengah malam diterima.
