# Implementation Checklist — Feature 035 Menu Icon & Motion

**Tanggal**: 2026-12-28

## Status verifikasi

| Item | Status | Bukti |
|---|---|---|
| T001 baseline JVM tests | PASS | `files=31 tests=186 failures=0 errors=0 skipped=0` sebelum implementasi |
| T044 test JVM final | PASS | `./gradlew testDebugUnitTest --console=plain` → `files=34 tests=201 failures=0 errors=0 skipped=0` |
| SC-005 respons visual ≤ 100 ms | PARTIAL | Immediate action dieksekusi sinkron dalam uji JVM; pengukuran frame-visible (click-to-draw) belum ada dan diverifikasi manual |
| T044 assembleDebug | PASS | `./gradlew assembleDebug --console=plain` → `BUILD SUCCESSFUL` |
| T044 string parity | PASS | `bash ../scripts/check-strings-parity.sh` → `OK: semua bahasa memuat kunci yang sama` |
| T045 install APK API 37 | PASS | `adb install -r app-debug.apk` → `Success` |
| T045 uji instrumen terarah | PASS | `MenuIconTest`, `SkeletonScreenTest`, `PermissionActivityTest`, `ReportActivityTest`, `BlockActivityAccessibilityTest`, `MainActivityStateTest` → 30 tests, 0 gagal (setelah perbaikan review dan temuan analyze) |
| T045 screenshot terang | PASS | `screenshots/main-light.png` |
| T045 screenshot gelap | PASS | `screenshots/main-dark.png` |
| T045 screenshot tablet | PASS | `screenshots/main-tablet.png` (override `wm size 1600x2560`, `density 240`) |
| Perangkat fisik vivo, Tecno, tablet nyata | BLOCKED | Tidak tersedia di lingkungan ini; bukti emulator API 37 tidak membuktikan perilaku API 26/28 |
| TalkBack manual | BLOCKED | Belum diuji dengan TalkBack aktif; contentDescription & fallback diverifikasi lewat test |
| `./gradlew lint` | PASS | `JAVA_HOME=/tmp/jdk17/Contents/Home ./gradlew lint` dengan Temurin 17.0.21.1 → `BUILD SUCCESSFUL` (hanya peringatan deprecation lama). CI GitHub belum dijalankan. |

## Catatan review `after_implement`

- Review dijalankan oleh subagent `coderabbit-reviewer`; hasil berupa **manual fallback** karena CLI CodeRabbit tidak dapat dijalankan (shell ditolak di subagent). Bukan hasil CodeRabbit resmi dan bukan klaim clean review.
- Temuan Major yang diperbaiki:
  - `ReportActivity`: skeleton dipisah ke `skeletonBox` sendiri; diagnostik dimuat di latar belakang lalu konten/error ditampilkan; `skeletonBox` dihentikan saat selesai/destroy.
  - `PagariSkeleton`: animator shimmer disimpan dan dibatalkan pada `hide()`/detach; timeout dapat dibatalkan.
  - `PagariOptimistic`: `fail()` menjalankan rollback, membersihkan callback, kembali ke `IDLE`, dan mempertahankan pesan kesalahan.
  - SOS: percobaan ulang setelah izin SMS memulai optimistic action baru; pesan error ditampilkan lewat Toast.
  - `BlockActivity`: pesan error ditampilkan saat rollback.
  - `PermissionActivity`: label tombol dipulihkan pada `onConfirmed`.
  - `PagariViews.toolbar`: animasi exit dipakai sebelum `finish()`.
  - Conflict handler dipakai di `MainActivity` saat ringkasan izin berubah; pesan dialog dipindah ke string resource 3 locale.
- Minor yang diperbaiki: interpolator fade menjadi decelerate; ikon baris perangkat memakai `ic_perm_comms`, `ic_perm_calls`, `ic_perm_media`; ikon SOS dekoratif; test optimistic diperbarui; nama test drawable dan typo spec diperbaiki.
- Minor yang ditunda: uji langsung `exitContent()` dengan pengaturan kurangi animasi belum ditambahkan (reduced-motion diuji lewat `PagariMotion.animatedDuration`); verifikasi TalkBack manual dan perangkat fisik tetap BLOCKED.

## Catatan cakupan

- Ikon menu: 25 drawable XML baru (10 menu + 8 izin inti + 3 izin perangkat + 4 tentang), termasuk `ic_menu_generic.xml`. Path diambil dari Iconify (set Lucide, lisensi ISC), diubah ke VectorDrawable stroke 24 dp.
- Token warna terkunci dan `ic_pagari_symbol` tidak diubah. Warna status ikon ditambahkan sebagai token baru (`pagari_icon_active`, `pagari_icon_rejected`, `pagari_icon_inactive`) di `values` dan `values-night`.
- Inti Rust, protokol, data pengguna, dan dashboard Tauri tidak disentuh.
- Skeleton: `PagariSkeleton` dipakai di `ReportActivity` (area diagnostik). T023 diarahkan ke permukaan pemuatan yang ada sesuai keputusan analisis F1; `SyncForegroundService` tidak diubah.
- Skeleton juga dipakai di ringkasan izin `MainActivity` (2 baris, batas 5 detik) sesuai R-012.
- Optimistic UI: helper `PagariOptimistic` + integrasi pada SOS `MainActivity`, tombol next `PermissionActivity`, dan permintaan pengecualian `BlockActivity`.
- Motion: `PagariMotion` dengan ease-out, durasi ≤ 300 ms, `animationsEnabled()` guard, `navigateSlideDebounced`, serta animasi XML fade/slide.
- `PermissionStatus` hanya memiliki `ACTIVE`, `INACTIVE`, `UNSUPPORTED`; pemetaan memakai `statusTintRes`.


## Tindak lanjut temuan /speckit-analyze

- G1/I1/D1/U1/I3/I4/I5/I6/I7: spec, plan, data-model, research, dan tasks diselaraskan (semantik status ACTIVE/INACTIVE/UNSUPPORTED, jumlah ikon 25, sumber Lucide/ISC, cakupan skeleton 2 layar, format jumlah baris skeleton, path plan, JDK 17, T002 diperjelas).
- G2: `PagariMotion.animatedDuration` ditambah dan diuji JVM untuk kurangi animasi; `enterContent`/`exitContent` memakai durasi tersebut.
- I2: `navigateSlide` dipakai untuk navigasi maju di `MainActivity` dan kembali di toolbar; animasi scale XML mati dan `emphasizedDecelerate` dihapus.
- G3: `PagariSkeleton.withTimeout` dipakai di `ReportActivity` dan ringkasan izin `MainActivity`.
- G4: uji fallback `contentDescription` dan ikon dekoratif ditambah di `MenuIconTest`.
- G5: animasi exit dipakai pada tombol kembali utama dan `BlockActivity` (tombol beranda dan back).

- V2: bukti waktu visual ≤ 100 ms dibatasi pada uji sinkron `OptimisticUiStateTest.kt`; pengukuran frame-visible ditandai PARTIAL dan verifikasi manual ada di quickstart.
