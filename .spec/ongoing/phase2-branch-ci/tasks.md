# Phase 2: Tasks

```
1. Lint script with pinned ktlint and detekt
   └─> 2. Port lint config and fix existing violations
         └─> 3. Lint job and workflow hardening in CI
4. CODEOWNERS (independent)
5. Branch rules script (dry run by default)
   └─> 6. Docs: CONTRIBUTING and architecture
         └─> 7. Apply branch rules (main session, after 1–6 are merged, user confirms)
```

---

### Task 1: Lint script with pinned ktlint and detekt
**Serves:** R1, NF2
**Files:** `scripts/lint.sh`

- [x] Create the executable `scripts/lint.sh` (`#!/usr/bin/env bash`, `set -euo pipefail`). Pin `KTLINT_VERSION` (latest stable from `gh release view --repo pinterest/ktlint`) and `DETEKT_VERSION=1.23.8` at the top, each with its SHA-256. Get each SHA-256 by downloading the release asset once and running `shasum -a 256`. Assets: ktlint's `ktlint` binary, and detekt's `detekt-cli-<version>-all.jar`.
- [x] Add `fetch_tool <name> <url> <sha256>`. It downloads into `${XDG_CACHE_HOME:-$HOME/.cache}/android254-lint/<name>-<version>`, verifies the checksum (`shasum -a 256 -c`, or `sha256sum -c` when `shasum` is missing), deletes the file and exits 1 on a mismatch, and skips the download when a verified file already exists.
- [x] With no arguments, run ktlint over `**/*.kt` and `**/*.kts`, excluding `**/build/**`, then detekt with `--input` set to the repo root, `--excludes '**/build/**'`, `--build-upon-default-config`, and `--config config/detekt/detekt.yml` (only if the file exists, because Task 2 creates it). Write reports to `build/reports/lint/` (ktlint `--reporter=plain` and `checkstyle`, detekt `html`). Record each tool's exit code, run both tools, and exit 1 if either failed.
- [x] `--format` runs only `ktlint --format` with the same globs. Any other argument prints usage and exits 2.
- [x] Run both tools through `java -jar` (ktlint's binary is also a jar), so the script works wherever Java 17+ is on `PATH`. If `java -version` reports below 17, print a clear error and exit 1.
- [x] If detekt 1.23.8 crashes parsing this project's Kotlin (not just reporting violations), stop and report it. Don't switch versions on your own; the main session decides on the 2.0 alpha fallback (see design.md).
- [x] Check: `scripts/lint.sh; echo $?` runs both tools and prints their results; a non-zero exit is expected until Task 2. Run it again and confirm nothing is downloaded. Change one hash character, run it, and confirm the checksum error, then restore the hash.
- [x] Commit: `ci: add pinned ktlint and detekt lint script`

### Task 2: Port lint config and fix existing violations
**Serves:** R2
**Files:** `.editorconfig`, `config/detekt/detekt.yml`, any `*.kt`/`*.kts` with violations

- [x] Create `.editorconfig` from `../droidconKeKotlin/.editorconfig`: `[*.{kt,kts}]` with `max_line_length=off`, `ktlint_function_naming_ignore_when_annotated_with=Composable,Test`, `ktlint_standard_no-wildcard-imports = disabled`, `ktlint_standard_package-name = disabled`. Leave out `insert_final_newline=false`; files keep their final newline. Also add `root = true` and `[*] charset = utf-8, end_of_line = lf, insert_final_newline = true`.
- [x] Create `config/detekt/detekt.yml` from `../droidconKeKotlin/detekt.yml`, keeping only entries that differ from detekt 1.23.8's defaults (the script uses `--build-upon-default-config`). Make sure it has: `naming>FunctionNaming>ignoreAnnotated: ['Composable']`, `complexity>LongParameterList>ignoreAnnotated: ['Composable']`, `style>MagicNumber>ignoreAnnotated: ['Preview']`, `style>UnusedPrivateMember>ignoreAnnotated: ['Preview']`. Remove anything that references Gradle tasks or droidconKE paths.
- [x] Run `scripts/lint.sh --format`, then `scripts/lint.sh`. Fix the remaining violations by hand. Don't add `@Suppress` or baseline files; if a violation can't be fixed without changing behaviour, stop and report it.
- [x] Check: `scripts/lint.sh; echo $?` prints `0`. `./kotlin build -m androidApp -p android` still passes. `git ls-files '*baseline*'` prints nothing.
- [x] Commit: `chore: port ktlint and detekt config and fix violations`

### Task 3: Lint job and workflow hardening in CI
**Serves:** R3, R4, NF1, NF2
**Files:** `.github/workflows/ci.yml`

- [x] Change `on:` to `pull_request:`, `merge_group:`, and `push: branches: [main]`. Add a comment that `merge_group` is there so a merge queue can be enabled later.
- [x] Add top-level `permissions: contents: read`, and change the concurrency group to `${{ github.workflow }}-${{ github.ref }}`, keeping `cancel-in-progress: true`.
- [x] Add a job `lint` with `name: Lint` on `ubuntu-latest`, `timeout-minutes: 10`. Steps: `actions/checkout@v4`; `actions/setup-java@v4` with `distribution: zulu`, `java-version: '21'`; `actions/cache@v4` on `~/.cache/android254-lint` keyed on `hashFiles('scripts/lint.sh')`; `run: scripts/lint.sh`; on `if: failure()`, `actions/upload-artifact@v4` with `name: lint-reports`, `path: build/reports/lint/`, `if-no-files-found: ignore`.
- [x] Leave the `Tests (Android)` and `Build (Android)` job names and steps unchanged.
- [x] Check: `ruby -ryaml -e 'YAML.load_file(".github/workflows/ci.yml")'` exits 0, and `grep -n 'name: Lint\|merge_group\|contents: read' .github/workflows/ci.yml` shows all three.
- [x] Commit: `ci: add lint job and harden workflow permissions`

### Task 4: CODEOWNERS
**Serves:** R5
**Files:** `.github/CODEOWNERS`

- [x] Create `.github/CODEOWNERS` with a comment line pointing to `CONTRIBUTING.md` → Review and merge, and the rule `* @donald-okara`.
- [x] Check: once pushed, `gh api repos/android254/android254-app/codeowners/errors --jq '.errors | length'` (with `-f ref=<branch>`) prints `0`.
- [x] Commit: `chore: add CODEOWNERS`

### Task 5: Branch rules script (dry run by default)
**Serves:** R6
**Files:** `scripts/github/branch-rules.sh`

- [x] Create the executable `scripts/github/branch-rules.sh` (`set -euo pipefail`) with `REPO=android254/android254-app`. Flags: none or `--dry-run` prints each method, endpoint and JSON payload and sends nothing; `--apply` sends them. Anything else prints usage and exits 2.
- [x] Payload 1: `PUT repos/$REPO/branches/main/protection` with `required_status_checks {strict: true, checks: [{context: "Tests (Android)", app_id: 15368}, {context: "Build (Android)", app_id: 15368}, {context: "Lint", app_id: 15368}] (pinned to GitHub Actions, matching the live checks)}`, `enforce_admins: false`, `required_pull_request_reviews {required_approving_review_count: 1, dismiss_stale_reviews: true, require_code_owner_reviews: true, require_last_push_approval: false, bypass_pull_request_allowances {users: ["donald-okara"]}}`, `restrictions: null`, `required_linear_history: true`, `allow_force_pushes: false`, `allow_deletions: false`, `required_conversation_resolution: true`.
- [x] Payload 2: `PATCH repos/$REPO` with `{"allow_auto_merge": true}` only.
- [x] Payload 3: a ruleset named `releases`, `target: branch`, `enforcement: active`, `conditions.ref_name.include: ["refs/heads/releases/*"]`, `exclude: []`, `rules: [{"type":"non_fast_forward"}]`. In `--apply` mode, look up an existing ruleset with that name (`gh api repos/$REPO/rulesets --jq '.[] | select(.name=="releases") | .id'`). `PUT` it if found, `POST` it if not. Build every payload in a heredoc and send it with `gh api --input -`.
- [x] Check: `scripts/github/branch-rules.sh` prints three requests whose payloads match the R6 list, `scripts/github/branch-rules.sh --bogus` exits 2, and `bash -n` passes. Do **not** run `--apply`.
- [x] Commit: `ci: add branch rules script`

### Task 6: Docs: CONTRIBUTING and architecture
**Serves:** R7
**Files:** `CONTRIBUTING.md`, `docs/architecture.md`

- [x] In `CONTRIBUTING.md` → Pull requests item 6, replace the "detekt and ktlint will be added as required checks later" sentence: the required checks are `Tests (Android)`, `Build (Android)` and `Lint`; run `scripts/lint.sh` before pushing (needs Java 17+), and `scripts/lint.sh --format` to auto-fix ktlint issues.
- [x] In `CONTRIBUTING.md` → Review and merge, add a bullet: code-owner review is required on `main` (owners in `.github/CODEOWNERS`), and auto-merge can be turned on once a PR is approved. Branch rules live in `scripts/github/branch-rules.sh`; change them there, not in the GitHub UI.
- [x] In `docs/architecture.md` → Build and test commands, add `scripts/lint.sh  # ktlint + detekt (Java 17+)` to the code block, and change the CI bullet to say GitHub Actions builds, tests and lints every PR.
- [x] Check: `grep -n 'scripts/lint.sh' CONTRIBUTING.md docs/architecture.md` matches in both files, and `grep -n 'will be added as required checks later' CONTRIBUTING.md` matches nothing.
- [x] Commit: `docs: document lint and branch rules`

### Task 7: Apply branch rules
**Serves:** R7
**Files:** none (GitHub settings)

This task runs in the main session, not through the implementer. It changes live repository settings, so it needs the user's explicit go-ahead.

- [ ] Confirm that Tasks 1–6 are merged to `main` and that the `Lint` job has run on `main`.
- [ ] Show the user the dry-run output of `scripts/github/branch-rules.sh` and get their confirmation.
- [ ] Run `scripts/github/branch-rules.sh --apply`.
- [ ] Check: `gh api repos/android254/android254-app/branches/main/protection --jq '{checks: .required_status_checks.contexts, owners: .required_pull_request_reviews.require_code_owner_reviews, bypass: [.required_pull_request_reviews.bypass_pull_request_allowances.users[].login]}'` shows the three checks, `true`, and `["donald-okara"]`. `gh api repos/android254/android254-app --jq .allow_auto_merge` prints `true`. `gh api repos/android254/android254-app/rulesets --jq '.[].name'` lists `releases`. Run the script with `--apply` a second time and confirm the ruleset isn't duplicated.
