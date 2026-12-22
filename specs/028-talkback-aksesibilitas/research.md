# Research: Dukungan TalkBack

## TalkBack sebagai pembaca layar

**Fakta:** TalkBack adalah `AccessibilityService` Android untuk pengguna tunanetra. Repo `google/talkback` adalah versi sumber terbuka dengan lisensi Apache-2.0. Aplikasi bisa memasang TalkBack dari Play Store atau memakai versi bawaan perangkat.

**Implikasi:** Proyek memakai TalkBack sistem. Tidak ada fork, bundel, atau patch. Lisensi Apache-2.0 hanya perlu dicatat bila kode disalin. Rencana ini tidak menyalin kode.

## Bisakah Pagari memakai keluaran TalkBack

**Fakta:** Satu aplikasi tidak dapat membaca ucapan atau fokus internal layanan aksesibilitas lain. Android membagikan `AccessibilityEvent` ke setiap layanan yang aktif secara terpisah.

**Keputusan:** Pagari tidak bergantung pada TalkBack. `AppMonitorAccessibilityService` tetap menerima event sendiri. Fitur ini hanya memastikan kedua layanan hidup bersama.

**Alternatif ditolak:**
- Fork TalkBack untuk mengambil data: berat, lisensi bercampur, dan melanggar semangat kontrol orang tua.
- Membaca log TalkBack: memakai API privat dan rapuh.

## Cara membuat UI dapat dipakai TalkBack

**Keputusan:** Pakai API framework standar:
- `contentDescription` atau teks yang sudah ada untuk label.
- `importantForAccessibility = NO` untuk ikon dekoratif.
- `accessibilityLiveRegion` untuk status berubah.
- `AccessibilityDelegate` untuk peran dan aksi.
- Fokus dialog: simpan pemicu, pindahkan fokus ke dialog, kembalikan saat ditutup.

**Alasan:** Cara ini tanpa dependensi baru dan berlaku di `minSdk 26`.

## Uji runtime

**Fakta:** TalkBack tidak berjalan di uji JVM. Uji butuh emulator atau perangkat dengan TalkBack.

**Hasil:** Walkthrough dijalankan di emulator Medium_Phone (API 37, arm64) dengan TalkBack sistem. Beranda, Izin, Laporan, Tentang, dialog privasi, dan bottom sheet lulus. Blokir dan Pemindai QR tidak dapat dibuka dari shell karena activity tidak diekspor, jadi ditinjau dari kode. Uji fokus dan aksi kembali memakai keyevent: 10 stop unik tanpa jebakan, ENTER membuka dialog, BACK mengembalikan fokus.

## Batas keamanan

**Keputusan:** TalkBack tidak boleh membuka kontrol penghentian di ponsel anak. Kontrol tetap tidak ada, bukan hanya disembunyikan.
