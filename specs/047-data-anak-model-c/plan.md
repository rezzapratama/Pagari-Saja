# Implementation Plan: Data Anak Tersimpan di HP Anak, Dibaca di HP Orang Tua

**Branch**: `claude/spec-047-data-anak-model-c` | **Spec**: [spec.md](spec.md) | **Catatan teknis**: [plan-notes.md](plan-notes.md)
**Status**: Gate plan lulus. Clarify tercatat ulang setelah jawaban Rezza (2026-12-31 04:22 UTC). Pengecualian Tailscale untuk Prinsip II dan IV menunggu persetujuan pengecualian; implementasi belum boleh dimulai sebelum itu.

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
| IV. Enkripsi End-to-End | Menunggu persetujuan pengecualian | Catatan dienkripsi ke kunci publik orang tua (FR-002). Jalur Tailscale mengirim kunci publik node, metadata perangkat, dan kunci sekali pakai ke layanan koordinasi (FR-016). Kunci privat dan isi data tidak keluar. Pengecualian belum disetujui. |
| II. Tanpa Server Developer | Menunggu persetujuan pengecualian | Jalur Tailscale memakai layanan koordinasi Tailscale (FR-016). Kartu 03:31 UTC menyetujui pemakaian, tetapi pengecualian tertulis terhadap prinsip ini belum disetujui. Jalur Tailscale nonaktif secara bawaan dan LAN tetap berjalan tanpanya. |
| VI. Paritas | Perlu tugas | Bila logika penegakan atau keputusan dipindah ke inti, wajib uji paritas (sama seperti spec 036, T076). |

## Phase 0: Hal yang belum terjawab (perlu keputusan)

Daftar ini belum diputuskan dan dibawa ke Rezza lewat koordinator (aturan: perubahan arsitektur dan fitur baru tidak diputuskan sendiri):

1. **Migrasi penyimpanan lama** (FR-011, diputuskan Rezza 04:22 UTC): migrasi dulu, hapus setelah salinan baru terverifikasi.
2. **Perilaku HP versi lama** (diputuskan Rezza 04:22 UTC): dasbor menandai bahwa aplikasi perlu diperbarui.
3. **Kunci pemulihan** (FR-014, diputuskan Rezza 04:22 UTC): kunci cadangan. HP anak hanya menyimpan kunci publik, sehingga tidak ada kunci pembuka di HP anak.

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
