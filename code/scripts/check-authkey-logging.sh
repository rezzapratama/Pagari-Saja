#!/usr/bin/env bash
# Gagal bila ada panggilan log yang memuat auth key di kode Pagari.
# Pemakaian: check-authkey-logging.sh [direktori-yang-dipindai]
set -euo pipefail
root="${1:-$(cd "$(dirname "$0")/../.." && pwd)/code}"
log_call='(Log\.[a-zA-Z]+|log\.[A-Za-z]+|logf?\(|log::|println!|eprintln!|console\.(log|error|warn)|t\.Log)'
key_ref='(authKey|auth_key|remote_authkey|remoteAuthKey|remoteKey)'
hits=$(grep -rnE "$log_call.*$key_ref|$key_ref.*$log_call" "$root" \
	--include='*.kt' --include='*.go' --include='*.rs' --include='*.ts' --include='*.tsx' || true)
if [ -n "$hits" ]; then
	echo "Auth key masuk log:"
	echo "$hits"
	exit 1
fi
echo "OK: tidak ada auth key di panggilan log"
