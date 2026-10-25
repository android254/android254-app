# Phase 7: Walkthrough

## Current state

Task 1 done (Events, CollectEvents, module deps); tasks 2-6 remain. Next: task 2 (toast controller and provider).
Known issues: iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` (xcode-select doesn't point at Xcode).

## How to verify

- Task 1: `./kotlin test -m ui -p iosSimulatorArm64` passes and both `EventsTest` tests show `Passed`.

## Changes by task

### Task 1: Events, CollectEvents and module dependencies
- `core/ui/module.yaml`: added coroutines-core and lifecycle-runtime-compose dependencies, plus coroutines-test as a test dependency.
- Added `core/ui/src/effects/Events.kt` and `core/ui/test/effects/EventsTest.kt`, copied from the ramble branch, with KDoc on all public members.
- Fix round for missing KDoc, then escalated to Sonnet for ktlint formatting in `EventsTest.kt`.
- NOTE: the `CollectEvents` KDoc links `[rememberToastController]`, which lands in task 3; check that it resolves then.

## Deviations from spec

None.
