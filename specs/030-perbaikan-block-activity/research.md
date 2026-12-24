# Research: Perbaikan Layar Blokir Fokus yang Tertinggal

## Temuan akar masalah

- `AndroidManifest.xml:99-104` hanya memberi `exported="false"` dan `excludeFromRecents="true"` pada `BlockActivity`. Aktivitas ini memakai task affinity bawaan yang sama dengan `MainActivity`.
- `BlockActivity.kt:143-147` memakai `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP`. Saat task aplikasi sudah ada, Android menaruh `BlockActivity` di atas `MainActivity` pada task yang sama.
- `AppMonitorAccessibilityService.kt:235-237` membuka `BlockActivity` setelah HOME. Tidak ada kode yang menutup instance lama.
- `FocusNotice.kt:34-38` mengubah status menjadi `finished` dan membatalkan notifikasi. Kode ini tidak menutup `BlockActivity`.
- `SyncClient.kt:238-243` menghapus sesi saat orang tua menghentikan fokus. Kode ini tidak menutup `BlockActivity`.
- `BlockActivity.kt` menghitung teks fokus hanya di `onCreate`. Aktivitas tidak memvalidasi sesi di `onResume` dan tidak memiliki timer kedaluwarsa.
- `BlockActivity.kt:123-134` menangani Back dengan HOME lalu `finish()`. Uji yang ada hanya memeriksa `isFinishing` (`BlockActivityAccessibilityTest.kt:87-95`).

## 1. Isolasi task layar blokir

**Decision:** Tambah `android:taskAffinity="org.openparentalguard.agent.BLOCK"` dan `android:noHistory="true"` pada `BlockActivity`. Pertahankan `excludeFromRecents="true"` dan `exported="false"`.

**Rationale:** Ikon aplikasi hanya membawa task aplikasi utama. Layar blokir tidak bisa menjadi aktivitas teratas task itu. `noHistory` membuat layar selesai saat anak menekan Home atau pindah aplikasi, sehingga tidak tersisa di latar belakang.

**Alternatives considered:**
- Hanya menutup layar lewat timer: ditolak karena task lama tetap bisa muncul setelah proses mati atau alasan blokir lain berakhir.
- `FLAG_ACTIVITY_CLEAR_TASK` pada task aplikasi: ditolak karena akan menghapus task `MainActivity` dan berisiko menghapus keadaan aplikasi.
- Overlay `SYSTEM_ALERT_WINDOW`: ditolak karena mengubah arsitektur, menyulitkan TalkBack, dan menambah izin.

## 2. Penutupan saat sesi fokus berakhir

**Decision:** `BlockActivity` memeriksa ulang sesi fokus di `onCreate` dan `onResume`. Untuk alasan `focus`, layar menjadwalkan pemeriksaan pada sisa waktu fokus. Bila sesi hilang atau sisa waktu nol, layar memanggil `finishAndRemoveTask()`.

**Rationale:** Pemeriksaan `onResume` menangani pemulihan task dan perubahan saat layar tidak terlihat. Timer menutup layar tepat saat waktu habis tanpa menunggu tick sinkronisasi 30 detik.

**Alternatives considered:**
- Hanya mengandalkan `FocusNotice.update`: ditolak karena jeda tick dapat mencapai 30 detik dan melewati batas 2 detik.
- Hanya menutup saat Back: ditolak karena Back bukan mekanisme yang benar dan layar tetap terlihat.
- AlarmManager: ditolak karena berlebihan untuk timer selama aktivitas terlihat.

## 3. Penutupan saat sesi dihapus atau diganti

**Decision:** `FocusNotice.update` menutup layar blokir fokus aktif saat sisa waktu nol. `SyncClient.syncFocus` menutup layar aktif saat sesi dihapus, diganti, atau preferensi dibersihkan. `BlockActivity` menyimpan referensi lemah ke instance aktif dan memindahkan permintaan tutup ke main thread.

**Rationale:** Sesi dapat berakhir karena tindakan orang tua atau aturan baru. Penutupan segera memenuhi FR-002 dan FR-007 tanpa menunggu layar kembali ke depan.

**Alternatives considered:**
- Broadcast lokal: ditolak karena menambah receiver dan pendaftaran siklus hidup. Referensi lemah cukup untuk satu layar aktif.
- Pemeriksaan berkala dari layanan aksesibilitas: ditolak karena layanan mengabaikan paket sendiri dan tidak perlu tahu detail UI.

## 4. Validasi fokus tanpa menyalin kebijakan

**Decision:** Tambah helper di `FocusStore` yang menghitung apakah sesi fokus masih berjalan memakai `FocusStore.load`, `startedElapsedMs`, dan fungsi inti `focusEffectiveNow`/`focusRemainingMs`. `BlockActivity` menutup layar hanya bila sesi tidak ada atau sisa waktu nol. Perubahan daftar paket ditangani oleh penutupan pada `SyncClient.syncFocus` saat sesi berubah.

**Rationale:** Prinsip I melarang menyalin aturan kebijakan ke Kotlin. Perhitungan waktu tetap di inti Rust. Pemeriksaan paket tidak diduplikasi di layar.

**Alternatives considered:**
- Menyalin aturan `blocked_packages` kosong berarti semua paket ke Kotlin: ditolak karena menduplikasi logika inti.
- Menambah fungsi UniFFI baru: ditolak karena belum perlu dan menambah pembaruan binding.

## 5. Perilaku Back dan tombol kembali ke perangkat

**Decision:** Pertahankan callback Back yang membuka HOME. Ganti `finish()` dengan `finishAndRemoveTask()` pada callback Back dan tombol kembali ke perangkat. Perkuat uji instrumentasi dan verifikasi perilaku Back pada perangkat API 36.

**Rationale:** Back tidak boleh membuka aplikasi yang diblokir atau `MainActivity`. Task terisolasi memastikan `finishAndRemoveTask()` tidak menyisakan task kosong.

**Alternatives considered:**
- Membiarkan Back menutup tanpa HOME: ditolak karena melanggar FR-005.
- Menonaktifkan Back sepenuhnya: ditolak karena mengubah perilaku yang sudah disepakati dan tidak diminta spec.

## 6. Batas ruang lingkup

**Decision:** Penutupan otomatis berbasis sesi hanya berlaku untuk alasan `focus`. Isolasi task dan `noHistory` berlaku untuk semua layar blokir. Aturan penegakan untuk batas waktu harian, downtime, dan blokir paket tidak berubah.

**Rationale:** Spec 030 menutup temuan fokus. Perubahan lain berisiko memperluas uji dan perilaku tanpa permintaan.

## 7. Strategi pengujian

**Decision:** Tambah uji JVM untuk helper status fokus, uji instrumentasi untuk layar fokus aktif, kedaluwarsa, dan Back, lalu uji perangkat untuk tumpukan task. Jalankan seluruh uji fokus 022 dan aksesibilitas 028 yang relevan.

**Rationale:** Penyebab utama adalah perilaku task Android dan siklus hidup aktivitas. Keduanya butuh uji instrumentasi atau perangkat. Helper waktu dapat diuji cepat di JVM.

**Alternatives considered:**
- Hanya uji unit: ditolak karena tidak membuktikan pemisahan task dan Back.
- Hanya uji manual: ditolak karena regresi siklus hidup mudah lolos.
