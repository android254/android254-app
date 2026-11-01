# Phase 13: Walkthrough

## Current state

- Task 1 (module and JSON setup) is done and committed.
- Next: Task 2 (NetworkError, NetworkResult, safeRequest and envelopes).
- Known issues: iOS checks deferred (Xcode uninstalled); run `-p android` only. Use `kotlin.time.Instant` (built-in serializer, no annotation), not the deprecated `kotlinx.datetime.Instant` / `InstantIso8601Serializer`.

## How to verify

- Task 1: `./kotlin test -m network -p android` passes; `core/network/module.yaml` has no `//` or `koin` line.

## Changes by task

### Task 1: Module and JSON setup
- Added `core/network` to `project.yaml`; added five ktor entries to `libs.versions.toml` (between `ktor-client-okhttp` and `ktor-client-darwin`).
- New `core/network/module.yaml` (serialization set up as in `core/navigation`), `src/NetworkJson.kt`, `test/NetworkJsonTest.kt`, `README.md` (Public API empty; `NetworkJson` is internal).
- The first pass used `kotlinx.datetime.Instant` after a ClassCastException. The cause was applying `InstantIso8601Serializer` to a `kotlin.time.Instant` field. The fix round switched to `kotlin.time.Instant` with the built-in serializer.
- Reviewer NOTE: the task's Check doesn't need `./kotlin build`; the test run compiles the module.
- Tokens: implementer 64,339 · reviewer 21,595 · fix round 48,371 · re-review 11,475 · total 145,780.

## Deviations from spec

None.
