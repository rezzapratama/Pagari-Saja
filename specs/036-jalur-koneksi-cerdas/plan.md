# Implementation Plan: Jalur Koneksi Cerdas untuk Pairing dan Sinkron

**Branch**: `claude/spec-036-redo` | **Date**: 2027-01-02 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/036-jalur-koneksi-cerdas/spec.md`

## Summary

Rust (`opg-core/src/path.rs`, dipanggil lewat `opg-core`) memutuskan jalur koneksi untuk pairing dan sinkron: jaringan lokal (LAN) lebih dulu, lalu Tailscale bila LAN gagal, dengan tiga kali coba ulang (jeda 2, 5, 10 detik, batas waktu 3 detik per percobaan). Jalur dievaluasi ulang saat ada peristiwa jaringan dari sistem dan saat sinkron berikutnya dimulai. Android (`SyncClient.kt`) menyediakan keadaan jaringan, menjalankan koneksi LAN, dan menjalankan Tailscale lewat shim `tsnetshim` yang sudah ada. Pairing ulang tidak menghapus jalur jarak jauh tanpa konfirmasi orang tua. Perubahannya aditif terhadap protokol.

Keputusan pembagian peran (koordinator, 2026-12-29): Rust memutuskan, shim menjalankan. Kontrak lengkap ada di `contracts/path-events.md`.

## Catatan asal dokumen (penulisan ulang)

- Dokumen `specs/036-jalur-koneksi-cerdas/` di cabang ini diambil dari commit `392bd08` (cabang `claude/spec-036-jalur-koneksi`). Commit itu pernah dianalisis, tetapi analisa resmi pada `9691dd9` menemukan 3 CRITICAL dan 9 HIGH. Perbaikannya dikerjakan di commit sesudah `9691dd9`, dan analisa ulang dijalankan di thread terpisah.
- Kode Rust dari `23b84d2` TIDAK dibawa. Kode itu masuk sebelum gate implement lulus, sehingga melanggar alur SpecKit (konstitusi, bagian Alur SpecKit*). Tes di commit itu tidak terbukti gagal karena asersi, dan `unwrap_or_default()` menelan galat (Prinsip IX).
- Kode lama hanya dibaca sebagai referensi. Tidak ada baris yang disalin sebelum tes merahnya ada.
- Cabang ini dimulai dari `origin/main` (`118d295`). Folder `code/` identik dengan `origin/main`.
- Refaktor T063 dikirim sebagai PR tersendiri dan digabung dulu, sebelum T060 dan T064 (Prinsip VIII).

## Technical Context

**Language/Version**: Rust 2021 (`opg-core`, `opg-net`), Rust 2024 (`desktop-dashboard/src-tauri`), Kotlin (Android agent)

**Primary Dependencies**: `mdns-sd 0.13` (penemuan), `thiserror 1` (galat), `tiny_http` vendor dengan rustls (dasbor), `rustls 0.23` (TLS), `uniffi` (jembatan Rust ke Kotlin, sudah dipakai `opg-core`), `tsnetshim` (Tailscale di Android, sudah ada)

**Storage**: berkas lokal di profil dasbor (`devices.json`, `remote.json` beside it) dan penyimpanan terenkripsi `opg-core/src/storage`

**Testing**: `cargo test` untuk `opg-core`, `opg-net`, dan `desktop-dashboard/src-tauri`; `./gradlew testDebugUnitTest` untuk logika Kotlin di Android; `cargo clippy -D warnings` dan `cargo fmt --check` sebagai gerbang

**Target Platform**: macOS dan Windows untuk dasbor (Tauri); Android untuk agen anak

**Project Type**: library Rust (`opg-core`, `opg-net`), aplikasi desktop Tauri, dan agen Android

**Performance Goals**: empat percobaan LAN (satu awal, tiga coba ulang) dengan batas 3 detik per percobaan, ditambah jeda 2, 5, dan 10 detik (17 detik). Total maksimum 29 detik sebelum keputusan final (contracts bagian 2a).

**Constraints**: tanpa server Pagari (Prinsip II); E2E tetap (Prinsip IV); aditif terhadap protokol (Prinsip X); tanpa izin lokasi Android untuk membaca Wi-Fi; kegagalan Tailscale tidak menghentikan LAN (FR-012)

**Scale/Scope**: satu dasbor dan beberapa perangkat anak per profil; lingkup spec ini hanya backend dan pemicu di Android, tanpa UI baru

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Prinsip | Status | Catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | Lulus | Keputusan jalur dihitung di Rust (`opg-core/src/path.rs`). Android menyimpan fakta status (keputusan terakhir, waktunya, jumlah percobaan, dan apakah sinkron terputus) dan mengirimkannya sebagai masukan. Android tidak punya logika keputusan. Penyimpanan ini adalah penyimpanan status, bukan keputusan (lihat baris Field tambahan PathInputs di Complexity Tracking). |
| II. Tanpa Server Developer | Pengecualian disetujui | Konstitusi 2.2.0 (origin/main) Prinsip II memuat pengecualian untuk jalur Tailscale. Syarat di teks itu dipenuhi: jalur opsional dan mati secara bawaan; LAN didahulukan dan tetap berjalan tanpanya (FR-012); tidak ada relay atau server Pagari; tidak ada layanan pihak ketiga lain untuk antarperangkat. Asal keputusan: Prinsip II dirujuk ke cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco (2027-01-01 23:42 UTC, "Ya" atas rekomendasi A). Penyimpangan yang disetujui: Tailscale dipakai walau LAN di Wi-Fi yang sama, sehingga syarat "jaringan berbeda" tidak dipenuhi. Pengecualian Prinsip IV dan Wi-Fi ada di konstitusi 2.2.0 (origin/main), disetujui lewat cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18 (2027-01-02 00:18 UTC, "Ya opsi A"). Persetujuan asal 2026-12-31 lewat cmsg_016kTmogb9rJ9QiMZT9oyoNK6pqbMojWvSPZvv4fcUh1Ce dicabut (approves_nothing). |
| III. Local-First | Lulus | Penemuan, kebijakan, dan status jalur tetap lokal. |
| IV. Enkripsi End-to-End | Lulus | Bukti rancangan: isi data lewat Tailscale hanya ciphertext end-to-end (Prinsip IV); kunci privat tidak keluar, hanya kunci publik; auth key sekali pakai dan dihapus setelah pendaftaran (AMB-10); `TS_NO_LOGS_NO_SUPPORT` sebelum node jalan (PR 167); nama node `pagari-` dengan id acak, tanpa model atau nama anak (FR-015). Implementasi nama node ada di T113. Metadata yang diterima layanan Tailscale termasuk perkiraan lokasi dari alamat IP (bukan GPS), sesuai kebijakan privasi Tailscale. Prinsip IV konstitusi 2.2.0 (PR 174, 2027-01-02) mengakui perkiraan lokasi dari alamat IP dan melarang lokasi GPS atau data lokasi anak (FR-017, T096). |
| V. Terbuka dan Dapat Diaudit | Lulus | Setiap pemilihan dan pergantian jalur dicatat (FR-008, SC-003). |
| VI. Test-First untuk Logika Inti | Lulus | Logika pemilihan dan coba ulang diuji dulu di `opg-core/src/path.rs` (unit), dan loopback di `opg-net/tests/`. Logika Kotlin diuji dengan JVM unit test. Uji perangkat Android fisik ditandai terpisah (Phase 10). |
| VII. Tanpa Rahasia di Repositori | Lulus | Kunci Tailscale tidak masuk log, tidak masuk repo, dan tidak ikut keadaan yang dikirim ke Rust. |
| VIII. Kode Rapi dan Modular | Pengecualian disetujui | Logika jalur dipisah dari penemuan (`mdns.rs`) dan dari TCP (`tcp.rs`). Pengecualian: I/O socket LAN tetap di Android (`SyncClient.kt`, `HttpURLConnection`), bukan di `opg-net`. Disetujui Rezza pada 2027-01-02, id cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18 (opsi A). Berlaku untuk spec 036 saja. Alasan dan batas ada di Complexity Tracking. |
| IX. Penanganan Galat Konsisten | Lulus | Kode alasan jalur masuk peta galat yang sudah ada. Tidak ada `catch` diam. |
| X. Kompatibilitas Terjaga | Lulus | QR dan respons pairing lama tetap diterima (FR-009). Field baru bersifat aditif. |
| XI. Arsitektur Beku (migrasi dan rollback) | Lulus (persetujuan ulang, lihat Complexity Tracking) | Perubahan aditif: field opsional dan kode alasan baru. Tidak ada format data yang berubah. Migrasi: tidak ada data lama yang diubah, field baru opsional dan diabaikan versi lama. Rollback: revert commit fitur. |
| XII. Pemisahan Folder Berdasarkan Tanggung Jawab | Lulus | Modul jalur di `opg-core`; pairing tetap di `pairing.rs`; sinkron Android tetap di `SyncClient.kt`. |
| XIII. Kebersihan Repositori | Lulus | Hanya berkas `specs/036-*` dan berkas yang disebut tugas. Perubahan Rezza yang belum di-commit tidak ikut. |

Hasil gerbang XI: **lulus**. Persetujuan penempatan keputusan di `opg-core`, FFI, dan `key_rejected` dicabut karena perangkat dihapus, lalu disetujui ulang. Pencabutan terjadi karena perangkat dihapus (approves_nothing). Pembaruan sudah masuk, lihat Complexity Tracking. Gerbang analisa ulang tetap wajib sebelum implementasi.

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
├── mdns.rs              # penemuan lokal (sudah ada); dasbor memanggil advertise (T100, T101). Identitas dari sidik dicek di Android (T082 sampai T085)
├── tcp.rs               # koneksi (sudah ada); batas waktu 3 detik hanya untuk loopback uji. Socket LAN produksi ada di Android (lihat pembagian peran di contracts)
├── discovery.rs         # isi TXT (sudah ada)
└── lib.rs               # daftar modul (tambah path)

code/opg-net/tests/      # BARU: uji integrasi loopback (Prinsip VI)
├── sync_loopback.rs     # SC-001, FR-001, FR-002 pada loopback
├── sync_fallback.rs     # SC-002: LAN ditolak lalu Tailscale, 10 dari 10 percobaan
└── path_events.rs       # SC-003: satu baris log per pergantian. Ditempatkan di `opg-net` karena `opg-net` sudah bergantung pada `opg-core`; logika tetap di `opg-core/src/path.rs`

code/opg-core/src/
├── pairing_qr.rs        # QR tidak berubah (C3, T045 dihapus); QR lama tetap diterima
├── events/remote.rs     # kode alasan jalur (aditif)
├── path.rs              # BARU: keputusan jalur, coba ulang, offline, R8 dan R9, pembangkit cid (dipindah dari opg-net)
└── lib.rs               # ekspos UniFFI: choose_path, PathInputs, PathDecision (contracts bagian 8)

code/desktop-dashboard/src-tauri/src/
└── pairing.rs           # remote_carried, remote_missing_reason, konfirmasi sebelum hapus (FR-006, FR-007)

code/desktop-dashboard/src/
├── main.ts              # daftar status per perangkat (sudah ada); baris peringatan FR-013
├── status-parts.ts      # BARU (T063 refaktor, T064 perilaku): pembentuk bagian status, dipindah dari main.ts tanpa ubah perilaku
└── status-parts.test.ts # BARU (T064): uji baris peringatan kunci ditolak

code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/
└── SyncClient.kt        # pemanggil keputusan Rust; menyediakan keadaan jaringan; menjalankan LAN dan shim Tailscale; policy sync tetap jalan saat jalur gagal (FR-010, FR-012)

code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/
└── SyncPathTest.kt      # BARU: JVM unit test untuk pemanggilan keputusan dan penanganan shim
    (tes tambahan di folder yang sama: PathParityTest.kt, NetworkDebounceTest.kt, SyncClientDiscoveryTest.kt, TailnetHostnameTest.kt)

code/android-agent/app/src/test/java/org/openparentalguard/agent/pairing/
└── PinMismatchMessageTest.kt  # BARU: pesan sertifikat tidak cocok, tanpa nilai pin (T099)

code/remote/tsnetshim/
├── tsnetshim_logs_test.go     # tes FR-015 dan FR-017 (T078, T079, T096)
├── buildtags_test.go          # tes tag ts_omit_logtail (T080)
└── hostinfo_android_test.go   # tes pembuktian DeviceModel, jalan di emulator (T097)
```

**Catatan US5 (C-01, keputusan koordinator)**: Android hanya menemukan kandidat lewat mDNS. Kandidat dibuktikan dengan sambungan TLS yang dicocokkan ke `cert_pin` tersimpan (`TlsPinning.kt`). Token tidak dikirim sebelum pin cocok. ID dari mDNS tidak dipakai: sertifikat dasbor dibuat sekali dan dipakai terus, sehingga pin sudah membuktikan identitas, sedangkan ID mDNS bisa ditiru siapa pun di jaringan (keputusan koordinator C3, opsi C). Kandidat yang tidak cocok diabaikan. Host baru disimpan hanya setelah lolos, lalu dipakai sebagai `lan_reachable` untuk `choose_path` di Rust. Tidak ada FFI baru. HP tanpa `cert_pin` tidak memakai penemuan otomatis.

**Catatan koreksi (H1)**: sinkron LAN dan Tailscale yang dibangun saat ini dijalankan oleh Android (`SyncClient.kt`), bukan oleh `desktop-dashboard/src-tauri/src/sync.rs`. `sync.rs` hanya menangani langganan filter; spec ini menambah field opsional `path_kind` dan `path_reason` di `StatusRequest` dan penyimpanannya (H2, T102 sampai T103).

**Structure Decision**: keputusan jalur ada di `opg-core/src/path.rs` agar bisa diuji tanpa perangkat. Android memanggil keputusan itu lewat jembatan `opg-core`, lalu menjalankan koneksi. Pairing tetap di `pairing.rs`. **Siklus hidup node (H5, A1)**: `RemoteSupervisor.kt` dipertahankan hanya untuk siklus hidup node: mulai segera saat SOS atau peringatan mendesak, berhenti saat idle atau offline, dan backoff saat start gagal. Pemilihan jalur tetap di Rust. Penghapusan jalur lama di HP hanya lewat `MainActivity.kt` dengan syarat kontrak bagian 6 (C1).

## Complexity Tracking

**Status verifikasi (diperbarui 2027-01-02):** kartu cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2026-12-31 22:49 UTC, dibuat setelah perangkat dihapus) meminta konfirmasi empat keputusan spec 036, 045, dan 047 yang sudah disetujui. Pilihan 'Ya, keempatnya masih berlaku' tercatat di cmsg_016kTmogb9rJ9QiMZT9oyoNKD7Bb8VHLVV5ixXDsACaZhW (2027-01-01 07:28 UTC). Pembaruan ini berlaku untuk penempatan Rust dan FFI, key_rejected, dan Tailscale opsi A. Rencana migrasi FFI tidak termasuk, karena belum pernah disetujui maintainer.

- FR-013 (kunci Tailscale ditolak): tidak ada layar baru. Pesan tetap tampil sebagai baris peringatan di daftar status per perangkat dasbor yang sudah ada (`code/desktop-dashboard/src/main.ts`). Android melaporkan penolakan lewat status sinkron (`SyncClient.kt`, `strings.xml`). Alasan tetap `key_rejected` (kode baru yang aditif, contracts bagian 5). **Disetujui ulang** (persetujuan asal dicabut karena perangkat dihapus): kartu keputusan 2026-12-31 03:15 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKBZsxfyFGK87UxZGtyvUKym, saran 4). Pembaruan: cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2027-01-01 07:28 UTC).

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Modul baru `opg-core/src/path.rs` | Keputusan jalur harus bisa diuji tanpa perangkat dan dipakai dua sisi | Menaruhnya di `SyncClient.kt` membuat logika sulit diuji dan menggandakan kode di Kotlin |
| Peristiwa jaringan dari Android (`NetworkCallback`) dan pelaporan status shim ke Rust | Sistem Rust tidak melihat perubahan Wi-Fi dan status Tailscale di Android. Ini satu-satunya cara memenuhi FR-003 tanpa polling dan FR-012 | Timer polling ditolak karena spec melarangnya (FR-003). Rust tidak bisa membaca status shim tanpa dikirimi |
| Perluasan permukaan FFI: `choose_path`, `PathInputs`, `PathDecision`, `TailnetState`, `PathKind` (contracts bagian 8) | Kotlin perlu memanggil keputusan Rust dan melaporkan `tailnet_state` | Logika jalur tetap di Rust; kanal lain tidak tersedia | **Disetujui ulang, persetujuan asal dicabut karena perangkat dihapus:** persetujuan Rezza 2026-12-29 17:00 UTC (cmsg_016kTmogb9rJ9QiMZT9oyoNKRg9Zjsnrq9HuB5Xpouz7cm, isi "Ya saya setuju. Itu yang dibutuhkan"). Pertanyaan asalnya tidak terlampir di pesan, jadi keterkaitannya dengan FFI diambil dari konteks thread. Cakupannya hanya contracts bagian 8; perluasan di luar itu butuh persetujuan baru. **Dampak:** fungsi dan record baru bersifat aditif; aplikasi yang tidak memanggilnya tidak terpengaruh (Prinsip X). **Migrasi dan rollback:** tidak ada data yang diubah. Rollback berarti menghapus fungsi dan record baru, lalu Android kembali ke logika lama selama masih ada. **Rencana migrasi FFI: keputusan teknis koordinator (2027-01-02, bukan persetujuan Rezza), opsi A, tulisan di plan dipakai.** Dasar: Prinsip XI mewajibkan rencana migrasi di dalam usulan, bukan persetujuan kedua untuk teksnya (konstitusi 2.2.0); perubahan ini aditif, sehingga Prinsip X tidak memicu migrasi data. Batas: berlaku selama perubahan tidak memutus pemanggil lama dan tidak mengubah data tersimpan. Jika ada yang terputus, bagian itu dibawa ke koordinator. |
| Lokasi keputusan jalur (F1): opsi A, logika di `opg-core`. `opg-net` sudah bergantung pada `opg-core`, sehingga keputusan di `opg-net` yang diekspos lewat `opg-core` membentuk siklus crate | Keputusan jalur harus diuji tanpa perangkat dan dipakai lewat FFI | Opsi B (crate FFI baru) menambah batas arsitektur dan pustaka native; opsi C (UniFFI di `opg-net`) memecah permukaan FFI | **Disetujui ulang, persetujuan asal dicabut karena perangkat dihapus:** kutipan "Ya setuju" (cmsg_016kTmogb9rJ9QiMZT9oyoNKEYV9TQbCoKkeCGWh7EV3YS, 2026-12-29 18:04 UTC) atas pertanyaan apakah aturan pemilihan ditaruh di inti Rust (`opg-core`). Pembaruan: cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2027-01-01 07:28 UTC). |
| Koordinasi Tailscale lewat layanan pihak ketiga (Prinsip II dan IV) | HP anak perlu masuk ke tailnet agar jalur remote bisa dipakai saat LAN tidak tersedia | Jalur hanya LAN (tanpa remote, FR-012 gagal); pembatasan ke jaringan berbeda (opsi B) menghentikan sinkron saat Wi-Fi bermasalah dan tidak bisa dipastikan tanpa izin lokasi; layanan sendiri (self-hosted) ditolak untuk fase ini: perlu server yang dijalankan pengguna dan belum diuji. Ditinjau ulang bila Pagari diskalakan | **Dicabut karena perangkat dihapus, lalu disetujui ulang:** jawaban 2026-12-31 03:31 UTC atas kartu cmsg_016kTmogb9rJ9QiMZT9oyoNK6pqbMojWvSPZvv4fcUh1Ce ("Ya, pakai server Tailscale"). **Pembaruan yang terbaca:** cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco (2027-01-01 23:42 UTC, "Ya" atas rekomendasi A). Kartu cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (pilihan index 0, 2027-01-01 07:28 UTC) berisi 'Ya, keempatnya masih berlaku' untuk keputusan spec 036, 045, dan 047 yang sudah disetujui. Pagari boleh bergantung pada layanan koordinasi Tailscale untuk jalur Tailscale. Batas (keputusan Rezza 2027-01-01, id cmsg_016kTmogb9rJ9QiMZT9oyoNK8yu7zm9A7LuEsMwwMz8pco, opsi A): HP memakai Tailscale setiap kali sambungan langsung gagal, termasuk di Wi-Fi yang sama; sambungan langsung dicoba lebih dulu; aktif hanya saat pairing dengan konfigurasi remote dan mati tanpa itu (FR-016, AMB-16; H3); hanya untuk spec 036. Di Wi-Fi yang sama, LAN langsung dicoba lebih dulu; Tailscale dipakai hanya setelah LAN gagal (keputusan opsi A). Catatan terenkripsi end-to-end (Prinsip IV) tidak dikirim ke layanan koordinasi. Metadata node dan kunci sekali pakai lewat layanan itu. |
| Field tambahan `PathInputs`: `sync_interrupted` (R8), `attempts_done`, `tailnet_state` (R1 sampai R9) | Rust tidak punya state antar-sinkron, sehingga R8 dan R9 tidak bisa dihitung | Android menyimpan state (melanggar Prinsip I) | **Disetujui ulang, persetujuan asal dicabut karena perangkat dihapus:** cmsg_016kTmogb9rJ9QiMZT9oyoNKEYV9TQbCoKkeCGWh7EV3YS (2026-12-29 18:04 UTC) sebagai bagian penempatan di `opg-core`. Pembaruan: cmsg_016kTmogb9rJ9QiMZT9oyoNKYQGFvCkPYPLGMhrvsid97M (2027-01-01 07:28 UTC). |
| Penanda `urgent` untuk SOS (FR-018) | SOS harus bisa memilih Tailscale setelah satu percobaan LAN, tanpa menunggu 29 detik | Menunggu siklus penuh (rancangan 29 detik) terlalu lambat untuk SOS; kanal terpisah menambah permukaan | **Disetujui Rezza 2027-01-02 04:31 UTC** (cmsg_016kTmogb9rJ9QiMZT9oyoNKXtB1cdTfmK6SupvX7853yU, pilihan A 'SOS punya jalur cepat'). **Dampak FFI:** satu field bool aditif di `PathInputs`; tidak ada fungsi baru; pemanggil lama tidak terpengaruh (Prinsip X). **Migrasi dan rollback:** tidak ada data diubah; rollback menghapus field. |
| I/O socket LAN tetap di Android (Prinsip VIII) | Penemuan dan koneksi TCP ke dasbor harus memakai jaringan Android (`NsdManager`, `HttpURLConnection` di `SyncClient.kt`), sehingga I/O ini tidak bisa dipindah ke `opg-net` tanpa memperluas FFI besar dan memigrasi kode sinkron Android | Opsi B: pindahkan I/O LAN ke `opg-net` lewat persetujuan XI. Ditolak di spec ini: perluasan FFI dan migrasi sinkron di luar cakupan backend spec 036. Batas: hanya untuk spec 036. Catatan: bahas ulang sebelum iOS, karena iOS perlu jalur yang sama. **Disetujui (Rezza, 2027-01-02, cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18, opsi A).** |

## Rincian teknis (dipindah dari spec, M6)

Bagian ini memuat nama API, berkas, dan bukti kode yang sebelumnya ada di spec. Spec hanya memuat perilaku.

- **Log klien Tailscale (FR-015)**: build AAR memakai tag `ts_omit_logtail` sehingga `HasLogTail` = false. Variabel `TS_NO_LOGS_NO_SUPPORT` di-set sebelum server dijalankan (`code/remote/tsnetshim/tsnetshim.go`, `Start`; PR 167). Tes: T078 sampai T080.
- **Nama node (FR-015)**: dibentuk di `remoteHostname()` di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`. Sekarang `pagari-<model>`, diganti id acak pada T113.
- **Hostinfo (FR-017)**: di tsnet v1.106.6, klien tidak mengisi `Hostinfo.Location` (`tailcfg/tailcfg.go:993-996`, `ipn/ipnlocal/local.go:3303`). `Hostinfo.DeviceModel` di build Android kosong menurut kode (`hostinfo/hostinfo.go:65` dan `194-205`; `hostinfo_linux.go:4` membatasi ke `linux && !android`). Belum terbukti: T097.
- **Penemuan dan pin (FR-004, FR-005)**: koneksi dipasang pin di `TlsPinning.kt` (`Pinning.checkServerTrusted`), dan gagal saat handshake bila sidik tidak cocok. Token ditulis setelah handshake. Pin disimpan di `MainActivity.kt` setelah pairing.
- **Penemuan mDNS**: HP memakai `NsdManager` untuk browse `_opg._tcp`. Dasbor memanggil `mdns::advertise` (`code/opg-net/src/mdns.rs`, T100 sampai T101).
- **Koneksi LAN**: `HttpURLConnection` di `SyncClient.kt`. Batas 3000 ms dari `connect_timeout_ms` (contracts bagian 2).
- **Peristiwa jaringan (FR-003)**: callback sistem `onAvailable`, `onLost`, dan `onCapabilitiesChanged` (bila jenis transport berubah). Debounce 1000 ms di Android (T110). Jam monotonik dari `SystemClock.elapsedRealtime()`.
- **Penyimpanan jalur remote**: `remote.json` dan `remote_host` di dasbor; `remote_authkey` di HP lewat `RemoteKeyStore`; state node di direktori node. Nama teknis ini tetap.
- **Berkas kode yang disentuh**: `code/opg-core/src/path.rs`, `events/remote.rs`, `lib.rs`; `code/desktop-dashboard/src-tauri/src/pairing.rs`, `sync.rs`, `lib.rs`; `code/desktop-dashboard/src/main.ts`, `status-parts.ts`, `remote-dialog.ts`; `code/android-agent/.../sync/SyncClient.kt`, `RemoteSupervisor.kt`, `RemoteNode.kt`; `MainActivity.kt`; `code/remote/tsnetshim/`.

## Phase 0: Research (ringkas)

- **Decision**: Rust memutuskan jalur (`path.rs`), shim Tailscale di Android menjalankan koneksi dan melaporkan `tailnet_state`.
  **Rationale**: Prinsip I. Keputusan tunggal dapat diuji tanpa perangkat, dan shim tetap tipis.
  **Alternatives**: Kotlin memutuskan (ditolak, logika ganda). Rust membuka Tailscale sendiri (ditolak, tidak ada klien Tailscale di Rust).

- **Decision**: urutan LAN lalu Tailscale; coba ulang 3 kali dengan jeda 2, 5, 10 detik; batas waktu 3 detik per percobaan.
  **Rationale**: sesuai spec. Batas waktu mencegah percobaan menggantung. Jarak minimum dihapus (H6).
  **Alternatives**: jarak minimum 10 detik (dihapus, tidak pernah aktif dengan pola pemanggilan yang ada).

- **Decision**: kegagalan shim (`not_ready` atau `down`) menghasilkan `no_tailscale` dan tidak menghentikan LAN.
  **Rationale**: FR-010 dan FR-012. Sinkron versi lama tetap jalan.
  **Alternatives**: menghentikan sinkron saat shim gagal (ditolak, melanggar FR-010).

- **Decision**: identitas dasbor memakai sidik (pin), IP dan ID mDNS hanya petunjuk.
  **Rationale**: IP berubah karena DHCP. `DiscoveredPeer` di `mdns.rs` sudah membawa nama instans.
  **Alternatives**: IP sebagai identitas (ditolak).

- **Decision**: penambahan field pada respons pairing dan kode alasan baru, tanpa versi protokol baru.
  **Rationale**: Prinsip X dan FR-009.
  **Alternatives**: naikkan versi protokol (ditolak, memutus perangkat lama tanpa perlu).

- **Decision**: uji loopback untuk logika (`opg-net/tests/`); uji perangkat Android fisik untuk SC-005 dan SC-002 di Phase 10.
  **Rationale**: loopback tidak membuktikan Wi-Fi nyata (permintaan koordinator).

## Phase 1: Design (ringkas)

- **Data**: lihat `data-model.md` (jalur koneksi, status shim, konfigurasi jalur jarak jauh, identitas dasbor).
- **Kontrak**: `contracts/path-events.md`. Masukan keadaan (Android ke Rust), keluaran keputusan (Rust ke Android), perilaku shim, kode alasan tetap, respons pairing aditif, dan format log.
- **Verifikasi**: langkah jalankan di `quickstart.md`.
