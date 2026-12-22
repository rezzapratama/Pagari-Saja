# Contract: Konfigurasi Jarak Jauh Dashboard

Perintah Tauri yang dipakai UI. Semua nilai dikirim ke ponsel lewat mekanisme pairing/sinkronisasi yang sudah ada.

## `get_pairing_info() -> PairingInfo`

```text
PairingInfo {
  code, lan_ip, port, seconds_left, qr text,
  remote_host: string,      // host tersimpan atau ""
  remote_has_key: boolean   // true bila auth key tersimpan
}
```

Jaminan:

- Auth key tidak pernah ikut di payload.
- `remote_has_key` hanya boolean.

## `set_remote_config(host: string, auth_key: string)`

```text
host == ""      -> hapus konfigurasi (clear)
auth_key == ""  -> pertahankan kunci tersimpan
selain itu      -> simpan host dan kunci
```

Jaminan:

- Spasi di awal/akhir dipangkas.
- Gagal menyimpan mengembalikan pesan galat, bukan panik.
- Tidak menulis auth key ke log.

## `clear_remote_config()` (lewat `set_remote_config` dengan host kosong)

Jaminan:

- Menghapus host dan auth key dari state dashboard.
- Ponsel yang sudah bergabung tetap memakai state node sampai di-unpair; dashboard tidak dapat memaksa pencabutan node dari jarak jauh.

## Penyimpanan

- Berkas data dashboard: `remote.json` berisi `{host, auth_key}`.
- Ikut dikirim pada undangan/pairing berikutnya.

## Uji yang diharapkan

- `set` dengan kunci kosong mempertahankan kunci lama.
- `set` dengan host kosong menghapus semuanya.
- `get_pairing_info` tidak memuat kunci.
