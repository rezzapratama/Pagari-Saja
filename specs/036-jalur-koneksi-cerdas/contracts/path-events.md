# Kontrak: Peristiwa dan Alasan Jalur (036)

Aditif terhadap protokol. Versi protokol tidak berubah (FR-009).

## Respons pairing (penambahan)
- `remote_carried`: boolean. `false` bila `remote.json` tidak ada di profil dasbor.
- `remote_missing_reason`: string tetap, mis. `remote_config_absent`. Hanya ada bila `remote_carried` = `false`.

Klien lama mengabaikan field ini. Klien tanpa field diperlakukan sebagai `remote_carried` = `true` untuk kompatibilitas.

## Baris log (wajib)
Format: `cid=<id> event=<nama> result=<kode> komponen=<rust|tauri|android>`

Nama peristiwa tetap:
- `jalur.pilih` (result: `lan` | `tailscale`)
- `jalur.coba_ulang` (result: `attempt_1` | `attempt_2` | `attempt_3`)
- `jalur.offline` (result: `lan_refused` | `lan_timeout` | `no_tailscale`)
- `jalur.pindah_jaringan` (result: `reselected`)
- `pairing.remote_hilang` (result: `confirm_required` | `confirmed`)

Larangan: token, `remote_authkey`, PIN, kode pairing, dan data anak tidak boleh muncul di baris log (FR-008, konsisten dengan 045).
