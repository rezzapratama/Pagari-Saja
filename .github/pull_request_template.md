<!-- Terima kasih atas kontribusimu! Isi bagian di bawah dan hapus baris komentar ini. -->

## Ringkasan

<!-- Apa yang diubah PR ini, dan kenapa? -->

## Issue terkait

<!-- mis. Closes #123 -->

## Jenis perubahan

- [ ] Perbaikan bug
- [ ] Fitur baru
- [ ] Dokumentasi
- [ ] Refactor / perawatan
- [ ] Lainnya:

## Platform terdampak

- [ ] Android
- [ ] iOS
- [ ] Desktop (Windows/macOS/Linux)
- [ ] Inti Rust (opg-core / opg-net)

## Spec dan status gate

<!-- Wajib bila PR mengubah `code/`. Alur SpecKit*: lihat konstitusi, bagian "Alur SpecKit* (Wajib)". -->

Spec: `specs/<nomor>-<fitur>/` (tulis tautan atau jalur)

- [ ] Tidak perlu spec, alasannya: <!-- hanya dokumentasi, CI tanpa efek perilaku, salah ketik, atau jalur `speckit.bug.*` untuk bug kecil tanpa perubahan kontrak -->

Status tahap (centang yang lulus, atau tulis alasan bila dikecualikan maintainer):

- [ ] specify: `spec.md` dan `checklists/requirements.md` ada
- [ ] clarify: tanpa `[NEEDS CLARIFICATION`, stamp clarify terekam lewat perintah guard
- [ ] plan: `plan.md` tanpa placeholder, Constitution Check (Prinsip I–XIII) terisi
- [ ] tasks: `tasks.md` tanpa placeholder, tugas menyebut berkas sasaran
- [ ] analyze: laporan asli `speckit.analyze` 0 temuan CRITICAL dan 0 temuan Ambiguity, stamp analyze terekam
- [ ] implement: semua `checklists/*.md` tercentang oleh peninjau, gerbang Prinsip VI hijau
- [ ] review: tinjauan read-only selesai (tinjauan gagal, dilewati, atau tidak lengkap bukan hasil bersih)
- [ ] Urutan commit: `spec.md`, `plan.md`, `tasks.md` mendahului commit kode pertama fitur

## Cara uji

<!-- Langkah untuk memverifikasi. Sebut perangkat/emulator/OS bila fitur menyentuh izin sistem. -->

## Dampak ke Matriks Kesetaraan Fitur

<!-- Apakah PR ini mengubah status fitur di suatu platform (Selesai/Proses/Terbatas/Tidak mungkin)? Jika ya, jelaskan. Jika tidak, tulis "tidak ada". -->

## Daftar periksa

- [ ] `cargo fmt --check`, `cargo clippy -D warnings`, dan `cargo test` lulus untuk crate yang kusentuh (bila menyentuh Rust).
- [ ] Logika/kripto baru punya test, termasuk kasus gagal.
- [ ] Tidak menanam kunci rahasia (FCM/APNs/service account/auth key).
- [ ] Tidak menambah ketergantungan pada server developer / cloud berbayar.
- [ ] String UI lewat i18n, bukan di-hardcode.
- [ ] Dokumentasi diperbarui bila perlu.
