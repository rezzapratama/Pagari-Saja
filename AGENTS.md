# open-parental-guard — Agent Instructions

> Behavioral guidelines below adapted from
> [andrej-karpathy-skills](https://github.com/forrestchang/andrej-karpathy-skills) (MIT).

## Tujuan produk

Aplikasi parental control yang fungsinya setara AirDroid Parental Control, tanpa server pengembang. Koneksi langsung lewat Wi-Fi bila perangkat dalam satu jaringan, dengan perpindahan jaringan yang cerdas. Tailscale terpasang native di HP anak. Branding "Pagari Saja".

## Skill discovery

- Sebelum tugas non-trivial, cek skill yang tersedia.
- Jika tidak ada skill yang relevan, jalankan `npx skills find "<kata kunci>"`.
- Verifikasi jumlah install dan reputasi sumber sebelum memasang skill.
- Pasang skill dengan `npx skills add <owner/repo@skill>`.
- Catat skill terpasang di `skills-lock.json`.
- Untuk UI, pakai impeccable lebih dulu. Jangan pasang skill desain lain tanpa persetujuan pengguna.

## How to work

**1. Think before coding.** State assumptions; if multiple interpretations exist, present them — don't pick silently. Jika ambigu dan menyangkut tujuan atau keputusan Rezza, tanyakan sekali. Selebihnya pilih interpretasi terkuat dan catat asumsinya.

**2. Prioritize simplicity.** Write the minimum amount of code necessary to solve the problem. Do not add features, abstractions, or configurations that have less than an 80% chance of success.

**3. Surgical changes.** Touch only what you must. Match existing style. Don't refactor what isn't broken. Remove only the orphans your change created.

**4. Goal-driven execution.** Turn each task into a verifiable success criterion, then loop until it's met.

**5. Commit and push.** Commit and push when the user asks, after verification passes, and with no secrets or build output included.

## Pekerjaan UI

Untuk pekerjaan UI di dashboard dan Android, gunakan skill impeccable, bukan skill desain lain. Cocokkan dengan DESIGN.md sebelum mengubah warna atau token, dan perbarui DESIGN.md dalam PR yang sama.

## Alur SpecKit* (wajib)

Aturan lengkap ada di `.specify/memory/constitution.md`, bagian "Alur SpecKit* (Wajib)". Ringkasnya:

- Perubahan perilaku, kontrak publik, atau arsitektur di `code/` lewat spec: specify → clarify → plan → tasks → analyze → implement → review. Jangan edit `code/` sebelum implement.
- Tahap berikutnya hanya setelah artefak tahap sebelumnya ada dan gate lulus.
- Analyze harus 0 CRITICAL dan 0 ambigu. Jika ada, ulangi tahap penyebabnya dan selesaikan sendiri sebelum implement.
- Gate FAIL = berhenti dan lapor. "Proceed anyway", jawaban "yes" pada prompt checklist, dan "exploratory spike" tidak melewati gate.
- Gate tidak bisa dijalankan (`.specify/extensions.yml` hilang atau rusak, perintah guard tidak ada) = FAIL. Jangan lanjut diam-diam.
- Stamp tidak boleh ditulis tangan atau direkam mundur. `record-analyze` hanya dari laporan asli `speckit.analyze`.
- `Constitution Check` di `plan.md` wajib terisi. Pengecualian hanya dari maintainer.
- `speckit.bug.*` hanya untuk bug kecil tanpa perubahan kontrak.

## Source of truth (read first every session)

Berkas di `local/` tidak ikut clone. Jika tidak ada di sesi ini, tulis di laporan bahwa sumbernya tidak terbaca, lalu lanjut dengan `docs/decisions.md`.

- `local/ai/memory/FACTS.md` — current facts + the **tried-and-failed list**. Read before proposing any new approach.
- `docs/decisions.md` — load-bearing decisions (tracked in repo). **Check before "fixing" something that looks wrong.**
- `local/ai/memory/status.md` — what's done / blocked / next. Baca bagian Now, Next, dan Blocked; detail lain bila perlu.

## Domain model

- Pakai skill `domain-modeling` saat mengubah istilah, menyunting `docs/GLOSSARY.md`, atau mencatat ADR.
- Glosarium tinggal di `docs/GLOSSARY.md`.
- Keputusan tinggal di `docs/decisions.md`. Jangan buat `docs/adr/`.

## Build & run

```bash
# Inti Rust (stabil)
cargo test  --manifest-path code/opg-core/Cargo.toml
cargo test  --manifest-path code/opg-net/Cargo.toml
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo fmt   --manifest-path code/opg-core/Cargo.toml --all -- --check

# CLI
cargo run --manifest-path code/opg-cli/Cargo.toml -- info
cargo run --manifest-path code/opg-cli/Cargo.toml -- pair-code
cargo run --manifest-path code/opg-cli/Cargo.toml -- keygen

# Desktop/Tauri (eksperimental)
(cd code/desktop-dashboard/src-tauri && cargo test)

# Android (eksperimental): bangun dulu pustaka host opg-core; --rerun agar Gradle tidak melewati tes sebagai UP-TO-DATE
cargo build --manifest-path code/opg-core/Cargo.toml --lib
cd code/android-agent && ./gradlew testDebugUnitTest --rerun
```

Review CodeRabbit tidak berjalan otomatis di repo ini (bintang kurang dari 10). Picu manual lewat kotak "Trigger review" di tiap PR.

## Project structure

- `code/opg-core/` — inti Rust: kripto E2E, pairing, policy, storage.
- `code/opg-net/` — transport LAN/RP0 dan framing.
- `code/opg-cli/` — CLI diagnosa dan utilitas kunci.
- `code/android-agent/` — agen Android Kotlin + shim native.
- `code/ios-agent/Pagari/` — agen iOS awal Swift.
- `code/desktop-dashboard/` — dashboard Tauri + React.
- `code/remote/tsnetshim/` — shim Tailscale opsional.
- `specs/` — kontrak fitur (`spec.md`, `plan.md`, `tasks.md`).
- `docs/` — arsitektur, merek, dan `docs/decisions.md`.
- `.github/workflows/` — CI core, Android, desktop.
- `local/` — memory, handoff, research, dan draf. Lokal, gitignored.

## Catatan pengujian

- Hasil resmi (langkah uji, hasil lulus atau gagal, versi aplikasi, penyebab bug) disimpan di folder spec atau bug masing-masing, tracked, dan ikut ditinjau di PR. Hapus data pribadi dulu.
- Catatan mentah (sandi uji, alamat IP, nama Wi-Fi, ID perangkat, log, tangkapan layar) tetap di `local/` dan tidak masuk repo.

## Key decisions (DO NOT change without discussion)

- Arsitektur dasar beku: ubah hanya dengan spec dan persetujuan maintainer.
- Kontrak aditif; perubahan yang memutus wajib naikkan versi protokol + migrasi + rollback.
- Kripto dan protokol tetap di `opg-core`/`opg-net`; shim native tipis.
- Tanpa server developer (RP0), local-first, E2E.
- Alur SpecKit* wajib dan tidak boleh dilewati (lihat bagian "Alur SpecKit*").
- Rujukan: `.specify/memory/constitution.md` dan `docs/decisions.md`.

## Gotcha

- `.git/index.lock` bisa dipegang proses lain. Cek dengan `lsof` sebelum menganggapnya sisa.
- Build ulang bundle desktop debug bisa menimpa bundle uji. Cek dulu sebelum membuka profil uji.

## Memory ritual (MANDATORY at end of session)

1. Update `docs/decisions.md` if any load-bearing decision was made/changed (date + WHY + impact).
2. Update `local/ai/memory/status.md` if phase progress changed.
3. Mark superseded entries `status: superseded` — don't delete history.
4. Catat pendekatan gagal berulang di `local/ai/memory/FACTS.md` bagian Tried & failed.

## Compaction instructions

Preserve: FACTS.md in full, the source-of-truth pointers, Key decisions, current task context, and any file paths/line numbers in the active task. Drop: verbose tool output, intermediate search results, already-committed diffs.