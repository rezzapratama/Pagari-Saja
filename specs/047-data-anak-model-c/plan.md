# Implementation Plan: Data Anak Tersimpan di HP Anak, Dibaca di HP Orang Tua

**Branch**: `claude/spec-047-data-anak-model-c` | **Spec**: [spec.md](spec.md) | **Catatan teknis**: [plan-notes.md](plan-notes.md)
**Status**: Draf. Ditulis sebelum gate clarify tercatat (perekam ditolak; lihat laporan). Belum boleh dijadikan dasar implementasi sampai gate lulus.

## Ringkasan

Model C: HP anak menyimpan catatan terenkripsi untuk setiap perangkat orang tua yang berhak. HP anak tidak bisa membuka catatan itu. Data penegakan (aturan dan batas waktu) tetap terbaca di HP anak agar berlaku saat offline. Riwayat hanya terbaca di HP orang tua. Satu APK untuk kedua peran (FR-001).

## Technical Context

- **Inti**: Rust (`opg-core`), kripto dan protokol di inti; shim native tipis di Android (Constitution: Prinsip IV dan II).
- **Android**: Kotlin, satu APK, pilihan peran wajib saat pertama kali dibuka (FR-001).
- **Jalur koneksi**: LAN lalu Tailscale, dipakai bersama spec 036 (FR-008). Tailscale berjalan di dalam aplikasi lewat library tsnet, bukan daemon sistem.
- **Penyimpanan**: basis data lokal per perangkat, dengan kunci penyimpanan lokal (lihat spec, Key Entities).
- **Kebutuhan uji**: uji pembukaan dari isi penyimpanan HP anak (FR-003, SC-002), uji pengambilan lengkap (SC-001), uji pemutusan di tengah (SC-003), uji antrean perintah (SC-004).

## Constitution Check

| Prinsip | Status | Catatan |
|---|---|---|
| IV. Enkripsi End-to-End | Lulus | Catatan dienkripsi ke kunci publik orang tua (FR-002). Desain penyimpanan sekarang belum memenuhi FR-002 dan FR-003: ini perubahan yang harus dikerjakan, bukan pengecualian. |
| II. Tanpa Server Developer | Perlu verifikasi | Jalur Tailscale memakai layanan koordinasi Tailscale (disetujui Rezza, 2026-12-31 03:31 UTC, lihat spec 036 Complexity Tracking). Berlaku untuk jalur Tailscale saja. |
| VI. Paritas | Perlu tugas | Bila logika penegakan atau keputusan dipindah ke inti, wajib uji paritas (sama seperti spec 036, T076). |

## Phase 0: Hal yang belum terjawab (perlu keputusan)

Daftar ini belum diputuskan dan dibawa ke Rezza lewat koordinator (aturan: perubahan arsitektur dan fitur baru tidak diputuskan sendiri):

1. **Format dan migrasi penyimpanan lama** (FR-011): dimigrasikan ke model kunci publik, atau dihapus setelah persetujuan orang tua. Pilihan: migrasi otomatis (rumit, risiko data hilang), atau hapus dengan persetujuan (sederhana, data lama hilang). Rekomendasi: hapus dengan persetujuan orang tua, karena data lama bisa dibuka anak dan itu yang harus dihentikan.
2. **Perilaku HP versi lama** (spec 047 dan catatan prototipe): bagaimana HP anak yang masih memakai format lama diperlakukan. Pilihan: paksa pembaruan, atau tandai sebagai tidak terlindungi di dasbor. Rekomendasi: tandai di dasbor dan minta pembaruan.
3. **Kunci pemulihan** (FR-014): format dan tempat pencatatan kode pemulihan oleh orang tua. Ini keputusan Rezza (kartu 03:15 UTC) tetapi formatnya belum ditetapkan.

## Phase 1: Desain (ringkas)

- **Entitas**: perangkat orang tua (kunci publik dan kunci pembuka yang tidak keluar dari perangkat), perangkat anak (kunci publik orang tua yang berhak), catatan (terenkripsi per orang tua), perintah (antrean di HP orang tua).
- **Pemisahan data**: penegakan (plaintext atau kunci terbatas, terbaca anak) dan riwayat (terenkripsi ke kunci orang tua).
- **Alur pengambilan**: orang tua membuka aplikasi, mengambil catatan dari HP anak lewat LAN lalu Tailscale, menyimpan salinan, lalu menghapus plaintext sementara (FR-004).
- **Alur kunci Tailscale**: panduan di dalam aplikasi (FR-017), kunci sekali pakai 1 hari dimasukkan orang tua ke dasbor (FR-018). Prasyarat: pembuat kunci Owner, Admin, IT admin, atau Network admin di tailnet.
- **Status key_rejected**: tampil sebagai pesan tetap di dasbor (FR-015).

## Phase 2: Tugas (gambaran; detail di tasks.md setelah gate)

1. Tes merah: uji pembukaan dari isi penyimpanan anak gagal, dengan kontrol positif berhasil (FR-003).
2. Tes merah: enkripsi ke kunci publik orang tua (FR-002).
3. Tes merah: pemutusan di tengah tidak merusak data (SC-003).
4. Implementasi inti: kunci publik per perangkat orang tua, enkripsi catatan, pemisahan penegakan dan riwayat.
5. Implementasi Android: pilihan peran, panduan kunci, pengambilan dan penyimpanan salinan.
6. Migrasi atau hapus penyimpanan lama (FR-011), dengan catatan audit.
7. Uji fisik di vivo: belum dilakukan, dicatat sebagai batasan (lihat bagian batasan).

## Batasan bukti

- Uji prototipe dilakukan di emulator dengan `adb emu redir`, bukan LAN nyata. Belum ada bukti di vivo.
- Uji Tailscale tiruan hanya memakai kontrol dan DERP lokal. Belum ada bukti untuk jaringan nyata atau HP.
- Uji Doze dan reboot dilakukan di emulator (Android 16, API 36). Perangkat lain belum diuji.
