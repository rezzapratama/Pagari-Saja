# Data Model: 045

## PairedDevice (bertambah satu field)

| Field | Tipe | Catatan |
|-------|------|---------|
| token | String | sudah ada |
| release_code | String | sudah ada. Pairing lama tanpa field ini dibaca sebagai string kosong, sehingga pembatalannya ditolak |
| paired_at | u64 (detik epoch) | sudah ada |
| status_seen | bool, `#[serde(default)]` | baru. `false` untuk berkas lama. Diset `true` saat `/status` pertama diterima dan berhasil disimpan |

## Aturan pembatalan (FR-002)

Pairing dihapus bila semua berlaku:
1. `token` dan `code` ada dan cocok dengan satu perangkat.
2. `release_code` tidak kosong.
3. `now - paired_at <= 600` detik.
4. `status_seen` bernilai `false`, dan token tidak ada di `SyncState.statuses`.
5. Tidak ada ParentGrant aktif (`revoked_at_ms` kosong) dengan `parent_id` sama dengan `child_id` perangkat (ditolak 409 `parent_grant`).

Bentuk input `decide_cancel` (AMB-02): `token`, `code`, `stored_token`, `stored_code` (nilai tersimpan, pembandingan di inti; F-03), `now_secs`, `paired_at_secs` (detik, sesuai `paired_at` di pairing.rs, F-11), `status_seen`, `has_status_in_memory`, `has_active_parent_grant`. Semua tipe primitif, tanpa `ParentGrant` dari desktop.

Jawaban untuk tiap kegagalan ada di `contracts/cancel-pair.md`.

## Aturan penanda status (FR-003)

Urutan saat `/status` pertama diterima dengan token yang valid:
1. Salin daftar perangkat, set `status_seen = true` pada salinan.
2. Simpan salinan ke `paired-devices.json`.
3. Bila berhasil, ganti daftar di memori dan catat status. Jawab 200.
4. Bila gagal, memori tidak berubah. Jawab 500 `status_not_saved`.

Di luar spec ini: `RemoteFrame` dan `reason` (spec 046).

Perbandingan `child_id` memakai `identity()` dengan fallback token untuk perangkat lama tanpa `child_id` (F-12).
