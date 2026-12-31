# Proteksi `main` & tata kelola repo

> **Status (2026-12-20): terverifikasi dan diselaraskan.** Repo bernama `Pagari-Saja`. Private Vulnerability Reporting dan Discussions aktif. Proteksi `main` sekarang: wajib PR, 0 approval, required check `fmt · clippy · test`, branch harus up to date, resolve conversation, blokir force-push dan deletion, berlaku juga untuk admin. Maintainer saat ini solo.

## Required check: hanya yang selalu jalan

Proteksi `main` mewajibkan satu status check: **`fmt · clippy · test`**.

- `fmt · clippy · test` berasal dari `.github/workflows/core-ci.yml`. Workflow ini tidak memakai `paths:` filter, jadi jalan di **setiap** PR. Job selalu selesai sukses, termasuk saat crate inti belum ada.
- `build` berasal dari `android.yml` dan `rust.yml`. Keduanya memakai `paths:` filter. Check itu tidak jalan pada PR dokumen atau infra. GitHub menahan required check yang tidak jalan sebagai *"Expected / pending"*.

Karena itu `build` **tidak** diwajibkan. Bila build ingin diwajibkan, tambah job shim yang selalu lapur sukses saat path tidak tersentuh, lalu daftarkan check itu sebagai required.

`Security` (`.github/workflows/security.yml`: gitleaks dan cargo-deny) juga sengaja **tidak** diwajibkan. Hasilnya peringatan: status merah terlihat di PR, tetapi tidak menghalangi merge. Daftarkan sebagai required bila gerbang ini sudah stabil dan maintainer ingin memblokir. Baseline advisory yang ditunda dijelaskan di `deny.toml` dan `docs/decisions.md`.

CodeQL (`.github/workflows/codeql.yml`) memakai advanced setup dan juga sengaja tidak diwajibkan: hasilnya peringatan, bukan penghalang merge. Cakupan: Actions, Go, JS/TS, Python, Rust, Swift, dan Kotlin. Kotlin harus dibangun (build-mode: manual, `./gradlew compileDebugKotlin` di `code/android-agent`) karena `none` untuk java-kotlin hanya menganalisis Java. Bila build Android berubah (versi AGP, modul baru, task generate binding), perbarui langkah itu. Bahasa baru tidak terdeteksi otomatis: tambahkan baris di matriks. C sengaja tidak dipindai karena satu-satunya berkasnya header hasil generate UniFFI. Spec: `specs/032-codeql-advanced-setup/`.

## Setelan proteksi `main` (referensi)

**Settings → Branches / Rulesets**, target `main`:

- ✅ Require a pull request before merging — tanpa push langsung.
  - ⬜ Require approvals: **0**. Maintainer solo tidak bisa menyetujui PR sendiri. Naikkan ke 1 bila ada reviewer kedua.
  - ⬜ Dismiss stale approvals: tidak relevan selama approval 0.
- ✅ Require status checks to pass — **`fmt · clippy · test`** (lihat catatan `build` di atas). Nama ini terikat ke nama job di `core-ci.yml`. Rename job = merge terblokir sampai daftar required diperbarui. Daftar ini adalah batas minimum GitHub; syarat merge proyek lebih ketat dan ada di [AGENTS.md](../AGENTS.md).
  - ✅ Require branches to be up to date before merging.
- ✅ Require conversation resolution before merging.
- ✅ Block force pushes.
- ✅ Restrict deletions.
- ✅ Include administrators.
- (Opsional) Require signed commits.

## Setelan repo lain (sudah diterapkan)

- Nama repo: **`Pagari-Saja`** (nama lama auto-redirect).
- **Deskripsi + topics**: branding baru.
- **Private vulnerability reporting**: aktif (dipakai SECURITY.md & template issue).
- **Discussions**: aktif (ditautkan di `config.yml`).

## Catatan lisensi crate

Manifest Rust (`code/opg-core/Cargo.toml`, `code/opg-net/Cargo.toml`) masih `license = "MIT"`. Selaraskan ke `license = "MPL-2.0"` di branch core berikutnya (area tim core, bukan infra).
