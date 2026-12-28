# Draf perubahan DESIGN.md (035, perluasan 2026-12-28)

Berkas ini bukan `DESIGN.md` di root. Isi ini akan dipindahkan ke `DESIGN.md` saat implementasi, dalam PR yang sama dengan kode (FR-007).

## Token baru atau berubah

```yaml
# Tema gelap
text-secondary-dark: "#A6A6A6"   # teks tombol sekunder, Kembali; rasio ~5,8:1 terhadap #2A2A2A
hero-panel-dark: "<ditetapkan di render>"  # latar panel ilustrasi gelap; gambar aset tidak diganti
```

## Target sentuh

- Checkbox dan radio: minimal 24 px, atau area klik label diperluas (FR-013)

## Catatan

- Nilai `hero-panel-dark` dan susunan kotak ringkasan belum final. Keduanya ditetapkan dengan skill impeccable dan diukur dari render.
- Token `control-border` dan `radius-md` tidak berubah.
