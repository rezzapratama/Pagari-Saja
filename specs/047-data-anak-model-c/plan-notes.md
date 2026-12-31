# Catatan untuk plan spec 047

Catatan ini memindahkan nama pustaka dan berkas kode dari `spec.md` supaya spec tetap bebas detail implementasi. Isi di sini dibawa ke tahap plan.

## Pustaka dan kode yang sudah ada (dari analisa kode)

- Kripto yang sudah ada di inti: `x25519-dalek`, `chacha20poly1305`, `hkdf`.
- Penyimpanan sekarang: `opg-core/src/storage/crypto.rs`. Kunci diturunkan dari kunci penyimpanan lokal, yang juga dipegang HP anak. Ini melanggar FR-002 dan FR-003.
- Parameter inti `pairing_secret` (dipakai `Storage::open` di `opg-core/src/storage/mod.rs`) adalah kunci penyimpanan lokal di spec. Di Android, kuncinya dibuat acak per perangkat di `StorageKey.kt` dan dibungkus Android Keystore. Nilainya tidak berasal dari pairing, sehingga nama parameter di inti tidak akurat untuk kode sekarang. Ganti nama di plan.
- Tailscale di aplikasi: pola tsnet dari `.agents/skills/tailscale/references/tsnet.md`. Library tsnet hanya untuk Go.
- Shim Go yang sudah ada di Android: `RemoteNode.kt`.
- Repo acuan Tailscale Android: `tailscale/tailscale-android`, commit `a160125`. Kode yang disalin wajib menyertakan lisensi BSD-3-Clause dan asal-usulnya.
- Kode kunci Tailscale yang ditolak: `key_rejected` (sesuai kontrak di spec 036).

## Hal untuk plan

- Tentukan format kunci data baru dan cara memigrasikan atau menghapus penyimpanan lama (FR-011).
- Tentukan cara panduan pembuatan kunci (FR-017) dicocokkan dengan dokumentasi resmi Tailscale.
