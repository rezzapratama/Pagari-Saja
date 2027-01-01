# Data model

Brankas (`vault`), JSON berversi:

| Field | Isi |
|---|---|
| `version` | 1 |
| `id` | acak per brankas; nama akun rahasia perangkat di penyimpanan sistem operasi |
| `committed` | `true` hanya setelah basis data ada (dashboard baru) atau setelah pemindahan diverifikasi |
| `pin` | `salt`, parameter Argon2id, `uses_device_secret`, `nonce`, kunci data terbungkus |
| `recovery` | `salt`, `nonce`, kunci data terbungkus |
| `extra` | kosong; tempat pembungkus tambahan (tahap biometrik) |
| `entries` | nama rahasia → `nonce`, ciphertext |

- AAD setiap ciphertext memuat `version` dan nama slot atau entri, sehingga tidak bisa ditukar.
- `pin`: Argon2id lalu HKDF dengan rahasia perangkat. `recovery`: HKDF-SHA256 dari kode 128 bit dengan salt.
- Satu objek brankas di balik satu mutex; baca-ubah-tulis di dalamnya; kunci berkas antarproses (penanda satu-proses).
- Status dan tindakan saat mulai: tabel di spec.md. Brankas yang tidak bisa diurai selalu ditolak.
- Hitungan salah tetap di berkas kunci layar; field hash dihapus setelah komit. Status "sudah diatur" dan "kode tersedia" ditentukan oleh brankas.

## Isi `entries`

| Entri | Wajib setelah komit |
|---|---|
| sertifikat dan kunci sertifikat server (berkas sertifikat publik ditulis ulang dari brankas saat buka) | ya |
| kunci tanda tangan pemilik | ya |
| kunci basis data | ya |
| kunci pengenal semu | ya |
| daftar perangkat terpasang, daftar pelepasan | ya (boleh daftar kosong) |
| izin orang tua kedua, sesi orang tua, konfigurasi jarak jauh | tidak |
| arsip data versi lama, catatan lama yang rusak | tidak |
| daftar `migrated`: HMAC (kunci di brankas) atas berkas lama yang sudah dipindahkan | tidak; penghapusan sisa dilanjutkan sesudah buka pertama, lalu daftar dikosongkan |

Entri wajib yang hilang adalah galat (FR-015).

## Berkas lama saat pemindahan

| Berkas lama | Tidak ada | Ada tetapi tidak terbaca |
|---|---|---|
| `storage.key` | `state.db` juga tidak ada (data era JSON): buat kunci baru. `state.db` ada: tidak komit | tidak komit |
| `state.db` | pakai data JSON; kosong bila tidak ada | tidak komit |
| kunci tanda tangan pemilik | tidak ada izin orang tua kedua: buat baru. Ada: tidak komit | tidak komit |
| sertifikat dan kuncinya | tidak ada perangkat terpasang: buat baru. Ada: tidak komit | tidak komit |
| daftar perangkat, daftar pelepasan | daftar kosong | tidak komit |
| izin orang tua kedua, konfigurasi jarak jauh | kosong | komit; disimpan sebagai arsip, dianggap kosong, orang tua diberi tahu |
| sesi orang tua | kosong | dibuang; sesi dibuat ulang |

Kunci pengenal semu selalu dibuat saat pemindahan. "Tidak komit" berarti galat dengan coba lagi (FR-021).
