#!/usr/bin/env bash
# Membandingkan kunci strings.xml antar bahasa.
# Pemakaian: check-strings-parity.sh [direktori-res]
set -euo pipefail
res="${1:-$(cd "$(dirname "$0")/../.." && pwd)/code/android-agent/app/src/main/res}"
[ -d "$res" ] || {
	echo "direktori resource tidak ada: $res" >&2; exit 2
}
base="$res/values/strings.xml"
[ -f "$base" ] || {
	echo "berkas dasar tidak ada: $base" >&2; exit 2
}

keys() {
	grep -oE '<string name="[^"]+"[^>]*>' "$1" |
		grep -v 'translatable="false"' |
		sed -E 's/.*name="([^"]+)".*/\1/' | sort -u
}

status=0
for file in "$res"/values-*/strings.xml; do
	[ -f "$file" ] || continue
	locale=$(basename "$(dirname "$file")")
	missing=$(comm -23 <(keys "$base") <(keys "$file"))
	extra=$(comm -13 <(keys "$base") <(keys "$file"))
	if [ -n "$missing" ]; then
		echo "$locale kurang:"
		echo "$missing"
		status=1
	fi
	if [ -n "$extra" ]; then
		echo "$locale ekstra (tidak ada di dasar):"
		echo "$extra"
		status=1
	fi
done
if [ "$status" -eq 0 ]; then
	echo "OK: semua bahasa memuat kunci yang sama"
fi
exit "$status"
