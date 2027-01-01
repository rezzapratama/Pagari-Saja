# Feature Specification: Panduan Pengaturan untuk Orang Tua

**Feature Branch**: `048-panduan-pengaturan`
**Status**: Draft (tahap specify dan clarify, belum ada kode)
**Input**: Orang tua awam harus bisa memahami dan memakai setiap pengaturan di Pagari, bukan hanya langkah kunci Tailscale.
**Scope prioritas**: Android (peran orang tua) dulu. Dashboard desktop opsional untuk orang tua.
**Referensi**: spec 017 (Menu Bantuan, Laporan, Bahasa) untuk kanal bantuan; spec 047 (data anak model C) untuk pola panduan kunci Tailscale. Spec ini merujuk pola tersebut dan tidak menduplikasinya.
**Inventaris per pengaturan**: `inventory.md` di folder ini (42 baris dasbor, 8 kemampuan, 6 layar Android).

## Gate SpecKit* (status)

- specify: draft ini, dengan inventaris per layar dari kode main.
- clarify: pertanyaan dan jawaban di bagian Clarifications.
- analyze: BELUM DIJALANKAN. Gate tidak bisa dijalankan di sesi ini karena `.specify/extensions/` tidak ada di clone (AGENTS.md: "Gate tidak bisa dijalankan = FAIL"). Tidak ada stamp yang ditulis. Status: FAIL sampai mesin gate tersedia di perangkat maintainer.

## Ringkasan inventaris

Angka dihitung dari kode main, bukan dari perkiraan:

- Dashboard: 42 baris (sebagian hanya tampilan data, 4 baris bertanda [lihat]), 36 judul bagian (`h2`), dan 16 `<section>`/`<dialog>` di `index.html`. Hanya 3 baris yang punya penjelasan (laporan, preferensi bahasa, Tentang). Sisanya tanpa penjelasan.
- Kemampuan izin: 8 (4 inti, 4 opsional) di `permission/catalog.rs`, dan 8 baris `cap_*` di layar izin Android. Keduanya sama.
- Android: 6 Activity di manifest. Hanya `PermissionActivity` yang memuat pengaturan orang tua (izin). `MainActivity` memuat pairing, SOS, dan ringkasan izin.
- Layanan latar (accessibility, notifikasi, sinkronisasi, lokasi, panggilan, dan lain-lain) bukan layar dan tidak punya pengaturan sendiri. Pengaruhnya ke orang tua lewat izin.
- Teks penjelasan yang sudah ada: 96 kunci `help.*` di dasbor (menu bantuan), 8 `help.*` di Android, `pair_guide_*` untuk pairing, dan `perm_impact_*` singkat untuk tiap kemampuan izin.

## Peran orang tua di Android

Main belum punya layar pemilihan peran. Di Android, dialog persetujuan orang tua hanya muncul saat pairing. Pemilihan peran dalam satu aplikasi masih draf di spec 038 dan belum masuk main. Akibatnya, ikon ? untuk pengaturan orang tua di Android bergantung pada layar yang belum ada. Yang bisa dikerjakan lebih dulu:

1. Ikon ? di layar izin Android (sudah ada 8 kemampuan dan 3 perangkat).
2. Ikon ? di pairing (`MainActivity`), dengan pola `pair_guide_*` dan spec 047.
3. Pengaturan lain di Android menunggu layar peran (spec 038).

## Clarifications

### Session 2026-12-31

- Q: Di mana panduan tampil? → A: Ikon ? di tiap pengaturan, membuka lembar singkat. Pusat Bantuan (spec 017) dipakai sebagai daftar pintu masuk. Tur layar pertama kali ditolak. (Kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNK34gHkFDuKQLJR84uUu7bzt, dipilih Rezza 2026-12-31.)
- Q: Apakah panduan memakai sistem menu bantuan yang ada? → A: Ya. Diperluas dari spec 017 (kunci `help.*`, Pusat Bantuan), tidak membuat sistem kedua.
- Q: Berapa nomor spec? → A: 048. Nomor 036 sampai 047 sudah dipakai atau dipesan; 048 kosong di main dan di remote.
- Q: Apakah isi panduan boleh diambil dari server pengembang? → A: Tidak. Panduan tersimpan di aplikasi, sesuai tujuan tanpa server pengembang.
- Q: Apakah perubahan arsitektur atau fitur baru boleh diputuskan di sini? → A: Tidak. Rezza memutuskan dulu (aturan kerja 2026-12-30).

## Persyaratan (draft)

- **FR-001**: Setiap pengaturan yang bisa diubah orang tua MUST punya entri panduan dengan empat bagian: fungsi, kapan dipakai, langkah, dan apa yang terjadi di HP anak.
- **FR-002**: Entri panduan MUST menyebut batasan OS hanya bila pengaturan itu memang punya batasan (misalnya izin yang tidak didukung di iOS atau Android versi tertentu). Pengaturan tanpa batasan tidak perlu bagian ini.
- **FR-003**: Panduan MUST berbahasa Indonesia sederhana. Semua teks lewat kunci terjemahan (id, en, ms-MY), sesuai `docs/i18n.md`.
- **FR-004**: Panduan MUST dapat dibaca tanpa server pengembang. Isi tersimpan di aplikasi.
- **FR-005**: Ikon ? MUST menjadi pintu masuk utama di setiap pengaturan. Pusat Bantuan (spec 017) MUST menjadi daftar semua entri panduan, dan MUST dapat dicari.
- **FR-006**: Panduan untuk kunci Tailscale MUST merujuk spec 047 dan memakai pola yang sama, tidak menduplikasi.
- **FR-007**: Setiap tombol atau menu yang dijelaskan MUST punya aksi nyata dan menangani state Normal, Loading, Aktif, Error/Offline, dan Tidak Didukung OS (AGENTS, prinsip 4).
- **FR-008**: Teks panduan MUST tidak memuat token, kata sandi, alamat IP, atau ID perangkat nyata.

## Pengaman "tidak rilis tanpa panduan"

Usulan: tes unit yang membaca daftar pengaturan (dari `inventory.md` atau kode) dan memastikan setiap entri punya kunci panduan di `values/`, `values-en/`, dan `values-ms-rMY/`. Tes ini ikut CI core/Android. Tanpa tes ini, aturan hanya berupa kebiasaan. (Belum disetujui; diajukan sebagai bagian plan.)

## Temuan yang tercatat

- Dashboard hanya punya 96 kunci `help.*`. Teks lain tertulis langsung dalam bahasa Indonesia, sehingga FR-003 dan FR-018 spec 017 belum terpenuhi. Dicatat sebagai hutang, bukan diselesaikan di spec ini.
- Dari 42 baris dasbor: 3 punya penjelasan, 1 sebagian, 4 hanya tampilan, dan 34 tanpa penjelasan sama sekali.

## Di luar scope

- Desain ulang layar Android yang sudah baik (batasan Rezza, 2026-12-28).
- Tambahan fitur atau perubahan arsitektur (harus diputuskan Rezza dulu).
- iOS (fokus Android dulu).
- Pemilihan peran orang tua di Android (spec 038, bukan spec ini).

## Yang tidak bisa diperiksa

Lihat bagian D di `inventory.md`: tampilan Android belum dirender, keadaan Loading/Error/Tidak Didukung belum diuji, daftar kemampuan dasbor dibentuk saat runtime, iOS belum diinventaris, dan pemetaan kebijakan `opg-core` ke layar dilakukan di tahap plan.
