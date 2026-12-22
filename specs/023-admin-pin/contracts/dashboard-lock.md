# Contract: Kunci Dashboard

## Perintah Tauri

```text
lock_status() -> { configured: bool, unlocked: bool, retry_after_secs: u64 }
create_passphrase(passphrase: String) -> Result<(), String>
unlock_dashboard(passphrase: String) -> Result<(), String>
lock_dashboard() -> ()
reauth_dashboard(passphrase: String) -> Result<(), String>
change_passphrase(current: String, replacement: String) -> Result<(), String>
recovery_status() -> bool
create_recovery_code() -> Result<String, String>
recover_dashboard(code: String) -> Result<(), String>
```

Jaminan:

- `create_passphrase` hanya berhasil bila belum ada PIN.
- `change_passphrase` meminta dashboard terbuka dan PIN lama benar.
- `create_recovery_code` meminta dashboard terbuka dan reauth.
- `recover_dashboard` mereset PIN dan menghapus kode pemulihan bila berhasil.
- `lock_status` tidak pernah mengembalikan PIN atau hash.

## Dispatcher

```text
command_allowed(command, unlocked) -> bool
```

- Saat terkunci hanya: `lock_status`, `create_passphrase`, `unlock_dashboard`, `recovery_status`, `recover_dashboard`.
- Perintah lain ditolak dengan galat yang menyebut dashboard terkunci.

## Reauth

```text
command_needs_reauth(command) -> bool
is_reauthenticated(now) -> bool
```

- Konfirmasi berlaku 120 detik.
- Perintah dalam daftar sensitif tanpa konfirmasi segar mendapat galat `reauth_required`.
- Daftar wajib mencakup semua perintah yang mengubah kebijakan, kredensial, atau menghapus data (spec FR-007).

## Berkas

Berkas data dashboard berisi:

```json
{
  "hash": "<argon2>",
  "failed_attempts": 0,
  "locked_until": 0,
  "recovery_hash": null
}
```

- Tidak ada PIN asli.
- Berkas rusak tidak diperlakukan sebagai instalasi baru.
- Simpan atomik: gagal simpan mempertahankan hash lama.

## Uji yang diharapkan

- Lima PIN salah memicu jeda, dan jeda tumbuh sampai satu jam.
- Jeda bertahan setelah restart.
- Hanya perintah layar kunci yang berjalan saat terkunci.
- Reauth diperlukan untuk setiap perintah di FR-007.
- Kode pemulihan hanya sekali.
- Berkas berisi hash, bukan PIN.
