# Research: Batas Fitur Lanjutan

## Q1. Snapshot kamera atau live view

**Decision:** Pertahankan snapshot satu kali. Live view video ditunda.

**Rationale:** Snapshot sudah ada, cukup untuk memeriksa keadaan, dan berakhir cepat. Video berkelanjutan menambah beban baterai dan jaringan, memperpanjang indikator privasi, dan memperbesar risiko penyalahgunaan.

**Alternatives considered:**
- Live view video: ditunda sampai ada kebutuhan nyata dan desain indikator yang jelas.
- Perekaman layar berkelanjutan: ditunda dengan alasan yang sama.

## Q2. Kata kunci saja, klasifikasi gambar, atau tunda

**Decision:** Pertahankan keduanya. Deteksi media sosial tambahan ditunda.

**Rationale:** Kata kunci menangkap teks; klasifikasi gambar menangkap gambar. Keduanya sudah berjalan lokal dan saling melengkapi. Menunda salah satunya menurunkan perlindungan tanpa menghemat banyak.

**Alternatives considered:**
- Kata kunci saja: ditolak karena gambar terlewat.
- Klasifikasi saja: ditolak karena teks terlewat.
- Tunda keduanya: ditolak karena keduanya sudah ada dan diuji.

## Q5. Kategori, daftar URL, atau tunda

**Decision:** Pertahankan kategori dan daftar URL. Mode blokir lain ditunda.

**Rationale:** Kategori menangkap banyak domain sekaligus; daftar URL menangani kasus khusus. Pengecualian orang tua dan gagal-tertutup sudah diuji. Keduanya saling melengkapi.

**Alternatives chosen:**
- Kategori saja: ditolak karena domain khusus tidak tertangani.
- Daftar URL saja: ditolak karena berat untuk daftar besar.
- Tunda: ditolak karena filter web adalah fitur utama.

## Pencatatan keputusan

**Decision:** Tiga keputusan dicatat di `docs/decisions.md` dengan tanggal, alasan, dan dampak.

**Rationale:** Konstitusi V menuntut keputusan arsitektur dapat diaudit. Catatan mencegah perdebatan ulang.
