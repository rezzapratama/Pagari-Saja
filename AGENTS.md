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
- For UI work, use **`impeccable`** first. Do not install other design skills without explicit user approval.

## How to work

**1. Think before coding.** State assumptions; if multiple interpretations exist, present them — don't pick silently. Pick the strongest interpretation and state the assumption; ask only when "Who decides" says so.

**2. Prioritize simplicity.** Write the minimum amount of code necessary to solve the problem. Do not add speculative features, abstractions, or configurations unless clearly required by the current task or spec.

**3. Surgical changes.** Touch only what you must. Match existing style. Don't refactor what isn't broken. Remove only the orphans your change created.

**4. Goal-driven execution.** Turn each task into a verifiable success criterion, then loop until it's met.

**5. Commit and push.** Commit and push to `claude/*` branches is allowed; other branches only when asked. Never force-push, never push to `main`. Only after verification passes, with no secrets or build outputs. The committed exceptions are `code/android-agent/app/libs/tsnetshim.aar` (rebuild: `code/remote/tsnetshim/README.md`), the generated Swift bindings (`code/ios-agent/README.md`), and the two final `.archify` diagram files (`docs/decisions.md`).

## Who decides

- The coordinator (the agent leading the project) decides technical matters, records the assumption, and decides each merge.
- The maintainer (Rezza, the repository owner) decides: constitution changes and gate exceptions, new architecture, new features, product goals, and irreversible steps other than merge.
- When a new or additional feature or function would complete or fix something, propose it in plain language (problem, benefit, risk, options). Write no spec or code for it until the maintainer decides.

## Review and merge

1. When available, run the read-only `pagari-code-review` skill on the diff first.
2. A PR that changes only documentation files (Markdown) needs only that subagent review. A PR that touches any other file, including JSON, scripts, workflows and config, also needs CodeRabbit: comment `@coderabbitai review` or use the "Trigger review" button (it does not start by itself on this repo).
3. Merge only when the required review has finished with no open findings on the latest head **and** every check is green. A neutral, skipped or quota-failed CodeRabbit review is not clean for a PR that needs it; wait for quota.

## UI work

- For UI work on the desktop dashboard and Android agent, use the **`impeccable`** skill — not other design skills. Check `DESIGN.md` before changing colors or tokens, and update `DESIGN.md` in the same PR.

## SpecKit* workflow (mandatory)

Full rules live in `.specify/memory/constitution.md` under "Alur SpecKit* (Wajib)": which changes need a spec, the stages, the gates, and the stamps. Read it before changing `code/`. These rules add to it:

- `analyze` passes only with **0 CRITICAL** findings and **0 findings in the Ambiguity category at any severity**. The guard script blocks only CRITICAL, so check ambiguity yourself before recording the stamp. A violation the maintainer approved (constitution, "Pengecualian disetujui") is reported under that name and does not count as CRITICAL.
- Resolve ambiguity with `speckit.clarify` (a subagent may run it); the coordinator decides the answers; then re-run `analyze`. After 3 rounds, take the remaining technical problems to the coordinator. The last `analyze` must still be 0/0.
- A **small bug** restores behavior that is already written down, changes no contract (Principle X) or architecture, and has a test that fails before the fix. Only such a bug may use `speckit.bug.*`, and the PR names that path.

## Source of truth (read first every session)

Files under `local/` are gitignored and not included in fresh clones. If unavailable in the current session, explicitly state in your report that they could not be read, then proceed using `docs/decisions.md`.

- `local/ai/memory/FACTS.md` — current facts and the **tried-and-failed list**. Read before proposing any new approach.
- `docs/decisions.md` — load-bearing decisions (tracked in repo). **Check before "fixing" anything that looks wrong.**
- `local/ai/memory/status.md` — what's done / blocked / next. Read `Now`, `Next`, and `Blocked`; read the rest as needed.

## Domain model & glossary

- Use the `domain-modeling` skill when changing terms, editing `docs/GLOSSARY.md`, or recording decisions.
- Glossary lives in `docs/GLOSSARY.md`. Never create `docs/adr/` — decisions live in `docs/decisions.md`.
- Use the canonical terms and avoid the banned ones listed there.

## Build & run

Run the relevant verification commands below for every package you touch before reporting a task complete:

```bash
# Rust crates (same as core-ci.yml): repeat for opg-core, opg-net, opg-cli
cargo fmt --manifest-path code/opg-core/Cargo.toml --all -- --check
cargo clippy --manifest-path code/opg-core/Cargo.toml --all-targets -- -D warnings
cargo test --manifest-path code/opg-core/Cargo.toml

# CLI smoke test
cargo run --manifest-path code/opg-cli/Cargo.toml -- info

# Desktop: any change under code/desktop-dashboard
(cd code/desktop-dashboard/src-tauri && cargo clippy --all-targets -- -D warnings && cargo test)
(cd code/desktop-dashboard && npm ci && npm test && npm run build)

# Android: any change under code/android-agent or code/opg-core.
# build-native.sh needs ANDROID_NDK_HOME; the host lib build is for unit tests.
code/scripts/check-strings-parity.sh
cargo build --manifest-path code/opg-core/Cargo.toml --lib
(cd code/android-agent && ./scripts/build-native.sh && ./gradlew assembleDebug testDebugUnitTest --rerun lint)

# tsnetshim (no CI job)
(cd code/remote/tsnetshim && gofmt -l . && go vet ./... && go test ./...)
```

For Android service changes, also run the instrumented tests when an emulator or device is available, and write the result in the PR.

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

## Key decisions

The non-negotiables are the Core Principles in `.specify/memory/constitution.md`; past choices are in `docs/decisions.md`. Do not change either without the maintainer.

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
