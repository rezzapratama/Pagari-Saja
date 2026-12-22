# Contract: Kesehatan Izin Anak

Kontrak ini aditif. Tidak mengubah bentuk record lama.

## 1. Record sinkronisasi

- `RecordKind`: `permission_health`
- Payload: JSON `HealthSnapshot`, lihat bagian 2.
- Batas: `RecordInput::MAX_PAYLOAD_BYTES` (64 KB).
- Arah: perangkat anak ke perangkat orang tua lewat `SyncBatch` versi 1.
- Waktu kirim: segera setelah status izin berubah. Polling 30 detik hanya cadangan.

## 2. HealthSnapshot v1

```json
{
  "schema_version": 1,
  "child_id": "child-7f3a",
  "overall": "partial",
  "states": [
    { "capability_id": "accessibility", "status": "active", "checked_at_ms": 1798000000000, "detail": null },
    { "capability_id": "app_limit", "status": "inactive", "checked_at_ms": 1798000000000, "detail": "service_stopped" },
    { "capability_id": "usage_access", "status": "active", "checked_at_ms": 1798000000000, "detail": null },
    { "capability_id": "notification_access", "status": "active", "checked_at_ms": 1798000000000, "detail": null },
    { "capability_id": "location", "status": "unsupported", "checked_at_ms": 1798000000000, "detail": "not_supported" }
  ],
  "app_version": "1.4.0",
  "generated_at_ms": 1798000000000
}
```

Aturan validasi:

- `schema_version` sama dengan 1.
- `child_id` tidak kosong.
- `states` maksimal 8. `capability_id` unik dan dikenal.
- `overall` cocok dengan aturan di `data-model.md`.
- `detail` hanya nilai enum pendek atau `null`.
- Tidak ada field tambahan yang bebas teks.

## 3. Katalog kemampuan v1

| Id | Tingkat | Butuh |
|---|---|---|
| `app_limit` | inti | `accessibility`, overlay |
| `usage_access` | inti | akses data pemakaian |
| `notification_access` | inti | akses notifikasi |
| `accessibility` | inti | layanan aksesibilitas |
| `location` | opsional | izin lokasi |
| `social_detection` | opsional | `accessibility` |
| `website_restriction` | opsional | `accessibility` |
| `battery_optimization` | opsional | pengecualian optimasi baterai |

## 4. RemediationStep

| `capability_id` | `action` | `screen` |
|---|---|---|
| `app_limit` | `open_screen` | `overlay` lalu `accessibility` |
| `usage_access` | `open_screen` | `usage` |
| `notification_access` | `open_screen` | `notification` |
| `accessibility` | `show_guide` | `accessibility` |
| `location` | `open_screen` | `location` |
| `social_detection` | `show_guide` | `accessibility` |
| `website_restriction` | `show_guide` | `accessibility` |
| `battery_optimization` | `open_screen` | `battery` |

Setiap baris wajib menampilkan `impact_key` sebelum tombol tindakan.

## 5. PermissionAlert

```json
{
  "child_id": "child-7f3a",
  "changes": [
    { "capability_id": "accessibility", "from": "active", "to": "inactive" }
  ],
  "window_start_ms": 1798000000000,
  "dedupe_key": "sha256:..."
}
```

Aturan:

- Hanya kemampuan inti.
- Satu peringatan per anak per 60 detik.
- `dedupe_key` mencegah kiriman ulang untuk kondisi yang sama.

## 6. Kontrak pembaca platform (Android)

Shim MUST menyediakan satu nilai per kemampuan:

```text
read(capability_id) -> active | inactive | unsupported
```

- `active`: izin diberikan dan layanan berjalan.
- `inactive`: izin tidak diberikan atau layanan berhenti.
- `unsupported`: perangkat atau versi tidak memiliki kemampuan.

Shim MUST NOT menghitung `overall`, menentukan tingkat inti, atau menyusun peringatan.
