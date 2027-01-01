# Implementation Plan: Pembatalan pairing dari perangkat anak

**Branch**: `claude/spec-045-ulang` | **Date**: 2026-12-31 | **Spec**: [spec.md](./spec.md)

## Summary

Dashboard orang tua menerima permintaan pembatalan pairing dengan token dan kode pembatalan, lalu menghapus pairing yang baru dibuat dan belum pernah menerima status. Penanda "sudah menerima status" disimpan ke disk sebelum diubah di memori. Alasan kegagalan sesi kamera dipisah ke spec 046. Cabang ini dimulai ulang dari `origin/main` (`6ddc0fe`). Tidak ada kode lama yang dibawa. Setiap perubahan kode ditulis setelah tes merah.

## Technical Context

**Language/Version**: Rust 2021 (desktop src-tauri); Kotlin (Android, minSdk 26, JDK 17)
**Primary Dependencies**: tiny_http (TLS), serde, rustls-pki-types (desktop); `TlsPinning` (Android)
**Storage**: `paired-devices.json` (berkas data pairing dashboard orang tua). Tidak ada migrasi: field baru memakai `#[serde(default)]`
**Testing**: `cargo test --lib` (desktop src-tauri), `cargo test` (opg-core, ANL-06), `./gradlew testDebugUnitTest assembleDebug` (Android)
**Target Platform**: dashboard orang tua desktop (Tauri), perangkat anak Android
**Project Type**: monorepo multi-platform
**Performance Goals**: pembatalan selesai dalam satu permintaan ke alamat LAN dashboard (bukan Tailscale). Perangkat anak menunggu paling lama 5000 ms (tes T033). Dashboard tidak menambah batas.
**Constraints**: kontrak aditif; tanpa server developer; tanpa rahasia di log
**Scale/Scope**: satu permintaan baru, satu penanda baru di pairing, satu panggilan di aplikasi perangkat anak

## Constitution Check

*GATE: lulus sebelum Phase 0. Dicek ulang setelah Phase 1.*

| Prinsip | Status | Catatan |
|---------|--------|---------|
| I. Inti Bersama, Shim Tipis | Lulus | Pemetaan dialog Kotlin (`consentChoiceOf`, `shouldSendCancel`) hanya menerjemahkan pilihan tombol menjadi sinyal, bukan aturan bisnis; aturan pembatalan tetap di `opg-core`. Perubahan data pembatalan dan penanda dihitung sebagai fungsi murni di `opg-core` (`cancel_transition`, `status_seen_transition`). Adaptor desktop hanya mengunci, menulis berkas, mengganti memori, dan mencatat log. Penghitung kegagalan dan aturan kunci (5 kegagalan, 60 detik) dipindah ke fungsi murni `opg-core` dan dipakai bersama `/pair` dan `/cancel-pair`; adaptor hanya menyimpan penghitung dan waktu (C5, koordinator 2026-12-31). Kotlin hanya memetakan pilihan dialog ke permintaan (C6, koordinator 2026-12-31). |
| II. Tanpa Server Developer | Lulus | Semua lewat LAN. Permintaan pembatalan tidak lewat Tailscale (A-5, M-6). Tidak ada layanan baru. |
| III. Local-First | Dilanggar, disetujui (lihat Complexity Tracking) | SMS cadangan SOS bisa keluar saat `/status` gagal. Data lain tidak keluar dari perangkat. |
| IV. Enkripsi End-to-End | Kode 045 lulus. Utang `/rules` dan `/release` masuk pengecualian disetujui Rezza (C3, 2027-01-01, lihat Complexity Tracking) | Permintaan `/cancel-pair` menaruh token dan kode pembatalan di isi permintaan, tidak di path URL. Tes T014 memeriksa URL dan T019 memeriksa isi log. `/rules` dan `/release` (token di path URL) tidak diubah 045, dicatat sebagai utang di Catatan Risiko Residual, ditunda ke spec 047 (C2, koordinator 2026-12-31). Pemicu SMS cadangan yang baru (saat `/status` gagal) tidak menambah jalur: kanal dan isi SMS tetap, hanya peringatan SOS tanpa token atau kode (keputusan 2027-01-01). |
| V. Terbuka dan Dapat Diaudit | Lulus | Pembatalan yang berhasil dicatat di log audit tanpa rahasia. Utang `/release` dan `/rules` dicatat di bagian Risiko Residual. |
| VI. Test-First untuk Logika Inti | Lulus untuk logika inti dan kabel UI. Kabel UI dites lewat tes instrumentasi `MainActivityConsentWiringTest` di emulator (A1, koordinator 2027-01-01) | Setiap perubahan logika inti didahului tes merah. Fungsi murni `shouldSendCancel` (T025) dan pemetaan `ConsentChoice` (T025b) diuji. Keputusan cabang `isFinishing` dan tombol BATAL ada di fungsi murni `consentChoiceOf` (T025b) yang diuji. Kabel UI `MainActivity` dites lewat `MainActivityConsentWiringTest` (T026c). CI tidak menjalankan connectedAndroidTest, jadi hasilnya dicatat dari emulator (A1, koordinator 2027-01-01). Bila gradle lokal tidak tersedia (T002, T003), bukti Android datang dari CI pada PR. |
| VII. Tanpa Rahasia di Repositori | Lulus | Tes memakai nilai contoh. Tidak ada rahasia baru di repo. |
| VIII. Kode Rapi dan Modular | Lulus | Empat PR, masing-masing satu tujuan: PR-0 refaktor penghitung, PR-1 jawaban gagal `/status`, PR-1b rotasi kode pairing (dipisah dari pembatalan, C-1 opsi 1, koordinator 2027-01-01), PR-2 pembatalan pairing. Tanpa pengecualian. Alasan kamera dipisah ke spec 046. |
| IX. Penanganan Galat Konsisten | Dilanggar, disetujui Rezza untuk pembersihan aturan (catatan nomor 2). Audit hanya setelah komit berhasil, tanpa pengecualian (lihat Complexity Tracking) | Operasi komit tunggal: simpan daftar pairing. Rotasi kode pairing: hitung di salinan, simpan, lalu ganti memori dalam satu penguncian. Tidak lagi melanggar IX (C1 pilihan B, 2027-01-01). Sebelum itu state lama utuh (T013c, T013d, T013e). Setelah itu, aturan yatim dibersihkan dan tidak berlaku (T013f, T013l). Pesan untuk orang tua berbahasa Indonesia; kode mesin Inggris sebagai pengenal API di samping pesan Indonesia, tanpa menggantikan pesan (C4, koordinator 2026-12-31). |
| X. Kompatibilitas Terjaga | Dilanggar, disetujui (lihat Complexity Tracking) | perubahan status 500 (`/status` menjawab 500 saat simpan gagal) disetujui Rezza 2026-12-29 opsi A (cmsg_016kTmogb9rJ9QiMZT9oyoNK2Ew897WwpfWwKf5Y91rgYX, 2026-12-29 17:49 UTC; kartu renewal 2027-01-01 (cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW) nomor 1 memperbarui catatan cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc). Jalur migrasi perangkat anak lama: jawaban non-2xx dianggap galat, dicoba lagi pada tick berikutnya tanpa kehilangan data (`SyncClient.kt` baris 179 dan 366; tes T027b). Versi protokol status `2` (T028c, T028d), rollback ada di plan. Keputusan koordinator 2026-12-31. Jalur migrasi eksplisit (F-02, opsi A): perangkat versi lama menerima 500 dan mencoba lagi; bila ada SOS tertunda, SMS cadangan ikut terkirim, dicatat sebagai pengecualian di Complexity Tracking. Rujukan persetujuan Rezza: cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA. |
| XI. Arsitektur Beku Tanpa Persetujuan | Keputusan spec yang disetujui (kartu 2027-01-01 nomor 4), bukan pelanggaran baru | Permintaan pembatalan disetujui maintainer Rezza (2026-12-29, cmsg_016kTmogb9rJ9QiMZT9oyoNK93z1yBZXdMVcpDbxdhZbiq; kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M), cakupan hanya permintaan ini. Usulan, dampak, alternatif, dan rollback ada di bagian Usulan Prinsip XI. Kartu 2027-01-01 07:28 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW), pertanyaan "Apakah izin kerja dan merge yang pernah Anda berikan masih berlaku?", pilihan "Ya, keempatnya masih berlaku". Nomor 4 di kartu itu berbunyi: "Keputusan spec 036, 045, dan 047 yang sudah Anda setujui, termasuk dua pengecualian di spec 045." |
| XII. Pemisahan Folder | Lulus | Berkas berada di folder yang sudah ada. |
| XIII. Kebersihan Repositori | Lulus | Ringkasan hasil uji tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak); catatan mentah di `.specify/bugs/` (lokal, diabaikan git). |

**Hasil**: Prinsip I, X, dan XI lulus. Prinsip III dan IX (pembersihan aturan) disetujui Rezza. Prinsip IV lama dicatat sebagai utang. Audit hanya setelah komit, sehingga Prinsip IX tidak punya pengecualian untuk audit.

## Usulan Prinsip XI

- **Keputusan lokasi logika (2026-12-31)**: Keputusan Rezza 2026-12-31 04:46 UTC (pesan, bukan kartu, pilihan B; cmsg_016kTmogb9rJ9QiMZT9oyoNK7j5x4bLJSSiAXFrpMwmFWr, menjawab cmsg_016kTmogb9rJ9QiMZT9oyoNKRoyukZR32mZ3PUXiHtqBJK; kartu pembaruan 2027-01-01 nomor 4 cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M): "Sepertinya B, persoalannya jika orang tua tidak memiliki pc/desktop artinya orang tua hanya menggunakan android/ios, namun kita fokus dulu pada android agar satu2 persatu terselesaikan". Konsekuensi: aturan pembatalan (jendela 600 detik, penanda status, kode pembatalan, izin orang tua, urutan komit) ada di `code/opg-core/src/pairing.rs` sebagai fungsi murni. `pairing.rs` hanya adaptor HTTP, penyimpanan, dan log. Cakupan 045 tetap pembatalan saja. `handle_pair` dan `handle_release` dipindah nanti bersama spec peran orang tua di Android (utang, koordinator 2026-12-31). Permukaan UniFFI tidak ditambah di 045. Bila ternyata perlu, dilaporkan dulu sebagai perubahan arsitektur tersendiri.

Kutipan Prinsip XI: "Perubahan arsitektur dasar wajib lewat spec di `specs/<nomor>-<fitur>/` dan persetujuan maintainer sebelum penulisan kode." Daftar yang termasuk arsitektur dasar mencakup permukaan FFI dan model transport.

- **Alasan**: fitur pembatalan butuh satu permintaan baru di jalur pairing yang sudah ada, dengan penanda status tahan restart.
- **Dampak**: ada satu permintaan baru di listener pairing TLS dashboard orang tua. Tidak ada perubahan permukaan FFI (`RemoteFrame` dan UniFFI tidak disentuh). Tidak ada model transport atau penyimpanan yang baru, hanya satu field opsional di data pairing.
- **Alternatif yang ditolak**: tanpa permintaan baru (ditolak: tidak ada cara lain bagi perangkat anak untuk membatalkan pairing dari sisi perangkat anak). Rahasia di path URL (ditolak: Prinsip IV).
- **Rencana migrasi**: tidak ada migrasi storage. Field `status_seen` berupa `Option<bool>` dengan `#[serde(default)]` eksplisit (field hilang = `None`): pairing baru menulis `Some(false)`, dan berkas lama dibaca `None`. `None` diperlakukan sudah pernah melapor (H1, koordinator 2026-12-31). Dampak pada pairing baru dari dashboard lama: dashboard lama tidak punya `/cancel-pair`, dan menyimpan ulang menghapus field, sehingga pairing yang dibuat di sana tidak bisa dibatalkan dari HP. Orang tua melepasnya dari dashboard.
- **Rencana rollback**: satu jalur. Kembalikan kode dashboard dan perangkat anak ke versi sebelum 045 (commit basis 6ddc0fe). Berkas versi baru dibuka kode lama tanpa galat, karena field tak dikenal diabaikan dan tidak ada `deny_unknown_fields` (tes T005 bagian c). Kode lama tidak punya endpoint pembatalan, jadi tidak ada pembatalan setelah rollback. Jawaban `/status` kembali ke perilaku lama. Tidak ada jalur 200 dengan penanda gagal dan tidak ada MED-1 (H5, koordinator 2026-12-31; H1, 2027-01-01). Aturan penanda `None` ditolak tetap berlaku sebelum rollback. Verifikasi rollback: T040. Constitution Check Prinsip X tetap terisi.
- **Persetujuan maintainer**: Rezza, 2026-12-29 (dibalas di thread 17:28:51Z). Id pesan persetujuan: cmsg_016kTmogb9rJ9QiMZT9oyoNK93z1yBZXdMVcpDbxdhZbiq. Izin ini sempat gugur dan diperbarui oleh kartu renewal (diajukan 2026-12-31 22:49 UTC, dijawab 2027-01-01 07:28 UTC), cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW, pilihan "Ya, keempatnya masih berlaku". Pertanyaan koordinator: "bolehkah dashboard orang tua menerima permintaan pembatalan dari perangkat anak?" Jawaban Rezza: "Pembatalan pairing: Ya boleh". Cakupan: hanya permintaan pembatalan pairing ini. Perubahan arsitektur atau fitur lain harus didiskusikan dulu dengan Rezza, termasuk spec 046.
- **Rincian yang ikut disetujui (kartu keputusan, 2026-12-31 03:12:06Z, pilihan "Ya, setuju ketiganya")**: pertanyaan "apakah tiga rincian ini termasuk pembatalan pairing yang sudah Anda setujui?" dijawab Rezza dengan "Ya, setuju ketiganya". Tiga rincian itu: (1) dashboard orang tua menyimpan `status_seen`, sehingga perangkat anak tidak bisa membatalkan sendiri setelah pernah melapor; (2) kode pembatalan di isi permintaan, bukan di path URL; (3) dashboard orang tua menyimpan ke disk dulu baru menganggap berhasil. Ketiganya termasuk cakupan persetujuan Prinsip XI ini (CRITICAL-1 dari analisa putaran kelima).

## Keputusan Desain

- **Pemisahan logika (putaran 17, keputusan koordinator 2026-12-31)**: `cancel_transition` (`opg-core`) menerima keadaan dan permintaan, lalu mengembalikan keadaan baru dan daftar langkah. `status_seen_transition` (`opg-core`) melakukan hal yang sama untuk penanda. Urutan adaptor mengikuti FR-004: (1) kunci sync lalu pairing, (2) panggil fungsi murni, (3) simpan salinan daftar (satu-satunya komit), (4) ganti memori, (5) catat audit `cancel.ok` (bila gagal, pembatalan tetap sah dan satu baris log memuat audit=gagal), (6) simpan aturan per perangkat tanpa token (terpisah; galat tidak mengubah jawaban). Tidak ada tipe desktop yang masuk inti.
- **Pairing ulang dan BATAL (keputusan koordinator 2026-12-31)**: `handle_pair` (`pairing.rs`) menambah entri baru tanpa menghapus entri lama. BATAL hanya mencocokkan token dan kode pembatalan entri itu, sehingga pairing lama yang masih sah tidak terpengaruh. Pairing lama tetap ada di dashboard sampai dihapus manual; utang yang sudah ada, tidak diubah 045. Perangkat anak hanya menyimpan token terbaru. Pairing pertama: token baru disimpan hanya setelah dialog disetujui (`MainActivity.kt` baris 203 sampai 215; `SyncClient.kt` baris 142). Tes: T036, T037.
- **Cabang `isFinishing`**: keputusan dipindah ke fungsi murni `consentChoiceOf(negativeClicked, isFinishing)` di `PairingClient.kt`, yang memetakan `isFinishing` ke `DISMISSED` dan diuji T025b (C2, koordinator 2027-01-01). `shouldSendCancel` hanya benar untuk `NEGATIVE_BUTTON`.
- **Istilah**: `pembatalan` adalah aksi perangkat anak; `pelepasan` adalah unpair yang sudah ada (glosarium); `hapus pairing` adalah tombol manual di dashboard orang tua. Ketiganya sengaja dipisah. Glosarium belum memuat `pembatalan` dan `hapus pairing`; pembaruannya di PR terpisah.
- **Bahasa galat (F-17, arahan koordinator 2026-12-31)**: kode mesin (`too_old`, `cancel_not_saved`, `CancelError`) tetap Inggris sebagai pengenal API, bukan pengganti pesan Indonesia (C4). Pesan untuk orang tua ada di berkas string per locale: default Indonesia, `values-en` Inggris, `values-ms-rMY` Melayu (pola `pair_cancelled`).

- **Versi protokol status (Prinsip X, keputusan Rezza 2026-12-31 "Tambah versi protokol")**: jawaban sukses `/status` memuat `"status_protocol": 2`. Dashboard orang tua lama tidak mengirim field ini, jadi perangkat anak menganggapnya versi `1`. Perangkat anak tidak perlu membaca versi di 045. Tes merah T028c membuktikan dashboard orang tua mengirimnya. Bentuk ini bisa diteruskan protokol model C di spec 047 tanpa membangun 047 sekarang. Perangkat anak versi lama tetap menerima 500 saat penyimpanan gagal (keputusan Rezza 2026-12-29), dan tidak ada jawaban lama yang dipertahankan.

- **Aturan per perangkat ikut dibersihkan (M-3, keputusan koordinator 2026-12-31 pilihan A; bukan jawaban Rezza)**: pembatalan menghapus entri aturan per perangkat untuk token itu (`device_rules`, lihat `set_device_rules` di `sync.rs`). Urutan (C-2, HI-02, keputusan koordinator 2026-12-31): cek, tolak 409 bila ada ParentGrant, simpan pairing (satu-satunya komit), catat audit `cancel.ok`, lalu hapus aturan dengan simpan terpisah. Tidak ada rollback. Bila penghapusan aturan gagal, pembatalan tetap berhasil, kegagalan dicatat tanpa token, dan aturan yatim dibersihkan pada kesempatan berikutnya. Aturan yatim tidak berlaku karena token sudah tidak dikenal.  Log perangkat tidak dihapus. Tes merah T013a.

- **Penanda tahan restart (FR-003)**: `PairedDevice` mendapat `status_seen: Option<bool>` dengan `#[serde(default)]` eksplisit (field hilang = `None`). Pairing baru menulis `Some(false)`, dan `None` ditolak 409 (H1). Urutan saat permintaan status pertama diterima: (1) cek token, (2) salin daftar perangkat dan set penanda di salinan, (3) simpan ke berkas data pairing, (4) bila berhasil, ganti daftar di memori dan catat status, lalu jawab sukses. Bila (3) gagal, memori tidak berubah dan jawabannya gagal. Permintaan status berikutnya, saat penanda sudah `true`, tidak menulis berkas, sehingga kegagalan simpan hanya bisa terjadi pada status pertama.
- **Kunci tunggal (H-D, H-02)**: `handle_status` dan `cancel_transition` memegang kunci sync lalu kunci pairing (urutan yang sama dengan `handle_status`) sepanjang cek token, baca `statuses`, salin, simpan, ganti daftar, dan tulis audit. Urutan sync lalu pairing mencegah deadlock. Tes balapan ditulis sebagai T009a. Tidak ada jeda di antara keduanya, sehingga `handle_pair` atau `unpair` tidak bisa menyisipkan perubahan di tengah. Tidak ada rollback: memori diganti hanya setelah simpan berhasil, dan seluruh langkah berjalan di bawah kunci yang sama.
- **Pemeriksaan pembatalan**: `cancel_transition` menolak pairing yang lewat batas atau sudah menerima status bila `status_seen` bernilai `true` atau `None`, atau token ada di `SyncState.statuses`. Kedua sumber dicek agar pengaman di memori tetap berlaku.
- **Simpan gagal saat batal**: salinan daftar dibuat sebelum penghapusan. Bila simpan gagal, daftar di memori tidak pernah diubah (salinan dibuang) dan jawabannya gagal.
- **Satu baris log saat simpan gagal**: fungsi simpan yang ada mencetak sendiri. Untuk jalur pembatalan dan jalur status dibuat varian `save_json_quiet` yang tidak publik (`pub(crate)`). Varian itu mengembalikan galat tanpa mencetak, sehingga satu-satunya baris log berasal dari handler, dan galat tetap tercatat tepat sekali. Tugas T012a menguji hitungan ini.
- **Galat di perangkat anak (FR-009)**: `PairingClient.doCancel` menangkap `Exception`, mencatat kode tetap ke `LastErrorStore.record`, lalu mengembalikan `false`. Tidak ada blok kosong.
- **Sisi perangkat anak saat status gagal (FR-006)**: `pushStatus` melempar galat non-2xx dan dicoba ulang pada tick berikutnya. Pairing di perangkat anak tidak berubah. Diverifikasi pada T027.
- **Hubungan dengan `unpair` yang ada**: pola simpan-lalu-pulihkan sama dengan `PairingState::unpair`. Perbedaan yang disengaja: `unpair` menulis entri di `released` agar perangkat anak menerima 410 dan melepas diri. Pembatalan tidak menulis `released`. Helper tidak dibagi, karena langkah tambahan kedua fungsi berbeda.
- **Pemicu pembatalan (FR-005)**: tombol negatif BATAL di dialog konfirmasi setelah pairing berhasil. Jalur dialog yang ditutup paksa (`isFinishing`) tidak memanggil `cancel`. Fungsi murni `shouldSendCancel(choice: ConsentChoice): Boolean = choice == NEGATIVE_BUTTON` (T025, T025b, T025c, T026, T025b) memastikan hanya kasus itu yang memanggil `cancel` (H-03, H-04). Callback dialog membawa `ConsentChoice` dengan nilai `NEGATIVE_BUTTON` atau `DISMISSED`, sehingga dua boolean tidak diperlukan. Kabel UI di `MainActivity` dites lewat `MainActivityConsentWiringTest` (T026c), hasil emulator dicatat (A1, 2027-01-01).
- **Pesan untuk orang tua (D-02, opsi 2)**: respons pembatalan tetap berisi kode mesin tetap. Dashboard orang tua menampilkan pesan berbahasa Indonesia untuk kegagalan pembatalan ini saja, di panel pairing. UI dikerjakan dengan skill impeccable sesuai AGENTS.md, dan DESIGN.md diperbarui dalam PR yang sama. Ini memenuhi janji spec dan Prinsip IX, bukan fitur baru.
- **Pemetaan galat sisi dashboard orang tua untuk permintaan pembatalan**: body yang bukan UTF-8 dan body yang rusak dipetakan ke 401 `unauthorized` dengan satu baris log dan tanda pengenal, tanpa isi body.
- **Pairing lama dan pembatalan terlambat**: bila tombol BATAL ditekan setelah 600 detik, dashboard orang tua menolak dengan 409 dan pairing tetap ada, sedangkan perangkat anak tidak menyimpan token pairing. Pairing itu menjadi perangkat hantu yang hanya bisa dihapus manual dari dashboard orang tua. Cara menghapusnya: tombol hapus pairing yang sudah ada di panel pairing dashboard orang tua (jalur pelepasan yang berlaku sekarang). Risiko ini dicatat di Catatan Risiko Residual.
- **Pesan di perangkat anak saat pembatalan gagal**: perangkat anak tidak menampilkan "Pairing dibatalkan" bila dashboard orang tua menolak atau tidak bisa dihubungi. Teks Indonesia untuk kegagalan ada di spec.md (Edge Cases), satu sumber untuk semua pesan ini. Hanya teksnya yang berubah. Tampilan Android yang ada dipertahankan.
- **Pesan di dashboard orang tua (AMB-2, keputusan koordinator 2026-12-29)**: 409 (pairing sudah lewat 600 detik atau sudah menerima status) dan 500 (`cancel_not_saved`) menampilkan pesan Indonesia. 401 (kode salah, kosong, atau body rusak) menampilkan teks "Pembatalan belum berhasil. Pairing tidak diubah." tanpa alasan, supaya tidak membocorkan detail kredensial (A-6). Teks 409 dan 500 ada di spec.md (Edge Cases) dan sama dengan pesan di body kontrak.
- **Alasan kamera**: tidak ada di spec ini. Dipindah ke spec 046 (`reason`, pemilihan alasan di inti, pesan dashboard orang tua). Nomor 046 dicek belum dipakai di repo dan `opg-notes/drafts`.

## Perubahan Perilaku `/status` untuk Semua Perangkat anak: Disetujui Rezza

Penyimpanan penanda yang gagal menjawab 500 `status_not_saved`, untuk semua perangkat anak. Keputusan Rezza, 2026-12-29 (dibalas di thread lewat koordinator 17:49): "kalau status dari perangkat anak tidak berhasil disimpan? A. Berlaku untuk semua perangkat anak". Rezza juga sudah diberi tahu efek sampingnya: perangkat anak mencoba lagi, peringatan yang tertunda tidak hilang, dan SOS yang belum terkirim lewat LAN juga dikirim sebagai SMS ke nomor darurat. Pemeriksaan kode yang hanya membaca, pada `6ddc0fe`:

- **Jalur LAN** (`SyncClient.kt`): `pushStatus` membaca `conn.inputStream`, yang melempar `IOException` untuk status 500. Pemanggil di baris 83 menangkapnya: `LastErrorStore.record`, log "LAN sync failed; retrying next tick", dan `SosSender.sendSmsFallback`. Fungsi SMS hanya mengirim bila ada peringatan SOS yang belum terkirim ke nomor darurat. Tidak ada galat tampak ke pengguna. Perangkat anak tidak menandai dirinya sebagai terputus.
- **Jalur Tailscale** (`viaNode`): `pushStatus` melempar `IOException("dashboard returned 500")`, ditangkap di sekitar baris 215. Hanya `LastErrorStore.record` dan log. Tidak ada SMS.
- **Pemantau izin** (`pushStatusNow`): galat ditangkap dan dicatat sebagai "Immediate permission push failed". Tidak ada galat tampak ke pengguna.
- **Hasil**: perangkat anak mencoba lagi pada tick berikutnya. `pushes` tidak bertambah, dan peringatan yang belum terkirim tetap di antrean dan dikirim ulang. Tidak ada tampilan "koneksi putus" di perangkat anak.

Perilaku di atas diterima sebagai bagian dari keputusan ini. Perangkat anak tidak mendapat perubahan kode untuk menampilkan galat, karena tidak diminta.

## Project Structure

### Documentation (this feature)

```text
specs/045-cancel-pair-remote-reason/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/cancel-pair.md
├── checklists/requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
code/opg-core/src/pairing.rs                   # fungsi murni cancel_transition, status_seen_transition, CancelError (opsi B)
code/opg-core/src/lib.rs                           # tidak diubah (modul pairing sudah ada)
code/android-agent/app/src/main/res/values-en/strings.xml      # ANL-16
code/android-agent/app/src/main/res/values-ms-rMY/strings.xml  # ANL-16
code/desktop-dashboard/src-tauri/src/lib.rs        # setup: remove_device_rules setelah state dimuat
code/desktop-dashboard/src-tauri/src/pairing.rs   # adaptor: PairedDevice.status_seen, cancel_pair_at, route permintaan pembatalan
code/desktop-dashboard/src-tauri/src/sync.rs      # handle_status: simpan penanda dulu, lalu memori
code/desktop-dashboard/src-tauri/src/persist.rs   # varian save_json_quiet (pub(crate))
code/android-agent/app/src/main/java/org/openparentalguard/agent/
  pairing/PairingClient.kt                        # cancel, doCancel, shouldSendCancel
  MainActivity.kt                                 # ConsentChoice, panggil cancel saat BATAL, pesan gagal (H-1, H-4)
code/android-agent/app/src/test/java/org/openparentalguard/agent/
  pairing/CancelPairingTest.kt                    # tes merah, src/test
  code/android-agent/app/src/main/java/org/openparentalguard/agent/report/LastErrorStore.kt  # dipakai doCancel (sudah ada)
code/android-agent/app/src/main/res/values/strings.xml   # teks pesan gagal (Indonesia)
code/desktop-dashboard/src/main.ts                 # panel pairing: pesan Indonesia untuk kegagalan pembatalan (T027a)
code/desktop-dashboard/src/dom-i18n.ts             # bila teks lewat kamus i18n (T027a)
code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt   # pushStatus (T027, T027b)
code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SosSender.kt       # SMS cadangan (T035, tanpa perubahan)
code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SosSenderTest.kt   # tes merah T035
code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientTest.kt  # tes merah T027b (berkas baru)
code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/PairingClientE2ETest.kt  # tes alur pairing pertama (T038, PR-1b)
code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/MainActivityConsentWiringTest.kt  # tes instrumentasi BATAL (T026c, PR-2)
docs/decisions.md                                 # entri PR-1 (T041) dan pengecualian PR-2 (T041b)
specs/045-cancel-pair-remote-reason/uji/          # ringkasan hasil uji tanpa data pribadi (terlacak)
DESIGN.md                                          # root repo; diperbarui di PR yang sama (AGENTS.md)
```

**Structure Decision**: tetap pada batas folder yang ada. Tidak ada modul baru di `opg-core`: fungsi murni pembatalan masuk `pairing.rs` yang sudah ada (C9, koordinator 2026-12-31). Tidak ada folder baru.

## Catatan Tambahan: Observabilitas (FR-008, FR-010)

- Belum ada fondasi tanda pengenal permintaan di repo. Dashboard orang tua membuat tanda pengenal permintaan per permintaan pembatalan, mengembalikannya di header respons, dan memakainya di baris log. Fungsi murni `cancel_log_line(cid, peristiwa, kode)` membentuk baris log tanpa token atau kode pembatalan.
- Log memakai `eprintln!` sesuai pola yang ada.
- Dasar: keputusan koordinator 2026-12-29 17:37 (log terstruktur untuk permintaan pembatalan, opsi 1). Rujukan ke "Prinsip Teknis" dihapus karena sumbernya tidak ada di constitution.md. Cakupan hanya permintaan pembatalan (opsi 1, keputusan koordinator 2026-12-29 17:37). Ini bukan konvensi lintas repo. Penerapan ke alur lain, dan konvensi repo secara umum, berada di spec terpisah.
- Uji log lain: `GET` pada alamat pembatalan dijawab 404 oleh routing yang ada, tanpa tanda pengenal dan tanpa baris log. Kontrak mencatat ini sebagai perilaku, dan T014 mengujinya.

## Catatan Tambahan: Risiko Residual

- **H3 (L-9, masuk 045)**: `handle_pair` mendorong perangkat ke memori sebelum simpan. Komit pembatalan menyalin daftar dari memori, jadi perbaikan ini masuk 045 sebagai PR-1b sendiri, sebelum PR-2 (C-1, koordinator 2027-01-01). Urutan (koordinator 2026-12-31, C1 2027-01-01 pilihan B): dalam satu penguncian, cek kode, hitung kode baru di salinan, simpan daftar ke disk, baru ganti memori. Simpan gagal: kode lama tetap berlaku dan perangkat tidak terdaftar. Dua permintaan bersamaan dengan kode sama: hanya satu yang berhasil. Tes merah T043 bagian (a) sampai (c). Penempatan: pemilihan aturan yatim di opg-core (T042), I/O di `sync.rs` (H3, 2027-01-01).
- **Spec 047 belum ada di repo (H3, 2027-01-01).** Perbaikan token di URL `/rules` dan `/release` menjadi tugas wajib spec 047. Koordinator meneruskannya ke pemilik spec 047. Sampai spec itu ada, pengecualian Prinsip IV di Complexity Tracking berlaku untuk spec 045 saja.
- **Keputusan koordinator M8 (2027-01-01): jadwal uji emulator dan HP fisik.** T029 (emulator, termasuk T026c) wajib selesai sebelum merge PR-2, karena itu satu-satunya bukti pembatalan sebelum rilis. T029b (HP fisik) wajib selesai sebelum spec 045 dinyatakan selesai untuk rilis, karena perilaku sistem merek tertentu tidak bisa dibuktikan emulator. Perangkat vivo sudah tidak ada (kartu 2026-12-31), jadi HP fisik lain dipakai. Penundaan T029b tidak melanggar syarat konstitusi: Prinsip VI mewajibkan uji perangkat di `androidTest/`, bukan perangkat fisik tertentu.

- Token dan kode pembatalan dikirim di body, bukan di path URL. Keputusan agen, disetujui koordinator, 2026-12-30.
- Jaringan putus saat BATAL: pairing tetap ada di dashboard orang tua sampai orang tua menghapusnya manual. Risiko residual yang diterima (lihat Edge Cases di spec).
- Utang lama di luar cakupan 045 (pengecualian disetujui Rezza, C3, 2027-01-01, lihat Complexity Tracking): `/rules` dan `/release` masih menaruh token atau kode di path URL. 045 tidak mengubah keduanya (C2, koordinator 2026-12-31) dan ditunda ke spec 047 sesuai keputusan Rezza 2026-12-29 (cmsg_016kTmogb9rJ9QiMZT9oyoNK263aZLqhAVf1a1Xfs9PQuQ). Baris Complexity Tracking untuk ini ada (Prinsip IV). Persetujuan: cmsg_016kTmogb9rJ9QiMZT9oyoNKFWm2rH9frZ5per4GpJqP7U, 2027-01-01, opsi A. Bukti risiko: kode pembatalan tidak pernah di URL untuk pairing baru. Kode hanya ada di isi `/cancel-pair` dan saat pairing. `/release?token=&code=` dipanggil hanya bila `/rules` menjawab 410 (`SyncClient.kt` baris 503 dan 540), yaitu setelah orang tua melepas pairing itu. Token pairing baru ada di alamat `/rules?token=` pada setiap tick (`SyncClient.kt` baris 167 dan 478). Token saja tidak cukup untuk membatalkan. Dampak bila kode bocor lewat jalur lain: penghapusan pairing baru, tanpa akses ke data anak. Log `/cancel-pair` tidak memuat token atau kode (tes T019).
- SMS cadangan bukan jalur baru (keputusan koordinator 2027-01-01): kanal SMS ke nomor darurat sudah ada sebelum 045. Ikut terkirimnya SMS saat ada SOS tertunda sudah disebut di opsi A yang disetujui Rezza (Prinsip III, E1). 045 tidak mengubah isi atau penerima SMS. Isinya hanya nama perangkat yang disaring dan jam, tanpa token atau kode (`sms_text`). Bila isi atau penerima berubah karena 045, butir ini dihentikan dan dilaporkan.
- **M-06 (dashboard lama menghapus `status_seen` saat simpan ulang, H1)**: ditutup. Field yang hilang dibaca sebagai `None`, dan `None` ditolak 409, sehingga pembatalan tidak terbuka kembali. Tes T005 bagian (b), serta T045.

## Catatan Tambahan: Istilah `too_old`

Kode 409 `too_old` juga dipakai untuk pairing yang sudah menerima status. Nama dipertahankan karena kontrak ini aditif dan belum dirilis. Kode respons tetap; penjelasan untuk orang tua ada di panel dashboard orang tua.

## Catatan Tambahan: Urutan Tahap

Spec ini dimulai dari `origin/main` `6ddc0fe`. Kode dari cabang lama `claude/spec-045-redo` tidak dibawa. Cabang lama dan PR 162 dibiarkan apa adanya. Urutan yang berlaku: spec, clarify, plan, tasks, analyze (perintah speckit.analyze resmi, hanya baca), gate dari laporan asli, tes merah, implementasi.

## Complexity Tracking

| Pelanggaran | Alasan dan persetujuan | Alternatif yang ditolak |
|---|---|---|
| Prinsip III: SMS cadangan SOS ikut terkirim saat `/status` menjawab 500, bila ada SOS tertunda | Persetujuan: Rezza 2026-12-31 19:48 UTC, cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA ("Ya saya setuju"), sebagai opsi A atas cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc butir 1; diperbarui kartu renewal 2027-01-01 (cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW, kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (nomor 4)). Akibat yang disebut di butir 1 itu: "Kalau saat itu ada SOS yang tertunda, SMS cadangan ikut terkirim." Disetujui Rezza, opsi A; kartu 2027-01-01 memperbaruinya (cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW). Batas: hanya saat ada SOS tertunda dan status gagal disimpan; hanya ke nomor darurat yang diisi (`RulesStore.emergencyContact`); hanya bila izin SEND_SMS diberikan; isi hanya nama perangkat yang disaring dan jam (`sms_text`, tanpa koordinat, token, atau kode); sekali per SOS (flag `sms`); hanya berlaku di spec 045. Catatan kode (diperiksa 2027-01-01): `sendSmsFallback` di `SosSender.kt` dipanggil dari `SyncClient.kt` pada setiap kegagalan LAN, termasuk gagal menarik aturan. Pemicu itu sudah ada sebelum 045. 045 hanya menambah `/status` 500 sebagai pemicu. Pemicu LAN lain sudah ada sebelum 045 dan tidak diubah: dasarnya spec `004-location-geofence-sos`, baris 48 dan skenario 2 (bila saluran data tidak tersedia dan nomor darurat diatur, SMS singkat terkirim). Di luar cakupan 045, dan bukan bagian pengecualian ini (keputusan koordinator 2027-01-01). Kode SOS tidak diubah. | Ditolak: hapus pemicu (SOS terlambat sampai ke orang tua, koordinator 2027-01-01). |
| Prinsip IV: token dan kode di path URL `/rules` dan `/release` (utang lama, bukan kode 045) | Alasan: 045 tidak mengubah kedua endpoint. Mengubahnya memperluas cakupan dan kontrak yang dipakai perangkat lama. Batas: hanya token dan kode di URL `/rules` dan `/release`; hanya berlaku untuk spec 045; perbaikan ada di spec 047. Persetujuan: Rezza 2027-01-01, cmsg_016kTmogb9rJ9QiMZT9oyoNKFWm2rH9frZ5per4GpJqP7U, opsi A (diteruskan koordinator). Rujukan pertanyaan: cmsg_016kTmogb9rJ9QiMZT9oyoNKAFPoLsj6ZXLVaQATtUxtRd (pos koordinator, menyebut /rules, /release, token atau kode di URL, dan Prinsip IV). Opsi A: "Pengecualian khusus spec 045, diperbaiki di spec 047". Catatan: spec 047 belum ada di repo; tugas perbaikan perlu diteruskan ke pemilik spec 047. | Ditolak: memperbaiki `/rules` dan `/release` di 045 (perluasan cakupan, ubah kontrak); tanpa pengecualian (menurut analisa, CRITICAL). |
| Prinsip IX: pembersihan aturan per perangkat setelah simpan pairing adalah komit kedua | Alasan: aturan per perangkat (`device_rules`) disimpan di berkas terpisah. Memasukkannya ke komit yang sama dengan daftar pairing mengubah format berkas, yang non-aditif. Batas: hanya aturan token yang dibatalkan; sapuan aturan yatim saat dashboard dimuat (T013b, T013k, T042) juga pembersihan sesudah komit pairing, dengan catatan nomor 2 yang sama; pembersihan bisa diulang; aturan yatim tanpa pairing tidak berlaku (T013f, T013l); tidak ada rollback. Persetujuan: Rezza 2026-12-31, cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA, sebagai jawaban opsi A pada pesan cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc, butir 2 (isi pesan cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA hanya "Ya saya setuju" tanpa nomor butir, jadi nomor butir diambil dari KKzp8; pesan ini ditandai platform approves_nothing, pemulihannya lewat kartu renewal D7Bb8) (dikonfirmasi ulang: kartu renewal (diajukan 2026-12-31 22:49 UTC, dijawab 2027-01-01 07:28 UTC), cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW, kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (nomor 4)). Persetujuan itu tidak mencakup merge. Pembatalan tetap satu operasi atomik (simpan daftar pairing). | Ditolak: satu penyimpanan bersama daftar pairing (mengubah format berkas, non-aditif). Ditolak: aturan tanpa pembersihan (aturan menumpuk). |
| Prinsip X: `/status` menjawab 500 `status_not_saved` saat penanda gagal disimpan (non-aditif untuk semua perangkat anak) | Alasan: status gagal harus terlihat dasbor, tidak boleh dijawab berhasil diam-diam (FR-003). Batas: hanya `/status` saat penanda gagal disimpan; hanya spec 045; perangkat lama tidak dipaksa diperbarui. Disetujui Rezza 2026-12-29 opsi A (cmsg_016kTmogb9rJ9QiMZT9oyoNK2Ew897WwpfWwKf5Y91rgYX; kartu renewal 2027-01-01 (cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW, kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (nomor 4)) nomor 1 memperbarui catatan cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc). Versi protokol `status_protocol: 2` (kartu 2026-12-31). Jalur migrasi (F-02) disetujui lewat butir 1 pesan cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc, lalu cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA (2026-12-31). Efek SMS cadangan ada di baris Prinsip III. Perangkat lama tidak dipaksa diperbarui dalam 045. | Ditolak: jawab 200 walau penanda gagal (melanggar FR-003). |
| Prinsip XI: permintaan pembatalan baru pada listener pairing TLS dashboard orang tua | Alasan: fitur pembatalan butuh satu permintaan baru di jalur pairing yang sudah ada, dengan penanda status tahan restart. Disetujui maintainer Rezza 2026-12-29 ("Pembatalan pairing: Ya boleh", cmsg_016kTmogb9rJ9QiMZT9oyoNK93z1yBZXdMVcpDbxdhZbiq), cakupan hanya permintaan ini. Diperbarui oleh kartu renewal (diajukan 2026-12-31 22:49 UTC, dijawab 2027-01-01 07:28 UTC), cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW, kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (nomor 4). Model transport dan permukaan FFI tidak berubah. | Ditolak: tanpa permintaan baru (perangkat anak tidak bisa membatalkan). Ditolak: rahasia di path URL (Prinsip IV). |

Rujukan tiga rincian pembatalan (penanda status, kode di isi permintaan, simpan dulu baru dianggap berhasil): disetujui Rezza lewat kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKHE1xYsRkSdUy4fjHcKsrbR, pilihan "Ya, setuju ketiganya" pada pesan cmsg_016kTmogb9rJ9QiMZT9oyoNKHgNtcGbPovATXYP32ac7dt (2026-12-31 03:12 UTC). Dikonfirmasi ulang: kartu renewal (diajukan 2026-12-31 22:49 UTC, dijawab 2027-01-01 07:28 UTC), cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW. Persetujuan hanya mencakup ketiga rincian itu.

Prinsip IV (C3, 2027-01-01): utang `/rules` dan `/release` dicatat sebagai pengecualian disetujui Rezza, lihat baris Prinsip IV di Complexity Tracking.

Prinsip I dipenuhi lewat fungsi murni di `opg-core` (tanpa pengecualian). Kode mesin tetap Inggris sebagai pengenal API. Pesan untuk orang tua tetap Indonesia dan menyebut kondisi gagal; kode mesin tidak menggantikan pesan (C4, koordinator 2026-12-31). Rujukan Batasan Teknis dihapus karena aturan itu hanya menyebut pesan sistem. Pesan untuk orang tua berbahasa Indonesia lewat string per locale. Audit hanya setelah komit (Prinsip IX), tanpa pengecualian.

## Pembagian PR (ME-04, keputusan koordinator 2026-12-31)

Prinsip VIII mensyaratkan satu tujuan per PR. Pembagian ini berlaku, dan tiap PR harus lulus build dan tesnya sendiri.

- **PR-0: refaktor lockout (C5, koordinator 2026-12-31).** Penghitung dan kunci dipindah ke fungsi murni yang dipakai `/pair` dan `/cancel-pair`, dengan tes paritas. Tanpa perubahan perilaku. Tugas T044.
- **PR-1: jawaban gagal `/status` dan versi protokol.** Penanda status tiga keadaan (H1), `status_not_saved` (500), `status_protocol: 2`, dan pencatatan galat simpan. Tidak ada endpoint pembatalan di PR ini. Daftar tugas per PR ada di tasks.md, bagian Tabel PR. T027 pindah ke PR-1 (verifikasi pushStatus).
- **PR-2: pembatalan pairing dan pembersihan aturan.** Endpoint `/cancel-pair`, audit, urutan atomik, pembersihan aturan yatim, perangkat anak, dan dashboard orang tua. Tugas sisanya. Uji pembatalan yang dulu di PR-1 (T005a, T045) pindah ke sini, karena bergantung pada `cancel_transition` (H2, 2027-01-01). PR-2 bergantung pada PR-0, PR-1 (penanda status), dan PR-1b (salinan daftar pembatalan harus sudah benar). Alasan dipisah: PR-1 mengubah perilaku `/status` untuk semua perangkat anak, sehingga perlu ditinjau dan diuji sendiri.
- **PR-1b: rotasi kode pairing atomik (C-1, koordinator 2027-01-01, opsi 1).** Satu tujuan: perilaku `/pair` saat simpan gagal (T043), pairing ulang menambah entri baru tanpa menghapus yang lama (T036), tes wire format `/pair` (T028b), dan alur pairing pertama Android (T038). Tidak bergantung pada PR-1 atau PR-2. Tanpa pengecualian Prinsip VIII.
- Bagian yang tidak bisa dipisah tanpa merusak tes: tes `cancel_and_status_race_keeps_the_status_marker` (T009a) memakai dua sisi sekaligus. Ia masuk PR-2 dan ditulis di deskripsi PR.

Catatan crate: `code/opg-core/src/pairing.rs` berubah, tanpa modul baru. Adaptor desktop juga diubah di `code/desktop-dashboard/src-tauri/src/pairing.rs`.

Urutan langkah pembatalan dihasilkan `cancel_transition` sebagai daftar langkah murni, dan adaptor hanya mengeksekusi (F-01, D-1 opsi a, keputusan koordinator 2026-12-31).

- **Tes alur pairing Android (Clarifications 2026-12-31, G2)**: dibangun dengan server uji tiruan (MockWebServer) yang sudah ada di dependensi tes `code/android-agent/app/build.gradle.kts`. Tanpa dependensi baru.
