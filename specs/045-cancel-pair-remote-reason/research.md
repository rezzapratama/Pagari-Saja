# Research: 045 Pembatalan pairing dari perangkat anak

## R1. Cara mengetahui "belum pernah menerima status"

- **Decision**: dua sumber dicek. Penanda `status_seen` di `PairedDevice` (tahan restart) dan `SyncState.statuses` (memori). Pembatalan ditolak bila salah satunya menandakan status sudah diterima.
- **Rationale**: penanda di berkas bertahan restart (FR-003). `statuses` tetap dicek sebagai pengaman tambahan, sesuai Assumptions di spec.
- **Alternatives considered**: hanya `statuses` (ditolak: hilang saat restart, celah keamanan). Jendela waktu saja (ditolak oleh klarifikasi Q3).
- **Lock order**: `handle_status` mengunci sync lalu pairing. Handler pembatalan memakai urutan yang sama untuk menghindari deadlock.

## R2. Penanda disimpan dulu, baru diubah di memori

- **Decision**: salin daftar perangkat, set penanda di salinan, simpan ke `paired-devices.json`. Bila berhasil, ganti daftar di memori lalu jawab 200. Bila gagal, memori tidak berubah dan jawabannya 500 `status_not_saved`.
- **Rationale**: keputusan koordinator 2026-12-29 (D3). State lama tetap utuh bila simpan gagal. Perangkat anak tidak menganggap status diterima bila jawabannya gagal, sehingga tidak ada celah pembatalan setelah restart.
- **Alternatives considered**: ubah memori lalu simpan (ditolak: penanda hilang setelah restart bila simpan gagal, dan memori sudah berubah). Hanya mencatat log (ditolak: itulah celah yang ada di kode awal).

## R3. Pembatalan lewat jalur TLS yang dipin

- **Decision**: perangkat anak memakai `TlsPinning.applyPinned` dengan `result.certPin` dari hasil pairing (bukan prefs `cert_pin`, yang belum terisi saat BATAL, H-1), sama dengan jalur `/release`.
- **Rationale**: pola ini sudah dipakai dan diuji. Pin mencegah pembatalan ke dashboard orang tua lain.
- **Alternatives considered**: tanpa pin (ditolak: membuka pembatalan ke server yang menyamar).

## R4. Simpan gagal saat pembatalan

- **Decision**: salinan daftar dibuat sebelum penghapusan. Bila simpan gagal, daftar di memori tidak pernah diubah (salinan dibuang) dan jawabannya 500 `cancel_not_saved`.
- **Rationale**: pembatalan yang tidak tersimpan tidak boleh terlihat berhasil di dashboard orang tua.

## R5. Kompatibilitas

- **Decision**: field baru memakai `#[serde(default)]`. Pairing lama tanpa field tetap terbaca. Perangkat anak lama tidak memanggil `/cancel-pair`.
- **Rationale**: Prinsip X, perubahan aditif.
- **Catatan**: alasan kegagalan kamera (`reason`) tidak ada di spec ini. Itu di spec 046.
