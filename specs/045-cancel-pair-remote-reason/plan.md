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
**Performance Goals**: pembatalan selesai dalam satu permintaan ke alamat LAN dashboard (bukan Tailscale). Perangkat anak menunggu paling lama 5000 ms (tes T033). Dashboard tidak menambah batas waktu di luar target di atas.
**Constraints**: kontrak aditif; tanpa server developer; tanpa rahasia di log
**Scale/Scope**: satu permintaan baru, satu penanda baru di pairing, satu panggilan di aplikasi perangkat anak

## Constitution Check

*GATE: lulus sebelum Phase 0. Dicek ulang setelah Phase 1.*

| Prinsip | Status | Catatan |
|---------|--------|---------|
| I. Inti Bersama, Shim Tipis | Belum: `handle_pair`, `handle_release`, dan Lockout pindah ke `opg-core` di PR-0 (keputusan maintainer 2027-01-02, opsi B). Lulus setelah PR-0 digabung. Tidak ada pengecualian untuk Prinsip I | Keputusan dialog (`dialog_allows_cancel` di `opg-core`, `DialogChoice`) menilai boleh tidaknya pembatalan. Penilaian dialog ada di opg-core; Android hanya mengirim pilihan tombol (K1, koordinator 2027-01-01; H-02). Body `/cancel-pair` dan pembacaan jawabannya juga di `opg-core` (`cancel_pair_body`, `parse_cancel_response`, D1 opsi A); Android tidak menyusun atau mengurai protokol. Body dan pembacaan jawaban `/cancel-pair` ada di inti Rust (D1 opsi A). Daftar lengkap ekspor UniFFI hanya di kontrak bagian "Permukaan UniFFI (D1 opsi A)". Aturan pembatalan tetap di `opg-core`. Perubahan data pembatalan dan penanda dihitung sebagai fungsi murni di `opg-core` (`cancel_transition`, `status_seen_transition`). Adaptor desktop hanya mengunci, menulis berkas, mengganti memori, dan mencatat log. Penghitung kegagalan dan aturan kunci (5 kegagalan, 60 detik) dipindah ke fungsi murni `opg-core` dan fungsi murninya dipakai bersama `/pair` dan `/cancel-pair`, tetapi instance penghitung dan kuncinya terpisah per endpoint; adaptor hanya menyimpan penghitung dan waktu (C5, koordinator 2026-12-31). Penilaian dialog ada di opg-core; Android hanya mengirim pilihan tombol (C6, koordinator 2026-12-31). |
| II. Tanpa Server Developer | Lulus | Semua lewat LAN. Permintaan pembatalan tidak lewat Tailscale (A-5, M-6). Tidak ada layanan baru. |
| III. Local-First | Dilanggar, disetujui (lihat Complexity Tracking) | SMS cadangan SOS bisa keluar saat `/status` gagal. Data lain tidak keluar dari perangkat. Persetujuan: kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt` (lihat Complexity Tracking). Asal isi: catatan nomor 1 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`). |
| IV. Enkripsi End-to-End | Kode 045 lulus. Utang `/rules` dan `/release` masuk pengecualian disetujui maintainer (C3, 2027-01-01, lihat Complexity Tracking) | Permintaan `/cancel-pair` menaruh token dan kode pembatalan di isi permintaan, tidak di path URL. Tes T014 memeriksa URL dan T019 memeriksa isi log. `/rules` dan `/release` (token di path URL) tidak diubah 045, dicatat sebagai utang di Catatan Risiko Residual, ditunda ke spec 047 (C2, koordinator 2026-12-31). Pemicu SMS cadangan yang baru (saat `/status` gagal) tidak menambah jalur: kanal dan isi SMS tetap, hanya peringatan SOS tanpa token atau kode (keputusan 2027-01-01). |
| V. Terbuka dan Dapat Diaudit | Lulus | Pembatalan yang berhasil dicatat di log audit tanpa rahasia. Utang `/release` dan `/rules` dicatat di bagian Risiko Residual. |
| VI. Test-First untuk Logika Inti | Lulus untuk logika inti dan kabel UI. Kabel UI dites lewat tes instrumentasi `MainActivityConsentWiringTest`. Tes itu dijalankan di emulator sebelum merge dan hasilnya dilampirkan di PR. Konstitusi hanya mewajibkan `testDebugUnitTest` dan `assembleDebug` di gerbang Android, jadi instrumentasi tidak masuk job CI (K4, koordinator 2027-01-02; tanpa pengecualian) | Setiap perubahan logika inti didahului tes merah. Fungsi murni `dialog_allows_cancel` di `opg-core` (T025, T025b) diuji di Rust. Pemetaan tombol ke `DialogChoice` di Kotlin ada di T026 dan diuji lewat T026c. Kabel UI `MainActivity` dites lewat `MainActivityConsentWiringTest` (T026c). CI tidak menjalankan connectedAndroidTest, jadi hasilnya dicatat dari emulator (A1, koordinator 2027-01-01). Bila gradle lokal tidak tersedia (T002, T003), bukti Android datang dari CI pada PR. Bukti instrumentasi dan emulator dicatat di deskripsi PR (L8). |
| VII. Tanpa Rahasia di Repositori | Belum untuk keadaan sekarang: log di jalur yang memegang URL bisa memuat token dan kode. Dipenuhi setelah PR #177 (`claude/fix-log-token`) digabung; prasyarat sebelum PR-1. Lulus ditulis hanya setelah merge, dengan rujukan PR dan commit | Tes memakai nilai contoh. Tidak ada rahasia baru di repo. |
| VIII. Kode Rapi dan Modular | Belum: PR-0 menghapus `PairingAttempts` (C3, 2027-01-02); lulus setelah PR-0 digabung | Lima PR, masing-masing satu tujuan: PR-0 refaktor penghitung, PR-1 jawaban gagal `/status`, PR-1b rotasi kode pairing (dipisah dari pembatalan, C-1 opsi 1, koordinator 2027-01-01), PR-2 pembatalan pairing beserta UI-nya (satu tujuan; K-05, koordinator 2027-01-01), PR-2b pembersihan aturan yatim (keputusan koordinator 2027-01-02, rekomendasi pemisahan). Tanpa pengecualian. Alasan kamera dipisah ke spec 046. |
| IX. Penanganan Galat Konsisten | Dilanggar: pembersihan aturan dan galat lama berbahasa Inggris yang tidak disentuh 045 (kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt`, lihat Complexity Tracking). Audit hanya setelah komit berhasil, tanpa pengecualian (lihat Complexity Tracking) | Operasi komit tunggal: simpan daftar pairing. Rotasi kode pairing: hitung di salinan, simpan, lalu ganti memori dalam satu penguncian. Tidak lagi melanggar IX (C1 pilihan B, 2027-01-01). Sebelum itu state lama utuh (T013c, T013d, T013e). Setelah itu, aturan yatim dibersihkan dan tidak berlaku (T013f, T013l). Pesan untuk orang tua berbahasa Indonesia; kode mesin Inggris sebagai pengenal API di samping pesan Indonesia, tanpa menggantikan pesan (C4, koordinator 2026-12-31). Asal isi: catatan nomor 2 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`). |
| X. Kompatibilitas Terjaga | Dilanggar, disetujui (lihat Complexity Tracking) | perubahan status 500 (`/status` menjawab 500 saat simpan gagal) disetujui maintainer 2026-12-29 opsi A (riwayat; kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt`, lihat Complexity Tracking). Jalur migrasi perangkat anak lama: jawaban non-2xx dianggap galat, dicoba lagi pada tick berikutnya tanpa kehilangan data (`SyncClient.kt` baris 179 dan 366; tes T027b). Versi protokol status `2` (T028c, T028d), rollback ada di plan. Keputusan koordinator 2026-12-31. Jalur migrasi eksplisit (F-02, opsi A): perangkat versi lama menerima 500 dan mencoba lagi; bila ada SOS tertunda, SMS cadangan ikut terkirim, dicatat sebagai pengecualian di Complexity Tracking. Asal isi: catatan butir 1 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`). |
| XI. Arsitektur Beku Tanpa Persetujuan | Keputusan spec yang disetujui (kartu YQGFv nomor 4 (cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M)), bukan pelanggaran baru. Permukaan UniFFI tambahan (`dialog_allows_cancel`, `DialogChoice`) disetujui maintainer sebagai perubahan arsitektur, opsi A (`cmsg_016kTmogb9rJ9QiMZT9oyoNKGFAGLapLCjnpJKTcafsy8A`, 2027-01-02 00:01 UTC). Baris Complexity Tracking untuk XI dihapus (keputusan koordinator 2027-01-01, H-5) | Permintaan pembatalan disetujui maintainer (2026-12-29, cmsg_016kTmogb9rJ9QiMZT9oyoNK93z1yBZXdMVcpDbxdhZbiq; kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M), cakupan hanya permintaan ini. Usulan, dampak, alternatif, dan rollback ada di bagian Usulan Prinsip XI. Kartu 2027-01-01 07:28 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW), pertanyaan "Apakah izin kerja dan merge yang pernah Anda berikan masih berlaku?", pilihan "Ya, keempatnya masih berlaku". Nomor 4 di kartu itu berbunyi: "Keputusan spec 036, 045, dan 047 yang sudah Anda setujui, termasuk dua pengecualian di spec 045." |
| XII. Pemisahan Folder | Lulus | Berkas berada di folder yang sudah ada. |
| XIII. Kebersihan Repositori | Lulus | Ringkasan hasil uji tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak); catatan mentah dan tangkapan layar di folder lokal di luar repo (lokal, diabaikan git, tidak masuk repo). |

**Hasil**: Prinsip I lulus. Prinsip III, IV, IX (pembersihan aturan), IX (galat lama berbahasa Inggris), dan X dilanggar dan disetujui (lihat Complexity Tracking). Prinsip XI bukan pelanggaran baru. Prinsip III dan IX (pembersihan aturan) disetujui maintainer. Prinsip IV lama dicatat sebagai utang. Audit hanya setelah komit, sehingga Prinsip IX tidak punya pengecualian untuk audit.

## Usulan Prinsip XI

- **Keputusan lokasi logika (2026-12-31)**: Keputusan maintainer 2026-12-31 04:46 UTC (pesan, bukan kartu, pilihan B; cmsg_016kTmogb9rJ9QiMZT9oyoNK7j5x4bLJSSiAXFrpMwmFWr, menjawab cmsg_016kTmogb9rJ9QiMZT9oyoNKRoyukZR32mZ3PUXiHtqBJK; kartu pembaruan 2027-01-01 nomor 4 cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M): "Sepertinya B, persoalannya jika orang tua tidak memiliki pc/desktop artinya orang tua hanya menggunakan android/ios, namun kita fokus dulu pada android agar satu2 persatu terselesaikan". Konsekuensi: aturan pembatalan (jendela 600 detik, penanda status, kode pembatalan, izin orang tua, urutan komit) ada di `code/opg-core/src/pairing.rs` sebagai fungsi murni. `code/desktop-dashboard/src-tauri/src/pairing.rs` hanya adaptor HTTP, penyimpanan, dan log; fungsi murni ada di `code/opg-core/src/pairing.rs`. Cakupan 045 tetap pembatalan saja. `handle_pair`, `handle_release`, dan Lockout dipindah ke inti di PR-0 (keputusan maintainer 2027-01-02, opsi B; sebelumnya utang ke spec peran orang tua di Android). Permukaan UniFFI ditambah lima simbol UniFFI (daftar di Dampak) di 045 (`dialog_allows_cancel`, `DialogChoice`), disetujui maintainer opsi A (cmsg_016kTmogb9rJ9QiMZT9oyoNKGFAGLapLCjnpJKTcafsy8A, 2027-01-02 00:01 UTC). Pemicu (A3, koordinator 2027-01-02): setiap simbol UniFFI di luar lima yang sudah disetujui. Pekerjaan berhenti dan dilaporkan ke koordinator untuk ditanyakan ke maintainer.

Kutipan Prinsip XI: "Perubahan arsitektur dasar wajib lewat spec di `specs/<nomor>-<fitur>/` dan persetujuan maintainer sebelum penulisan kode." Daftar yang termasuk arsitektur dasar mencakup permukaan FFI dan model transport.

- **Alasan**: fitur pembatalan butuh satu permintaan baru di jalur pairing yang sudah ada, dengan penanda status tahan restart.
- **Dampak**: ada satu permintaan baru di listener pairing TLS dashboard orang tua. Lima simbol UniFFI, daftar lengkapnya di kontrak bagian "Permukaan UniFFI (D1 opsi A)": `dialog_allows_cancel` dan `DialogChoice` merujuk C1 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKGFAGLapLCjnpJKTcafsy8A`, 2027-01-02 00:01 UTC), yang ditegaskan ulang oleh kartu `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt`. `cancel_pair_body`, `parse_cancel_response`, dan `CancelOutcome` merujuk kartu D1 `cmsg_016kTmogb9rJ9QiMZT9oyoNKBe8pVejnvHL8LA9mc6foHF`, dipilih opsi A pada 2027-01-02 04:56:05 UTC (`cmsg_016kTmogb9rJ9QiMZT9oyoNK34BS4zfzu4T3jR7JpVX8ZZ`). C1 ditandai `approves_nothing`, jadi yang berlaku adalah penegasan Xzbt.
- **Alternatif yang ditolak**: tanpa permintaan baru (ditolak: tidak ada cara lain bagi perangkat anak untuk membatalkan pairing dari sisi perangkat anak). Rahasia di path URL (ditolak: Prinsip IV).
- **Rencana migrasi**: tidak ada migrasi storage. Field `status_seen` berupa `Option<bool>` dengan `#[serde(default)]` eksplisit (field hilang = `None`): pairing baru menulis `Some(false)`, dan berkas lama dibaca `None`. `None` diperlakukan sudah pernah melapor (H1, koordinator 2026-12-31). Dampak pada pairing baru dari dashboard lama: dashboard lama tidak punya `/cancel-pair`, dan menyimpan ulang menghapus field, sehingga pairing yang dibuat di sana tidak bisa dibatalkan dari HP. Orang tua melepasnya dari dashboard.
- **Rencana rollback**: satu jalur. Kembalikan kode dashboard dan perangkat anak ke versi sebelum 045 (commit basis 6ddc0fe). Berkas versi baru dibuka kode lama tanpa galat, karena field tak dikenal diabaikan dan tidak ada `deny_unknown_fields` (tes T005 bagian c). Kode lama tidak punya endpoint pembatalan, jadi tidak ada pembatalan setelah rollback. Jawaban `/status` kembali ke perilaku lama. Tidak ada jalur 200 dengan penanda gagal dan tidak ada MED-1 (H5, koordinator 2026-12-31; H1, 2027-01-01). Aturan penanda `None` ditolak tetap berlaku sebelum rollback. Verifikasi rollback: T040. Constitution Check Prinsip X tetap terisi. T040 memverifikasi PR-1 saja (verifikasi sebagian); T040b memverifikasi 045 penuh. Keduanya satu jalur dengan cakupan berbeda (L6).
- **Persetujuan maintainer**: maintainer, 2026-12-29 (dibalas di thread 17:28:51Z). Id pesan persetujuan: cmsg_016kTmogb9rJ9QiMZT9oyoNK93z1yBZXdMVcpDbxdhZbiq. Izin ini sempat gugur dan diperbarui oleh kartu renewal (diajukan 2026-12-31 22:49 UTC, dijawab 2027-01-01 07:28 UTC), cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW, pilihan "Ya, keempatnya masih berlaku". Pertanyaan koordinator: "bolehkah dashboard orang tua menerima permintaan pembatalan dari perangkat anak?" Jawaban maintainer: "Pembatalan pairing: Ya boleh". Cakupan: hanya permintaan pembatalan pairing ini. Perubahan arsitektur atau fitur lain harus didiskusikan dulu dengan maintainer, termasuk spec 046.
- **Rincian yang ikut disetujui (kartu keputusan, 2026-12-31 03:12:06Z, pilihan "Ya, setuju ketiganya")**: pertanyaan "apakah tiga rincian ini termasuk pembatalan pairing yang sudah Anda setujui?" dijawab maintainer dengan "Ya, setuju ketiganya". Tiga rincian itu: (1) dashboard orang tua menyimpan `status_seen`, sehingga perangkat anak tidak bisa membatalkan sendiri setelah pernah melapor; (2) kode pembatalan di isi permintaan, bukan di path URL; (3) dashboard orang tua menyimpan ke disk dulu baru menganggap berhasil. Ketiganya termasuk cakupan persetujuan Prinsip XI ini (CRITICAL-1 dari analisa putaran kelima).

## Keputusan Desain

- **Pemisahan logika (putaran 17, keputusan koordinator 2026-12-31)**: `cancel_transition` (`opg-core`) menerima keadaan dan permintaan, lalu mengembalikan keadaan baru dan daftar langkah. `status_seen_transition` (`opg-core`) melakukan hal yang sama untuk penanda. Urutan adaptor mengikuti FR-004: (1) kunci sync lalu pairing, (2) panggil fungsi murni, (3) simpan salinan daftar (satu-satunya komit), (4) ganti memori, (5) catat audit `cancel.ok` (bila gagal, pembatalan tetap sah dan satu baris log memuat audit=gagal), (6) simpan aturan per perangkat tanpa token (terpisah; galat tidak mengubah jawaban). Tidak ada tipe desktop yang masuk inti.
- **Pairing ulang dan BATAL (keputusan koordinator 2026-12-31)**: `handle_pair` (`pairing.rs`) menambah entri baru tanpa menghapus entri lama. BATAL hanya mencocokkan token dan kode pembatalan entri itu, sehingga pairing tanpa kolom yang masih sah tidak terpengaruh. Pairing lama tetap ada di dashboard sampai dihapus manual; utang yang sudah ada, tidak diubah 045. Perangkat anak hanya menyimpan token terbaru. Pairing pertama: token baru disimpan hanya setelah dialog disetujui (`MainActivity.kt` baris 203 sampai 215; `SyncClient.kt` baris 142). Tes: T036, T037.
- **Cabang `isFinishing`**: keputusan dipindah ke fungsi murni `dialog_allows_cancel(choice: DialogChoice)` di `opg-core` (K1, koordinator 2027-01-01). `DialogChoice::Dismissed` (dialog ditutup paksa) dan tombol lain tidak memicu pembatalan. Android hanya mengirim pilihan tombol. Fungsi ini diekspor lewat UniFFI sebagai penambahan aditif; bindings Kotlin dibangkitkan ulang di PR-2.
- **Istilah**: `pembatalan` adalah aksi perangkat anak; `pelepasan` adalah unpair yang sudah ada (glosarium); `hapus pairing` adalah tombol manual di dashboard orang tua. Ketiganya sengaja dipisah. Glosarium belum memuat `pembatalan` dan `hapus pairing`; pembaruannya di PR terpisah.
- **Bahasa galat (F-17, arahan koordinator 2026-12-31)**: kode mesin (`too_old`, `cancel_not_saved`, `CancelError`) tetap Inggris sebagai pengenal API, bukan pengganti pesan Indonesia (C4). Untuk `/status` 500 baru (`status_not_saved`) body memuat kode dan pesan Indonesia (D2, 2027-01-01). Jawaban `/status` lain dan `/pair` tetap di luar cakupan, dicatat sebagai utang di Risiko Residual. Pesan untuk orang tua ada di `values/strings.xml` saja (Indonesia; pola `pair_cancelled`). Baris log (daftar di `contracts/cancel-pair.md`, bagian "Daftar nama baris log") adalah pengenal mesin untuk pencarian log, bukan pesan galat untuk pengguna, sehingga tidak termasuk Prinsip IX (C1, pilihan A).

- **Versi protokol status (Prinsip X, keputusan maintainer 2026-12-31 "Tambah versi protokol")**: jawaban sukses `/status` memuat `"status_protocol": 2`. Dashboard orang tua lama tidak mengirim field ini, jadi perangkat anak menganggapnya versi `1`. Perangkat anak tidak perlu membaca versi di 045. Tes merah T028c membuktikan dashboard orang tua mengirimnya. Bentuk ini bisa diteruskan protokol model C di spec 047 tanpa membangun 047 sekarang. Perangkat anak versi lama tetap menerima 500 saat penyimpanan gagal (keputusan maintainer 2026-12-29), dan tidak ada jawaban lama yang dipertahankan. Perangkat anak tidak membaca versi untuk deteksi; ini diterima sebagai bagian pengecualian X, berlaku setelah K-01 (K-07, 2027-01-01).

- **Aturan per perangkat ikut dibersihkan (M-3, keputusan koordinator 2026-12-31 pilihan A; bukan jawaban maintainer)**: pembatalan menghapus entri aturan per perangkat untuk token itu (`device_rules`, lihat `set_device_rules` di `sync.rs`). Urutan (C-2, HI-02, keputusan koordinator 2026-12-31): cek, tolak 409 bila ada ParentGrant, simpan pairing (satu-satunya komit), catat audit `cancel.ok`, lalu hapus aturan dengan simpan terpisah. Tidak ada rollback. Bila penghapusan aturan gagal, pembatalan tetap berhasil, kegagalan dicatat tanpa token, dan aturan yatim dibersihkan pada kesempatan berikutnya. Aturan yatim tidak berlaku karena token sudah tidak dikenal.  Log perangkat tidak dihapus. Tes merah T013a.

- **Penanda tahan restart (FR-003)**: `PairedDevice` mendapat `status_seen: Option<bool>` dengan `#[serde(default)]` eksplisit (field hilang = `None`). Pairing baru menulis `Some(false)`, dan `None` ditolak 409 (H1). Urutan saat permintaan status pertama diterima: (1) cek token, (2) salin daftar perangkat dan set penanda di salinan, (3) simpan ke berkas data pairing, (4) bila berhasil, ganti daftar di memori dan catat status, lalu jawab sukses. Bila (3) gagal, memori tidak berubah dan jawabannya gagal. Permintaan status berikutnya, saat penanda sudah `true`, tidak menulis berkas, sehingga kegagalan simpan hanya bisa terjadi pada status pertama.
- **Kunci tunggal (H-D, H-02)**: `handle_status` dan `cancel_transition` memegang kunci sync lalu kunci pairing (urutan yang sama dengan `handle_status`) sepanjang cek token, baca `statuses`, salin, simpan, ganti daftar, dan tulis audit. Urutan sync lalu pairing mencegah deadlock. Tes balapan ditulis sebagai T009a. Tidak ada jeda di antara keduanya, sehingga `handle_pair` atau `unpair` tidak bisa menyisipkan perubahan di tengah. Tidak ada rollback: memori diganti hanya setelah simpan berhasil, dan seluruh langkah berjalan di bawah kunci yang sama.
- **Pemeriksaan pembatalan**: `cancel_transition` menolak pairing yang lewat batas atau sudah menerima status bila `status_seen` bernilai `true` atau `None`, atau token ada di `SyncState.statuses`. Kedua sumber dicek agar pengaman di memori tetap berlaku.
- **Simpan gagal saat batal**: salinan daftar dibuat sebelum penghapusan. Bila simpan gagal, daftar di memori tidak pernah diubah (salinan dibuang) dan jawabannya gagal.
- **Satu baris log saat simpan gagal**: fungsi simpan yang ada mencetak sendiri. Untuk jalur pembatalan dan jalur status dibuat varian `save_json_quiet` yang tidak publik (`pub(crate)`). Varian itu mengembalikan galat tanpa mencetak, sehingga satu-satunya baris log berasal dari handler, dan galat tetap tercatat tepat sekali. Tugas T012a menguji hitungan ini. Galat penghapusan aturan digabung ke satu baris akhir permintaan, sama seperti audit (kontrak `rules_cleanup_failed`, M4).
- **Galat di perangkat anak (FR-009)**: `PairingClient.doCancel` menangkap `Exception`, mencatat kode tetap ke `LastErrorStore.record`, lalu mengembalikan `false`. Tidak ada blok kosong.
- **Sisi perangkat anak saat status gagal (FR-006)**: `pushStatus` melempar galat non-2xx dan dicoba ulang pada tick berikutnya. Pairing di perangkat anak tidak berubah. Diverifikasi pada T027.
- **Hubungan dengan `unpair` yang ada**: pola simpan-lalu-pulihkan sama dengan `PairingState::unpair`. Perbedaan yang disengaja: `unpair` menulis entri di `released` agar perangkat anak menerima 410 dan melepas diri. Pembatalan tidak menulis `released`. Helper tidak dibagi, karena langkah tambahan kedua fungsi berbeda.
- **Pemicu pembatalan (FR-005)**: tombol negatif BATAL di dialog konfirmasi setelah pairing berhasil. Jalur dialog yang ditutup paksa tidak memanggil `cancel`. Fungsi murni `dialog_allows_cancel(DialogChoice)` di `opg-core` memastikan hanya `NEGATIVE_BUTTON` yang boleh memicu pembatalan (T025, T025b; K1). Callback dialog mengirim `DialogChoice` (`NegativeButton` atau `Dismissed`), sehingga dua boolean tidak diperlukan. Kabel UI di `MainActivity` dites lewat `MainActivityConsentWiringTest` (T026c), hasil emulator dicatat (A1, 2027-01-01).
- **Pesan untuk orang tua (D-02, dicabut oleh D5, 2027-01-01)**: tidak ada panel pesan di dashboard orang tua. Orang tua melihat penjelasan di perangkat anak dan di aplikasi orang tua yang memegangnya (AMB-1). Respons pembatalan tetap berisi kode mesin dan teks `message` di kontrak.
- **Pemetaan galat sisi dashboard orang tua untuk permintaan pembatalan**: body yang bukan UTF-8 dan body yang rusak dipetakan ke 401 `unauthorized` dengan satu baris log dan tanda pengenal, tanpa isi body.
- **Pairing lama dan pembatalan terlambat**: bila tombol BATAL ditekan setelah 600 detik, dashboard orang tua menolak dengan 409 dan pairing tetap ada, sedangkan perangkat anak tidak menyimpan token pairing. Pairing itu menjadi perangkat hantu yang hanya bisa dihapus manual dari dashboard orang tua. Cara menghapusnya: tombol hapus pairing yang sudah ada di panel pairing dashboard orang tua (jalur pelepasan yang berlaku sekarang). Risiko ini dicatat di Catatan Risiko Residual.
- **Pesan di perangkat anak saat pembatalan gagal**: perangkat anak tidak menampilkan "Pairing dibatalkan" bila dashboard orang tua menolak atau tidak bisa dihubungi. Teks tampilan perangkat ada di berkas string (T026b); teks body galat ada di kontrak (D6). Hanya teksnya yang berubah. Tampilan A (M-01, 2027-01-01).
- **Pesan di dashboard orang tua (AMB-2, dicabut oleh D5, 2027-01-01)**: tidak berlaku. Dashboard tidak menampilkan pesan pembatalan; kode 401, 409 (termasuk `parent_grant`), 429, dan 500 hanya dijawab ke perangkat anak (I-02, D5). Teks pesan ada di kontrak (D6).
- **Alasan kamera**: tidak ada di spec ini. Dipindah ke spec 046 (`reason`, pemilihan alasan di inti, pesan dashboard orang tua). Nomor 046 dicek belum dipakai di repo dan `opg-notes/drafts`.

## Perubahan Perilaku `/status` untuk Semua Perangkat anak: Disetujui maintainer

Penyimpanan penanda yang gagal menjawab 500 `status_not_saved`, untuk semua perangkat anak. Keputusan maintainer, 2026-12-29 (dibalas di thread lewat koordinator 17:49): "kalau status dari perangkat anak tidak berhasil disimpan? A. Berlaku untuk semua perangkat anak". maintainer juga sudah diberi tahu efek sampingnya: perangkat anak mencoba lagi, peringatan yang tertunda tidak hilang, dan SOS yang belum terkirim lewat LAN juga dikirim sebagai SMS ke nomor darurat. Pemeriksaan kode yang hanya membaca, pada `6ddc0fe`:

- **Jalur LAN** (`SyncClient.kt`): `pushStatus` membaca `conn.inputStream`, yang melempar `IOException` untuk status 500. Pemanggil di `SyncClient.kt` baris 175 sampai 181 menangkapnya: `LastErrorStore.record` (baris 176), log "LAN sync failed; retrying next tick" (baris 179), dan `SosSender.sendSmsFallback` (baris 181). Fungsi SMS hanya mengirim bila ada peringatan SOS yang belum terkirim ke nomor darurat. Tidak ada galat tampak ke pengguna. Perangkat anak tidak menandai dirinya sebagai terputus. Pemicu ini berasal dari spec 004 (SMS cadangan SOS, SC-004) dan tidak diubah 045 (K-08, 2027-01-01).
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
code/opg-core/src/lib.rs                           # ekspor UniFFI: daftar lengkap di kontrak bagian "Permukaan UniFFI (D1 opsi A)" (I1)
code/android-agent/app/src/main/java/uniffi/opg_core/  # bindings dibangkitkan ulang di PR-2 (T026)
code/desktop-dashboard/src-tauri/src/lib.rs        # setup: remove_device_rules setelah state dimuat
code/desktop-dashboard/src-tauri/src/pairing.rs   # adaptor: PairedDevice.status_seen, cancel_pair_at, route permintaan pembatalan
code/desktop-dashboard/src-tauri/src/sync.rs      # handle_status: simpan penanda dulu, lalu memori
code/desktop-dashboard/src-tauri/src/persist.rs   # varian save_json_quiet (pub(crate))
code/android-agent/app/src/main/java/org/openparentalguard/agent/
  pairing/PairingClient.kt                        # cancel, doCancel, DialogChoice (pemetaan tombol, K1 koordinator 2027-01-01)
  MainActivity.kt                                 # panggil cancel saat BATAL, pesan gagal (H-1, H-4)
code/android-agent/app/src/test/java/org/openparentalguard/agent/
  pairing/CancelPairingTest.kt                    # tes merah, src/test
  code/android-agent/app/src/main/java/org/openparentalguard/agent/report/LastErrorStore.kt  # dipakai doCancel (sudah ada)
code/android-agent/app/src/main/res/values/strings.xml   # teks pesan gagal (Indonesia)
code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt   # pushStatus (T027, T027b)
code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SosSender.kt       # SMS cadangan (T035, tanpa perubahan)
code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SosSenderTest.kt   # tes merah T035
code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientTest.kt  # tes merah T027b (berkas baru)
code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/PairingClientE2ETest.kt  # tes alur pairing pertama (T038, PR-2)
code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/MainActivityConsentWiringTest.kt  # tes instrumentasi BATAL (T026c, PR-2)
docs/decisions.md                                 # entri PR-1 (T041) dan pengecualian PR-2 (T041b)
specs/045-cancel-pair-remote-reason/uji/          # ringkasan hasil uji tanpa data pribadi (terlacak)
DESIGN.md                                          # root repo; diperbarui di PR yang sama (AGENTS.md) Catatan (L-01, 2027-01-01): 045 tidak mengubah warna atau token, sehingga DESIGN.md tidak perlu diubah di 045.
```

**Structure Decision**: tetap pada batas folder yang ada. Tidak ada modul baru di `opg-core`: fungsi murni pembatalan masuk `pairing.rs` yang sudah ada (C9, koordinator 2026-12-31). Tidak ada folder baru.

## Catatan Tambahan: Observabilitas (FR-008, FR-010)

- Belum ada fondasi tanda pengenal permintaan di repo. Dashboard orang tua membuat tanda pengenal permintaan per permintaan pembatalan, mengembalikannya di header respons, dan memakainya di baris log. Fungsi `cancel_log_line(cid, peristiwa, kode, audit)` di adaptor desktop (B7) membentuk baris log tanpa token atau kode pembatalan.
- Log memakai `eprintln!` sesuai pola yang ada.
- Dasar: keputusan koordinator 2026-12-29 17:37 (log terstruktur untuk permintaan pembatalan, opsi 1). Rujukan ke "Prinsip Teknis" dihapus karena sumbernya tidak ada di constitution.md. Cakupan hanya permintaan pembatalan (opsi 1, keputusan koordinator 2026-12-29 17:37). Ini bukan konvensi lintas repo. Penerapan ke alur lain, dan konvensi repo secara umum, berada di spec terpisah.
- Uji log lain: `GET` pada alamat pembatalan dijawab sebelum routing, tanpa tanda pengenal dan tanpa baris log. Kontrak mencatat ini sebagai perilaku, dan T014 mengujinya.

## Catatan Tambahan: Risiko Residual

- **Lockout: satu mekanisme setelah PR-0 (C3, koordinator 2027-01-02).** `/pair` memakai kunci tetap 60 detik di adaptor desktop. `PairingAttempts` di inti bersama tidak dipakai kode produksi (hanya tesnya dan ekspor crate). PR-0 menghapus tipe itu beserta tesnya, lalu menggantinya dengan satu mekanisme hasil pindahan dari dasbor (5 kegagalan, 60 detik, per sumber). Komentar modul baris 7 di `pairing.rs` ikut diubah. Perilaku `/pair` tidak berubah, dijaga tes paritas T044. Ada dua penghitung terpisah dari satu mekanisme itu: satu untuk `/pair` dan satu untuk `/cancel-pair` (Lockout permintaan pembatalan). Alasan: keduanya menjaga rahasia yang berbeda (kode pairing untuk `/pair`, kode pembatalan untuk `/cancel-pair`), jadi satu kode tidak bisa ditebak lewat dua jalur. Hitungan bersama akan membuat percobaan `/pair` yang salah mengunci pembatalan yang sah. Akibatnya satu sumber mendapat 5 percobaan per rahasia per 60 detik; dicatat sebagai utang.
- **H3 (L-9, masuk 045)**: `handle_pair` mendorong perangkat ke memori sebelum simpan. Komit pembatalan menyalin daftar dari memori, jadi perbaikan ini masuk 045 sebagai PR-1b sendiri, sebelum PR-2 (C-1, koordinator 2027-01-01). Urutan (koordinator 2026-12-31, C1 2027-01-01 pilihan B): dalam satu penguncian, cek kode, hitung kode baru di salinan, simpan daftar ke disk, baru ganti memori. Simpan gagal: kode lama tetap berlaku dan perangkat tidak terdaftar. Dua permintaan bersamaan dengan kode sama: hanya satu yang berhasil. Tes merah T043 bagian (a) sampai (c). Penempatan: pemilihan aturan yatim di opg-core (T042, PR-2b), I/O di `sync.rs` (H3, 2027-01-01).
- **Spec 047 belum ada di repo (H3, 2027-01-01).** Perbaikan token di URL `/rules` dan `/release` menjadi tugas wajib spec 047. Koordinator meneruskannya ke pemilik spec 047. Sampai spec itu ada, pengecualian Prinsip IV di Complexity Tracking berlaku untuk spec 045 saja.
- **Utang: bahasa galat jawaban lama (D2, 2027-01-01).** Jawaban `/status` selain 500 baru, dan `/pair`, tetap berisi kode Inggris tanpa pesan Indonesia. Tidak diubah 045.
- **Kode pembatalan (D3, 2027-01-01).** 32 karakter heksadesimal (128 bit) dari `getrandom` (RNG OS, lewat `gen_token`). Tidak ada backoff baru; tebakan 7.200 per hari tidak realistis.
- **Kegagalan audit setelah komit (K-04, 2027-01-01).** Bila catatan `cancel.ok` gagal setelah komit, jawaban tetap sukses dan hanya ada satu baris log. Kegagalan audit setelah komit tidak ditelan: satu baris log memuat audit=gagal (Prinsip IX), dengan tes T013e (H-03, 2027-01-01).
- **Keputusan koordinator M8 (2027-01-01): jadwal uji emulator dan HP fisik.** T029 (emulator, termasuk T026c) wajib selesai sebelum merge PR-2, karena itu satu-satunya bukti pembatalan sebelum rilis. T029b (HP fisik) wajib selesai sebelum spec 045 dinyatakan selesai untuk rilis, karena perilaku sistem merek tertentu tidak bisa dibuktikan emulator. Perangkat vivo sudah tidak ada (kartu 2026-12-31), jadi HP fisik lain dipakai. Penundaan T029b tidak melanggar syarat konstitusi: Prinsip VI mewajibkan uji perangkat di `androidTest/`, bukan perangkat fisik tertentu.

- Token dan kode pembatalan dikirim di body, bukan di path URL. Keputusan agen, disetujui koordinator, 2026-12-30.
- Jaringan putus saat BATAL: pairing tetap ada di dashboard orang tua sampai orang tua menghapusnya manual. Risiko residual yang diterima (lihat Edge Cases di spec).
- Utang lama di luar cakupan 045 (pengecualian disetujui maintainer, C3, 2027-01-01, lihat Complexity Tracking): `/rules` dan `/release` masih menaruh token atau kode di path URL. 045 tidak mengubah keduanya (C2, koordinator 2026-12-31) dan ditunda ke spec 047 sesuai keputusan maintainer 2026-12-29 (cmsg_016kTmogb9rJ9QiMZT9oyoNK263aZLqhAVf1a1Xfs9PQuQ). Baris Complexity Tracking untuk ini ada (Prinsip IV). Persetujuan: cmsg_016kTmogb9rJ9QiMZT9oyoNK9SQVtpTSeiWu9yea71xfr5, 2027-01-01, opsi A. Bukti risiko: kode pembatalan hanya masuk URL pada `/release` setelah pairing dilepas orang tua, tidak pernah pada `/cancel-pair`. Kode hanya ada di isi `/cancel-pair` dan saat pairing. `/release?token=&code=` dipanggil hanya bila `/rules` menjawab 410 (`SyncClient.kt` baris 503 dan 540), yaitu setelah orang tua melepas pairing itu. Token pairing baru ada di alamat `/rules?token=` pada setiap tick (`SyncClient.kt` baris 167 dan 478). Token saja tidak cukup untuk membatalkan. Dampak bila kode bocor lewat jalur lain: penghapusan pairing baru, tanpa akses ke data anak. Log `/cancel-pair` tidak memuat token atau kode (tes T019).
- SMS cadangan bukan jalur baru (keputusan koordinator 2027-01-01): kanal SMS ke nomor darurat sudah ada sebelum 045. Ikut terkirimnya SMS saat ada SOS tertunda sudah disebut di opsi A yang disetujui maintainer (Prinsip III, E1). 045 tidak mengubah isi atau penerima SMS. Isinya hanya nama perangkat yang disaring dan jam, tanpa token atau kode (`sms_text`). Bila isi atau penerima berubah karena 045, butir ini dihentikan dan dilaporkan.
- **M-06 (dashboard lama menghapus `status_seen` saat simpan ulang, H1)**: ditutup. Field yang hilang dibaca sebagai `None`, dan `None` ditolak 409, sehingga pembatalan tidak terbuka kembali. Tes T005 bagian (b), serta T045.

## Catatan Tambahan: Istilah `too_old`

Kode 409 `too_old` juga dipakai untuk pairing yang sudah menerima status. Nama dipertahankan karena kontrak ini aditif dan belum dirilis. Kode respons tetap; penjelasan untuk orang tua ada di aplikasi orang tua yang memegangnya (D5, 2027-01-01).

## Catatan Tambahan: Urutan Tahap

Spec ini dimulai dari `origin/main` `6ddc0fe`. Kode dari cabang lama `claude/spec-045-redo` tidak dibawa. Cabang lama dan PR 162 dibiarkan apa adanya. Urutan yang berlaku: spec, clarify, plan, tasks, analyze (perintah speckit.analyze resmi, hanya baca), gate dari laporan asli, tes merah, implementasi.

## Complexity Tracking

Rujukan asli per baris di bawah adalah riwayat. Dasar pengecualian yang berlaku sekarang adalah kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt` (dipilih maintainer 2027-01-02 04:57:40 UTC, opsi A "Ya, semuanya berlaku", `cmsg_016kTmogb9rJ9QiMZT9oyoNK4K3wSoqTVFKxe7PJvFKdns`). Bagian yang mencakup 045 berbunyi: "3. Pembatalan pairing: fungsi dialog di inti Rust dan semua pengecualian yang sudah disetujui." Jawaban sudah dicek di pesan keputusan sistem (opsi 0). Tidak ada pengecualian baru.

| Pelanggaran | Alasan dan persetujuan | Alternatif yang ditolak |
|---|---|---|
| Prinsip III: SMS cadangan SOS ikut terkirim saat `/status` menjawab 500, bila ada SOS tertunda | Persetujuan: kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt` (2027-01-02 04:57:40 UTC, lihat Complexity Tracking). Akibat yang disebut di catatan nomor 1 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`): "Kalau saat itu ada SOS yang tertunda, SMS cadangan ikut terkirim." Batas: hanya saat ada SOS tertunda dan status gagal disimpan; hanya ke nomor darurat yang diisi (`RulesStore.emergencyContact`); hanya bila izin SEND_SMS diberikan; isi hanya nama perangkat yang disaring dan jam (`sms_text`, tanpa koordinat, token, atau kode); sekali per SOS (flag `sms`); hanya berlaku di spec 045. Catatan kode (diperiksa 2027-01-01): `sendSmsFallback` di `SosSender.kt` dipanggil dari `SyncClient.kt` pada setiap kegagalan LAN, termasuk gagal menarik aturan. Pemicu itu sudah ada sebelum 045. 045 hanya menambah `/status` 500 sebagai pemicu. Pemicu LAN lain sudah ada sebelum 045 dan tidak diubah: dasarnya spec `004-location-geofence-sos`, baris 48 dan skenario 2 (bila saluran data tidak tersedia dan nomor darurat diatur, SMS singkat terkirim). Di luar cakupan 045, dan bukan bagian pengecualian ini (keputusan koordinator 2027-01-01). Kode SOS tidak diubah. | Ditolak: hapus pemicu (SOS terlambat sampai ke orang tua, koordinator 2027-01-01). Asal isi: catatan nomor 1 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`). |
| Prinsip IV: token dan kode di path URL `/rules` dan `/release` (utang lama, bukan kode 045) | Alasan: 045 tidak mengubah kedua endpoint. Mengubahnya memperluas cakupan dan kontrak yang dipakai perangkat lama. Batas: hanya token dan kode di URL `/rules` dan `/release`; hanya berlaku untuk spec 045; perbaikan ada di spec 047. Persetujuan: kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt` (2027-01-02 04:57:40 UTC, lihat Complexity Tracking), opsi A (diteruskan koordinator). Opsi A: "Pengecualian khusus spec 045, diperbaiki di spec 047". Catatan: spec 047 belum ada di repo. Item pelacak: `docs/decisions.md` (D4, 2027-01-01). Spec 047 tidak boleh selesai sebelum token dan kode dipindah dari URL `/rules` dan `/release`, termasuk untuk HP lama. | Ditolak: memperbaiki `/rules` dan `/release` di 045 (perluasan cakupan, ubah kontrak); tanpa pengecualian (menurut analisa, CRITICAL). |
| Prinsip IX: pembersihan aturan per perangkat setelah simpan pairing adalah komit kedua | Alasan: aturan per perangkat (`device_rules`) disimpan di berkas terpisah. Memasukkannya ke komit yang sama dengan daftar pairing mengubah format berkas, yang non-aditif. Cakupan (K3, koordinator 2027-01-01): aturan milik HP yang tersimpan di dashboard (`device_rules`). Pembersihan data di HP anak tidak termasuk. Batas: hanya aturan token yang dibatalkan; sapuan aturan yatim saat dashboard dimuat (T013b, T013k, T042) juga pembersihan sesudah komit pairing, dengan catatan nomor 2 yang sama; pembersihan bisa diulang; aturan yatim tanpa pairing tidak berlaku (T013f, T013l); tidak ada rollback. Persetujuan: kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt` (2027-01-02 04:57:40 UTC, lihat Complexity Tracking). Persetujuan itu tidak mencakup merge. Pembatalan tetap satu operasi atomik (simpan daftar pairing). | Ditolak: satu penyimpanan bersama daftar pairing (mengubah format berkas, non-aditif). Ditolak: aturan tanpa pembersihan (aturan menumpuk). Asal isi: catatan nomor 2 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`). |
| Prinsip IX: galat lama `/pair` (termasuk 500 `pairing_not_saved`) dan `/status` selain 500 baru masih berbahasa Inggris | Alasan: jawaban lama tidak disentuh 045; mengubahnya melanggar Prinsip X untuk perangkat lama. Batas: hanya jawaban galat `/pair` dan `/status` yang tidak diubah 045; jawaban sukses tidak berubah; utang dicatat di Risiko Residual. Persetujuan: kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt` (2027-01-02 04:57:40 UTC, lihat Complexity Tracking). Dasar pengecualian: C-01, direvisi C2 opsi B (koordinator 2027-01-01): body `/pair` 500 tetap teks biasa, wire tidak berubah. | Ditolak: mengubah jawaban lama (wire untuk perangkat lama, Prinsip X); tanpa pengecualian (melanggar IX, CRITICAL). |
| Prinsip X: `/status` menjawab 500 `status_not_saved` saat penanda gagal disimpan (non-aditif untuk semua perangkat anak) | Alasan: status gagal harus terlihat dashboard, tidak boleh dijawab berhasil diam-diam (FR-003). Batas: hanya `/status` saat penanda gagal disimpan; hanya spec 045; perangkat lama tidak dipaksa diperbarui. Disetujui maintainer 2026-12-29 opsi A (riwayat); kartu penegasan `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt`, lihat Complexity Tracking. Versi protokol `status_protocol: 2` (kartu 2026-12-31). Jalur migrasi (F-02) disetujui lewat butir 1 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`). Efek SMS cadangan ada di baris Prinsip III. Perangkat lama tidak dipaksa diperbarui dalam 045. | Ditolak: jawab 200 walau penanda gagal (melanggar FR-003). Asal isi: catatan butir 1 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`). |

**Riwayat H-01 (dicabut):** `cmsg_016kTmogb9rJ9QiMZT9oyoNK9SQVtpTSeiWu9yea71xfr5` (maintainer, 2027-01-01 13:52:34 UTC, "A. Setujui kelimanya / Ya saya setuju"). Pesan ini ditandai `approves_nothing` setelah perangkat dikeluarkan dari akun, sehingga persetujuannya gugur. Dokumen ini tidak memakai H-01 sebagai dasar lagi. Baris III, IV, IX, dan X sekarang merujuk ke kartu penegasan di atas.

**Riwayat rujukan persetujuan (sebelum H-01; tidak dipakai lagi sebagai rujukan):**

| Baris | Persetujuan yang berlaku | Asal isi (bukan persetujuan) |
|---|---|---|
| III | Kartu YQGFv nomor 4 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M`), jawaban "Ya, keempatnya masih berlaku" (`cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW`, 2027-01-01 07.28 UTC) | Butir 1 pesan KKzp8 (`cmsg_016kTmogb9rJ9QiMZT9oyoNKKzp8y6vqbPBLDBaY88Pkdc`) |
| X | Sama seperti III | Butir 1 pesan KKzp8 |
| IX | Sama seperti III | Butir 2 pesan KKzp8 |
| IV | (riwayat, bukan rujukan) Balasan "Oke" (`cmsg_016kTmogb9rJ9QiMZT9oyoNKFWm2rH9frZ5per4GpJqP7U`, 2027-01-01 08.20 UTC) atas rekomendasi A (`cmsg_016kTmogb9rJ9QiMZT9oyoNKAFPoLsj6ZXLVaQATtUxtRd`): "Pengecualian khusus spec 045, diperbaiki di spec 047" | Kartu YQGFv nomor 4 tidak menyebut IV |
| XI | Bukan pengecualian | - |

Pesan `cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA` ditandai `approves_nothing` oleh platform. Pesan itu hanya asal isi, bukan persetujuan.

Rujukan tiga rincian pembatalan (penanda status, kode di isi permintaan, simpan dulu baru dianggap berhasil): disetujui maintainer lewat kartu keputusan cmsg_016kTmogb9rJ9QiMZT9oyoNKHE1xYsRkSdUy4fjHcKsrbR, pilihan "Ya, setuju ketiganya" pada pesan cmsg_016kTmogb9rJ9QiMZT9oyoNKHgNtcGbPovATXYP32ac7dt (2026-12-31 03:12 UTC). Dikonfirmasi ulang: kartu renewal (diajukan 2026-12-31 22:49 UTC, dijawab 2027-01-01 07:28 UTC), cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW. Persetujuan hanya mencakup ketiga rincian itu.

Prinsip IV (C3, 2027-01-01): utang `/rules` dan `/release` dicatat sebagai pengecualian disetujui maintainer, lihat baris Prinsip IV di Complexity Tracking.

Prinsip I dipenuhi lewat fungsi murni di `opg-core` (tanpa pengecualian). Kode mesin tetap Inggris sebagai pengenal API. Pesan untuk orang tua tetap Indonesia dan menyebut kondisi gagal; kode mesin tidak menggantikan pesan (C4, koordinator 2026-12-31). Rujukan Batasan Teknis dihapus karena aturan itu hanya menyebut pesan sistem. Pesan untuk orang tua berbahasa Indonesia lewat hanya `values/strings.xml`. Audit hanya setelah komit (Prinsip IX), tanpa pengecualian.

## Pembagian PR (ME-04, keputusan koordinator 2026-12-31)

Prinsip VIII mensyaratkan satu tujuan per PR. Pembagian ini berlaku, dan tiap PR harus lulus build dan tesnya sendiri.

- **Riwayat pembagian 2026-12-31:** dua PR (PR-1 dan PR-2) dipertahankan sebagai riwayat. Digantikan oleh empat PR keputusan koordinator 2027-01-01 (C-1, opsi 1): PR-0 refaktor tanpa perubahan perilaku (Prinsip VIII); PR-1 dan PR-1b memisahkan perubahan `/status` dan `/pair`; PR-2 hanya pembatalan.
- **PR-0: refaktor lockout (C5, koordinator 2026-12-31).** Penghitung dan kunci dipindah ke fungsi murni yang dipakai `/pair` dan `/cancel-pair`, dengan tes paritas. Tanpa perubahan perilaku. Tugas T044. **Diperluas (keputusan maintainer 2027-01-02, C1 opsi B):** PR-0 juga memindahkan `handle_pair`, `handle_release`, dan Lockout dari dasbor ke `opg-core`, tanpa perubahan perilaku. Bila terlalu besar, dipecah menjadi PR-0a (pairing) dan PR-0b (pelepasan). Tugas T044a sampai T044e.
- **PR-1: jawaban gagal `/status` dan versi protokol.** Penanda status tiga keadaan (H1), `status_not_saved` (500), `status_protocol: 2`, dan pencatatan galat simpan. Tidak ada endpoint pembatalan di PR ini. Daftar tugas per PR ada di tasks.md, bagian Tabel PR. T027 pindah ke PR-1 (verifikasi pushStatus).
- **PR-2: pembatalan pairing dan penghapusan aturan per perangkat.** Endpoint `/cancel-pair`, audit, urutan atomik, perangkat anak, dan dashboard orang tua. Tugas sisanya. Uji pembatalan yang dulu di PR-1 (T005a, T045) pindah ke sini, karena bergantung pada `cancel_transition` (H2, 2027-01-01). PR-2 bergantung pada PR-0, PR-1 (penanda status), dan PR-1b (salinan daftar pembatalan harus sudah benar). Alasan dipisah: PR-1 mengubah perilaku `/status` untuk semua perangkat anak, sehingga perlu ditinjau dan diuji sendiri. Satu tujuan: HP anak bisa membatalkan pairing yang baru dibuat, sehingga pembatalan tuntas di dashboard dan HP (I7 dan A1, koordinator 2027-01-02). Penghapusan aturan per perangkat ada di PR yang sama, karena memisahkannya akan meninggalkan HP yang sudah batal tetapi masih dibatasi.
- **PR-2b: pembersihan aturan yatim (keputusan koordinator 2027-01-02).** Satu tujuan: sapuan aturan yatim saat dashboard dimuat (T013b, T013k, T013l, T042, T042a). Dikerjakan setelah PR-2 dan tidak dipakai oleh PR-2. Tidak mengubah pengecualian Prinsip IX yang sudah disetujui; hanya letak PR-nya.
- **PR-1b: rotasi kode pairing atomik (C-1, koordinator 2027-01-01, opsi 1).** Satu tujuan: alur pairing `/pair` (M-09): perilaku saat simpan gagal (T043), pairing ulang menambah entri baru tanpa menghapus yang lama (T036), tes wire format `/pair` (T028b), T038 (alur pertama Android) pindah ke PR-2 (H3). Tidak bergantung pada PR-1 atau PR-2. Tanpa pengecualian Prinsip VIII.
- Bagian yang tidak bisa dipisah tanpa merusak tes: tes `cancel_and_status_race_keeps_the_status_marker` (T009a) memakai dua sisi sekaligus. Ia masuk PR-2 dan ditulis di deskripsi PR.

Catatan crate: `code/opg-core/src/pairing.rs` berubah, tanpa modul baru. Adaptor desktop juga diubah di `code/desktop-dashboard/src-tauri/src/pairing.rs`.

Urutan langkah pembatalan dihasilkan `cancel_transition` sebagai daftar langkah murni, dan adaptor hanya mengeksekusi (F-01, D-1 opsi a, keputusan koordinator 2026-12-31).

- **Tes alur pairing Android (Clarifications 2026-12-31, G2)**: dibangun dengan server uji tiruan (MockWebServer) yang sudah ada di dependensi tes `code/android-agent/app/build.gradle.kts`. Tanpa dependensi baru.

- **Rincian implementasi (dipindah dari spec Assumptions, M3):** interval sinkronisasi `POLL_INTERVAL_MS` = 30 detik di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt` (L1).

## Lampiran keputusan analisa d214bc5

- **Risiko residual certPin (C3)**: `certPin` disimpan di `onSaveInstanceState` aktivitas BATAL (seperti `KEY_HOST` dan `KEY_PORT`), sehingga bertahan saat layar diputar (A1, koordinator 2027-01-02). Bila proses mati saat dialog terbuka, pembatalan tidak terjadi; token belum tersimpan (FR-013), jadi tidak ada pairing yatim. Diterima sebagai risiko residual.
- **Lokasi `cancel_log_line` (B7)**: adaptor desktop, `code/desktop-dashboard/src-tauri/src/pairing.rs`. Penyusunan baris dan asersi tanpa I/O.
- **Ekspor UniFFI (A4, D1)**: daftar lengkap di kontrak bagian "Permukaan UniFFI (D1 opsi A)". `CancelError` tidak diekspor.
- **Urutan langkah (sumber normatif)**: `contracts/cancel-pair.md` bagian "Urutan cek" (langkah 0 sampai 5, termasuk 2b). Nomor langkah di bagian lain plan hanya ilustrasi.
- **Fungsi murni di `opg-core` (F4)**: `cancel_transition`, `status_seen_transition`, `CancelError`, `dialog_allows_cancel`, `DialogChoice`, `orphan_rule_tokens`, fungsi keadaan berkas (T042), dan penghitung serta kunci lockout (T044).
- **Keamanan PR-2 berdiri sendiri (keputusan koordinator 2027-01-02)**: `device_rules` dikunci per token (M-3). Pairing ulang memberi token baru, sehingga aturan yatim dari token lama tidak berlaku untuk HP yang dipasangkan ulang. Ini diuji T046d di PR-2. Urutan PR tetap di tasks.md (PR-0 → PR-1 → PR-1b → PR-2 → PR-2b); tidak ada syarat mendahulukan PR-2b (I6, koordinator 2027-01-02).
- **Kode pembatalan = `release_code` yang ada (pencocokan kode, 2027-01-02)**: `PairedDevice.release_code` (`pairing.rs:28`) sudah ada dan dibuat `gen_token` (32 hex, RNG OS). 045 menambah pemakaiannya di `/cancel-pair`, tidak membuat kode baru. `/release` yang sudah ada tetap membawa kode di URL (utang Prinsip IV).
- **Tenggat utang token di URL (H1, keputusan koordinator 2027-01-02)**: spec 047 harus selesai sebelum rilis publik pertama Pagari. Tenggat ini dicatat di `docs/decisions.md` (entri 2027-01-02). Ini tenggat utang, tidak memperluas pengecualian Prinsip IV.
- **`.specify/extensions.yml` (H3, keputusan koordinator 2027-01-02)**: berkas ini alat lokal yang gitignored dan hanya ada di Mac. Ia tidak di-commit dan bukan bagian dari PR ini. Gate dijalankan di Mac. Keluaran gate beserta hash commit dilampirkan di PR. Pemiliknya koordinator. Bila gate tidak bisa dijalankan, statusnya FAIL dan PR tidak di-merge.
- **Cakupan dashboard dan pemanggil (pencocokan kode, 2027-01-02)**: 045 tidak mengubah `desktop-dashboard/src/main.ts`. Perubahan dashboard hanya di Rust (`pairing.rs`, endpoint `/cancel-pair`, dan `sync.rs` untuk aturan per perangkat). Tidak ada panel pesan (D5) dan tidak ada tampilan alasan (dipindah ke spec 046). Pemanggil `/cancel-pair` adalah `PairingClient.cancel` (T022), yang dipanggil dari tombol BATAL di `MainActivity.kt` (T026a).
- **Alasan kamera dan `reason` (pencocokan kode, 2027-01-02)**: `RemoteFrame` di Android (`SyncProtocol.kt:50`) dan `opg-core/src/events/remote.rs` belum punya field `reason`. Pemetaan `camera_permission_denied` dan `notifications_off` ada di spec 046 dan tidak punya tugas di 045.
- **Lingkup di luar 045 (keputusan koordinator 2027-01-02, bukan persetujuan maintainer)**: alasan kegagalan sesi kamera dipisah ke spec 046 karena satu spec untuk satu tujuan. Daftar pekerjaan 046 yang harus tercatat: field `reason` opsional di `RemoteFrame` (`opg-core/src/events/remote.rs` dan `SyncProtocol.kt:50`), pemetaan `camera_permission_denied` dari izin CAMERA dan `notifications_off` dari `RemoteSessionNotice` di `SyncClient.kt` (sekitar baris 392 sampai 397), serta pesan di dashboard. Folder `specs/046-*` belum ada di repo; dibuat lewat `/speckit-specify` saat giliran 046.
- **Rencana migrasi FFI (D1 opsi A)**: tidak ada migrasi storage; perubahan hanya menambah fungsi dan satu record. Langkah: tambah fungsi di `opg-core`, bangkitkan ulang bindings Kotlin di `uniffi/opg_core/` (PR-2, T026), bangun `.so` per ABI dan komit manual (T026e), lalu `PairingClient.cancel` memakai fungsi baru (T022). **Rollback**: hapus fungsi dan kembalikan body di Kotlin. Penambahan aditif, jadi APK lama tetap berjalan.
- **Penegasan ulang persetujuan (koordinator 2027-01-02)**: persetujuan lama yang dirujuk ke pesan yang kini `approves_nothing` (karena perangkat dikeluarkan dari akun maintainer) ditegaskan ulang di kartu `cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt` (pilihan A "Ya, semuanya berlaku", 2027-01-02 04:57 UTC). Cakupannya: izin kerja (merge bila tinjauan bersih dan semua hijau; commit dan push ke `claude/*` tanpa force push; buka PR dan picu CodeRabbit; catat hasil clarify dan analisa asli 0 kritis dan 0 ambigu) serta fungsi dialog di inti Rust dan semua pengecualian yang sudah disetujui. Rujukan lama tetap sebagai riwayat. Cakupan pengecualian tidak bertambah.
- **Pemeriksaan `/status` dan token (C4)**: `/status` tidak membawa token di URL. `SyncClient.kt` memanggil `https://host:port/status` tanpa query. Pengecualian Prinsip IV hanya untuk `/rules` dan `/release`.
- **Prinsip I (keputusan maintainer 2027-01-02, opsi B)**: `handle_pair`, `handle_release`, dan Lockout pindah ke `opg-core` di PR-0. Tidak ada utang dan tidak ada pengecualian untuk Prinsip I. Tes perilaku lama ditulis dan lulus sebelum pemindahan, lalu lulus lagi sesudahnya tanpa diubah.
- **Tes emulator di luar CI (C8)**: tes instrumentasi emulator tidak masuk CI. Bukti hijau dicatat manual di `uji/` (utang).

- **Token dan kode pembatalan selama dialog (U1, koordinator 2027-01-02)**: `release_code` dan token tidak ditulis ke `onSaveInstanceState` dan tidak ke preferensi sebelum persetujuan. Keduanya ditahan di ViewModel aktivitas BATAL, sehingga bertahan saat layar diputar. Tes rotasi ada di T026c. Setelah persetujuan, penulisan ke preferensi memakai jalur yang sudah ada (FR-013). Bila proses mati saat dialog terbuka, tidak ada yang tersimpan, sehingga tidak ada pairing yatim.
- **Kebersihan repo (K5, 2027-01-02)**: folder `uji/` belum ada dan dibuat saat uji manual (T026d, T029). Isinya hanya ringkasan tanpa data pribadi.

- **PR-L: bersihkan URL dan isi galat dari log (keputusan koordinator 2027-01-02, K2)**: satu tujuan, dikerjakan sebelum PR-1 dan di cabang terpisah dari main. Tes merah dulu: galat yang membawa URL tidak menghasilkan URL di baris log. Sisi Kotlin: `SyncClient.kt` baris 86, 110, 140, 179, 217, 559, dan `PairingClient.kt` baris 42. Sisi Go: galat `request` di tsnetshim. Log hanya memuat nama kelas galat dan kode status, tanpa pesan dan tanpa `cause`. Prinsip VII dipenuhi setelah PR-L digabung. URL `/rules` dan `/release` tetap di bawah pengecualian Prinsip IV sampai spec 047.

- **SMS cadangan (keputusan koordinator 2027-01-02)**: tidak melanggar Prinsip IV, karena kanal dan isinya sudah ada sebelum 045 dan isinya tidak memuat token atau kode. 045 hanya menambah keadaan yang memicunya. Sudah tercatat di pengecualian Prinsip III.
- **PR-L (keputusan koordinator 2027-01-02)**: dikeluarkan dari 045 dan dikerjakan sebagai bug di PR #177 (`claude/fix-log-token`) dari main. Merge sebelum PR-1, lalu cabang 045 diselaraskan dengan main.
- **Kewenangan keputusan (keputusan koordinator 2027-01-02)**: koordinator memutuskan keputusan teknis, klarifikasi spec, strategi tes, dan urutan tugas. Perubahan atau pengecualian konstitusi, arsitektur, fitur baru, dan tujuan produk tetap di maintainer. Keputusan lain cukup merujuk ke sini.

## Catatan keputusan 2027-01-02

- **C1 (Prinsip I): dijawab maintainer, opsi B "Pindahkan sekarang"** (kartu cmsg_016kTmogb9rJ9QiMZT9oyoNKJ7xst9rGjXKUvksTW9BhNQ, 2027-01-02 10:33:31 UTC). Kode pairing lama tidak tetap di aplikasi desktop setelah pemindahan. Pekerjaan dilakukan di PR-0, sebelum kode pembatalan.
- **A1 (inti memutuskan lockout):** inti memutuskan keadaan terkunci dan menghasilkan `Locked`. Adaptor hanya memberi waktu sekarang dan menyimpan data penghitung.
- **Nama berkas dan fungsi (dipindah dari spec):** `MainActivity.kt` (layar utama, cabang ditutup paksa), `dialog_allows_cancel` dan `DialogChoice` di `opg-core`, `gen_token` dan `pairing.rs` di dasbor, endpoint `/pair`, `/status`, `/cancel-pair`, `/rules`, dan `/release`, kode galat `pairing_not_saved` dan `status_not_saved`, `identity()` di data-model.md, dan `values/strings.xml`.
- **Keputusan teknis pemindahan (koordinator 2027-01-02, untuk PR-0):**
  1. Logika `handle_pair`, `handle_release`, dan Lockout pindah ke `opg-core`. Server HTTP, penyimpanan ke disk, waktu, dan tampilan tetap di dasbor sebagai adaptor tipis.
  2. Dikerjakan di PR-0, sebelum kode pembatalan. PR-0 hanya memindahkan, tanpa perubahan perilaku. Bila terlalu besar, dipecah: pairing dulu (PR-0a), lalu pelepasan (PR-0b).
  3. Tes perilaku lama ditulis lebih dulu (kode HTTP, isi jawaban, lockout, pairing ulang, pelepasan, HP versi lama). Tes yang sama lulus sebelum dan sesudah pemindahan (T044a sampai T044d).
  4. Format data tersimpan dan protokol tidak berubah. Dasbor memakai crate Rust langsung, jadi tidak perlu simbol UniFFI baru. Bila ternyata perlu, atau ada perilaku yang terpaksa berubah, pekerjaan berhenti di bagian itu dan dilaporkan.
  5. Bagian dokumen yang menunda pemindahan sampai peran orang tua di Android sudah diselaraskan.
- Analisa ulang dijalankan setelah PR #177 digabung.

## Kontrak pemindahan PR-0 ke inti (keputusan koordinator 2027-01-02)

Sumber: `code/desktop-dashboard/src-tauri/src/pairing.rs` pada cabang ini (`handle_pair` baris 611, `handle_release` baris 568, `Lockout` baris 44 sampai 103). Tujuan: fungsi di `opg-core` murni. Waktu, kode baru, dan token baru masuk sebagai parameter. Tidak ada I/O, tidak ada `now_secs()`, tidak ada RNG di inti.

**Nama baru di `code/opg-core/src/pairing.rs`.** Tidak memakai nama 036 (`remote_carried_on_pair`, `remote_carried_on_unpair`, `remote_dialog_required`). Nama dicek bentrok saat implementasi.

### Lockout (dari `Lockout`, `MAX_FAILED_ATTEMPTS`, `LOCKOUT_SECS`, `MAX_TRACKED_SOURCES`)
- `pairing_lockout_is_locked(lockout: &LockoutState, source: &str, now: u64) -> bool`
- `pairing_lockout_record_failure(lockout: &mut LockoutState, source: &str, now: u64)`: tambah satu, kunci 60 detik di kegagalan kelima, lalu `prune`.
- `pairing_lockout_clear(lockout: &mut LockoutState, source: &str)`
- `pairing_lockout_prune(lockout: &mut LockoutState, now: u64)`: buang yang sudah lewat, lalu yang paling lama tidak dilihat sampai 64 sumber.
- `LockoutState` memegang `HashMap<String, AttemptCount>`. Bentuk JSON yang disimpan sama (`sources` dengan `failed_attempts`, `locked_until`, `last_seen`).
- Galat: tidak ada. Fungsi tidak gagal.

### Pairing (dari `handle_pair`)
- `pairing_decide(input: &PairInput) -> PairDecision`. Urutan cek sama dengan kode sekarang: kedaluwarsa, terkunci, tujuan tidak dikenal, lalu kode.
- `PairInput` berisi: `now`, `code_expired`, `source_locked`, `purpose: Option<&str>` (None bila body tidak terbaca), `code: Option<&str>`, `expected_code: &str`, `child_id: Option<&str>`, `parent_public_key: Option<&str>`, `device_name`, `pending_invite: Option<PendingInviteView>` (child_id dan role), `new_token`, dan `new_release_code`.
- `PairDecision`: `Expired`, `Locked`, `WrongPurpose`, `InvalidCode` (adaptor mencatat kegagalan), `BadChildId`, `NoPendingInvite`, `BadParentKey`, atau `Paired(PairedOutcome)`.
- `PairedOutcome` berisi: `device` (token, release_code, device_name, paired_at = now, child_id), `grant: Option<ParentGrantSpec>` (hanya untuk tujuan `parent`), `rotate_code: bool`, dan `clear_lockout_source: bool`.
- Galat: hanya lewat varian `PairDecision`. Tidak ada `Result`.

### Pelepasan (dari `handle_release`)
- `release_decide(input: &ReleaseInput) -> Result<ReleaseOutcome, ReleaseError>`.
- `ReleaseInput`: `token: Option<&str>`, `code: Option<&str>`, `report_child_id: &str`, `devices: &[PairedDevice]`, `released: &HashMap<String, String>`.
- `ReleaseOutcome`: `token` yang dilepas.
- `ReleaseError`: `Unauthorized` (token atau kode tidak ada atau salah) dan `ChildMismatch`. Dipetakan adaptor ke 401 `unauthorized` dan 400 `child_mismatch`.

### Tetap di adaptor dasbor (`src-tauri/src/pairing.rs`)
- Server HTTP, pembacaan body, dan `read_body` (termasuk 413, 400 body tidak terbaca).
- `serde_json` untuk body `/pair` dan `ReleaseReport::decode` (400 `bad_report`). Hasil parse masuk ke `PairInput` sebagai `Option`.
- `now_secs()`, `gen_token()`, dan `gen_code()` (RNG OS). Nilainya masuk sebagai parameter.
- Membaca `remote.json` untuk `remote_host` dan `remote_authkey` di jawaban `paired`.
- Menambah `ParentGrant` ke penyimpanan grant. Duplikat menghasilkan 409 `duplicate_parent` sebelum perangkat disimpan, seperti sekarang.
- Menyimpan `devices`, `released`, dan lockout ke disk (`persist::save_json`). Galat simpan menghasilkan 500 `pairing_not_saved` dan 500 `release_not_saved`.
- Mengubah memori: perangkat didorong sebelum simpan (H3, diperbaiki di PR-1b, sengaja tidak diubah di PR-0), `rotate_code`, dan `clear`.
- Audit `device.release` setelah guard dilepas.

### Catatan perubahan tak terlihat
- `paired_at` dan `created_at_ms` memakai `now` yang sama dengan awal permintaan. Kode sekarang memanggil `now_secs()` lagi, jadi selisih paling besar satu detik. Tes T044a tidak membandingkan stempel waktu. Tidak ada perubahan format.

### Urutan jawaban (tidak berubah)
1. `expired` (200 JSON), `locked_try_later` (200 JSON), `wrong_purpose` (200 JSON), `invalid_code` (200 JSON, dicatat sebagai kegagalan).
2. `bad_child_id` (400), lalu untuk tujuan `parent`: `no_pending_invite` (409), `bad_child_id` (400), `bad_parent_key` (400), `duplicate_parent` (409).
3. `paired` (200 JSON), atau `pairing_not_saved` (500).
