# Data Model: Jalur Koneksi Cerdas (036)

Keputusan: Rust menghitung keputusan dari masukan. Android menyimpan fakta status (keputusan terakhir dan waktunya, jumlah percobaan, status shim) dan mengirimkannya sebagai masukan. Lihat `contracts/path-events.md`.

## Jalur koneksi (dihitung Rust, status disimpan Android)
- `kind`: `lan`, `retry_lan`, `tailscale`, atau `offline` (sesuai contracts bagian 2)
- `chosen_at_ms`: waktu pemilihan (monotonik)
- `reason`: kode tetap dari `contracts/path-events.md`
- `cid`: Correlation ID pemilihan

Aturan penggantian: pilihan baru menggantikan pilihan lama bila jenisnya berbeda **dan** jarak sejak `chosen_at_ms` minimal 10 detik. Di dalam jendela 10 detik, pilihan sukarela yang berbeda ditahan dan dicatat sebagai `jalur.pindah_jaringan` dengan `deferred_min_gap` (kontrak bagian 3, R7). `retry_lan` dan `offline` tidak dihitung sebagai perpindahan.

## Status shim Tailscale (dipegang Android, dilaporkan ke Rust)
- `tailnet_state`: `up` | `not_ready` | `down` | `key_rejected` (sesuai contracts bagian 1)
- Tidak berisi kunci atau token.

## Konfigurasi jalur jarak jauh (`remote.json`)
- `remote_host`: alamat Tailscale dari orang tua
- `remote_authkey`: kunci sekali pakai (tidak pernah masuk log), dihapus dari penyimpanan setelah pendaftaran tailnet berhasil (AMB-10). Kunci yang ditolak juga dihapus (AMB-18), jadi tidak ada kunci yang tersimpan saat `key_rejected`.

Aturan: pairing ulang tanpa berkas ini tidak menghapus nilai lama. Penghapusan hanya setelah konfirmasi orang tua di dasbor (FR-007).

## Identitas dasbor
- `dashboard_id`: ID tetap
- `cert_fingerprint`: sidik sertifikat (bukan PIN pairing)
- `last_ip`: petunjuk saja, tidak dipakai sebagai identitas (FR-004)

## Status jalur yang terlihat oleh sinkron
- `kind`: `lan` | `retry_lan` | `tailscale` | `offline` (contracts bagian 2)
- `offline` berisi alasan tetap. Percobaan berikutnya dimulai saat sinkron berikutnya atau saat peristiwa jaringan diterima, yang memicu satu sinkron dengan jeda 1000 ms (FR-003, AMB-06). Tidak ada timer polling.
- Tailscale terpilih lalu gagal di tengah sinkron: `offline` dengan `no_tailscale` untuk sinkron itu saja (kontrak bagian 3, R9).
