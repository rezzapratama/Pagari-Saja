<!--
Sync Impact Report
Version change: 2.1.0 → 2.2.0
Alasan MINOR (2.1.0 → 2.2.0): menambah satu kategori rincian yang boleh lewat jalur Tailscale (perkiraan lokasi dari alamat IP) pada Prinsip IV, tanpa menghapus prinsip atau mendefinisikannya ulang. Disetujui Rezza, 2027-01-02 UTC di thread (cmsg_016kTmogb9rJ9QiMZT9oyoNK3iUJUBoRLEB7uehUVcmA18, "Ya opsi A").
Alasan MINOR (2.0.0 → 2.1.0): menambah aturan baru pada Alur SpecKit* (Pengecualian disetujui). Tidak ada prinsip yang dihapus atau didefinisikan ulang. Versi tetap MINOR, bukan PATCH, karena aturan ini mengubah hasil gerbang analyze (klasifikasi pelanggaran yang disetujui), bukan sekadar perbaikan kata. Aturan ini mengubah klasifikasi hasil analyze untuk pelanggaran yang disetujui (dilaporkan sebagai "Pengecualian disetujui", bukan CRITICAL). Prinsip NON-NEGOTIABLE dikecualikan dari aturan ini, dan gate CRITICAL tetap berlaku untuk pelanggaran lain.
Perubahan 2.2.0 saja: Prinsip IV (perkiraan lokasi dari alamat IP). Daftar prinsip dan bagian di bawah bersifat kumulatif sejak 1.7.0.
Modified principles:
- II. Tanpa Server Developer: pengecualian terbatas untuk jalur antarperangkat via Tailscale (opsional, mati secara bawaan, LAN didahulukan dan tetap berjalan tanpanya)
- IV. Enkripsi End-to-End: rincian metadata Tailscale yang boleh lewat (termasuk perkiraan lokasi dari alamat IP; lokasi GPS dan data lokasi anak tidak boleh dikirim), isi data hanya boleh lewat sebagai ciphertext (tidak pernah terbuka), kunci privat tidak pernah keluar, dan kewajiban mematikan log klien
Added principles: tidak ada
Added sections: tidak ada
Removed sections: tidak ada
Modified sections:
- Alur SpecKit* (Pengecualian): aturan "Pengecualian disetujui" untuk pelanggaran prinsip yang sudah disetujui maintainer dan dicatat di Complexity Tracking (disetujui Rezza, 2026-12-31 UTC di thread, cmsg_016kTmogb9rJ9QiMZT9oyoNK9AxnFV3MMYEbxzZgNRjQe5)
- Batasan Teknis: butir baru tentang paket Tailscale dan pembuat auth key
- Governance: butir baru bahwa perubahan sumber rincian metadata Tailscale wajib lewat amendemen
Catatan kepatuhan (tidak mengubah bunyi Prinsip IV): saat amendemen ini ditulis, tsnetshim, yang juga dipakai node Android lewat AAR, belum mengatur TS_NO_LOGS_NO_SUPPORT; perbaikannya dikerjakan di PR #167. Tugas ini dikerjakan di spec 036. Aturan Prinsip IV tetap berlaku penuh tanpa pengecualian.
Diperiksa tanpa perubahan: Prinsip III (Local-First), Prinsip XI (Arsitektur Beku). Keduanya tetap berlaku untuk setiap spec yang memakai jalur Tailscale.
Riwayat versi sebelumnya (1.7.0, 2026-12-29, sudah di main, tidak diubah di sini): Alur SpecKit* "Berkas lokal agen dan alat" dan "Urutan tahap" serta baris Governance.
Templates requiring updates (dari amendemen 2.0.0):
- ⚠ .specify/templates/plan-template.md dan docs/decisions.md: catat amendemen 2.0.0 dan alasannya (PR terpisah)
Templates requiring updates (sisa dari 1.7.0, belum dikerjakan):
- .gitignore: hapus baris AGENTS.md dan CLAUDE.md (PR kedua)
- CONTRIBUTING.md baris 23: ubah kalimat tentang kedua berkas (PR kedua)
- .governance/docs-map.json: periksa kunci "agents" (PR kedua bila perlu)
- ⚠ .github/pull_request_template.md: tambah kolom spec dan status gate (PR terpisah)
- ⚠ .specify/templates/plan-template.md: daftarkan Prinsip I–XIII di Constitution Check (PR terpisah)
- ⚠ .governance/docs-map.json: kunci "agents" menunjuk ke bagian baru ini (PR terpisah)
Templates requiring updates (dari amendemen 2.1.0, belum dikerjakan di PR ini):
- ⚠ AGENTS.md: aturan analyze masih "0 CRITICAL dan 0 ambigu"; selaraskan dengan "Pengecualian disetujui" (dilaporkan ke koordinator, tidak diubah di sini karena PR 168 juga mengubah AGENTS.md)
- ⚠ stage_guard.py dan skill analyze: pastikan label "Pengecualian disetujui" tidak dihitung CRITICAL dan tetap tercatat di laporan (PR terpisah)
Follow-up TODOs:
- Pasang pemeriksaan serupa di CI agar gate tidak hanya bergantung pada kepatuhan agen
-->

# Pagari Saja (Open Parental Guard) Constitution

## Core Principles

### I. Inti Bersama, Shim Tipis

Logika non-OS ditulis sekali di Rust pada `opg-core` dan `opg-net`. Platform memakainya lewat UniFFI atau sebagai crate langsung. Shim native hanya boleh berisi API sistem per-OS, seperti AccessibilityService, UsageStats, dan Family Controls.

- Jangan menyalin logika kebijakan, kripto, atau protokol ke Kotlin, Swift, atau TypeScript.
- Fitur lintas platform dimulai dari inti bersama.
- Shim harus kecil, terdokumentasi, dan tanpa keputusan bisnis sendiri.

Rationale: satu implementasi mengurangi selisih perilaku antarplatform dan memudahkan audit keamanan.

### II. Tanpa Server Developer

Antarperangkat terhubung langsung. Urutannya LAN lewat mDNS lebih dulu, lalu P2P terenkripsi. Tidak ada server milik pengembang dan tidak ada layanan berbayar yang wajib. Untuk jalur antarperangkat, satu-satunya layanan pihak ketiga yang diizinkan adalah jalur Tailscale pada butir pengecualian di bawah.

- Fitur harus tetap berguna tanpa infrastruktur milik pengembang.
- Jangan menambah backend, akun pusat, atau telemetri pusat.
- Setiap layanan opsional harus jelas, mati secara bawaan, dan tidak mengunci fitur inti.
- Pengecualian: layanan koordinasi dan relay Tailscale boleh dipakai sebagai jalur saat dua perangkat berada di jaringan berbeda, untuk semua fitur yang memakai jalur itu. Jalur ini opsional dan mati secara bawaan. LAN didahulukan dan tetap berjalan tanpanya. Untuk jalur antarperangkat, layanan pihak ketiga lain tetap tidak diizinkan tanpa amandemen baru.

Rationale: biaya nol dan kemandirian pengguna adalah tujuan proyek. Pengecualian Tailscale ada karena perangkat anak yang berada di luar jaringan rumah tidak dapat dijangkau lewat LAN; pengecualian ini tidak mengubah tujuan tersebut karena jalurnya opsional dan tidak mengunci fitur inti.

### III. Local-First

Semua data pengguna, termasuk lokasi, riwayat, laporan, dan obrolan, tersimpan di perangkat pengguna. Tidak ada backup cloud otomatis.

- Data keluar dari perangkat hanya untuk sinkronisasi ke perangkat yang sudah dipasangkan.
- Fitur yang membaca data harus punya kapabilitas eksplisit dan bawaan mati.
- Interaksi dengan sistem anak harus transparan dan tercatat.

Rationale: data keluarga paling sensitif dan paling aman bila tetap di tangan pemiliknya.

### IV. Enkripsi End-to-End

Kunci dibuat saat pairing dan tidak pernah keluar dari perangkat. Transport antarperangkat memakai enkripsi end-to-end.

- Jangan menambah jalur yang mengirim data ke pihak ketiga, kecuali jalur Tailscale yang diizinkan di Prinsip II.
- Jalur Tailscale boleh membawa metadata teknis yang dibutuhkan klien Tailscale untuk bekerja, dalam tiga kategori:
  - Identitas perangkat dan akun: nama perangkat, nama host, alamat IP, kunci publik, identitas login Tailscale, dan tag perangkat. Lokasi yang boleh lewat hanya perkiraan lokasi yang dapat disimpulkan Tailscale dari alamat IP; Pagari tidak boleh mengirim lokasi GPS atau data lokasi anak ke Tailscale dalam bentuk apa pun.
  - Informasi klien: jenis dan versi sistem operasi, versi Tailscale yang terpasang, pengaturan bahasa, user agent, dan model atau arsitektur perangkat.
  - Catatan koneksi: waktu akses, perangkat mana yang terhubung ke perangkat mana, percobaan koneksi, dan statistik jumlah data antarperangkat.
- Auth key terbitan Tailscale hanya dipakai saat pendaftaran perangkat dan tidak boleh dicatat atau disimpan di repositori.
- Nama perangkat dan nama host tidak boleh memuat nama anak, nama keluarga, atau data pribadi lain.
- Isi data (termasuk data lokasi anak, riwayat, laporan, dan obrolan) yang lewat jalur Tailscale hanya boleh berupa ciphertext end-to-end untuk perangkat yang sudah dipasangkan, tidak pernah dalam bentuk terbuka.
- Kunci privat, termasuk kunci privat WireGuard Tailscale, tidak boleh keluar dari perangkat dalam bentuk apa pun.
- Log klien Tailscale wajib dimatikan di setiap perangkat Pagari dengan `TS_NO_LOGS_NO_SUPPORT` sebelum node Tailscale dijalankan. Tanpa itu klien mengunggah log ke `log.tailscale.com`, yang bertentangan dengan Prinsip II.
- Perubahan protokol harus mempertahankan kerahasiaan dan keaslian pesan.
- Rahasia tidak boleh masuk log, uji, atau dokumen publik.

Rationale: privasi keluarga tidak boleh bergantung pada kepercayaan kepada penyedia layanan.

### V. Terbuka dan Dapat Diaudit

Kode sumber terbuka di bawah MPL-2.0. Keamanan bertumpu pada desain yang benar, proteksi konfigurasi, proses, dan transparansi data, bukan pada kerahasiaan kode.

- Keputusan arsitektur dicatat di `docs/` atau `specs/`.
- Klaim keamanan harus dapat diuji atau ditunjuk buktinya.
- Celah keamanan dilaporkan lewat `SECURITY.md`, bukan issue publik.

Rationale: proyek kontrol orang tua harus dapat diperiksa siapa pun yang mempercayakan perangkat keluarganya.

### VI. Test-First untuk Logika Inti

Logika inti di `opg-core`, `opg-net`, jembatan Android, dan perintah Tauri diuji sebelum dianggap selesai. Uji menetapkan perilaku, lalu implementasi menyusul.

- Setiap perubahan perilaku inti wajib menambah atau memperbarui uji.
- Setiap cabang logika baru wajib punya uji, termasuk jalur galat dan masukan tidak sah.
- Uji Rust tinggal di `#[cfg(test)] mod tests` pada berkas modul. Uji integrasi tinggal di `code/opg-net/tests/`.
- Uji Android tinggal di `code/android-agent/app/src/test/`. Uji perangkat tinggal di `code/android-agent/app/src/androidTest/`.
- Gerbang wajib Rust: `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, dan `cargo test` pada crate yang berubah.
- Gerbang wajib Android: `./gradlew testDebugUnitTest` dan `./gradlew assembleDebug`.
- Gerbang wajib dashboard: `cargo clippy --all-targets -- -D warnings` dan `cargo test` di `code/desktop-dashboard/src-tauri`.
- Uji paritas wajib saat logika dipindahkan dari platform ke inti. Contoh: `PolicyParityTest.kt`.
- Kegagalan uji memblokir penutupan tugas.

Rationale: inti dipakai semua platform, sehingga satu bug kecil berdampak luas.

### VII. Tanpa Rahasia di Repositori (NON-NEGOTIABLE)

API key, token, password, private key, kredensial lain, path lokal sensitif, dan data pribadi dilarang ditulis ke kode sumber, dokumen spesifikasi, rencana kerja, catatan proyek, hasil riset REA, memory agen, atau handoff agen.

- Rahasia hanya boleh dibaca dari environment variable atau berkas lokal yang terdaftar di `.gitignore`.
- Berkas hasil riset REA, memory agen, dan handoff agen disimpan lokal dan diabaikan `.gitignore`.
- Berkas itu mengikuti aturan yang sama seperti kode sumber.
- Jangan menempelkan nilai rahasia ke uji, fixture, contoh konfigurasi, log, atau pesan commit.
- Contoh konfigurasi memakai placeholder, bukan nilai nyata.
- Rahasia yang sudah tercommit wajib dirotasi dan dibersihkan dari riwayat.

Rationale: repositori bersifat publik dan dapat diaudit. Satu rahasia bocor membahayakan pengguna dan perangkat yang dipasangkan.

### VIII. Kode Rapi dan Modular

Setiap modul menangani satu domain. Ikuti pembagian yang sudah ada: `crypto`, `pairing`, `session`, `wire`, `policy`, `storage`, `webfilter`, `location`, `media`, `detect`, dan `events`.

- `opg-core` tetap murni tanpa I/O. I/O jaringan tinggal di `opg-net`.
- Perintah Tauri dan service Android tetap tipis. Keputusan bisnis tinggal di inti bersama.
- Fungsi publik memakai nama yang jelas dan parameter eksplisit. Tambahkan dokumen satu baris bila maksud tidak langsung terbaca.
- Jangan menambah abstraksi, opsi konfigurasi, atau lapisan baru tanpa pemakai nyata.
- Hapus kode mati, duplikasi logika, dan komentar usang pada perubahan yang menyentuhnya.
- Jaga satu PR untuk satu tujuan. Pisahkan refaktor dari perubahan perilaku.

Rationale: batas modul yang jelas membuat perubahan kecil, aman, dan mudah ditinjau.

### IX. Penanganan Galat Konsisten

Setiap modul memakai enum galat sendiri dengan `thiserror::Error`. Enum yang menyeberang UniFFI wajib memakai `uniffi::Error`.

- Pesan galat berbahasa Indonesia dan menyebut kondisi gagal.
- `unwrap`, `expect`, dan `panic!` hanya untuk invarian yang terbukti. Selain itu kembalikan galat.
- Jangan menelan galat. Blok `catch` wajib memetakan ke galat domain, mencatat konteks, atau mempertahankan state terakhir yang sah.
- Lapisan FFI memetakan galat inti ke tipe platform. Tauri memakai `Result<T, String>`. Android menangkap tipe `*Exception` dari UniFFI.
- Operasi yang mengubah state wajib atomik. Kegagalan berarti state lama tetap utuh.
- Jangan memakai galat generik bila galat domain sudah tersedia.

Rationale: galat yang eksplisit mencegah kegagalan senyap pada fitur keselamatan anak.

### X. Kompatibilitas Terjaga

Format wire, skema storage, JSON kebijakan, dan permukaan UniFFI adalah kontrak publik.

- Perubahan kontrak bersifat aditif. Perubahan yang memutus wajib menaikkan versi protokol.
- Setiap perubahan yang memutus wajib menyediakan jalur migrasi dan rencana rollback.
- Setiap migrasi storage wajib punya uji naik-versi dan uji data lama tetap terbaca.
- Fitur lama wajib lulus uji sebelum dan sesudah perubahan.
- Jangan menghapus atau mengganti nama API publik, varian enum, atau field JSON tanpa spec dan persetujuan.

Rationale: perangkat lama dan data pengguna tidak boleh rusak oleh pembaruan.

### XI. Arsitektur Beku Tanpa Persetujuan

Perubahan arsitektur dasar wajib lewat spec di `specs/<nomor>-<fitur>/` dan persetujuan maintainer sebelum penulisan kode.

- Yang termasuk arsitektur dasar: batas crate, model transport, model penyimpanan, permukaan FFI, dan pemindahan logika inti ke platform.
- Usulan wajib memuat alasan, dampak, alternatif yang ditolak, dan rencana migrasi.
- Tanpa persetujuan, kerjakan perubahan di dalam batas arsitektur yang ada.
- Pelanggaran yang disetujui dicatat di Complexity Tracking pada plan.

Rationale: arsitektur yang stabil menjaga keamanan, kompatibilitas, dan biaya perawatan.

### XII. Pemisahan Folder Berdasarkan Tanggung Jawab

Setiap direktori wajib menangani satu tanggung jawab. Kode eksekusi, dokumentasi, konfigurasi, aset, dan skrip bantuan tidak boleh dicampur dalam satu folder.

- Logika inti tinggal di `opg-core` dan `opg-net`. CLI diagnosa tinggal di `opg-cli`.
- Shim platform tinggal di `android-agent` dan `ios-agent`. Dashboard tinggal di `desktop-dashboard`.
- Dokumentasi dan spesifikasi tinggal di `docs/` dan `specs/`. Aset merek tinggal di folder aset yang ditetapkan.
- Skrip bantuan tinggal di `code/scripts/` dan tidak boleh berisi logika produksi.
- Setiap pemindahan berkas wajib memperbarui semua path impor dan referensi.
- Setiap pemindahan berkas wajib lulus pengujian dan build yang terdampak.
- Pemisahan folder yang mengubah arsitektur dasar wajib mengikuti Prinsip XI.

Rationale: satu folder untuk satu tanggung jawab membuat struktur mudah dipahami, ditinjau, dan dirawat.

### XIII. Kebersihan Repositori

Repositori hanya boleh berisi kode sumber, tes, konfigurasi, dan aset final. Panduan merek dan logo resmi tinggal di `docs/brand/` atau `assets/brand/`.

- Dilarang membuat atau menyimpan catatan brainstorming, memory pribadi, atau file draf di dalam repo.
- File sementara, hasil build, dan berkas alat lokal wajib masuk `.gitignore`.
- Aset non-final dan berkas kerja pribadi tinggal di luar repo.
- Panduan merek dan logo resmi wajib berada di `docs/brand/` atau `assets/brand/`.
- Setiap PR wajib memeriksa kepatuhan pada aturan ini.

Rationale: repositori publik yang bersih menjaga keamanan, auditabilitas, dan kejelasan riwayat.

## Batasan Teknis

- Bahasa: Rust 2021 untuk inti; Kotlin untuk Android; TypeScript untuk dashboard Tauri; Swift untuk iOS nanti.
- Android: `minSdk 26`, `targetSdk 35`, JDK 17 untuk Gradle.
- Desktop: Tauri.
- Antarmuka utama berbahasa Indonesia. Istilah teknis, nama API, dan pesan sistem tetap dalam bentuk asli.
- Lisensi proyek: MPL-2.0.
- Jangan menambah dependensi yang menuntut server developer atau akun berbayar.
- Jalur Tailscale (Prinsip II) hanya boleh memakai paket yang tidak mewajibkan biaya. Auth key dibuat oleh pemilik tailnet di konsol Tailscale, bukan oleh pengembang, dan kunci itu tidak boleh ditulis ke repositori.
- `.so` per-ABI dibangun dan dikomit manual sampai otomasi `cargo-ndk` tersedia.

## Alur Kerja Pengembangan

- Tidak ada push langsung ke `main`. Semua perubahan lewat pull request.
- CI `.github/workflows/core-ci.yml` adalah gerbang inti Rust.
- Android diverifikasi dengan `./gradlew testDebugUnitTest` dan uji instrumented pada emulator bila tersedia.
- Setiap PR memeriksa empat hal: uji, penanganan galat, kompatibilitas, dan batas arsitektur.
- Refaktor dan perubahan perilaku tidak dicampur dalam satu PR.
- Perubahan arsitektur dasar wajib punya spec dan persetujuan maintainer sebelum kode.
- Setiap rencana fitur wajib memeriksa kepatuhan pada konstitusi ini di bagian Constitution Check.
- Pelanggaran prinsip harus dicatat di Complexity Tracking beserta alasan dan alternatif yang ditolak.
- Spesifikasi dan rencana disimpan di `specs/<nomor>-<fitur>/`.
- Berkas lokal agen dan alat (`.claude/`, `.enola/`, `graphify-out/`, `local/ai/memory/`, `local/ai/handoff/`, dan sejenisnya) tidak dimasukkan ke PR.
- Pengecualian: `AGENTS.md` dan `CLAUDE.md` dibagi lewat repo sebagai aturan kerja agen. Keduanya hanya memuat aturan kerja dan tujuan produk. Data pribadi dan catatan mentah tidak boleh masuk.
- Pengecualian: `.specify/memory/constitution.md` dibagi lewat repo karena menjadi acuan kontributor.

## Alur SpecKit* (Wajib)

Setiap perubahan perilaku, kontrak publik (Prinsip X), atau arsitektur dasar (Prinsip XI) pada `code/` wajib melewati alur SpecKit* di `specs/<nomor>-<fitur>/`. Kode untuk perubahan itu tidak boleh diedit sebelum tahap implement.

- Cakupan tidak mencakup perubahan dokumentasi saja, konfigurasi CI tanpa efek perilaku, dan perbaikan salah ketik.
- Perbaikan bug kecil tanpa perubahan kontrak boleh lewat `speckit.bug.*`. Prinsip VI tetap berlaku dan PR menyebut jalur itu.
- Aturan ini berlaku sama untuk setiap agen dan kontributor, apa pun alat yang dipakai.

### Urutan tahap dan artefak minimum

| # | Tahap | Artefak minimum sebelum tahap berikutnya |
|---|-------|------------------------------------------|
| 1 | specify | `spec.md` dan `checklists/requirements.md` |
| 2 | clarify | `spec.md` tanpa `[NEEDS CLARIFICATION`, bagian Clarifications terisi, stamp clarify |
| 3 | plan | `plan.md` tanpa placeholder dan Constitution Check terisi |
| 4 | tasks | `tasks.md` tanpa placeholder, berisi tugas berkotak centang yang menyebut berkas sasaran |
| 5 | analyze | laporan asli `speckit.analyze` tanpa temuan CRITICAL dan stamp analyze |
| 6 | implement | kode dan uji sesuai `tasks.md`, semua `checklists/*.md` tercentang oleh peninjau, gerbang Prinsip VI hijau |
| 7 | review | hasil tinjauan read-only atas perubahan; tinjauan gagal, dilewati, atau tidak lengkap bukan hasil bersih |

- Tahap checklist boleh dijalankan kapan saja setelah specify. `checklists/requirements.md` wajib ada sebelum plan.
- Constitution Check pada `plan.md` memuat Prinsip I sampai XIII. Setiap prinsip ditandai lulus, atau pelanggarannya dicatat di Complexity Tracking beserta alasan dan alternatif yang ditolak.
- Converge setelah implement hanya bila ada selisih. Perubahan pada `tasks.md` menggugurkan stamp analyze, sehingga analyze diulang sebelum implement dilanjutkan.
- Amandemen konstitusi saat fitur berjalan mewajibkan plan diperiksa ulang dan analyze diulang untuk fitur itu.
- Fitur berjalan adalah fitur yang sudah punya `plan.md` dan sedang dikerjakan.
- Pemeriksaan ulang plan dan analyze dilakukan saat fitur itu dikerjakan lagi, sebelum menulis kode.

### Gate antar-tahap

- Tahap berikutnya tidak boleh dimulai sebelum artefak minimum tahap sebelumnya ada dan lulus gate.
- Gate dijalankan sebelum plan, tasks, analyze, dan implement.
- Gate FAIL berarti berhenti. Perbaiki artefak penyebabnya, lalu jalankan gate lagi.
- Bypass "proceed anyway" tidak berlaku. Jawaban "yes" pada prompt checklist, pengecualian "exploratory spike", dan alasan waktu tidak melewati gate.
- Gate yang tidak bisa dijalankan dihitung FAIL, bukan dilewati. Contohnya `.specify/extensions.yml` hilang atau YAML-nya rusak, skrip gate tidak ada, atau agen tidak punya perintah gate. Agen berhenti dan melapor.
- Agen tanpa gerbang terpasang menjalankan pemeriksaan setara secara manual dan berhenti bila tidak bisa.
- Artefak yang berubah setelah stamp direkam membuat stamp tidak berlaku, dan tahap itu diulang.

### Stamp sebagai bukti urutan

- Stamp clarify dan analyze direkam dengan perintah guard resmi, segera setelah tahapnya selesai dan sebelum tahap berikutnya dimulai.
- Stamp tidak boleh ditulis atau disunting tangan, dan tidak boleh direkam mundur setelah tahap berikutnya berjalan.
- Stamp analyze hanya boleh direkam dari laporan asli `speckit.analyze` yang dibaca penuh. Laporan ringkasan atau karangan dilarang.
- Urutan harus dapat dibuktikan dari riwayat git: commit `spec.md`, `plan.md`, dan `tasks.md` mendahului commit kode pertama fitur.
- PR yang mengubah `code/` menyebut `specs/<nomor>-<fitur>/` dan hasil gate, atau alasan perubahan tidak perlu spec.

### Pengecualian

- Hanya maintainer yang boleh mengecualikan satu tahap atau gate. Agen tidak boleh mengecualikan sendiri.
- Pengecualian berlaku untuk satu fitur, dicatat di Complexity Tracking dan di deskripsi PR beserta alasannya.
- Pelanggaran prinsip yang sudah disetujui maintainer dan dicatat di Complexity Tracking pada plan dilaporkan oleh analyze sebagai "Pengecualian disetujui", bukan CRITICAL. Catatannya memuat alasan, batas, alternatif yang ditolak, dan rujukan persetujuan (tanggal dan id pesan).
- Hanya maintainer yang boleh menyetujui, dan setiap persetujuan berlaku untuk satu spec saja.
- Pelanggaran tanpa persetujuan, tanpa catatan lengkap, atau yang melampaui batas yang dicatat tetap CRITICAL.
- Laporan analyze tetap menyebut setiap pengecualian agar tidak tersembunyi.
- Tidak ada jalur pengecualian mana pun, termasuk butir di atas dan butir "Hanya maintainer yang boleh mengecualikan", yang berlaku untuk prinsip yang bertanda NON-NEGOTIABLE.

## Governance

Konstitusi ini mengungguli praktik lain untuk pekerjaan agen di repositori ini.

- Amandemen dilakukan dengan menyunting `.specify/memory/constitution.md` dan mencatat Sync Impact Report di bagian atas berkas.
- Versi memakai semver. MAJOR untuk penghapusan atau redefinisi prinsip. MINOR untuk prinsip atau bagian baru. PATCH untuk klarifikasi.
- Tanggal memakai format ISO `YYYY-MM-DD`.
- Setiap PR harus memeriksa kepatuhan. Ketidakpatuhan harus dijelaskan dan disetujui sebelum merge.
- Rincian metadata pada Prinsip IV mengikuti kebijakan privasi dan dokumentasi Tailscale per tanggal amendemen. Bila sumber itu berubah, rincian diperbarui lewat amendemen.
- Perubahan arsitektur tanpa persetujuan maintainer adalah pelanggaran konstitusi.
- Berkas ini dibagi lewat repo sebagai acuan kontributor. Amendemen masuk PR tersendiri yang hanya berisi perubahan konstitusi dan Sync Impact Report.

**Version**: 2.2.0 | **Ratified**: 2026-12-15 | **Last Amended**: 2027-01-02
