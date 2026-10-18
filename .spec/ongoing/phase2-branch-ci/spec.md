# Phase 2: Specification

## Requirements

### R1. One lint command for developers and CI
- `scripts/lint.sh` runs ktlint and then detekt over every Kotlin source (`*.kt`, `*.kts`) in the repo, excluding `build/` and other generated output.
- Tool versions are pinned in one place in the script. Each downloaded jar is verified against a pinned SHA-256 and cached outside the repo, so later runs don't download again.
- The script runs both tools even if the first one fails, prints the violations, and exits non-zero if either tool reported any.
- `scripts/lint.sh --format` runs ktlint's auto-format and nothing else.
- It needs only `bash`, `curl` and Java 17+ on `PATH`, and works on macOS and Ubuntu.
- **Check:** `scripts/lint.sh` exits 0 on a clean tree. After adding `val x = 1;` to any `.kt` file it exits non-zero and names the file. A second run doesn't download anything.

### R2. Lint configuration ported from droidconKE
- `.editorconfig` at the root carries droidconKE's ktlint settings: Composable and Test functions are exempt from function naming, `max_line_length` is off, wildcard imports and package-name checks are disabled. Anything that doesn't apply to a Kotlin Toolchain project is left out.
- `config/detekt/detekt.yml` is based on droidconKE's `detekt.yml` and applied on top of detekt's defaults. Composable functions are exempt from `FunctionNaming`, and Compose-incompatible defaults (e.g. `LongParameterList` for composables, `MagicNumber` in previews) are relaxed.
- No baseline files. Existing violations are fixed, not suppressed.
- **Check:** `scripts/lint.sh` exits 0 on the branch, and the repo has no `*baseline*.xml` file.

### R3. Lint runs as a required CI job
- `.github/workflows/ci.yml` has a job named exactly `Lint` that runs `scripts/lint.sh` on Java 21 and caches the downloaded tools.
- When the job fails, the ktlint and detekt reports are uploaded as an artifact.
- **Check:** A PR shows a `Lint` check, which fails when a violation is pushed and passes once it's fixed.

### R4. Hardened CI workflow
- `ci.yml` declares `permissions: contents: read` at the top level.
- It triggers on `pull_request`, `merge_group`, and `push` to `main`.
- The concurrency group is `${{ github.workflow }}-${{ github.ref }}`, with in-progress runs cancelled.
- Existing job names `Tests (Android)` and `Build (Android)` are unchanged, so the current required checks keep matching.
- **Check:** Read `ci.yml`; the CI run on the phase PR is green.

### R5. Code ownership
- `.github/CODEOWNERS` assigns every path to @donald-okara.
- **Check:** GitHub shows no CODEOWNERS errors on the file, and a PR requests review from @donald-okara automatically.

### R6. Branch rules as code
- `scripts/github/branch-rules.sh` applies these settings to `android254/android254-app` with `gh api`:
  - **`main` protection:** required checks `Tests (Android)`, `Build (Android)` and `Lint`, each pinned to GitHub Actions (app ID 15368, as the live checks already are), with branches kept up to date; 1 approval; stale approvals dismissed; code-owner review required; PR bypass for `donald-okara`; linear history; conversation resolution; no force-pushes; no deletion; admins not enforced.
  - **Repo:** auto-merge on; squash-only merges and branch deletion on merge stay as they are.
  - **Ruleset `releases`:** targets `refs/heads/releases/*`, enforcement active, blocks force-pushes (non-fast-forward).
- It's idempotent: running it twice leaves the same state, and an existing `releases` ruleset is updated, not duplicated.
- `--dry-run` prints each request and payload without sending anything. This is the default; changes are sent only with `--apply`.
- **Check:** `scripts/github/branch-rules.sh` (dry run) prints the three payloads, and they match this list.

### R7. Rules applied and documented
- The R6 settings are live on GitHub.
- `CONTRIBUTING.md` → Pull requests item 6 lists `Lint` as a required check and how to run `scripts/lint.sh` locally. Review and merge mentions code-owner review.
- `docs/architecture.md` → Build and test commands lists `scripts/lint.sh`, and the CI line mentions lint.
- **Check:** The `gh api` reads in the overview's success criteria return the expected values, and the two docs have the new lines.

## Non-Functional Requirements

- **NF1. Lint speed:** `scripts/lint.sh` finishes in under 60 s on CI with a warm cache. Check the `Lint` job duration on the phase PR.
- **NF2. Supply chain:** No tool is downloaded without a pinned version and SHA-256, and no third-party GitHub Action is added beyond those `ci.yml` already uses plus `actions/setup-java` and `actions/upload-artifact`. Read the script and workflow.
