# Data Model: Perbaikan Layar Blokir Fokus yang Tertinggal

Tidak ada skema baru. Model ini menjelaskan entitas yang sudah ada dan aturan siklus hidup layar.

## Sesi fokus

Sumber kebenaran aturan tetap fitur 022.

| Field | Tipe | Aturan |
|---|---|---|
| `started_at_ms` | u64 | Waktu dinding mulai. |
| `ends_at_ms` | u64 | Waktu dinding berakhir. |
| `duration_ms` | u64 | Durasi sesi. |
| `blocked_packages` | List<String> | Paket yang diblokir. Daftar kosong berarti semua paket sesuai inti. |

Salinan perangkat di `FocusStore` tetap memuat `started_elapsed_ms`, `reminder_sent`, dan `last_status`.

## Layar blokir fokus

| Field | Tipe | Aturan |
|---|---|---|
| `reason` | String | Bernilai `focus` untuk aturan siklus hidup ini. |
| `packageName` | String | Paket aplikasi yang memicu blokir. Kosong hanya untuk alasan sistem. |
| Sesi acuan | Tersimpan di preferensi | Layar memakai sesi aktif dari `FocusStore`. |
| Timer | Main looper | Dijadwalkan pada sisa waktu sesi. Dibatalkan saat layar ditutup. |

### Siklus hidup

```
dibuat --fokus aktif--> tampil --sesi habis/dihapus/diganti--> menutup
                         |--Back/Home--> HOME + menutup
                         |--ditinggalkan (noHistory)--> selesai
```

### Invarian

- Layar tidak boleh tampil bila sesi fokus tidak ada atau sisa waktu nol.
- Layar yang sudah menutup tidak boleh muncul kembali dari task aplikasi utama.
- Layar yang ditinggalkan anak harus selesai dan tidak tinggal di task mana pun.
- Back pada layar aktif selalu menuju HOME dan tidak membuka aplikasi di belakangnya.
- Perubahan ini tidak mengubah sesi fokus, aturan, atau format penyimpanan.
