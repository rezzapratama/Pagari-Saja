# Research: Jalur Koneksi Cerdas (036)

Ringkasan keputusan ada di `plan.md` (Phase 0). Dokumen ini mencatat bukti dari kode `main`.

## Bukti dari kode

- `code/opg-net/src/mdns.rs`: `advertise`, `browse`, `DiscoveredPeer` sudah ada. Penemuan dasbor sudah berjalan sebagian.
- `code/opg-net/src/tcp.rs`: `connect` memakai `ToSocketAddrs`. Batas waktu koneksi belum diatur di fungsi ini; perlu ditambah.
- `code/desktop-dashboard/src-tauri/src/pairing.rs` (`handle_pair`, sekitar baris 611 sampai 724): `remote_host` dan `remote_authkey` hanya diisi bila `remote.json` ada.
- `code/android-agent/.../sync/SyncClient.kt` (sekitar 149 sampai 205): `RemoteSupervisor` memakai LAN lalu remote, belum ada pemantauan perubahan jaringan.

## Pertanyaan yang diselesaikan

- Batas waktu koneksi LAN: belum ada nilai di kode. Nilainya 3 detik per percobaan, dari klarifikasi spec 2026-12-29, bukan dari tugas.
- Apakah Android perlu diubah: hanya peristiwa jaringan. Logika pemilihan tetap di Rust.

## Risiko terbuka

- Diagnosis TCP antar-perangkat di perangkat Android fisik belum selesai. SC-005 tidak bisa dibuktikan sebelum itu.
