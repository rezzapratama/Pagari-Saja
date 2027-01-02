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

## 1b. Uji Android, shim, dan dasbor
```bash
cd code/android-agent && ./gradlew testDebugUnitTest
cd code/remote/tsnetshim && go test -tags ts_omit_logtail ./...
cd code/desktop-dashboard && npm test
```
`hostinfo_android_test.go` (T097) memakai `//go:build android` dan tidak ikut `go test` di host. Jalankan di emulator prototipe `opg_proto_api36` (emulator-5680), bukan emulator AirDroid.

## 2. Gerbang kualitas
```bash
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check
cargo clippy --manifest-path code/opg-net/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/opg-net/Cargo.toml --all -- --check
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all -- --check
cd code/android-agent && ./gradlew assembleDebug
cd code/android-agent && ./gradlew lint
bash code/scripts/check-strings-parity.sh
cd code/desktop-dashboard && npm run build
cd code/remote/tsnetshim && gofmt -l . && go vet -tags ts_omit_logtail ./...
```

## 3. Uji fisik (wajib untuk SC-005, tidak bisa diganti loopback)
1. Pasangkan perangkat Android fisik dengan dasbor lewat Wi-Fi yang sama.
2. Ulangi pemindaian QR sepuluh kali. Catat `cid` setiap percobaan.
3. Hasil lulus bila sepuluh dari sepuluh berhasil. Catatan disimpan di `local/research`.

Uji fisik ini menunggu diagnosis TCP antar-perangkat selesai.
