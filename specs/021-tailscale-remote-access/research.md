# Research: Akses Jarak Jauh Tailscale

## 1. Menyematkan node di aplikasi, bukan aplikasi terpisah

- **Decision**: Pakai `tailscale.com/tsnet` yang sudah dipatch di `code/remote/tsnetshim`, dijalankan di proses agen Android.
- **Rationale**: tsnet menjalankan wireguard-go, magicsock, netstack, control client, dan MagicDNS dalam proses. Fake TUN berarti tidak mengambil slot `VpnService`, sehingga filter web tetap berjalan. Ini juga menghindari aplikasi Tailscale terpisah di ponsel.
- **Alternatives considered**: Aplikasi Tailscale resmi (ditolak: butuh app lain dan slot VPN); VPN sistem (ditolak: konflik dengan filter web); relay sendiri (ditolak: butuh server developer).

## 2. Batasan sandbox Android

- **Decision**: Pertahankan patch `netmon.NewStatic()` dan pengaturan `TMPDIR` serta `TS_ASSUME_NETWORK_UP_FOR_TEST`; agen memanggil `SetNetworkUp` sebelum start.
- **Rationale**: Android memblokir netlink, tidak punya `/tmp` yang dapat ditulis, dan state netmon statis terlihat offline. Tanpa patch, `tsnet.Up` gagal atau tertahan.
- **Alternatives considered**: Memakai `netmon` asli (gagal di sandbox); membiarkan default up (salah saat offline).

## 3. Kapan node menyala

- **Decision**: Hysteresis dua kegagalan LAN, pemicu mendesak (SOS, peringatan kata kunci, permintaan pengecualian), idle 5 menit, dan backoff start gagal 30/60/300 detik. Keputusan ada di `RemoteSupervisor`, murni dan teruji JVM.
- **Rationale**: Node yang selalu menyala menghabiskan baterai; satu paket hilang tidak boleh membangunkan radio. Backoff mencegah loop saat tailnet tidak terjangkau.
- **Alternatives considered**: Selalu menyala (boros); hanya manual (tidak menolong saat darurat); tanpa backoff (loop).

## 4. Penyimpanan auth key

- **Decision**: AES-GCM dengan kunci Android Keystore; berkas di `noBackupFilesDir`; kunci dibuang setelah join pertama.
- **Rationale**: Auth key membuka seluruh tailnet. State node yang sudah bergabung dapat mengautentikasi sendiri, jadi menyimpan kunci lebih lama hanya menambah risiko.
- **Alternatives considered**: SharedPreferences polos (ditolak: bocor di backup/root); menyimpan kunci selamanya (tidak perlu).

## 5. Alamat dashboard dan kepercayaan

- **Decision**: Host jarak jauh adalah alamat dashboard di tailnet; port sama dengan pairing; TLS tetap dengan sertifikat yang di-pin saat pairing. Token perangkat tetap wajib.
- **Rationale**: Tailnet hanya mengubah jalur jaringan. Membuat skema kepercayaan baru akan melemahkan pin yang sudah ada.
- **Alternatives considered**: Tanpa pin karena tailnet "sudah aman" (ditolak: tailnet bukan pengganti autentikasi dashboard); alamat IP saja (ditolak: rapuh saat alamat berubah).

## 6. Konfigurasi dashboard

- **Decision**: `set_remote_config(host, auth_key)`: host kosong menghapus konfigurasi; kunci kosong mempertahankan kunci tersimpan. UI menampilkan host dan status "kunci tersimpan", tidak pernah kunci.
- **Rationale**: Kunci bersifat tulis-saja, dan mengganti host tidak boleh memaksa orang tua membuat kunci baru.
- **Alternatives considered**: Menampilkan kunci (ditolak: rahasia); mewajibkan ulang kunci setiap simpan (mengganggu).

## 7. Cakupan platform

- **Decision**: Android saja. Agen iOS tetap LAN-only.
- **Rationale**: Agen iOS masih awal (tanpa penegakan) dan belum punya jalur jarak jauh. Menambah tsnet di iOS menambah permukaan baru tanpa manfaat sekarang.
- **Alternatives considered**: iOS sekarang juga (ditunda sampai agen iOS dewasa).
