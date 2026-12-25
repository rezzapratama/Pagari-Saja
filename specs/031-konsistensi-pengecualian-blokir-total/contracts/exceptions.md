# Contracts: Pengecualian dan Blokir Total

Kontrak ini tidak mengubah bentuk data. Kontrak menetapkan perilaku yang harus dipatuhi backend, sinkronisasi, dan sesi UI/UX berikutnya.

## 1. Perintah IPC Tauri `grant_app_exception`

**Request**

| Field | Tipe | Keterangan |
|---|---|---|
| `package` | string | Nama paket aplikasi. |
| `minutes` | number | Durasi pengecualian. Harus 1 sampai 60 menit. |

**Respons**

| Kondisi | Hasil |
|---|---|
| Paket ada di daftar blokir total | Galat `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.` State dan penyimpanan tidak berubah. |
| Paket tidak terblokir total, durasi valid | Sukses. Entri pengecualian baru disimpan atau mengganti entri paket yang sama, sama seperti perilaku lama. |
| Durasi 0 atau lebih dari 60 menit | Galat validasi durasi yang sudah ada. State tidak berubah. |

Kontrak penolakan FR-005 mencakup `SyncState::grant_app_exception`, perintah IPC `grant_app_exception`, dan perintah IPC `decide_exception_request`. API kebijakan inti diatur di bagian 4.

## 2. Perintah IPC Tauri `decide_exception_request`

**Request**

| Field | Tipe | Keterangan |
|---|---|---|
| `id` | string | ID permintaan tertunda. |
| `approve` | boolean | `true` untuk menyetujui, `false` untuk menolak. |
| `minutes` | number | Durasi persetujuan. Dipakai saat `approve=true`. |

**Respons**

| Kondisi | Hasil |
|---|---|
| `approve=true`, paket ada di daftar blokir total | Galat yang sama dengan `grant_app_exception`. Permintaan tetap tertunda. Tidak ada audit persetujuan. Tidak ada pengecualian tersimpan. |
| `approve=true`, paket tidak terblokir dan durasi valid | Sukses. Pengecualian tersimpan, permintaan dihapus, audit persetujuan dicatat. |
| `approve=false` | Sukses. Permintaan dihapus, audit penolakan dicatat, tanpa pengecualian. Berlaku juga untuk paket blokir total. |
| `id` tidak ditemukan | Galat permintaan tidak ada, sama seperti perilaku lama. |

## 3. Perintah IPC Tauri baca

Bentuk dan isi tidak berubah:

- `get_app_exceptions` mengembalikan daftar `TemporaryException` yang tersimpan.
- `get_exception_requests` mengembalikan daftar permintaan tertunda.
- `get_blocked_apps` mengembalikan daftar paket blokir total.

## 4. Kontrak kebijakan inti

- `decide_app` memberi `Close` dengan alasan `BlockedPackage` bila paket ada di `blocked_packages`.
- `PolicyEngine::grant_exception` tetap dapat menerima dan menyimpan pengecualian runtime untuk paket blokir total. Entri itu tidak pernah mengubah keputusan menjadi `Allow` dan bukan bagian dari jalur penolakan FR-005.
- `decide_app_at` mempertahankan `BlockedPackage` walau ada pengecualian aktif dari state runtime atau `rules.app_exceptions`.
- Pengecualian sementara hanya mengubah keputusan `TimeLimitExceeded` dan `Downtime` menjadi `Allow` selama jendela aktif.
- Fokus tetap menang atas pengecualian sementara.
- `BlockedPackage` tetap menang atas `always_allowed` dan fokus.
- Payload JSON aturan tetap memuat `blocked_packages` dan `app_exceptions` dengan bentuk yang sama. Payload lama yang memuat pengecualian untuk paket blokir total tetap ditutup oleh evaluasi inti.

## 5. Kontrak sinkronisasi

- Payload `/rules` tidak berubah bentuk.
- Pengecualian baru untuk paket blokir total tidak dapat dibuat lewat state, sehingga tidak dikirim.
- Pengecualian lama yang masih tersimpan boleh tetap dikirim. Perangkat anak mengabaikannya selama paket ada di `blocked_packages`.
- Setelah paket keluar dari `blocked_packages`, pengecualian lama yang belum kedaluwarsa berlaku kembali untuk batas waktu dan downtime.

## 6. Batas untuk sesi UI/UX

- Backend adalah pengaman terakhir. Semua percobaan pemberian atau persetujuan tetap ditolak walau UI salah menampilkan kontrol.
- UI MUST menentukan status kontrol dari `get_blocked_apps` (atau alasan blokir yang relevan di perangkat), bukan dari mem-parsing teks galat.
- UI sesi `impeccable` MUST menyembunyikan atau menonaktifkan kontrol untuk paket blokir total serta menampilkan alasan jelas dalam bahasa Indonesia, Inggris, dan Melayu yang dapat dibaca pembaca layar.
- Teks galat backend berbahasa Indonesia. UI boleh menampilkan alasan terlokalisasi sendiri.
