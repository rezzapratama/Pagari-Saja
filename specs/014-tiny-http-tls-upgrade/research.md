# Research: Upgrade TLS Dashboard

**Feature**: `014-tiny-http-tls-upgrade` | **Date**: 2026-12-20

Bukti kode: `code/desktop-dashboard/src-tauri/vendor/tiny_http/src/ssl/rustls.rs`, `code/desktop-dashboard/src-tauri/src/pairing.rs:323-327`.

## D1: Versi rustls dan penyedia kripto

- **Decision**: Pakai `rustls` 0.23.x (minimal 0.23.46) dengan `default-features = false` dan fitur `["std", "tls12", "ring"]`. Bangun konfigurasi dengan `ServerConfig::builder_with_provider(Arc::new(rustls::crypto::ring::default_provider()))`.
- **Rationale**: Advisory TLS hanya ditutup mulai 0.23.46. Fitur `ring` menghindari build native `aws-lc-rs`. Provider eksplisit menghindari state global proses.
- **Alternatives considered**:
  - `aws-lc-rs` bawaan: build C lebih berat dan butuh toolchain tambahan.
  - `ServerConfig::builder()`: bergantung pada provider default proses. Bisa panic bila provider tidak terpasang.

## D2: Parsing PEM

- **Decision**: Ganti `rustls-pemfile` 0.2 dengan 2.2. Baca rantai dengan `rustls_pemfile::certs(&mut reader).collect::<Result<Vec<_>, _>>()?`. Baca kunci dengan `rustls_pemfile::private_key(&mut reader)?`.
- **Rationale**: `private_key()` menangani PKCS#8, RSA, dan EC sekaligus. API 0.2 mengembalikan tipe lama `rustls::Certificate`/`PrivateKey` yang sudah dihapus.
- **Alternatives considered**:
  - Trait `PemObject` dari `rustls-pki-types`: setara, tetapi menambah satu jalur API.
  - Mempertahankan 0.2: tidak kompatibel dengan tipe rustls 0.23.

## D3: Tipe sertifikat dan kunci

- **Decision**: Pakai `CertificateDer<'static>` dan `PrivateKeyDer<'static>` dari `rustls-pki-types`. `with_single_cert` tetap dipakai.
- **Rationale**: Tipe ini adalah kontrak rustls 0.23.
- **Alternatives considered**: Pembungkus tipe sendiri: tidak perlu.

## D4: Autentikasi klien

- **Decision**: Tetap `with_no_client_auth()`.
- **Rationale**: Server dashboard tidak pernah meminta sertifikat klien. Pin sertifikat ada di klien. Ini mengoreksi asumsi awal spec.
- **Alternatives considered**: Menambah mTLS: di luar cakupan dan mengubah pairing.

## D5: webpki

- **Decision**: Tidak menambah dependensi langsung. `rustls-webpki` 0.103 masuk lewat `rustls`.
- **Rationale**: Kode vendor tidak memanggil webpki langsung.

## D6: Strategi uji

- **Decision**: Tambah uji integrasi di crate desktop:
  1. Buat CA dan sertifikat server uji dengan `rcgen` (sudah menjadi dependensi).
  2. Jalankan server HTTPS `tiny_http` pada port sementara.
  3. Hubungkan klien `rustls` yang memercayai CA uji. Harus berhasil.
  4. Hubungkan klien dengan CA lain. Harus gagal.
  5. Berikan kunci yang tidak cocok. Server harus menolak start dengan galat.
- **Rationale**: Menguji handshake sungguhan tanpa perangkat. Memenuhi SC-003, SC-004, dan FR-004.
- **Alternatives kept**: Uji batas body, header, dan waktu yang ada tidak boleh dihapus.

## D7: Gerbang advisory

- **Decision**: Jalankan `cargo audit` pada crate desktop. Wajib 0 vulnerability untuk `rustls` dan `rustls-webpki`. Warning unmaintained dicatat di `status.md`.
- **Rationale**: Sesuai jawaban klarifikasi. Vulnerability adalah gerbang; unmaintained adalah catatan.

## D8: Rollback

- **Decision**: Patch vendor adalah satu commit terpisah. Rollback = `git revert` commit itu.
- **Rationale**: Tidak ada perubahan data atau protokol, jadi rollback aman.
