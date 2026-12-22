# Product

<!-- impeccable:product-schema 1 -->

## Platform

adaptive

## Users

Orang tua yang mengawasi dan membatasi perangkat anak, serta anak yang memakai perangkat terpantau. Antarmuka utama berbahasa Indonesia.

## Product Purpose

Pagari Saja adalah kontrol orang tua gratis dan open source. Produk ini memantau dan membatasi perangkat anak tanpa langganan dan tanpa server milik developer. Keberhasilan berarti anak tetap aman dan orang tua tidak membayar langganan.

## Positioning

Satu-satunya kontrol orang tua yang tidak bergantung pada server developer. Perangkat anak terhubung langsung ke dashboard orang tua lewat LAN, dengan HTTPS dan sertifikat yang di-pin. Di luar LAN tersedia jalur Tailscale opsional. Data tetap local-first dan kunci tidak pernah keluar dari perangkat. Aplikasi berbasis cloud tidak dapat mengklaim ini dengan jujur.

## Operating Context

- Orang tua memasangkan perangkat anak lewat kode 6 digit. Di alur aplikasi saat ini, kode dikirim lewat HTTPS dan sertifikat dashboard di-pin pada pairing pertama (trust-on-first-use). Handshake SPAKE2 sudah ada di `opg-core` tetapi belum dipakai alur aplikasi.
- Orang tua menetapkan kebijakan, memantau lokasi/geofence/SOS, filter web, dan ringkasan notifikasi.
- Anak membawa perangkat terpantau; agen Android memakai Accessibility, UsageStats, VPN, dan DeviceOwner.
- Dashboard orang tua berjalan di desktop (Tauri). CLI dipakai untuk diagnosa.
- Transport: LAN lebih dulu. Bila LAN gagal, agen Android dapat mencoba lewat tailnet Tailscale (opsional).

## Capabilities and Constraints

- Inti Rust bersama: `opg-core` (kripto, pairing SPAKE2, sesi E2E, policy, storage, framing) dan `opg-net` (transport TCP dan discovery mDNS untuk LAN/RP0).
- Android memakai UniFFI dengan shim native tipis; desktop dan CLI menaut crate Rust langsung.
- Sync aplikasi saat ini berjalan lewat HTTPS (server `tiny_http` di dashboard) dengan sertifikat di-pin dan token perangkat. Sesi E2E `opg-core` dan transport `opg-net` baru dipakai di self-test. Memindahkan pairing dan transport ke inti Rust masih pekerjaan terbuka.
- Jalur Tailscale memakai shim Go di `code/remote/tsnetshim/`. Tanpa `controlURL` sendiri, jalur ini memakai server koordinasi Tailscale (pihak ketiga, bukan server developer).
- Agen iOS awal ada: pairing, tarik aturan, evaluasi lokal. Penegakan menunggu entitlement Family Controls.
- Keterbatasan: iOS paling terbatas karena aturan Apple; Android 12+ memaksa indikator privasi kamera/mik; jalur WAN hanya lewat Tailscale opsional.
- Status pra-rilis. Inti Rust stabil dan teruji. Aplikasi penuh masih eksperimental.
- Istilah baku: Pagari Saja, RP0 (tanpa server), local-first, E2E, pairing, opg-core, opg-net.

## Brand Commitments

- Nama: Pagari Saja.
- Lisensi: MPL-2.0.
- Bahasa antarmuka: Indonesia.
- Aset merek ada di `assets/brand/pagari-saja/`; panduan di `docs/brand/pagari-saja/`.

## Evidence on Hand

- `README.md` menjelaskan tujuan, arsitektur, status, dan keterbatasan.
- `docs/`: `decisions.md`, `platform-notes.md`, `device-owner.md`, `filter-import.md`, `tailscale-acl.md`, panduan merek, dan tinjauan arsitektur.
- `specs/`: kontrak fitur per modul (contoh: `011-child-safety-controls`, `004-location-geofence-sos`, `002-m2-policy-engine`).
- Kode inti di `code/opg-core/`, `code/opg-net/`, `code/opg-cli/`, `code/android-agent/`, `code/ios-agent/`, `code/desktop-dashboard/`. Shim Tailscale di `code/remote/`; skrip pendukung di `code/scripts/`.
- Belum ada testimoni, studi kasus, harga, atau benchmark publik. Jangan mengarang.

## Product Principles

1. Gratis tanpa server developer: tidak ada langganan dan tidak ada biaya server.
2. Local-first dan E2E: kunci dan data tetap di perangkat pengguna.
3. Terbuka untuk diaudit: keamanan bertumpu pada desain, bukan kerahasiaan kode.
4. Inti sekali, shim tipis: logika sensitif hidup di Rust bersama.
5. Transparan ke anak: pemantauan yang dapat diketahui, bukan penyusupan diam-diam.

## Accessibility & Inclusion

WCAG 2.2 AA.
