# Phase 2: Design

### Standalone lint CLIs behind one script
**Decision:** Run the standalone ktlint and detekt-cli releases from `scripts/lint.sh`, pinned and checksum-verified, instead of a Kotlin Toolchain plugin or a CI-only step.
**Why:** The Kotlin Toolchain has no lint integration (`./kotlin show checks` lists only `tests`), and Gradle plugins aren't an option. One script gives developers and CI the same check.
**Tradeoff:** Developers need Java 17+ on `PATH`, and the tools run outside `./kotlin check`. If the Toolchain gains a lint plugin later, the script can be replaced without changing the CI job's name.

### detekt 1.23.8 first, 2.0 alpha as fallback
**Decision:** Pin detekt 1.23.8, the latest stable release and the one droidconKE uses. Switch to the latest `2.0.0-alpha` only if 1.23.8 can't parse this project's Kotlin.
**Why:** Stable is preferred for a required check, but 1.23.8 was built against Kotlin 2.0 and the Toolchain ships a newer compiler.
**Tradeoff:** An alpha may change rule names and config. If it's needed, record it as a deviation in the walkthrough.

### No baseline
**Decision:** Fix existing violations when lint is switched on, and commit no baseline.
**Why:** At template stage there are about 10 Kotlin files, so starting clean costs little and avoids a baseline that only ever grows.
**Tradeoff:** Phase 1's branch will hit lint failures when it rebases on `main` and has to fix them then.

### Single code owner with a PR bypass
**Decision:** `.github/CODEOWNERS` is `* @donald-okara`. Code-owner review is required on `main`, and only donald-okara may bypass the PR requirement.
**Why:** It's the user's choice. One owner keeps the rule simple while the team is forming.
**Tradeoff:** Every PR from another developer waits on one reviewer. Adding owners later is a one-line change to CODEOWNERS.

### Branch rules as a script, with dry run as the default
**Decision:** Settings are applied by `scripts/github/branch-rules.sh` through `gh api`. It does nothing without `--apply`, and the main session runs `--apply` only after the user confirms.
**Why:** GitHub settings don't live in the repo. A script makes them reviewable in a PR and repeatable, and the dry-run default keeps an agent from changing live settings by accident.
**Tradeoff:** The script can drift from what's live if someone edits settings in the UI. Re-running it restores the scripted state.

### Classic protection for `main`, a ruleset for `releases/*`
**Decision:** Keep `main` on classic branch protection, as it is today. Use a repository ruleset for `releases/*`.
**Why:** `main` already has classic protection, and its required-check names match. Classic protection can only target existing branches through the REST API, while a ruleset can target the `releases/*` pattern before any release branch exists.
**Tradeoff:** Rules live in two places in the GitHub UI. Moving `main` to a ruleset (which a merge queue needs) is left for when a queue is switched on.

### Required `Lint` check added after the job exists
**Decision:** `Lint` is added to `main`'s required checks only after the workflow with the `Lint` job is merged.
**Why:** Requiring a check that no workflow on `main` produces blocks every other open PR until it rebases.
**Tradeoff:** Branch rules are applied as the last step of the phase, so `main` runs briefly with lint in CI but not yet required.
