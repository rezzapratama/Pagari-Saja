# Research: Polish UI/UX Android Pagari Saja

**Tanggal**: 2026-12-25 | **Spec**: [spec.md](spec.md)

## R-001: Menyimpan state sementara layar

- **Decision**: Gunakan ID stabil di `res/values/ids.xml` untuk input dan kontrol yang harus dipulihkan. Simpan state turunan seperti panel LAN terbuka dan himpunan diagnostik yang dilepas di `onSaveInstanceState`.
- **Rationale**: Android sudah memulihkan teks `EditText` dengan ID stabil. State turunan yang tidak direpresentasikan view membutuhkan Bundle eksplisit.
- **Alternatives considered**: Tim menolak penyimpanan ke SharedPreferences karena mengubah state permanen. Tim menolak ViewModel karena tidak perlu dan menambah lapisan.

## R-002: Pembaruan hitung mundur fokus

- **Decision**: Simpan referensi `message` di `BlockActivity`. Panggil pembaruan teks fokus dari `recheckFocus()` pada setiap tick satu detik. Perhitungan tetap memakai helper Rust `focusEffectiveNow` dan `focusRemainingMs`.
- **Rationale**: Timer sudah berjalan. Mengubah teks di tick yang sama menghindari thread atau timer kedua.
- **Alternatives considered**: Tim menolak timer terpisah karena duplikasi. Tim menolak salinan aturan sisa waktu di Kotlin karena melanggar Konstitusi I.

## R-003: Tampilan ikon bilah sistem

- **Decision**: `applyEdgeToEdgeInsets` mengatur `WindowInsetsControllerCompat.isAppearanceLightNavigationBars` dari resource mode terang/gelap. Jangan memakai attribute tema `windowLightNavigationBar` karena attribute itu membutuhkan API 27 sedangkan `minSdk` 26.
- **Rationale**: Compat controller menangani flag sistem pada API 26 dan seterusnya. Attribute tema saja tidak mencakup API 26.
- **Alternatives considered**: Tim menolak perubahan warna latar bilah navigasi karena token warna terkunci. Tim menolak attribute tema saja karena risiko API 26.

## R-004: Lokalisasi teks sistem dan diagnostik

- **Decision**: Tambah string di tiga locale. `Consent.notice(context, caps)` membentuk teks dari resource. `DeviceOwnerTier` mengambil pesan dukungan dari context. Pesan blokir situs, tombol batal dialog, dan label diagnostik memakai resource. Nilai status diagnostik dipetakan ke resource.
- **Rationale**: Teks yang terlihat pengguna harus mengikuti locale aplikasi, bukan locale perangkat atau teks Inggris tetap.
- **Alternatives considered**: Tim menolak hardcode tiga bahasa di Kotlin karena duplikasi dan melanggar paritas string. Tim menolak terjemahan di inti Rust karena inti tidak memiliki resource Android.

## R-005: Dokumen privasi per locale

- **Decision**: Simpan dokumen Indonesia di `res/raw/privacy.txt`, Inggris di `res/raw-en/privacy.txt`, dan Melayu di `res/raw-ms-rMY/privacy.txt`. `AboutActivity` membaca `R.raw.privacy` seperti sekarang.
- **Rationale**: Resolusi resource mengikuti locale aplikasi yang dibungkus `PagariActivity`. Isi tetap lokal dan dapat digulir.
- **Alternatives considered**: Tim menolak satu dokumen tiga bahasa karena dialog menampilkan teks yang tidak dipilih pengguna.

## R-006: Aksesibilitas TalkBack dan pemulihan QR

- **Decision**: Teks visual status boleh memakai simbol, tetapi `contentDescription` hanya memuat kalimat status. Pesan QR memakai live region. Dialog/panel QR menyediakan tombol coba lagi dan isi manual ketika izin ditolak atau kamera gagal.
- **Rationale**: Simbol dekoratif tidak boleh mengganggu ucapan pembaca layar. Pengguna membutuhkan aksi pemulihan yang jelas.
- **Alternatives considered**: Tim menolak penghapusan semua simbol karena mengubah umpan balik visual yang sudah dikenal. Tim menolak penghapusan tombol manual karena jalur pemulihan wajib ada.

## R-007: Validasi pairing dan urutan izin

- **Decision**: Validasi pairing memakai error field dan status utama. Urutan kapabilitas izin: belum aktif, aktif, tidak didukung. Layar izin memakai satu judul dan satu aksi utama; tombol Lewati hanya tampil pada kunjungan pertama, sedangkan Selesai selalu tersedia.
- **Rationale**: Error dekat field lebih jelas daripada Toast. Urutan mengikuti kemampuan yang bisa ditindaklanjuti lebih dulu.
- **Alternatives considered**: Tim menolak mempertahankan Toast karena menghilang dan tidak terbaca ulang. Tim menolak urutan alfabet karena menaruh kapabilitas tidak didukung sebelum yang bisa diperbaiki.

## R-008: Layout lebar dan inset sheet

- **Decision**: Bungkus toolbar dalam host berlebar maksimal 640 dp. Batasi lebar dialog bottom sheet dan pusatkan. Pasang listener inset sistem dan IME pada root sheet.
- **Rationale**: Tablet tidak boleh meregangkan kontrol tanpa batas. Opsi terakhir tidak boleh tertutup bilah navigasi atau keyboard.
- **Alternatives considered**: Tim menolak pengaturan lebar per layar karena duplikasi. Tim menolak mematikan edge-to-edge karena target SDK 35.

## R-009: Motion dan transisi

- **Decision**: Hapus `heroAnimator` logo tak berujung. Pertahankan masuk konten dan fade antar layar. Panggil `navigateFade` secara konsisten pada pembukaan dan penutupan layar sekunder.
- **Rationale**: Animasi dekoratif berulang tidak menambah pemahaman. Satu pola transisi memberi rasa konsisten.
- **Alternatives considered**: Tim menolak penghentian animasi setelah satu siklus karena menambah timer tanpa nilai. Tim menolak penghapusan semua motion karena umpan balik transisi tetap berguna.

## R-010: Batu uji dan kejujuran status

- **Decision**: Verifikasi utama memakai emulator API 37, uji JVM, build debug, paritas string, dan CI. API 26/28, vivo, Tecno, dan tablet dicatat PARTIAL atau BLOCKED sampai perangkat tersedia.
- **Rationale**: Ketiadaan perangkat tidak boleh menghentikan perbaikan kode. Tim tidak boleh memfabrikasi status lulus.
- **Alternatives considered**: Tim menolak menunggu perangkat fisik karena tidak tersedia. Tim menolak penandaan semua lulus dari emulator karena bukti berbeda.
