# Contract: Parent Grant, Pencabutan, dan Pemulihan

**Feature**: `016-pairing-qr-multiparent` | **Versi**: 1

## Prinsip

- Pemilik adalah akar kepercayaan per perangkat anak.
- Grant hanya dibuat dan dicabut oleh pemilik.
- Tanda tangan memakai Ed25519, algoritma yang sudah dipakai identitas perangkat di `opg-core`.
- Serialisasi kanonik. Tidak memakai JSON untuk data yang ditandatangani.

## Grant

### Isi

| Field | Ukuran | Aturan |
|---|---|---|
| `child_id` | 32 byte | Fingerprint kunci publik anak. |
| `parent_public_key` | 32 byte | Kunci Ed25519 perangkat orang tua penerima. |
| `role` | 1 byte | `1` owner, `2` admin, `3` viewer. |
| `issued_at` | 8 byte | Milidetik Unix, big-endian. |
| `expires_at` | 8 byte | `0` berarti tanpa kedaluwarsa. |
| `nonce` | 16 byte | Acak. Mencegah grant identik. |

### Pesan yang Ditandatangani

```text
"pagari-parent-grant-v1" || child_id || parent_public_key || role || issued_at || expires_at || nonce
```

- `||` berarti penggabungan byte.
- String domain ditulis sebagai byte UTF-8.
- Tanda tangan 64 byte disertakan setelah isi grant.

### Verifikasi oleh Anak

Anak menerima grant hanya jika:

1. Tanda tangan valid dengan kunci pemilik aktif untuk `child_id` itu.
2. `child_id` sama dengan identitas anak.
3. `expires_at` kosong atau lebih besar dari waktu sekarang.
4. `nonce` belum pernah dipakai.
5. `parent_public_key` belum memiliki grant aktif dengan peran lain.
6. Grant belum pernah diaktifkan dan `nonce` belum dipakai.

Tiket pairing divalidasi oleh dashboard saat penukaran. Anak tidak menerima kode tiket.

Hasil: grant disimpan sebagai belum aktif. Jika peran adalah `owner`, grant owner lama dicabut setelah aktivasi berhasil.

## Pengiriman Undangan

Setelah tiket `parent_invite` ditukar dan kanal SPAKE2 terbentuk, dashboard pemilik mengirim satu amplop.

| Field | Tipe | Aturan |
|---|---|---|
| `version` | string | `pagari-invite-v1`. |
| `grant` | bytes | Isi grant kanonik ditambah tanda tangan 64 byte. |
| `child_host` | string | Alamat anak yang dikenal dashboard. IPv4, IPv6, atau nama host. |
| `child_port` | u16 | Port layanan anak. |
| `child_id` | 32 byte | Harus sama dengan `child_id` di grant. |

- Ukuran total maksimum 1024 byte.
- Penerima MUST memverifikasi `child_id` amplop sama dengan `child_id` grant.
- Penerima MUST menampilkan identitas anak dan peran sebelum menyimpan.
- Alamat diambil dari koneksi aktif dashboard ke anak, atau dari input pemilik bila tidak ada.

## Aktivasi Koneksi Pertama

Grant membuktikan izin, bukan kepemilikan kunci. Sebelum grant aktif, perangkat orang tua MUST membuktikan kepemilikan kunci privatnya.

1. Perangkat orang tua membuka koneksi ke anak. Kunci anak dipin seperti biasa.
2. Anak mengirim `nonce` 32 byte.
3. Perangkat orang tua menandatangani `"pagari-parent-hello-v1" || child_id || nonce || grant_hash` dengan kunci privat yang cocok dengan `parent_public_key`.
4. `grant_hash` adalah SHA-256 atas grant kanonik tanpa tanda tangan.
5. Anak memverifikasi tanda tangan dengan `parent_public_key` di grant.
6. Anak MUST menolak bila `nonce` sudah dipakai atau grant sudah aktif.
7. Setelah berhasil, anak menandai grant aktif dan mencatat `activated_at`.

Kegagalan tidak mengubah state. Grant tetap belum aktif dan dapat dicoba lagi sampai `expires_at`.

## Hasil Pelepasan

Saat pemilik melepas perangkat anak, anak mengirim satu pesan sebelum menghapus data.

| Field | Tipe | Aturan |
|---|---|---|
| `version` | string | `pagari-release-v1`. |
| `child_id` | 32 byte | Identitas anak. |
| `released_at` | u64 | Waktu pelepasan. |
| `policy_version` | u64 | Versi terakhir diterima. |
| `audit_digest` | 32 byte | SHA-256 entri audit lokal sebelum dihapus. |
| `reason` | enum | `owner_release`, `owner_recover`, atau `child_reset`. |

- Dashboard MUST menulis satu entri audit global dengan `audit_digest` sebelum menghapus data perangkat.
- Dashboard MUST mengirim konfirmasi setelah entri tersimpan.
- Anak MUST menyimpan pesan dan mencoba lagi bila konfirmasi belum diterima.
- Anak MUST menghapus kredensial, profil, cache, dan log hanya setelah konfirmasi.
- Entri audit global tidak terikat data perangkat, sehingga tidak terhapus oleh FR-026.

## Pencabutan

### Isi

| Field | Ukuran |
|---|---|
| `child_id` | 32 byte |
| `parent_public_key` | 32 byte |
| `revoked_at` | 8 byte |
| `nonce` | 16 byte |

### Pesan yang Ditandatangani

```text
"pagari-parent-revoke-v1" || child_id || parent_public_key || revoked_at || nonce
```

Hanya pemilik aktif yang boleh menandatangani. Anak menolak pencabutan owner terakhir. Pencabutan owner harus lewat pemulihan atau pengangkatan owner baru.

## Pemulihan Pemilik

### Isi

| Field | Ukuran | Aturan |
|---|---|---|
| `child_id` | 32 byte | |
| `new_owner_public_key` | 32 byte | Kunci perangkat yang menukar kode. |
| `recovery_code` | string | Kode pemulihan keluarga. |
| `redeemed_at` | 8 byte | |
| `nonce` | 16 byte | |

### Pesan yang Ditandatangani

```text
"pagari-owner-recover-v1" || child_id || new_owner_public_key || redeemed_at || nonce
```

Tanda tangan memakai kunci privat `new_owner_public_key`. Ini bukti kepemilikan kunci baru.

### Verifikasi oleh Anak

1. Perangkat penukar adalah grant aktif untuk `child_id` (peran apa pun).
2. Tanda tangan valid dengan `new_owner_public_key`.
3. Hash kode pemulihan cocok dengan yang tersimpan.
4. Kode belum pernah dipakai.
5. `nonce` baru.

### Efek Atomik

1. Tandai kode terpakai.
2. Jadikan `new_owner_public_key` sebagai owner.
3. Cabut grant owner lama.
4. Tulis `AuditEntry` dengan aksi `owner_recover`.
5. Kirim hasil ke semua orang tua aktif.

Jika satu langkah gagal, tidak ada perubahan.

## Galat

| Kondisi | Kode | Pesan |
|---|---|---|
| Tanda tangan salah | `bad_signature` | "Tanda tangan perangkat tidak valid." |
| Bukan grant aktif | `unauthorized` | "Perangkat ini tidak berwenang untuk anak itu." |
| Kode salah | `bad_recovery_code` | "Kode pemulihan salah." |
| Kode terpakai | `recovery_used` | "Kode pemulihan sudah dipakai." |
| Tiket terpakai | `ticket_used` | "Kode pairing sudah dipakai." |
| Tiket kedaluwarsa | `ticket_expired` | "Kode pairing sudah kedaluwarsa." |
| Owner terakhir | `last_owner` | "Tidak dapat mencabut pemilik terakhir tanpa pemulihan." |
| Amplop undangan rusak | `invite_payload_invalid` | "Undangan tidak lengkap. Buat undangan baru." |
| Anak tidak cocok | `invite_child_mismatch` | "Undangan ini untuk perangkat lain." |
| Uji kunci gagal | `grant_key_mismatch` | "Kunci perangkat tidak cocok dengan undangan." |

## Uji Wajib

- Grant dengan tanda tangan salah ditolak.
- Grant untuk anak lain ditolak.
- Grant kedaluwarsa ditolak.
- Nonce berulang ditolak.
- Pencabutan oleh admin ditolak.
- Pemulihan oleh viewer berhasil menjadi owner dan mencabut owner lama.
- Kode pemulihan dipakai dua kali: yang kedua ditolak.
- Kegagalan di tengah pemulihan tidak mengubah state.
- Amplop undangan dengan `child_id` berbeda dari grant ditolak.
- Grant tidak aktif tanpa uji tantangan-tanggapan kunci.
- `nonce` hello yang dipakai dua kali ditolak.
