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

36 bagian `h2` pada `index.html` (lihat inventaris terverifikasi) (dikutip dari `h2` dan `h3`), antara lain: Status anak, Perangkat terpasang, Pasangkan dan siap, Fitur pemantauan, Pengecualian, Peringatan kata kunci, Panggilan masuk, Aplikasi diblokir, Situs web diblokir, Katalog aplikasi, Daftar filter, Jam blokir, Mode fokus, Batas waktu harian, Zona lokasi, Peristiwa zona, Riwayat web, Laporan, Peta lokasi, Log audit, Notifikasi, Aktivitas mingguan, Panggilan dan SMS, Cadangan, Mode senyap, Bukti chat AI, Akses isi pesan, Sesi jarak jauh, Retensi data, Zona bahaya, Nomor SMS darurat, Frasa sandi dasbor, Preferensi, Tentang, Pusat Bantuan.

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

- **Dipilih (2026-12-31, kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK34gHkFDuKQLJR84uUu7bzt)**: Opsi A, ikon ? di tiap pengaturan. Membuka lembar singkat berisi fungsi, kapan dipakai, langkah, dan dampak di HP anak. Pusat Bantuan dipakai sebagai daftar pintu masuk (opsi B sebagai pelengkap). Opsi C (tur) ditolak.
- Lingkup pilihan ini hanya bentuk panduan di layar. Penambahan fitur atau perubahan arsitektur tetap perlu persetujuan terpisah.

## Di luar scope

- Desain ulang layar Android yang sudah baik (batasan Rezza, 2026-12-28).
- Tambahan fitur atau perubahan arsitektur (harus diputuskan Rezza dulu).
- iOS (fokus Android dulu).

## Inventaris terverifikasi (2026-12-31)

Dihitung dari kode, bukan dari ingatan. Angka ini menggantikan perkiraan di atas.

| Permukaan | Jumlah | Sudah ada penjelasan untuk orang tua |
|---|---|---|
| Dashboard: bagian `h2` di `index.html` | 36 | 1 (Pusat Bantuan, laporan, Tentang, Preferensi bahasa) |
| Dashboard: dialog/section tambahan | 16 (`<section>`/`<dialog>`) | 0 |
| Dashboard: kunci `help.*` di `i18n.ts` | 96 | hanya menu bantuan, bukan pengaturan |
| Android: Activity di manifest | 6 (Main, QrScanner, Permission, About, Block, Report) | 2 (About, Report) |
| Android: berkas string (id, en, ms-MY) | 237, 236, 236 | ada `pair_guide_*` untuk pairing saja |
| Android: kunci string `help`, `perm`, `pair`, `block`, `focus`, dll. | 126 | 8 `help.*` untuk bantuan |
| opg-core/Tauri: perintah `get_`/`set_`/`list_` dan lainnya | 77 | 0 |
| opg-core: `set_*` yang mengubah pengaturan | 20 | 0 |

Kesimpulan: dari sekitar 77 perintah dan 36 bagian dashboard, tidak ada pengaturan yang punya penjelasan khusus untuk orang tua. Satu-satunya contoh pola panduan ada di pairing Android (`pair_guide_*`) dan kunci Tailscale (spec 047).

### Yang tidak bisa diperiksa di sesi ini
- Tampilan layar Android (Compose) belum dirender. Jumlah layar Android dihitung dari manifest dan string, bukan dari navigasi nyata.
- Keadaan Loading, Error/Offline, dan Tidak Didukung OS belum diuji di perangkat.
- iOS (`code/ios-agent/`) belum diinventaris; fokus Android dulu.
- Daftar `opg-core` diambil dari pola nama, bukan dari kebijakan lengkap. Pemetaan 1:1 ke layar perlu dilakukan di tahap plan.
