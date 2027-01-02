# Data Model: Jalur Koneksi Cerdas (036)

Keputusan: Rust menghitung keputusan dari masukan. Android menyimpan fakta status (jumlah percobaan, status shim, status sinkron terputus, penanda terdaftar) dan mengirimkannya sebagai masukan. Lihat `contracts/path-events.md`.

## Jalur koneksi (dihitung Rust, status disimpan Android)
- `kind`: `lan`, `retry_lan`, `tailscale`, atau `offline` (sesuai contracts bagian 2)
- `reason`: kode tetap dari `contracts/path-events.md` bagian 5
- `urgent`: `true` selama antrean SOS tidak kosong (FR-018). Hanya memengaruhi R3a.
- `cid`: Correlation ID pemilihan, satu per sinkron

Aturan: setiap sinkron menghasilkan tepat satu keputusan akhir yang dicatat. Tidak ada perbandingan dengan keputusan sebelumnya dan tidak ada jarak minimum (R7 dihapus 2027-01-02). `retry_lan` bukan keputusan akhir.

## Status shim Tailscale (dipegang Android, dilaporkan ke Rust)
- `tailnet_state`: `up` | `not_ready` | `down` | `key_rejected` (sesuai contracts bagian 1)
- `key_rejected` bertahan di penyimpanan sampai ada kunci baru atau node berhasil up (FR-020).
- Tidak berisi kunci atau token.

## Konfigurasi jalur jarak jauh
- Di dasbor, `remote.json`: `remote_host`, alamat Tailscale dari orang tua. Pairing ulang tidak menghapus berkas ini.
- Di HP: `remote_host`, sama dengan di dasbor saat pairing.
- `remote_authkey`: kunci sekali pakai (tidak pernah masuk log). Dihapus dari penyimpanan setelah pendaftaran tailnet berhasil (AMB-10), dan juga saat ditolak (AMB-18).
- Penanda terdaftar: ditulis hanya setelah pendaftaran berhasil. Gerbang node memakai penanda ini atau auth key (FR-016, I3).

Aturan: pairing ulang tanpa konfigurasi baru tidak menghapus nilai lama di HP. Penghapusan hanya bila respons membawa konfigurasi baru atau `remote_removal_confirmed` = true (FR-007, contracts bagian 6).

## Identitas dasbor
- `cert_pin`: pin sertifikat dasbor (SHA-256 dari sertifikat DER, hex huruf kecil, AMB-02). Bukan PIN pairing.
- `last_ip`: petunjuk saja, tidak dipakai sebagai identitas (FR-004).
- Nama pengumuman mDNS `pagari-` plus id acak: bukan bukti identitas (FR-019).

## Status jalur yang terlihat oleh sinkron
- `path_kind`: `lan` | `tailscale` | `offline` (contracts bagian 6)
- `path_reason`: diturunkan Android dari `tailnet_state` dan kode `reason` (contracts bagian 6, I4)
- `offline` berisi alasan tetap. Percobaan berikutnya dimulai saat sinkron berikutnya atau saat peristiwa jaringan diterima, yang memicu satu sinkron dengan jeda 1000 ms (FR-003, AMB-06). Tidak ada timer polling.
- Tailscale terpilih lalu gagal di tengah sinkron: `offline` dengan `no_tailscale` untuk sinkron itu saja (kontrak bagian 3, R9).
