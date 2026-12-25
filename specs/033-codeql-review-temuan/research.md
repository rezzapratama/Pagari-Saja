# Research: Tinjauan 6 Temuan CodeQL Belum Jelas (spec 033)

**Feature**: `033-codeql-review-temuan`

**Tanggal**: 2026-12-25

**Sumber**: 6 temuan CodeQL di security code-scanning yang belum ditetapkan pemilik repo. 13 temuan lain sudah ditetapkan false positive oleh pemilik repo dan DILARANG disentuh.

## Tabel Klasifikasi Temuan CodeQL

| # | Klasifikasi | Lokasi (file:baris) | Bukti Kode | Catatan Pemilik Repo (siap tempel di UI) |
|---|---|---|---|---|
| #4 | disengaja (warisan) | `code/opg-core/src/storage/crypto.rs:21`, `code/opg-core/src/storage/mod.rs:48-49` | `derive_data_key` memakai salt tetap `opg-storage-salt-v1`, dipanggil hanya saat `schema::kdf_salt` mengembalikan `None` (database lama tanpa `kdf_version` yang cocok). Database baru simpan salt per-database di `meta` dan pakai `derive_data_key_with_salt` (mod.rs:48). | Jalur kompatibilitas mundur untuk database lama; tidak ada risiko baru. |
| #5 | false positive (buffer diisi OsRng) | `code/opg-core/src/guardian.rs:52-53` | `let mut salt = [0u8; SALT_LEN]; OsRng.fill_bytes(&mut salt);` — buffer nol langsung diisi OsRng, bukan nilai tetap. | Buffer diisi OsRng, bukan nilai tetap. Tidak ada masalah. |
| #6 | false positive (tidak bisa terjadi) | `code/opg-core/src/guardian.rs:98-100` | `derive(code.as_bytes(), &salt).unwrap_or([0u8; HASH_LEN])`. `code` selalu 12 byte (>= MIN_CREDENTIAL_LEN 6), `salt` selalu 16 byte dari OsRng, sehingga `Argon2::hash_password_into` sukses pada praktiknya. `unwrap_or` tidak terpicu; hash nol tidak tersimpan. `redeem` menghasilkan hash non-nol dari code asli, tidak akan sama dengan `[0u8; 32]`. | `derive` tidak gagal pada praktiknya; hash nol tidak tersimpan dan tidak ada kode yang lolos verifikasi terhadap hash nol. |
| #14 | false positive (kode tes) | `code/opg-core/src/storage/crypto.rs:207` | Berada di dalam `#[cfg(test)] mod tests` (mulai baris 127), fungsi `a_short_nonce_fails`; `[0u8; 12]` adalah nonce pendek sengaja untuk menguji penolakan. | Kode uji sengaja; bukan kode produksi. |
| #15 | false positive (kode tes) | `code/opg-core/src/storage/crypto.rs:217` | Berada di dalam `#[cfg(test)] mod tests`, fungsi `a_legacy_aad_record_still_opens`; `let nonce = [1u8; NONCE_LEN];` adalah nonce test sengaja. | Kode uji sengaja; bukan kode produksi. |
| #16 | false positive (buffer diisi OsRng) | `code/opg-core/src/storage/export.rs:77-78` | `let mut salt = [0u8; SALT_LEN]; OsRng.fill_bytes(&mut salt);` — buffer nol langsung diisi OsRng, bukan nilai tetap. | Buffer diisi OsRng, bukan nilai tetap. Tidak ada masalah. |

## Jawaban Pertanyaan #6 (Hash Nol)

1. **Apakah `derive` bisa gagal pada praktiknya?**
   Tidak. `code` dihasilkan dari 12 byte acak OsRng (`[0u8; 12]` diisi `OsRng.fill_bytes`), yang panjangnya 12 byte >= `MIN_CREDENTIAL_LEN` (6). `salt` selalu 16 byte dari OsRng. `Argon2::default().hash_password_into(secret, salt, &mut out)` hanya gagal jika parameter tidak valid (password terlalu pendek atau salt tidak valid), yang tidak akan terjadi di sini.

2. **Apakah hash nol tersimpan bila `derive` gagal?**
   Tidak terjadi pada praktiknya karena `derive` selalu sukses. `unwrap_or([0u8; HASH_LEN])` adalah fallback defensif yang tidak terpicu.

3. **Dapatkah kode apa pun lolos verifikasi terhadap hash nol itu?**
   Tidak. `redeem` memanggil `derive(code.as_bytes(), &self.salt)?` yang menghasilkan hash Argon2id dari code asli. Hash tersebut non-nol dan tidak akan pernah sama dengan `[0u8; HASH_LEN]` (nol). Jika `derive` gagal, `redeem` mengembalikan `Err(GuardianError::HashFailed)` dan tidak mencocokkan hash.

**Kesimpulan #6**: `false positive (tidak bisa terjadi)`. Tidak ada perubahan kode diperlukan (aturan 3 tidak terpicu karena temuan tidak nyata dan tidak mengubah format tersimpan).

## Ringkasan Klasifikasi

| Klasifikasi | Jumlah | Temuan |
|---|---|---|
| disengaja (warisan) | 1 | #4 |
| false positive (buffer diisi OsRng) | 2 | #5, #16 |
| false positive (kode tes) | 2 | #14, #15 |
| false positive (tidak bisa terjadi) | 1 | #6 |
| nyata | 0 | — |

**Total: 6 temuan, 0 nyata.**

## Entri docs/decisions.md (T004)

Karena #4 diklasifikasikan `disengaja (warisan)`, satu entri akan ditambahkan di `docs/decisions.md` yang mencatat alasan: salt tetap untuk kompatibilitas mundur database lama; database baru memakai salt per-database dari `meta`.

## Aturan yang Dihormati

- Tidak ada perubahan konstanta kripto, salt, panjang nonce, format penyimpanan, format kawat, atau antarmuka UniFFI (Prinsip X dan XI).
- Tidak ada temuan CodeQL yang ditutup oleh agent (T005 adalah tugas pemilik repo).
- Tidak ada perubahan `.github/workflows/codeql.yml`, setelan GitHub, ruleset, atau required check.
- Tidak ada perubahan `.specify/memory/constitution.md`.
- Tidak ada berkas catatan, draf, atau handoff ditambahkan ke repo (Prinsip XIII).
- Hanya berkas yang boleh berubah: `specs/033-codeql-review-temuan/*` dan `docs/decisions.md` (satu entri).
