# Phase 2: Walkthrough

## Current state

- Task 1 is done: `scripts/lint.sh` runs pinned ktlint 1.8.0 and detekt 1.23.8, and 1.23.8 reads this project's Kotlin without crashing.
- Next is Task 2 (port the config and fix the existing violations). Lint still exits 1 until then.
- Work is on `ci/lint-and-branch-rules`, stacked on `ci/branch-rules` (plan PR #149, issue #150). Rebase onto `main` after #149 merges.
- Open: run from the main checkout, the ktlint globs also lint the nested `.claude/worktrees/*`. CI isn't affected, but local runs are.
- Downloads are slow on this machine, so a first run with an empty cache takes minutes.

## How to verify

- `scripts/lint.sh; echo $?`: runs ktlint and then detekt, and prints `lint: ktlint exit=<n>, detekt exit=<n>`. It exits 0 only when both are clean (expected from Task 2 on). A second run downloads nothing.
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
- NOTE (reviewer): in the main checkout, ktlint's globs also reach `.claude/worktrees/*`.

## Deviations from spec

None.
