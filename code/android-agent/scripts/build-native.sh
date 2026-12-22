#!/usr/bin/env bash
# Bangun libopg_core.so untuk setiap ABI Android dari code/opg-core.
# Pemakaian: ANDROID_NDK_HOME=/path/ke/ndk scripts/build-native.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
NDK="${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME ke direktori NDK Android}"

case "$(uname -s)-$(uname -m)" in
Darwin-*) HOST="darwin-x86_64" ;;
Linux-x86_64) HOST="linux-x86_64" ;;
*)
	echo "Host tidak didukung: $(uname -s) $(uname -m)" >&2
	exit 2
	;;
esac

TC="$NDK/toolchains/llvm/prebuilt/$HOST"
MANIFEST="$ROOT/code/opg-core/Cargo.toml"
LIBS="$ROOT/code/android-agent/app/src/main/jniLibs"

build() {
	local target=$1 abi=$2 clang=$3
	local env_target=${target//-/_}
	local cargo_target
	cargo_target=$(echo "$target" | tr 'a-z-' 'A-Z_')
	mkdir -p "$LIBS/$abi"
	env "CC_$env_target=$TC/bin/$clang" \
		"AR_$env_target=$TC/bin/llvm-ar" \
		"CARGO_TARGET_${cargo_target}_LINKER=$TC/bin/$clang" \
		cargo build --manifest-path "$MANIFEST" --release --target "$target"
	cp "$ROOT/code/opg-core/target/$target/release/libopg_core.so" "$LIBS/$abi/libopg_core.so"
}

build aarch64-linux-android arm64-v8a aarch64-linux-android26-clang
build armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi26-clang
build x86_64-linux-android x86_64 x86_64-linux-android26-clang
