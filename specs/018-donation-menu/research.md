# Research: Menu Donasi di Tiga App

**Fitur**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md)

## Keputusan 1 - URL disimpan per platform sebagai konstanta tetap

**Decision**: Simpan dua URL di `DonationLinks` pada Android (`ui/DonationLinks.kt`) dan iOS (`DonationLinks.swift`), serta langsung sebagai `href` anchor di dashboard. Tidak ada perubahan `opg-core`.

**Rationale**: URL adalah konfigurasi UI statis, bukan logika. Pola yang sama dipakai `support_email` di Android dan `SupportContact` di iOS. Menambah permukaan UniFFI dan perintah Tauri hanya untuk dua string menambah biaya siklus hidup tanpa manfaat. Kesamaan URL diverifikasi oleh pemeriksaan paritas di quickstart.

**Alternatives considered**:
- Konstanta di `opg-core` lalu diekspos lewat UniFFI: ditolak. Menambah API publik lintas bahasa untuk data statis.
- Satu berkas konfigurasi bersama di root repo yang dibaca saat build: ditolak. Menambah langkah build dan tooling baru.

## Keputusan 2 - Buka di browser luar

**Decision**: Android memakai `Intent.ACTION_VIEW`. iOS memakai `UIApplication.open`. Dashboard memakai anchor `target="_blank"` dengan `rel="noopener noreferrer"`.

**Rationale**: Browser luar menangani pembayaran, cookie, dan login penyedia. App tidak pernah melihat data pembayaran. Webview dalam app akan membawa risiko phishing dan penyimpanan kredensial.

**Alternatives considered**:
- Webview dalam app: ditolak. Menambah permukaan keamanan dan melanggar prinsip tanpa data pembayaran.
- SDK pembayaran DANA atau PayPal: ditolak. Berat, melacak pengguna, dan tidak diminta.

## Keputusan 3 - Layar donasi berisi dua pilihan

**Decision**: Android memakai dialog. iOS memakai `DonationView` SwiftUI. Dashboard memakai blok di grup Bantuan. Ketiganya menampilkan DANA dan PayPal berurutan.

**Rationale**: Spesifikasi meminta satu layar dengan dua pilihan dan teks sukarela. Dialog Android cukup dan tanpa activity atau manifest baru. iOS butuh view navigasi karena pola `NavigationLink` yang sudah ada.

**Alternatives considered**:
- Dua tautan langsung di grup Bantuan: ditolak. Tidak ada tempat untuk teks sukarela dan fallback salin.
- `Activity` khusus Android: ditolak. Menambah manifest, kelas, dan layout untuk satu dialog.

## Keputusan 4 - Fallback salin saat tautan gagal dibuka

**Decision**: Bila tidak ada penangan tautan, tampilkan dialog galat dengan tombol Salin tautan untuk URL penyedia yang gagal. Salinan memakai clipboard sistem dan konfirmasi singkat.

**Rationale**: Pengguna tetap bisa membuka tautan di perangkat lain. Ini menutup FR-009.

**Alternatives considered**:
- Pesan galat saja: ditolak. Tidak memberi jalan keluar.

## Keputusan 5 - Tidak ada QR, nominal kustom, atau pelacakan

**Decision**: Hanya dua tautan. Tidak ada gambar QR, nominal, riwayat donasi, atau analitik.

**Rationale**: Penyedia menangani halaman pembayaran. App tidak menyimpan state donasi.

## Keputusan 6 - Tampil di semua build untuk sekarang

**Decision**: Tidak ada flag build atau kondisi toko.

**Rationale**: App belum didistribusikan di Play Store atau App Store. Penghapusan saat rilis toko menjadi tugas terpisah. Menambah flag sekarang adalah spekulasi.

## Ringkasan yang perlu diklarifikasi ulang

Tidak ada. Semua kebutuhan teknis terjawab dari spec dan kode yang ada.
