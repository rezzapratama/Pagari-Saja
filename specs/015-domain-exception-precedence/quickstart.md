# Quickstart: Validasi Presedensi Pengecualian Domain

**Feature**: `015-domain-exception-precedence`

## Prasyarat

- Rust toolchain proyek.
- `JAVA_HOME` menunjuk JBR Android Studio untuk Gradle.
- Opsional: emulator `opg_root_api36` dan dashboard.

## 1. Gerbang format dan lint

```bash
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all -- --check
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings
```

Harapan: bersih.

## 2. Parser dan laporan impor

```bash
cargo test --manifest-path code/opg-core/Cargo.toml filterlist
```

Harapan:
- `@@||contoh.com^` menjadi pengecualian `contoh.com`.
- Bentuk `@@` tidak valid tetap dilewati dengan alasan yang tepat.
- Laporan memisahkan `accepted_exception` dan `skipped.exception`.

## 3. Presedensi dan fail-closed

```bash
cargo test --manifest-path code/opg-core/Cargo.toml policy
```

Harapan:
- Pengecualian mengalahkan daftar impor, daftar blokir, dan kategori.
- `bukancontoh.com` dan `contoh.com.evil.net` tidak terbuka.
- Saat daftar tidak tersedia, host tetap diblokir (FR-011).

## 4. Payload aturan

```bash
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml sync
```

Harapan:
- Payload memuat `excepted_domains` hanya dari langganan aktif.
- Payload lama tanpa kunci itu tetap terbaca.
- Kunci dihilangkan bila kosong.

## 5. Agen Android

```bash
cd code/android-agent
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest
```

Harapan:
- `RulesStore` membaca payload lama dan baru.
- `AppMonitorAccessibilityService` tidak memblokir host yang dikecualikan.
- `WebFilterService` memberi hasil yang sama dengan `PolicyEngine`.

## 6. Opsional: emulator

```bash
emulator -avd opg_root_api36
cd code/desktop-dashboard && npm run tauri dev
```

Impor daftar berisi `@@||contoh.com^`, lalu buka `contoh.com` dan `sub.contoh.com` di browser. Keduanya harus terbuka. `bukancontoh.com` harus tetap diblokir.

## 7. Rollback

```bash
git revert <commit>
cargo test --manifest-path code/opg-core/Cargo.toml
```

Harapan: perilaku lama kembali. Tidak ada migrasi data yang perlu dibatalkan.

## Tabel Bukti

| Kriteria | Langkah |
|----------|---------|
| SC-001 | 3 |
| SC-002 | 2, 3 |
| SC-003 | 2 |
| SC-004 | 2 |
| SC-005 | 1-5 |
