# Research: Kesehatan Izin Anak

## D-001: Lokasi logika kesehatan izin

- **Decision**: Katalog kemampuan, aturan inti atau opsional, agregasi ringkasan, dan jendela peringatan tinggal di `opg-core::permission`.
- **Rationale**: Konstitusi Prinsip I mewajibkan logika non-OS ditulis sekali di Rust. Android hanya boleh membaca status izin sistem.
- **Alternatives considered**: Logika di Kotlin saja (ditolak: duplikasi saat iOS hadir). Logika di dashboard (ditolak: status harus dihitung di perangkat anak).

## D-002: Sumber status izin

- **Decision**: Shim Android membaca status OS untuk setiap kemampuan, lalu mengirim boolean atau `unsupported` ke inti. Inti memetakan ke `Active`, `Inactive`, atau `Unsupported`.
- **Rationale**: Hanya platform yang tahu status izinnya. Inti tetap deterministik dan dapat diuji tanpa perangkat.
- **Alternatives considered**: Inti memanggil API Android (mustahil, melanggar batas platform). Status disimpan lalu dipercaya (ditolak: FR-003 minta status nyata).

## D-003: Daftar kemampuan v1

- **Decision**: Delapan kemampuan.
  - Inti: `app_limit` (aksesibilitas + overlay), `usage_access`, `notification_access`, `accessibility`.
  - Opsional: `location`, `social_detection`, `website_restriction`, `battery_optimization`.
- **Rationale**: Empat inti cukup untuk menegakkan kebijakan dan laporan dasar. Sisanya sensitif atau bergantung perangkat.
- **Alternatives considered**: Semua inti (ditolak: lokasi dan situs bukan syarat perlindungan dasar). Hanya dua inti (ditolak: laporan pemakaian dan notifikasi kosong).

## D-004: Transport ringkasan ke orang tua

- **Decision**: Tambah `RecordKind::PermissionHealth`. Payload JSON ringkas dikirim lewat `SyncRecord` dan `SyncBatch` yang sudah ada.
- **Rationale**: Kontrak sinkronisasi sudah menangani enkripsi, batas 64 KB, dan retensi. Tidak perlu jalur baru.
- **Alternatives chosen**: Varian `RecordKind` baru (dipilih). Memakai `RecordKind::Event` dengan tipe di dalam JSON (ditolak: sulit dibedakan dan dipruning). Endpoint HTTP baru (ditolak: menambah permukaan protokol).
- **Revisi implementasi 2026-12-22**: `RecordKind::PermissionHealth` dipakai untuk penyimpanan lokal di perangkat anak. Snapshot dan peringatan dikirim ke dashboard sebagai field `permission_health` dan `permission_alert` pada status body yang sudah ada. Alasan: agen Android mengirim status lewat body JSON, bukan `SyncBatch`. Perilaku yang diminta spec tetap terpenuhi.

## D-005: Isi ringkasan

- **Decision**: Ringkasan berisi tingkat keseluruhan, daftar kemampuan mati, penyebab singkat, waktu periksa, dan versi aplikasi anak. Tanpa isi pesan, URL, atau nama aplikasi.
- **Rationale**: Orang tua butuh tindakan yang jelas. Data pribadi tidak menambah nilai. FR-014 dan FR-015 membatasi isi.
- **Alternatives considered**: Daftar lengkap semua status (ditolak: payload besar dan duplikatif). Hanya tiga status (ditolak: tidak menjelaskan penyebab).

## D-006: Peringatan pencabutan

- **Decision**: Fungsi murni di inti menggabungkan perubahan inti dalam jendela 60 detik. Layanan Android menyimpan satu status terakhir dan memanggil fungsi itu.
- **Rationale**: FR-017 menetapkan 60 detik. Fungsi murni mudah diuji dan tidak bergantung pada jam sistem.
- **Alternatives considered**: Kirim per izin (ditolak: spam). Jendela 5 menit (ditolak: terlalu lambat untuk perlindungan).

## D-007: Bentuk UI anak

- **Decision**: Satu `PermissionActivity` dipakai di dua titik masuk: onboarding pertama dan bagian Izin di `MainActivity`. Baris dibuat dari data katalog inti. Status diperiksa ulang di `onResume`.
- **Rationale**: FR-004 dan klarifikasi meminta daftar yang sama di dua tempat. Satu layar berarti satu sumber kebenaran. Pola view programmatic mengikuti `PagariViews`.
- **Alternatives considered**: Dua layar terpisah (ditolak: duplikasi). Compose baru (ditolak: proyek memakai view programmatic dan tidak ingin dependensi baru).

## D-008: Panel dashboard

- **Decision**: Dashboard membaca record `PermissionHealth` terbaru per anak lewat perintah Tauri yang sudah ada. TS menyusun baris dan mengurutkan yang bermasalah lebih dulu.
- **Rationale**: FR-016 minta semua baris dengan masalah di atas. Logika tampilan kecil dan bisa diuji di TS.
- **Alternatives considered**: Urutkan di inti (ditolak: urutan tampilan adalah keputusan UI). Panel baru di Rust (ditolak: dashboard memakai TypeScript dan Vite).

## D-009: Penyimpanan dan retensi

- **Decision**: Record kesehatan memakai penyimpanan yang ada dengan retensi default 30 hari. Ringkasan terbaru per anak dipakai untuk tampilan.
- **Rationale**: Ini bagian dari `RecordKind::ALL` dan pemruningan otomatis. Tidak ada tabel baru.
- **Alternatives considered**: Retensi khusus 7 hari (ditolak: belum ada kebutuhan). Simpan hanya di memori (ditolak: dashboard kehilangan status saat anak offline).

## D-010: Strategi uji

- **Decision**: Uji unit Rust untuk pemetaan status, ringkasan, dan jendela peringatan. Uji JVM Android untuk katalog dengan pembaca palsu. Uji instrumentasi di emulator untuk dua titik masuk dan pembaruan `onResume`. Uji TS untuk urutan baris dashboard.
- **Rationale**: Konstitusi Prinsip VI. Setiap lapisan diuji di tempatnya.
- **Alternatives considered**: Hanya uji manual (ditolak: status izin punya banyak kombinasi).

## D-011: Yang tidak diadopsi dari AirDroid

- **Decision**: Tidak meniru penyembunyian ikon, penyembunyian notifikasi, push cloud, dan live view WebRTC pada fitur ini.
- **Rationale**: Bertentangan dengan transparansi, arsitektur local-first, atau di luar cakupan spec.
- **Alternatives considered**: Semua diadopsi sekaligus (ditolak: melanggar kebijakan dan memperbesar risiko).

## D-012: Dorong status segera

- **Decision**: Layanan memeriksa status izin tiap 5 detik. Jika snapshot atau peringatan berubah, layanan langsung mendorong status. Sinkronisasi penuh tetap tiap 30 detik.
- **Rationale**: SC-003 dan SC-007 menuntut kurang dari 10 detik. Interval 10 detik tidak menyisakan margin jaringan.
- **Alternatives considered**: Interval 10 detik (ditolak: batas tanpa margin). Broadcast sistem (ditolak: tidak semua perubahan izin diumumkan). Hanya polling 30 detik (ditolak: gagal SC).
