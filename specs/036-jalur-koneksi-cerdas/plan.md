# Implementation Plan: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Branch**: `claude/spec-036-redo` | **Date**: 2027-01-02 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/036-jalur-koneksi-cerdas/spec.md`

## Summary

Rust (`opg-core/src/path.rs`, dipanggil lewat `opg-core`) memutuskan jalur koneksi untuk pairing dan sinkron: jaringan lokal (LAN) lebih dulu, lalu Tailscale bila LAN gagal, dengan tiga kali coba ulang (jeda 2, 5, 10 detik, batas sambung 3 detik per percobaan (batas baca 5 detik)). SOS memakai jalur cepat (FR-018). Jalur dievaluasi ulang saat ada peristiwa jaringan dari sistem dan saat sinkron berikutnya dimulai. Android (`SyncClient.kt`) menyediakan keadaan jaringan, menjalankan koneksi LAN, dan menjalankan node Tailscale lewat shim `tsnetshim` yang sudah ada. Pairing ulang tidak menghapus jalur jarak jauh tanpa konfirmasi orang tua. Perubahannya aditif terhadap protokol.

Keputusan pembagian peran (koordinator, 2026-12-29): Rust memutuskan, shim menjalankan. Kontrak lengkap ada di `contracts/path-events.md`.

## Catatan asal dokumen (penulisan ulang)

- Dokumen `specs/036-jalur-koneksi-cerdas/` di cabang ini diambil dari commit `392bd08` (cabang `claude/spec-036-jalur-koneksi`). Commit itu pernah dianalisis. Analisa resmi `9691dd9` menemukan 3 CRITICAL dan 9 HIGH. Analisa resmi `85bdfca` menemukan 0 CRITICAL, 8 HIGH, 20 MEDIUM, 8 LOW, dan 4 Ambiguity. Revisi kedua menutup temuan 85bdfca. Revisi ketiga (2027-01-02) menutup temuan 7eb8fe9 (3 CRITICAL, 3 HIGH, 13 MEDIUM, 9 LOW, 2 Ambiguity). Stamp tidak dicatat sebelum analisa ulang bersih. Analisa ulang dijalankan koordinator di thread terpisah. Revisi keempat menutup temuan b869c4d (0 CRITICAL, 9 HIGH, 13 MEDIUM, 7 LOW, 1 Ambiguity). Revisi kelima menutup temuan 07cd88a (1 CRITICAL, 6 HIGH, 14 MEDIUM, 8 LOW, 0 Ambiguity).
- Kode Rust dari `23b84d2` TIDAK dibawa. Kode itu masuk sebelum gate implement lulus, sehingga melanggar alur SpecKit (konstitusi, bagian Alur SpecKit*). Tes di commit itu tidak terbukti gagal karena asersi, dan `unwrap_or_default()` menelan galat (Prinsip IX).
- Kode lama hanya dibaca sebagai referensi. Tidak ada baris yang disalin sebelum tes merahnya ada.
- Cabang ini digabung dengan `origin/main` lewat merge, tanpa rebase dan tanpa force push (R6-L8). Folder `code/` hanya berbeda di README tsnetshim.
- Refaktor T063 dikirim sebagai PR tersendiri dan digabung dulu, sebelum T060 dan T064 (Prinsip VIII).

## Technical Context

**Language/Version**: Rust 2021 (`opg-core`, `opg-net`), Rust 2024 (`desktop-dashboard/src-tauri`), Kotlin (Android agent)

**Primary Dependencies**: `mdns-sd 0.13` (penemuan dan pengumuman), `thiserror 1` (galat), `tiny_http` vendor dengan rustls (dasbor), `rustls 0.23` (TLS), `uniffi` (jembatan Rust ke Kotlin, sudah dipakai `opg-core`), `tsnetshim` (Tailscale di Android, sudah ada); daftar antarmuka untuk T089 (`if-addrs` 0.13.4, keputusan teknis koordinator; sudah ada di Cargo.lock lewat `mdns-sd`; lihat Rincian teknis)

**Storage**: berkas lokal di profil dasbor (`paired-devices.json`, `remote.json` di sebelahnya) dan penyimpanan terenkripsi `opg-core/src/storage`. Di HP: `remote_host`, kunci sekali pakai, penanda terdaftar, dan id acak node.

**Testing**: `cargo test` untuk `opg-core`, `opg-net`, dan `desktop-dashboard/src-tauri`; `npm test` untuk dasbor; `./gradlew testDebugUnitTest` untuk logika Kotlin di Android; `go test -tags ts_omit_logtail ./...` untuk shim; `cargo clippy -D warnings` dan `cargo fmt --check` sebagai gerbang

**Target Platform**: macOS dan Windows untuk dasbor (Tauri); Android untuk agen anak

**Project Type**: library Rust (`opg-core`, `opg-net`), aplikasi desktop Tauri, dan agen Android

**Performance Goals**: empat percobaan LAN (satu awal, tiga coba ulang) dengan batas sambungan 3 detik per percobaan, ditambah jeda 2, 5, dan 10 detik. Maksimum 29 detik tanpa waktu baca; 49 detik bila tersambung tetapi tidak ada respons sampai batas baca 5 detik (contracts bagian 2a). Penemuan lokal paling lama 3000 ms, berjalan bersamaan dengan jeda dan tidak menambah waktu siklus (contracts 2b). SOS: sambungan langsung sekali (3 detik), lalu Tailscale bila up (FR-018).

**Constraints**: tanpa server Pagari (Prinsip II); E2E tetap (Prinsip IV); aditif terhadap protokol (Prinsip X); tanpa izin lokasi Android untuk membaca Wi-Fi; kegagalan Tailscale tidak menghentikan LAN (FR-012)

**Scale/Scope**: satu dasbor dan beberapa perangkat anak per profil; lingkup spec ini hanya backend dan pemicu di Android, tanpa UI baru selain empat tampilan di layar yang sudah ada dan satu tombol dasbor ("Pasangkan ulang tanpa Tailscale", disetujui 2027-01-02 10:42:39 UTC, kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Status | Catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | Lulus | Keputusan jalur dihitung di Rust (`opg-core/src/path.rs`). Android menyimpan fakta status (jumlah percobaan, status shim, dan apakah sinkron terputus) dan mengirimkannya sebagai masukan. Android tidak memilih jalur. Aturan kapan node dijalankan dan kapan konfigurasi lama dihapus tetap di Android karena itu siklus hidup dan penerapan respons di sisi klien (lihat catatan K1 di bawah Complexity Tracking). Penyimpanan kunci (FR-020) dan gerbang node dijalankan di Kotlin sebagai pengelolaan status platform (penyimpanan rahasia dan siklus proses). Ini bukan pemilihan jalur dan tidak mengubah keputusan (M8). Aturan catatan pairing (`remote_carried`, catatan terbaru, unpair, syarat dialog) juga di `opg-core` (`pairing.rs`, setelah PR-0 045; R7-1). Adaptor dasbor hanya menyimpan. |
| II. Tanpa Server Developer | Pengecualian disetujui ulang | Konstitusi 2.2.0 (origin/main) Prinsip II memuat pengecualian untuk jalur Tailscale. Syarat di teks itu dipenuhi: jalur opsional dan mati secara bawaan; LAN didahulukan dan tetap berjalan tanpanya (FR-012); tidak ada relay atau server Pagari; tidak ada layanan pihak ketiga lain untuk antarperangkat. Asal keputusan: Prinsip II dirujuk ke cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco (2027-01-01 23:42 UTC, "Ya" atas rekomendasi A). Penyimpangan yang disetujui: Tailscale dipakai walau LAN di Wi-Fi yang sama, sehingga syarat "jaringan berbeda" tidak dipenuhi. Persetujuan asal 2026-12-31 lewat cmsg_016kTmogb9rJ9QiMZT9oyoNK6pqbMojWvSPZvv4fcUh1Ce dicabut (approves_nothing). Disetujui ulang: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A). Id asal cmsg_016kTmogb9rJ9QiMZT9oyoNK6pqbMojWvSPZvv4fcUh1Ce tidak berlaku lagi (dicabut). |
| III. Local-First | Lulus | Penemuan, kebijakan, dan status jalur tetap lokal. |
| IV. Enkripsi End-to-End | Lulus | Bukti rancangan: isi data lewat Tailscale hanya ciphertext end-to-end; kunci privat tidak keluar, hanya kunci publik; auth key sekali pakai dan dihapus setelah pendaftaran (AMB-10); `TS_NO_LOGS_NO_SUPPORT` sebelum node jalan (PR 167); nama node `pagari-` dengan id acak, tanpa model atau nama anak (FR-015). Implementasi nama node ada di T113. Perkiraan lokasi dari alamat IP oleh layanan Tailscale sudah diizinkan konstitusi 2.2.0 (kategori informasi klien, bukan GPS). Tidak ada pengecualian Prinsip IV: perkiraan lokasi IP sudah diizinkan konstitusi 2.2.0. Pengecualian Wi-Fi ada di Prinsip VIII, tercatat di Complexity Tracking, bukan di konstitusi (M9). FR-017 dan T096 membuktikan tidak ada lokasi yang dikirim dari sisi Pagari. |
| V. Terbuka dan Dapat Diaudit | Lulus | Setiap keputusan akhir jalur dicatat (FR-008, SC-003). |
| VI. Test-First untuk Logika Inti | Lulus | Logika pemilihan dan coba ulang diuji dulu di `opg-core/src/path.rs` (unit), dan loopback di `opg-net/tests/`. Logika Kotlin diuji dengan JVM unit test. Uji perangkat Android fisik ditandai terpisah (Phase 12). Tes penjaga dan tes pembuktian ditandai di tasks.md. |
| VII. Tanpa Rahasia di Repositori | Lulus | Kunci Tailscale tidak masuk log, tidak masuk repo, dan tidak ikut keadaan yang dikirim ke Rust. Teks galat mentah dari server tidak dicatat (FR-008, kontrak bagian 7). |
| VIII. Kode Rapi dan Modular | Pengecualian disetujui ulang | Logika jalur dipisah dari penemuan (`mdns.rs`) dan dari TCP (`tcp.rs`). Pengecualian: I/O socket LAN tetap di Android (`SyncClient.kt`, `HttpURLConnection`), bukan di `opg-net`. Berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A; kode Wi-Fi tetap di Android). Asal: cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18 (2027-01-02, opsi A). Berlaku untuk spec 036 saja. Alasan dan batas ada di Complexity Tracking. |
| IX. Penanganan Galat Konsisten | Lulus | Kode alasan jalur masuk peta galat yang sudah ada. Masukan tak dikenal dicatat sebagai `jalur.offline` dengan `unknown` (R0). Tidak ada `catch` diam. |
| X. Kompatibilitas Terjaga | Lulus | QR dan respons pairing lama tetap diterima (FR-009). Field baru bersifat aditif. |
| XI. Arsitektur Beku (migrasi dan rollback) | Lulus (persetujuan ulang lewat kartu 04:57 UTC, lihat Complexity Tracking) | Perubahan aditif: field opsional, kode alasan baru, dan dua field FFI: `urgent` dan `cid` (opsional). Tidak ada format data yang berubah. Migrasi: tidak ada data lama yang diubah, field baru opsional dan diabaikan versi lama. Rollback: revert commit fitur. |
| XII. Pemisahan Folder Berdasarkan Tanggung Jawab | Lulus | Modul jalur di `opg-core`; pairing tetap di `pairing.rs`; sinkron Android tetap di `SyncClient.kt`. Skrip bantuan AAR di `code/scripts/` (R4-C1). |
| XIII. Kebersihan Repositori | Lulus | Hanya berkas `specs/036-*` dan berkas yang disebut tugas. Perubahan Rezza yang belum di-commit tidak ikut. |

Hasil gerbang XI: **lulus**. Persetujuan penempatan keputusan di `opg-core`, FFI, dan `key_rejected` dicabut karena perangkat dihapus, lalu disetujui ulang. Pembaruan sudah masuk, lihat Complexity Tracking. Gerbang analisa ulang tetap wajib sebelum implementasi.

## Project Structure

### Documentation (this feature)

```text
specs/036-jalur-koneksi-cerdas/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/
│   └── path-events.md   # kontrak keputusan, masukan keadaan, dan kode alasan
├── checklists/
│   └── requirements.md
└── tasks.md             # Phase 2 output (speckit-tasks)
```

### Source Code (repository root)

```text
code/opg-net/src/
├── mdns.rs              # penemuan lokal (sudah ada); dasbor memanggil advertise (T100, T101) dengan nama pagari- dan id acak. Identitas dari sidik dicek di Android (T082 sampai T085)
├── tcp.rs               # koneksi (sudah ada); batas sambung 3 detik hanya untuk loopback uji. Socket LAN produksi ada di Android (lihat pembagian peran di contracts)
├── discovery.rs         # isi TXT (sudah ada)
└── lib.rs               # daftar modul (tidak berubah; `path.rs` ada di opg-core)

code/opg-net/tests/      # sudah ada, tambah tiga berkas: uji integrasi loopback (Prinsip VI)
├── sync_loopback.rs     # SC-001, FR-001, FR-002 pada loopback
├── sync_fallback.rs     # SC-002: LAN ditolak lalu Tailscale, 10 dari 10 percobaan
└── path_events.rs       # SC-003: satu baris keputusan akhir per sinkron. Ditempatkan di `opg-net` karena `opg-net` sudah bergantung pada `opg-core`; logika tetap di `opg-core/src/path.rs`

code/opg-core/src/
├── pairing_qr.rs        # QR tidak berubah; QR lama tetap diterima (tes regresi T031)
├── path.rs              # BARU: keputusan jalur, coba ulang, offline, R3a, R8, R9, pembangkit cid, kode alasan, dan pembentuk baris log (L5)
├── pairing.rs           # aturan pairing 036 (remote_carried, remote_removal_confirmed, remote_dialog_required); dipakai setelah PR-0 spec 045 (R7-1, R7-L3)
└── lib.rs               # ekspos UniFFI: choose_path, PathInputs, PathDecision (contracts bagian 8)

code/desktop-dashboard/src-tauri/src/
├── pairing.rs           # adaptor dasbor: field `PairedDevice.remote_carried` dan `remote_missing_reason`, penyimpanan, route (FR-006, FR-007, H3). Aturan ada di opg-core/src/pairing.rs (R7-1)
└── lib.rs               # perintah Tauri `new_pairing_code`: parameter confirm_remote_removal dan syarat dialog (T069, T142, L4)

code/desktop-dashboard/src/
├── main.ts              # daftar status per perangkat (sudah ada); baris peringatan FR-013; dialog pairing ulang dan tombol "Pasangkan ulang tanpa Tailscale" (T181) dipasang di sini
├── remote-dialog.ts     # BARU (T119): dialog pairing ulang dengan teks contracts 5a
├── remote-dialog.test.ts # BARU (T118)
├── remote-pair-button.test.ts # BARU (T180)
├── status-parts.ts      # BARU (T063 refaktor): pembentuk bagian status, dipindah dari main.ts tanpa ubah perilaku
└── status-parts.test.ts # BARU (T064, T093): uji baris peringatan kunci dan tanda jalur tidak dibawa

code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/
├── SyncClient.kt        # pemanggil keputusan Rust; menyediakan keadaan jaringan; menjalankan LAN dan shim Tailscale; policy sync tetap jalan saat jalur gagal (FR-010, FR-012)
├── RemoteSupervisor.kt  # siklus hidup node saja (T136)
└── RemoteNode.kt        # start node, klasifikasi galat (key_rejected, T106), status needs_login (T173)

code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/
├── SyncPathTest.kt      # BARU: JVM unit test untuk pemanggilan keputusan dan penanganan shim
└── (tes tambahan di folder yang sama: SyncLanLoopbackTest.kt (T162, T163), PathParityTest.kt, NetworkDebounceTest.kt, SyncClientDiscoveryTest.kt, TailnetHostnameTest.kt, RemoteStateRulesTest.kt, RemoteNodeStatusTest.kt (T168), RemoteMigrationTest.kt (T174))

code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/
├── PinMismatchMessageTest.kt  # BARU: pesan sertifikat tidak cocok, tanpa nilai pin (T099)
└── RemoteRetentionTest.kt     # BARU: penghapusan jalur lama hanya dengan syarat (T114)

code/remote/tsnetshim/
├── tsnetshim_logs_test.go     # tes FR-015, FR-017, dan klasifikasi key_rejected (T078, T079, T096, T105)
├── buildtags_test.go          # BARU (T080): tes isi skrip code/scripts/build-tsnetshim-aar.sh (tag ts_omit_logtail, M12)
└── hostinfo_android_test.go   # tes pembuktian DeviceModel, jalan di emulator (T097)

code/scripts/
└── build-tsnetshim-aar.sh     # BARU (T167): skrip build AAR dengan tag ts_omit_logtail (R4-C1, Prinsip XII)
```

**Catatan US5 (C-01, keputusan koordinator)**: Android hanya menemukan kandidat lewat mDNS. Kandidat dibuktikan dengan sambungan TLS yang dicocokkan ke pin sertifikat tersimpan (`TlsPinning.kt`, `cert_pin`). Token tidak dikirim sebelum pin cocok. ID dari mDNS tidak dipakai: sertifikat dasbor dibuat sekali dan dipakai terus, sehingga pin sudah membuktikan identitas, sedangkan ID mDNS bisa ditiru siapa pun di jaringan (keputusan koordinator C3, opsi C). Kandidat yang tidak cocok diabaikan. Host baru disimpan hanya setelah lolos, lalu dipakai sebagai `lan_reachable` untuk `choose_path` di Rust. Tidak ada FFI baru. HP tanpa `cert_pin` tidak memakai penemuan otomatis.

**Catatan koreksi (H1)**: sinkron LAN dan Tailscale yang dibangun saat ini dijalankan oleh Android (`SyncClient.kt`), bukan oleh `desktop-dashboard/src-tauri/src/sync.rs`. `sync.rs` memuat `StatusRequest` dan langganan filter; spec ini menambah field opsional `path_kind` dan `path_reason` di `StatusRequest` dan penyimpanannya (H2, T102 sampai T103).

**Structure Decision**: keputusan jalur ada di `opg-core/src/path.rs` agar bisa diuji tanpa perangkat. Android memanggil keputusan itu lewat jembatan `opg-core`, lalu menjalankan koneksi. Pairing: aturan di `opg-core/src/pairing.rs` (setelah PR-0 045 masuk main), adaptor di `pairing.rs` dasbor (R7-1).

**Siklus hidup node (H5, A1, C2, U1, I2, AMB-21)**: `RemoteSupervisor.kt` hanya mengelola siklus hidup node. Node dijalankan (a) saat pendaftaran pairing dengan konfigurasi remote, di latar belakang dengan batas 30 detik, atau (b) setelah percobaan LAN pertama gagal, termasuk untuk SOS. Sinkron yang LAN-nya berhasil pada percobaan pertama tidak menyalakan node. Start berjalan di luar thread sinkron, dan membaca status tidak menunggu start. Node pendaftaran berhenti setelah pendaftaran selesai, atau ditutup bila melewati 30 detik (M1). Node sinkron mengikuti aturan RemoteSupervisor yang sudah ada: berhenti setelah 5 menit tanpa kebutuhan, diperiksa di setiap sinkron (AMB-21, koreksi koordinator 2027-01-02). Pemilihan jalur tetap di Rust. Penghapusan konfigurasi lama di HP hanya lewat `MainActivity.kt` dengan syarat kontrak bagian 6 (C1).

## Complexity Tracking

**Status verifikasi (diperbarui 2027-01-02, 04:57 UTC):** Rezza memilih A di kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt setelah perangkat dikeluarkan (pilihan dilaporkan koordinator dari kartu itu). Kartu itu menjadi satu-satunya id berlaku untuk pengecualian dan FFI di bawah; mencakup penempatan Rust dan FFI, `key_rejected`, Tailscale opsi A, dan nomor pelacakan (`cid`). Id lain yang disebut dokumen ini adalah asal atau pembaruan yang sudah dicabut, dan tidak berlaku. Rencana migrasi FFI tidak termasuk, karena belum pernah disetujui maintainer. Tombol "Pasangkan ulang tanpa Tailscale" disetujui lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW (2027-01-02 10:42:39 UTC, pilihan A).

- FR-013 (kunci Tailscale ditolak): tidak ada layar baru. Pesan tetap tampil sebagai baris peringatan di daftar status per perangkat dasbor yang sudah ada (`code/desktop-dashboard/src/main.ts`). Android melaporkan penolakan lewat status sinkron (`SyncClient.kt`); pesan ditampilkan dasbor, tidak di HP (R4-H2). Alasan tetap `key_rejected` (kode baru yang aditif, contracts bagian 5). **Disetujui ulang** (persetujuan asal dicabut karena perangkat dihapus): kartu keputusan 2026-12-31 03:15 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKBZsxfyFGK87UxZGtyvUKym, saran 4). Pembaruan: cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2027-01-01 07:28 UTC). Berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC); id asal tidak berlaku.

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Modul baru `opg-core/src/path.rs`. Disetujui ulang: persetujuan Rezza 2026-12-29 17:00 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKRg9Zjsnrq9HuB5Xpouz7cm, "Ya saya setuju. Itu yang dibutuhkan") dan pembaruan cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2027-01-01 07:28 UTC); berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC) | Keputusan jalur harus bisa diuji tanpa perangkat dan dipakai dua sisi | Menaruhnya di `SyncClient.kt` membuat logika sulit diuji dan menggandakan kode di Kotlin |
| Peristiwa jaringan dari Android dan pelaporan status shim ke Rust. Keputusan agen | Sistem Rust tidak melihat perubahan Wi-Fi dan status Tailscale di Android. Ini satu-satunya cara memenuhi FR-003 tanpa polling dan FR-012 | Timer polling ditolak karena spec melarangnya (FR-003). Rust tidak bisa membaca status shim tanpa dikirimi |
| Perluasan FFI: `choose_path`, `PathInputs`, `PathDecision`, `TailnetState`, `PathKind` (contracts bagian 8). Disetujui ulang: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A). Id asal 2026-12-29 (cmsg_016kTmogb9rJ9QiMZT9oyoNKRg9Zjsnrq9HuB5Xpouz7cm dan cmsg_016kTmogb9rJ9QiMZT9oyoNKEYV9TQbCoKkeCGWh7EV3YS) tidak berlaku, karena dicabut. Cakupannya hanya contracts bagian 8; perluasan di luar itu butuh persetujuan baru. Dampak: fungsi dan record baru bersifat aditif; aplikasi yang tidak memanggilnya tidak terpengaruh (Prinsip X). Migrasi dan rollback: tidak ada data yang diubah. Rollback berarti menghapus fungsi dan record baru, lalu Android kembali ke logika lama selama masih ada. Rencana migrasi FFI: keputusan teknis koordinator (2027-01-02, bukan persetujuan Rezza), opsi A. Batas: berlaku selama perubahan tidak memutus pemanggil lama dan tidak mengubah data tersimpan. Jika ada yang terputus, bagian itu dibawa ke koordinator. | Kotlin perlu memanggil keputusan Rust dan melaporkan `tailnet_state` | Logika jalur tetap di Rust; kanal lain tidak tersedia |
| Lokasi keputusan jalur: opsi A, logika di `opg-core`. `opg-net` sudah bergantung pada `opg-core`, sehingga keputusan di `opg-net` yang diekspos lewat `opg-core` membentuk siklus crate. Asal: kutipan "Ya setuju" (cmsg_016kTmogb9rJ9QiMZT9oyoNKEYV9TQbCoKkeCGWh7EV3YS, 2026-12-29 18:04 UTC), dicabut karena perangkat dihapus. Berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A) | Keputusan jalur harus diuji tanpa perangkat dan dipakai lewat FFI | Opsi B (crate FFI baru) menambah batas arsitektur dan pustaka native; opsi C (UniFFI di `opg-net`) memecah permukaan FFI |
| Koordinasi Tailscale lewat layanan pihak ketiga (Prinsip II). Berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A). Asal: jawaban 2026-12-31 03:31 UTC atas kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6pqbMojWvSPZvv4fcUh1Ce ("Ya, pakai server Tailscale"), dicabut, lalu pembaruan cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco (2027-01-01 23:42 UTC, "Ya" atas rekomendasi A) | HP anak perlu masuk ke tailnet agar jalur remote bisa dipakai saat LAN tidak tersedia | Jalur hanya LAN (tanpa remote, FR-012 gagal); pembatasan ke jaringan berbeda (opsi B) menghentikan sinkron saat Wi-Fi bermasalah dan tidak bisa dipastikan tanpa izin lokasi; layanan sendiri (self-hosted) ditolak untuk fase ini: perlu server yang dijalankan pengguna dan belum diuji. Batas (opsi A): HP memakai Tailscale setiap kali sambungan langsung gagal, termasuk di Wi-Fi yang sama; sambungan langsung dicoba lebih dulu; diaktifkan oleh pairing dengan konfigurasi remote dan mati tanpa itu (FR-016, AMB-16); hanya untuk spec 036. Catatan terenkripsi end-to-end tidak dikirim ke layanan koordinasi. Metadata node dan kunci sekali pakai lewat layanan itu. |
| Field tambahan `PathInputs`: `sync_interrupted` (R8), `attempts_done`, `lan_reachable`, `tailnet_state` (R1 sampai R9), `urgent` (R3a). Disetujui ulang untuk empat field masukan di atas: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A); id asal 2026-12-29 tidak berlaku lagi. `urgent` disetujui Rezza lewat cmsg_016kTmogb9rJ9QiMZT9oyoNKXtB1cdTfmK6SupvX7853yU (2027-01-02 04:31 UTC, pilihan A; asal; berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt). `cid` (opsional, nomor pelacakan, bukan data anak) disetujui lewat kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A); menyatukan cid satu sinkron (H1). | Rust tidak punya state antar-sinkron, sehingga R8 dan R9 tidak bisa dihitung. SOS harus bisa memilih Tailscale setelah satu percobaan LAN, tanpa menunggu siklus penuh 29 detik | Android menyimpan state dan memutuskan (melanggar Prinsip I). Menunggu siklus penuh untuk SOS terlalu lambat; kanal terpisah menambah permukaan. Dampak FFI `urgent`: satu field bool aditif di `PathInputs`; tidak ada fungsi baru; pemanggil lama tidak terpengaruh (Prinsip X). Migrasi dan rollback: tidak ada data diubah; rollback menghapus field. |
| I/O socket LAN tetap di Android (Prinsip VIII). Berlaku: cmsg_016kTmogb9rJ9QiMZT9oyoNK6jBuF7w2nRneP2Spz4Xzbt (2027-01-02 04:57 UTC, pilihan A). Asal: cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18 (2027-01-02, opsi A) | Penemuan dan koneksi TCP ke dasbor harus memakai jaringan Android (`NsdManager`, `HttpURLConnection` di `SyncClient.kt`), sehingga I/O ini tidak bisa dipindah ke `opg-net` tanpa memperluas FFI besar dan memigrasi kode sinkron Android | Opsi B: pindahkan I/O LAN ke `opg-net` lewat persetujuan XI. Ditolak di spec ini: perluasan FFI dan migrasi sinkron di luar cakupan backend spec 036. Batas: hanya untuk spec 036. Catatan: bahas ulang sebelum iOS, karena iOS perlu jalur yang sama. |
Catatan K1 (Prinsip I, keputusan koordinator): siklus hidup node dan penghapusan konfigurasi di HP tetap di Android, sedangkan keputusan jalur tetap di Rust. Ini bukan pelanggaran Prinsip I dan tidak dimasukkan ke tabel.

## Rincian teknis (dipindah dari spec, M6)

Bagian ini memuat nama API, berkas, dan bukti kode yang sebelumnya ada di spec. Spec hanya memuat perilaku.

- **Log klien Tailscale (FR-015)**: build AAR memakai tag `ts_omit_logtail` sehingga `HasLogTail` = false. Variabel `TS_NO_LOGS_NO_SUPPORT` di-set sebelum server dijalankan (`code/remote/tsnetshim/tsnetshim.go`, `Start`; PR 167). Tes: T078 sampai T080.
- **Nama node (FR-015)**: dibentuk di `remoteHostname(id)` (`internal`) di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`. Sekarang `pagari-<model>`, diganti `pagari-` ditambah id acak yang disimpan di HP pada T113.
- **Hostinfo (FR-017)**: di tsnet v1.106.6, klien tidak mengisi `Hostinfo.Location` (`tailcfg/tailcfg.go:993-996`, `ipn/ipnlocal/local.go:3303`). `Hostinfo.DeviceModel` di build Android kosong menurut kode (`hostinfo/hostinfo.go:65` dan `194-205`; `hostinfo_linux.go:4` membatasi ke `linux && !android`). Belum terbukti: T097.
- **Penemuan dan pin (FR-004, FR-005)**: koneksi dipasang pin di `TlsPinning.kt` (`Pinning.checkServerTrusted`), dan gagal saat handshake bila sidik tidak cocok. Token ditulis setelah handshake. Pin disimpan di `MainActivity.kt` setelah pairing.
- **Penemuan mDNS**: HP memakai `NsdManager` untuk browse `_opg._tcp`, dibatasi 3000 ms dan sekali per siklus (contracts 2b). Dasbor memanggil `mdns::advertise` dengan nama `pagari-` ditambah id acak (`code/opg-net/src/mdns.rs`, T100 sampai T101). `DiscoveredPeer` hanya membawa alamat dan port.
- **Koneksi LAN**: `HttpURLConnection` di `SyncClient.kt`. Batas 3000 ms dari `connect_timeout_ms` (contracts bagian 2).
- **Peristiwa jaringan (FR-003)**: callback sistem `onAvailable`, `onLost`, dan `onCapabilitiesChanged` (bila jenis transport berubah). Debounce 1000 ms di Android (T110). Jam monotonik dari `SystemClock.elapsedRealtime()`.
- **Penyimpanan jalur remote**: `remote.json` dan `remote_host` di dasbor (tidak dihapus oleh pairing ulang). Di HP: `remote_host`, kunci sekali pakai dan `remote_authkey` lewat `RemoteKeyStore`, penanda terdaftar, status `key_rejected`, dan id acak node. Nama teknis ini tetap.
- **Pendaftaran saat pairing (A2)**: dijalankan di latar belakang dengan batas 30 detik. Hasil dicatat `pairing.tailnet_daftar` (T125, T126).
- **Dialog pairing ulang (H2, U2)**: dibuat di `code/desktop-dashboard/src/remote-dialog.ts` (T119). Syaratnya dihitung di `opg-core/src/pairing.rs` (T142, R7-1), dan perintah "Kode baru" ada di `lib.rs` (`new_pairing_code`, T069). Tombol pemicu dialog ialah "Pasangkan ulang tanpa Tailscale" (H2, disetujui kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK4tZ9Jny7Fuk7NGzJnNd6DW, pilihan A). Tombol diletakkan dekat `#new-code-btn` di `main.ts` dengan teks EN/MS di `dom-i18n.ts` (T180, T181). Flag konfirmasi melekat pada kode baru dan habis bersama kode itu (T069). Catatan HP `remote_carried` ada di `PairedDevice` (T155, T156, H3).
- **Batas shim (M1)**: `tsnetshim.go` `Start` memakai batas tetap 90 detik (baris 101). Ganti dengan parameter dari Android; kunci start dan status ada di Kotlin (`@Synchronized`, T136, T168), bukan di Go (T160).
- **Id SOS (H5)**: `SosSender.kt` sudah membuat `UUID` dan mengirimnya sebagai `id`, dan dasbor menolak id ganda. Tidak ada field baru; T157 menjadi tes penjaga.
- **Log per keputusan (H1)**: Rust membentuk `log_line`; Android menulisnya (T150, T151, T154).
- **Refaktor SyncClient (H7)**: dikirim sebagai PR tersendiri sebelum tes Android (T166), tanpa perubahan perilaku. `RemotePath.kt` dihapus (T015, M3).
- **Pembangkit cid pairing (M2)**: 16 karakter hex dari pembangkit acak aman Android per permintaan pairing; tidak lewat FFI.
- **Keputusan desain: daftar antarmuka (M9, FR-011, R4-L1)**: `if-addrs` 0.13.4 dipakai untuk T089. Keputusan teknis koordinator, bukan persetujuan Rezza dan bukan pelanggaran aturan. Versi itu sudah ada di Cargo.lock dasbor dan `opg-net` lewat `mdns-sd`, jadi hanya menjadi dependensi langsung; batas crate dan FFI tidak berubah. Ditolak: `std` tidak menyediakan daftar antarmuka, dan shell `ifconfig` tidak portabel antara macOS dan Windows.
- **Berkas kode yang disentuh**: `code/opg-core/src/path.rs`, `lib.rs`, `pairing.rs` (fungsi murni, setelah PR-0 045); `code/desktop-dashboard/src-tauri/src/pairing.rs`, `sync.rs`, `lib.rs`; `code/desktop-dashboard/src/main.ts`, `status-parts.ts`, `remote-dialog.ts`, `remote-pair-button.test.ts`, `code/desktop-dashboard/index.html`, `preview.html`, `src/dev/mock-invoke.ts`; `code/android-agent/.../sync/SyncClient.kt`, `RemoteSupervisor.kt`, `RemoteNode.kt`; `MainActivity.kt`; `code/remote/tsnetshim/`; `code/scripts/build-tsnetshim-aar.sh`; `code/desktop-dashboard/src/dom-i18n.ts` (teks EN/MS); `code/desktop-dashboard/src-tauri/src/access.rs` (peran perintah baru); `code/android-agent/app/src/main/AndroidManifest.xml` (izin multicast); `code/android-agent/app/src/androidTest/` (RemoteNodeTest.kt, RemotePairingLiveTest.kt).

## Phase 0: Research (ringkas)

- **Decision**: Rust memutuskan jalur (`path.rs`), shim Tailscale di Android menjalankan koneksi dan melaporkan `tailnet_state`.
  **Rationale**: Prinsip I. Keputusan tunggal dapat diuji tanpa perangkat, dan shim tetap tipis.
  **Alternatives**: Kotlin memutuskan (ditolak, logika ganda). Rust membuka Tailscale sendiri (ditolak, tidak ada klien Tailscale di Rust).

- **Decision**: urutan LAN lalu Tailscale; coba ulang 3 kali dengan jeda 2, 5, 10 detik; batas sambung 3 detik per percobaan. SOS memakai jalur cepat (FR-018).
  **Rationale**: sesuai spec. Batas waktu mencegah percobaan menggantung. Jarak minimum dihapus (H6).
  **Alternatives**: jarak minimum 10 detik (dihapus, tidak pernah aktif dengan pola pemanggilan yang ada).

- **Decision**: kegagalan shim (`not_ready` atau `down`) menghasilkan `no_tailscale` dan tidak menghentikan LAN.
  **Rationale**: FR-010 dan FR-012. Sinkron versi lama tetap jalan.
  **Alternatives**: menghentikan sinkron saat shim gagal (ditolak, melanggar FR-010).

- **Decision**: identitas dasbor memakai sidik (pin), IP dan ID mDNS hanya petunjuk.
  **Rationale**: IP berubah karena DHCP. `DiscoveredPeer` hanya membawa alamat dan port, sehingga identitas tidak bisa diambil dari sana.
  **Alternatives**: IP sebagai identitas (ditolak).

- **Decision**: penambahan field pada respons pairing dan kode alasan baru, tanpa versi protokol baru.
  **Rationale**: Prinsip X dan FR-009.
  **Alternatives**: naikkan versi protokol (ditolak, memutus perangkat lama tanpa perlu).

- **Decision**: uji loopback untuk logika (`opg-net/tests/`); uji perangkat Android fisik untuk SC-005 dan SC-002 di Phase 12.
  **Rationale**: loopback tidak membuktikan Wi-Fi nyata (permintaan koordinator).

## Phase 1: Design (ringkas)

- **Data**: lihat `data-model.md` (jalur koneksi, status shim, konfigurasi jalur jarak jauh, identitas dasbor).
- **Kontrak**: `contracts/path-events.md`. Masukan keadaan (Android ke Rust), keluaran keputusan (Rust ke Android), perilaku shim dan node, kode alasan tetap, respons pairing aditif, dan format log.
- **Verifikasi**: langkah jalankan di `quickstart.md`.
