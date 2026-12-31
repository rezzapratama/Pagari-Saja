# Implementation Plan: Pembatalan pairing dari perangkat anak

**Branch**: `claude/spec-045-ulang` | **Date**: 2026-12-29 | **Spec**: [spec.md](./spec.md)

## Summary

Dashboard orang tua menerima permintaan pembatalan pairing dengan token dan release code, lalu menghapus pairing yang baru dibuat dan belum pernah menerima status. Penanda "sudah menerima status" disimpan ke disk sebelum diubah di memori. Alasan kegagalan sesi kamera dipisah ke spec 046. Cabang ini dimulai ulang dari `origin/main` (`6ddc0fe`). Tidak ada kode lama yang dibawa. Setiap perubahan kode ditulis setelah tes merah.

## Technical Context

**Language/Version**: Rust 2021 (desktop src-tauri); Kotlin (Android, minSdk 26, JDK 17)
**Primary Dependencies**: tiny_http (TLS), serde, rustls-pki-types (desktop); `TlsPinning` (Android)
**Storage**: `paired-devices.json` (berkas data pairing dashboard orang tua). Tidak ada migrasi: field baru memakai `#[serde(default)]`
**Testing**: `cargo test --lib` (desktop src-tauri), `cargo test` (opg-core, ANL-06), `./gradlew testDebugUnitTest assembleDebug` (Android)
**Target Platform**: dashboard orang tua desktop (Tauri), perangkat anak Android
**Project Type**: monorepo multi-platform
**Performance Goals**: pembatalan selesai dalam satu permintaan lokal. Batas waktu sisi perangkat anak 5000 ms (tes T033); dashboard tidak menambah batas
**Constraints**: kontrak aditif; tanpa server developer; tanpa rahasia di log
**Scale/Scope**: satu permintaan baru, satu penanda baru di pairing, satu panggilan di aplikasi perangkat anak

## Constitution Check

*GATE: lulus sebelum Phase 0. Dicek ulang setelah Phase 1.*

| Prinsip | Status | Catatan |
|---------|--------|---------|
| I. Inti Bersama, Shim Tipis | Lulus | Perubahan data pembatalan dan penanda dihitung sebagai fungsi murni di `opg-core` (`cancel_transition`, `status_seen_transition`). Adaptor desktop hanya mengunci, menulis berkas, mengganti memori, dan mencatat log. Tidak ada aturan keputusan di Kotlin atau adaptor. |
| II. Tanpa Server Developer | Lulus | Semua lewat LAN. Tidak ada layanan baru. |
| III. Local-First | Dilanggar, disetujui (lihat Complexity Tracking) | SMS cadangan SOS bisa keluar saat `/status` gagal. Data lain tidak keluar dari perangkat. |
| IV. Enkripsi End-to-End | Dilanggar tercatat (lama, tidak ditambah 045). Rezza setuju dibereskan bersama protokol baru model C (cmsg_016kTmogb9rJ9QiMZT9oyoNK263aZLqhAVf1a1Xfs9PQuQ, 2026-12-29); rujukan spec 047 | Pembatalan lewat TLS yang dipin ke sertifikat pairing. Token dan release code di body, bukan di path URL. Pelanggaran lama `/rules` dan `/release` (token di path URL) sudah ada sebelum 045, tidak ditambah 045, dan tidak disetujui sebagai pengecualian. Perbaikannya dibereskan bersama protokol baru model C di spec 047. Rezza, 2026-12-29 18:23:58Z: "ini dibereskan bersama protokol baru model C" (keputusan 3, diteruskan koordinator). Lihat Catatan Risiko Residual. |
| V. Terbuka dan Dapat Diaudit | Lulus | Pembatalan yang berhasil dicatat di log audit tanpa rahasia. Utang `/release` dan `/rules` dicatat di bagian Risiko Residual. |
| VI. Test-First untuk Logika Inti | Lulus | Setiap perubahan kode didahului tes merah. Tidak ada pengecualian. |
| VII. Tanpa Rahasia di Repositori (NON-NEGOTIABLE) | Lulus | Tes memakai nilai contoh. Tidak ada rahasia baru di repo. |
| VIII. Kode Rapi dan Modular | Lulus | Satu tujuan: pembatalan pairing. Alasan kamera dipisah ke spec 046. |
| IX. Penanganan Galat Konsisten | Dilanggar, disetujui Rezza untuk pembersihan aturan (catatan nomor 2). Audit percobaan: keputusan teknis koordinator, bukan jawaban Rezza (lihat Complexity Tracking) | Operasi komit tunggal: simpan daftar pairing. Sebelum itu state lama utuh (T013c, T013d, T013e). Setelah itu, aturan yatim dibersihkan dan tidak berlaku (T013f, T013l). Pesan untuk orang tua berbahasa Indonesia; kode mesin Inggris sesuai Batasan Teknis. |
| X. Kompatibilitas Terjaga | Lulus dengan catatan (lihat Complexity Tracking) | D-04 (`/status` menjawab 500 saat simpan gagal) disetujui Rezza 2026-12-29 opsi A. Jalur migrasi perangkat anak lama: jawaban non-2xx dianggap galat, dicoba lagi pada tick berikutnya tanpa kehilangan data (`SyncClient.kt` baris 179 dan 366; tes T027b). Versi protokol status `2` (T028c, T028d), rollback ada di plan. Keputusan koordinator 2026-12-31 (K-2). Jalur migrasi eksplisit (F-02, opsi A): perangkat versi lama menerima 500 dan mencoba lagi; bila ada SOS tertunda, SMS cadangan ikut terkirim, dicatat sebagai pengecualian di Complexity Tracking. Rujukan persetujuan Rezza: cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA. |
| XI. Arsitektur Beku Tanpa Persetujuan | Lulus | Permintaan pembatalan disetujui maintainer Rezza (2026-12-29), cakupan hanya permintaan ini. Usulan, dampak, alternatif, dan rollback ada di bagian Usulan Prinsip XI. |
| XII. Pemisahan Folder | Lulus | Berkas berada di folder yang sudah ada. |
| XIII. Kebersihan Repositori | Lulus | Laporan uji lokal tetap di `.specify/bugs/` yang diabaikan git. |

**Hasil**: Prinsip I, X, dan XI lulus. Prinsip III dan IX (pembersihan aturan) disetujui Rezza. Prinsip IV lama dicatat sebagai utang. Audit percobaan pada Prinsip IX adalah keputusan teknis koordinator dan dicatat terpisah.

## Usulan Prinsip XI

- **Keputusan lokasi logika (2026-12-31)**: Keputusan Rezza 2026-12-31 (kartu, pilihan B): "Sepertinya B, persoalannya jika orang tua tidak memiliki pc/desktop artinya orang tua hanya menggunakan android/ios, namun kita fokus dulu pada android agar satu2 persatu terselesaikan". Konsekuensi: aturan pembatalan (jendela 600 detik, penanda status, release code, izin orang tua, urutan komit) ada di `code/opg-core/src/cancel_pair.rs` sebagai fungsi murni. `pairing.rs` hanya adaptor HTTP, penyimpanan, dan log. Cakupan 045 tetap pembatalan saja. `handle_pair` dan `handle_release` dipindah nanti bersama spec peran orang tua di Android (utang, koordinator 2026-12-31). Permukaan UniFFI tidak ditambah di 045. Bila ternyata perlu, dilaporkan dulu sebagai perubahan arsitektur tersendiri.

Kutipan Prinsip XI: "Perubahan arsitektur dasar wajib lewat spec di `specs/<nomor>-<fitur>/` dan persetujuan maintainer sebelum penulisan kode." Daftar yang termasuk arsitektur dasar mencakup permukaan FFI dan model transport.

- **Alasan**: fitur pembatalan butuh satu permintaan baru di jalur pairing yang sudah ada, dengan penanda status tahan restart.
- **Dampak**: ada satu permintaan baru di listener pairing TLS dashboard orang tua. Tidak ada perubahan permukaan FFI (`RemoteFrame` dan UniFFI tidak disentuh). Tidak ada model transport atau penyimpanan yang baru, hanya satu field opsional di data pairing.
- **Alternatif yang ditolak**: tanpa permintaan baru (ditolak: tidak ada cara lain bagi perangkat anak untuk membatalkan pairing dari sisi perangkat anak). Rahasia di path URL (ditolak: Prinsip IV).
- **Rencana migrasi**: tidak ada migrasi storage. Field `status_seen` memakai `#[serde(default)]`.
- **Rencana rollback**: hapus penanganan permintaan baru. Arah rollback berkas: berkas versi baru dibuka kode lama tanpa galat, karena field tak dikenal diabaikan dan tidak ada `deny_unknown_fields` (tes T005c). Kode lama tidak punya endpoint pembatalan, jadi tidak ada pembatalan yang bisa terjadi setelah rollback (koordinator 2026-12-31, nomor 3). Berkas data yang sudah berisi `status_seen` tetap terbaca oleh dashboard orang tua lama, karena deserialisasi mengabaikan field tak dikenal. Perangkat anak yang sudah memanggil permintaan baru akan menerima 404 dan mencatat galat (lihat kompatibilitas di kontrak). Rollback D-04 (MED-1, penerima risiko: Rezza sebagai pemilik proyek; dijalankan hanya atas keputusan maintainer): kembalikan jawaban `/status` lama, yaitu 200 walau penanda gagal disimpan, dan hapus jalur 500 `status_not_saved`. Tes T012a, T012b, T013, T013b, T013c, T013d, T013e, T013f, T013g, T013h, T013i, T013j, T013k, T013l, T013a, T014, T015, T016, T016a, T017, T018, T019, T020, T021, T022, T023, T024, T025, T025b, T025c, T026, T026a, T026b, T027, T027a, T028, T028a, T027b ikut dihapus dengan jalur itu. Dashboard orang tua lama yang menyimpan ulang berkas data menghapus `status_seen`, sehingga pairing baru yang kurang dari 600 detik dan sudah menerima status bisa dibatalkan selama jendela itu (M-06). Risiko ini dibatasi oleh jendela 600 detik.
- **Persetujuan maintainer**: Rezza, 2026-12-29 (dibalas di thread 17:28:51Z). Pertanyaan koordinator: "bolehkah dashboard orang tua menerima permintaan pembatalan dari perangkat anak?" Jawaban Rezza: "Pembatalan pairing: Ya boleh". Cakupan: hanya permintaan pembatalan pairing ini. Perubahan arsitektur atau fitur lain harus didiskusikan dulu dengan Rezza, termasuk spec 046.
- **Rincian yang ikut disetujui (kartu keputusan, 2026-12-31 03:12:06Z, pilihan "Ya, setuju ketiganya")**: pertanyaan "apakah tiga rincian ini termasuk pembatalan pairing yang sudah Anda setujui?" dijawab Rezza dengan "Ya, setuju ketiganya". Tiga rincian itu: (1) dashboard orang tua menyimpan `status_seen`, sehingga perangkat anak tidak bisa membatalkan sendiri setelah pernah melapor; (2) kode pembatalan di isi permintaan, bukan di path URL; (3) dashboard orang tua menyimpan ke disk dulu baru menganggap berhasil. Ketiganya termasuk cakupan persetujuan Prinsip XI ini (CRITICAL-1 dari analisa putaran kelima).

## Keputusan Desain

- **Pemisahan logika (putaran 17, keputusan koordinator 2026-12-31)**: `cancel_transition` (`opg-core`) menerima keadaan dan permintaan, lalu mengembalikan keadaan baru dan daftar langkah. `status_seen_transition` (`opg-core`) melakukan hal yang sama untuk penanda. Urutan adaptor mengikuti FR-004: (1) kunci sync lalu pairing, (2) panggil fungsi murni, (3) catat audit `cancel.requested` (percobaan), (4) simpan salinan daftar (satu-satunya komit), (5) ganti memori, (6) catat audit `cancel.ok`, (7) simpan aturan per perangkat tanpa token (terpisah; galat tidak mengubah jawaban). Tidak ada tipe desktop yang masuk inti.
- **Pairing ulang dan BATAL (keputusan koordinator 2026-12-31)**: `handle_pair` (`pairing.rs`) menambah entri baru tanpa menghapus entri lama. BATAL hanya mencocokkan token dan release code entri itu, sehingga pairing lama yang masih sah tidak terpengaruh. Pairing lama tetap ada di dashboard sampai dihapus manual; utang yang sudah ada, tidak diubah 045. Perangkat anak hanya menyimpan token terbaru. Pairing pertama: token baru disimpan hanya setelah dialog disetujui (`MainActivity.kt` baris 203 sampai 215; `SyncClient.kt` baris 142). Tes: T036, T037.
- **Cabang `isFinishing` (F-18)**: dipetakan ke `ConsentChoice.DISMISSED` dan diuji T025b. `shouldSendCancel` hanya benar untuk `NEGATIVE_BUTTON`.
- **Istilah (F-20)**: `pembatalan` adalah aksi perangkat anak; `pelepasan` adalah unpair yang sudah ada (glosarium); `hapus pairing` adalah tombol manual di dashboard orang tua. Ketiganya sengaja dipisah. Glosarium belum memuat `pembatalan` dan `hapus pairing`; pembaruannya di PR terpisah.
- **Bahasa galat (F-17, arahan koordinator 2026-12-31)**: kode mesin (`too_old`, `cancel_not_saved`, `CancelError`) tetap Inggris sebagai pesan sistem (Batasan Teknis). Pesan untuk orang tua ada di berkas string per locale: default Indonesia, `values-en` Inggris, `values-ms-rMY` Melayu (pola `pair_cancelled`).

- **Versi protokol status (Prinsip X, keputusan Rezza 2026-12-31 "Tambah versi protokol")**: jawaban sukses `/status` memuat `"status_protocol": 2`. Dashboard orang tua lama tidak mengirim field ini, jadi perangkat anak menganggapnya versi `1`. Perangkat anak tidak perlu membaca versi di 045. Tes merah T028c membuktikan dashboard orang tua mengirimnya. Bentuk ini bisa diteruskan protokol model C di spec 047 tanpa membangun 047 sekarang. Perangkat anak versi lama tetap menerima 500 saat penyimpanan gagal (D-04, keputusan Rezza 2026-12-29), dan tidak ada jawaban lama yang dipertahankan.

- **Aturan per perangkat ikut dibersihkan (M-3, keputusan koordinator 2026-12-31 pilihan A; bukan jawaban Rezza)**: pembatalan menghapus entri aturan per perangkat untuk token itu (`device_rules`, lihat `set_device_rules` di `sync.rs`). Urutan (C-2, HI-02, keputusan koordinator 2026-12-31): cek, tolak 409 bila ada ParentGrant, catat audit `cancel.requested`, simpan pairing (satu-satunya komit), catat `cancel.ok`, lalu hapus aturan dengan simpan terpisah. Tidak ada rollback. Bila penghapusan aturan gagal, pembatalan tetap berhasil, kegagalan dicatat tanpa token, dan aturan yatim dibersihkan pada kesempatan berikutnya. Aturan yatim tidak berlaku karena token sudah tidak dikenal. Bila pembersihan ulang butuh mekanisme baru, itu menjadi risiko residual. Log perangkat tidak dihapus. Tes merah T013a.

- **Penanda tahan restart (FR-003)**: `PairedDevice` mendapat `#[serde(default)] status_seen: bool`. Urutan saat permintaan status pertama diterima: (1) cek token, (2) salin daftar perangkat dan set penanda di salinan, (3) simpan ke berkas data pairing, (4) bila berhasil, ganti daftar di memori dan catat status, lalu jawab sukses. Bila (3) gagal, memori tidak berubah dan jawabannya gagal. Permintaan status berikutnya, saat penanda sudah `true`, tidak menulis berkas (A-02), sehingga kegagalan simpan hanya bisa terjadi pada status pertama.
- **Kunci tunggal (H-D, H-02)**: `handle_status` dan `cancel_transition` memegang kunci sync lalu kunci pairing (urutan yang sama dengan `handle_status`) sepanjang cek token, baca `statuses`, salin, simpan, ganti daftar, dan tulis audit. Urutan sync lalu pairing mencegah deadlock. Tes balapan ditulis sebagai T009a. Tidak ada jeda di antara keduanya, sehingga `handle_pair` atau `unpair` tidak bisa menyisipkan perubahan di tengah. Tidak ada rollback: memori diganti hanya setelah simpan berhasil, dan seluruh langkah berjalan di bawah kunci yang sama.
- **Pemeriksaan pembatalan**: `cancel_transition` menolak pairing yang lewat batas atau sudah menerima status bila `status_seen` atau token ada di `SyncState.statuses`. Kedua sumber dicek agar pengaman di memori tetap berlaku.
- **Simpan gagal saat batal**: salinan daftar dibuat sebelum penghapusan. Bila simpan gagal, daftar di memori tidak pernah diubah (salinan dibuang) dan jawabannya gagal.
- **Satu baris log saat simpan gagal (H-B)**: fungsi simpan yang ada mencetak sendiri. Untuk jalur pembatalan dan jalur status dibuat varian `save_json_quiet` yang tidak publik (`pub(crate)`). Varian itu mengembalikan galat tanpa mencetak, sehingga satu-satunya baris log berasal dari handler, dan galat tetap tercatat tepat sekali. Tugas T012a menguji hitungan ini.
- **Galat di perangkat anak (FR-009)**: `PairingClient.doCancel` menangkap `Exception`, mencatat kode tetap ke `LastErrorStore.record`, lalu mengembalikan `false`. Tidak ada blok kosong.
- **Sisi perangkat anak saat status gagal (FR-006)**: `pushStatus` melempar galat non-2xx dan dicoba ulang pada tick berikutnya. Pairing di perangkat anak tidak berubah. Diverifikasi pada T027.
- **Hubungan dengan `unpair` yang ada (H-03)**: pola simpan-lalu-pulihkan sama dengan `PairingState::unpair`. Perbedaan yang disengaja: `unpair` menulis entri di `released` agar perangkat anak menerima 410 dan melepas diri. Pembatalan tidak menulis `released`. Helper tidak dibagi, karena langkah tambahan kedua fungsi berbeda.
- **Pemicu pembatalan (FR-005)**: tombol negatif BATAL di dialog konfirmasi setelah pairing berhasil. Jalur dialog yang ditutup paksa (`isFinishing`) tidak memanggil `cancel` (H-04). Fungsi murni `shouldSendCancel(choice: ConsentChoice): Boolean = choice == NEGATIVE_BUTTON` (T025, T025b, T025c, T026, T025b) memastikan hanya kasus itu yang memanggil `cancel` (H-03, H-04). Callback dialog membawa `ConsentChoice` dengan nilai `NEGATIVE_BUTTON` atau `DISMISSED`, sehingga dua boolean tidak diperlukan. Kabel UI di `MainActivity` tidak diuji unit dan diverifikasi manual di quickstart bagian 3.
- **Pesan untuk orang tua (D-02, opsi 2)**: respons pembatalan tetap berisi kode mesin tetap. Dashboard orang tua menampilkan pesan berbahasa Indonesia untuk kegagalan pembatalan ini saja, di panel pairing. UI dikerjakan dengan skill impeccable sesuai AGENTS.md, dan DESIGN.md diperbarui dalam PR yang sama. Ini memenuhi janji spec dan Prinsip IX, bukan fitur baru.
- **Pemetaan galat sisi dashboard orang tua untuk permintaan pembatalan (C-02)**: body yang bukan UTF-8 dan body yang rusak dipetakan ke 401 `unauthorized` dengan satu baris log dan tanda pengenal, tanpa isi body.
- **Pairing lama dan pembatalan terlambat (M-04)**: bila tombol BATAL ditekan setelah 600 detik, dashboard orang tua menolak dengan 409 dan pairing tetap ada, sedangkan perangkat anak tidak menyimpan token pairing. Pairing itu menjadi perangkat hantu yang hanya bisa dihapus manual dari dashboard orang tua. Cara menghapusnya: tombol hapus pairing yang sudah ada di panel pairing dashboard orang tua (jalur pelepasan yang berlaku sekarang). Risiko ini dicatat di Catatan Risiko Residual.
- **Pesan di perangkat anak saat pembatalan gagal (AMB-1)**: perangkat anak tidak menampilkan "Pairing dibatalkan" bila dashboard orang tua menolak atau tidak bisa dihubungi. Perangkat anak menampilkan pesan Indonesia bahwa pembatalan belum berhasil dan pairing perlu dihapus dari dashboard orang tua. Hanya teksnya yang berubah. Tampilan Android yang ada dipertahankan.
- **Pesan di dashboard orang tua (AMB-2, keputusan koordinator 2026-12-29)**: 409 (pairing sudah lewat 600 detik atau sudah menerima status) dan 500 (`cancel_not_saved`) menampilkan pesan Indonesia. 401 (kode salah, kosong, atau body rusak) menampilkan pesan umum "Pembatalan belum berhasil. Pairing tidak diubah." tanpa alasan, supaya tidak membocorkan detail kredensial.
- **Alasan kamera**: tidak ada di spec ini. Dipindah ke spec 046 (`reason`, pemilihan alasan di inti, pesan dashboard orang tua). Nomor 046 dicek belum dipakai di repo dan `opg-notes/drafts`.

## Perubahan Perilaku `/status` untuk Semua Perangkat anak (D-04): Disetujui Rezza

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
code/opg-core/src/cancel_pair.rs                   # fungsi murni cancel_transition, status_seen_transition, CancelError (opsi B)
code/opg-core/src/lib.rs                           # mod cancel_pair (ANL-05)
code/android-agent/app/src/main/res/values-en/strings.xml      # ANL-16
code/android-agent/app/src/main/res/values-ms-rMY/strings.xml  # ANL-16
code/desktop-dashboard/src-tauri/src/lib.rs        # setup: remove_device_rules setelah state dimuat (ANL-16)
code/desktop-dashboard/src-tauri/src/pairing.rs   # adaptor: PairedDevice.status_seen, cancel_pair_at, route permintaan pembatalan
code/desktop-dashboard/src-tauri/src/sync.rs      # handle_status: simpan penanda dulu, lalu memori
code/desktop-dashboard/src-tauri/src/persist.rs   # varian save_json_quiet (pub(crate))
code/android-agent/app/src/main/java/org/openparentalguard/agent/
  pairing/PairingClient.kt                        # cancel, doCancel, shouldSendCancel
  MainActivity.kt                                 # ConsentChoice, panggil cancel saat BATAL, pesan gagal (H-1, H-4)
code/android-agent/app/src/test/java/org/openparentalguard/agent/
  pairing/CancelPairingTest.kt                    # tes merah, src/test (F-10)
  code/android-agent/app/src/main/java/org/openparentalguard/agent/report/LastErrorStore.kt  # dipakai doCancel (sudah ada)
code/android-agent/app/src/main/res/values/strings.xml   # teks pesan gagal (Indonesia)
code/desktop-dashboard/src/main.ts                 # panel pairing: pesan Indonesia untuk kegagalan pembatalan (T027a)
code/desktop-dashboard/src/dom-i18n.ts             # bila teks lewat kamus i18n (T027a)
code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt   # pushStatus (T027, T027b)
code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SosSender.kt       # SMS cadangan (T035, tanpa perubahan)
code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SosSenderTest.kt   # tes merah T035
code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/SyncClientTest.kt  # tes merah T027b (berkas baru)
DESIGN.md                                          # root repo; diperbarui di PR yang sama (AGENTS.md)
```

**Structure Decision**: tetap pada batas folder yang ada. Satu modul baru di `opg-core`: `cancel_pair.rs` (fungsi murni). Tidak ada folder baru.

## Catatan Tambahan: Observabilitas (FR-008, FR-010)

- Belum ada fondasi Correlation ID di repo. Dashboard orang tua membuat Correlation ID per permintaan pembatalan, mengembalikannya di header respons, dan memakainya di baris log. Fungsi murni `cancel_log_line(cid, peristiwa, kode)` membentuk baris log tanpa token atau release code.
- Log memakai `eprintln!` sesuai pola yang ada.
- Dasar: instruksi proyek Rezza, Prinsip Teknis butir 2 (structured logging dengan Correlation ID pada alur penting, termasuk pairing). Cakupan hanya permintaan pembatalan (opsi 1, keputusan koordinator 2026-12-29 17:37). Ini bukan konvensi lintas repo. Penerapan ke alur lain, dan konvensi repo secara umum, berada di spec terpisah.
- Uji log lain: `GET` pada alamat pembatalan dijawab 404 oleh routing yang ada, tanpa tanda pengenal dan tanpa baris log (A-01). Kontrak mencatat ini sebagai perilaku, dan T014 mengujinya.

## Catatan Tambahan: Risiko Residual

- **Utang pre-existing di jalur pairing (L-9, di luar 045)**: `handle_pair` mendorong perangkat ke memori dan merotasi kode sebelum simpan. Bila simpan gagal, perangkat tetap ada di memori. Tidak diubah 045. Perlu spec terpisah dan persetujuan Rezza.

- Token dan release code dikirim di body, bukan di path URL. Keputusan agen, disetujui koordinator, 2026-12-30.
- Jaringan putus saat BATAL: pairing tetap ada di dashboard orang tua sampai orang tua menghapusnya manual. Risiko residual yang diterima (lihat Edge Cases di spec).
- Utang yang dicatat: `/release` dan `/rules` masih memakai token dan code di path URL. Itu di luar spec ini dan menjadi utang untuk spec berikutnya (Prinsip V).
- **M-06 (dashboard lama menghapus `status_seen` saat simpan ulang)**: bila dashboard orang tua diturunkan versi, penanda hilang dan pairing yang sudah menerima status bisa dibatalkan selama ada permintaan pembatalan. Ini risiko keamanan (Prinsip V). Risiko residual. 045 tidak menjalankan rollback yang menghapus penanda; rollback hanya boleh dijalankan setelah Rezza menyetujuinya pada saat itu (keputusan koordinator 2026-12-31).

## Catatan Tambahan: Istilah `too_old`

Kode 409 `too_old` juga dipakai untuk pairing yang sudah menerima status. Nama dipertahankan karena kontrak ini aditif dan belum dirilis. Kode respons tetap; penjelasan untuk orang tua ada di panel dashboard orang tua (D-02).

## Catatan Tambahan: Urutan Tahap

Spec ini dimulai dari `origin/main` `6ddc0fe`. Kode dari cabang lama `claude/spec-045-redo` tidak dibawa. Cabang lama dan PR 162 dibiarkan apa adanya. Urutan yang berlaku: spec, clarify, plan, tasks, analyze (subagent, hanya baca), gate dari laporan asli, tes merah, implementasi.

## Complexity Tracking

| Pelanggaran | Alasan dan persetujuan | Alternatif yang ditolak |
|---|---|---|
| Prinsip III: SMS cadangan SOS ikut terkirim saat `/status` menjawab 500, bila ada SOS tertunda | Dampak dijelaskan ke Rezza sebelum persetujuan, pesan cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA (dicatat koordinator 2026-12-31). Pembatas di `SosSender.sendSmsFallback`: hanya SOS tertunda, sekali per SOS (`sms = true`), hanya ke nomor darurat yang diisi, hanya bila izin SMS diberikan. SMS cadangan sudah ada sebelum 045. Tes T035. | Ditolak: SMS untuk setiap kegagalan `/status` (berulang). Ditolak: jawab 200 walau gagal (melanggar FR-003). |
| Prinsip IV: `/rules` dan `/release` menaruh token atau code di path URL (utang lama, sebelum 045) | Bukan pengecualian; tidak ditambah 045. Kutipan koordinator 2026-12-31: "Dua permintaan lama masih menaruh kode rahasia di alamatnya. Saya usulkan ini dibereskan bersama protokol baru model C." Jawaban Rezza (2026-12-29 18:23:58Z): "Ya saya setuju" (cmsg_016kTmogb9rJ9QiMZT9oyoNK263aZLqhAVf1a1Xfs9PQuQ). Perbaikan terikat ke spec 047, tanpa tenggat tanggal. | Ditolak: memperbaikinya dalam 045 (di luar cakupan; keputusan koordinator 2026-12-29). |
| Prinsip IX: `cancel.requested` tetap tercatat saat komit pairing gagal | Keputusan teknis koordinator 2026-12-31 (F-09), bukan jawaban Rezza. Audit mencatat percobaan, bukan state pairing. State pairing tetap utuh (T013d), dan `cancel.ok` tidak pernah tercatat saat komit gagal. Koordinator menilai ini tidak melanggar IX. | Ditolak: audit setelah komit (percobaan gagal tidak tercatat). |
| Prinsip IX: pembersihan aturan per perangkat setelah simpan pairing adalah komit kedua | Catatan nomor 2, keputusan Rezza, pesan cmsg_016kTmogb9rJ9QiMZT9oyoNK7enmwgZkZtt2uWjqLunykA. Aman karena aturan yatim tidak berlaku tanpa token (T013f, T013l). Tidak mencakup perubahan state lain. | Ditolak: satu penyimpanan bersama daftar pairing (mengubah format berkas, non-aditif). Ditolak: aturan tanpa pembersihan (aturan menumpuk). |
| Prinsip X: `/status` menjawab 500 `status_not_saved` saat penanda gagal disimpan (D-04, non-aditif untuk semua perangkat anak) | Disetujui Rezza 2026-12-29 opsi A. Versi protokol `status_protocol: 2` (kartu 2026-12-31). Jalur migrasi perangkat lama ada di Prinsip X (F-02 opsi A). Efek SMS cadangan ada di baris Prinsip III. Perangkat lama tidak dipaksa diperbarui dalam 045. | Ditolak: jawab 200 walau penanda gagal (melanggar FR-003). |
| Prinsip XI: permintaan pembatalan baru pada listener pairing TLS dashboard orang tua (H-03) | Disetujui maintainer Rezza 2026-12-29 ("Pembatalan pairing: Ya boleh"), cakupan hanya permintaan ini. Model transport dan permukaan FFI tidak berubah. | Ditolak: tanpa permintaan baru (perangkat anak tidak bisa membatalkan). Ditolak: rahasia di path URL (Prinsip IV). |

Prinsip I dipenuhi lewat fungsi murni di `opg-core` (tanpa pengecualian). Kode mesin tetap Inggris sesuai Batasan Teknis: "Istilah teknis, nama API, dan pesan sistem tetap dalam bentuk asli." (konstitusi, bagian Batasan Teknis). Pesan untuk orang tua berbahasa Indonesia lewat string per locale. Audit percobaan (Prinsip IX) adalah keputusan teknis koordinator, bukan jawaban Rezza.

## Pembagian PR (ME-04, keputusan koordinator 2026-12-31)

Prinsip VIII mensyaratkan satu tujuan per PR. Pembagian ini berlaku, dan tiap PR harus lulus build dan tesnya sendiri.

- **PR-1: jawaban gagal `/status` dan versi protokol.** Penanda status, `status_not_saved` (500), `status_protocol: 2`, dan pencatatan galat simpan. Tugas: T001, T002, T003, T004, T005, T007, T008, T016b, T012a, T012b, T013i, T027b, T028b, T028c, T028d. Tidak ada endpoint pembatalan di PR ini.
- **PR-2: pembatalan pairing dan pembersihan aturan.** Endpoint `/cancel-pair`, audit, urutan atomik, pembersihan aturan yatim, perangkat anak, dan dashboard orang tua. Tugas sisanya. PR-2 bergantung pada PR-1 (penanda status). Alasan dipisah: PR-1 mengubah perilaku `/status` untuk semua perangkat anak (D-04), sehingga perlu ditinjau dan diuji sendiri.
- Bagian yang tidak bisa dipisah tanpa merusak tes: tes `cancel_and_status_race_keeps_the_status_marker` (T009a) memakai dua sisi sekaligus. Ia masuk PR-2 dan ditulis di deskripsi PR.

Catatan crate (AMB-01): `code/opg-core/src/pairing.rs` tidak diubah. Yang diubah adalah `cancel_pair.rs` (opg-core) dan `pairing.rs` (desktop, adaptor).

Urutan langkah pembatalan dihasilkan `cancel_transition` sebagai daftar langkah murni, dan adaptor hanya mengeksekusi (F-01, D-1 opsi a, keputusan koordinator 2026-12-31).
