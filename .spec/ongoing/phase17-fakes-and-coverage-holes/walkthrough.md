# Phase 17: Walkthrough

## Current state

- Done: Task 1 (`FakeConditions`, `FakePagingSource` and `pager` in `core/testing`) and Tasks 2 to 4 (all 11 fakes honour conditions). Task 5 added the waiting list on full events. Task 6 binds one `FakeConditions` in the app and wraps connectivity. Task 7 adds `BuildFlags`, and Task 8 adds `DebugMenuViewModel`. `scripts/lint.sh` was clean at Task 8.
- Next: Task 9, `DebugMenuContent`.
- Known: iOS builds and tests are deferred because Xcode is uninstalled, so common code added here isn't compiled for iOS.
- Known: this branch is cut from `main`, so it doesn't have the flaky-test fix on `fix/core-data-flaky-tests`. A flaky `core/data` failure may come from that.
- Open: the 82% coverage target comes from the 4 Nov report, not a fresh run. Task 17 measures it.

## How to verify

- Tasks 1 to 5: `./kotlin test -m testing -p android`
- Tasks 6 to 8: `./kotlin test -m shared -p android`

## Changes by task

### Task 1: `FakeConditions` and its helpers
- Added `core/testing/src/conditions/FakeConditions.kt` and `FakePaging.kt`, with `FakeConditionsTest` and `FakePagingTest`. `core/testing/README.md` has a "Simulating conditions" section. `module.yaml` is unchanged.
- The pager reads `pageSize` when it is created, and each load serves the `pageSize` current at that load, which matches the spec's "next load".
- The five-item test scrolls with `asSnapshot { scrollTo(...) }`, because `asSnapshot` otherwise stops at the prefetch distance.
- NOTE: only the in-order load uses `asSnapshot`. The failure cases use `TestPager`, because `asSnapshot` throws on errors, and it asserts the same results.
- Tokens: ~122k (implementer 100k, review 23k)

### Task 2: Event, RSVP and check-in fakes honour conditions
- `FakeEventRepository`, `FakeRsvpRepository` and `FakeCheckInRepository` take `conditions` as their last parameter, and use `read`, `call` and `pager`. The private paging sources and `PAGE_SIZE` are gone.
- Each write body moved into a private function (`rsvpIfAllowed` and similar), so its early returns still work.
- `EventRepository.syncWith` returns `Boolean`, not `DomainResult`, so it stays unwrapped, as R3's wording allows.
- Latency is tested in `FakeConditionsTest`, not per fake.
- NOTE: the reviewer didn't check whether any old test collected a read to completion. The suite passes, so none is broken.

### Task 3: Auth, member, chapter and topic fakes honour conditions
- The four fakes take `conditions` and use `read`, `call` and `pager`. `FakeMemberRepository` passes its guest check as `gate`.
- List reads whose KDoc says "Never fails" emit an empty list under `readFailure`. Writes whose KDoc says they never fail (`continueAsGuest`, `signOut`, `refresh`) honour `offline` and `writeFailure`, as R3 says.
- `scripts/lint.sh --format` also rewrapped `FakeCheckInRepositoryTest.kt`. `scripts/lint.sh` reports two Task 1 findings in `FakePaging.kt`, and Task 4 fixes them.
- NOTE: `FakeTopicRepository` has no refresh to wrap, because its interface has none.

### Task 4: Job, connection, talk and notification fakes honour conditions
- The four fakes take `conditions` and use `read`, `call` and `pager`. `observeUnreadCount` emits 0 under `readFailure`.
- `observeSavedJobIds` keeps the cached IDs under `readFailure`, on purpose, and a test covers it.
- `FakePagingSource` moved to its own file, and the `FakePaging.kt` lint findings are fixed with no suppressions.
- NOTE: the reviewer didn't check `observeSavedJobIds` against the `JobRepository` KDoc. `/donatello:phase-review` should confirm it.

### Task 5: RSVP on a full event joins the waiting list
- `FakeRsvpRepository.rsvp` returns `Waitlisted(position = 1)` on a `Full` event, before any ticket is issued. A second `rsvp` gives `Conflict` through the existing check.
- The class KDoc and `core/testing/README.md` are updated, with five new tests.

### Task 6: Bind one `FakeConditions` and wrap connectivity
- `repositoryModule` binds one `FakeConditions`, passes it to all 11 fakes, and binds `ConnectivityMonitor` to the new `DebugConnectivityMonitor` around `PlatformConnectivityMonitor`.
- Tests added: `DebugConnectivityMonitorTest` and a shared-conditions case in `RepositoryModuleTest`.
- A throwaway Robolectric probe confirmed `get<ConnectivityMonitor>()` resolves to `DebugConnectivityMonitor` on Android. No committed test asserts that yet. Task 16's harness starts the same graph and could add it.
- One fix round for an import-order lint failure.

### Task 7: `BuildFlags`
- Added `shared/src/di/BuildFlags.kt`. `appModule` binds `isDebug = false`, and `androidContextModule` overrides it from `FLAG_DEBUGGABLE`. iOS keeps the default.
- Tests added: `BuildFlagsTest` (common) and `AndroidBuildFlagsTest` (Robolectric), which sets and clears the flag explicitly.

### Task 8: `DebugMenuViewModel`
- Added `shared/src/debug/DebugMenuViewModel.kt` and `DebugMenuViewModelTest`. Each event rewrites `FakeConditions`, then rebuilds the UI state from it, so the menu always mirrors the conditions.
- A value the menu doesn't offer, such as 1 s of latency set from code, shows as None.

## Deviations from spec

- R2: `FakeAuthRepository.authState` ignores `latency` and `readFailure`. It can't carry a failure, and the task allows this. Its KDoc says why.
