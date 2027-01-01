# Research: Jalur Koneksi Cerdas (036)

Ringkasan keputusan ada di `plan.md` (Phase 0). Dokumen ini mencatat bukti dari kode `main`.

## Bukti dari kode

- `code/opg-net/src/mdns.rs`: `advertise`, `browse`, `DiscoveredPeer` sudah ada. Penemuan dasbor sudah berjalan sebagian.
- `code/opg-net/src/tcp.rs`: `connect` memakai `ToSocketAddrs`. Batas waktu koneksi belum diatur di fungsi ini; perlu ditambah.
- `code/desktop-dashboard/src-tauri/src/pairing.rs` (`handle_pair`, sekitar baris 611 sampai 724): `remote_host` dan `remote_authkey` hanya diisi bila `remote.json` ada.
- `code/android-agent/.../sync/RemoteSupervisor.kt` (dipanggil dari `SyncClient.kt`): memakai LAN lalu remote, belum ada pemantauan perubahan jaringan.

## Pertanyaan yang diselesaikan

- Batas waktu koneksi LAN: belum ada nilai di kode. Nilainya 3 detik per percobaan, dari klarifikasi spec 2026-12-29, bukan dari tugas.
- Apakah Android perlu diubah: hanya peristiwa jaringan. Logika pemilihan tetap di Rust.

## Risiko terbuka

- Diagnosis TCP antar-perangkat di perangkat Android fisik belum selesai. SC-005 tidak bisa dibuktikan sebelum itu.

## Sertifikat dasbor dan batas pin (C3, C1 pending)

- **Keputusan (C3, opsi C):** identitas dasbor dibuktikan hanya oleh pin TLS (`cert_pin`). ID dari mDNS tidak dipakai. Alasan: `cert.rs` membuat sertifikat sekali dan memakainya terus (`load_or_generate`), sehingga pin yang cocok sudah membuktikan identitas, sedangkan ID mDNS bisa ditiru siapa pun di jaringan.
- **Batas yang ditemukan:** sertifikat dibuat ulang bila berkas cert atau key hilang atau tidak bisa dibaca, dan bila penyimpanan gagal (`cert.rs` baris 25 sampai 45). Dalam kasus itu pin lama tidak cocok.
- **Aturan yang berlaku:** HP tidak pernah menerima pin baru secara otomatis. Jalannya hanya pairing ulang oleh orang tua. Pesan "sertifikat dasbor tidak cocok, pasangkan ulang bila dasbor baru dipasang ulang" tampil di baris status HP untuk host tersimpan saja, tanpa layar baru. Peristiwanya dicatat di log tanpa nilai pin. Kandidat mDNS yang tidak cocok diabaikan.
- **Di luar 036:** kegagalan menyimpan cert di dasbor dicatat sebagai temuan terpisah.

## Tailscale saat LAN gagal (C1, diputuskan)

- **Keputusan (Rezza, 2027-01-01, id cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco, jawaban atas cmsg_016kTmogb9rJ9QiMZT9oyoNKApZNYYYPJVYWV6WadpCqDE, opsi A):** HP boleh memakai Tailscale setiap kali sambungan langsung gagal, termasuk di Wi-Fi yang sama. Ini pengecualian Prinsip II khusus spec 036, bukan perubahan konstitusi.
- **Alasan:** tanpa izin lokasi HP tidak bisa memastikan apakah jaringannya sama, sehingga pembatasan ke jaringan berbeda (opsi B) bisa salah menilai dan menghentikan sinkron saat Wi-Fi bermasalah.
- **Batas:** sambungan langsung dicoba lebih dulu, isi data tetap ciphertext, dan Tailscale tetap mati sampai orang tua mengaktifkannya (FR-016).
