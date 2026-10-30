# Phase 9: Walkthrough

## Current state

- Closed 2026-10-30 (Android done; iOS carried over). Shipped: Sentry options tests with 0.2 trace sampling in production, the split `prepare`/`upload` mapping script for sentry-cli 3 (build AAB, prepare, rebuild, upload), an R8-minified Play bundle whose mapping uploads, toast action errors sent to Sentry, and a manual-dispatch `release.yml`. A release trace on the phone was deobfuscated (ANDROID-254-2, resolved).
- Open: the release build has no signing config (Task 5 used a debug-signed APK). `release.yml` hasn't run yet: it needs the `SENTRY_AUTH_TOKEN` repo secret, and `sentry-cli` is unpinned in CI.
- Open: an Android `Application` class should take over app-wide init (Sentry, PostHog) from `MainActivity`; not planned yet.
- Known environment: `sentry-cli` 3.8.2 at `/opt/homebrew/bin`; token from `~/.sentry_token` via `~/.zshrc`; phone is `-d 3099SH4010044054`. Xcode is uninstalled.
- Carried over:
  - Task 6: iOS build and test error (R6). Needs Xcode reinstalled and `DEVELOPER_DIR` set. Reapply the comma-free rename of the `SentryOptionsTest` release-string test name first.
- Deferred: other Sentry signals (replay, profiling, logs, feedback), alerts and `sentry-cli releases`/suspect commits, iOS dSYM upload, store submission and signing.

## How to verify

Phase as a whole (Android): `./kotlin test -p android` passes with `SentryOptionsTest`; `scripts/sentry-release-android.sh` with no argument builds the AAB, prepares, rebuilds and uploads one mapping (`UPLOADED <uuid>`), and the AAB lists `sentry-debug-meta.properties`; a debug-signed release build on the phone with a handled error shows real `MainActivity` frames in Sentry; `git grep -iE 'sntrys_|SENTRY_AUTH_TOKEN='` finds no values. Delete `androidApp/assets` afterwards. iOS (R6) isn't verifiable yet.

Per task:

- Task 1: `./kotlin test -p android` passes, and the log shows `SentryOptionsTest` started and completed.
- Task 2: `bash -n scripts/sentry-release-android.sh`; `scripts/sentry-release-android.sh prepare` writes `androidApp/assets/sentry-debug-meta.properties` with a lowercase UUID; `env -u SENTRY_AUTH_TOKEN scripts/sentry-release-android.sh upload` exits 1 with the token message. Delete `androidApp/assets` afterwards.
- Task 3: after `prepare` and `./kotlin package -m androidApp -p android -v release -f aab`, `build/tasks/_androidApp_bundleAndroid/gradle-project/build/_androidApp/outputs/mapping/release/mapping.txt` exists, and `unzip -l build/tasks/_androidApp_bundleAndroid/gradle-project/build/_androidApp/outputs/bundle/release/gradle-project-release.aab | grep sentry-debug-meta.properties` lists the asset. Delete `androidApp/assets` afterwards.
- Task 4: `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.
- Task 7: `ruby -ryaml -e 'YAML.load_file(ARGV[0])' .github/workflows/release.yml` parses (PyYAML isn't installed); the steps run in R2 order. To run it for real, trigger the workflow by hand and check that the AAB artifact uploads.
- Task 5: `scripts/sentry-release-android.sh` with no argument (or build AAB, `prepare`, rebuild, `upload`) prints sentry-cli's upload result. A release build signed with the debug key and run on the phone with a handled error at startup produces a Sentry issue whose app frames read like `ke.kotlinke.android254.MainActivity.onCreate(MainActivity.kt:35)`.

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

### Task 5: Real mapping upload and readable release trace
- Verified on the phone (Armor X10 Pro). A TEMP handled error in `MainActivity.onCreate` was sent from a release APK signed locally with the debug key, and it produced Sentry issue ANDROID-254-2 with the frame `ke.kotlinke.android254.MainActivity.onCreate(MainActivity.kt:35)`. Upload result: `UPLOADED d7af2697-482b-55b0-a2a7-4f073e75e2a1`. The trigger was removed, the asset deleted and the issue resolved.
- Fix: sentry-cli 3.8.2 has no `--uuid` on `debug-files upload` or `upload-proguard`. In `scripts/sentry-release-android.sh`, `prepare` now derives the UUID from the mapping (`upload-proguard --no-upload --write-properties`), and `upload` checks that the asset UUID matches the mapping before running `upload-proguard`. The default flow is build AAB, prepare, rebuild AAB, upload.
- `.github/workflows/release.yml` was reordered to match (fix round, after review found that `prepare` ran before the build). `docs/architecture.md` "Crash reporting" describes the new flow and CI order.
- The first two attempts were blocked by the environment: `sentry-cli` wasn't installed, then the unsigned release APK wouldn't install. Escalated to Sonnet.
- Reviewer NOTE: the full flow builds the AAB twice. The two mappings are assumed identical (the asset isn't an R8 input), and `upload` fails loudly if they aren't.
- Tokens: implementer ~59.6k + ~66.8k (blocked) + ~57.7k (Sonnet) + ~46.7k (Sonnet fix), reviewer ~17.1k + ~12.4k.

### Task 6: iOS build and test error (unconfirmed)
- Not done. The run was stopped partway because Xcode is being uninstalled (disk was down to about 1.1 GiB). All its changes were reverted: the TEMP trigger in `ViewController.kt`, the regenerated `project.pbxproj`, and the SwiftPM workspace files.
- Found before stopping: `SentryOptionsTest`'s backticked name `release string combines app id, version name and version code` was renamed without the commas. The rename suggests Kotlin/Native rejects commas in test names, so the iOS test build may need it. It was reverted along with the rest; reapply it when iOS is picked up.
- R6 (iOS crash reporting) stays unverified.

## Deviations from spec

- R2: the order is now build, `prepare`, rebuild, `upload`, not prepare, build, upload. sentry-cli 3.8.2 can't upload a mapping under a chosen UUID, so the UUID has to be derived from a built mapping (Task 5).
- R6: iOS crash reporting is unverified (Task 6 unconfirmed; Xcode was removed).
