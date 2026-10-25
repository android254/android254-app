# Phase 7: Walkthrough

## Current state

Tasks 1-2 done (Events, CollectEvents, toast controller and provider); tasks 3-6 remain. Next: task 3 (screen toast controller).
Known issues: iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` (xcode-select doesn't point at Xcode).

## How to verify

- Task 1: `./kotlin test -m ui -p iosSimulatorArm64` passes and both `EventsTest` tests show `Passed`.
- Task 2: same command; the four `ToastControllerTest` tests show `Passed`.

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

## Deviations from spec

None.
