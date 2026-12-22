# Contract: Node Tailscale di Agen Android

## Permukaan shim Go (`Tsnetshim`)

```text
setNetworkUp(up: Boolean)                  // selalu dipanggil sebelum start
start(dir, authKey, hostname, controlUrl): Long   // 0 bila gagal
status(handle): String                     // "off" atau ringkasan tanpa rahasia
probe(handle, address): String?            // alamat peer, null bila gagal
get(handle, url): String
post(handle, url, body, contentType): String
stop(handle)
```

Jaminan:

- `start` tidak pernah mencatat `authKey`.
- `status` hanya berisi keadaan backend dan alamat tailnet.
- Node berjalan dalam proses aplikasi dengan fake TUN; tidak memanggil `VpnService`.
- `controlUrl` kosong berarti memakai server koordinasi Tailscale pihak ketiga.

## Pembungkus Kotlin (`RemoteNode`)

```text
start(context, authKey, hostname, controlUrl = ""): Boolean
stop()
status(): String
probe(address): String?
clear(context)
hasState(context): Boolean
```

Jaminan:

- `start` idempoten selama handle aktif.
- `clear` menghapus direktori state node.
- Hostname perangkat stabil dan tidak memuat data pribadi.

## Supervisor (`RemoteSupervisor`)

```text
tick(enabled, urgent, online, nodeRunning): Action
lanSucceeded() / lanFailed()
remoteTrafficOk()
onStartResult(started)
reset()
```

Jaminan:

- Murni: tanpa tipe Android dan dengan jam yang disuntikkan.
- Hysteresis dua kegagalan; idle 5 menit; backoff 30/60/300 detik.
- `enabled=false` atau `online=false` menghasilkan `STOP` bila node menyala.

## Alur sinkronisasi (`SyncClient`)

1. Baca `token`, `host`, `port`, `pin`, `remote_host`, kunci/state node.
2. Bila pin tidak valid: jangan hubungi host mana pun.
3. Coba LAN bila konfigurasi lengkap. Tarik aturan lebih dulu, lalu kirim status.
4. Laporkan hasil LAN ke supervisor, hitung kebutuhan mendesak, jalankan `tick`.
5. Bila `START`: `RemoteNode.start`; bila berhasil, buang auth key.
6. Bila LAN gagal dan node menyala: ulangi tarik aturan dan kirim status ke `remote_host`, port yang sama, pin yang sama.
7. Saat `STOP`: `RemoteNode.stop()`.
8. Saat unpair: `RemoteNode.clear`, `RemoteKeyStore.clear`, hapus preferensi jarak jauh.

## Uji yang diharapkan

- Unit JVM: semua transisi supervisor (hysteresis, urgent, idle, offline, backoff).
- Unit Rust dashboard: konfigurasi remote tulis-saja dan hapus.
- Perangkat: join tailnet nyata, sinkronisasi di luar LAN, dan berhenti setelah idle.
