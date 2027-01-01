# Research: Kunci dashboard dengan PIN

Dibaca 2027-01-01. Belum ada yang diuji di perangkat.

## Biometrik (tahap lanjutan)

- **Plugin resmi Tauri** (`tauri-plugin-biometric`): versi 2.5.0 menambah Touch ID di macOS; Windows dan Linux tidak didukung; kripto berbasis biometrik hanya di Android. Di desktop ia hanya pemeriksaan ya/tidak. Tidak melindungi kunci (hanya ya/tidak). [README](https://github.com/tauri-apps/plugins-workspace/blob/v2/plugins/biometric/README.md)
- **Windows**: `UserConsentVerifier` tidak melindungi data ([Microsoft](https://devblogs.microsoft.com/oldnewthing/20240924-00?p=110308)). `KeyCredentialManager` menyimpan kunci privat yang hanya menandatangani setelah Windows Hello ([dokumentasi](https://learn.microsoft.com/en-us/windows/apps/develop/security/windows-hello)). **Arah yang diusulkan**: pembungkus biometrik = HKDF dari tanda tangan atas tantangan acak tetap. **Harus dibuktikan (spike)**: tanda tangan deterministik, dan API jendela yang bekerja di aplikasi desktop (`RequestSignForWindowAsync` tersedia mulai SDK 26100). Bila salah satu gagal, biometrik Windows dihentikan dan dilaporkan.
- **Windows, hanya biometrik?** Tidak. `UserConsentVerifier` dan `KeyCredentialManager` selalu menerima PIN Windows Hello sebagai cadangan; Microsoft menyatakan PIN tidak bisa dimatikan tanpa mematikan biometrik ([FAQ](https://learn.microsoft.com/en-us/windows/security/identity-protection/hello-for-business/faq), ditulis untuk Windows Hello for Business). Windows Biometric Framework (`WinBioVerify`) hanya biometrik tetapi hanya ya/tidak, tidak melindungi kunci.
- **macOS**: item Keychain yang dilindungi Touch ID butuh data protection keychain, yang butuh entitlement dari provisioning profile ([TN3137](https://developer.apple.com/documentation/technotes/tn3137-on-mac-keychains), [TN3125](https://developer.apple.com/documentation/technotes/tn3125-inside-code-signing-provisioning-profiles)). Distribusi ke pengguna lain memerlukan Apple Developer Program berbayar. Akun gratis hanya menghasilkan profil 7 hari untuk komputer sendiri ([bantuan Apple](https://developer.apple.com/help/account/basics/about-your-developer-account)). **Diputuskan** (spec.md, tahap lanjutan): konstitusi (Batasan Teknis) berbunyi "Jangan menambah dependensi yang menuntut server developer atau akun berbayar." Maintainer memutuskan Mac memakai PIN dulu, tanpa Touch ID.
- **Linux**: tidak ada jalur seragam. PIN saja.

## Penurunan kunci

- **Decision**: Argon2id (m=65536, t=3, p=1; sama dengan ekspor di `opg-core`), lalu HKDF-SHA256 bersama rahasia perangkat.
- **Rationale**: PIN 6 digit hanya punya sejuta kemungkinan; KDF lambat saja tidak cukup untuk salinan folder. Rahasia perangkat tidak ikut tersalin.
- **Alternatif ditolak**: panjang minimum 12 (mengubah aturan PIN yang berlaku); Keychain saja tanpa PIN (tidak menjaga akun bersama).
- **Rahasia perangkat**: crate `keyring` (Keychain, Credential Manager, Secret Service). Saat implement: kunci versi dan features per platform (tanpa features yang benar penyimpanannya bisa hanya di memori; belum diverifikasi), uji simpan lalu baca dari proses terpisah, periksa CI Linux dan lisensi. Pemulihan memakai HKDF-SHA256 dengan salt karena kodenya sudah 128 bit. Di macOS tanpa tanda tangan tetap, pembaruan aplikasi dapat memunculkan dialog izin Keychain; uji di Mac.

## Pemindahan dan turun versi

- Brankas dan basis data sesudah komit memakai nama baru, sehingga versi lama tidak menimpanya.
- Urutan: migrasi JSON lama ke basis data yang sudah ada dijalankan lebih dulu, baru pemindahan ke brankas. Salinan `*.migrated` dihapus setelah komit; yang dilewati karena rusak disimpan di brankas.
- Penulisan atomik yang ada berada di dashboard (`persist.rs`): `opg-core` hanya mengurus format dan kripto, dashboard yang menulis.
- Rencana rollback: sebelum komit otomatis; sesudah komit pasang kembali versi baru.

## Kolom terbuka basis data

- `Storage` hanya mengenkripsi isi catatan; `id`, `kind`, `device_id`, dan waktu terbuka. Karena itu pengenal yang terbuka tidak boleh memuat data keluarga (FR-019).
- **Decision**: pengenal semu HMAC di `sync.rs` (deterministik, jadi penolakan duplikat tetap jalan).
- **Ditolak**: mengenkripsi seluruh berkas basis data (dependensi baru, ubah arsitektur); mengubah skema `Storage` di inti (dipakai Android juga).
