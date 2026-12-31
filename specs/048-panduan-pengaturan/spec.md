# Feature Specification: Panduan Pengaturan untuk Orang Tua

**Feature Branch**: `048-panduan-pengaturan`
**Status**: Draft (tahap specify dan clarify, belum ada kode)
**Input**: Orang tua awam harus bisa memahami dan memakai setiap pengaturan di Pagari, bukan hanya langkah kunci Tailscale.
**Scope prioritas**: Android (peran orang tua) dulu. Dashboard desktop opsional untuk orang tua.
**Referensi**: spec 017 (Menu Bantuan, Laporan, Bahasa) untuk menu dan kanal bantuan; spec 047 (data anak model C) untuk pola panduan kunci Tailscale di layar pairing. Spec ini merujuk pola tersebut dan tidak menduplikasinya.

## Gate SpecKit* (status)

- specify: draft ini ditulis dari inventaris kode main (lihat bagian Inventaris).
- clarify: pertanyaan dan jawaban di bagian Clarifications. Jawaban yang belum disetujui Rezza ditandai `PENDING`.
- analyze: BELUM DIJALANKAN. Gate tidak bisa dijalankan di sesi ini karena `.specify/extensions/` tidak ada di clone (lihat AGENTS.md, "Gate tidak bisa dijalankan = FAIL"). Tidak ada stamp yang ditulis. Status: FAIL sampai mesin gate tersedia di perangkat maintainer.

## Inventaris pengaturan di kode main

Hasil pembacaan kode, bukan daftar final. Setiap baris perlu verifikasi per layar sebelum implementasi.

### Android (peran orang tua dan anak, `code/android-agent/`)

| Layar / Activity | Isi utama | Penjelasan bantuan saat ini |
|---|---|---|
| MainActivity | Pilihan peran, status | Belum ada panduan |
| PairingClient / QrScannerActivity | Pairing, pindai QR, kunci | Pola panduan kunci Tailscale di spec 047 (rujuk) |
| PermissionActivity + PermissionCatalog (sekitar 40 izin) | Izin akses, status kesehatan | Belum ada panduan per izin |
| BlockActivity + BlockedCategories | Blokir aplikasi dan kategori | Belum ada panduan |
| FocusStore / FocusNotice | Mode fokus | Belum ada panduan |
| LocationTracker | Lokasi | Belum ada panduan |
| CallGuardService | Panggilan | Belum ada panduan |
| AppMonitorAccessibilityService | Pemantauan aplikasi (layanan aksesibilitas) | Belum ada panduan |
| ReportActivity | Laporkan masalah, diagnostik | Ada (spec 017) |
| AboutActivity | Tentang, versi | Ada (spec 017) |
| PagariActivity | Cangkang utama | Perlu verifikasi |

Catatan: string Android hanya 8 kunci `help.*` dan 237 string total. Teks Inggris dan Melayu tersedia di `values-en` dan `values-ms-rMY`.

### Dashboard (`code/desktop-dashboard/`, opsional untuk orang tua)

Sekitar 40 bagian pada `index.html` (dikutip dari `h2` dan `h3`), antara lain: Status anak, Perangkat terpasang, Pasangkan dan siap, Fitur pemantauan, Pengecualian, Peringatan kata kunci, Panggilan masuk, Aplikasi diblokir, Situs web diblokir, Katalog aplikasi, Daftar filter, Jam blokir, Mode fokus, Batas waktu harian, Zona lokasi, Peristiwa zona, Riwayat web, Laporan, Peta lokasi, Log audit, Notifikasi, Aktivitas mingguan, Panggilan dan SMS, Cadangan, Mode senyap, Bukti chat AI, Akses isi pesan, Sesi jarak jauh, Retensi data, Zona bahaya, Nomor SMS darurat, Frasa sandi dasbor, Preferensi, Tentang, Pusat Bantuan.

Temuan penting: `src/i18n.ts` hanya memuat 96 kunci `help.*`. Teks lain di dashboard tertulis langsung dalam bahasa Indonesia dan belum dapat diterjemahkan. FR-018 spec 017 menuntut semua teks tampil dapat diterjemahkan. Ini perlu dicatat sebagai hutang, bukan diselesaikan di spec ini.

## Clarifications

### Session 2026-12-31

- Q: Di mana panduan tampil? → A: PENDING. Pilihan dibawa ke Rezza sebagai satu keputusan (lihat bagian Keputusan).
- Q: Apakah panduan memakai sistem menu bantuan yang ada? → A: Ya. Diperluas dari spec 017 (kunci `help.*`, Pusat Bantuan), tidak membuat sistem kedua.
- Q: Berapa nomor spec? → A: 048. Nomor 036 sampai 047 sudah dipakai atau dipesan; 048 kosong di main dan di remote (diperiksa 2026-12-31).
- Q: Apakah isi panduan boleh diambil dari server pengembang? → A: Tidak. Panduan tersimpan di aplikasi (offline), sesuai tujuan tanpa server pengembang.
- Q: Apakah perubahan arsitektur atau fitur baru boleh diputuskan di sini? → A: Tidak. Rezza memutuskan dulu (aturan kerja 2026-12-30).

## Persyaratan (draft)

- **FR-001**: Setiap pengaturan yang terlihat orang tua MUST punya entri panduan dengan lima bagian: fungsi, kapan dipakai, langkah, apa yang terjadi di HP anak, dan batasan OS.
- **FR-002**: Panduan MUST berbahasa Indonesia sederhana. Semua teks lewat kunci terjemahan (id, en, ms-MY), sesuai `docs/i18n.md`.
- **FR-003**: Panduan MUST dapat dibaca tanpa server pengembang. Isi tersimpan di aplikasi.
- **FR-004**: Panduan untuk kunci Tailscale MUST merujuk spec 047 dan memakai pola yang sama, tidak menduplikasi.
- **FR-005**: Menu panduan MUST berada di Pusat Bantuan (spec 017), dapat dibuka dari setiap layar pengaturan.
- **FR-006**: Setiap pengaturan baru MUST gagal gate jika belum punya entri panduan (lihat bagian Pengaman).
- **FR-007**: Setiap tombol atau menu yang dijelaskan MUST punya aksi nyata dan menangani state Normal, Loading, Aktif, Error/Offline, dan Tidak Didukung OS (AGENTS, prinsip 4).
- **FR-008**: Teks panduan MUST tidak memuat token, kata sandi, alamat IP, atau ID perangkat nyata (AGENTS, "Catatan pengujian").

## Pengaman "tidak rilis tanpa panduan"

Usulan (belum disetujui): tes unit yang membaca daftar layar pengaturan dan memastikan setiap entri punya kunci panduan di `values/`, `values-en/`, dan `values-ms-rMY/`. Tes ini ikut CI core/Android. Tanpa tes ini, aturan hanya berupa kebiasaan.

## Keputusan yang dibawa ke Rezza

Bentuk panduan di layar (format: penjelasan inti, rekomendasi utama, perbandingan tiga opsi). Dikirim sebagai kartu keputusan setelah spec ini dipush.

## Di luar scope

- Desain ulang layar Android yang sudah baik (batasan Rezza, 2026-12-28).
- Tambahan fitur atau perubahan arsitektur (harus diputuskan Rezza dulu).
- iOS (fokus Android dulu).
