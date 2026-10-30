# Phase 9: Walkthrough

## Current state

- Task 1 done: environment and trace sampling (1.0 debug, 0.2 release) come from tested helpers in `Sentry.kt`.
- Task 2 done: `scripts/sentry-release-android.sh` has `prepare` and `upload`; no argument runs preflight, prepare, release build, upload.
- Task 3 done: the release AAB (`./kotlin package -m androidApp -p android -v release -f aab`) is R8-minified, so the Gradle fallback isn't needed. The script builds and uploads the bundle's mapping.
- Task 4 done: toast action errors go to Sentry through `reportError` in `Sentry.kt`, wired in `App.kt`; `core/ui` stays Sentry-free.
- Task 7 done: `.github/workflows/release.yml` (manual trigger) runs prepare, bundle build, upload, and keeps the AAB as an artifact. It hasn't run on CI yet.
- Next: Tasks 5 and 6, which need the user (auth token and phone; Xcode and the simulator go-ahead). Then the phase is complete.
- Open: before the first CI run, add the `SENTRY_AUTH_TOKEN` repo secret.
- Known environment: a real `sentry-cli` is already on PATH (`/usr/bin` or `/bin`). Release mappings from both the APK and the bundle builds sit under `build/`. The permission classifier denied `env -u SENTRY_AUTH_TOKEN ... upload` for one agent.

## How to verify

- Task 1: `./kotlin test -p android` passes, and the log shows `SentryOptionsTest` started and completed.
- Task 2: `bash -n scripts/sentry-release-android.sh`; `scripts/sentry-release-android.sh prepare` writes `androidApp/assets/sentry-debug-meta.properties` with a lowercase UUID; `env -u SENTRY_AUTH_TOKEN scripts/sentry-release-android.sh upload` exits 1 with the token message. Delete `androidApp/assets` afterwards.
- Task 3: after `prepare` and `./kotlin package -m androidApp -p android -v release -f aab`, `build/tasks/_androidApp_bundleAndroid/gradle-project/build/_androidApp/outputs/mapping/release/mapping.txt` exists, and `unzip -l build/tasks/_androidApp_bundleAndroid/gradle-project/build/_androidApp/outputs/bundle/release/gradle-project-release.aab | grep sentry-debug-meta.properties` lists the asset. Delete `androidApp/assets` afterwards.
- Task 4: `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.
- Task 7: `ruby -ryaml -e 'YAML.load_file(ARGV[0])' .github/workflows/release.yml` parses (PyYAML isn't installed); the steps run in R2 order. To run it for real, trigger the workflow by hand and check that the AAB artifact uploads.

## Changes by task

### Task 1: Sentry options tests and production sampling
- `shared/src/monitoring/Sentry.kt`: added `sentryEnvironment(isDebug)` and `sentryTracesSampleRate(isDebug)`; `initSentry()` uses them instead of the inline values.
- `shared/test/monitoring/SentryOptionsTest.kt`: kotlin.test, with the five assertions from the task.
- `sentryRelease` takes `versionCode: String`, so the test passes `"1"`, not `1` (the task allowed for this).
- Reviewer NOTE: the `initSentry` wiring has no test; it is one call to each helper.
- Tokens: implementer ~50.2k, reviewer ~14.1k.

### Task 2: Split the mapping script
- `scripts/sentry-release-android.sh`: `prepare` writes the ProGuard UUID asset; `upload` checks the asset (and that its UUID is valid), mapping, `sentry-cli` and token, then runs `sentry-cli debug-files upload --type proguard`. Each failure prints one line and exits 1. The token goes only through the env var.
- The no-argument flow checks for `sentry-cli` and the token before `prepare`, so a missing token fails before the slow build.
- Fixed a pipefail bug, which the original script also had: with no `build/`, `find` aborted silently. The lookup now ends in `|| true`, so the "no mapping" message prints.
- `docs/architecture.md`: the "Crash reporting" bullet describes the two steps and the default flow.
- Reviewer NOTE: the missing-`sentry-cli` and missing-mapping paths weren't exercised, because a real `sentry-cli` and an old mapping are present. Neither the real upload nor the no-argument flow was run.
- Tokens: implementer ~62.2k, reviewer ~20.0k.

### Task 3: Minified Play bundle and its mapping
- The release AAB is R8-minified: app classes in its dex are renamed, and it writes its own `mapping.txt` under `_androidApp_bundleAndroid/.../outputs/mapping/release/`. Amper 0.13.0's AndroidSettings has no minify option, and none was needed, so `androidApp/module.yaml` is unchanged.
- `scripts/sentry-release-android.sh`: the no-argument flow runs `./kotlin package ... -v release -f aab`. `upload` searches only `*bundleAndroid*` mappings, so it no longer picks up the APK build's mapping, which is close in size but different.
- `docs/architecture.md`: "Crash reporting" gives the bundle command and its mapping path, and says the APK's mapping isn't used.
- The implementer's `env -u SENTRY_AUTH_TOKEN ... upload` check was denied by the permission classifier. That path is unchanged since Task 2, where it was verified.
- Tokens: implementer ~90.4k, reviewer ~16.4k.

### Task 4: Report toast action errors
- `shared/src/monitoring/Sentry.kt`: added top-level `reportError(throwable)`, which calls `Sentry.captureException`.
- `shared/src/App.kt`: content is wrapped in `ToastProvider(onActionError = ::reportError)`. `core/ui` is unchanged.
- No test added (the task asks for none); the wiring is checked by the build.
- Tokens: implementer ~50.9k, reviewer ~14.4k.

### Task 7: CI release workflow (optional)
- `.github/workflows/release.yml`: `workflow_dispatch` only, with `contents: read`. Steps: checkout, the Kotlin cache (as in ci.yml's build-android job, no setup-java), install sentry-cli, `prepare`, `./kotlin package -m androidApp -p android -v release -f aab`, `upload` (the token is set from `secrets.SENTRY_AUTH_TOKEN` on this step only), then upload the AAB artifact (`if-no-files-found: error`).
- The task's python3 YAML check couldn't run (PyYAML isn't installed), so a Ruby YAML parse was used instead.
- Reviewer NOTE: the artifact glob matches the local bundle layout; `if-no-files-found: error` will catch any mismatch on the first run.
- Reviewer NOTE: sentry-cli comes from the unpinned `curl -sL https://sentry.io/get-cli/ | bash`; pin a version later so runs are reproducible.
- Tokens: implementer ~50.5k, reviewer ~16.3k.

## Deviations from spec

None.
