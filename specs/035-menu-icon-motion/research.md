# Research: Tambah Ikon Menu dan Motion Android

**Tanggal**: 2026-12-28 | **Spec**: [spec.md](spec.md)

## R-001: Waktu maksimal respons visual optimistic UI

- **Decision**: Maksimal 100 ms setelah tombol ditekan.
- **Rationale**: SC-005 di spesifikasi menetapkan batas 100 ms. Ini adalah standar responsif UI umum yang masih terasa instan bagi pengguna, sesuai dengan tujuan optimistic UI memberikan rasa responsif dan instan.
- **Alternatives considered**: 50 ms (terlalu cepat, sulit diukur secara konsisten), 200 ms (masih terima tapi kurang responsif).

## R-002: Easing curve untuk animasi motion

- **Decision**: Ease-out (dimulai cepat, diakhiri lambat).
- **Rationale**: Ease-out adalah standar untuk animasi UI karena dimulai cepat dan perlahan-lambat di akhir, memberikan kesan halus dan responsif tanpa terlalu lambat. Konsisten dengan pandangan AirDroid fragment transitions yang digunakan sebagai referensi motion language Pagari.
- **Alternatives considered**: Linear (terasa mekikal), Ease-in (dimulai lambat, kurang responsif), Ease-in-out (lebih lambat secara keseluruhan).

## R-003: Sumber ikon menu

- **Decision**: Custom drawable XML di `res/drawable/`, tidak ada dependensi eksternal.
- **Rationale**: Konsisten dengan struktur Pagari yang sudah ada (ic_arrow_back, ic_chevron_right, ic_pagari_symbol semuanya custom drawable XML). Tidak menambah dependensi eksternal seperti Iconify yang terutama difokuskan pada web/JavaScript dan memerlukan konversi manual ke VectorDrawable Android. Sesuai Konstitusi: tidak menambah dependensi yang menuntut developer server atau akun berbayar.
- **Alternatives considered**: Iconify library (300k+ ikon, tapi JavaScript-only, perlu konversi manual ke VectorDrawable Android), PNG asset dari desainer (tidak vektor, tidak skala dengan layar berbeda).

## R-004: Status ikon dinamis

- **Decision**: Ikon berubah warna sesuai status (hijau aktif, merah ditolak, abu-abu nonaktif).
- **Rationale**: Ikon statis tanpa informasi status membuat pengguna buka layar detail hanya untuk mengecek apakah fitur aktif atau tidak. Ikon dinamis memberikan informasi status sekilas, mengurangi kognitif beban.
- **Alternatives considered**: Ikon statis tunggal (kurang informatif), teks status tambahan (menambah kebisingan visual).

## R-005: Aksesibilitas ikon (TalkBack)

- **Decision**: Setiap ikon memiliki contentDescription yang menjelaskan fungsi, bukan hanya nama ikon.
- **Rationale**: Tanpa contentDescription, pengguna TalkBack hanya mendengar nama ikon (misalnya "image") tanpa tahu fungsinya. Deskripsi aksesibilitas membuat aplikasi dapat digunakan oleh pengguna dengan kebutuhan khusus.
- **Alternatives considered**: Tidak ada contentDescription (tidak dapat diakses TalkBack), deskripsi default generik (kurang bermakna).

## R-006: Skeleton screen meniru tata letak asli

- **Decision**: Skeleton screen meniru tata letak konten asli (jumlah baris, posisi elemen).
- **Rationale**: Skeleton acak membuat perpindahan ke konten asli terasa kekakuan dan mengganggu. Skeleton yang meniru tata letak asli memberikan pengalaman muatan yang natural.
- **Alternatives considered**: Skeleton acak/garis sembarangan (kurang natural), tidak ada skeleton (layar kosong saat memuat, terasa beku).

## R-007: Optimistic UI dengan penanganan conflict

- **Decision**: Sistem menangani conflict data dengan prioritas pembaruan terbaru atau meminta konfirmasi pengguna.
- **Rationale**: Conflict antara optimistic state dan data aktual dapat menyebabkan data hilang atau tidak sinkron. Penanganan conflict mencegah kehilangan data dan kebingungan pengguna.
- **Alternatives considered**: Selalu menimpa data belakang (risiko kehilangan data), selalu meminta konfirmasi (menurunkan responsivitas optimistic UI).

## R-008: Motion enter dan exit layar

- **Decision**: Setiap layar memiliki animasi masuk (enter) saat pertama kali ditampilkan dan animasi keluar (exit) saat ditutup.
- **Rationale**: Layar yang muncul atau hilang tiba-tiba tanpa animasi membuat aplikasi terasa kasar. Animasi enter/exit memberikan kesan aplikasi yang premium dan terpadu.
- **Alternatives considered**: Hanya transisi antar layar tanpa enter/exit (layar muncul tiba-tiba), tidak ada animasi sama sekali (terasa kasar).

## R-009: Loading state gabungan skeleton dan optimistic UI

- **Decision**: Skeleton screen dan optimistic UI bekerja bersama — optimistic UI memberikan respons segera pada tombol, sementara skeleton screen menampilkan bagian yang masih memuat data.
- **Rationale**: Ketika aksi dan pemuatan data terjadi bersamaan, hanya salah satu state yang aktif akan membuat antarmuka terasa tidak utuh. Keduanya bersama memberikan pengalaman yang konsisten.
- **Alternatives considered**: Hanya optimistic UI tanpa skeleton (bagian memuat terasa kosong), hanya skeleton tanpa optimistic (tombol tidak merespons segera).

## R-010: Kurangi animasi

- **Decision**: Semua animasi dihentikan saat pengaturan kurangi animasi aktif.
- **Rationale**: Pengguna yang mengaktifkan kurangi animasi tidak ingin animasi decorative. Konten harus langsung tampil tanpa animasi.
- **Alternatives considered**: Animasi tetap berjalan meski pengaturan aktif (melanggar preferensi aksesibilitas pengguna).

## R-011: Sumber ikon menu (Lucide)

- **Decision**: Ikon menu memakai path Lucide (lisensi ISC) dari Iconify API, dikonversi offline menjadi VectorDrawable XML lokal di `res/drawable/` dengan stroke 2 dan tint tema. Tidak ada dependensi runtime.
- **Rationale**: Ikon garis minimalis dan konsisten, tetap berupa resource XML lokal tanpa library tambahan.
- **Alternatives considered**: Ikon tulis tangan (kualitas tidak konsisten), library Iconify runtime (menambah dependensi).

## R-012: Permukaan skeleton

- **Decision**: Skeleton diterapkan pada area diagnostik `ReportActivity` (6 baris) dan ringkasan izin `MainActivity` (2 baris). Keduanya dimuat asinkron dengan batas 5 detik.
- **Rationale**: Hanya area data yang benar-benar memuat yang menampilkan skeleton; tidak ada layar sinkronisasi remote terpisah di agen Android.
- **Alternatives considered**: Skeleton di seluruh layar (mengganggu aksi), layar sinkronisasi baru (menambah layar tanpa kebutuhan).
