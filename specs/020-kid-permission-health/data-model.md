# Data Model: Kesehatan Izin Anak

Semua entitas adalah metadata. Tidak ada isi pesan, URL, atau data pribadi.

## Capability

Satu kemampuan perlindungan yang ditampilkan di checklist.

| Field | Tipe | Aturan |
|---|---|---|
| `id` | string stabil | snake_case. Unik. Contoh: `app_limit`. |
| `tier` | `core` atau `optional` | Empat inti: `app_limit`, `usage_access`, `notification_access`, `accessibility`. |
| `platform` | `android`, `ios`, `desktop` | v1 hanya `android`. |
| `requires` | daftar id | Contoh: `social_detection` butuh `accessibility`. |
| `label_key` | string | Kunci teks, bukan teks bebas. |
| `purpose_key` | string | Kunci teks alasan. |
| `impact_key` | string | Kunci teks dampak saat mati. |

Validasi: maksimal 8 kemampuan di v1. Id unik. Tidak ada siklus di `requires`.

## PermissionState

Status satu kemampuan pada satu waktu.

| Field | Tipe | Aturan |
|---|---|---|
| `capability_id` | string | Harus ada di katalog. |
| `status` | `active`, `inactive`, `unsupported` | Diambil dari kondisi nyata. |
| `checked_at_ms` | waktu epoch ms | Waktu periksa terakhir. |
| `detail` | enum pendek atau kosong | Contoh: `service_stopped`, `not_supported`. Bukan teks bebas. |

Transisi:

- `inactive` → `active` saat izin diberikan.
- `active` → `inactive` saat izin dicabut.
- status apa pun → `unsupported` saat perangkat tidak memiliki kemampuan.
- `unsupported` tidak memicu peringatan.

## HealthSnapshot

Ringkasan yang dikirim ke perangkat orang tua.

| Field | Tipe | Aturan |
|---|---|---|
| `schema_version` | integer | Mulai dari 1. |
| `child_id` | string | Id perangkat anak. |
| `overall` | `complete`, `partial`, `none` | Dihitung dari `states`. |
| `states` | daftar `PermissionState` | Maksimal 8. |
| `app_version` | string | Versi aplikasi anak. |
| `generated_at_ms` | waktu epoch ms | Waktu ringkasan dibuat. |

Aturan `overall`:

- `complete`: semua kemampuan inti `active` atau `unsupported`.
- `partial`: tidak `complete`, tetapi minimal satu kemampuan `active`.
- `none`: tidak ada kemampuan `active`.

Ukuran: payload di bawah 64 KB. Nama aplikasi, URL, dan isi pesan dilarang.

## RemediationStep

Tindakan untuk satu baris checklist.

| Field | Tipe | Aturan |
|---|---|---|
| `capability_id` | string | Harus ada di katalog. |
| `action` | `open_screen` atau `show_guide` | `open_screen` membuka layar sistem. |
| `screen` | enum pendek | Contoh: `accessibility`, `overlay`, `usage`, `notification`, `location`, `battery`. |
| `order` | integer | Urutan tampil. Inti lebih dulu. |

## PermissionAlert

Peringatan gabungan untuk wali.

| Field | Tipe | Aturan |
|---|---|---|
| `child_id` | string | Id perangkat anak. |
| `changes` | daftar pasangan `capability_id`, `from`, `to` | Hanya kemampuan inti. |
| `window_start_ms` | waktu epoch ms | Awal jendela 60 detik. |
| `dedupe_key` | string | Hash dari child, perubahan, dan jendela. |

Aturan: maksimal satu peringatan per anak per 60 detik. Kondisi yang sama tidak dikirim ulang tanpa perubahan status.

## Hubungan

- Satu `HealthSnapshot` memuat banyak `PermissionState`.
- Satu `PermissionState` menunjuk satu `Capability`.
- Satu `Capability` dapat punya satu `RemediationStep` aktif.
- `PermissionAlert` dibuat dari perubahan `PermissionState` inti.

## Bentuk inti (rencana)

```rust
pub enum CapabilityTier { Core, Optional }
pub enum PermissionStatus { Active, Inactive, Unsupported }
pub enum HealthOverall { Complete, Partial, None }
pub struct HealthSnapshot { /* field di atas */ }
pub enum PermissionError { UnknownCapability, DuplicateCapability, InvalidSnapshot }
```
