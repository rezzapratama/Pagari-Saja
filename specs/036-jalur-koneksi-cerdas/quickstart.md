# Quickstart: Validasi Jalur Koneksi Cerdas (036)

## Prasyarat
- Repo di cabang `claude/spec-036-redo`.
- Rust toolchain terpasang.

## 1. Uji logika (tanpa perangkat)
```bash
cargo test --manifest-path code/opg-net/Cargo.toml
cargo test --manifest-path code/opg-core/Cargo.toml
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml
```
Hasil yang diharapkan: tes `path_*` dan `pairing_*` dari `tasks.md` hijau.

## 2. Gerbang kualitas
```bash
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check
```

## 3. Uji fisik (wajib untuk SC-005, tidak bisa diganti loopback)
1. Pasangkan perangkat Android fisik dengan dasbor lewat Wi-Fi yang sama.
2. Ulangi pemindaian QR sepuluh kali. Catat `cid` setiap percobaan.
3. Hasil lulus bila sepuluh dari sepuluh berhasil. Catatan disimpan di `local/research`.

Uji fisik ini menunggu diagnosis TCP antar-perangkat selesai.
