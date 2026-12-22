# Aksesibilitas Android

Aturan TalkBack untuk aplikasi anak. TalkBack yang dipakai adalah TalkBack sistem dari Google. Proyek tidak membundel atau mengubah TalkBack.

Versi: 1 | Tanggal: 2026-12-23

## Aturan

1. Setiap kontrol punya label yang menyebut tujuan dan perannya.
2. Satu baris daftar adalah satu fokus. Baris yang dapat diklik membacakan judul, ringkasan, dan status sekaligus. Anak-anak teksnya disembunyikan dari TalkBack.
3. Titik status berwarna bersifat dekoratif pada baris yang dapat diklik. Status masuk ke deskripsi baris.
4. Ikon dekoratif memakai `contentDescription = null` atau `importantForAccessibility = NO`.
5. Live region hanya untuk status yang berubah. `AnnouncementGate` mencegah pengumuman berulang.
6. Dialog memindahkan fokus ke isinya. Judul bottom sheet ditandai sebagai heading.
7. Urutan fokus mengikuti urutan visual.
8. Kontrol yang menghentikan pengawasan tidak ada di ponsel anak. TalkBack tidak boleh membukanya.

## Urutan fokus yang diharapkan

| Layar | Urutan |
|---|---|
| Beranda dan pasangkan | Status pasangan, kode, nama perangkat, baris lanjutan (host lalu port), pindai QR, pasangkan, panduan, baris izin, SOS, versi |
| Blokir | Judul (heading), pesan, petunjuk, minta pengecualian, ke beranda |
| Laporan | Kembali, judul, jenis, keluhan, harapan, langkah, dampak, pratinjau, diagnostik, peringatan, kirim, salin |
| Izin | Judul, penjelasan, banner, baris kapabilitas, selesai, lewati |
| Tentang | Kembali, judul, kartu aplikasi, baris laporan, dukungan, privasi, bahasa, lisensi |
| Pemindai QR | Pesan kamera, tombol masukkan manual. Pratinjau kamera disembunyikan dari TalkBack. |
| Bottom sheet | Judul (heading), opsi. Opsi terpilih membacakan "Dipilih". |

## Batas keamanan

TalkBack hanya membacakan. TalkBack tidak menambah aksi. Kontrol hentikan sesi fokus tetap tidak ada di ponsel anak.

## Catatan audit sebelumnya

Sumber: `local/design/android-ui-ux-package.md`. Skor 14/20. Dimensi Adaptivitas 2/4. TalkBack belum diuji runtime dan ditunda pada 23 Desember 2026.

## Catatan walkthrough

| Layar | Langkah | Hasil | Severity | Catatan |
|---|---|---|---|---|
| Pasangkan | Belum dijalankan | Tertunda | - | Butuh emulator atau perangkat |
| Beranda | Belum dijalankan | Tertunda | - | Butuh emulator atau perangkat |
| Blokir | Belum dijalankan | Tertunda | - | Butuh emulator atau perangkat |
| Laporan | Belum dijalankan | Tertunda | - | Butuh emulator atau perangkat |
| Tentang | Belum dijalankan | Tertunda | - | Butuh emulator atau perangkat |

Hasil: lulus, gagal, atau terblokir. Severity: critical, high, medium, low.

## Uji JVM

```bash
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
```

Uji helper ada di `app/src/test/java/org/openparentalguard/agent/ui/AccessibilityTest.kt`.
