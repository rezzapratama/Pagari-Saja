# Data Model: Focus Mode dan Pengingat 5 Menit

## FocusSession (aturan bersama)

Field aditif pada `FamilyRules`. Bentuk JSON ada di [contracts/focus-session.md](contracts/focus-session.md).

| Field | Tipe | Aturan |
|---|---|---|
| `started_at_ms` | u64 | Waktu dinding mulai, epoch milidetik. |
| `ends_at_ms` | u64 | Waktu dinding berakhir. Wajib `> started_at_ms`. |
| `duration_ms` | u64 | Durasi yang dipilih. 5 menit sampai 120 menit. |
| `blocked_packages` | Vec<String> | Paket yang diblokir. Kosong berarti semua aplikasi hiburan sesuai kebijakan bawaan. |

Validasi:

- `duration_ms` antara 300.000 dan 7.200.000.
- `ends_at_ms - started_at_ms` mendekati `duration_ms` (toleransi 5 detik untuk jam perangkat).
- Nama paket tidak kosong dan tidak memuat karakter di luar `[A-Za-z0-9._]`.
- Sesi tidak sah ditolak dengan galat domain `PolicyError::InvalidFocus`; aturan lama tetap utuh.

## Status sesi

```
tidak ada  --start-->  berjalan  --durasi habis-->  selesai
                         |  --orang tua hentikan-->  dihentikan
                         |  --sesi baru-------------->  diganti
                         |  --ponsel offline saat mulai--> menunggu
```

- `menunggu`: sesi diterima dashboard tetapi belum sampai ke ponsel. Waktu berakhir belum berjalan.
- `berjalan`: ponsel menerima sesi. Bila tiba lebih dari satu menit setelah waktu mulai (offline), waktu berakhir ditambatkan ke waktu tiba ditambah durasi, sehingga anak mendapat durasi penuh. Selain itu waktu berakhir dashboard dipakai.
- `selesai`, `dihentikan`, `diganti`: status akhir, dicatat di riwayat.

Bila ponsel offline lebih lama dari durasi, sesi dianggap selesai saat tersambung dan tidak diterapkan.

## FocusState (ponsel)

Disimpan di preferensi perangkat yang ada.

| Field | Tipe | Aturan |
|---|---|---|
| `ends_at_ms` | long | Salinan waktu berakhir dari aturan. |
| `duration_ms` | long | Salinan durasi. |
| `started_elapsed_ms` | long | Jam monoton saat diterima, untuk batas atas sisa waktu. |
| `blocked_packages` | Set<String> | Salinan paket sesi. |
| `reminder_sent` | bool | Benar setelah notifikasi lima menit terkirim. |
| `last_status` | String | `waiting`, `running`, `finished`, `stopped`, atau `replaced`, untuk tampilan. |

Sisa waktu (`remaining_ms`) = `min(ends_at_ms - now, duration_ms - (elapsed_now - started_elapsed_ms))`, minimal 0.

## Riwayat sesi (dashboard)

| Field | Tipe | Aturan |
|---|---|---|
| `device_token` | String | Ponsel tujuan. |
| `started_at_ms` | u64 | Waktu mulai. |
| `ended_at_ms` | u64 | Waktu berakhir atau dihentikan. |
| `status` | String | `selesai`, `dihentikan`, `diganti`. |

Riwayat tidak memuat nama aplikasi lain yang dibuka anak.
