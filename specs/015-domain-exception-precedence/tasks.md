# Tasks: Presedensi Pengecualian Domain (015)

**Input**: Design documents from `specs/015-domain-exception-precedence/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/rules-payload.md, quickstart.md

**Tests**: Konstitusi VI mewajibkan uji untuk logika inti. Setiap perubahan parser dan matcher disertai uji.

**Organization**: Tugas dikelompokkan menurut user story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Bisa paralel (berkas berbeda, tanpa dependensi)
- **[Story]**: US1 sampai US3
- Setiap tugas menyebut path yang tepat

## Path Conventions

- Inti Rust: `code/opg-core/src/`
- Dashboard Rust: `code/desktop-dashboard/src-tauri/src/`
- Dashboard TS: `code/desktop-dashboard/src/`
- Android: `code/android-agent/app/src/main/java/org/openparentalguard/agent/`

---

## Phase 1: Setup

- [x] T001 Jalankan gerbang baseline: `cargo test` di `code/opg-core` dan `code/desktop-dashboard/src-tauri`, `./gradlew testDebugUnitTest` di `code/android-agent`, dan `npm test` di `code/desktop-dashboard`. Catat hasil di `local/ai/memory/status.md`.
- [x] T002 Commit spec, plan, research, data-model, contracts, quickstart, dan tasks 015 di cabang `015-domain-exception-precedence`.

---

## Phase 2: Foundational (Blocking Prerequisites)

- [x] T003 Tambah `exceptions: Vec<String>` dan `accepted_exception: u32` dengan `#[serde(default)]` di `code/opg-core/src/webfilter/filterlist.rs`.
- [x] T004 Tambah `excepted_domains: Vec<String>` dengan `#[serde(default)]` di `FamilyRules` (`code/opg-core/src/policy/model.rs`) dan daftarkan kuncinya di `code/opg-core/src/policy/parse.rs`.
- [x] T005 Tambah `excepted_domains` dengan `#[serde(default, skip_serializing_if = "Vec::is_empty")]` pada payload aturan di `code/desktop-dashboard/src-tauri/src/sync.rs`.
- [x] T006 Tambah `exceptedDomains` dengan nilai default kosong di `code/android-agent/app/src/main/java/org/openparentalguard/agent/sync/RulesStore.kt`.

---

## Phase 3: User Story 1 - Pengecualian membuka domain (P1)

**Goal**: Baris `@@` valid disimpan dan menang atas semua blokir, kecuali saat daftar tidak tersedia.

**Independent Test**: Impor daftar dengan blokir dan pengecualian untuk domain yang sama. Evaluasi domain itu. Hasilnya tidak diblokir.

### Tests

- [x] T007 [P] [US1] Tulis tabel uji `parse_line` di `code/opg-core/src/webfilter/filterlist.rs`: `@@||contoh.com^` menjadi `Exception("contoh.com")`; `@@`, `@@/x/`, `@@||a.com^$x`, dan `@@##.ad` tetap `Skip` dengan alasan masing-masing.
- [x] T008 [P] [US1] Tulis uji presedensi di `code/opg-core/src/policy/mod.rs`: pengecualian mengalahkan daftar impor, daftar blokir, dan kategori; `check_domain_with_list(host, false)` tetap diblokir.

### Implementation

- [x] T009 [US1] Tambah `LineOutcome::Exception(String)` dan parse awalan `@@` di `code/opg-core/src/webfilter/filterlist.rs`.
- [x] T010 [US1] Tambah `excepted` pada `DomainMatcher` di `code/opg-core/src/policy/matcher.rs` dan presedensi di `PolicyEngine::check_domain_with_list` (`code/opg-core/src/policy/mod.rs`). Kembalikan kategori `exception`.
- [x] T011 [US1] Tambah `effective_exceptions()` yang hanya memakai langganan aktif, lalu isi payload di `code/desktop-dashboard/src-tauri/src/sync.rs`.
- [x] T012 [US1] Diverifikasi: `AppMonitorAccessibilityService.kt` sudah memakai `PolicyEngine.checkDomain`, jadi tidak perlu ekspor UniFFI baru. (Semula: tambah `domain_excepted`.)
- [x] T013 [US1] Tambah uji JVM di `code/android-agent/app/src/test/`: `RulesStore` membaca payload lama tanpa kunci dan payload baru; host yang dikecualikan tidak diblokir.
- [x] T014 [US1] Jalankan `cargo test` di `code/opg-core`, `cargo test` di crate desktop, dan `./gradlew testDebugUnitTest`. Perbaiki sampai hijau.

**Checkpoint**: US1 selesai saat T007, T008, T013 lulus dan uji T014 hijau.

---

## Phase 4: User Story 2 - Laporan impor jujur (P2)

**Goal**: Baris `@@` valid dihitung sebagai pengecualian, bukan baris dilewati.

**Independent Test**: Impor daftar dengan 3 baris `@@` valid. Laporan menunjukkan 3 pengecualian.

### Tests

- [x] T015 [P] [US2] Tulis uji laporan di `code/opg-core/src/webfilter/filterlist.rs`: 3 baris `@@` valid menjadi `accepted_exception = 3` dan `skipped.exception = 0`; 1 baris `@@` tidak valid menjadi `skipped.exception = 1`.

### Implementation

- [x] T016 [US2] Hitung `accepted_exception` dan kumpulkan `exceptions` saat impor di `code/opg-core/src/webfilter/filterlist.rs`.
- [x] T017 [US2] Sesuaikan interface TypeScript di `code/desktop-dashboard/src/main.ts` hanya bila field laporan ditampilkan. Jangan tambah UI baru.
- [x] T018 [US2] Verifikasi dengan `cargo test` di `code/opg-core` dan `npm test` di `code/desktop-dashboard`.

**Checkpoint**: US2 selesai saat T015 dan T018 lulus.

---

## Phase 5: User Story 3 - Pencocokan tidak melebar (P2)

**Goal**: Pengecualian hanya berlaku untuk host yang cocok pada batas label.

**Independent Test**: Dengan `@@||contoh.com^`, host `bukancontoh.com` dan `contoh.com.evil.net` tidak terbuka.

### Tests

- [x] T019 [P] [US3] Tulis tabel uji batas di `code/opg-core/src/policy/matcher.rs`: `contoh.com` dan `sub.contoh.com` cocok; `bukancontoh.com`, `contoh.com.evil.net`, dan `contoh.co` tidak cocok.
- [x] T020 [P] [US3] Tulis uji konsistensi jalur di `code/android-agent/app/src/test/`: host yang sama memberi hasil sama untuk `PolicyEngine` dan pemeriksaan aksesibilitas.

### Implementation

- [x] T021 [US3] Perbaiki pencocokan pengecualian di `code/opg-core/src/policy/matcher.rs` bila T019 gagal. Jangan ubah logika pencocokan blokir.
- [x] T022 [US3] Pastikan `AppMonitorAccessibilityService.kt` dan `WebFilterService.kt` memakai hasil Rust yang sama. Perbaiki hanya shim bila T020 gagal.

**Checkpoint**: US3 selesai saat T019 dan T020 lulus.

---

## Phase 6: Polish & Cross-Cutting

- [x] T023 Perbarui `docs/filter-import.md` (baris `@@` kini diterima sebagai pengecualian) dan `docs/decisions.md` (presedensi penuh plus risiko membuka domain yang diblokir orang tua).
- [x] T024 Jalankan semua gerbang: `cargo fmt --check`, `cargo clippy --all-targets -- -D warnings`, `cargo test` di kedua crate, `npm test`, dan `./gradlew testDebugUnitTest`.
- [x] T025 Jalankan skenario `specs/015-domain-exception-precedence/quickstart.md` dan cocokkan tabel bukti SC-001 sampai SC-005.
- [x] T026 Perbarui `local/ai/memory/status.md` dan `local/ai/memory/FACTS.md`.
- [x] T027 Commit perubahan lalu buka PR yang menautkan `specs/015-domain-exception-precedence/spec.md`.

---

## Dependencies

```text
T001 → T002 → T003 → T004 → T005 → T006
T006 → T007 → T009 → T010 → T011 → T012 → T013 → T014
T008 ditulis bersama T007, diverifikasi di T014
T014 → T015 → T016 → T017 → T018
T014 → T019 → T021
T014 → T020 → T022
T018, T022 → T023 → T024 → T025 → T026 → T027
```

- US1 adalah prasyarat teknis US2 dan US3.
- US2 dan US3 bisa berjalan paralel setelah US1.

## Parallel Execution Examples

```text
# Setelah T006:
T007 (uji parser) || T008 (uji presedensi)

# Setelah T014:
T015 (uji laporan) || T019 (uji batas) || T020 (uji konsistensi jalur)
```

## Implementation Strategy

1. **MVP**: US1. Pengecualian diterapkan dan fail-closed dipertahankan.
2. **P2**: US2 dan US3. Laporan jujur dan pencocokan aman.
3. **Polish**: dokumentasi, gerbang penuh, PR.

## Format Validation

Semua tugas memakai format `- [ ] TNNN [P?] [US?] Deskripsi dengan path`.

## Phase 7: Convergence

- [ ] T028 [P] Tegakkan FR-011 untuk teks yang tidak bisa dinormalisasi: saat daftar filter tidak tersedia, blokir semua kecuali koneksi IP literal (edge case 005), jangan kembalikan keputusan "tidak diblokir" apa adanya, di `code/opg-core/src/policy/mod.rs` per FR-011 (partial)
