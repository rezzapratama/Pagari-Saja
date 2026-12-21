# Data Model: Pairing QR, Aturan per Perangkat, dan Autentikasi Multi-Orang Tua

**Feature**: `016-pairing-qr-multiparent` | **Date**: 2026-12-21

Model konseptual. Nama tipe bersifat deskriptif. Penempatan kode mengikuti [plan.md](plan.md).

## Entitas

### ChildDevice (Perangkat Anak)

| Field | Tipe | Aturan |
|---|---|---|
| `child_id` | string | Fingerprint SHA-256 kunci publik. Unik. Tidak berubah saat pairing ulang dengan kunci sama. |
| `name` | string | 1-64 karakter. Nama tampilan. Wajib diisi pengguna. Boleh sama antar perangkat. Tampilan menambah akhiran `child_id` pendek bila sama. |
| `identity_public_key` | bytes | Kunci publik perangkat anak. |
| `paired_at` | timestamp | Waktu pairing pertama. |
| `revoked_at` | timestamp? | Diisi saat dilepas pasangan. |
| `policy_version` | integer | Versi kebijakan terakhir diterima. Mulai 0. |
| `last_seen_at` | timestamp? | Waktu kontak terakhir. |

Hubungan: satu anak punya satu `PolicyProfile` aktif dan banyak `ParentGrant`.

### ParentDevice (Perangkat Orang Tua)

| Field | Tipe | Aturan |
|---|---|---|
| `parent_id` | string | Fingerprint SHA-256 kunci publik. Unik per perangkat. |
| `name` | string | 1-64 karakter. |
| `identity_public_key` | bytes | Kunci publik perangkat orang tua. |
| `created_at` | timestamp | |
| `revoked_at` | timestamp? | Dicabut pemilik atau pemulihan. |
| `credential_hash` | string | Hanya di perangkat sendiri. Tidak dikirim ke anak atau orang tua lain. |
| `lockout` | LockoutState | Percobaan gagal dan waktu tunggu. Hanya di perangkat sendiri. |

### ParentGrant (Peran per Anak)

| Field | Tipe | Aturan |
|---|---|---|
| `grant_id` | string | Unik. |
| `child_id` | string | Mengacu `ChildDevice`. |
| `parent_id` | string | Mengacu `ParentDevice`. |
| `role` | enum | `owner`, `admin`, `viewer`. |
| `issued_at` | timestamp | |
| `expires_at` | timestamp? | Untuk grant undangan sementara. |
| `owner_signature` | bytes | Tanda tangan pemilik atas isi grant. |
| `activated_at` | timestamp? | Diisi setelah uji tantangan-tanggapan kunci berhasil. Grant belum aktif bila kosong. |
| `revoked_at` | timestamp? | |

**Invarian**:
- Unik untuk pasangan (`child_id`, `parent_id`) yang aktif.
- Tepat satu `owner` aktif per `child_id`.
- Hanya `owner` dapat membuat atau mencabut grant.
- `viewer` tidak dapat mengubah kebijakan, pairing, peran, atau kredensial.
- `admin` dapat mengubah kebijakan untuk anak itu. Tidak dapat mengubah owner atau kredensial orang tua lain.

### PairingTicket (Tiket Pairing)

| Field | Tipe | Aturan |
|---|---|---|
| `ticket_id` | string | Unik. |
| `code_hash` | string | Hash 6 digit. Kode asli tidak disimpan. |
| `purpose` | enum | `child_pair`, `parent_invite`. |
| `child_id` | string? | Untuk undangan orang tua. |
| `grant` | ParentGrant? | Untuk undangan orang tua. Bertanda tangan. |
| `issued_at` | timestamp | |
| `expires_at` | timestamp | `issued_at + 10 menit`. |
| `consumed_at` | timestamp? | Sekali pakai. |
| `consumed_by` | string? | Fingerprint perangkat. |

**Invarian**: tiket tidak dapat dipakai dua kali. Tiket kedaluwarsa tidak dapat diaktifkan ulang. Dua pemindaian serentak menghasilkan satu pemenang.

### PolicyProfile (Profil Kebijakan per Anak)

| Field | Tipe | Aturan |
|---|---|---|
| `child_id` | string | Kunci utama. |
| `version` | integer | Dinaikkan anak setelah perubahan diterima. |
| `blocked_apps` | list<string> | Paket aplikasi Android. |
| `allowed_apps` | list<string> | Prioritas di atas daftar blokir. |
| `daily_limit_minutes` | integer? | 0-1440. Kosong berarti tanpa batas. |
| `downtime` | list<TimeWindow> | Hari, jam mulai, jam selesai. |
| `updated_at` | timestamp | |
| `updated_by` | string | `parent_id` pengirim. |

`TimeWindow`: `days` (himpunan hari), `start`, `end` (jam lokal).

**Invarian**: `version` hanya naik melalui protokol compare-and-swap. Profil terhapus saat anak dilepas pasangan.

### PolicyRequest (Permintaan Perubahan)

| Field | Tipe | Aturan |
|---|---|---|
| `request_id` | string | UUID. Unik per kiriman. |
| `expected_version` | integer | Versi yang dibaca pengirim. |
| `patch` | object | Himpunan field yang berubah. |
| `result` | object? | Hasil tersimpan. Cache 32 terakhir per anak. |

**Invarian**: `request_id` yang sama mengembalikan hasil yang sama. Tidak menaikkan versi dua kali.

### AuditEntry (Catatan Audit)

| Field | Tipe | Aturan |
|---|---|---|
| `entry_id` | string | |
| `child_id` | string | |
| `actor_id` | string? | `parent_id` atau `child_id` untuk penolakan. |
| `action` | enum | `policy_update`, `grant_create`, `grant_revoke`, `owner_recover`, `reauth_fail`, `command_reject`. |
| `at` | timestamp | |
| `result` | enum | `accepted`, `rejected`, `failed`. |
| `reason` | string? | Alasan singkat. Tanpa isi pribadi. |

**Invarian**: append-only. Dihapus bersama data anak saat unpair.

### RecoveryCredential (Kode Pemulihan)

| Field | Tipe | Aturan |
|---|---|---|
| `code_hash` | string | Tidak ada kode asli tersimpan. |
| `created_at` | timestamp | |
| `used_at` | timestamp? | Sekali pakai. |

**Invarian**: setelah dipakai, pemilik lama dicabut dan pemilik baru dicatat di audit.

## Hubungan

```text
ChildDevice 1 --- 1 PolicyProfile
ChildDevice 1 --- * ParentGrant * --- 1 ParentDevice
ChildDevice 1 --- * AuditEntry
ChildDevice 1 --- * PairingTicket
PolicyProfile 1 --- * PolicyRequest (cache hasil)
ParentDevice 1 --- 1 LockoutState (lokal)
```

## Transisi State

### Perangkat Anak

`unpaired` → `pairing` → `paired` → `revoked`

- `pairing` hanya selama tiket aktif.
- `revoked` menghapus profil. Audit mengikuti kontrak hasil pelepasan.

### Tiket Pairing

`issued` → `consumed` | `expired`

- Transisi ke `consumed` atomik. Dua pemakai serentak: satu berhasil.

### Grant

`invited` (ditandatangani, belum ditukar) → `active` → `revoked`

- `active` menjadi `revoked` saat pemilik mencabut atau saat owner baru menggantikan owner lama.

### Kebijakan

`version = n` → `version = n + 1` hanya jika `expected_version = n` dan `request_id` belum ada.

- `expected_version != n` → tolak. Tidak ada perubahan.
- `request_id` sudah ada → kembalikan hasil lama. Tidak ada perubahan.

## Migrasi

- `schema_version`: 1 (state lama) → 2 (per perangkat).
- `migration_backup_v1`: salinan state lama. Dibuat sebelum perubahan.
- Aturan global lama menjadi profil perangkat pertama yang dikenal.
- Perangkat lain menerima profil awal kosong.
- Kunci lama tetap dibaca selama satu rilis.
