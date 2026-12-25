# Data Model: Konsistensi Pengecualian untuk Aplikasi yang Diblokir Total

Tidak ada skema, field, atau format JSON baru. Model ini menjelaskan state yang sudah ada dan invarian yang ditegakkan perubahan ini.

## Paket blokir total

Daftar paket yang diblokir penuh oleh orang tua.

| Field | Tipe | Aturan |
|---|---|---|
| `blocked_packages` | `Vec<String>` | Disimpan di `SyncState` dan berkas `rules.json`. Nama paket dicocokkan persis seperti di inti. Daftar ini juga dikirim sebagai `blocked_packages` di payload aturan. |

## Pengecualian sementara

Izin berbatas waktu yang disimpan di state dashboard dan dikirim ke perangkat anak.

| Field | Tipe | Aturan |
|---|---|---|
| `package` | `String` | Nama paket aplikasi. Tidak boleh kosong. |
| `granted_at_ms` | `u64` | Waktu dinding pemberian. |
| `expires_at_ms` | `u64` | Waktu dinding kedaluwarsa. Durasi harus 1 sampai 3.600.000 ms (60 menit). |
| Tempat penyimpanan | `SyncState.app_exceptions` / `app-exceptions.json` | Tidak berubah. Pengecualian aktif disertakan sebagai `app_exceptions` di payload aturan. |

Aturan penerimaan baru:

- Di state dashboard, paket yang ada di `blocked_packages` MUST ditolak sebelum pengecualian dibuat. API kebijakan inti yang sudah ada tetap dapat menerima dan menyimpan pengecualian untuk paket itu, tetapi keputusan inti MUST menutup paket.
- Paket yang tidak ada di `blocked_packages` MUST mengikuti validasi durasi yang sudah ada.
- Penolakan MUST NOT mengubah daftar pengecualian di memori maupun berkas.

## Permintaan pengecualian

Permintaan tertunda dari perangkat anak.

| Field | Tipe | Aturan |
|---|---|---|
| `token` | `String` | Diisi ulang dengan token perangkat pengirim saat diterima. |
| `id` | `String` | ID permintaan dari perangkat anak. |
| `package` | `String` | Nama paket aplikasi. |
| `reason` | `String` | Alasan blokir dari perangkat, misalnya `blocked_package`, `time_limit_exceeded`, atau `downtime`. |
| `time_ms` | `u64` | Waktu permintaan. |
| Tempat penyimpanan | `SyncState.exception_requests` / `exception-requests.json` | Tidak berubah. |

Aturan keputusan:

- **Setujui (`approve=true`)**: memanggil aturan penerimaan pengecualian. Bila paket ada di `blocked_packages`, sistem mengembalikan galat dan mempertahankan permintaan di daftar. Sistem tidak mencatat audit persetujuan.
- **Tolak (`approve=false`)**: menghapus permintaan dari daftar dan mencatat audit penolakan. Tidak membuat pengecualian.

## Keputusan aplikasi

Hasil evaluasi satu paket oleh inti. Bentuk tipe dan enum tidak berubah.

| Keputusan | Alasan | Presedensi |
|---|---|---|
| `Close` | `BlockedPackage` | Alasan tertinggi. Menang atas pengecualian, fokus, batas waktu, downtime, dan selalu-diizinkan. |
| `Close` | `Focus` | Menang atas pengecualian sementara. |
| `Close` | `TimeLimitExceeded` | Boleh dibuka oleh pengecualian sementara aktif. |
| `Close` | `Downtime` | Boleh dibuka oleh pengecualian sementara aktif. |
| `Allow` | `Allowed` | Hasil normal atau pengecualian sementara aktif untuk batas waktu/downtime. |

## Siklus hidup

```text
Paket tidak terblokir --grant valid--> Pengecualian tersimpan
Paket tidak terblokir --grant tidak valid--> Galat, state tetap
Paket terblokir total --grant lewat state/sync--> Galat, state tetap, tidak ada entri baru
Paket terblokir total --grant lewat API inti--> Entri runtime tersimpan, keputusan tetap BlockedPackage
Permintaan tertunda --approve (paket terblokir)--> Galat, permintaan tetap tertunda
Permintaan tertunda --approve (paket tidak terblokir)--> Pengecualian tersimpan, permintaan dihapus
Permintaan tertunda --reject--> Permintaan dihapus, tanpa pengecualian
Pengecualian + paket masuk daftar blokir--> Pengecualian tetap tersimpan, keputusan BlockedPackage
Pengecualian + paket keluar daftar blokir--> Pengecualian berlaku lagi bila belum kedaluwarsa
```

## Invarian

- Tidak ada entri pengecualian baru di state dashboard untuk paket yang ada di `blocked_packages`. API inti dapat menyimpan entri runtime, tetapi tidak pernah membukanya.
- Pengecualian lama tidak dihapus dan tidak menyarangkan daftar blokir.
- Selama paket ada di `blocked_packages`, evaluasi selalu menghasilkan `Close` dengan alasan `BlockedPackage`.
- Pengecualian hanya dapat membuka blokir `TimeLimitExceeded` dan `Downtime`.
- Permintaan untuk paket blokir total tetap dapat ditolak.
- Galat tidak mengubah state di memori atau penyimpanan.
- Semua nama paket dicocokkan persis, sama seperti pencocokan `blocked_packages` di inti.

## Migrasi

Tidak ada. Data `app-exceptions.json`, `rules.json`, dan `exception-requests.json` yang ada tetap terbaca. Pengecualian lama untuk paket terblokir tetap dimuat, tetapi tidak membuka paket.
