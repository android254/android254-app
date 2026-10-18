# Requirements

Describes current behavior; updated as each phase is archived.

## Code quality
- `scripts/lint.sh` runs ktlint, then detekt, over every `*.kt` and `*.kts` file except `build/` output and nested `.claude/worktrees/`. It runs both tools and exits non-zero if either reports a violation.
- `scripts/lint.sh --format` runs only ktlint's auto-format. Any other argument exits 2. It needs `bash`, `curl` and Java 17+, on macOS or Linux.
- Tool versions are pinned in the script and verified by SHA-256 before use. Downloads are cached in `${XDG_CACHE_HOME:-~/.cache}/android254-lint`.
- ktlint settings live in `.editorconfig`, and detekt settings in `config/detekt/detekt.yml`, layered on detekt's defaults. Composable functions are exempt from naming and parameter-count rules, and Previews from magic-number and unused-member rules.
- No lint baseline files exist.

## CI
- `.github/workflows/ci.yml` runs on pull requests, merge groups, and pushes to `main`, with a read-only token. A newer run on the same ref cancels the older one.
- Jobs `Tests (Android)`, `Build (Android)` and `Lint` run on every PR. `Lint` uploads its reports when it fails.

## Repository rules
- `main`:
  - Requires `Tests (Android)`, `Build (Android)` and `Lint`, each pinned to GitHub Actions, with the branch up to date.
  - Requires 1 approval, with stale approvals dismissed, and code-owner review.
  - Requires linear history and resolved conversations.
  - Allows no force-pushes or deletion.
  - donald-okara may bypass the PR requirement. Admins aren't bound by the rules.
- Merges are squash-only, merged branches are deleted, and auto-merge is available.
- `releases/*` branches can't be force-pushed.
- `.github/CODEOWNERS` assigns every path to @donald-okara.
- These rules are applied by `scripts/github/branch-rules.sh --apply`.
