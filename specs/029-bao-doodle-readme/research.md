# Research: Maskot Bao di README

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

## Keputusan 1 - Pakai endpoint SVG, bukan tautan playground

**Decision**: `https://ink-folk.vercel.app/api/v1/doodle/svg?seed=Bao&size=256&shape=rounded&background=transparent&scale=88&face=laugh&hair=cap`

**Rationale**: Tautan playground mengembalikan `text/html`. Endpoint SVG mengembalikan `200 image/svg+xml` (4.332 byte, `256x256`). Parameter `background=transparent` terbukti diterapkan.

**Alternatives considered**: Endpoint `/api/v1/doodle/png` (16.350 byte) ditolak karena lebih besar dan raster.

**Diperbarui**: Aset dipindahkan ke lokal `assets/brand/pagari-saja/mascot/bao.png` (PNG 256x256) agar README tidak bergantung pada host pihak ketiga. SHA-256 aset sama dengan berkas sumber.

## Keputusan 2 - HTML inline, bukan sintaks Markdown gambar

**Decision**: Blok `<p align="center">` berisi `<a>` dan `<img width="96">`.

**Rationale**: HTML memberi kontrol lebar dan tautan sekaligus. Sintaks Markdown `[![...](...)](...)` tidak bisa mengatur lebar tanpa atribut tambahan.

**Alternatives considered**: Markdown murni. Ditolak karena ukuran gambar tidak terkendali.

## Keputusan 3 - Escape ampersand

**Decision**: Tulis `&amp;` pada setiap pemisah parameter di atribut `src`.

**Rationale**: HTML mem-parse `&` mentah sebagai awal entity. `&amp;` mencegah parameter terpotong.

**Alternatives considered**: Markdown. Tidak dipakai karena Keputusan 2.

## Keputusan 4 - Posisi di bawah badge donasi

**Decision**: Sisipkan blok setelah baris badge Buy Me a Coffee, sebelum blok kutipan status.

**Rationale**: Mengikuti permintaan pengguna dan menjaga urutan visual: tombol donasi lebih dulu, maskot menyusul.

**Alternatives considered**: Di atas badge. Ditolak karena instruksi terakhir pengguna menyebut "di bawah".
