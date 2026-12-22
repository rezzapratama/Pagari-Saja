#!/usr/bin/env bash
# Gagal bila ada panggilan Log yang memuat auth key di agen Android.
# Pemakaian: check-authkey-logging.sh [direktori-yang-dipindai]
set -euo pipefail
root="${1:-$(cd "$(dirname "$0")/../.." && pwd)/code/android-agent/app/src/main}"
hits=$(grep -rnE 'Log\.[a-zA-Z]+\(.*(authKey|remote_authkey)' "$root" --include='*.kt' || true)
if [ -n "$hits" ]; then
	echo "Auth key masuk log:"
	echo "$hits"
	exit 1
fi
echo "OK: tidak ada auth key di panggilan Log"
