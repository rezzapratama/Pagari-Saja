# Research: Rapikan Tampilan Dashboard dan Wizard

**Feature**: 035-dashboard-wizard-polish

Catatan: angka baris di bawah sudah diverifikasi terhadap `code/desktop-dashboard/` pada 2026-12-28.

## 1. Token garis tepi kontrol

- **Decision**: Satu token bersama `--color-control-border` untuk semua garis tepi kontrol (input, textarea, select, button). Nilai awal terang `#7B8FA6`, gelap diukur saat tugas T003.
- **Rationale**: Garis tepi kontrol saat ini memakai `--color-text` di `src/styles.css` baris 747 (`input, select, textarea`) dan baris 760 (`button`). Kelompok checklist `.group` memakai `--color-border-soft` (baris 397). Tiga sumber berbeda membuat tepi tidak seragam. `#7B8FA6` sudah ada di `DESIGN.md` sebagai `border`.
- **Kontras terukur (T003, rumus WCAG)**: `#7B8FA6` di atas `#FFFFFF` = 3,32:1. Gelap `#8A8A8A` di atas permukaan gelap `#1F1F1F` = 4,77:1. Keduanya memenuhi acuan 3:1 untuk elemen non-teks. Kandidat gelap `#6B6B6B` hanya 3,09:1 dan `#777777` 3,68:1, sehingga nilai `#8A8A8A` dipertahankan.
- **Alternatives considered**: Tetap memakai tiga variabel dan menyelaraskannya satu per satu. Ditolak karena rawan berulang setiap ada kontrol baru.

## 2. Sudut dan tinggi kontrol

- **Decision**: Kelompok checklist `.group` memakai radius 12 px, sesuai `DESIGN.md`. Input dan select memakai tinggi yang sama.
- **Rationale**: FR-004 dan SC-002 menuntut blok yang sejajar. Radius `.group` saat ini 16 px (blok aturan sekitar baris 814 sampai 818, dikonfirmasi saat T011). `DESIGN.md` adalah sumber kebenaran desain.
- **Alternatives considered**: Mengubah `DESIGN.md` ke 16 px. Ditolak karena spec memakai 12 px sebagai acuan.

## 3. Layar kunci dan logo

- **Decision**: Hanya logo di layar kunci yang diperbesar. Elemen yang dituju adalah `.brand-mark` di dalam `.lock-card`, yaitu `index.html` baris 20 dengan `width="40" height="40"`. Targetnya 72 px, sekitar 1,8 kali ukuran sekarang. Angka ini cukup jelas dibanding 40 px, dan harus muat di dalam `.lock-card` (verifikasi di pratinjau).
- **Bukan target**: `hero-art` di `index.html` baris 102 (132 px) adalah hero dashboard, bukan layar kunci. Elemen itu tidak diubah.
- **Berkas ikon**: `pagari-symbol.svg` tidak diganti. Hanya ukuran tampilan yang berubah.
- **Evidence**: `src/main.ts` menampilkan `#lock-screen` dalam mode baca saja ketika IPC Tauri tidak ada. Perilaku ini dipertahankan.

## 4. Halaman pratinjau pengembangan

- **Decision**: `preview.html` di root `code/desktop-dashboard/` memuat `src/dev/preview.ts`. Sebelum memuat `main.ts` secara dinamis, `preview.ts` memasang objek `window.__TAURI_INTERNALS__` yang berisi fungsi `invoke` tiruan dengan data contoh. `main.ts` tidak diubah.
- **Rationale**: `main.ts` mengimpor `invoke` dari `@tauri-apps/api/core` sebagai `rawInvoke`. Pustaka itu meneruskan panggilan ke `window.__TAURI_INTERNALS__`. Dengan memasang objek itu lebih dulu, `main.ts` berjalan apa adanya.
- **Verifikasi**: Sebelum implementasi, pastikan pengecekan "tanpa IPC Tauri" di `main.ts` sekitar baris 520 memang membaca global yang sama. Bila tidak, pratinjau tidak boleh mengubah `main.ts`. Keputusan alternatif dicatat di plan untuk Rezza sebagai keputusan terpisah.
- **Release exclusion**: `vite build` memakai `index.html` sebagai entri (tidak ada `rollupOptions.input` tambahan), sehingga `preview.html` dan `src/dev/` tidak dikemas. SC-006 memeriksanya di folder sementara, bukan di `dist/` yang ada.
- **Alternatives considered**:
  - Melewati layar kunci dengan flag di `main.ts`. Ditolak karena menyentuh jalur keamanan dan berisiko ikut rilis.
  - Plugin Vite khusus. Ditolak karena menambah kompleksitas untuk satu halaman.
  - Menjalankan Tauri dev penuh. Ditolak karena tidak memberi data contoh dan tetap meminta frasa sandi.

## 5. Lebar jendela uji (SC-002)

- **Decision**: Dua lebar uji, 960 px dan 1280 px. Keduanya dicek di tema terang dan gelap.
- **Rationale**: Memberi angka konkret untuk "ukuran jendela yang didukung". Lebar minimum aplikasi perlu dicocokkan dengan `minWidth` di `src-tauri/tauri.conf.json` saat T029.

## 6. Dependensi dan kompatibilitas

- **Decision**: Tidak menambah dependensi. Pengujian memakai `node --test`.
- **Rationale**: Konstitusi melarang dependensi yang menuntut server atau akun berbayar. Skrip `test` sudah ada: `node --test src/*.test.ts`. Uji harus berada di `src/` agar glob ini menjangkaunya.
