# Tasks: Tinjauan 6 Temuan CodeQL Belum Jelas (spec 033)

**Spec**: [spec.md](spec.md) | **Plan**: [plan.md](plan.md)

## Daftar Tugas

- [ ] **T001** Baca tiap lokasi di tabel beserta pemanggilnya. Klasifikasikan satu per satu.
- [ ] **T002** Tulis hasil di `research.md`: tabel temuan, klasifikasi, bukti `file:baris`, catatan pemilik repo satu kalimat.
- [ ] **T003** Jawab pertanyaan #6 hash nol dengan bukti. Bila nyata, lakukan aturan 3. Bila tidak, jelaskan mengapa tidak bisa terjadi atau tidak bisa dieksploitasi.
- [ ] **T004** Bila #4 disengaja (warisan), tambahkan satu entri di `docs/decisions.md`.
- [ ] **T005** [PEMILIK REPO, bukan agent] Tutup temuan di UI dengan alasan yang sesuai. Agent tidak boleh melakukannya.
- [ ] **T006** Jalankan `cargo test --manifest-path code/opg-core/Cargo.toml` dan `/speckit.analyze`. Target 0 temuan HIGH.

## Detail T001 — Baca dan klasifikasikan

Setiap temuan dibaca langsung dari sumber kode, bukan hanya nomor baris:

| Temuan | Lokasi | Pemanggil / konteks | Klasifikasi |
|---|---|---|---|
| #4 | crypto.rs:21 (`derive_data_key`) | Dipanggil mod.rs:49 saat `schema::kdf_salt` = None (database lama) | disengaja (warisan) |
| #5 | guardian.rs:52-53 | `GuardianCredential::create`, salt diisi OsRng | false positive (buffer diisi OsRng) |
| #14 | crypto.rs:207 | Dalam `#[cfg(test)]`, `a_short_nonce_fails` | false positive (kode tes) |
| #15 | crypto.rs:217 | Dalam `#[cfg(test)]`, `a_legacy_aad_record_still_opens` | false positive (kode tes) |
| #16 | export.rs:77-78 | `write`, salt diisi OsRng | false positive (buffer diisi OsRng) |
| #6 | guardian.rs:98 | `RecoveryCode::generate`, `derive(...).unwrap_or([0u8; HASH_LEN])` | false positive (tidak bisa terjadi) |

## Detail T002 — Tulis research.md

Berisi tabel klasifikasi 6 temuan dengan klasifikasi, lokasi `file:baris`, bukti kode, dan catatan pemilik repo satu kalimat per baris.

## Detail T003 — Jawab #6

- Apakah `derive` bisa gagal pada praktiknya? Tidak. `code` selalu 12 byte (>= MIN_CREDENTIAL_LEN 6), `salt` selalu 16 byte dari OsRng. `Argon2::hash_password_into` sukses.
- Apakah hash nol tersimpan? Tidak. `derive` tidak gagal, `unwrap_or` tidak terpicu.
- Dapatkah kode lolos verifikasi terhadap hash nol? Tidak. `redeem` memanggil `derive(code, salt)` yang menghasilkan hash non-nol dari code asli, tidak akan sama dengan `[0u8; 32]`.

## Detail T004 — Entri docs/decisions.md

Tambahkan satu entri yang mencatat alasan #4 disengaja (warisan): salt tetap untuk kompatibilitas mundur database lama; database baru memakai salt per-database.

## Detail T005 — Tutup temuan di UI (pemilik repo)

Agent DILARANG menutup temuan CodeQL. Pemilik repo menutup 6 temuan di UI dengan alasan sesuai klasifikasi.

## Detail T006 — Validasi

- Jalankan `cargo test --manifest-path code/opg-core/Cargo.toml`.
- Jalankan `/speckit.analyze`. Target 0 temuan HIGH.

## Catatan

- Jangan mengubah `.specify/memory/constitution.md` atau berkas konstitusi apa pun.
- Jangan mengubah setelan repo/GitHub, ruleset, atau menjadikan CodeQL required check.
- Jangan menutup (dismiss) temuan CodeQL lewat UI, `gh`, atau API.
- Jangan menambah file handoff, catatan, atau draf ke repo (Prinsip XIII).
- Jangan mengubah kode aplikasi, konstanta kripto, salt, panjang nonce, format penyimpanan, format kawat, atau antarmuka UniFFI.
- Hanya berkas yang boleh berubah: `specs/033-codeql-review-temuan/*` dan `docs/decisions.md` (satu entri).
