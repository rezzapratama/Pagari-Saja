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

Dijalankan 2026-12-23 pada emulator Medium_Phone (Android 17, API 37) dengan TalkBack sistem terpasang. TalkBack aktif saat inspeksi awal. Aktivasi dan navigasi lanjutan memakai input langsung karena double-tap TalkBack di emulator headless tidak andal. Pohon aksesibilitas yang dibaca TalkBack sama.

| Layar | Langkah | Hasil | Severity | Catatan |
|---|---|---|---|---|
| Pasangkan dan beranda | Fokus berurutan; baris izin dibaca | Lulus | - | Satu fokus per baris. Status dibacakan sekali. Tombol overflow berlabel "More options". |
| Blokir | Uji instrumented dan traversal TalkBack | Lulus | - | 4 uji instrumented lulus. Traversal: 2 stop (minta pengecualian, ke beranda). BACK keluar ke launcher. Aktivasi semua kontrol belum diuji. |
| Laporan | Fokus berurutan; pratinjau | Lulus | - | Judul heading. Spinner membacakan nilai terpilih. Kolom memakai hint. |
| Tentang | Fokus berurutan; dialog privasi | Lulus | - | Baris bergabung. Dialog privasi punya judul, teks lokal, CLOSE, dan OPEN IN BROWSER. |
| Pemindai QR | Buka layar | Lulus | - | Pratinjau kamera tidak muncul di pohon TalkBack. Pesan kamera dan FILL MANUALLY terbaca. |
| Bottom sheet (bahasa) | Buka Tentang, lalu Bahasa | Lulus | - | Judul heading. Opsi aktif dibacakan "English. Selected". |

Hasil: lulus, gagal, atau terblokir. Severity: critical, high, medium, low.

Catatan lingkungan:
- APK awal gagal start karena `libopg_core.so` lokal basi. Jalankan `code/android-agent/scripts/build-native.sh` setiap simbol UniFFI berubah, lalu build ulang APK.
- Emulator API 37 memberi peringatan 16 KB page size untuk beberapa library native. Aplikasi berjalan dalam mode kompatibel.

## Uji interaksi keyboard (TalkBack aktif)

Dijalankan pada layar beranda dengan TalkBack sistem aktif.

| Uji | Langkah | Hasil |
|---|---|---|
| Jebakan fokus | DPAD_DOWN dari SCAN QR | Lulus. 10 stop unik: PAIR, panduan, lima baris izin, Permission health, SOS. Tidak ada jebakan. |
| Aktivasi | ENTER pada baris "Where is the pairing code?" | Lulus. Dialog panduan terbuka. |
| Fokus dialog | Setelah ENTER | Lulus. Fokus masuk ke isi dialog (ScrollView). |
| Aksi kembali | BACK saat dialog terbuka | Lulus. Dialog tertutup dan fokus kembali ke baris pemicu. |

Skor dimensi Adaptivitas: **3/4** (keputusan peninjau, 2026-12-23).

### Rubrik skor Adaptivitas

Empat kriteria, satu poin masing-masing.

| Kriteria | Poin | Bukti |
|---|---|---|
| Inset sistem dan IME benar | 1 | `applyEdgeToEdgeInsets`; layar beranda dan izin di emulator |
| Lebar baca dibatasi di layar besar | 1 | `PagariViews.cappedContentWidth` (640 dp) |
| Navigasi kembali dan orientasi benar | 1 | BACK menutup dialog; QR terkunci potret |
| TalkBack diuji penuh dengan aktivasi kontrol | 0 | 5 alur punya bukti runtime. Blokir: traversal 2 stop dan BACK lulus, aktivasi kontrol belum diuji. |

Total: 3/4. Kriteria keempat menjadi 1 setelah aktivasi kontrol di layar Blokir diuji.



## Uji JVM

```bash
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
```

Uji helper ada di `app/src/test/java/org/openparentalguard/agent/ui/AccessibilityTest.kt`.
