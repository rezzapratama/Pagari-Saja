# Implementation Plan: Akses Jarak Jauh Tailscale

**Branch**: `021-tailscale-remote-access` | **Date**: 2026-12-22 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/021-tailscale-remote-access/spec.md`

## Summary

Jalur jarak jauh memakai node Tailscale yang disematkan di agen Android. Orang tua mengisi host tailnet dan satu auth key di dashboard. Ponsel menyimpan kunci terenkripsi, menyalakan node hanya saat LAN gagal berulang atau ada pekerjaan mendesak, lalu mengulang sinkronisasi HTTPS yang sama dengan sertifikat yang di-pin. Dashboard tetap memakai aplikasi Tailscale resmi di komputer. Jalur ini mati secara bawaan dan tidak menggantikan LAN.

Sebagian besar mekanisme sudah ada di kode (`RemoteNode`, `RemoteSupervisor`, `RemoteKeyStore`, `tsnetshim`). Fitur ini menutup celah kontrak dan pengujian, bukan membangun ulang.

## Technical Context

**Language/Version**: Kotlin (agen Android), Go (shim `tsnetshim`), Rust 2021 (dashboard Tauri), TypeScript (UI dashboard).

**Primary Dependencies**: `tailscale.com/tsnet` v1.106.6 dengan patch internal, `gomobile bind` (AAR), Android Keystore AES/GCM/NoPadding, Tauri 2, `tiny_http` + rustls.

**Storage**: `SharedPreferences` untuk host dan port jarak jauh; berkas auth key terenkripsi di `noBackupFilesDir`; state node di `noBackupFilesDir/remote-node`; konfigurasi dashboard di berkas data aplikasi.

**Testing**: `./gradlew testDebugUnitTest` (termasuk `RemoteSupervisorTest`), `cargo test` dan `cargo clippy --all-targets -- -D warnings` untuk dashboard, `npm test` untuk UI. Uji tailnet nyata butuh perangkat dan tailnet milik pengguna.

**Target Platform**: Android `minSdk 26`, `targetSdk 35`; dashboard desktop Tauri (macOS, Linux, Windows).

**Project Type**: Multi-platform. Inti Rust bersama, aplikasi Android, dashboard desktop, shim Go.

**Performance Goals**: Node menyala hanya saat dibutuhkan dan berhenti setelah 5 menit idle. Start yang gagal tidak diulang lebih cepat dari 30 detik. Sinkronisasi jarak jauh memakai batas waktu koneksi yang sama dengan LAN (5 detik).

**Constraints**: Mati secara bawaan. Tanpa aplikasi Tailscale terpisah di ponsel. Tanpa mengambil slot `VpnService`. Gagal-tertutup bila sertifikat belum di-pin. Auth key dan state node tidak boleh masuk log. Tanpa server developer.

**Scale/Scope**: Satu auth key untuk satu ponsel anak; asumsi 10 perangkat anak per keluarga. Dashboard dapat melayani beberapa pasangan dengan konfigurasi jarak jauh per dashboard.

## Constitution Check

*GATE: Diperiksa sebelum Phase 0. Diperiksa ulang setelah Phase 1.*

| Prinsip | Status | Bukti / catatan |
|---|---|---|
| I. Inti Bersama, Shim Tipis | PASS | Sinkronisasi, aturan, dan penyimpanan tetap di `opg-core`; Kotlin hanya mengatur node dan pemicunya; Go hanya menyediakan tsnet. |
| II. Tanpa Server Developer | PASS | Tidak ada layanan developer. Server koordinasi Tailscale adalah layanan pihak ketiga opsional, mati secara bawaan, dan fitur inti tetap jalan di LAN. |
| III. Local-First | PASS | Tidak ada data baru ke cloud selain lalu lintas tailnet terenkripsi ke dashboard pengguna. Kunci dan state tinggal di perangkat. |
| IV. Enkripsi End-to-End | PASS | Lalu lintas tetap HTTPS dengan sertifikat dashboard di-pin; tailnet menambah lapisan WireGuard, bukan menggantinya. |
| V. Terbuka dan Dapat Diaudit | PASS | Kode tetap MPL-2.0; dokumen ACL dan konfigurasi terbuka. |
| VI. Test-First untuk Logika Inti | PASS | Uji JVM untuk supervisor; uji Rust untuk konfigurasi dashboard; uji perangkat untuk jalur tailnet nyata. |
| VII. Tanpa Rahasia di Repositori | PASS | Auth key hanya dimasukkan pengguna saat jalan; tidak ada kunci di repo atau log. |
| VIII. Kode Rapi dan Modular | PASS | Modul kecil: `RemoteNode`, `RemoteSupervisor`, `RemoteKeyStore`, konfigurasi remote dashboard. |
| IX. Penanganan Galat Konsisten | PASS | Start gagal memakai backoff; galat dicatat lewat `LastErrorStore` tanpa isi kunci. |
| X. Kompatibilitas Terjaga | PASS | Protokol sinkronisasi tidak berubah; host jarak jauh memakai port dan TLS yang sama. |
| XI. Arsitektur Beku Tanpa Persetujuan | PASS | Tidak ada perpindahan logika inti ke platform. Shim Go sudah ada dan tidak menambah keputusan bisnis. |
| XII. Pemisahan Folder Tanggung Jawab | PASS | Perubahan di `code/android-agent`, `code/remote/tsnetshim`, `code/desktop-dashboard`, `docs/`, dan `specs/021-...`. |
| XIII. Kebersihan Repositori | PASS | AAR dan artefak build tetap sesuai kebijakan repo; tidak ada kunci. |

Tidak ada pelanggaran. Bagian Complexity Tracking tidak diisi.

## Project Structure

### Documentation (this feature)

```text
specs/021-tailscale-remote-access/
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output
│   ├── remote-config.md
│   └── remote-node.md
└── tasks.md             # Phase 2 output (/speckit-tasks)
```

### Source Code (repository root)

```text
code/android-agent/app/src/main/java/org/openparentalguard/agent/
├── sync/
│   ├── SyncClient.kt        # Loop sinkronisasi, pemicu remote, host jarak jauh
│   ├── RemoteNode.kt        # Bungkus tsnetshim (start/stop/status/probe)
│   ├── RemoteSupervisor.kt  # Kebijakan kapan node menyala (state machine murni)
│   ├── RemoteKeyStore.kt    # Auth key terenkripsi Keystore
│   └── RemotePath.kt        # Predikat murni kelayakan retry jarak jauh
├── service/                 # Layanan Android yang tetap berjalan bersama node
└── MainActivity.kt          # Form pairing/remote

code/remote/tsnetshim/
├── tsnetshim.go            # Permukaan Go yang dipanggil Kotlin
├── internal/tsnetpatch/    # tsnet dengan patch netmon statis
└── README.md

code/desktop-dashboard/
├── src/main.ts             # Form host/kunci jarak jauh, status
├── index.html              # Input remote-host dan remote-key
└── src-tauri/src/
    ├── lib.rs              # Perintah get/set/clear remote config
    └── sync.rs             # State dashboard dan penyimpanan konfigurasi

docs/tailscale-acl.md       # Panduan ACL dan tag peran
```

**Structure Decision**: Perubahan terkonsentrasi di agen Android dan konfigurasi dashboard. Inti Rust tidak berubah karena jalur jarak jauh memakai sinkronisasi HTTPS yang sudah ada. `opg-net` dan sesi E2E tidak dipakai jalur ini.

## Design Decisions

Rincian dan alternatif ada di [research.md](research.md). Ringkas:

- Node disematkan di proses aplikasi lewat tsnet dengan fake TUN, jadi filter web tetap memegang slot `VpnService`.
- Auth key disimpan dengan AES-GCM dan kunci Keystore; setelah join pertama kunci dibuang karena state node cukup.
- Supervisor memakai hysteresis dua kegagalan, pemicu mendesak, idle 5 menit, dan backoff 30/60/300 detik.
- Ponsel tetap memulai koneksi HTTPS ke dashboard; tailnet hanya jalur jaringan. Pin sertifikat dan token perangkat tetap berlaku.
- Host jarak jauh adalah alamat dashboard di tailnet (IP tailnet atau nama MagicDNS). Port tetap port pairing.
- Dashboard menyimpan host dan auth key, tetapi tidak pernah mengembalikan kunci ke UI (tulis-saja).
- Jalur jarak jauh hanya untuk Android. iOS tetap LAN-only sampai agen iOS dewasa.

## Phase 0: Research

Keluaran: [research.md](research.md). Semua NEEDS CLARIFICATION terselesaikan. Topik:

1. Kenapa tsnet disematkan, bukan aplikasi Tailscale terpisah.
2. Batasan sandbox Android (netlink, TMPDIR, network state).
3. Kebijakan start/stop dan backoff.
4. Penyimpanan auth key dan umur pakainya.
5. Alamat host jarak jauh dan pin sertifikat.
6. Konfigurasi dashboard dan tampilannya.

## Phase 1: Design

Keluaran: [data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md).

## Re-evaluasi Constitution Check

Setelah desain: tetap PASS. Tidak ada crate atau layanan baru di jalur wajib; tailnet tetap opsional dan mati secara bawaan. Kontrak sinkronisasi tidak berubah.

## Complexity Tracking

Tidak ada pelanggaran konstitusi yang perlu dijustifikasi.
