# Data Model: Akses Jarak Jauh Tailscale

## RemoteConfig (dashboard)

Konfigurasi per dashboard yang dikirim ke ponsel saat pairing atau pembaruan berikutnya.

| Field | Tipe | Aturan |
|---|---|---|
| `host` | string | Wajib bila aktif. Alamat dashboard di tailnet (IP tailnet atau nama MagicDNS), tanpa skema. Spasi dipangkas. Host kosong menghapus konfigurasi. |
| `auth_key` | string | Rahasia tulis-saja. Kosong saat simpan berarti pertahankan nilai lama. Tidak pernah dikembalikan ke UI. |

Turunan: `remote_has_key: bool` = `auth_key` tidak kosong. Disimpan di berkas data dashboard (`remote.json` lewat `persist`).

Transisi:

- `set(host, "")` → simpan host baru, kunci lama tetap.
- `set(host, key)` → simpan keduanya.
- `set("", *)` → hapus seluruh konfigurasi.
- Pairing/undangan → konfigurasi ikut dikirim ke ponsel.

## StoredRemoteKey (ponsel)

| Field | Tipe | Aturan |
|---|---|---|
| `iv` | 12 byte | IV AES-GCM acak per penulisan. |
| `ciphertext` | byte[] | Auth key UTF-8 terenkripsi. |

- Lokasi: berkas `remote-authkey` di `noBackupFilesDir`.
- Kunci pembungkus: alias Keystore `pagari-remote-authkey`, tidak pernah keluar Keystore.
- Umur: sampai join pertama berhasil, lalu dihapus (`discardKey`). Dihapus juga saat unpair (`clear`).
- Kunci tidak boleh masuk log, galat, atau backup.

## NodeState (ponsel)

Direktori `noBackupFilesDir/remote-node`, dikelola tsnet.

- Berisi identitas node setelah join. Mengautentikasi koneksi berikutnya tanpa auth key.
- `hasState` = direktori tidak kosong.
- Dihapus saat unpair (`RemoteNode.clear`).

## SupervisorState (memori proses)

| Field | Tipe | Aturan |
|---|---|---|
| `isUp` | bool | Rekonsiliasi dengan status node nyata tiap tick. |
| `lanFailures` | int | Maksimum 2; reset saat LAN berhasil. |
| `retryAt` | long | Waktu earliest start berikutnya setelah gagal. |
| `backoffIndex` | int | Indeks ke `[30s, 60s, 300s]`. |
| `lastNeedAt` | long | Waktu kebutuhan terakhir; idle 5 menit. |

Aksi: `START`, `STOP`, `NONE`. Aturan:

- `enabled == false` → `STOP` bila menyala, lalu reset.
- `online == false` → `STOP` bila menyala.
- `need = urgent || lanFailures >= 2`.
- Belum menyala: `START` bila `need` dan `now >= retryAt`.
- Menyala: `STOP` bila tidak perlu dan idle ≥ 5 menit.
- Start gagal: `retryAt = now + backoff[min(backoffIndex, 2)]`, indeks naik.
- Start berhasil: indeks dan `retryAt` kembali nol.

## Preferensi ponsel (SharedPreferences)

| Kunci | Isi |
|---|---|
| `remote_host` | Host dashboard jarak jauh. |
| `remote_authkey` | Sementara: kunci dari dashboard sebelum dipindah ke Keystore, lalu dihapus. |
| `host`, `port`, `token`, `cert_pin` | Konfigurasi sinkronisasi yang sama dengan LAN. |

## Aturan validasi

- Tanpa `host` dan tanpa kunci/state node, jalur jarak jauh tidak aktif.
- Tanpa `cert_pin` valid, sinkronisasi ditolak di semua jalur.
- Host yang diisi harus dapat dipakai sebagai otoritas URL (`https://<host>:<port>`), tanpa `/`, `@`, atau spasi.
- Token perangkat tetap wajib untuk `/rules`, `/release`, dan `/status`.
