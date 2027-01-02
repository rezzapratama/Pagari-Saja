# Kontrak: Keputusan dan Peristiwa Jalur (036)

Aditif terhadap protokol. Versi protokol tidak berubah (FR-009).

Pembagian peran (keputusan koordinator, 2026-12-29):
- **Rust** (`code/opg-core/src/path.rs`, dipanggil lewat `opg-core`) memutuskan jalur, jeda, dan alasan.
- **Android** (`SyncClient.kt`) memiliki socket LAN (`HttpURLConnection`), menjalankan koneksi LAN dengan batas waktu dari keputusan Rust, dan menjalankan node Tailscale lewat shim `tsnetshim` yang sudah ada. Android tidak memilih jalur.
- Rust tidak membuka socket produksi. Rust hanya membaca status shim lewat keadaan yang dikirim Android.

Keputusan pemilik socket (agen, 2026-12-29, dipilih dari kode yang ada): `SyncClient.kt` sudah memakai `HttpURLConnection` untuk LAN dengan `connectTimeout = 5000`. `opg-net/src/tcp.rs` tidak dipakai jalur produksi Android. Batas 3000 ms diterapkan Android dari `connect_timeout_ms`.

## 1. Masukan: keadaan jalur (Android ke Rust)

Dipanggil sekali di awal siklus, setelah tiap percobaan LAN gagal, dan setelah percobaan LAN berhasil yang didahului kegagalan (R2), sehingga baris log terakhir adalah hasil akhir (H1). Dipanggil sekali lagi saat Tailscale gagal setelah dipilih (R9). Tidak dipanggil sebelum percobaan yang belum gagal (F-07).

| Field | Tipe | Keterangan |
|---|---|---|
| `lan_reachable` | bool | Hasil percobaan LAN terakhir. `true` bila terjangkau (lihat bagian 2a tentang arti gagal). |
| `tailnet_state` | enum | `up` (shim tersambung), `not_ready` (belum punya kunci atau belum berjalan), `down` (sambungan putus), `key_rejected` (Tailscale menolak kunci sekali pakai, FR-013). |
| `sync_interrupted` | bool | `true` bila sinkron terputus di tengah jalan sejak keputusan terakhir (R8). |
| `attempts_done` | u8 | Jumlah percobaan LAN yang sudah gagal dalam siklus ini (0 sampai 4). `0` berarti siklus baru, dan dikirim setiap sinkron baru dimulai (FR-003). Nilai di atas 4 adalah masukan tidak sah (R0). |
| `urgent` | bool | `true` selama antrean SOS tidak kosong (FR-018, AMB-22). Default `false`. Tidak mengubah R1, R2, dan R4. |
| `cid` | string (opsional) | Correlation ID satu sinkron. Kosong pada panggilan pertama; Rust membangkitkannya. Sisa sinkron memakai cid dari keputusan pertama (M2). |

Shim tidak melaporkan kunci atau token. `tailnet_state` hanya status.

## 2. Keluaran: keputusan (Rust ke Android)

| Field | Tipe | Keterangan |
|---|---|---|
| `kind` | enum | `lan` (coba atau pakai LAN sekarang), `retry_lan` (tunggu `retry_after_ms` lalu coba LAN lagi), `tailscale`, atau `offline`. |
| `reason` | string tetap | Lihat bagian 5. |
| `retry_after_ms` | u32 | Jeda sebelum percobaan berikutnya: 2000, 5000, atau 10000. `0` bila tidak ada jeda. |
| `connect_timeout_ms` | u32 | Selalu 3000. Ditetapkan di Rust agar satu sumber, dan diterapkan Android pada socket LAN. |
| `cid` | string 16 karakter huruf kecil hex (0-9, a-f) | Correlation ID. Bila `PathInputs.cid` diisi Android, dipakai apa adanya untuk semua keputusan satu sinkron; bila kosong, Rust membangkitkan cid dari sumber acak aman. |
| `log_line` | string | Baris log siap tulis sesuai bagian 7. Dibentuk Rust. |

### 2a. Urutan percobaan (tepat)

Satu siklus berisi **4 percobaan LAN**: 1 percobaan awal dan 3 coba ulang. Setiap percobaan memakai batas sambungan 3000 ms.

| Percobaan | `attempts_done` yang dikirim ke `choose_path` | `attempts_done` setelah gagal | Keputusan yang diambil saat gagal |
|---|---|---|---|
| 1 (awal) | 0 | `attempts_done` = 1 | `retry_lan`, jeda 2000 ms |
| 2 (coba ulang 1) | 1 | `attempts_done` = 2 | `retry_lan`, jeda 5000 ms |
| 3 (coba ulang 2) | 2 | `attempts_done` = 3 | `retry_lan`, jeda 10000 ms |
| 4 (coba ulang 3) | 3 | `attempts_done` = 4 | final: `tailscale` atau `offline` |

Tabel ini berlaku untuk sinkron non-SOS. Untuk SOS (`urgent` = true), R3a dapat memilih `tailscale` setelah percobaan 1 (FR-018).

**Arti percobaan gagal (U4).** Percobaan gagal bila: tidak tersambung (TCP), sidik TLS tidak cocok dengan pin, atau tidak ada respons HTTP sampai batas baca. Respons HTTP dengan status galat berarti jalur terjangkau (`lan_reachable` = true).

**Satu percobaan dihitung dari permintaan pertama ke dasbor (M4).** Permintaan berikutnya dalam percobaan yang sama (rules, status, focus) tidak mengubah `lan_reachable`: galat setelah respons HTTP hanya dicatat. Galat lain sebelum respons dihitung gagal.

**Waktu maksimum.** Tanpa waktu baca: 4 x 3000 ms + (2000 + 5000 + 10000) ms = 29 detik. Dengan batas baca 5000 ms dari kode, bila tersambung tetapi tidak ada respons: 4 x (3000 + 5000) ms + 17000 ms = 49 detik. Batas baca tetap seperti di kode.

### 2b. Penemuan lokal (mDNS) dalam siklus

Penemuan lokal dijalankan **sekali per siklus** setelah percobaan pertama gagal, paling lama 3000 ms. Penemuan berjalan bersamaan dengan jeda 2000 ms dan tidak menambah waktu siklus. Kandidat dipakai pada percobaan berikutnya bila sudah ada. SOS tidak menunggu penemuan (U5).

## 3. Aturan keputusan (urutan evaluasi tetap)

Aturan di bagian ini netral terhadap peran. Tidak ada yang merujuk anak atau orang tua. Sisi yang memulai koneksi tidak mengubah keputusan, sehingga aturan tetap berlaku bila HP orang tua yang memulai (model C).

- **Urutan evaluasi (F-02).** R0 memeriksa masukan. Lalu R8, R3a, lalu R1 sampai R6 dievaluasi berurutan; aturan pertama yang cocok menentukan `kind`.

- **R0.** `attempts_done` > 4: masukan tidak sah. `kind = offline`, `reason = unknown`, dicatat sebagai `jalur.offline`.
- **R8. Sinkron terputus karena jaringan berganti.** Bila `sync_interrupted` = true, keputusannya `kind = offline`, `reason = network_changed`, dan dicatat `jalur.pindah_jaringan` dengan `result = interrupted`. Sinkron berikutnya mulai dari R1 setelah jeda debounce 1000 ms di Android (AMB-06).
- **R3a. SOS (FR-018).** `urgent` = true, `attempts_done` 1 sampai 3, `lan_reachable` = false, dan `tailnet_state` = `up`: `kind = tailscale`, `reason = tailscale_selected`. Bila `tailnet_state` belum `up`, R3 berlaku dan percobaan LAN lanjut. Keputusan dihitung ulang di setiap percobaan.
- **R1.** `attempts_done` = 0: `kind = lan`, `reason = lan_selected`, `retry_after_ms = 0`. Ini percobaan awal, berlaku untuk `lan_reachable` apa pun.
- **R2.** `attempts_done` 1 sampai 4 dan `lan_reachable` = true: `kind = lan`, `reason = lan_selected`, `retry_after_ms = 0`.
- **R3.** `attempts_done` 1 sampai 3 dan `lan_reachable` = false: `kind = retry_lan`, `reason = lan_retry_scheduled`, `retry_after_ms` = [2000, 5000, 10000][`attempts_done` - 1]. Kode `jalur.coba_ulang`.
- **R4.** `attempts_done` = 4, `lan_reachable` = false, dan `tailnet_state` = `up`: `kind = tailscale`, `reason = tailscale_selected`.
- **R5.** `attempts_done` = 4, `lan_reachable` = false, dan `tailnet_state` = `not_ready`, `down`, atau `key_rejected`: `kind = offline`. `reason = key_rejected` bila `tailnet_state` = `key_rejected`, selain itu `reason = no_tailscale`. Shim `down` sebelum Tailscale dipilih masuk R5. Kegagalan sambungan setelah Tailscale dipilih dibahas di R9.
- **R6. Kunci ditolak saat keputusan lan.** `tailnet_state` = `key_rejected` dan keputusan `lan`: `reason` tetap `lan_selected`. Android menurunkan `path_reason` = `key_rejected` dari `tailnet_state` yang ia laporkan (I4, AMB-13). `PathDecision` tidak punya field `path_reason`. Tailscale dianggap tidak tersedia.
- **R7 (dihapus 2027-01-02).** Jarak minimum 10 detik dihapus (H6). Nomor R7 tidak dipakai ulang.
- **R9. Tailscale terpilih tetapi sambungan gagal.** Bila `kind` = `tailscale` dan sambungan Tailscale gagal di tengah sinkron, Android memanggil `choose_path` lagi dengan `attempts_done` = jumlah percobaan LAN yang sudah gagal, `lan_reachable` = false, dan `tailnet_state` = `down`. Sisa percobaan LAN dilanjutkan dalam sinkron yang sama (R3, M3). Bila sisa habis (`attempts_done` = 4), hasilnya R5: `kind = offline`, `reason = no_tailscale`, dicatat `jalur.offline`. Data tetap di HP. Sinkron berikutnya memulai siklus baru dari R1 (`attempts_done` = 0). Tidak ada timer (FR-003).

Tailnet `up` tidak pernah menghasilkan `offline` dari R1 sampai R4, karena keputusannya `tailscale` atau `lan`.

## 4. Perilaku shim Tailscale dan node

**Gerbang node (FR-016, I3).** Node dijalankan hanya bila `remote_host` ada dan (auth key ada atau penanda "sudah terdaftar" tersimpan). Penanda ditulis hanya setelah pendaftaran berhasil, bukan dari keberadaan folder state. HP lama dengan `remote_host` dan state tanpa auth key ditandai sudah terdaftar oleh migrasi satu kali (T174).

**Kapan node dijalankan (I2, A2, C2).**
- (a) Pairing dengan konfigurasi remote: pendaftaran di latar belakang dengan batas 30 detik. Pairing tidak menunggu (A2).
- (b) Sinkron: setelah percobaan LAN pertama gagal, termasuk untuk SOS, dan di luar thread sinkron (U1). Sinkron yang LAN-nya berhasil pada percobaan pertama tidak menyalakan node. Kode lama memakai dua kegagalan berturut-turut; ambang itu diganti satu kegagalan (I2).

**Kapan node berhenti (AMB-21).** Node untuk pendaftaran (a) berhenti setelah pendaftaran selesai. Node untuk sinkron (b) berhenti setelah 5 menit tanpa kebutuhan, yaitu percobaan LAN gagal atau lalu lintas Tailscale berhasil. Pemeriksaan dilakukan di setiap sinkron (tick) tanpa timer baru, sesuai aturan RemoteSupervisor yang sudah ada.

**Status tidak menunggu start (U1).** Membaca status tidak menunggu node selesai naik. Start node berjalan di luar thread sinkron.

**SOS di tengah sinkron (U1, A1).** Bila SOS ditekan saat sinkron lain sedang menunggu jeda, jeda coba ulang dihentikan dan keputusan berikutnya memakai `urgent`. Bila sinkron sedang mengirim data, sinkron baru dimulai segera sesudahnya. `urgent` bernilai true selama antrean SOS tidak kosong.

**Kunci ditolak (U8, FR-013, FR-020).** `tailnet_state` = `key_rejected` hanya bila teks galat server `invalid authkey` (tanpa membedakan huruf besar kecil). Teks lain menjadi `no_tailscale`, termasuk `authkey expired` dan `authkey revoked` (A1):

| Teks server | Status bukti |
|---|---|
| `invalid authkey` | Terbukti: `tsnet.Up: backend: invalid authkey` (research.md, T104) |
| `authkey expired` | Belum terbukti. Bukan `key_rejected` (A1): menjadi `no_tailscale`, kunci tetap. Dicek di T105 |
| `authkey revoked` | Belum terbukti. Bukan `key_rejected` (A1): menjadi `no_tailscale`, kunci tetap. Dicek di T105 |

`rate limited` dan galat tanpa prefiks `backend:` tidak pernah `key_rejected`, dan kuncinya tetap. Status `key_rejected` tersimpan sampai ada kunci baru atau node berhasil up. Galat backend lain menjadi `no_tailscale`, kunci tetap, dan dicatat tanpa teks mentah. Hanya `key_rejected` yang membuang kunci.

**Kunci baru dan state lama (U7, FR-020).** `remote_host` sama dan HP sudah terdaftar: state dipertahankan. Kunci baru mengikuti aturan tunggal di bawah (R3-H6). `remote_host` berbeda, atau kunci pernah ditolak: state lama dihapus sebelum mendaftar.

**Node butuh login ulang (M2).** Bila node yang sudah terdaftar meminta login lagi, state dihapus dan kunci baru dari pairing dipakai. Shim melaporkan status `needs_login`, yang berbeda dari `key_rejected` (T172, T173). Selama `needs_login`, `tailnet_state` = `not_ready`.

**Aturan tunggal kunci baru (H6, R3-H6).** Kunci baru selalu disimpan terenkripsi, lalu node dicoba sekali selama 30 detik. Node menyala: kunci dibuang dan state dipertahankan. `needs_login`: state dihapus dan kunci dipakai. Gagal jaringan: kunci tetap disimpan.

**Batas waktu shim dan node pendaftaran (M1).** `Start` menerima batas waktu dari Android (30 detik untuk pendaftaran; batas tetap 90 detik di kode lama dihapus). Start dan status tidak berbagi kunci, sehingga membaca status tidak menunggu start. Node pendaftaran yang melewati batas ditutup. Batas start node untuk sinkron juga 30 detik (M1).

**Jeda sinkron dan SOS (M4, R4-H1).** Sinkron data biasa tetap berjalan tiap 30 detik tanpa backoff. Backoff (30, 60, lalu 300 detik) hanya untuk upaya menyalakan node Tailscale. SOS langsung mencoba tanpa menunggu. Selama antrean SOS belum kosong, jeda tetap 30 detik. Node pendaftaran tidak dihentikan saat sinkron memakainya.

**Migrasi penanda terdaftar (M5, M6).** Migrasi satu kali saat versi baru pertama jalan menulis penanda untuk HP lama yang punya `remote_host` dan state tanpa auth key. Penanda menyimpan `remote_host` yang dipakai mendaftar; pembanding `remote_host` memakai nilai itu, bukan nilai dari `MainActivity.kt`. Sesudah migrasi hanya penanda atau auth key yang dihitung.

**Penegakan kebijakan (M5).** Penegakan kebijakan tersimpan dan pemeriksaan izin tidak menunggu siklus jaringan.

**Lain-lain.**
- `not_ready` atau `down`: keputusan Rust tidak memilih `tailscale`. Alasan `no_tailscale` (FR-012). Sinkron LAN tetap berjalan.
- Android tidak menggugurkan sinkron LAN yang sedang berjalan karena shim gagal.
- Kebijakan tersimpan tidak dihapus karena kegagalan jalur (FR-010).
- Tailscale gagal setelah dipilih: sisa percobaan LAN dilanjutkan dalam sinkron yang sama (R3). Bila sisa habis, sinkron gagal dengan `no_tailscale`; data tetap di HP dan sinkron berikutnya mulai dari LAN (R9).

### 4a. Nilai tetap dari shim ke Android (R8-M5)

- `Start` gagal: galatnya membawa satu kode alasan tetap, tanpa teks galat mentah dan tanpa kunci. `key_rejected` bila galat Tailscale memuat `invalid authkey` (hanya itu). `needs_login` bila node yang sudah terdaftar diminta login ulang (T172, T173). Galat lain `no_tailscale`.
- `Status` untuk node yang sudah jalan: `BackendState` diikuti alamat tailnet. Bila status perlu login ulang, `BackendState` = `NeedsLogin` dan Android memetakannya ke `needs_login`.
- Node yang gagal `Start` tidak punya handle, sehingga `Status` hanya menjawab `off`. Nilai `error` berarti `Status` gagal memanggil backend.
- Nilai-nilai ini tidak memuat kunci, nama host, atau data anak.

## 5. Kode alasan (tetap)

| Kode | Arti | Dipakai oleh |
|---|---|---|
| `lan_selected` | LAN dipilih, dicoba atau terjangkau | `kind = lan` |
| `lan_retry_scheduled` | LAN belum terjangkau, coba ulang terjadwal | `kind = retry_lan` |
| `tailscale_selected` | Empat percobaan LAN gagal, atau SOS setelah satu percobaan (R3a), dan Tailscale aktif | `kind = tailscale` |
| `no_tailscale` | Shim belum siap atau putus, atau pendaftaran gagal | `kind = offline`, `pairing.tailnet_daftar` |
| `key_rejected` | Kunci sekali pakai ditolak server, hanya teks `invalid authkey` (FR-013, A1) | `kind = offline` (R5), `pairing.tailnet_daftar` |
| `remote_registered` | Pendaftaran tailnet saat pairing berhasil | `pairing.tailnet_daftar` (ok) |
| `network_changed` | Jaringan berganti saat sinkron berjalan | `jalur.pindah_jaringan` dengan `result = interrupted` |
| `pin_mismatch` | Sidik sertifikat dasbor tidak cocok (FR-005) | `dasbor.pin_tidak_cocok` |
| `unknown` | Masukan di luar kontrak (R0) atau kondisi tak dikenal. Dicatat sebagai `jalur.offline` dan tidak diabaikan diam-diam (Prinsip IX) | `jalur.offline` |
| `remote_config_absent` | Pairing tanpa `remote.json` | respons pairing |

Kode `lan_refused` dan `lan_timeout` tidak dipakai. Kegagalan LAN per percobaan hanya tercermin sebagai `jalur.coba_ulang`.

## 5a. Teks tetap (Indonesia)

- Kunci ditolak (FR-013), baris peringatan dasbor: "Kunci Tailscale ditolak. Buat kunci baru di konsol Tailscale, lalu pasang ulang dari dasbor."
- Koneksi tertahan (Android): "Koneksi tertahan. Mencoba jalur lain." Baris status di layar utama HP, tampil sejak percobaan LAN pertama gagal sampai sinkron berhasil (R4-M8).
- Pairing tanpa jalur jarak jauh (`remote_config_absent`): "Jalur jarak jauh tidak dibawa pada pairing ini." Pesan ini tampil di dasbor sebagai tanda FR-006, bukan di HP anak (R4-H2).
- Pesan baris status HP (FR-005, tampilan keempat): "Sertifikat dasbor tidak cocok. Pasangkan ulang bila dasbor baru dipasang ulang." Hanya untuk host tersimpan; kandidat mDNS yang tidak cocok cukup diabaikan. Tampil hanya bila penemuan juga gagal, dan hilang saat sinkron berhasil (M6).
- Jaringan tidak ada (FR-011, dasbor): "Tidak ada jaringan lokal. Hubungkan komputer ke Wi-Fi atau kabel, lalu coba lagi." Tampil hanya bila tidak ada antarmuka LAN aktif; Wi-Fi tanpa internet tetap diterima (M9).
- Pemicu dialog: tombol "Pasangkan ulang tanpa Tailscale" (H2; penempatan keputusan koordinator, R4-M7). Disetujui maintainer lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW (2027-01-02 10:42:39 UTC, pilihan A). Penempatan: dekat `#new-code-btn` di dasbor, terpisah dari "Kode baru" (T180, T181). Tombol hanya tampil bila dasbor tidak punya konfigurasi remote dan ada HP dengan `remote_carried` = true. "Kode baru" tidak membuka dialog.
- Dialog konfirmasi (FR-007), dibuat di T119 sebagai dialog pairing ulang baru. Judul: "Pasangkan ulang HP anak?". Isi: "Setelah ini, HP anak tidak bisa dipantau dari luar rumah sampai Anda mengatur Tailscale lagi. Di Wi-Fi yang sama, pemantauan tetap berjalan." Tombol: "Batal" dan "Pasangkan ulang". "Batal" tidak mengganti kode pairing dan tidak mengubah konfigurasi.

## 6. Respons pairing, konfirmasi, dan status sinkron (penambahan aditif)

**Respons pairing.** `remote_carried` (bool, hanya `purpose=child`, R6-M4): `true` bila HP masih memegang jalur setelah pairing ini, yaitu respons membawa konfigurasi, atau catatan terbaru dengan `child_id` sama bernilai `true` dan penghapusan tidak dikonfirmasi (H3, R5-H1). `remote_missing_reason` (hanya bila `remote.json` tidak ada, nilainya `remote_config_absent`), dan `remote_removal_confirmed` (bool, default `false`). `remote_carried` di `PairedDevice` (H3): opsional, serde default, ditulis saat pairing. `remote_missing_reason` juga disimpan per perangkat (R4-M2). Data lama tanpa field berarti tidak diketahui; dialog tidak muncul dan tidak ada yang dihapus. Tanpa konfigurasi baru dan tanpa konfirmasi, nilai catatan terbaru diwarisi; pairing pertama tanpa konfigurasi menulis `false`; `None` hanya untuk data lama dan tidak memunculkan tombol atau dialog (R5-M1, R6-M3). Migrasi: field baru opsional, versi lama mengabaikannya; rollback: revert.

**Dialog dan flag (U2, H2).** Dialog muncul saat orang tua menekan "Pasangkan ulang tanpa Tailscale" di dasbor, bila dasbor tidak punya `remote.json` dan ada HP terpasang (catatan terbaru per `child_id`) dengan `remote_carried` = true. Catatan lama tanpa field `remote_carried` dianggap tidak diketahui: dialog tidak muncul dan tidak ada yang dihapus (H3). Kode dan QR tetap tampil. "Pasangkan ulang" di dialog membuat kode baru dengan parameter perintah dasbor `confirm_remote_removal` = true. Nilai itu melekat pada kode baru tersebut dan habis bersama kode itu. "Batal" tidak mengganti kode; pengaturan utuh. Tanpa konfirmasi, pairing ulang mempertahankan jalur lama. Parameter ini adalah perintah dasbor, bukan permintaan dari HP. Alur ini tidak pernah menghapus `remote.json` di dasbor. Tombol "Kode baru" membuat kode tanpa dialog dan selalu mempertahankan jalur lama (H2).

`remote_removal_confirmed` = true hanya bila ketiga syarat ini terpenuhi: flag tersimpan pada kode itu bernilai true, `child_id` pada pairing cocok dengan HP terpasang dengan `remote_carried` = true, dan konfigurasi memang tidak dibawa.

**Lokasi logika (R7-1, keputusan koordinator 2027-01-02).** Aturan `remote_carried`, catatan terbaru, unpair, syarat dialog, dan syarat `remote_removal_confirmed` (`remote_removal_confirmed_on_pair`) adalah fungsi murni di `code/opg-core/src/pairing.rs`, dikerjakan setelah PR-0 spec 045 masuk main. Adaptor dasbor hanya menyimpan hasilnya. Tidak ada simbol UniFFI baru: dasbor memakai crate `opg-core` langsung.

**Penghapusan di HP.** HP hanya menghapus `remote_host` dan kunci bila respons membawa konfigurasi baru atau `remote_removal_confirmed` = true (C1).

**Catatan lama tidak dihapus (R3-H3, R5-H1).** Pairing ulang dengan `child_id` sama menambah catatan baru dan tidak menghapus catatan lama (FR-012 spec 045). Terbaru berarti posisi terakhir di daftar. Dialog, tombol, dan `remote_carried` hanya membaca catatan terbaru per `child_id`. `child_id` kosong tidak pernah dianggap sama. Unpair menulis `false` pada catatan lain dengan `child_id` sama tanpa menghapusnya (R6-M3). Tidak ada penundaan sampai status pertama. Saat BATAL (spec 045) menghapus catatan baru, catatan lama otomatis menjadi yang terbaru lagi, sehingga pengetahuan lamanya kembali. Batasan yang diketahui sampai spec 045 masuk main: catatan ditulis dasbor sebelum HP menyetujui, dan BATAL belum ada, sehingga kasus BATAL baru diuji di uji gabungan setelah 045 masuk (R6-M2).

**Pendaftaran saat pairing (A2).** Pendaftaran tailnet berjalan di latar belakang dengan batas 30 detik. Pairing tidak menunggunya. Hasil dicatat `pairing.tailnet_daftar` (bagian 7). Kegagalan pendaftaran tidak menggagalkan pairing LAN. Node pendaftaran yang melewati 30 detik ditutup (M1).

**Status sinkron Android ke dasbor.** `path_kind` (`lan` | `tailscale` | `offline`) dan `path_reason`. `path_reason` diturunkan Android (I4): `key_rejected` bila `tailnet_state` yang ia laporkan `key_rejected`, selain itu kode `reason` keputusan. Dasbor menampilkan teks FR-013 sebagai baris peringatan bila `path_reason` = `key_rejected`. Android mengirim `path_kind` dan `path_reason` lewat `SyncProtocol.statusBody` (R4-M1).

Klien lama mengabaikan field baru. Data tanpa field `remote_carried` dianggap tidak diketahui; dialog tidak muncul (H3).

### 6a. Tanda tangan dan urutan panggil (R8-M6)

- `remote_carried_on_pair(config_in_response: bool) -> bool`: benar bila respons membawa konfigurasi.
- `remote_carried_on_unpair(records: &mut [PairedDevice], child_id: &str)`: menulis `false` pada catatan lain ber-`child_id` sama, tanpa menghapus.
- `remote_dialog_required(dashboard_has_remote_json: bool, records: &[PairedDevice]) -> bool`: benar bila dasbor tidak punya konfigurasi jarak jauh dan catatan terbaru per `child_id` bernilai `remote_carried` = true.
- `remote_removal_confirmed_on_pair(flag_on_code: bool, child_id: &str, records: &[PairedDevice], config_in_response: bool) -> bool`: benar hanya bila ketiga syarat bagian 6 terpenuhi.

Urutan di adaptor dasbor (`handle_pair`): (1) baca konfigurasi jarak jauh dasbor sebelum menyimpan; (2) hitung `remote_carried_on_pair`; (3) simpan catatan baru; (4) hitung `remote_removal_confirmed_on_pair` dan isi respons. `PairedDevice` dipakai dari inti bersama setelah PR-0 spec 045 (lihat `ReleaseInput` di plan 045); letak struct itu dicek saat PR-0 masuk main. Tidak ada simbol UniFFI baru.

## 7. Baris log (wajib)

Format: `cid=<id> event=<nama> result=<kode> reason=<kode> komponen=<rust|tauri|android>`. Field `reason` wajib dan memakai kode dari bagian 5. Rust membentuk `log_line`; Android yang menulisnya ke log (H1).

Nama peristiwa tetap dan hasilnya:
- `jalur.pilih` (result: `lan` | `tailscale`)
- `jalur.coba_ulang` (result: `attempt_1` | `attempt_2` | `attempt_3`, sesuai coba ulang ke-1 sampai ke-3). Bukan keputusan akhir.
- `jalur.offline` (result: `no_tailscale` | `key_rejected` | `unknown`)
- `jalur.pindah_jaringan` (result: `interrupted`, R8)
- `pairing.remote_hilang` (result: `confirm_required` | `confirmed`; reason: `remote_config_absent`)
- `pairing.tailnet_daftar` (result: `ok` | `timeout` | `failed` | `key_rejected`; reason: `remote_registered` untuk ok, `no_tailscale` untuk timeout dan failed, `key_rejected` untuk key_rejected)
- `dasbor.pin_tidak_cocok` (result: `mismatch`, reason: `pin_mismatch`; nilai pin tidak dicatat)

**Aturan baris per keputusan (H1, SC-003).** Setiap keputusan menghasilkan satu baris log. Baris terakhir dalam satu sinkron adalah hasil akhir: `jalur.pilih`, `jalur.offline`, atau `jalur.pindah_jaringan` (R8). `jalur.coba_ulang` bukan hasil akhir. Semua baris satu sinkron memakai `cid` yang sama (`PathInputs.cid`). Setiap pendaftaran tailnet menghasilkan satu `pairing.tailnet_daftar`. Baris pairing (`pairing.tailnet_daftar`) memakai cid permintaan pairing (16 karakter hex, dibuat Android per permintaan dengan pembangkit acak aman, M2). `dasbor.pin_tidak_cocok` memakai cid sinkron yang sedang berjalan (R3-M2). Baris sinkron memakai cid sinkron.

Larangan: token, `remote_authkey`, PIN, kode pairing, nama Wi-Fi, dan data anak tidak boleh muncul di baris log (FR-008, konsisten dengan spec 045). Teks galat mentah dari server tidak dicatat. Kotlin hanya menulis kode alasan, termasuk untuk galat dari node Tailscale: nama kelas galat dan kode status saja (R4-M3).

## 8. Permukaan FFI (UniFFI, `opg-core`)

Ini perluasan permukaan FFI yang disetujui ulang (lihat bagian akhir). Daftar lengkapnya:
- Fungsi: `choose_path(inputs: PathInputs) -> PathDecision`. Tidak ada fungsi lain.
- Record masukan: `PathInputs`, berisi field bagian 1 (termasuk `urgent`, FR-018, dan `cid` opsional, nomor pelacakan).
- Record keluaran: `PathDecision`, berisi field bagian 2. Tidak ada field `path_reason`.
- Enum: `TailnetState` (`up`, `not_ready`, `down`, `key_rejected`) dan `PathKind` (`lan`, `retry_lan`, `tailscale`, `offline`).

Kanal status di bagian 6 bukan FFI. Kanal itu memakai protokol sinkron yang sudah ada dengan field aditif.

**Disetujui ulang lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A):** aturan pemilihan LAN atau Tailscale ditempatkan di inti Rust (`opg-core`, berkas `code/opg-core/src/path.rs`), kartu ini menyetujui pemilih jalur; nama field berasal dari persetujuan asal yang diperbarui kartu ini: `sync_interrupted`, `attempts_done`, `lan_reachable`, dan `tailnet_state`. Field jarak (`previous_kind`, `previous_chosen_at_ms`, `now_ms`) dihapus bersama R7 pada 2027-01-02.

**Disetujui Rezza lewat cmsg_016kTmogb9rJ9QiMZT9oyoNKXtB1cdTfmK6SupvX7853yU (2027-01-02 04:31 UTC):** field `urgent` di `PathInputs`. Ditambah `cid` opsional (kartu 04:57 UTC, nomor pelacakan). Ini tambahan FFI sejak persetujuan 2026-12-29. Nama field berasal dari persetujuan 04:31 UTC; kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A) menyetujui kemampuannya. Berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt; id XtB1 di atas adalah asal.

**Disetujui ulang lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A):** status `key_rejected` di dasbor (FR-013), kartu 2026-12-31 03:15 UTC, saran 4 (asal; berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt, 2027-01-02 04:57 UTC).
