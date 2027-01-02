# Data Model: 045

## PairedDevice (bertambah satu field)

| Field | Tipe | Catatan |
|-------|------|---------|
| token | String | sudah ada |
| child_id | `Option<String>`, dengan `#[serde(default)]` | sudah ada (identitas anak; `code/desktop-dashboard/src-tauri/src/pairing.rs` baris 23). Perangkat lama tanpa field ini memakai token lewat `identity()` (F-12) |
| release_code | String | ada di main sejak pairing baru membuat kode (`serde(default)`). Pairing lama yang dibuat sebelum kode ada dibaca sebagai string kosong, sehingga pembatalannya ditolak (I2, T028) |
| paired_at | u64, satuan detik epoch | sudah ada (nama di kode, `code/desktop-dashboard/src-tauri/src/pairing.rs` baris 19) |
| status_seen | `Option<bool>`, dengan `#[serde(default)]` eksplisit | `Some(false)` untuk pairing baru. `None` bila field tidak ada di berkas (pairing tanpa kolom, atau berkas yang disimpan ulang dashboard lama). `None` diperlakukan sudah pernah melapor. `Some(true)` saat `/status` pertama berhasil disimpan (H1) |

## Aturan pembatalan (FR-002)

Pairing dihapus bila semua berlaku:
1. `token` dan `code` ada dan cocok dengan satu perangkat.
2. `release_code` tidak kosong.
3. `now_secs - paired_at <= 600` (satuan detik).
4. `status_seen` bernilai `Some(false)`, dan token tidak ada di `SyncState.statuses`. `None` ditolak 409 `too_old` (H1).
5. Tidak ada ParentGrant aktif (`revoked_at_ms`, satuan milidetik, kosong) dengan `parent_id` sama dengan `child_id` perangkat (ditolak 409 `parent_grant`).

Fungsi murni `cancel_transition` (`opg-core`, Prinsip I). Langkah 0 (lockout) diputuskan inti: fungsi ini menghasilkan `CancelError::Locked`, dan adaptor hanya memberi waktu sekarang dan memetakan varian itu ke jawaban 429 (U1, A1 2027-01-02). Masukan: `state` berisi daftar perangkat (`token`, `release_code`, `paired_at`, `status_seen`, `child_id`), daftar token yang sudah menerima status di memori, dan daftar `GrantView` (`parent_id`, `revoked`); `req` berisi `token`, `code`, dan `now_secs`. Keluaran: `Result<CancelResult, CancelError>`. `CancelResult` berisi `devices` (keadaan baru tanpa perangkat yang dibatalkan), `removed_token`, dan `steps` (daftar langkah berurutan). `CancelError` memakai `thiserror::Error` dengan varian `Unauthorized`, `TooOld`, `ParentGrant`, dan `Locked` (M-1, kunci 429 dari T044).
Pencocokan `parent_id` dengan `child_id` dilakukan di inti lewat `identity()`: `child_id` bila tidak kosong, selain itu token (perangkat lama tanpa `child_id`, F-12). Tidak ada tipe desktop yang masuk inti.

Jawaban untuk tiap kegagalan ada di `contracts/cancel-pair.md`.

Galat penyimpanan `cancel_not_saved` (500) tidak ada di inti: inti tidak melakukan I/O (Prinsip I). Adaptor dashboard memetakannya setelah penulisan berkas gagal, dengan body JSON sesuai kontrak (L5, C2, 2027-01-01).

## Aturan penanda status (FR-003)

`None` (field tidak ada di berkas): permintaan `/status` yang berhasil menulis `Some(true)` setelah status tersimpan (A2, 2027-01-02). Untuk pembatalan, `None` tetap diperlakukan sudah pernah melapor (M5, 2027-01-01).

Urutan saat `/status` pertama diterima dengan token yang valid:
1. Salin daftar perangkat, set `status_seen = true` pada salinan.
2. Simpan salinan ke `paired-devices.json`.
3. Bila berhasil, ganti daftar di memori dan catat status. Jawab 200.
4. Bila gagal, memori tidak berubah. Jawab 500 `status_not_saved`.

Di luar spec ini: `RemoteFrame` dan `reason` (spec 046).

Perbandingan `child_id` memakai `identity()` dengan fallback token untuk perangkat lama tanpa `child_id` (F-12).

## Fungsi murni penanda status (Prinsip I)

`status_seen_transition(devices, token) -> Option<Vec<DeviceState>>` di `opg-core`: mengembalikan salinan daftar dengan `status_seen = true` untuk token itu, atau `None` bila token tidak ditemukan. Adaptor menyimpan salinan itu, lalu mengganti memori. Tidak ada penulisan di dalam fungsi.
