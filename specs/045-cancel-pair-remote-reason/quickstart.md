# Quickstart: validasi 045

## Prasyarat

- Dashboard orang tua desktop dan perangkat anak Android: emulator Android untuk uji wajib, perangkat fisik hanya untuk bagian yang ditandai menunggu.
- Repo di cabang `claude/spec-045-ulang` (dari `origin/main` `6ddc0fe`).

## 1. Uji Rust (desktop)

```bash
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --lib
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all -- --check
```

Yang diharapkan: semua lulus, termasuk tes `cancel_*`, `handle_status_saves_the_marker_before_it_changes_memory`, `status_marker_survives_restart` (T006), dan `status_seen_refuses_cancel_after_restart` (T045b).

## 1b. Uji opg-core

```bash
cargo test --manifest-path code/opg-core/Cargo.toml
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check
```

## 2. Uji Android

```bash
cd code/android-agent && ./gradlew testDebugUnitTest assembleDebug
```

Yang diharapkan: `CancelPairingTest` lulus, termasuk `cancelFailureIsRecordedInLastErrorStore`.

## 3. Uji pembatalan di emulator (wajib sebelum merge)

Pakai emulator Android dan dashboard desktop di mesin yang sama. Dari emulator, alamat mesin host adalah `10.0.2.2`. Bila kamera emulator tidak bisa memindai QR, pasangkan dengan kode. Alamat `10.0.2.2` adalah NAT emulator, bukan LAN. Uji ini tidak menguji jalur LAN nyata. Untuk LAN, pasangkan HP fisik ke alamat LAN dashboard di subnet yang sama (I8, 2027-01-02).

```bash
cd code/android-agent && ./gradlew connectedDebugAndroidTest
```

1. Pasangkan perangkat anak di emulator, lalu tekan BATAL pada dialog konfirmasi.
2. Di dashboard orang tua, perangkat harus hilang dari daftar.
1b. Pasangkan perangkat anak lagi, lalu tutup dialog tanpa memilih (tombol kembali atau tutup aktivitas). Tidak boleh ada permintaan `/cancel-pair` (tidak ada baris pembatalan di log dashboard), pairing tetap ada, dan pesan "Pairing masih ada di dashboard orang tua. Lepas lewat aplikasi orang tua bila tidak diinginkan." tampil. Ini memverifikasi cabang `isFinishing` di `MainActivity`.
3. Ulangi dengan pairing yang sudah menerima status: pembatalan harus ditolak dan perangkat tetap ada.
4. Picu simpan gagal: ganti berkas data pairing di folder data dashboard orang tua dengan direktori yang namanya sama (berkas read-only tidak memicu galat, karena penulisan atomik memakai rename), lalu tunggu `/status` berikutnya dari perangkat anak. Jawabannya harus 500 `status_not_saved`, dan perangkat anak mencoba lagi pada tick berikutnya. Setelah berkas dipulihkan dan `/status` berikutnya tersimpan, pembatalan harus ditolak 409 `too_old`.

Simpan tangkapan layar setiap langkah di folder lokal di luar repo (lokal, tidak di-commit): ringkasan hasil tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal, diabaikan git). Untuk jendela dashboard desktop, pakai cua-driver bila tes biasa tidak bisa menjangkaunya.

## 3b. Menunggu perangkat Android fisik (tidak lulus dari emulator)

- Perilaku yang hanya bisa dibuktikan di HP: penutupan paksa aplikasi oleh sistem pabrikan tertentu, dan Wi-Fi nyata antar perangkat.
- Langkah fisik ini adalah T029b di tasks.md (status menunggu perangkat fisik). Spec 045 belum dinyatakan selesai untuk rilis publik pertama Pagari sebelum T029b lulus di HP Android fisik (kriteria selesai: T029b lulus).

Alasan kegagalan sesi kamera tidak diuji di spec ini. Itu ada di spec 046.

## Catatan uji manual

- Tampilan BATAL di pairing orang tua (U7): uji di emulator dengan tangkapan layar (ringkasan hasil tanpa data pribadi di `specs/045-cancel-pair-remote-reason/uji/` (terlacak), catatan mentah di folder lokal di luar repo (lokal, diabaikan git)), jendela dashboard desktop bisa lewat cua-driver. Tidak ada tes otomatis untuk tampilan ini.
