# Data Model: 045

## PairedDevice (tidak berubah)

Field yang dipakai pembatalan: `token`, `paired_at` (detik epoch), `release_code`. Tidak ada field baru.

## Aturan pembatalan (FR-002, FR-003)

Pairing dihapus bila semua berlaku:
1. `token` dan `code` ada dan cocok dengan satu perangkat.
2. `release_code` tidak kosong.
3. `now - paired_at <= 600` detik.
4. Token tidak ada di `SyncState.statuses`.

## RemoteFrame (opg-core)

| Field | Tipe | Catatan |
|-------|------|---------|
| id, kind, mime, data, bytes, ok | sama seperti sebelumnya | tidak berubah |
| reason | `Option<String>` opsional | hanya saat `ok = false`; nilai tetap: no_consent, expired, notifications_off, channel_blocked, camera_permission_denied, capture_failed, too_large |

Aturan: `reason` tidak pernah memuat isi media atau kredensial.
