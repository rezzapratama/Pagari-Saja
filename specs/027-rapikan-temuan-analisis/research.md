# Research: Rapikan Temuan Analisis 022–026

## Bukti per temuan

| Temuan | Keputusan | Bukti |
|---|---|---|
| 022-I1 (HIGH) | Perbaiki dokumen | Build Android memakai `code/android-agent/app/src/main/java/uniffi/opg_core/opg_core.kt` (9.275 baris). Salinan inti 7.297 baris. |
| 026-G1 (HIGH) | Tambah task dan jalankan | Pencarian janji fitur di UI dan dokumen tidak menemukan janji kamera live atau rekam layar. `docs/arsitektur.html` memakai "live view" untuk penampil diagram, bukan kamera. |
| 022-I2 (MEDIUM) | Putuskan presedensi | FR-009 menang saat sesi tiba terlambat. Jam monoton melindungi selama proses hidup. Dicatat di `docs/decisions.md`. |
| 023-G1..G4 (MEDIUM) | Tutup dengan task bukti | `lock.rs` sudah punya uji: `only_the_lock_screen_commands_pass_while_locked`, `wrong_passphrases_lead_to_growing_waits`, `the_wait_is_capped_at_an_hour`, `a_restart_does_not_end_the_wait`, `a_corrupt_lock_file_never_becomes_a_first_run`, `the_file_holds_a_hash_not_the_passphrase`. |
| 024-G1 (MEDIUM) | Tutup dengan task bukti | `AboutActivity.openPrivacy` menyalin tautan dan menampilkan toast saat `ActivityNotFoundException`. |
| 024-G2 (MEDIUM) | Tetapkan sumber tunggal | Sumber: `docs/PRIVACY.md`. URL: `https://github.com/rezzapratama/Pagari-Saja/blob/main/docs/PRIVACY.md` di `config.ts` dan `privacy_url`. README memakai path relatif ke berkas yang sama. |
| 025-G1 (MEDIUM) | Tutup dengan task bukti | `i18n.ts` memakai `Intl.DateTimeFormat(language)`. Uji ada di `i18n.test.ts` baris 50–51. |
| 025-A1 (MEDIUM) | Perbaiki dokumen | SC-004 dinyatakan per platform. |
| 025-I1 (MEDIUM) | Perbaiki dokumen | Judul menjadi "Kelengkapan dan Paritas Bahasa". |
| 026-A1 (MEDIUM) | Perbaiki dokumen | Ambang merujuk `DetectThresholds::flag` di `code/opg-core/src/detect/mod.rs`. |
| 022-G2, 022-U1, 025-G2, 024-G3, 026-G3 | Tunda beralasan | Perilaku sudah ada, atau butuh perangkat atau keputusan produk. Dicatat di `docs/decisions.md` dengan pemicu tinjau. |

## Mengapa tidak mengubah kode

Analisis menilai kelengkapan dokumen dan task, bukan bug kode. Perubahan kode akan mencampur perbaikan dokumen dengan perilaku. Konstitusi VIII melarang pencampuran itu. Beberapa temuan memang menuntut uji baru. Itu dicatat tunda dan dikerjakan terpisah bila diputuskan.
