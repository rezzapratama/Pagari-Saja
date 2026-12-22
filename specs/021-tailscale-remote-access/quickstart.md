# Quickstart: Akses Jarak Jauh Tailscale

## Prasyarat

- Perangkat Android (minSdk 26) dengan agen Pagari terpasang dan sudah dipasangkan ke dashboard.
- Dashboard desktop Pagari berjalan di komputer yang punya aplikasi Tailscale resmi dan sudah login.
- Tailnet dengan ACL dari [docs/tailscale-acl.md](../../docs/tailscale-acl.md), termasuk tag `tag:pagari-phone` dan `tag:pagari-dashboard`.
- Auth key Tailscale bertag `tag:pagari-phone`.

## 1. Uji otomatis (tanpa perangkat)

```bash
# Supervisor dan unit Android
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest

# APK debug (gerbang Android wajib konstitusi VI)
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug

# Dashboard Rust
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml

# UI dashboard
cd code/desktop-dashboard && npm test
```

Hasil yang diharapkan: semua lulus, termasuk uji supervisor untuk hysteresis, urgent, idle, offline, dan backoff. Hasil 2026-12-22: `testDebugUnitTest` lulus (`RemotePathTest` 5, `RemoteSupervisorTest` 14) dan `assembleDebug` BUILD SUCCESSFUL.

## 2. Siapkan dashboard

1. Catat alamat tailnet komputer dashboard (`tailscale ip -4` atau nama MagicDNS).
2. Buka bagian koneksi di dashboard Pagari.
3. Isi **Host jarak jauh** dengan alamat itu dan **Auth key** dengan kunci Tailscale.
4. Simpan. Panel harus menampilkan host dan "kunci tersimpan".
5. Buka form lagi: kolom kunci harus kosong dengan placeholder "tersimpan".
6. Ukur waktu dari membuka form sampai sinkronisasi jarak jauh pertama berhasil. Target SC-001: kurang dari dua menit.

## 3. Uji jalur jarak jauh

1. Pastikan ponsel dan dashboard tidak berada di LAN yang sama (misalnya ponsel memakai data seluler).
2. Biarkan ponsel mencoba sinkronisasi dua kali (atau kirim SOS uji).
3. Periksa dashboard menerima status dan ponsel menerima aturan.
4. Periksa logcat: tidak ada auth key, ada pesan node up.
5. Diamkan lebih dari 5 menit tanpa aktivitas: node harus berhenti.

## 4. Uji keamanan

1. Hapus pin sertifikat di ponsel (atau pasangkan ulang tanpa pin): sinkronisasi harus ditolak, termasuk lewat tailnet.
2. Di dashboard, kosongkan host lalu simpan: konfigurasi jarak jauh terhapus.
3. Lepas pasangan ponsel dari dashboard: direktori `remote-node` dan berkas `remote-authkey` harus kosong.
4. Catatan migrasi: salinan lama `remote_authkey` di SharedPreferences hanya ada selama migrasi ke Keystore belum berhasil. Setelah berhasil, salinan itu dihapus. Bila Keystore rusak, pasangkan ulang ponsel.

## 5. Uji gagal

1. Masukkan auth key yang salah: node gagal start, tidak ada loop cepat; percobaan berikutnya menunggu 30 detik.
2. Matikan Tailscale di dashboard: ponsel tetap di LAN, tidak crash.
3. Matikan jaringan ponsel: node berhenti, tidak ada percobaan tanpa koneksi.

## Rujukan

- Data dan aturan state: [data-model.md](data-model.md)
- Kontrak konfigurasi dashboard: [contracts/remote-config.md](contracts/remote-config.md)
- Kontrak node dan supervisor: [contracts/remote-node.md](contracts/remote-node.md)

## Hasil audit log (2026-12-22)

Pencarian `Log.*authKey`, `Log.*auth_key`, `Log.*remoteKey`, dan `println.*authKey` di `code/android-agent`, `code/remote/tsnetshim`, dan `code/desktop-dashboard/src-tauri/src` tidak menemukan pemakaian. Kunci tidak masuk log.
