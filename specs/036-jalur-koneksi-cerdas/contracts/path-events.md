# Kontrak: Keputusan dan Peristiwa Jalur (036)

Aditif terhadap protokol. Versi protokol tidak berubah (FR-009).

Pembagian peran (keputusan koordinator, 2026-12-29):
- **Rust** (`code/opg-net/src/path.rs`, dipanggil lewat `opg-core`) memutuskan jalur, jeda, dan alasan.
- **Android** (`SyncClient.kt`) menyediakan keadaan jaringan dan menjalankan koneksi. Koneksi Tailscale dijalankan oleh shim `tsnetshim` yang sudah ada.
- Rust tidak pernah membuka koneksi Tailscale sendiri. Rust hanya membaca status shim lewat keadaan yang dikirim Android.

## 1. Masukan: keadaan jalur (Android ke Rust)

Dikirim setiap kali Android memanggil `choose_path` (saat sinkron dimulai, dan saat peristiwa jaringan diterima).

| Field | Tipe | Keterangan |
|---|---|---|
| `lan_reachable` | bool | Apakah alamat LAN dasbor (dari penemuan atau `last_ip`) bisa dijangkau menurut percobaan terakhir. |
| `tailnet_state` | enum | `up` (shim tersambung), `not_ready` (belum punya kunci atau belum berjalan), `down` (sambungan putus). |
| `network_epoch` | u64 | Nomor urut peristiwa jaringan dari sistem. Bertambah setiap ada perubahan. Tidak berisi nama Wi-Fi atau IP. |
| `last_choice_at_ms` | u64 | Waktu pilihan terakhir (dalam milidetik monotonik). Dipakai untuk jarak minimum 10 detik. |
| `attempts_done` | u8 | Jumlah percobaan LAN yang sudah dilakukan dalam siklus ini (0 sampai 3). |

Shim tidak melaporkan kunci atau token. `tailnet_state` hanya status.

## 2. Keluaran: keputusan (Rust ke Android)

| Field | Tipe | Keterangan |
|---|---|---|
| `kind` | enum | `lan` (pakai LAN), `retry_lan` (coba LAN lagi setelah `retry_after_ms`), `tailscale`, atau `offline`. |
| `reason` | string tetap | Lihat daftar kode di bawah. |
| `retry_after_ms` | u32 | Jeda sebelum percobaan berikutnya: 2000, 5000, atau 10000. `0` bila keputusan final untuk siklus ini. |
| `connect_timeout_ms` | u32 | Selalu 3000. Ditetapkan di Rust agar satu sumber. |
| `cid` | string 16 karakter | Correlation ID pemilihan ini. |

Aturan keputusan:
1. Bila `attempts_done` < 3 dan `lan_reachable` = `false`: keluarkan `kind = retry_lan` dengan `retry_after_ms` sesuai jeda berikutnya (2000, 5000, 10000). Kode `jalur.coba_ulang`.
2. Bila `attempts_done` = 3 dan `tailnet_state` = `up`: `kind = tailscale`, `reason = tailscale_selected`.
3. Bila `attempts_done` = 3 dan `tailnet_state` bukan `up`: `kind = offline`, `reason = no_tailscale`. Tailnet `up` tidak pernah menghasilkan offline, karena keputusannya `tailscale`. Kode `lan_refused` dan `lan_timeout` hanya dipakai sebagai detail percobaan LAN di log (`jalur.coba_ulang`), bukan sebagai alasan `jalur.offline`.
4. Bila `lan_reachable` = `true`: `kind = lan`, `retry_after_ms = 0`, `reason = lan_selected`.
5. Bila `now - last_choice_at_ms` < 10000 dan `kind` berbeda dari pilihan terakhir: pertahankan pilihan lama, catat `jalur.pindah_jaringan` dengan `result=deferred`.

## 3. Perilaku shim Tailscale

- `tailnet_state = not_ready`: keputusan Rust tidak pernah memilih `tailscale`. Alasan `no_tailscale`. Sinkron LAN tidak berubah (FR-012).
- Shim gagal berjalan atau putus di tengah: Android melaporkan `down`. Pilihan berikutnya memakai `no_tailscale`. Kebijakan tersimpan tidak dihapus (FR-010).
- Android tidak menggugurkan sinkron LAN yang sedang berjalan karena shim gagal.

## 4. Kode alasan (tetap)

| Kode | Arti | Dipakai oleh |
|---|---|---|
| `lan_selected` | LAN bisa dijangkau | keputusan `lan` |
| `lan_refused` | LAN menolak koneksi | `jalur.offline` |
| `lan_timeout` | LAN tidak menjawab dalam 3 detik | `jalur.offline` |
| `tailscale_selected` | LAN gagal tiga kali, Tailscale aktif | keputusan `tailscale` |
| `no_tailscale` | Shim belum siap, putus, atau kunci sekali pakai ditolak (FR-013) | `jalur.offline` |
| `deferred_min_gap` | Pindah ditunda karena jarak 10 detik | `jalur.pindah_jaringan` |
| `remote_config_absent` | Pairing tanpa `remote.json` | respons pairing |

Pesan tetap FR-013 (kunci Tailscale ditolak), tampil sebagai baris peringatan di daftar status per perangkat dasbor, tanpa layar baru:

> Kunci Tailscale ditolak. Buat kunci baru di konsol Tailscale, lalu pasang ulang dari dasbor.

Teks ini tidak diterjemahkan lewat sumber lain dan tidak memuat IP, token, atau nama Wi-Fi.

## 5. Respons pairing (penambahan aditif)

- `remote_carried`: boolean. `false` bila `remote.json` tidak ada di profil dasbor.
- `remote_missing_reason`: string tetap, `remote_config_absent`. Hanya ada bila `remote_carried` = `false`.

Klien lama mengabaikan field ini. Klien tanpa field dianggap `remote_carried` = `true`.

## 6. Baris log (wajib)

Format: `cid=<id> event=<nama> result=<kode> komponen=<rust|tauri|android>`

Nama peristiwa tetap:
- `jalur.pilih` (result: `lan` | `tailscale`)
- `jalur.coba_ulang` (result: `attempt_1` | `attempt_2` | `attempt_3`)
- `jalur.offline` (result: `no_tailscale`)
- `jalur.pindah_jaringan` (result: `reselected` | `deferred`)
- `pairing.remote_hilang` (result: `confirm_required` | `confirmed`)

Setiap pergantian jalur menghasilkan tepat satu baris `jalur.pilih` atau `jalur.offline` (SC-003).

Larangan: token, `remote_authkey`, PIN, kode pairing, nama Wi-Fi, dan data anak tidak boleh muncul di baris log (FR-008, konsisten dengan 045).

## 7. Kode galat seragam

Galat jalur memakai nilai tetap di atas. Tidak ada teks bebas di kontrak. Galat tak dikenal dicatat sebagai `jalur.offline` dengan `result=unknown` dan detail hanya di log lokal, tanpa data sensitif.
