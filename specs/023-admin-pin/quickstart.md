# Quickstart: PIN Admin Dashboard

## Prasyarat

- Dashboard Pagari dapat dijalankan di komputer orang tua.

## 1. Uji otomatis

```bash
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings
cd code/desktop-dashboard && npm test
```

Hasil yang diharapkan: semua lulus.

## 2. Pasang PIN

1. Buka dashboard baru. Layar kunci harus tampil.
2. Masukkan PIN `123456` dua kali. Dashboard harus terbuka.
3. Tutup dan buka dashboard. PIN harus diminta.

## 3. Lindungi tindakan

1. Buka aturan perangkat, lalu terapkan perubahan. PIN harus diminta.
2. Masukkan PIN benar. Perubahan dijalankan.
3. Dalam 120 detik, ubah jam blokir. PIN tidak boleh diminta lagi.
4. Tunggu lebih dari 120 detik, lalu ubah konfigurasi jarak jauh. PIN harus diminta lagi.

## 4. Jeda

1. Masukkan PIN salah lima kali.
2. Percobaan berikutnya harus tertunda 30 detik.
3. Ulangi satu kali lagi. Jeda harus menjadi 60 detik.
4. Restart dashboard. Jeda harus tetap berlaku.

## 5. Pemulihan

1. Buat kode pemulihan. Catat kodenya.
2. Lupakan PIN, lalu pakai kode itu. Dashboard harus terbuka dan PIN dapat dibuat ulang.
3. Coba kode yang sama lagi. Harus ditolak.

## 6. Berkas

1. Buka berkas data dashboard.
2. Isinya hanya hash dan penghitung. PIN asli tidak boleh ada.
3. Rusakkan berkas itu, lalu buka dashboard. Dashboard harus menolak, bukan menampilkan layar pasang PIN baru.
