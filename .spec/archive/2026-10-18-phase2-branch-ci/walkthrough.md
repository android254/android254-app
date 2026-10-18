# Phase 2: Walkthrough

## Current state

- **Shipped:**
  - `scripts/lint.sh` runs pinned ktlint 1.8.0 and detekt 1.23.8, with config ported from droidconKE and no baseline.
  - `Lint` is a required CI check, and the workflow is hardened.
  - CODEOWNERS is `* @donald-okara`.
  - Branch rules are kept as code in `scripts/github/branch-rules.sh` and have been live since 2026-10-18.
- **PRs:** plan #149, code #151 (closes #150). All 7 tasks done, none dropped or carried over.
- **Open:**
  - **iOS hasn't been built** since `ViewController()` was renamed to `viewController()`. Build it on a Mac with Xcode.
  - The `sha256sum` fallback in `lint.sh` has never run, because CI's Ubuntu runners have `shasum`.
  - Phase 1 (`phase1-core-ui-foundations`) has to pass `Lint`, and get code-owner approval, when it rebases on `main`.
- **Left for later:** merge queue (the workflow already has the `merge_group` trigger) and per-path approval counts (the two-approvals rule for `core/*` stays a review convention).

## How to verify

- `scripts/lint.sh; echo $?`: runs ktlint and then detekt, and prints `lint: ktlint exit=<n>, detekt exit=<n>`, and exits `0`. A second run downloads nothing.
- `scripts/lint.sh 2>&1 | grep -ciE 'deprecat|warning'` prints `0`, so detekt has no config warnings.
- `./kotlin build -m androidApp -p android` passes, and `git ls-files '*baseline*'` prints nothing.
- On the phase PR, the checks list shows `Lint` alongside `Tests (Android)` and `Build (Android)`. Push a violation and `Lint` fails, with a `lint-reports` artifact; fix it and `Lint` passes.
- `gh api "repos/android254/android254-app/codeowners/errors?ref=main" --jq '.errors | length'` prints `0`. GitHub doesn't request a review from the PR author, so the automatic request shows up only on other people's PRs.
- Live rules:
  - `gh api repos/android254/android254-app/branches/main/protection` shows:
    - the checks `Tests (Android)`, `Build (Android)` and `Lint`, each pinned to app 15368
    - code-owner review on, and bypass `["donald-okara"]`
    - 1 approval, stale approvals dismissed, strict, linear history, conversations resolved, no force-push or deletion
  - `gh api repos/android254/android254-app --jq .allow_auto_merge` prints `true`.
  - `gh api repos/android254/android254-app/rulesets` lists a single active `releases` ruleset (`refs/heads/releases/*`, `non_fast_forward`).
- `scripts/github/branch-rules.sh` (dry run) prints three requests: main protection with the three checks pinned to app 15368, the auto-merge PATCH, and the `releases` ruleset. `scripts/github/branch-rules.sh --bogus; echo $?` prints `2`.
- `scripts/lint.sh --bogus; echo $?` prints usage and `2`.

## Changes by task

### Task 1: Lint script with pinned ktlint and detekt
- Added `scripts/lint.sh`:
  - ktlint 1.8.0 (SHA-256 `a3fd6202…a3706d75`) and detekt-cli 1.23.8 (`2ce2ff95…c3d066c1`) are cached in `~/.cache/android254-lint`.
  - Downloads go to a `.part` file and are verified (`shasum`, falling back to `sha256sum`). A mismatch deletes the file and exits 1, and a cached file is re-verified before use.
  - It runs both tools, excludes `**/build/**`, and writes reports to `build/reports/lint/`.
  - `--format` runs ktlint only, and an unknown argument exits 2. It requires Java 17+.
- First run with no config: 8 ktlint violations in 5 files. detekt found 18 weighted issues (`InvalidPackageDeclaration`, `FunctionNaming`, `MatchingDeclarationName`, `WildcardImport`) and exited with code 2, meaning issues found, not a crash.
- The live checksum-mismatch test was skipped because the link is slow (it would re-download a 70 MB jar). The reviewer confirmed that code path by reading the script.
- NOTE (reviewer): the `sha256sum` fallback hasn't been run on Linux yet. The first CI run on Ubuntu will exercise it.
- NOTE (reviewer): in the main checkout, ktlint's globs also reach `.claude/worktrees/*`. This was fixed in a follow-up, approved by the user after Task 6:
  - ktlint excludes `!.claude/worktrees/**`.
  - detekt excludes `**/.claude/worktrees/**`. detekt matches excludes against absolute paths, so the first, relative pattern didn't work.
  - The reviewer checked both against a violating file in a nested worktree.

### Task 2: Port lint config and fix existing violations
- `.editorconfig`:
  - `root = true`, plus utf-8, lf and a final newline for all files.
  - For `*.kt`/`*.kts`: droidconKE's keys, with Composable and Test exempt from function naming, `max_line_length=off`, and the wildcard-import and package-name rules disabled.
  - droidconKE's `ktlint_no-wildcard-imports` key isn't recognised by ktlint 1.8.0, so it became `ktlint_standard_no-wildcard-imports`.
- `config/detekt/detekt.yml`:
  - It's droidconKE's file compared against detekt 1.23.8's defaults, keeping only real differences.
  - Rules that are deprecated or now enforced by the compiler were removed (`MissingWhenCase`, `RedundantElseInWhen`, `OptionalWhenBraces`, `LibraryCodeMustSpecifyReturnType`, `DuplicateCaseInWhenExpression`). So was `ForbiddenImport`, which pointed at droidconKE packages.
  - Renamed rules and keys: `MandatoryBracesIfStatements`→`BracesOnIfStatements`, `ComplexMethod`→`CyclomaticComplexMethod`, `LongParameterList` `functionThreshold`/`constructorThreshold`, `acceptableLength`, and `ignoreAnnotated`. Comma-separated strings became YAML arrays.
  - Added the four required `ignoreAnnotated` entries.
- Code fixes:
  - `ktlint --format` touched `shared/src/App.kt` (expanded the wildcard imports), `shared/src/Greeting.kt` and the iOS platform file.
  - For MatchingDeclarationName, the platform files were renamed to `shared/src@android/AndroidPlatform.kt` and `shared/src@ios/IOSPlatform.kt`.
  - For FunctionNaming, the iOS entry point `ViewController()` became `viewController()` (`iosApp/src/ViewController.kt`), and the Swift caller in `iosApp/src/iosApp.swift` became `ViewControllerKt.viewController()`.
- `InvalidPackageDeclaration` stays disabled, as in droidconKE's config, because the Toolchain's `src/` layout doesn't mirror packages.
- Review: the first review returned ISSUES because the config was a near-verbatim copy that printed about 21 deprecation warnings. It passed after one fix round. When the reviewer suggested removing some rules as defaults, the implementer showed that ComplexInterface, MethodOverloading, StringLiteralDuplication, CollapsibleIfStatements, NoTabs and UnusedImports are off by default, so enabling them is a real difference.
- NOTE (reviewer): some remaining entries may still just repeat defaults (test-path `excludes`, `ThrowsCount`). They're harmless. `BracesOnIfStatements` isn't in alphabetical order.
- NOTE: the iOS rename hasn't been built on iOS, because there's no Xcode on this machine.

### Task 3: Lint job and workflow hardening in CI
- `.github/workflows/ci.yml`:
  - Triggers are `pull_request`, `merge_group` (with a comment: it's there so a merge queue can be enabled later) and `push` to `main`.
  - Top-level `permissions: contents: read`, and the concurrency group is `${{ github.workflow }}-${{ github.ref }}`.
- New `lint` job named `Lint`:
  - ubuntu-latest, 10 min timeout; checkout@v4, then setup-java@v4 (zulu 21).
  - cache@v4 on `~/.cache/android254-lint`, keyed `lint-${{ runner.os }}-<hash of scripts/lint.sh>`. The prefix was the implementer's choice.
  - Runs `scripts/lint.sh`. If it fails, upload-artifact@v4 uploads `lint-reports` from `build/reports/lint/`.
- The `Tests (Android)` and `Build (Android)` jobs are untouched. `scripts/lint.sh` is mode 100755 in git.
- NOTE (reviewer): actionlint wasn't available. NF1 (lint under 60 s on a warm cache) and the R3 check (a `Lint` check appears on the PR) can only be confirmed on the phase PR.

### Task 4: CODEOWNERS
- Added `.github/CODEOWNERS`: `# Code owners: review and merge rules are in CONTRIBUTING.md`, then `* @donald-okara`.
- The handle resolves (`gh api users/donald-okara`).
- The task's codeowners-errors API check was deferred, because the branch isn't pushed yet. Run it on the phase PR.

### Task 5: Branch rules script (dry run by default)
- Added `scripts/github/branch-rules.sh`:
  - With no flag or `--dry-run`, it prints each method, endpoint and payload and makes no network calls (verified with a `gh` stub that fails if called).
  - `--apply` sends them. Anything else exits 2.
  - Each payload is built in a quoted heredoc and sent with `gh api --method <M> <endpoint> --input -`.
- What it sends:
  - `PUT branches/main/protection`. Required checks use `checks` pinned to app ID 15368 (GitHub Actions) for `Tests (Android)`, `Build (Android)` and `Lint`.
  - `PATCH` the repo with only `{"allow_auto_merge": true}`.
  - The `releases` ruleset. In `--apply` mode it looks the ruleset up by name, then `PUT`s it by ID or `POST`s a new one.
- Compared with `main`'s live protection (read-only `gh api` GET), the only changes are `Lint` added, code-owner review on, and bypass for donald-okara. Nothing else is weakened.
- Review: the first review returned ISSUES because the payload used `contexts`, which drops the live pinning to GitHub Actions. It passed after one fix round. R6 and the Task 5 text were updated to require pinned checks; the plan had said `contexts`.
- NOTE (reviewer): with `set -e`, a failed ruleset lookup aborts the run instead of `POST`ing a duplicate. A failure partway through leaves the settings partly applied, but re-running is safe.
- `--apply` hasn't been run, and no GitHub write calls have been made.

### Task 6: Docs: CONTRIBUTING and architecture
- `CONTRIBUTING.md`:
  - Pull requests item 6 now lists the required checks `Tests (Android)`, `Build (Android)` and `Lint`, and says to run `scripts/lint.sh` (Java 17+) before pushing and `scripts/lint.sh --format` to auto-fix ktlint issues.
  - Review and merge has new bullets: code-owner review on `main` (`.github/CODEOWNERS`), auto-merge once a PR is approved, and that branch rules live in `scripts/github/branch-rules.sh`, not the GitHub UI.
- `docs/architecture.md`: added `scripts/lint.sh  # ktlint + detekt (Java 17+)` to the commands, and the CI bullet now says GitHub Actions builds, tests and lints every PR.
- NOTE (reviewer): the docs describe code-owner review and auto-merge, which only become true once Task 7 applies the rules. Apply them soon after the merge.
- NOTE (reviewer): the `#` comment on the new architecture command line is one column out of alignment. Cosmetic.

### Task 7: Apply branch rules
- #151 merged as `1c337be`. CI on `main` for that commit passed: Tests, Build and Lint.
- After the user confirmed the dry run, `scripts/github/branch-rules.sh --apply` ran on 2026-10-18.
- The live state matches R6 (see How to verify). The `releases` ruleset is ID 25348662.
- Running `--apply` a second time sent `PUT rulesets/25348662` and left exactly 1 ruleset, so the script is idempotent.
- CI on PR #151: `Lint` took 19 s on the first, cold-cache run (NF1 is under 60 s). Tests took 2m16s and Build 2m44s.

## Deviations from spec

None.
