# Contract: Payload QR Pairing

**Feature**: `016-pairing-qr-multiparent` | **Versi**: 1

## Tujuan

QR membawa alamat dashboard, port, kode pairing sekali pakai, dan tujuan. Perangkat anak memindai QR dashboard dengan kamera. Perangkat orang tua menerima URI yang sama lewat tempel atau input manual. Peran dan identitas anak untuk undangan orang tua dikirim di dalam grant bertanda tangan, bukan di URI.

## Tata Bahasa

```text
pair-uri   = "pagari://pair/1?" param *("&" param)
param      = name "=" value
name       = "host" / "port" / "code" / "purpose"
host       = 1*512 pchar        ; IPv4, IPv6, atau nama host, persen-encoded
port       = 1*5 DIGIT          ; 1..65535
code       = 6DIGIT
purpose    = "child" / "parent"
```

- `purpose` wajib. `child` untuk perangkat anak. `parent` untuk undangan perangkat orang tua. Nilai ini dipetakan ke `child_pair` dan `parent_invite` pada tiket pairing.
- `purpose=parent`: `host` adalah dashboard pemilik. Grant bertanda tangan dikirim setelah tiket ditukar.

- Urutan parameter tidak penting.
- Parameter tidak dikenal ditolak.
- Setiap nama muncul tepat satu kali.
- Persen-decode dilakukan sekali untuk `host`.
- Panjang total URI maksimum 512 byte.

## Contoh

Valid:

```text
pagari://pair/1?host=192.168.1.10&port=8787&code=042317&purpose=child
pagari://pair/1?host=fe80%3A%3A1&port=8787&code=042317&purpose=child
pagari://pair/1?host=orangtua.local&port=443&code=999999&purpose=parent
```

Tidak valid:

| Nilai | Alasan |
|---|---|
| `pagari://pair/2?...` | Versi tidak dikenal. Minta pengguna memperbarui aplikasi. |
| `pagari://pair/1?host=&port=8787&code=042317` | Host kosong. |
| `pagari://pair/1?host=1.2.3.4&port=0&code=042317` | Port di luar rentang. |
| `pagari://pair/1?host=1.2.3.4&port=8787&code=12345` | Kode bukan 6 digit. |
| `pagari://pair/1?host=1.2.3.4&port=8787&code=042317&x=1&purpose=child` | Parameter tidak dikenal. |
| `pagari://pair/1?host=1.2.3.4&port=8787&code=042317` | Tujuan tidak ada. |
| `pagari://pair/1?host=1.2.3.4&port=8787&code=042317&purpose=owner` | Tujuan tidak dikenal. |
| `Alamat: 1.2.3.4:8787\nKode: 042317` | Format lama. Ditolak. Isi field host, port, dan kode. |

## Perilaku Penerima (Perangkat Anak atau Orang Tua)

1. Terima URI: dekode QR (perangkat anak) atau tempel/input manual (perangkat orang tua).
2. Validasi URI secara ketat sebelum koneksi jaringan.
3. Tolak bila `purpose` tidak cocok dengan jenis perangkat yang memindai.
4. Hubungi dashboard pada `host` dan `port`.
4. Tampilkan identitas orang tua dan minta persetujuan.
5. Simpan kepercayaan hanya setelah pairing berhasil.

## Galat yang Ditampilkan

| Kondisi | Pesan |
|---|---|
| Bukan QR Pagari | "QR bukan kode pairing Pagari." |
| Versi lain | "Perbarui aplikasi Pagari untuk memakai QR ini." |
| Format rusak | "Kode QR rusak. Coba tampilkan QR baru." |
| Tujuan tidak cocok | "QR ini untuk perangkat lain. Tampilkan QR yang benar di dashboard." |
| Tiket kedaluwarsa | "Kode sudah kedaluwarsa. Minta kode baru di dashboard." |
| Tiket terpakai | "Kode sudah dipakai. Minta kode baru di dashboard." |
| Jaringan gagal | "Tidak dapat menghubungi dashboard di alamat itu. Periksa jaringan yang sama." |

## Keamanan

- Kode hanya berlaku 10 menit dan sekali pakai.
- QR tidak berisi kunci jangka panjang.
- Undangan orang tua tidak memberi peran lewat URI. Peran dibaca dari grant bertanda tangan.
- Anak menampilkan identitas orang tua sebelum menyimpan kepercayaan.
- Alamat harus divalidasi. Aplikasi tidak boleh menghubungi skema selain `pagari`.
- Konten QR diperlakukan sebagai input tidak tepercaya.

## Uji Wajib

- URI valid untuk IPv4, IPv6, nama host, dan kedua tujuan.
- Enam contoh tidak valid di atas ditolak.
- Tujuan yang hilang atau tidak dikenal ditolak.
- Panjang 513 byte ditolak.
- Persen-decode ganda tidak diizinkan.
- Kode dengan huruf atau spasi ditolak.
