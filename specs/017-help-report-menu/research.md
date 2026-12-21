# Research: Menu Bantuan, Laporan Masalah, dan Bahasa

**Feature**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md) | **Date**: 2026-12-22

Semua keputusan di bawah memakai dependensi yang sudah terpasang. Tidak ada dependensi baru.

## 1. Sumber string Android

- **Decision**: `values/strings.xml` berisi bahasa Indonesia (default). Tambah `values-en/strings.xml` dan `values-ms-rMY/strings.xml`. Pindahkan seluruh teks hardcoded dari `MainActivity.kt`, `BlockActivity.kt`, dan `QrScannerActivity.kt` ke sumber daya string.
- **Rationale**: Mekanisme standar Android. Lint `MissingTranslation`/`HardcodedText` dapat menegakkan kelengkapan. Bahasa Indonesia menjadi default karena kualifikasi default dipakai saat tidak ada terjemahan.
- **Alternatives considered**: Kamus Kotlin sendiri (ditolak: tidak terintegrasi dengan sistem, kehilangan lint). Library i18n pihak ketiga (ditolak: tidak perlu).

## 2. Pemilih bahasa Android (API 26-35)

- **Decision**: Pakai `AppCompatDelegate.setApplicationLocales(LocaleListCompat)` dari AppCompat 1.7.0. Tambah `res/xml/locales_config.xml` dan `android:localeConfig` di manifest untuk Android 13+. Untuk API 26-32, AppCompat menyimpan locale sendiri lewat metadata `autoStoreLocales`.
- **Rationale**: Satu API untuk semua versi. Pengguna juga mendapat pemilih bahasa di Pengaturan Android 13+. Pilihan bertahan setelah restart.
- **Alternatives considered**: Hanya `localeConfig` API 33+ (ditolak: perangkat lama tidak dapat memilih). Override `attachBaseContext` sendiri (ditolak: lebih banyak kode dan mudah salah).

## 3. Lokalisasi iOS

- **Decision**: Buat String Catalog `Localizable.xcstrings` dengan base language Indonesia. Simpan kode bahasa di `UserDefaults` dengan kunci `ui_language`. Terapkan `.environment(\.locale, Locale(identifier: kode))` di root view. Semua `Text("...")` memakai kunci yang dapat dilokalisasi.
- **Rationale**: String Catalog adalah cara resmi SwiftUI 6/Swift 6. Override environment mengganti teks dan format tanggal/angka (`Text(date, format:)`, `FormatStyle`) sekaligus.
- **Alternatives considered**: `NSLocalizedString` manual (ditolak: lebih verbose). Relaunch paksa (ditolak: buruk untuk pengguna).
- **Known limit**: Dialog sistem dan share sheet mengikuti bahasa sistem, bukan pilihan app. Dicatat di quickstart.

## 4. Lokalisasi dashboard

- **Decision**: Modul `src/i18n.ts` berisi kamus bertipe `id`, `en`, `ms-MY` dan fungsi `t(kunci)`. Simpan pilihan di `localStorage` kunci `pagari.language`. Ganti teks lewat atribut `data-i18n` dan fungsi render ulang. Format tanggal/angka memakai `Intl.DateTimeFormat` dan `Intl.NumberFormat` dengan locale aktif.
- **Rationale**: Proyek hanya TypeScript tanpa framework. Kamus bertipe memaksa kelengkapan kunci saat kompilasi.
- **Alternatives considered**: Library `i18next` (ditolak: 40 KB untuk kebutuhan kecil). Halaman terpisah per bahasa (ditolak: duplikasi DOM).

## 5. Penyusunan dan redaksi laporan di inti Rust

- **Decision**: Modul baru `code/opg-core/src/report.rs` dengan `ReportInput`, `DiagnosticItem`, `RenderedReport`, dan `build_report()`. Tipe input hanya menerima field yang diizinkan (allowlist). Tidak ada field token, nama perangkat, domain, isi pesan, atau lokasi di tipe. Nilai dirapikan: buang baris baru, batasi panjang, tolak karakter kontrol. `build_report()` menghasilkan subjek, body, nama berkas lampiran, dan tanda `needs_attachment` bila body melebihi 1.800 karakter.
- **Rationale**: Prinsip I dan VI: logika non-OS ditulis sekali di Rust dan diuji dulu. Allowlist pada tipe membuat kebocoran mustahil secara konstruksi, bukan hanya lewat filter. Ketiga app memakai fungsi yang sama sehingga format konsisten.
- **Alternatives considered**: Perakitan laporan di tiap platform (ditolak: tiga implementasi redaksi, risiko kebocoran). Regex redaction pada teks bebas (ditolak: rapuh; allowlist lebih kuat).
- **Testing**: Uji unit di `report.rs`: field wajib kosong, item opsional kosong dilewati, input panjang memicu lampiran, nilai dengan baris baru atau karakter kontrol dibersihkan, dan tipe tidak memiliki field sensitif (uji kompilasi).

## 6. Membuka email di tiap platform

- **Decision**:
  - Android: `Intent(Intent.ACTION_SEND)`, tipe `text/plain`, `EXTRA_EMAIL`, `EXTRA_SUBJECT`, `EXTRA_TEXT`, dan `EXTRA_STREAM` dengan `FileProvider` bila perlu lampiran.
  - iOS: `UIActivityViewController` dibungkus `UIViewControllerRepresentable`, dengan teks, subjek, dan berkas lampiran. Fallback `mailto:` bila share tidak tersedia.
  - Dashboard: tautan `mailto:` dengan subjek dan body terenkode, plus tombol unduh `Blob`.
- **Rationale**: `ACTION_SEND` lebih andal untuk lampiran daripada `ACTION_SENDTO`. iOS share sheet mendukung lampiran; `mailto` tidak. Dashboard cukup karena desktop.
- **Alternatives considered**: Library email pihak ketiga (ditolak: tidak perlu). SMTP langsung (ditolak: kredensial dan melanggar local-first).

## 7. Penyimpanan dan prioritas bahasa

- **Decision**: Satu kunci `ui_language` per platform. Urutan resolusi: pilihan tersimpan yang valid, lalu bahasa sistem bila didukung, lalu `id`. Kode yang didukung: `id`, `en`, `ms-MY`. Varian `ms` lain dipetakan ke `ms-MY`. Perubahan bahasa berlaku langsung tanpa restart.
- **Rationale**: Sesuai klarifikasi spec. Satu aturan diuji per platform.
- **Alternatives considered**: Bahasa sistem selalu menang (ditolak pengguna). Perlu restart (ditolak).

## 8. Strategi uji

- **Decision**: Uji dulu untuk redaksi dan format di `opg-core`. Uji unit resolusi bahasa di Android dan iOS. Uji `node --test` untuk kamus dan format dashboard. Gerbang manual di `quickstart.md` untuk membuka email di tiap platform.
- **Rationale**: Prinsip VI. Bagian yang tidak dapat diuji otomatis (share sheet) diberi langkah manual yang jelas.
- **Alternatives considered**: Uji UI otomatis penuh (ditolak: lambat dan rapuh untuk share sheet).
