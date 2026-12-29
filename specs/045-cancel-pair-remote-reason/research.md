# Research: 045 Pembatalan pairing dan alasan kegagalan sesi kamera

## R1. Cara mengetahui "belum pernah menerima status"

- **Decision**: pakai `SyncState.statuses` (kunci token). Pairing dianggap belum berjalan bila token tidak ada di `statuses`.
- **Rationale**: `handle_status` sudah menyimpan status per token. Tidak perlu field baru di state pairing.
- **Alternatives considered**: field `status_received` di `PairedDevice` (ditolak: duplikasi state dan migrasi berkas `paired-devices.json`); jendela waktu saja (ditolak oleh klarifikasi Q3).
- **Lock order**: `handle_status` mengunci sync lalu pairing. Handler pembatalan wajib memakai urutan yang sama (sync dulu, baru pairing) untuk menghindari deadlock.

## R2. Pembatalan lewat jalur TLS yang dipin

- **Decision**: telepon memakai `TlsPinning.applyPinned` dengan sidik dari hasil pairing (`cert_pin`), sama dengan jalur `/release`.
- **Rationale**: pola ini sudah dipakai dan diuji. Pin mencegah pembatalan ke dasbor lain.
- **Alternatives considered**: tanpa pin (ditolak: membuka pembatalan ke server yang menyamar).

## R3. Kanal notifikasi diblokir (channel_blocked)

- **Decision**: `RemoteSessionNotice` memeriksa `NotificationManager.areNotificationsEnabled()` dan importance kanal. Bila aplikasi masih diizinkan tetapi kanal bernilai `IMPORTANCE_NONE`, kirim `channel_blocked`. Selain itu `notifications_off`.
- **Rationale**: sesuai klarifikasi Q1. API ini tersedia sejak minSdk 26.
- **Fungsi murni**: `chooseFailureReason(...)` di `RemoteFailureReason.kt` memilih satu alasan sesuai urutan FR-006 dan diuji tanpa Android (tasks T026, T027). Pemetaan tidak lagi tersebar di `SyncClient`.
- **Alternatives considered**: satu alasan gabungan (ditolak: klarifikasi Q1 memintanya dibedakan).

## R4. Izin kamera (camera_permission_denied)

- **Decision**: di `SyncClient.captureFailure`, bila kind kamera dan `checkSelfPermission(CAMERA)` bukan `PERMISSION_GRANTED`, kirim `camera_permission_denied`. Selain itu `capture_failed`.
- **Rationale**: sesuai klarifikasi Q2. `CameraSnapshot.capture` tetap tidak berubah.

## R5. Kompatibilitas field reason

- **Decision**: `reason: Option<String>` dengan `#[serde(default, skip_serializing_if = "Option::is_none")]`.
- **Rationale**: telepon lama tidak mengirim field, dan JSON tanpa alasan identik dengan sebelumnya. Dasbor lama mengabaikan field tak dikenal karena serde tidak memakai `deny_unknown_fields`.
- **Catatan**: `RemoteFrame` tidak memakai `uniffi::Record`, sehingga binding UniFFI tidak berubah.
