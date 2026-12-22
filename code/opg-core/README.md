# opg-core

Inti bersama **Pagari Saja**. Logika non-OS ditulis & diuji
sekali di Rust, dipakai semua platform via UniFFI (Kotlin/Swift) dan sebagai crate
langsung oleh desktop (Tauri).

## Isi
- `crypto` dan `pairing` (termasuk QR) menyediakan kripto E2E dan pemasangan perangkat.
- `policy` dan `session` mengevaluasi serta menegakkan aturan.
- `storage`, `events`, `report`, dan `audit` menyimpan data dan laporan.
- `webfilter`, `location`, `media`, `permission`, `guardian`, `roles`, `detect`, dan `wire` melengkapi fitur agen.
- Binding Kotlin dan Swift tergenerate dari library lewat UniFFI.

## Uji
```bash
cargo test
```

## Generate binding Kotlin
```bash
cargo build
cargo run --bin uniffi-bindgen -- generate \
  --library target/debug/libopg_core.so --language kotlin --out-dir bindings/kotlin
```
(Swift: `--language swift`.) Di macOS nama library adalah
`target/debug/libopg_core.dylib`, bukan `.so`.

## Bangun `.so` Android

Jalankan `code/android-agent/scripts/build-native.sh` dengan `ANDROID_NDK_HOME`
diset. Skrip membangun ketiga ABI lalu menyalin hasilnya ke `jniLibs/<abi>/`.

Untuk satu ABI secara manual:

```bash
NDK="$HOME/Library/Android/sdk/android-ndk-r27c"
TC="$NDK/toolchains/llvm/prebuilt/darwin-x86_64"
CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$TC/bin/aarch64-linux-android26-clang" \
  cargo build --release --target aarch64-linux-android
# armv7-linux-androideabi -> armv7a-linux-androideabi26-clang
# x86_64-linux-android   -> x86_64-linux-android26-clang
cp target/<triple>/release/libopg_core.so \
  ../android-agent/app/src/main/jniLibs/<abi>/libopg_core.so
```

Jalankan ulang setiap simbol UniFFI berubah, bersama regenerasi binding.

## Catatan latch downtime

`PolicyEngine` menyimpan `until_elapsed_ms` saat downtime aktif. Latch membuat blokir bertahan walaupun jam lokal mundur keluar jadwal. Latch hilang saat waktu monotonik melewati batas atau aturan baru berhasil diganti.
