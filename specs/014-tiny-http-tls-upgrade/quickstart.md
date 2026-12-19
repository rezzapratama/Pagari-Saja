# Quickstart: Validasi Upgrade TLS Dashboard

**Feature**: `014-tiny-http-tls-upgrade`

## Prasyarat

- Rust toolchain proyek.
- Node dan `node_modules` dashboard terpasang.
- `cargo-audit` terpasang.
- Opsional: emulator Android dan dashboard berjalan.

## 1. Gerbang build dan uji

```bash
cargo fmt --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all -- --check
cargo clippy --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml --all-targets -- -D warnings
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml
```

Harapan: fmt bersih, clippy tanpa temuan kode sendiri, semua uji lulus (SC-002).

## 2. Uji handshake baru

Uji integrasi TLS di crate desktop membuat sertifikat uji sendiri.

```bash
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml tls_
```

Harapan:
- Klien dengan CA uji diterima 10 kali berturut-turut (SC-003).
- Klien dengan CA lain ditolak 10 kali (SC-004).
- Kunci yang tidak cocok menolak start (FR-004).

## 3. Gerbang advisory

```bash
cd code/desktop-dashboard/src-tauri
cargo audit
```

Harapan: 0 vulnerability untuk `rustls` dan `rustls-webpki` (SC-001). Warning unmaintained dicatat di `local/ai/memory/status.md`.

## 4. Uji beban jahat

Uji batas yang ada harus tetap lulus:

```bash
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml tls_limits_
```

Harapan: body palsu, header berlebih, dan koneksi menggantung tidak menghentikan server (SC-005).

## 5. Uji TypeScript dashboard

```bash
cd code/desktop-dashboard
npm test
```

Harapan: 21 uji lulus.

## 6. Opsional: emulator

```bash
emulator -avd opg_root_api36
cd code/desktop-dashboard && npm run tauri dev
```

Pasangkan perangkat, lalu buka sesi. Perangkat lama harus terhubung tanpa pairing ulang (SC-006).

## 7. Rollback

```bash
git revert <commit-patch-vendor>
cargo test --manifest-path code/desktop-dashboard/src-tauri/Cargo.toml
```

Harapan: kembali ke perilaku sebelumnya tanpa perubahan data.

## Tabel Bukti

| Kriteria | Langkah |
|----------|---------|
| SC-001 | 3 |
| SC-002 | 1 |
| SC-003 | 2 |
| SC-004 | 2 |
| SC-005 | 4 |
| SC-006 | 2, 6 |
