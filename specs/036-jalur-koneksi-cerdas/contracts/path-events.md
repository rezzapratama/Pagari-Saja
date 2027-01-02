# Kontrak: Keputusan dan Peristiwa Jalur (036)

Aditif terhadap protokol. Versi protokol tidak berubah (FR-009).

Pembagian peran (keputusan koordinator, 2026-12-29):
- **Rust** (`code/opg-core/src/path.rs`, dipanggil lewat `opg-core`) memutuskan jalur, jeda, dan alasan.
- **Android** (`SyncClient.kt`) memiliki socket LAN (`HttpURLConnection`) dan menjalankan koneksi LAN dengan batas waktu dari keputusan Rust. Koneksi Tailscale dijalankan oleh shim `tsnetshim` yang sudah ada.
- Rust tidak membuka socket produksi. Rust hanya membaca status shim lewat keadaan yang dikirim Android.

Keputusan pemilik socket (agen, 2026-12-29, dipilih dari kode yang ada): `SyncClient.kt` sudah memakai `HttpURLConnection` untuk LAN dengan `connectTimeout = 5000`. `opg-net/src/tcp.rs` tidak dipakai jalur produksi Android. Batas 3000 ms diterapkan Android dari `connect_timeout_ms`.

## 1. Masukan: keadaan jalur (Android ke Rust)

Dipanggil sekali di awal siklus, dan setelah tiap percobaan LAN gagal. Tidak dipanggil sebelum percobaan yang belum gagal (F-07).

| Field | Tipe | Keterangan |
|---|---|---|
| `lan_reachable` | bool | Hasil percobaan LAN terakhir. `true` bila tersambung. |
| `tailnet_state` | enum | `up` (shim tersambung), `not_ready` (belum punya kunci atau belum berjalan), `down` (sambungan putus), `key_rejected` (Tailscale menolak kunci sekali pakai, FR-013). |
| `previous_kind` | enum opsional | Jenis keputusan terakhir (`lan`, `retry_lan`, `tailscale`, `offline`). Kosong bila belum ada keputusan. Untuk R7 hanya `lan` dan `tailscale` yang dibandingkan; bila keputusan terakhir `retry_lan` atau `offline`, Android mengirim `lan` atau `tailscale` dari keputusan terakhir yang berupa pilihan jalur (F-08). |
| `previous_chosen_at_ms` | u64 | Waktu keputusan terakhir (monotonik, milidetik). Nama baru untuk `last_choice_at_ms`. |
| `now_ms` | u64 | Waktu sekarang (monotonik, milidetik). Dikirim Android supaya Rust tidak punya jam sendiri. |
| `sync_interrupted` | bool | `true` bila sinkron terputus di tengah jalan sejak keputusan terakhir (R8). |
| `attempts_done` | u8 | Jumlah percobaan LAN yang sudah gagal dalam siklus ini (0 sampai 4). `0` berarti siklus baru, dan dikirim setiap sinkron baru dimulai (FR-003). Nilai di atas 4 adalah masukan tidak sah (R0). |

Shim tidak melaporkan kunci atau token. `tailnet_state` hanya status.

## 2. Keluaran: keputusan (Rust ke Android)

| Field | Tipe | Keterangan |
|---|---|---|
| `kind` | enum | `lan` (coba atau pakai LAN sekarang), `retry_lan` (tunggu `retry_after_ms` lalu coba LAN lagi), `tailscale`, atau `offline`. |
| `reason` | string tetap | Lihat bagian 5. |
| `retry_after_ms` | u32 | Jeda sebelum percobaan berikutnya: 2000, 5000, atau 10000. `0` bila tidak ada jeda. |
| `connect_timeout_ms` | u32 | Selalu 3000. Ditetapkan di Rust agar satu sumber, dan diterapkan Android pada socket LAN. |
| `cid` | string 16 karakter huruf kecil hex (0-9, a-f) | Correlation ID pemilihan, dari sumber acak aman. |
| `log_line` | string | Baris log siap tulis sesuai bagian 7. Dibentuk Rust. |

### 2a. Urutan percobaan (tepat)

Satu siklus berisi **4 percobaan LAN**: 1 percobaan awal dan 3 coba ulang. Setiap percobaan memakai batas 3000 ms.

| Percobaan | `attempts_done` yang dikirim ke `choose_path` | `attempts_done` setelah gagal | Keputusan yang diambil saat gagal |
|---|---|---|---|
| 1 (awal) | 0 | `attempts_done` = 1 | `retry_lan`, jeda 2000 ms |
| 2 (coba ulang 1) | 1 | `attempts_done` = 2 | `retry_lan`, jeda 5000 ms |
| 3 (coba ulang 2) | 2 | `attempts_done` = 3 | `retry_lan`, jeda 10000 ms |
| 4 (coba ulang 3) | 3 | `attempts_done` = 4 | final: `tailscale` atau `offline` |

Total maksimum sebelum keputusan final: 4 x 3000 ms + (2000 + 5000 + 10000) ms = 29 detik.

## 3. Aturan keputusan (urutan evaluasi tetap)

Aturan di bagian ini netral terhadap peran. Tidak ada yang merujuk anak atau orang tua. Sisi yang memulai koneksi tidak mengubah keputusan, sehingga aturan tetap berlaku bila HP orang tua yang memulai (model C).

- **Urutan evaluasi (F-02).** R8 diterapkan dulu: ia hanya mengubah `lan_reachable` menjadi false. Lalu R0 sampai R5 dievaluasi berurutan dan aturan pertama yang cocok menentukan `kind`. R6 hanya menambah pesan dan tidak mengubah `kind` kecuali hasil akhirnya `offline`. R7 hanya menahan perpindahan antara `lan` dan `tailscale`.

- **R0.** `attempts_done` > 4: masukan tidak sah. `kind = offline`, `reason = unknown`, dicatat sebagai `jalur.offline`.
- **R1.** `attempts_done` = 0: `kind = lan`, `reason = lan_selected`, `retry_after_ms = 0`. Ini percobaan awal, berlaku untuk `lan_reachable` apa pun.
- **R2.** `attempts_done` 1 sampai 4 dan `lan_reachable` = true: `kind = lan`, `reason = lan_selected`, `retry_after_ms = 0`.
- **R3.** `attempts_done` 1 sampai 3 dan `lan_reachable` = false: `kind = retry_lan`, `reason = lan_retry_scheduled`, `retry_after_ms` = [2000, 5000, 10000][`attempts_done` - 1]. Kode `jalur.coba_ulang`.
- **R4.** `attempts_done` = 4, `lan_reachable` = false, dan `tailnet_state` = `up`: `kind = tailscale`, `reason = tailscale_selected`.
- **R5.** `attempts_done` = 4, `lan_reachable` = false, dan `tailnet_state` = `not_ready` atau `down`: `kind = offline`, `reason = no_tailscale`. Shim `down` sebelum Tailscale dipilih (misalnya sambungan putus saat percobaan keempat) masuk R5 (F-01). Kegagalan sambungan setelah Tailscale dipilih dibahas di R9.
- **R6.** `tailnet_state` = `key_rejected`: pesan FR-013 MUST tampil kapan pun shim melaporkannya, termasuk saat LAN berhasil. Keputusan jalur tetap mengikuti R1 sampai R5 dengan Tailscale dianggap tidak tersedia. Bila hasil akhirnya `offline`, `reason` = `key_rejected`. Bila hasilnya `lan`, `reason` tetap `lan_selected`, dan status sinkron membawa `path_reason` = `key_rejected` sebagai peringatan (AMB-13).
- **R7. Jarak minimum 10 detik.** Hanya perpindahan antara `lan` dan `tailscale` yang ditahan. Bila `now_ms - previous_chosen_at_ms` < 10000 dan `kind` berbeda dari `previous_kind`, pilihan lama dipertahankan dan dicatat `jalur.pindah_jaringan` dengan `result = deferred` dan `reason = deferred_min_gap`. `retry_lan` dan `offline` tidak dihitung sebagai perpindahan dan tidak ditahan. Field `previous_kind`, `previous_chosen_at_ms`, dan `now_ms` ada di bagian 1 (lihat bagian 8). Hasil ditunda: `kind` = `previous_kind`, `reason` = `deferred_min_gap`, `retry_after_ms` = sisa jendela (10000 dikurangi selisih), dan `cid` baru. `retry_after_ms` adalah field keluaran wajib, bernilai 0 bila tidak ada jeda. Pengecualian (FR-014): R1 (pilihan awal siklus) juga tidak ditahan. Perpindahan karena kegagalan (R4, atau R8 yang menghasilkan `tailscale_selected` atau `lan_selected`) dan percobaan ulang tidak ditahan oleh jarak 10 detik. Yang ditahan hanya perpindahan sukarela, misalnya kembali ke LAN saat LAN sudah pulih.

Tailnet `up` tidak pernah menghasilkan `offline`, karena keputusannya `tailscale`.

- **R8. Sinkron terputus di tengah jalan.** Bila `sync_interrupted` = true, `lan_reachable` diperlakukan sebagai false untuk keputusan ini, lalu R1 sampai R6 berlaku apa adanya. Tidak ada kode alasan baru. Keputusan agen (mudah dibalik): R8 mencegah koneksi yang jatuh dihitung sebagai LAN yang sehat.

- **R9. Tailscale terpilih tetapi sambungan gagal.** Bila `kind` = `tailscale` dan sambungan Tailscale gagal di tengah sinkron (Android melaporkan `tailnet_state` = `down`), sinkron itu gagal. Keputusan tidak dihitung ulang dalam sinkron yang sama: tidak ada pemanggilan `choose_path` kedua dan tidak pindah ke LAN. Hasil: `kind = offline`, `reason = no_tailscale`, dicatat sebagai `jalur.offline` dengan `result = no_tailscale`. Data tetap tersimpan di HP dan tidak hilang. Sinkron berikutnya memulai siklus baru dari R1 (`attempts_done` = 0): empat percobaan LAN dengan jeda 2, 5, dan 10 detik, lalu Tailscale bila tersedia (R2 sampai R4). Tidak ada timer (FR-003). Keputusan koordinator (relay 2027-01-02), sejalan dengan pemetaan `down` dan `no_tailscale` di F-01.

## 4. Perilaku shim Tailscale

- `not_ready` atau `down`: keputusan Rust tidak memilih `tailscale`. Alasan `no_tailscale` (FR-012). Sinkron LAN tetap berjalan.
- `key_rejected`: shim melaporkan penolakan kunci sekali pakai. Alasan `key_rejected` (FR-013). Shim tidak mencoba ulang kunci secara diam-diam dan tidak menebak masa berlaku.
- Android tidak menggugurkan sinkron LAN yang sedang berjalan karena shim gagal.
- Kebijakan tersimpan tidak dihapus karena kegagalan jalur (FR-010).
- Tailscale gagal setelah dipilih: sinkron gagal dengan `no_tailscale`, data tetap di HP, dan sinkron berikutnya mulai dari LAN (R9).

## 5. Kode alasan (tetap)

| Kode | Arti | Dipakai oleh |
|---|---|---|
| `lan_selected` | LAN dipilih, dicoba atau terjangkau | `kind = lan` |
| `lan_retry_scheduled` | LAN belum terjangkau, coba ulang terjadwal | `kind = retry_lan` |
| `tailscale_selected` | Empat percobaan LAN gagal, Tailscale aktif | `kind = tailscale` |
| `no_tailscale` | Shim belum siap atau putus | `kind = offline` |
| `key_rejected` | Kunci sekali pakai Tailscale ditolak (FR-013) | `kind = offline` |
| `network_changed` | Jaringan berganti saat sinkron berjalan | `jalur.pindah_jaringan` dengan `result = interrupted` |
| `deferred_min_gap` | Pindah ditunda karena jarak 10 detik | `jalur.pindah_jaringan` dengan `result = deferred` |
| `unknown` | Masukan di luar kontrak (R0) atau kondisi tak dikenal. Dicatat sebagai `jalur.offline` dan tidak diabaikan diam-diam (Prinsip IX) | `jalur.offline` |
| `remote_config_absent` | Pairing tanpa `remote.json` | respons pairing |

Kode `lan_refused` dan `lan_timeout` tidak dipakai. Kegagalan LAN per percobaan hanya tercermin sebagai `jalur.coba_ulang`.

## 5a. Teks tetap (Indonesia)

- Kunci ditolak (FR-013), baris peringatan dasbor: "Kunci Tailscale ditolak. Buat kunci baru di konsol Tailscale, lalu pasang ulang dari dasbor."
- Koneksi tertahan (Android): "Koneksi tertahan. Mencoba jalur lain."
- Pairing tanpa jalur jarak jauh (`remote_config_absent`): "Jalur jarak jauh tidak dibawa pada pairing ini."
- Pesan baris status HP (FR-005, tampilan keempat): "Sertifikat dasbor tidak cocok. Pasangkan ulang bila dasbor baru dipasang ulang." Hanya untuk host tersimpan; kandidat mDNS yang tidak cocok cukup diabaikan (F-05).
- Dialog konfirmasi (FR-007), di dialog pairing ulang yang sudah ada. Judul: "Pasangkan ulang HP anak?". Isi: "Setelah ini, HP anak tidak bisa dipantau dari luar rumah sampai Anda mengatur Tailscale lagi. Di Wi-Fi yang sama, pemantauan tetap berjalan." Tombol: "Batal" dan "Pasangkan ulang". "Batal" membiarkan pengaturan lama utuh (keputusan koordinator dengan persetujuan Rezza, FR-007 opsi A).

## 6. Respons pairing dan status sinkron (penambahan aditif)

- Respons pairing: `remote_carried` (bool; `false` bila `remote.json` tidak ada), `remote_missing_reason` (hanya bila `remote_carried` = `false`, nilainya `remote_config_absent`).
- Permintaan pairing ulang: `confirm_remote_removal` (bool, default `false`). Penghapusan `remote_host` hanya terjadi bila bernilai `true`.
- Status sinkron Android ke dasbor: `path_kind` (`lan` | `tailscale` | `offline`) dan `path_reason` (kode dari bagian 5). Dasbor menampilkan teks FR-013 sebagai baris peringatan bila `path_reason` = `key_rejected`.

Klien lama mengabaikan field baru. Klien tanpa field dianggap `remote_carried` = `true`.

## 7. Baris log (wajib)

Format: `cid=<id> event=<nama> result=<kode> reason=<kode> komponen=<rust|tauri|android>`. Field `reason` wajib dan memakai kode dari bagian 5.

Nama peristiwa tetap dan hasilnya:
- `jalur.pilih` (result: `lan` | `tailscale`)
- `jalur.coba_ulang` (result: `attempt_1` | `attempt_2` | `attempt_3`, sesuai coba ulang ke-1 sampai ke-3)
- `jalur.offline` (result: `no_tailscale` | `key_rejected` | `unknown`)
- `jalur.pindah_jaringan` (result: `deferred` | `interrupted`)
- `pairing.remote_hilang` (result: `confirm_required` | `confirmed`)

Setiap pergantian jalur menghasilkan tepat satu baris `jalur.pilih` atau `jalur.offline` (SC-003).

Larangan: token, `remote_authkey`, PIN, kode pairing, nama Wi-Fi, dan data anak tidak boleh muncul di baris log (FR-008, konsisten dengan spec 045).

Tambahan (M-2): `reselected` selalu dicatat sebagai `jalur.pilih`. `jalur.pindah_jaringan` hanya untuk `interrupted` dan `deferred`.

## 8. Permukaan FFI (UniFFI, `opg-core`)

Ini perluasan permukaan FFI yang menunggu persetujuan maintainer (Prinsip XI). Daftar lengkapnya:
- Fungsi: `choose_path(inputs: PathInputs) -> PathDecision`. Tidak ada fungsi lain.
- Record masukan: `PathInputs`, berisi field bagian 1.
- Record keluaran: `PathDecision`, berisi field bagian 2.
- Enum: `TailnetState` (`up`, `not_ready`, `down`, `key_rejected`) dan `PathKind` (`lan`, `retry_lan`, `tailscale`, `offline`).

Kanal status di bagian 6 bukan FFI. Kanal itu memakai protokol sinkron yang sudah ada dengan field aditif.

**Disetujui ulang, persetujuan asal dicabut karena perangkat dihapus:** aturan pemilihan LAN atau Tailscale ditempatkan di inti Rust (`opg-core`, berkas `code/opg-core/src/path.rs`), dengan empat field masukan `previous_kind`, `previous_chosen_at_ms`, `now_ms`, dan `sync_interrupted`. `last_choice_at_ms` berganti nama menjadi `previous_chosen_at_ms`.

**Disetujui ulang, persetujuan asal dicabut karena perangkat dihapus:** status `key_rejected` di dasbor (FR-013), kartu 2026-12-31 03:15 UTC, saran 4.
