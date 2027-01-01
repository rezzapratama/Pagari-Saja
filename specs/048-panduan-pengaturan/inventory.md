# Inventaris pengaturan per layar (048)

Dibaca dari kode `main` pada 2026-12-31. Setiap baris adalah satu hal yang bisa diubah orang tua, atau satu tampilan yang hanya menampilkan data (ditandai **[lihat]**).

Kode status penjelasan:
- **Tidak ada**: tidak ada teks penjelasan khusus untuk pengaturan itu.
- **Sebagian**: ada teks dampak atau judul, tetapi tanpa fungsi, kapan dipakai, dan langkah.
- **Ada**: sudah ada penjelasan lengkap (sejauh ini tidak ditemukan untuk pengaturan orang tua).

Perintah ditulis sebagai nama fungsi Tauri/opg-core yang dipanggil `main.ts`.

## A. Dashboard (`code/desktop-dashboard/index.html`, `src/main.ts`)

| # | Bagian | Nama yang tampil | Jenis kontrol | Perintah di balik | Dampak di HP anak | Status |
|---|---|---|---|---|---|---|
| D1 | Frasa sandi dasbor | Frasa sandi saat ini, baru, ulangi | Input teks + tampilkan | `change_passphrase` | Tidak ada langsung (mengunci dasbor) | Tidak ada |
| D2 | Frasa sandi dasbor | Buat kode pemulihan | Tombol | `create_recovery_code` | Tidak ada | Tidak ada |
| D3 | Layar kunci | Buka dasbor, Pulihkan dengan kode | Input + tombol | `unlock_dashboard`, `recover_dashboard`, `create_passphrase` | Tidak ada | Tidak ada |
| D4 | Tombol Kunci | Kunci | Tombol | `lock_dashboard` | Tidak ada | Tidak ada |
| D5 | Status anak | Tombol bantuan (hero) | Tombol | membuka Tentang | Tidak ada | Sebagian (hanya menuju Tentang) |
| D6 | Perangkat terpasang | Pilih perangkat anak untuk undangan, peran perangkat orang tua | Pilihan | `create_parent_invite` | Mengatur peran perangkat orang tua | Tidak ada |
| D7 | Perangkat terpasang | Tampilkan QR undangan, Salin alamat dan kode, Kode baru | Tombol | `new_pairing_code`, `create_parent_invite` | Perangkat baru bisa terpasang | Tidak ada (kecuali panduan pairing di Android, lihat A8) |
| D8 | Perangkat terpasang | Terima URI, Terima manual (host, port, kode) | Input + tombol | `accept_invite_uri`, `accept_invite_manual` | Menerima pasangan dari perangkat lain | Tidak ada |
| D9 | Perangkat terpasang | Hubungkan ke dasbor | Tombol | (hubungkan jarak jauh) | Jalur koneksi | Tidak ada |
| D10 | Perangkat terpasang | Path jarak jauh (opsional), Kunci auth, Simpan | Input + tombol | `set_remote_config` | Jalur Tailscale/LAN ke dasbor | Tidak ada (panduan kunci Tailscale ada di spec 047, belum di dasbor) |
| D11 | Perangkat terpasang | Cabut perangkat orang tua | Tombol | `revoke_parent_device`, `unpair_device` | Perangkat putus | Tidak ada |
| D12 | Fitur pemantauan | Daftar kemampuan (lokasi, panggilan, kata kunci, dll) | Saklar dinamis | `get_capabilities`, `set_capability` | Fitur ini aktif/mati di HP anak | Tidak ada. Daftar dibuat saat runtime, ID dari `permission/catalog.rs` (4 inti + 4 opsional). Lihat B1. |
| D13 | Permintaan pengecualian | Pilih perangkat, Muat, Terapkan, Muat ulang, Kirim ulang | Pilihan + tombol + JSON | `decide_exception_request`, `set_device_rules`, `get_device_rules` | Mengubah aturan perangkat | Tidak ada |
| D14 | Peringatan kata kunci | Kata kunci yang dipantau, Pantau | Input + tombol | `set_keywords`, `get_keywords` | Pemberitahuan saat kata kunci terdeteksi | Tidak ada |
| D15 | Panggilan masuk | Nomor yang diblokir, Blokir; nomor diizinkan, Izinkan | Input + tombol | `set_call_rules` | Panggilan dari nomor itu ditolak/diizinkan | Tidak ada |
| D16 | Aplikasi diblokir | Package yang diblokir, Blokir | Input + tombol | `set_blocked_apps`, `get_blocked_apps` | Aplikasi tidak bisa dibuka | Tidak ada |
| D17 | Situs web diblokir | Domain yang diblokir, Blokir | Input + tombol | `set_blocked_domains`, `delete_domain_entry` | Situs tidak bisa dibuka | Tidak ada |
| D18 | Katalog aplikasi | Cari aplikasi, ID, nama, kategori, domain, Simpan aplikasi | Input + tombol | `save_custom_app`, `delete_custom_app`, `set_app_selection` | Aplikasi masuk kategori blokir | Tidak ada |
| D19 | Katalog aplikasi | Ekspor, impor katalog (JSON) | Tombol + teks | `export_state`, `import_state` (katalog) | Tidak ada langsung | Tidak ada |
| D20 | Daftar filter | Path, nama, kategori, Pratinjau, Impor | Input + tombol | `apply_filter_import`, `set_filter_subscription_enabled`, `delete_filter_subscription`, `list_filter_subscriptions` | Daftar situs tambahan aktif | Tidak ada |
| D21 | Jam blokir | Waktu mulai, selesai, aktif, Tambah | Input waktu + saklar | `set_downtime` | HP anak terkunci di jam itu | Tidak ada |
| D22 | Mode fokus | Perangkat, durasi menit, aplikasi diblokir, Mulai, Hentikan | Pilihan + tombol | `start_focus_session`, `stop_focus_session`, `get_focus_session` | Aplikasi tertentu dibatasi selama sesi | Tidak ada |
| D23 | Mode fokus | Aplikasi selalu diizinkan, Selalu izinkan | Input + tombol | `set_always_allowed` | Aplikasi itu tetap bisa dipakai saat fokus | Tidak ada |
| D24 | Batas waktu harian | Package, batas menit, Atur batas | Input + tombol | `set_time_limits`, `get_time_limits` | Batas pemakaian per aplikasi | Tidak ada |
| D25 | Zona lokasi | Nama, lintang, bujur, radius, Isi dari lokasi, Tambah zona | Input + tombol | `set_zones`, `get_zones` | Pemberitahuan masuk/keluar zona | Tidak ada |
| D26 | Riwayat web | Hapus semua riwayat web | Tombol | `clear_domain_history` | Tidak ada langsung | Tidak ada |
| D27 | Laporan | Perangkat untuk laporan | Pilihan | `get_weekly_report` | Tidak ada (hanya tampilan) | [lihat] |
| D28 | Peta lokasi | Perangkat, Hapus riwayat | Pilihan + tombol | `list_location_history`, `clear_location_history` | Tidak ada langsung | Tidak ada |
| D29 | Log audit | Saring log audit | Input | `get_audit_log` | Tidak ada | [lihat] |
| D30 | Notifikasi, Aktivitas mingguan, Peringatan, Riwayat web, Peristiwa zona, SOS | Daftar | Tampilan | `get_notifications`, `get_weekly_report`, `get_sos_alerts`, `get_geofence_events` | Tidak ada | [lihat] |
| D31 | SOS | Tutup semua | Tombol | `dismiss_sos` | Tidak ada | Tidak ada |
| D32 | Cadangan | Frasa sandi cadangan, Ekspor, Impor | Input + tombol | `export_state`, `import_state` | Tidak ada langsung | Tidak ada |
| D33 | Mode senyap | Nyalakan/matikan | Tombol | `set_silent_mode`, `get_silent_mode` | HP anak tanpa pemberitahuan | Tidak ada |
| D34 | Bukti chat AI | Nyalakan/matikan, hapus bukti | Tombol | `set_chat_evidence`, `wipe_chat_evidence` | Menyimpan bukti chat AI | Tidak ada |
| D35 | Akses isi pesan | Nyalakan/matikan, minta isi | Tombol | `set_message_content_consent`, `request_message_content`, `get_message_content_consent` | Isi pesan bisa diminta orang tua | Tidak ada |
| D36 | Panggilan, SMS, dan kontak | Daftar | Tampilan | `get_comms` | Tidak ada | [lihat] |
| D37 | Sesi jarak jauh | Persetujuan, Perangkat, Jenis sesi (kamera), Mulai, Hentikan | Saklar + pilihan + tombol | `set_remote_session_consent`, `start_remote_session`, `stop_remote_session`, `get_remote_session_consent` | Anak harus setuju; sesi layar/kamera | Tidak ada |
| D38 | Retensi data | Jenis catatan, Hari retensi, Simpan, Pangkas, Hapus semua data | Pilihan + input + tombol | `set_retention_days`, `delete_all_records` | Data lama dihapus | Tidak ada |
| D39 | Nomor SMS darurat | Nomor, Simpan | Input + tombol | `set_emergency_contact`, `get_emergency_contact` | Tombol SOS mengirim SMS ke nomor ini | Tidak ada |
| D40 | Laporkan masalah | Jenis, dampak, apa terjadi, apa diharapkan, langkah, Pratinjau, Kirim, Salin, Unduh | Pilihan + teks + tombol | (lokal, tidak ke HP anak) | Tidak ada | Ada (spec 017, kunci `help.*`) |
| D41 | Preferensi | Bahasa antarmuka | Pilihan | (lokal) | Tidak ada | Ada (kunci `help.language`) |
| D42 | Tentang | Versi, alamat dukungan, kebijakan privasi | Tampilan + tombol | (lokal) | Tidak ada | Ada (spec 017) |

## B. Kemampuan dan izin (dibaca bersama dasbor dan Android)

| # | Kemampuan | Dasbor | Android (layar izin) | Pengaruh di HP anak | Status |
|---|---|---|---|---|---|
| B1 | accessibility (inti) | D12 | `cap_accessibility`, `impact_accessibility` | Layanan aksesibilitas aktif (dasar pemantauan aplikasi) | Sebagian (dampak singkat) |
| B2 | app_limit (inti, perlu accessibility) | D12 | `cap_app_limit`, `impact_app_limit` | Batas waktu aplikasi | Sebagian |
| B3 | usage_access (inti) | D12 | `cap_usage_access`, `impact_usage_access` | Akses penggunaan aplikasi | Sebagian |
| B4 | notification_access (inti) | D12 | `cap_notification_access`, `impact_notification_access` | Membaca notifikasi | Sebagian |
| B5 | location (opsional) | D12 | `cap_location`, `impact_location` | Lokasi HP anak | Sebagian |
| B6 | social_detection (opsional, perlu accessibility) | D12 | `cap_social_detection`, `impact_social_detection` | Deteksi aplikasi sosial | Sebagian |
| B7 | website_restriction (opsional, perlu accessibility) | D12 | `cap_website_restriction`, `impact_website_restriction` | Pembatasan situs | Sebagian |
| B8 | battery_optimization (opsional) | D12 | `cap_battery_optimization`, `impact_battery_optimization` | Agar layanan tidak dimatikan sistem | Sebagian |
| B9 | Panggilan (perangkat) | - | `perm_calls_*`, `perm_call_screening` | Pemantauan panggilan | Tidak ada (hanya status aktif/tidak didukung) |
| B10 | Komunikasi (SMS, kontak) | D36 | `perm_comms_*` | Akses SMS dan kontak | Tidak ada |
| B11 | Media (galeri) | - | `perm_media_*` | Akses media | Tidak ada |

Catatan B1 sampai B8: `permission/catalog.rs` mendefinisikan 8 kemampuan dan `PermissionActivity` menampilkan 8 baris `cap_*`. Keduanya sama, jadi tidak ada baris yang terlewat di layar izin.

## C. Android (`code/android-agent/app/src/main/java/org/openparentalguard/agent/`)

Layar yang benar-benar ada di manifest: 6 Activity (MainActivity, QrScannerActivity, PermissionActivity, AboutActivity, BlockActivity, ReportActivity). `ui/PagariActivity.kt` adalah kelas dasar, bukan layar. Folder `ui/` juga memuat komponen (PagariViews, PagariBottomSheet, dll), bukan layar.

| # | Layar | Isi | Pengaturan yang bisa diubah orang tua? | Status |
|---|---|---|---|---|
| C1 | MainActivity | Pairing, pindai QR, panel LAN, SOS, ringkasan izin, donasi, menu luapan (bantuan, bahasa, laporan, tentang) | Ya: pairing, izin lewat ringkasan | Sebagian: `pair_guide_*` dan `help.*` |
| C2 | QrScannerActivity | Pindai QR pairing | Tidak (alat bantu) | Tidak ada |
| C3 | PermissionActivity | Izin perangkat (B1 sampai B11), status aktif/tidak didukung | Ya: membuka izin di pengaturan sistem | Sebagian: dampak singkat |
| C4 | BlockActivity | Layar blokir di HP anak | Tidak (ditampilkan saat diblokir) | Tidak ada |
| C5 | ReportActivity | Laporkan masalah | Tidak (kanal bantuan, spec 017) | Ada |
| C6 | AboutActivity | Tentang | Tidak | Ada |

Layanan latar (bukan layar, tidak punya pengaturan sendiri): `AppMonitorAccessibilityService`, `CallGuardService`, `GuardNotificationListenerService`, `WebFilterService`, `SyncForegroundService`, `BootReceiver`, `GuardAdminReceiver`, `LocationTracker`. Pengaruhnya ke orang tua hanya lewat izin di C3.

### Peran orang tua di Android

Main Android belum punya layar pemilihan peran. Di `MainActivity` hanya ada dialog persetujuan orang tua saat pairing (`askParentConsent`). Pemilihan peran (orang tua atau anak dalam satu aplikasi) masih berupa rancangan di spec 038 (`specs/038-peran-orang-tua-anak`, lihat folder proyek) dan belum masuk main.

Akibat untuk ikon ?: di Android, ikon ? pada pengaturan orang tua bergantung pada layar yang belum ada. Yang bisa dikerjakan lebih dulu:
1. Ikon ? di C3 (izin, sudah ada 8 kemampuan + 3 perangkat) karena layarnya sudah ada.
2. Ikon ? di C1 untuk pairing (memakai pola `pair_guide_*` dan spec 047).
3. Pengaturan orang tua lain menunggu layar peran (spec 038) dan layar pengaturan di Android.

## D. Yang tidak bisa diperiksa di sesi ini

- Tampilan Compose/View Android belum dirender. Urutan dan keadaan tiap layar belum dilihat di perangkat.
- Keadaan Loading, Error/Offline, dan Tidak Didukung OS belum diuji.
- Kemampuan dinamis di D12 dibentuk saat runtime (`get_capabilities`); daftar final hanya bisa dipastikan dengan menjalankan dasbor.
- iOS (`code/ios-agent/`) belum diinventaris.
- `opg-core` punya kebijakan yang belum dipetakan semuanya ke layar (misalnya `PolicyProfile`, `FamilyRules`, `DomainMatcher`). Dicatat di sini, dipetakan di tahap plan.
- Dashboard `index.html` memuat 16 `<section>`/`<dialog>`. 36 `<h2>` adalah judul bagian utama, dan 16 itu termasuk dialog dan bagian bersarang. Tidak semua dialog dipetakan satu per satu.
