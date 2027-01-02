# Decisions

Load-bearing decisions only. Each: date, WHY, impact. **Check before "fixing"
something that looks wrong — it may be intentional.**

## 2027-01-02 — Pemindahan logika pairing dan pelepasan ke inti (spec 045, opsi B)

**WHY:** Kartu maintainer 2027-01-02 10:33:31 UTC memilih "Pindahkan sekarang". Kode pairing lama tidak boleh tetap di aplikasi desktop selama pembatalan dikerjakan, supaya Prinsip I terpenuhi tanpa pengecualian.

**Impact:** `handle_pair`, `handle_release`, dan Lockout pindah ke `opg-core` di PR-0 (spec 045), tanpa perubahan perilaku dan tanpa simbol UniFFI baru. Dasbor menjadi adaptor tipis.

**Status:** accepted

## 2027-01-02 — Tenggat spec 047 sebelum rilis publik pertama Pagari

**WHY:** Token di URL `/rules` dan `/release` adalah utang Prinsip IV. Pengecualian spec 045 hanya berlaku sampai spec 047 selesai, jadi tenggatnya harus tertulis.

**Impact:** spec 047 wajib selesai sebelum rilis publik pertama. Spec 045 tidak mengubah kedua endpoint itu. Keputusan koordinator; tidak memperluas pengecualian.

**Status:** active

## 2027-01-01 — Pengecualian Prinsip IV di spec 045 ditindaklanjuti oleh spec 047
**Why:** token dan kode dikirim di alamat `/rules` dan `/release` untuk HP lama. Spec 045 tidak mengubah dua endpoint itu, karena mengubahnya memperluas kontrak yang dipakai perangkat lama.
**Impact:** pengecualian hanya berlaku untuk spec 045. Spec 047 tidak boleh selesai sebelum token dan kode dipindah dari alamat, termasuk untuk HP lama. Tenggat ditetapkan maintainer saat spec 047 dibuka (belum ada tanggal).
**Status:** active

## 2027-01-01 — Wewenang keputusan perilaku (Decision Rights)
**Why:** spec 045 merujuk ke aturan "Decision Rights" yang tidak tertulis di repo. Keputusan perilaku pembatalan (HI-01, kekuatan lockout, AM-06 dan AM-07) perlu bisa ditelusuri.
**Impact:** keputusan perilaku yang bukan arsitektur diambil koordinator proyek dan dicatat di spec. Pengecualian prinsip dan perubahan arsitektur tetap milik maintainer. Berlaku untuk spec 045; perluasan ke spec lain perlu keputusan tertulis baru.
**Status:** active

## 2026-12-27 — `.archify/` hanya melacak diagram final terbaru

**WHY:** Folder `.archify/` menyimpan hasil generate berulang (21 file, 3,7 MB). Repositori hanya perlu gambar dan diagram interaktif terbaru untuk tautan README; Prinsip XIII menuntut berkas kerja tidak masuk repo.

**Impact:** `.archify/` masuk `.gitignore`. Hanya `.archify/architecture-pagari-runtime-20261222-195750/pagari-runtime.png` dan `.html` yang dilacak lewat `git add -f`. Tautan README tidak berubah. Berkas usang dan folder `architecture-yfKlze/` tetap di disk lokal tanpa dilacak. Refresh diagram berikutnya wajib memperbarui path README dan menjalankan `git add -f` untuk dua berkas baru. Riwayat git lama tidak ditulis ulang.

**Status:** active

## 2026-12-25 — Salt tetap CodeQL untuk kompatibilitas mundur database lama (#4 disengaja)

**WHY:** CodeQL menandai `derive_data_key` di `crypto.rs:21` karena pakai salt tetap `opg-storage-salt-v1`. Ini sengaja: jalur kompatibilitas mundur untuk database lama yang tidak punya `kdf_salt` di `meta` (mod.rs:48-49). Database baru menyimpan salt per-database di `meta` dan memakai `derive_data_key_with_salt` (mod.rs:48), sehingga salt tetap hanya dipakai untuk membuka record lama.

**Impact:** `derive_data_key` tetap tersedia sebagai fallback untuk database lama. Tidak ada perubahan konstanta kripto, salt, format penyimpanan, format kawat, atau antarmuka UniFFI. Temuan CodeQL #4 ditetapkan sebagai disengaja (warisan) oleh pemilik repo.

**Status:** active

## 2026-12-25 — Blokir total menang atas pengecualian sementara

**WHY:** Aturan inti sudah menutup paket blokir total, tetapi state dashboard masih menerima dan menyimpan pengecualian untuk paket itu. Permintaan persetujuan juga dapat mencoba menyimpannya, dan UI menawarkan kontrol yang tidak pernah berhasil.

**Impact:** `SyncState::grant_app_exception` menolak paket di `blocked_packages` dengan galat `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.` tanpa mengubah state atau penyimpanan. `decide_exception_request` meneruskan galat, mempertahankan permintaan tertunda, dan tidak mencatat persetujuan. Pengecualian sementara hanya membuka `TimeLimitExceeded` dan `Downtime`; fokus dan `BlockedPackage` tetap menang. Perubahan ini tidak mengubah `PolicyEngine::grant_exception`; pengecualian yang tersimpan tetap tidak membuka paket blokir total. Format JSON, protokol, storage, dan UniFFI tidak berubah. Sesi UI/UX terpisah mengerjakan dashboard dan layar Android.

**Status:** active

## 2026-12-25 — Isi notifikasi terenkripsi hanya untuk `NotificationRecord`

**WHY:** `NotificationContentStore` menyimpan isi notifikasi terenkripsi dengan retensi 30 hari, tetapi validasi `RecordInput` menolak key `body` untuk semua record, sehingga isi tidak pernah tersimpan dan permintaan `Minta isi` selalu ditolak. Key terlarang tetap perlu ditolak untuk record metadata.

**Impact:** `NotificationRecord` boleh memiliki key `body` di level atas; record jenis lain dan `body` bersarang tetap ditolak. Isi SMS tetap dibaca dari provider saat diminta dan tidak ditulis ke penyimpanan anak. Saat dashboard dikunci, request dan result isi pesan dihapus; consent mati menghapus semua `notification_record`.

**Status:** active

## 2026-12-24 — Layar blokir fokus memakai task terpisah

**WHY:** `BlockActivity` berbagi task dengan `MainActivity` dan tidak ditutup saat sesi fokus selesai. Layar lama muncul saat aplikasi dibuka dan baru hilang lewat Back.

**Impact:** `BlockActivity` memakai `taskAffinity="org.openparentalguard.agent.BLOCK"`, `noHistory`, dan `excludeFromRecents`. Layar menutup sendiri saat sisa waktu fokus nol atau sesi dihapus/diganti. Penutupan otomatis hanya untuk alasan `focus`; alasan batas waktu, downtime, dan blokir paket tidak berubah. Back tetap menuju HOME.

**Status:** active

## 2026-12-23 — TalkBack: uji runtime sebagian selesai

**WHY:** Fitur 028 memakai TalkBack sistem, bukan fork. Emulator API 37 tersedia. Walkthrough dijalankan pada layar yang dapat dibuka. Blokir dan Pemindai QR tidak diekspor, jadi tidak dapat dibuka dari shell.

**Impact:** Label, fokus, live region, dan panduan diterapkan. Empat alur utama dan bottom sheet lulus. Blokir terblokir. Uji jebakan fokus dan skor audit Adaptivitas tetap menunggu sesi TalkBack interaktif atau keputusan peninjau. Rincian di `docs/ACCESSIBILITY.md`.

**Status:** superseded

## 2026-12-24 — Latch downtime bertahan saat sinkronisasi aturan identik

**WHY:** Sinkronisasi 30 detik selalu mengirim ulang aturan yang sama dengan nomor versi baru. `apply_rules_json_versioned` sebelumnya menghapus latch downtime setiap kali menerima payload, sehingga anak dapat lolos dari downtime setelah tick berikutnya dengan memajukan jam.

**Impact:** `apply_rules_json_versioned` hanya menghapus latch bila isi `FamilyRules` berubah. Uji `identical_versioned_sync_keeps_latch_until_rules_change` mengunci perilaku. `replace_rules_json` tetap menghapus latch.

**Status:** active

## 2026-12-24 — TalkBack: aktivasi kontrol layar Blokir lulus

**WHY:** Probe sementara membuka layar Blokir di emulator dengan TalkBack sistem aktif. `DPAD_DOWN` lalu `ENTER` mengaktifkan `REQUEST AN EXCEPTION`: label berubah menjadi `REQUEST SENT`, tombol nonaktif, dan permintaan `com.example.test` tersimpan di antrean. `DPAD_DOWN` lalu `ENTER` pada `BACK TO HOME` dan tombol BACK sistem sama-sama menutup layar ke launcher.

**Impact:** Kriteria keempat rubrik Adaptivitas terpenuhi. Skor dimensi Adaptivitas menjadi 4/4. Bukti di `docs/ACCESSIBILITY.md`. Probe sementara dihapus dan tidak di-commit.

**Status:** active

## 2026-12-23 — Presedensi sesi fokus saat tiba terlambat

**WHY:** FR-009 022 menjanjikan durasi penuh saat ponsel kembali online. FR-012 melarang perubahan jam memperpanjang sesi. Keduanya bentrok bila jam anak dimajukan saat offline. Keputusan: waktu berakhir ditambatkan ke waktu terima. Jam monoton melindungi selama proses hidup.

**Impact:** `focusAnchorOnReceipt` tetap dipakai. Uji perangkat 022 T022 harus memeriksa jam dimajukan saat offline. Bila hasilnya memperpanjang sesi, batasi ke `min(ends_at asli, waktu_terima + durasi)`.

**Status:** active

## 2026-12-23 — Temuan analisis 022–026: daftar tunda

**WHY:** Analisis menyeluruh menemukan 2 HIGH, 15 MEDIUM, dan 14 LOW. HIGH ditutup di 027. Item yang butuh perangkat, keputusan produk, atau uji baru dicatat agar tidak hilang.

**Impact:** Item ditunda sampai pemicu:
- 022: pemberitahuan penggantian sesi ke orang tua. Pemicu: uji perangkat atau keluhan pengguna.
- 022: jendela 30 detik pengingat. Pemicu: uji perangkat T017.
- 023: uji UI status kunci dan sisa jeda. Pemicu: perubahan `lock.rs`.
- 025: tata letak teks panjang. Pemicu: bahasa dengan teks jauh lebih panjang.
- 024: verifikasi tanpa pelacak, buka di bawah 5 detik, dan kecocokan isi kebijakan. Pemicu: kebijakan pindah dari GitHub Markdown.
- 025: penanda task kosmetik dan verifikasi lokasi pemilih UI. Pemicu: sentuhan berikutnya pada tasks 025.

**Status:** active

## 2026-12-23 — Cakupan fitur lanjutan: snapshot kamera, deteksi lokal, blokir web

**WHY:** Tiga kemampuan sudah ada dan teruji. Mempertahankan yang terbukti dan menunda perluasan menghindari fitur setengah jadi, beban baterai, dan janji privasi yang tidak dapat dipenuhi. Rincian di `specs/026-batas-fitur-lanjutan/`.

**Impact:** Kamera tetap snapshot satu kali selama sesi berizin; live view video ditunda. Deteksi tetap kata kunci ditambah klasifikasi gambar lokal; deteksi media sosial tambahan ditunda. Blokir web tetap per kategori ditambah daftar URL dan langganan filter; mode blokir lain ditunda. Antarmuka dan dokumentasi tidak boleh menjanjikan fitur yang ditunda.

**Status:** active

## 2026-12-22 — Gerbang keamanan CI sebagai peringatan, bukan required check

**WHY:** Secret-scan (gitleaks) dan supply-chain (cargo-deny) belum pernah ada di `main`; PR #4 lama ditutup tanpa merge. Maintainer ingin gerbangnya berjalan dan memberi peringatan dulu, tanpa memblokir merge. Advisory `RUSTSEC-2026-0620` sudah ditunda dengan alasan yang tercatat.

**Impact:** `.github/workflows/security.yml` selalu jalan di PR dan push ke `main`, tetapi tidak didaftarkan sebagai required check; status merah tidak menghalangi merge. Kebijakan ada di `deny.toml` (baseline ignore untuk RUSTSEC-2026-0620) dan `.gitleaks.toml`. Tidak ada shim `build` dan tidak ada SBOM. Daftarkan sebagai required bila gerbang sudah stabil.

**Status:** active

## 2026-12-22 — Tailscale tetap opsional dan hanya disematkan di ponsel

**WHY:** Node Tailscale berjalan di dalam proses agen Android lewat `code/remote/tsnetshim`, tanpa aplikasi Tailscale terpisah dan tanpa mengambil slot `VpnService`. Dashboard cukup memakai klien Tailscale resmi di komputer. Cakupan ini diputuskan pemilik produk saat spesifikasi 021.

**Impact:** Jalur jarak jauh mati secara bawaan. Node hanya menyala setelah dua kegagalan LAN berturut-turut atau pekerjaan mendesak, lalu berhenti setelah 5 menit idle. Tanpa `controlURL` sendiri, koordinasi memakai server Tailscale pihak ketiga. Semua koneksi tetap HTTPS dengan sertifikat dashboard di-pin dan token perangkat. iOS tidak ikut jalur ini. Detail di `specs/021-tailscale-remote-access/`.

**Status:** active

## 2026-12-22 — Tunda RUSTSEC-2026-0620 (curve25519-dalek 4.1.3)

**WHY:** `cargo audit` di dashboard melaporkan RUSTSEC-2026-0620 (Scalar Multiplication Arithmetic Bug in AVX-512 Backend). Patch hanya ada di curve25519-dalek >= 5.1.0. Versi 4.1.3 ditarik oleh ed25519-dalek 2.2.0, spake2 0.4.0, dan x25519-dalek 2.0.1, yang belum mendukung 5.x.

**Impact:** Tidak ada upgrade yang kompatibel. Build memakai Rust stable (`dtolnay/rust-toolchain@stable` di CI), sedangkan backend AVX-512 curve25519-dalek membutuhkan target feature nightly. Fitur crate yang aktif (`alloc`, `digest`, `zeroize`, `precomputed-tables`) tidak memilih backend SIMD. Jangan paksa curve25519-dalek 5.x lewat patch; tinjau ulang saat rantai dependensi mendukung. Bukti: `cargo tree -i curve25519-dalek` dan `cargo tree -e features -i curve25519-dalek`.

**Status:** active

## 2026-12-22 — Dorong status izin segera, polling tetap 30 detik

**WHY:** SC-003 dan SC-007 menuntut status sampai ke orang tua dalam kurang dari 10 detik. Polling 30 detik tidak bisa memenuhinya.

**Impact:** `SyncClient` tidur dalam potongan 5 detik. Jika `PermissionMonitor.hasChanged` bernilai true, loop bangun lebih awal dan mendorong status penuh. Sinkronisasi berkala tetap 30 detik. Biaya tambahan hanya pembacaan status izin tiap 5 detik selama layanan foreground hidup.

**Status:** active

## 2026-12-22 — Varian `RecordKind` baru belum diuji antar-versi

**WHY:** Pembaca lama menolak varian serde yang tidak dikenal. Saat ini `SyncBatch` belum dipakai jalur aplikasi mana pun, jadi risiko campuran versi masih teoretis.

**Impact:** Sebelum sinkronisasi antar-versi dipakai, tambahkan toleransi varian tak dikenal atau naikkan versi protokol. Varian `PermissionHealth` sendiri aditif untuk penyimpanan lokal.

**Status:** active

## 2026-12-22 — `.so` Android dibangun dari sumber, tidak dikomit

**WHY:** Biner `libopg_core.so` di git bisa basi terhadap binding UniFFI dan memicu kegagalan runtime. Tiga biner sekitar 4 MB juga membebani riwayat.

**Impact:** `code/android-agent/scripts/build-native.sh` membangun `arm64-v8a`, `armeabi-v7a`, dan `x86_64` dari `code/opg-core`. CI Android menjalankan skrip sebelum `assembleDebug`, dan trigger-nya kini mencakup `code/opg-core/**`. Biner dihapus dari git dan diabaikan `.gitignore`. Build lokal wajib menjalankan skrip dengan `ANDROID_NDK_HOME` diset. PR #60.

**Status:** active

## 2026-12-22 — Bahasa default Indonesia, pemilih bahasa per app, laporan lewat email

**WHY:** Pengguna di Android, iOS, dan dashboard harus membaca UI dalam bahasa yang sama. Bahasa Indonesia adalah default. Inggris dan Melayu Malaysia opsional. Laporan bug tidak boleh menambah server pengembang, jadi laporan keluar lewat app email pengguna sendiri.

**Impact:** Setiap app menyimpan pilihan bahasa di perangkat. Urutan: pilihan tersimpan, bahasa sistem, lalu Indonesia. Alamat dukungan resmi disimpan sebagai konstanta konfigurasi per app, bukan di spec atau dokumen ini. Penyusunan dan redaksi laporan ada di `opg-core`. Teks UI Android tinggal di sumber daya string. Spec: `specs/017-help-report-menu/spec.md`.

## 2026-12-22 — Kanal build toko menyembunyikan donasi

**WHY:** Tautan pembayaran eksternal berisiko ditolak review Play Store atau App Store. Build internal tetap membutuhkan donasi.

**Impact:** Android `assembleStore` memakai build type `store` dengan `BuildConfig.SHOW_DONATION=false`. Build `debug` dan `release` tetap `true`. iOS `PAGARI_STORE_BUILD=1 ./build.sh` menetapkan define `STORE_BUILD`, sehingga berkas donasi dan baris Bantuan tidak dikompilasi. Dashboard tetap menampilkan donasi. Verifikasi: `strings` binary iOS toko kosong dari URL donasi, dan `BuildConfig.java` store bernilai `false`. Spec: `specs/019-hide-donation-store/spec.md`.

## 2026-12-22 — Menu donasi: dua tautan tetap, tampil di semua build

**WHY:** Donasi harus sukarela dan tidak boleh menambah SDK pembayaran atau pelacakan. App belum masuk Play Store atau App Store, jadi menu belum perlu disembunyikan.

**Impact:** DANA dan PayPal dibuka di browser luar dari Android, iOS, dan dashboard. URL adalah konstanta per platform dan tidak bergantung pada masukan pengguna. App tidak menyimpan data donasi. Saat app masuk toko, menu wajib disembunyikan dari build toko kecuali aturan toko mengizinkan tautan donasi eksternal. Spec: `specs/018-donation-menu/spec.md`.

## 2026-12-21 — Identitas anak dari kunci publik perangkat

**WHY:** `child_id` yang diturunkan dari token pairing berubah setiap pairing ulang. Grant, audit, dan daftar perangkat ikut putus. `specs/016-pairing-qr-multiparent/data-model.md` sudah menetapkan `child_id` sebagai fingerprint kunci publik.

**Impact:** Android membuat satu keypair X25519 saat pertama dipakai. Kunci disimpan di prefs `pairing` (`identity_public`, `identity_secret`). `child_id` adalah fingerprint kunci publik. Klien mengirim `child_id` di permintaan `/pair`. Dashboard menyimpan nilai itu di `paired-devices.json` dan memakainya untuk laporan pelepasan. Perangkat lama tanpa `child_id` memakai fingerprint token sebagai fallback. Format URI dan protokol biner tidak berubah. Kunci masih di SharedPreferences biasa; naikkan ke Android Keystore saat grant perlu tanda tangan perangkat.

Berkas ini dipromosikan dari `memory/decisions.md` pada 2026-12-18. Catatan
kerja sesi tetap lokal di `local/ai/memory/`.

---

## 2026-12-20 — Arah desain UI berpindah ke Stripe dengan mode gelap charcoal

**Why:** Pengguna meninjau dua mode pada lembar `stripe-modes.html` dan memilih arah Stripe. Mode gelap memakai charcoal netral `#171717`, bukan navy, agar nyaman untuk sesi panjang. Tiga keputusan lain: Inter dibundel, nonaktif memakai token eksplisit, dan garis kartu diperkuat.

**Impact:** `DESIGN.md` ditulis ulang. Dasbor dan Android memakai token Stripe: aksen violet `#533AFD` di terang dan `#8F7DFF` di gelap, kanvas `#F6F9FC` / `#171717`. Ikon merek Taman tidak berubah. Entri Wise di bawah berstatus superseded.

## 2026-12-20 — UI produk memakai bahasa desain Wise

**Status:** superseded
**Why:** Pengguna memilih `DESIGN-wise.md` dan meminta penerapan penuh. Palet Taman tidak lagi menjadi warna UI. Aset logo Taman tetap dipakai.
**Impact:** Dasbor Tauri dan agen Android memakai token Wise: kanvas sage/putih, teks ink, satu aksen limau untuk CTA. Input memakai radius 12 px; kartu dan tombol 24 px. Mode gelap mengikuti sistem. Kontras teks normal minimal 4,5:1. Panduan di `docs/brand/pagari-saja/` tetap berlaku untuk logo. Daftar token dan aturan ada di `DESIGN.md`.
**Status:** active

## 2026-12-20 — Proteksi `main`: required check hanya `fmt · clippy · test`, 0 approval
**Why:** Repo dikelola satu maintainer, jadi syarat approval 1 tidak bisa dipenuhi. Check `build` memakai `paths:` filter dan membuat PR dokumen macet. Proteksi aktual juga sempat tidak mewajibkan check apa pun.
**Impact:** `main` mewajibkan PR, check `fmt · clippy · test` (strict), resolve conversation, dan aturan berlaku untuk admin. Check `build` Android/Rust tidak menghalangi merge. `CONTRIBUTING.md` dan `docs/branch-protection.md` diselaraskan.
**Status:** active

## 2026-12-20 — Pengecualian `@@` memakai semantik adblock penuh
**Why:** Pengguna memilih semantik adblock: pengecualian menang atas semua blokir domain. Tanpa aturan ini, baris `@@` pada daftar impor dibuang dan tidak berguna.
**Impact:** Pengecualian dari langganan aktif dapat membuka domain yang diblokir daftar impor, daftar blokir orang tua, atau kategori. Daftar izin orang tua tetap terpisah. Saat daftar filter tidak tersedia, semua host tetap diblokir (fail-closed). Dashboard hanya menampilkan jumlah pengecualian di laporan impor.
**Status:** active

## 2026-12-19 — Berbagi template dan skrip `.specify`
**Why:** Kontributor butuh template spec yang sama untuk melanjutkan pekerjaan.
**Impact:** `.specify/templates/` dan `.specify/scripts/` terlacak. State mesin (`feature.json`, cache, integrations) tetap lokal. `.agents/`, `.opencodereview/`, dan `skills-lock.json` masuk `.gitignore`.
**Status:** active

## 2026-12-19 — Folder aset merek `final/` dihapus
**Why:** 38 berkas di `assets/brand/pagari-saja/final/` duplikat set non-final (hash sha256 sama). Dua berkas `.md` di dalamnya melanggar kontrak spec 012. Salinan dokumen di `docs/brand/` identik atau lebih baru.
**Impact:** Folder `final/` dihapus. `specs/PATH-HISTORY.md` tidak lagi memakai fallback final. Tidak ada aset unik yang hilang. README tetap memakai set non-final.
**Status:** active

## 2026-12-19 — Spec historis diberi anotasi path
**Why:** 42 berkas spec memuat path lama setelah kode pindah ke `code/` dan konteks ke `local/`. Menulis ulang isi akan mengaburkan catatan keputusan.
**Impact:** Setiap berkas berpath lama mendapat satu catatan ke `specs/PATH-HISTORY.md`. Referensi merek dipetakan ke `assets/brand/` atau `docs/brand/`. Peta 012 boleh berubah hanya pada referensi merek. Spec 013 mencatat aturannya. Keputusan "ganti semua" diterima: kolom asal dan tujuan di peta 012 boleh menjadi sama, dan struktur tabel dipertahankan.
**Status:** active

## 2026-12-19 — Sumber kode dipindah ke `code/`
**Why:** Modul sumber bercampur dengan dokumentasi, aset, dan state agen di akar repo. Satu wadah memberi batas yang jelas.
**Impact:** Delapan folder dipindah dengan `git mv`. Path relatif antar crate tetap valid. `.gitignore`, CI, README, CONTRIBUTING, dan AGENTS.md diperbarui. Uji Rust dan desktop lulus. Uji Android menunggu runner ber-Java.
**Status:** active

## 2026-12-19 — Konteks agen dipindah ke `local/`
**Why:** Memory, handoff, research, dan draf adalah berkas lokal. Akar repo harus hanya berisi kode, catatan, dan konfigurasi kontributor.
**Impact:** `memory/`, `handoff/`, `research/`, dan `docs/specs/` pindah ke `local/`. `/local/` masuk `.gitignore`. Folder tool tetap di root. Branding duplikat dihapus setelah verifikasi hash. `final/` pindah ke `assets/brand/pagari-saja/final/`.
**Status:** active

## 2026-12-19 — Peta peran dokumentasi
**Why:** Audit docs-governance gagal karena tautan rusak dan peran dokumen belum terpetakan.
**Impact:** `.governance/docs-map.json` memetakan constitution, agents, map, context, dan history ke berkas yang sudah ada. Dua tautan issue rusak diperbaiki. Tidak ada berkas peran kosong yang dibuat.
**Status:** active

## 2026-12-19 — Konstitusi v1.5.1: konstitusi adalah berkas bersama
**Why:** Baris 191 dan 202 menyatakan `.specify/` dan konstitusi tidak masuk PR. Kenyataannya `.specify/memory/constitution.md` tracked di git sejak keputusan 2026-12-18. Kontradiksi ini membingungkan kontributor baru.
**Impact:** Alur Kerja Pengembangan dan Governance diklarifikasi. Konstitusi dibagi lewat repo. Sisa `.specify/` tetap lokal. Amendemen konstitusi masuk PR tersendiri. Versi naik PATCH 1.5.0 → 1.5.1.
**Status:** active

## 2026-12-19 — Nomor di daftar izin menang atas daftar blokir
**Why:** Quickstart spec 011 mendefinisikan daftar izin sebagai pengecualian eksplisit orang tua. Nomor darurat tetap diperiksa lebih dulu. Perilaku lama (blokir menang) membuat pengecualian tidak berguna.
**Impact:** `opg-core/src/policy/matcher.rs` memeriksa daftar izin sebelum daftar blokir. Uji `allow_wins_over_block` dan `allowed_numbers_win_in_any_format` mengunci urutan ini. Diverifikasi live di emulator: nomor `5551234` di kedua daftar berdering (`reason=ALLOWED`). Tool `allow` tetap tidak menembus paket yang diblokir.
**Status:** active

## 2026-12-18 — Spec 012: `opg-cli` tetap di luar repositori
**Why:** Folder sumber `opg-cli/` diabaikan `.gitignore` sejak commit `cf24f05` dan tidak pernah terlacak. README memuat tiga perintah `cargo run --manifest-path opg-cli/Cargo.toml` yang gagal di klon baru. Maintainer memilih tidak menerbitkan sumber CLI.
**Impact:** Bagian "CLI" dan baris status CLI dihapus dari `README.md`. Aturan `opg-cli/` di `.gitignore` dipertahankan sebagai keputusan yang disengaja. Konstitusi XII tetap menyebut `opg-cli` sebagai lokasi CLI diagnostik; crate itu hanya ada di lokal maintainer. Melacak sumber CLI memerlukan keputusan baru.
**Status:** superseded (2026-12-18 oleh entri "`opg-cli` dilacak")

## 2026-12-18 — Spec 012: proses cabang dikoreksi
**Why:** Commit `32be033` (perapian folder spec 012) masuk langsung ke `main` dan `origin/main` tanpa pull request. Konstitusi XI menuntut perubahan arsitektur lewat spec, dan konstitusi melarang push langsung ke `main`.
**Impact:** Sisa pekerjaan spec 012 dikerjakan di cabang `012-repo-folder-reorg` dan digabungkan lewat pull request. Riwayat `32be033` tidak ditulis ulang. Tidak ada perubahan kode pada commit itu.
**Status:** active

## 2026-12-18 — Spec 012: `opg-cli` dilacak
**Why:** Maintainer mengubah keputusan. `README.md` dan konstitusi XII menyebut crate CLI. Klon baru harus bisa menjalankan `info`, `pair-code`, dan `keygen`. Crate lulus `cargo fmt --check` dan `cargo clippy -D warnings`. Sumbernya bebas blok private key dan path lokal absolut.
**Impact:** Aturan `opg-cli/` dihapus dari `.gitignore`. `opg-cli/Cargo.toml`, `opg-cli/Cargo.lock`, dan `opg-cli/src/main.rs` terlacak. `opg-cli` masuk deteksi crate di `.github/workflows/core-ci.yml`. Bagian "CLI" dan baris status CLI kembali ke `README.md`. Build `target/` tetap diabaikan `**/target/`.
**Status:** active

## 2026-12-18 — Perapian folder repo sesuai spec 012
**Why:** `docs/branding/pagari-saja/` mencampur panduan merek dan aset final. Skrip diagnostik, alat audit SVG, dan skrip bantuan iOS tersebar di root folder masing-masing.
**Impact:** Panduan merek pindah ke `docs/brand/pagari-saja/`. Aset final pindah ke `assets/brand/pagari-saja/`. Skrip diagnosa pindah ke `scripts/diagnostics/`. Alat audit SVG pindah ke `scripts/brand/`. Skrip bantuan iOS pindah ke `ios-agent/scripts/`. Semua referensi dan path internal diperbarui.
**Status:** active

## 2026-12-18 — Konstitusi v1.3.1: uji wajib, kode modular, galat konsisten, kompatibilitas, arsitektur beku
**Why:** Tata kelola proyek harus mengikat perubahan kode, bukan hanya menjadi praktik. Prinsip VI diperluas dan prinsip VIII sampai XI ditambahkan. PATCH 1.3.1 menyelaraskan gerbang clippy dengan `core-ci.yml` dan melengkapi daftar modul `opg-core`.
**Impact:** Perubahan arsitektur dasar wajib punya spec dan persetujuan maintainer sebelum kode. Perubahan kontrak bersifat aditif. Perubahan yang memutus wajib menaikkan versi protokol dan wajib punya migrasi serta rollback. Konstitusi tersimpan di `.specify/memory/constitution.md` dan di-track git; sisa folder `.specify/` tetap lokal.
**Status:** active

## 2026-12-18 — Batas repo: konstitusi masuk, dokumen kerja lokal
**Why:** `docs/specs/` dan `handoff/` tadinya tracked sekaligus diabaikan, jadi status campur. `.specify/` diabaikan utuh, padahal konstitusi dirujuk `specs/001-branding-pagari-saja/plan.md`.
**Impact:** 10 file `docs/specs/` dan `handoff/` di-untrack (salinan disk tetap). `branding/` di-anchor jadi `/branding/` dan `memory/` jadi `/memory/`. Hanya `.specify/memory/constitution.md` yang tracked. Catatan handoff dan draf rencana berikutnya tetap lokal.
**Status:** active

## 2026-12-17 — Worktree di luar repo, commit/push boleh saat diminta
**Why:** worktree di dalam working tree membuat status git kotor dan berisiko ditambahkan sebagai repo embedded. Larangan commit di handoff menghambat tugas.
**Impact:** worktree tinggal di luar repo (`~/opg-worktrees`). `AGENTS.md` mengizinkan commit/push setelah verifikasi. Berkas agen lokal tetap tidak masuk PR.
**Status:** active

## 2026-12-11 — Adopted Anchor memory discipline
**Why:** keep agent memory verifiable and prevent re-litigating settled choices.
**Impact:** memory ledger + @meta anchors + integrity hooks are now in effect.
**Status:** superseded (2026-12-25: memory_lint.py, docs/anchor-anchors-spec.md, dan integrity hook tidak ada di repo)
