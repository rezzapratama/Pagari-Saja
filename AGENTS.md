# open-parental-guard — Agent Instructions

> Behavioral guidelines below adapted from
> [andrej-karpathy-skills](https://github.com/forrestchang/andrej-karpathy-skills) (MIT).

## Product goal

A parental control application functionally comparable to AirDroid Parental Control, with **no developer-operated server**. Devices connect directly over Wi-Fi when on the same network, with smart network switching. Tailscale runs natively on the child's phone. Product brand: **"Pagari Saja"**.

## Language & communication

- **Respond to the user in Indonesian** unless explicitly asked otherwise.
- Keep code, commit messages, CLI flags, technical identifiers, and this file's instructions in English.
- When writing UI copy or user-facing documentation in Indonesian, strictly follow the canonical terms in `docs/GLOSSARY.md` (do not use banned synonyms).

## Skill discovery

- Before starting a non-trivial task, check available skills first.
- If no relevant skill exists, run `npx skills find "<keywords>"`.
- Verify install count and source reputation before installing any skill.
- Install skills with `npx skills add <owner/repo@skill>`.
- Record installed skills in `skills-lock.json`.
- For UI work, use **`impeccable`** first. Do not install other design skills without explicit user approval.

## How to work

**1. Think before coding.** State assumptions; if multiple interpretations exist, present them — don't pick silently. If ambiguity involves product goals or Rezza's decisions, ask once. Otherwise, pick the strongest interpretation and state the assumption.

**2. Prioritize simplicity.** Write the minimum amount of code necessary to solve the problem. Do not add speculative features, abstractions, or configurations unless clearly required by the current task or spec.

**3. Surgical changes.** Touch only what you must. Match existing style. Don't refactor what isn't broken. Remove only the orphans your change created.

**4. Goal-driven execution.** Turn each task into a verifiable success criterion, then loop until it's met.

**5. Commit and push.** Commit and push only when the user asks or has given standing approval, after verification passes, and with no secrets or build outputs included.

## UI work

- For UI work on the desktop dashboard and Android agent, use the **`impeccable`** skill — not other design skills. Check `DESIGN.md` before changing colors or tokens, and update `DESIGN.md` in the same PR.

## SpecKit* workflow (mandatory)

Full rules live in `.specify/memory/constitution.md` under "Alur SpecKit* (Wajib)". Summary:

- Any behavioral, public-contract, or architectural change in `code/` must go through the spec flow: `specify` → `clarify` → `plan` → `tasks` → `analyze` → `implement` → `review`. **Do not edit `code/` before `implement`.**
- Only advance to the next stage once the previous stage's artifact exists and its gate passes.
- `analyze` must have **0 CRITICAL** issues and **0 ambiguities**. If any exist, loop back to the root stage and resolve them **yourself** before implementing.
- **Gate FAIL = stop and report.** Phrases like "Proceed anyway", answering "yes" to a checklist prompt, or "exploratory spike" do not bypass a gate.
- A missing/broken gate (e.g., `.specify/extensions.yml` missing or corrupt, guard command unavailable) = **FAIL**. Do not proceed silently.
- Stamps must never be hand-written or backdated. `record-analyze` may only come from an actual `speckit.analyze` report.
- `Constitution Check` in `plan.md` must be filled out. Exceptions require maintainer approval.
- Use `speckit.bug.*` only for small bug fixes that do not alter contracts.

## Source of truth (read first every session)

Files under `local/` are gitignored and not included in fresh clones. If unavailable in the current session, explicitly state in your report that they could not be read, then proceed using `docs/decisions.md`.

- `local/ai/memory/FACTS.md` — current facts and the **tried-and-failed list**. Read before proposing any new approach.
- `docs/decisions.md` — load-bearing decisions (tracked in repo). **Check before "fixing" anything that looks wrong.**
- `local/ai/memory/status.md` — what's done / blocked / next. Read `Now`, `Next`, and `Blocked`; read the rest as needed.

## Domain model & glossary

- Use the `domain-modeling` skill when changing terms, editing `docs/GLOSSARY.md`, or recording decisions.
- Glossary lives in `docs/GLOSSARY.md`. Never create `docs/adr/` — decisions live in `docs/decisions.md`.
- Enforce exact canonical terminology (e.g., `Dashboard orang tua` ≠ server; `Perangkat anak` ≠ client/victim; `Kode pairing` = 6-digit one-time pairing code ≠ `PIN`; `PIN` = dashboard passphrase, min 6 chars; `Pelepasan` ≠ unpair; `Pemulihan` ≠ reset). Refer to `docs/GLOSSARY.md` for the full mapping and banned terms.

## Build & run

Run the relevant verification commands below for every package you touch before reporting a task complete:

```bash
# Rust core (stable)
cargo test --manifest-path code/opg-core/Cargo.toml
cargo test --manifest-path code/opg-net/Cargo.toml
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check

# CLI
cargo run --manifest-path code/opg-cli/Cargo.toml -- info
cargo run --manifest-path code/opg-cli/Cargo.toml -- pair-code
cargo run --manifest-path code/opg-cli/Cargo.toml -- keygen

# Desktop / Tauri (experimental)
(cd code/desktop-dashboard/src-tauri && cargo test)

# Desktop dashboard frontend (run for frontend-only changes)
(cd code/desktop-dashboard && npm test && npm run build)

# Android (experimental): build host opg-core lib first; use --rerun so Gradle does not skip tests as UP-TO-DATE
cargo build --manifest-path code/opg-core/Cargo.toml --lib
cd code/android-agent && ./gradlew testDebugUnitTest --rerun
```

CodeRabbit review does not run automatically on this repo (fewer than 10 stars). Trigger it manually via the "Trigger review" button on each PR.

## Project structure

- `code/opg-core/` — Rust core: E2E crypto, pairing, policy, storage.
- `code/opg-net/` — LAN/RP0 transport and framing.
- `code/opg-cli/` — diagnostics CLI and key utilities.
- `code/android-agent/` — Android agent (Kotlin + native shim).
- `code/ios-agent/Pagari/` — initial iOS agent (Swift).
- `code/desktop-dashboard/` — Tauri + React dashboard.
- `code/remote/tsnetshim/` — optional Tailscale shim.
- `specs/` — feature contracts (`spec.md`, `plan.md`, `tasks.md`).
- `docs/` — architecture, branding, `docs/GLOSSARY.md`, and `docs/decisions.md`.
- `.github/workflows/` — CI for core, Android, and desktop.
- `local/` — memory, handoffs, research, and drafts. Local only, gitignored.

## Testing notes

- Official results (test steps, pass/fail status, app version, bug root cause) go into the respective spec or bug folder, tracked and reviewed in the PR. Strip personal data first.
- Raw notes (test passwords, IP addresses, Wi-Fi SSIDs, device IDs, logs, screenshots) stay in `local/` and must never enter the repo.

## Key decisions (DO NOT change without discussion)

- Base architecture is frozen: change only via spec + maintainer approval.
- Contracts are additive; breaking changes require bumping the protocol version + migration + rollback plan.
- Cryptography and protocol stay in `opg-core`/`opg-net`; native shims stay thin.
- Zero developer server (RP0), local-first, E2E encrypted.
- SpecKit* workflow is mandatory and cannot be bypassed (see "SpecKit* workflow").
- References: `.specify/memory/constitution.md` and `docs/decisions.md`.

## Gotchas

- `.git/index.lock` may be held by another process. Check with `lsof` before assuming it is stale.
- Rebuilding the debug desktop bundle can overwrite the test bundle. Verify before opening a test profile.

## Memory ritual (MANDATORY at end of session)

1. Update `docs/decisions.md` if any load-bearing decision was made or changed (include date + WHY + impact).
2. Update `local/ai/memory/status.md` if phase progress changed.
3. Mark superseded entries as `status: superseded` — never delete history.
4. Record repeated failed approaches in `local/ai/memory/FACTS.md` under "Tried & failed".

## Compaction instructions

- Preserve: FACTS.md in full, source-of-truth pointers, Key decisions, current task context, and any file paths/line numbers in the active task.
- Drop: verbose tool output, intermediate search results, and already-committed diffs.
