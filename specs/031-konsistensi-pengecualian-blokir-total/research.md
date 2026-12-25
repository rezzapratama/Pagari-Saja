# Research: Konsistensi Pengecualian untuk Aplikasi yang Diblokir Total

## Temuan

- `code/opg-core/src/policy/decision.rs:42-65` membatasi pengecualian pada keputusan dasar yang bukan `BlockedPackage`. Hasil `BlockedPackage` dikembalikan tanpa melewati fokus atau pengecualian.
- `code/opg-core/src/policy/decision.rs:80-117` memeriksa blokir total lebih dulu daripada batas waktu, downtime, dan selalu-diizinkan. Presedensi inti sudah benar.
- Uji inti yang ada sudah mencakup pengecualian untuk batas waktu (`exception_allows_limit_but_not_blocked_package`), blokir total atas selalu-diizinkan dan downtime (`blocked_package_always_closes`), blokir total dengan sesi fokus (`blocked_package_keeps_its_reason`), dan fokus atas pengecualian (`focus_beats_a_granted_exception`).
- Uji inti belum mencakup dua kasus: pengecualian yang membuka downtime, dan paket yang masuk daftar blokir total setelah pengecualian aktif.
- `code/desktop-dashboard/src-tauri/src/sync.rs:1220-1241` (`grant_app_exception`) membuat `TemporaryException` lalu menyimpannya tanpa memeriksa `blocked_packages`. State dapat menyimpan pengecualian yang tidak pernah membuka paket.
- `code/desktop-dashboard/src-tauri/src/lib.rs:567-573` meneruskan perintah `grant_app_exception` langsung ke state tersebut.
- `code/desktop-dashboard/src-tauri/src/lib.rs:588-608` (`decide_exception_request`) memanggil `grant_app_exception` dengan `?` sebelum audit persetujuan dan sebelum permintaan dihapus. Galat dari state menghentikan persetujuan, mempertahankan permintaan, dan tidak mencatat persetujuan palsu. Penolakan (`approve=false`) tetap menghapus permintaan.
- `code/desktop-dashboard/src-tauri/src/sync.rs:2628-2677` mengirim `blocked_packages` dan `app_exceptions` dalam JSON aturan yang sama. Inti di perangkat anak sudah mengabaikan pengecualian untuk paket blokir total. Format JSON tidak perlu berubah.
- Perintah Tauri `grant_app_exception` dan `decide_exception_request` sudah diklasifikasikan sebagai `Action::UpdatePolicy` di `access.rs` dan perintah sensitif di `lock.rs`. Tidak ada perubahan izin yang diperlukan.
- `code/desktop-dashboard/src-tauri/src/lib.rs` sudah memiliki pola uji IPC mock Tauri (`mock_context`, `mock_builder`, `get_ipc_response`). Pola itu dapat dipakai untuk menguji penolakan lewat perintah sebenarnya.

## 1. Sumber kebenaran presedensi

**Decision:** Pertahankan presedensi di `opg-core`. Tambah uji regresi inti saja; jangan ubah `decide_app_at`, `decide_app`, atau `TemporaryException`. Klarifikasi FR-005 (2026-12-25) membatasi penolakan ke jalur state/sync dan perintah dashboard.

**Rationale:** Inti sudah memenuhi aturan blokir total menang. Perubahan perilaku ada di batas pemberian pengecualian dan komunikasi UI. API inti `PolicyEngine::grant_exception` tetap boleh menerima dan menyimpan pengecualian untuk paket blokir total, tetapi keputusan tetap `BlockedPackage`. Menambah uji mencegah aturan itu bergeser tanpa perlu jalur logika baru.

**Alternatives considered:**
- Menolak di `TemporaryException::grant` atau `PolicyEngine::grant_exception`: ditolak karena arena publik UniFFI berubah dan uji inti yang ada sengaja memberi pengecualian untuk paket terblokir lalu membuktikan keputusan tetap ditutup.
- Menyalin aturan presedensi ke state Tauri: ditolak karena menggandakan logika kebijakan. State hanya memeriksa prasyarat data miliknya sendiri, yaitu daftar blokir.

## 2. Penolakan di lapisan state dan sinkronisasi

**Decision:** Di `SyncState::grant_app_exception`, periksa apakah `package` ada di `self.blocked_packages` sebelum membuat `TemporaryException`. Bila ada, kembalikan galat `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.` tanpa mengubah memori atau berkas.

**Rationale:** FR-005 (jalur state/sync dan dashboard) dan FR-012 meminta jalur pemberian dashboard/state/sync menolak paket blokir total. Pemeriksaan di satu metode state mencakup perintah IPC `grant_app_exception` dan persetujuan permintaan, karena keduanya memakai metode itu. State dan penyimpanan tetap utuh saat galat.

**Alternatives considered:**
- Membiarkan inti mengabaikan pengecualian dan tetap menyimpannya: ditolak karena menutupi kegagalan, UI menampilkan status palsu, dan melanggar FR-005.
- Menghapus semua pengecualian lama saat paket diblokir: ditolak karena mengubah perilaku tepi setelah paket keluar dari daftar blokir dan menghapus data tanpa diminta.
- Menambah varian galat baru di inti atau UniFFI: ditolak karena menambah kontrak publik tanpa kebutuhan.

## 3. Permintaan pengecualian yang tertunda

**Decision:** Biarkan `decide_exception_request` memakai `grant_app_exception` yang sudah memakai `?`. Persetujuan untuk paket blokir total mengembalikan galat yang sama, tidak mencatat audit persetujuan, dan tidak menghapus permintaan. Penolakan (`approve=false`) tetap menutup permintaan tanpa membuat pengecualian.

**Rationale:** Permintaan tetap tersedia untuk ditolak orang tua. Perilaku ini sudah muncul dari alur kode yang ada dan teruji lewat IPC Tauri. UI sesi berikutnya akan menyembunyikan atau menonaktifkan kontrol persetujuan dan menampilkan alasan sebelum IPC dipanggil.

**Alternatives considered:**
- Menghapus permintaan saat persetujuan ditolak: ditolak karena orang tua kehilangan kemampuan menolak secara eksplisit dan permintaan hilang tanpa keputusan.
- Mencatat audit persetujuan sebelum galat: ditolak karena mencatat tindakan yang tidak terjadi.

## 4. Pesan galat

**Decision:** Pakai pesan Indonesia `Aplikasi ini diblokir total dan tidak dapat diberi pengecualian sementara.` untuk penolakan paket blokir total.

**Rationale:** Konstitusi IX mewajibkan pesan galat berbahasa Indonesia dan menyebut kondisi gagal. Pesan menyebut blokir total dan pengecualian sementara. UI sesi berikutnya memakai alasan terlokalisasi berdasarkan daftar paket dan tidak bergantung pada teks galat backend.

**Alternatives considered:**
- Pesan Inggris baru: ditolak karena melanggar konstitusi.
- Kode galat baru di `Result<(), String>`: ditolak karena mengubah kontrak perintah tanpa kebutuhan. UI tidak perlu mem-parsing pesan.

## 5. Strategi pengujian dan matriks validasi

**Decision:** Tambah tiga lapis uji backend, lalu validasi UI di sesi terpisah:

1. `opg-core/src/policy/decision.rs`: uji pengecualian membuka downtime; uji paket yang masuk daftar blokir total setelah pengecualian aktif tetap ditutup dengan alasan `BlockedPackage`.
2. `desktop-dashboard/src-tauri/src/sync.rs`: uji `grant_app_exception` menolak paket blokir total, mempertahankan pengecualian lain yang sudah ada, dan mempertahankan isi penyimpanan setelah restart. Uji paket tidak terblokir tetap berhasil. Uji integrasi memuat payload aturan berisi pengecualian lama ke `PolicyEngine`.
3. `desktop-dashboard/src-tauri/src/lib.rs`: uji IPC Tauri untuk alur permintaan pengecualian paket blokir total. Persetujuan ditolak dengan galat jelas, permintaan tetap ada, tidak ada pengecualian tersimpan; penolakan menutup permintaan; permintaan paket tidak terblokir tetap dapat disetujui.

**Matriks SC-001 (minimal 8 kombinasi):** Dua paket blokir total (`com.block.a` dan `com.block.b`) dikali empat keadaan pengecualian, yaitu tanpa pengecualian, pengecualian runtime aktif, pengecualian runtime kedaluwarsa, dan pengecualian dari `rules.app_exceptions` yang aktif. Semua 8 kasus harus menghasilkan `Close` dengan `BlockedPackage`. Uji regresi terpisah membuktikan pengecualian membuka `TimeLimitExceeded` dan `Downtime` untuk paket yang tidak diblokir total.

**Empat jalur SC-002:** (1) `SyncState::grant_app_exception` langsung lewat uji unit; (2) IPC `grant_app_exception`; (3) IPC `decide_exception_request` dengan `approve=true`; (4) kontrol UI dashboard untuk paket blokir total di sesi `impeccable` tidak dapat dipakai dan menampilkan alasan jelas. Jalur 1–3 adalah backend. Jalur 4 validasi UI.

**Fixture pengecualian lama:** Uji integrasi T005 mengisi `SyncState.app_exceptions` langsung atau memuat `app-exceptions.json` lama. Uji tidak memanggil `grant_app_exception` karena jalur itu sudah menolak paket blokir total.

**Rationale:** Uji inti menjaga presedensi. Uji state membuktikan batas penyimpanan. Uji IPC membuktikan jalur perintah nyata yang dipakai dashboard. Matriks eksplisit memenuhi SC-001 dan SC-002.

**Alternatives considered:**
- Hanya uji unit state: ditolak karena tidak membuktikan `decide_exception_request` meneruskan galat dan mempertahankan permintaan.
- Uji UI sekarang: ditunda ke sesi UI/UX terpisah sesuai keputusan pengguna.
- Mengisi fixture lewat `grant_app_exception`: ditolak karena jalur itu menolak paket blokir total.

## 6. Batas ruang lingkup UI/UX

**Decision:** Plan ini tidak mengubah `desktop-dashboard/src/main.ts`, `desktop-dashboard/index.html`, `BlockActivity.kt`, string resource, atau i18n. Sesi UI/UX terpisah memakai skill `impeccable`.

**Rationale:** Pengguna menetapkan UI/UX di sesi berbeda karena memakai skill tersebut. Backend tetap memberi pengaman terakhir lewat penolakan state dan IPC. Sesi UI/UX menjalankan `npm test` dan `npm run build` untuk dashboard serta `testDebugUnitTest`, `assembleDebug`, dan `connectedDebugAndroidTest` (termasuk `BlockActivityAccessibilityTest`) untuk Android.

**Risiko antara:** Sampai sesi UI/UX selesai, tombol lama masih tampil. Klik tombol akan menghasilkan galat dari backend, dan permintaan paket blokir total tetap tertunda. Fitur belum boleh dinyatakan selesai penuh.

**Alternatives considered:**
- Menyembunyikan tombol cepat di plan ini: ditolak karena melanggar pemisahan sesi yang diminta.

## 7. Kompatibilitas dan migrasi

**Decision:** Tidak ada migrasi atau perubahan format. Pengecualian lama tetap dimuat. Inti mengabaikannya selama paket ada di daftar blokir total.

**Rationale:** Perubahan aditif dan tidak memutus kontrak JSON, storage, wire, atau UniFFI. Perilaku tepi setelah paket keluar dari daftar blokir tetap seperti sebelumnya.

**Alternatives considered:**
- Menghapus field atau menaikkan versi protokol: ditolak karena tidak perlu dan memutus kompatibilitas.
