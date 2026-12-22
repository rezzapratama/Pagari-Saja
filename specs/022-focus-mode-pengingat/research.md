# Research: Focus Mode dan Pengingat 5 Menit

## 1. Bentuk data sesi

**Decision:** Tambah field aditif `focus` pada `FamilyRules`, berisi sesi aktif atau `null`.

**Rationale:** Sesi punya waktu berakhir eksplisit, daftar paket, dan status yang perlu ditampilkan. Field khusus lebih jelas daripada menyisipkan jadwal downtime sementara. `#[serde(default)]` membuat klien lama tetap membaca aturan.

**Alternatives considered:**
- Menyisipkan `DowntimeSchedule` sementara: ditolak karena jadwal berulang per minggu, tanpa waktu berakhir absolut dan tanpa status.
- Menyimpan sesi hanya di Android: ditolak karena orang tua perlu melihat dan menghentikannya dari dashboard, dan pasangan ulang harus konsisten.
- Protokol sinkronisasi baru: ditolak karena aturan per perangkat sudah membawa JSON yang sama.

## 2. Representasi waktu

**Decision:** `FocusSession` menyimpan `started_at_ms`, `ends_at_ms` (waktu dinding), dan `duration_ms`. Ponsel menyimpan juga `started_elapsed_ms` (jam monoton) saat sesi diterima.

**Rationale:** Waktu dinding dapat diubah. Sisa waktu dihitung sebagai nilai terkecil dari sisa waktu dinding dan sisa durasi berdasarkan jam monoton. Mengubah jam maju memperpendek sesi, mengubah jam mundur tidak memperpanjangnya.

**Alternatives considered:**
- Hanya waktu dinding: ditolak karena jam mundur memperpanjang sesi.
- Hanya jam monoton: ditolak karena tidak bertahan setelah reboot.

## 3. Penegakan blokir

**Decision:** Mesin kebijakan mengembalikan `AppAction::Close` dengan alasan baru `Focus` untuk paket yang diblokir sesi. `DeviceOwnerTier` menambahkan paket itu ke daftar penangguhan yang sudah dihitung dari mesin yang sama.

**Rationale:** Satu sumber kebijakan. Tier non-owner tetap memakai aksesibilitas yang sudah ada. Tidak ada jalur blokir kedua yang bisa berbeda hasilnya.

**Alternatives considered:**
- Daftar blokir terpisah di Kotlin: ditolak karena menduplikasi logika kebijakan.
- Memakai `blocked_packages` sementara: ditolak karena menimpa aturan orang tua dan hilang setelah sesi.

## 4. Pengingat lima menit

**Decision:** Layanan latar yang sudah berjalan memeriksa sisa waktu setiap tick. Bila sisa waktu ≤ 5 menit dan pengingat belum dikirim, layanan mengirim satu notifikasi dan menandai `reminder_sent`.

**Rationale:** Tidak perlu scheduler baru. Tanda `reminder_sent` mencegah pengulangan, dan bertahan setelah restart.

**Alternatives considered:**
- WorkManager/AlarmManager: ditolak untuk v1 karena menambah komponen dan jalur uji, padahal tick sudah ada.
- Notifikasi berulang tiap lima menit: ditolak karena mengganggu dan tidak diminta spec.

## 5. Kontrol dashboard

**Decision:** Perintah Tauri `get_focus_session(token)`, `start_focus_session(token, minutes, packages)`, dan `stop_focus_session(token)` yang menulis ke aturan perangkat yang ada. `set_device_rules` tetap jalur umum.

**Rationale:** Form fokus lebih aman daripada menyuruh UI menyusun ulang seluruh JSON aturan. Validasi durasi dan paket terjadi di inti.

**Alternatives considered:**
- UI menyunting JSON aturan langsung: ditolak karena rawan menghapus aturan lain.

## 6. Pengecualian

**Decision:** `always_allowed`, paket telepon darurat, Pengaturan, dan aksesibilitas tidak pernah diblokir sesi.

**Rationale:** Keselamatan anak dan pemulihan perangkat lebih penting daripada fokus. Aturan ini sama dengan downtime.

## 7. Jam perangkat

**Decision:** Device Owner sudah memaksa waktu otomatis. Untuk perangkat non-owner, sisa waktu tetap memakai nilai terkecil dari dua perhitungan.

**Rationale:** Tidak bergantung pada satu konfigurasi perangkat.
