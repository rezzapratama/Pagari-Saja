# Data Model: Polish UI/UX Android Pagari Saja

Tidak ada model data persisten baru. Semua state berikut sementara di memori atau `savedInstanceState`.

## State Sementara Layar

| Entitas | Field | Sumber | Aturan |
|---|---|---|---|
| PairingDraft | host, port, code, deviceName, lanExpanded | Input pengguna | `MainActivity` mempertahankan isian saat rotasi. Aktivitas tidak menulis ke preferensi sampai pairing berhasil. |
| ReportDraftView | observed, expected, steps, kind, impact, excludedDiagnostics | Input pengguna | `EditText` memulihkan teks dari ID stabil; `ReportActivity` memulihkan `excludedDiagnostics` dari Bundle. Perubahan membatalkan pratinjau. |
| FocusView | remainingMs, endTime, message | `FocusStore` dan helper Rust | `BlockActivity` menghitung ulang tiap tick. Aktivitas tidak menyimpannya di Bundle. |
| QrRecovery | retryVisible, message | Status izin/kamera | Tampil saat ditolak/gagal; manual selalu tersedia. |
| PermissionList | orderedCapabilities, nextCapability | `PermissionCatalog` | Urutan: INACTIVE, ACTIVE, UNSUPPORTED. |

## Aturan Validasi

- Pengguna wajib mengisi host, port, kode, dan nama. Port harus 1–65535. Kode harus enam digit. Nama 1–64 karakter.
- `MainActivity` mengosongkan error field saat pengguna mengubah input terkait.
- `ReportActivity` mengecualikan diagnostik yang dilepas dari laporan.
- `BlockActivity` menutup layar saat sisa waktu fokus nol.

## State Transisi

```text
Pairing EDIT -> SUBMIT_INVALID -> EDIT (error field + status)
Pairing EDIT -> SUBMIT_VALID -> WAITING -> PAIRED / FAILED
Laporan EDIT -> PREVIEW_OK -> EDIT (preview invalid)
Laporan EDIT -> PREVIEW_ERROR -> EDIT (error cleared)
QR REQUESTING -> GRANTED -> SCANNING -> RESULT
QR REQUESTING -> DENIED -> RETRY | MANUAL
```

## Perubahan Persisten

Tidak ada. Preferensi pairing, fokus, aturan, dan diagnostik yang sudah ada tidak berubah formatnya.
