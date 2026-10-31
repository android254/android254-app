# Phase 7: Walkthrough

## Current state

Closed. All 6 tasks shipped: `Events`/`CollectEvents`, `ToastProvider`/`ToastController`, `rememberToastController` with screen and app-scoped toasts, README section, `App()` wiring, and lint (review 1 approved).
Open: the README never names the `ScreenToastController` class that R6 lists; the interactive preview omits the ramble's Column `horizontalAlignment` and needs a visual check; the toast in `App()` wasn't checked on a simulator.
Carried over: none. Deferred: see overview Out of Scope.
Known issues: iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` (xcode-select doesn't point at Xcode).

## How to verify

- Task 1: `./kotlin test -m ui -p iosSimulatorArm64` passes and both `EventsTest` tests show `Passed`.
- Task 2: same command; the four `ToastControllerTest` tests show `Passed`.
- Task 3: `./kotlin test -m ui -p iosSimulatorArm64` and `./kotlin build -m ui -p iosSimulatorArm64` pass; new test "dismissing screen toasts keeps the app-scoped one showing".
- Task 4: `grep -n "rememberToastController\|showAppScoped\|CollectEvents\|onActionError" core/ui/README.md` lists each name; `grep -c "rememberScreenToastController\|UiEffects" core/ui/README.md` prints 0.
- Task 5: `./kotlin build -m shared -p iosSimulatorArm64` and `./kotlin test -m shared -p iosSimulatorArm64` pass.
- Task 6: `scripts/lint.sh` exits 0; `./kotlin test -m ui -p iosSimulatorArm64` passes.

## Changes by task

### Task 1: Events, CollectEvents and module dependencies
- `core/ui/module.yaml`: added coroutines-core and lifecycle-runtime-compose dependencies, plus coroutines-test as a test dependency.
- Added `core/ui/src/effects/Events.kt` and `core/ui/test/effects/EventsTest.kt`, copied from the ramble branch, with KDoc on all public members.
- Fix round for missing KDoc, then escalated to Sonnet for ktlint formatting in `EventsTest.kt`.
- NOTE: the `CollectEvents` KDoc links `[rememberToastController]`, which lands in task 3; check that it resolves then.

### Task 2: Toast controller, handle and provider
- Added `core/ui/src/effects/ToastController.kt` and `core/ui/test/effects/ToastControllerTest.kt` (4 tests), copied from the ramble branch minus task 3 pieces.
- KDoc of `ToastMessage`, `ToastController`, `LocalToastController` points at `ToastController.show` until task 3 adds the screen symbols; task 3 should update it.
- Fixed a missing `getValue` import and a `BracesOnIfStatements` lint error in the copied code.
- NOTE: `ToastProvider` has no preview yet; task 3's interactive preview covers it.
- NOTE: `ToastHandle.dismiss()` is documented as main-thread only.

### Task 3: Screen toast controller and interactive preview
- `ToastController.kt`: added `rememberToastController`, `ScreenToastController` (`show`, `showAppScoped`, internal `dismissScreenToasts`), the private `ToastProviderInteractivePreview` and its two enums; KDoc of `ToastMessage`/`LocalToastController` updated.
- `ToastControllerTest.kt`: added the screen/app-scoped dismissal test.
- Preview omits the ramble's Column `horizontalAlignment`; layout differs slightly, worth a visual check.
- `CollectEvents` KDoc link to `rememberToastController` now resolves (compile-checked only).

### Task 4: README
- `core/ui/README.md`: inserted `### Showing toasts from a screen: ToastProvider, Events and CollectEvents` before `### Toast host and motion`, copied from the ramble branch.
- NOTE: R6 lists `ScreenToastController.show`/`showAppScoped`, but the README documents them via `rememberToastController()` and never names the `ScreenToastController` class; a one-line mention could be added.

### Task 5: Wrap App in ToastProvider
- `shared/src/App.kt`: content of `Android254Theme` wrapped in `ToastProvider`; `rememberToastController()` read inside it; "Click me!" button also calls `toasts.show(ToastMessage("Toggled"))`.
- NOTE: the Button's onClick is hand-formatted; task 6 formatting may reflow it.
- NOTE: reviewer did not run shared tests or check on a simulator.

### Task 6: Format and lint
- `scripts/lint.sh --format` made no changes; `scripts/lint.sh` passed with no violations and no baseline. No file edits, so no review dispatched (nothing to review).

## Deviations from spec

None.
