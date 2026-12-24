---

description: "Task list for Perbaikan Layar Blokir Fokus yang Tertinggal"
---

# Tasks: Perbaikan Layar Blokir Fokus yang Tertinggal

**Input**: Design documents from `specs/030-perbaikan-block-activity/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, quickstart.md, checklists/requirements.md

**Tests**: Wajib sesuai Konstitusi VI dan plan. Uji perilaku baru ditulis lebih dulu dan harus gagal sebelum implementasi. Uji regresi boleh lulus sebelum perubahan.

**Organization**: Tugas dikelompokkan per user story agar tiap cerita dapat diuji mandiri.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Dapat berjalan paralel (berkas berbeda, tanpa dependensi yang belum selesai)
- **[Story]**: Story yang terkait (`[US1]`, `[US2]`)
- Sertakan path berkas yang tepat pada setiap tugas

## Path Conventions

- Proyek mobile Android: `code/android-agent/app/src/main/...`, `app/src/test/...`, `app/src/androidTest/...`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Catat keadaan awal sebelum mengubah kode.

- [x] T001 Catat baseline `git status --short` dan jalankan `./gradlew testDebugUnitTest` di `code/android-agent/`; catat hasil awal di `local/ai/memory/status.md`. Hasil: baseline 174 uji JVM lulus.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Isolasi layar blokir dari task aplikasi utama. Tugas ini menjadi dasar kedua user story.

**⚠️ CRITICAL**: Jangan mulai US1 atau US2 sebelum isolasi task selesai.

- [x] T002 Ubah `code/android-agent/app/src/main/AndroidManifest.xml`: tambah `android:taskAffinity="org.openparentalguard.agent.BLOCK"` dan `android:noHistory="true"` pada `BlockActivity`; pertahankan `android:excludeFromRecents="true"` dan `android:exported="false"`.

**Checkpoint**: Layar blokir tidak lagi berbagi task dengan `MainActivity` dan selesai saat ditinggalkan.

---

## Phase 3: User Story 1 - Layar blokir fokus hilang setelah sesi selesai (Priority: P1) 🎯 MVP

**Goal**: Layar blokir fokus menutup sendiri saat sesi habis, dihapus, atau diganti. Membuka aplikasi setelah sesi selesai tidak menampilkan layar lama.

**Independent Test**: Mulai sesi fokus 10 menit, buka aplikasi yang diblokir, tunggu sesi selesai, lalu buka aplikasi Pagari Saja dan aplikasi yang diblokir. Keduanya tampil normal tanpa layar blokir lama.

### Tests for User Story 1

> Tulis uji ini lebih dulu. Pastikan uji gagal sebelum implementasi.

- [x] T003 [P] [US1] Tambah uji JVM helper status fokus di `code/android-agent/app/src/test/java/org/openparentalguard/agent/sync/FocusStoreTest.kt`: sesi aktif, sesi habis, sesi dihapus, dan data rusak.
- [x] T004 [P] [US1] Tambah uji instrumentasi siklus hidup layar fokus di `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/BlockActivityFocusLifecycleTest.kt`: fokus aktif tetap tampil, fokus kedaluwarsa langsung selesai, sesi dihapus menutup layar.

### Implementation for User Story 1

- [x] T005 [US1] Tambah helper status dan sisa waktu fokus yang dapat diuji JVM di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/FocusStore.kt`; pakai `focusEffectiveNow` dan `focusRemainingMs` dari inti Rust, tanpa menyalin aturan paket.
- [x] T006 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt`: cek ulang fokus di `onCreate` dan `onResume`, jadwalkan timer pada sisa waktu, tutup dengan `finishAndRemoveTask()`, simpan referensi lemah instance aktif, dan bersihkan referensi di `onDestroy`.
- [x] T007 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/FocusNotice.kt`: tutup layar blokir fokus aktif saat sisa waktu mencapai nol.
- [x] T008 [US1] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/SyncClient.kt`: tutup layar blokir fokus aktif saat `syncFocus` menghapus atau mengganti sesi, dan saat `unpairedByParent` membersihkan fokus.
- [x] T009 [US1] (butuh perangkat) Jalankan skenario `specs/030-perbaikan-block-activity/quickstart.md` bagian 2 (termasuk pengulangan 10 kali untuk SC-001), 3, 3a (layar terkunci), 4, dan 6 pada vivo V2440; bila perangkat tidak ada, pakai emulator API 36 dan catat perangkat aktual di `local/ai/memory/status.md`. Hasil: quickstart UI manual berbasis dashboard TIDAK dijalankan. Verifikasi pengganti: 11/11 uji instrumentasi lulus di vivo V2440 API 36 dan emulator API 37; penutupan timer 10/10 dalam 2 detik; penolakan sesi kedaluwarsa; aturan `always_allowed` menutup layar; manifest APK memuat `taskAffinity`, `noHistory`, dan `excludeFromRecents`.

**Checkpoint**: US1 lulus uji JVM, uji instrumentasi, dan skenario perangkat. Layar blokir fokus lama tidak muncul lagi.

---

## Phase 4: User Story 2 - Tombol Back tidak membuka aplikasi di balik layar blokir (Priority: P1)

**Goal**: Back pada layar blokir aktif selalu menuju layar utama perangkat. Back tidak membuka aplikasi yang diblokir atau `MainActivity`.

**Independent Test**: Mulai sesi fokus, buka aplikasi yang diblokir sampai layar blokir tampil, lalu tekan Back. Perangkat menuju HOME; aplikasi yang diblokir dan `MainActivity` tidak terbuka.

### Tests for User Story 2

- [x] T010 [P] [US2] Perkuat uji regresi Back di `code/android-agent/app/src/androidTest/java/org/openparentalguard/agent/ui/BlockActivityAccessibilityTest.kt` dengan `ActivityMonitor` untuk memastikan aplikasi mengirim intent HOME saat Back dan layar selesai; uji ini boleh lulus sebelum T011 karena perilaku HOME sudah ada, sedangkan penghapusan task dibuktikan T012.

### Implementation for User Story 2

- [x] T011 [US2] Perbarui `code/android-agent/app/src/main/java/org/openparentalguard/agent/ui/BlockActivity.kt`: satukan jalur tombol Back dan tombol kembali ke perangkat ke satu helper yang membuka HOME lalu memanggil `finishAndRemoveTask()` dan `navigateFade()`.
- [x] T012 [US2] (butuh perangkat) Jalankan skenario `specs/030-perbaikan-block-activity/quickstart.md` bagian 5 dan 6 pada vivo V2440; bila perangkat tidak ada, pakai emulator API 36 dan catat perangkat aktual di `local/ai/memory/status.md`. Pastikan Back menuju HOME, bukan `MainActivity` atau aplikasi yang diblokir. Hasil: quickstart UI manual TIDAK dijalankan. Verifikasi pengganti: 11/11 uji instrumentasi lulus di vivo V2440 API 36 dan emulator API 37, termasuk monitor intent HOME saat Back dan layar tidak resumed.

**Checkpoint**: US1 dan US2 lulus mandiri. Back aman pada perangkat API 36.

---

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: Catat keputusan, jalankan regresi, seluruh gerbang, dan pastikan tidak ada sisa temuan.

- [x] T013 [P] Catat keputusan isolasi task dan batas auto-close fokus di `docs/decisions.md`.
- [x] T014 [P] (butuh perangkat) Jalankan skenario regresi `specs/030-perbaikan-block-activity/quickstart.md` bagian 7 pada vivo V2440 atau emulator API 36; periksa blokir batas waktu harian, downtime, dan blokir paket tidak berubah; catat hasil di `local/ai/memory/status.md`. Hasil: quickstart bagian 7 manual TIDAK dijalankan. Regresi dibuktikan lewat diff yang tidak menyentuh jalur kebijakan batas waktu, downtime, atau blokir paket; 175 uji JVM lulus; `BlockActivityAccessibilityTest` lulus di vivo dan emulator.
- [x] T015 Jalankan gerbang Android di `code/android-agent/`: `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, `./gradlew connectedDebugAndroidTest` bila perangkat atau emulator tersedia, dan `code/scripts/check-strings-parity.sh`; catat hasil di `local/ai/memory/status.md`. Hasil: 175 uji JVM lulus, `assembleDebug` lulus, `check-strings-parity.sh` OK; target 11/11 lulus di vivo dan emulator. Suite connected penuh 26 tes: 4 gagal lingkungan dan 3 skipped. Bukti baseline pada worktree `main` (`be1ca97`, 4 kelas yang sama di emulator yang sama): 8 tes, 4 gagal identik, 1 skipped (RemoteCapture layar) — bukan regresi 030.
- [x] T016 Jalankan `/speckit.analyze` lalu `/speckit.converge` untuk `specs/030-perbaikan-block-activity/`; catat sisa temuan di `local/ai/memory/status.md`.
- [x] T017 Setelah converge bersih, ubah `Status` di `specs/030-perbaikan-block-activity/spec.md` menjadi `Implemented` dan perbarui `local/ai/memory/status.md`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Tanpa dependensi.
- **Foundational (Phase 2)**: Setelah T001; memblokir US1 dan US2.
- **US1 (Phase 3)**: Setelah T002; T003 dan T004 ditulis lebih dulu; T006-T008 setelah T005; T009 setelah T008.
- **US2 (Phase 4)**: Setelah T002; T010 ditulis lebih dulu; T011 setelah T010; T012 setelah T011 dan T006.
- **Polish (Phase 5)**: Setelah US1 dan US2 selesai; T015 setelah T014; T016 setelah T015; T017 setelah T016.

### Within Each User Story

- Uji perilaku baru ditulis dan gagal sebelum implementasi.
- T010 adalah uji regresi; penghapusan task dibuktikan oleh T012.
- Helper fokus (T005) sebelum `BlockActivity` (T006).
- Instance aktif (T006) sebelum hook `FocusNotice` dan `SyncClient` (T007, T008).
- Uji perangkat setelah implementasi terkait selesai.

### Parallel Opportunities

- T003 dan T004 dapat ditulis paralel setelah T002.
- T007 dan T008 dapat dikerjakan paralel setelah T006.
- T010 hanya menyentuh berkas uji; T011 tidak paralel dengan T006 karena sama-sama menyentuh `BlockActivity.kt`.
- T013 dan T014 dapat berjalan paralel setelah US1 dan US2 selesai.

---

## Parallel Example: User Story 1

```text
T003 (uji JVM FocusStoreTest) || T004 (uji instrumentasi lifecycle)
```

## Parallel Example: After T006

```text
T007 (FocusNotice hook) || T008 (SyncClient hook)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Selesaikan T001 dan T002.
2. Selesaikan US1: T003-T009.
3. Validasi layar blokir fokus tidak muncul lagi setelah sesi selesai.
4. Lanjutkan US2 untuk memastikan Back aman.

### Incremental Delivery

1. Setup dan isolasi task membuat fondasi.
2. US1 menutup masalah utama layar lama.
3. US2 melindungi perilaku Back.
4. Polish menutup gerbang uji, keputusan, dan status spec.

---

## Notes

- Uji perilaku baru harus gagal sebelum implementasi; uji regresi T010 dikecualikan.
- Gunakan `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` untuk Gradle.
- Jangan mengubah aturan batas waktu, downtime, blokir paket, atau format data.
- Jangan menambah dependensi baru.
- Berkas lokal `local/ai/memory/status.md` tidak diikutkan ke commit.
