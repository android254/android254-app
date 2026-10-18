# Phase 2: Branch rules and CI lint

## Goal

Protect `main` and future release branches with rules ported from the droidconKE app, and add ktlint and detekt as required CI checks. Without them, three developers start merging into `main` in parallel tracks this sprint with no style or static-analysis gate.

## What This Phase Delivers

- A lint script that runs pinned, checksum-verified ktlint and detekt CLIs, the same way locally and in CI.
- ktlint and detekt configuration ported from droidconKE (`.editorconfig`, `detekt.yml`), adapted to this Kotlin Toolchain project. The current codebase passes with no baseline.
- A `Lint` job in CI, plus workflow hardening: read-only token, `merge_group` trigger, and a concurrency group keyed on the workflow name.
- `.github/CODEOWNERS` with @donald-okara as owner of everything.
- Branch rules kept as code in a reviewable, idempotent script that applies:
  - on `main`: the existing protection, plus the `Lint` required check, code-owner review, and a PR bypass for @donald-okara
  - repo auto-merge turned on
  - a ruleset blocking force-pushes on `releases/*`
- `CONTRIBUTING.md` and `docs/architecture.md` updated to describe the new checks and commands.

## Out of Scope

- Enabling a merge queue. The workflow gets the `merge_group` trigger so a queue can be switched on later without editing CI.
- The "two approvals for `core/*`" rule in CONTRIBUTING. Classic protection and rulesets can't vary approval counts by path, so it stays a review convention.
- droidconKE's other checks (spotless/copyright, Android Lint, Compose stability, screenshot tests, coverage, size check) and its release lane (fastlane, Play Store deploy).
- Lint for Swift code in `iosApp/`.

## Success Criteria

- `scripts/lint.sh` exits 0 on `main`, and non-zero when a ktlint or detekt violation is introduced.
- On a PR, CI shows `Tests (Android)`, `Build (Android)` and `Lint`, and all three are required to merge into `main`.
- `gh api repos/android254/android254-app/branches/main/protection` shows code-owner review on, the bypass list containing donald-okara, and `Lint` in the required checks.
- `gh api repos/android254/android254-app/rulesets` lists an active ruleset that blocks force-pushes on `refs/heads/releases/*`, and the repo has auto-merge on.

## Related Docs

- Contribution rules this phase enforces: `CONTRIBUTING.md` → Pull requests, Review and merge
- Commands and CI summary: `docs/architecture.md` → Build and test commands
- Testing and naming preferences: `docs/preferences.md`
- Source of the ported config: `../droidconKeKotlin` (`.editorconfig`, `detekt.yml`, `.github/workflows/pr.yml`)
