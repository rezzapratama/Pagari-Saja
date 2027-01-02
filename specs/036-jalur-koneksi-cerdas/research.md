# Research: Jalur Koneksi Cerdas (036)

Ringkasan keputusan ada di `plan.md` (Phase 0). Dokumen ini mencatat bukti dari kode `main`.

## Bukti dari kode

- `code/opg-net/src/mdns.rs`: `advertise`, `browse`, `DiscoveredPeer` sudah ada. Pengumuman dan browse sudah ada, tetapi belum dihubungkan ke jalur sinkron di HP (NsdManager).
- `code/opg-net/src/tcp.rs`: `connect` memakai `ToSocketAddrs`. Batas sambung 3000 ms belum ada di fungsi ini; hanya untuk uji loopback (T020, T026).
- `code/desktop-dashboard/src-tauri/src/pairing.rs` (`handle_pair`, sekitar baris 611 sampai 724): `remote_host` dan `remote_authkey` hanya diisi bila `remote.json` ada.
- `code/android-agent/.../sync/RemoteSupervisor.kt` (dipanggil dari `SyncClient.kt`): memakai LAN lalu remote, belum ada pemantauan perubahan jaringan.

## Pertanyaan yang diselesaikan

- Batas sambung LAN: `SyncClient.kt` memakai 5000 ms. Nilai baru 3000 ms berasal dari klarifikasi spec 2026-12-29; batas baca 5000 ms tetap dari kode.
- Apakah Android perlu diubah: ya. Android menjalankan node dan socket LAN, melaporkan keadaan, dan men-debounce peristiwa jaringan. Logika pemilihan tetap di Rust.

## Risiko terbuka

- Diagnosis TCP antar-perangkat di perangkat Android fisik belum selesai. SC-005 tidak bisa dibuktikan sebelum itu.

## Sertifikat dasbor dan batas pin (C3, C1 pending)

- **Keputusan (C3, opsi C):** identitas dasbor dibuktikan hanya oleh pin TLS (`cert_pin`). ID dari mDNS tidak dipakai. Alasan: `cert.rs` membuat sertifikat sekali dan memakainya terus (`load_or_generate`), sehingga pin yang cocok sudah membuktikan identitas, sedangkan ID mDNS bisa ditiru siapa pun di jaringan.
- **Batas yang ditemukan:** sertifikat dibuat ulang bila berkas cert atau key hilang atau tidak bisa dibaca, dan bila penyimpanan gagal (`cert.rs` baris 25 sampai 45). Dalam kasus itu pin lama tidak cocok.
- **Aturan yang berlaku:** HP tidak pernah menerima pin baru secara otomatis. Jalannya hanya pairing ulang oleh orang tua. Pesan "Sertifikat dasbor tidak cocok. Pasangkan ulang bila dasbor baru dipasang ulang." (contracts 5a) tampil di baris status HP untuk host tersimpan saja, hanya bila penemuan juga gagal, dan hilang saat sinkron berhasil (M6). Tanpa layar baru. Peristiwanya dicatat di log tanpa nilai pin. Kandidat mDNS yang tidak cocok diabaikan.
- **Di luar 036:** kegagalan menyimpan cert di dasbor dicatat sebagai temuan terpisah.

## Tailscale saat LAN gagal (C1, diputuskan)

- **Keputusan (Rezza, 2027-01-01, id cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco; diperbarui oleh kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC); id lama hanya asal; jawaban atas cmsg_016kTmogb9rJ9QiMZT9oyoNKApZNYYYPJVYWV6WadpCqDE, opsi A):** HP boleh memakai Tailscale setiap kali sambungan langsung gagal, termasuk di Wi-Fi yang sama. Ini pengecualian Prinsip II khusus spec 036, bukan perubahan konstitusi.
- **Alasan:** tanpa izin lokasi HP tidak bisa memastikan apakah jaringannya sama, sehingga pembatasan ke jaringan berbeda (opsi B) bisa salah menilai dan menghentikan sinkron saat Wi-Fi bermasalah.
- **Batas:** sambungan langsung dicoba lebih dulu, isi data tetap ciphertext, dan Tailscale aktif saat pairing dengan konfigurasi remote dan mati tanpa konfigurasi itu (FR-016, AMB-16).

## Lokasi dan data yang dikirim ke Tailscale (tsnet v1.106.6)

Sumber: repo resmi `github.com/tailscale/tailscale` tag `v1.106.6` (commit `bd219a18`), versi yang dipakai `code/remote/tsnetshim/go.mod` dan `go.sum`. Patch lokal `code/remote/tsnetshim/internal/tsnetpatch/` hanya dibandingkan dengan `tsnet/tsnet.go` di tag yang sama; pencarian `hostinfo` dan `location` di diff tidak menemukan perubahan.

Temuan (rujukan berkas di tag `v1.106.6`):
- `tailcfg/tailcfg.go:993-996`: `Hostinfo.Location` bertipe `*Location`, opsional, dan "hanya diisi bila node sendiri mendeklarasikannya".
- Tidak ada penulisan `Location` untuk node lokal di kode non-test. `ipn/ipnlocal/local.go:1706` hanya membaca `hostinfo.Location()` untuk status peer lain (`ipnstate.PeerStatus`), bukan untuk dikirim.
- `ipn/ipnlocal/local.go:3303` membangun Hostinfo lokal dengan `hostinfo.New()`, lalu `applyConfigToHostinfo` (`local.go:3936`) yang hanya mengisi `Hostname` dari konfigurasi. Hook `RegisterHostinfoNewHook` yang terdaftar (`feature/tpm`, `feature/wakeonlan`, `hostinfo/hostinfo_plan9.go`) tidak menyentuh lokasi.
- `cmd/tailscale/cli/exitnode.go:243` membuat `tailcfg.Location` hanya untuk pemilihan exit node di CLI, bukan untuk Hostinfo node.
- Hostinfo dikirim di `control/controlclient/direct.go:767` (RegisterRequest) dan `direct.go:1103` (MapRequest).

Kesimpulan: di v1.106.6 klien tidak pernah mengisi `Hostinfo.Location`. Pagari juga tidak memanggil API lokasi atau mengubah Hostinfo (`code/remote/tsnetshim/tsnetshim.go` hanya mengatur `Hostname`, `Dir`, `AuthKey`, dan log). Nama node `pagari-<id acak>` (FR-015) tidak memuat data lokasi.

Hal yang TIDAK bisa dicegah dari sisi Pagari dan tetap dinyatakan jujur:
- Layanan Tailscale bisa memperkirakan lokasi dari alamat IP publik. Ini sesuai kebijakan privasi Tailscale yang dikutip di spec.
- Log klien tidak diunggah ke log.tailscale.com karena `TS_NO_LOGS_NO_SUPPORT` (PR 167).

Temuan yang perlu dibawa ke koordinator (mengubah rancangan, belum ditangani):
- `Hostinfo.DeviceModel` ikut dikirim (`hostinfo.New()` memanggil `deviceModelCached()`). Di Linux diisi dari DMI. Untuk Android, Pagari tidak memanggil `hostinfo.SetDeviceModel`, dan sumber model Android di v1.106.6 belum diverifikasi. Model perangkat bukan lokasi, tetapi FR-015 melarang model di nama node, dan pengiriman model lewat Hostinfo belum diatur. Ditangani: tes T097 membuktikan `DeviceModel` kosong di Android. Bila ternyata tidak kosong, klaim ini dibahas ulang dengan koordinator.

## Model perangkat di Hostinfo pada build Android (tsnet v1.106.6)

Pertanyaan: dari mana `Hostinfo.DeviceModel` diisi pada build Android yang dipakai shim Pagari?

Bukti kode (tag `v1.106.6`, `bd219a18`):
- `hostinfo/hostinfo.go:65`: `DeviceModel: deviceModelCached()` di `hostinfo.New()`.
- `hostinfo/hostinfo.go:194-205`: `deviceModelCached()` memakai nilai dari `SetDeviceModel` (`hostinfo.go:192`), atau fungsi hook `deviceModel` bila terdaftar. Bila keduanya kosong, hasilnya kosong.
- `hostinfo/hostinfo_linux.go:4`: build tag `//go:build linux && !android`. Build Android (GOOS=android) dikecualikan secara eksplisit.
- `hostinfo/hostinfo_linux.go:28`: `deviceModel = deviceModelLinux` hanya ada di file itu. Pembaca model di `deviceModelLinux` (baris 55) membaca `/proc/sys/kernel/syno_hw_version` dan `/sys/firmware/devicetree/base/model`.
- Tidak ada file `hostinfo_android.go`. `hostinfo/hostinfo_uname.go` memakai build tag `linux || freebsd || openbsd || darwin`, dan hanya mengisi metadata uname, bukan model.
- Pemanggil `SetDeviceModel` di v1.106.6: tidak ada, selain definisinya.
- Pagari: `grep` pada `code/remote/tsnetshim/` dan `code/android-agent/` tidak menemukan `SetDeviceModel` atau `hostinfo.`. `internal/tsnetpatch/` juga tidak mengubahnya.
- Build Android memakai gomobile (`code/android-agent/app/build.gradle.kts:66`), yang mengompilasi dengan GOOS=android.

Kesimpulan berdasarkan kode: di build Android, `DeviceModel` kosong. Ini BELUM terbukti oleh tes. Bukti pasti memerlukan T097 dijalankan di emulator.

Catatan konstitusi: Prinsip IV (origin/main, konstitusi 2.2.0) memasukkan "model atau arsitektur perangkat" ke kategori "Informasi klien". Jadi model tidak melanggar Prinsip IV bila dikirim. FR-015 tetap berlaku untuk nama node, dan tidak terkait pengiriman model.

## Sinyal kunci ditolak (H3, T104 ditutup 2027-01-02)

Sumber: `tailscale.com v1.106.6` di cache modul Go lokal, rujukan berkas dan baris di tag yang sama.

Rantai galat dari server kontrol sampai tsnet:
- `control/controlclient/direct.go:850`: balasan `RegisterResponse` dengan `Error` menjadi `vizerror.New(resp.Error)`.
- `ipn/ipnlocal/local.go:1956-1958`: galat yang berupa `vizerror` dikirim sebagai `ipn.Notify{ErrMessage}`.
- `tsnet/tsnet.go:614-615`: `Server.Up` mengembalikan `tsnet.Up: backend: <teks server>`.
- Galat jaringan tidak dibungkus `vizerror`, sehingga berakhir sebagai batas waktu (`tsnet.Up: context deadline exceeded`).
- Pembatasan laju (HTTP 429, `direct.go:633`, `direct.go:834`): dibungkus `vizerror` dengan teks "node registration rate limited; will retry after ...". Teks ini dikecualikan.

Bukti dengan server kontrol tiruan (`tstest/integration/testcontrol`, `RequireAuthKey`, `direct` tidak diubah), dijalankan lewat `tsnetpatch.Server.Up` di mesin ini:
- Auth key salah: galat `tsnet.Up: backend: invalid authkey`, selesai dalam 0,13 detik.
- Server tidak terjangkau (`http://127.0.0.1:1`): galat `tsnet.Up: context deadline exceeded` setelah batas waktu 20 detik. Tidak ada prefiks `backend:`.

Kesimpulan:
- Penolakan dari server bisa dibedakan dari gagal jaringan lewat prefiks `tsnet.Up: backend:` dan tidak adanya batas waktu.
- Aturan untuk `key_rejected` (U8, keputusan koordinator): hanya teks `invalid authkey` yang menjadi `key_rejected` (A1, keputusan koordinator 2027-01-02). `authkey expired`, `authkey revoked`, dan `rate limited` menjadi `no_tailscale`, dan kunci tetap disimpan. Status bertahan sampai kunci baru atau node up, dan kunci dibuang (FR-020).
- Belum terbukti: teks lain yang mungkin dikirim sebagai `ErrMessage` yang bukan soal kunci. Itu ditangani dengan syarat bahwa hanya `invalid authkey` yang dihitung `key_rejected` (A1, contracts bagian 4). Pembatasan laju 429 belum bisa dipicu lewat `testcontrol`; pengecualiannya didasarkan pada kode saja.
- Eksperimen dijalankan sebagai berkas sementara di modul `tsnetshim` dan sudah dihapus. Tidak ada kode yang masuk commit. T105 dan T106 dikerjakan setelah gerbang analisa.
