# Phase 17: Walkthrough

## Current state

- Done: Tasks 1 to 13. All 11 fakes honour `FakeConditions`, full events give a waiting list, the debug menu opens from Profile in debug builds, `safeRequest`'s cancellation and failure branches are tested, `AesGcmCipher` rejects tampered values and wrong keys, and `BottomSheetSceneStrategy`'s scene choice is tested.
- Paused: Tasks 14 to 16. Task 14's gate failed: the Kotlin Toolchain doesn't put library R classes on any module's unit-test classpath, so Compose UI can't run under Robolectric. See Deviations.
- Next: Task 17, run without Tasks 14 to 16. Its roadmap update should also add, under Hardening, the toolchain gap, the paused UI tests (R12 to R14), and a manual check of Tasks 15 and 16's scenarios on the Pixel Fold.
- Open: the toolchain gap is being reported to JetBrains (drafted 2026-11-11); link the issue here once filed. Retry Tasks 14 to 16 when the toolchain can run Compose UI tests. A JVM desktop target for Compose UI tests is the fallback to size.
- Open: nobody has viewed the `DebugMenuContent` previews or run the menu on a device. Check them in `/donatello:phase-review`, including font scale 2.0.
- Open: no committed test asserts `ConnectivityMonitor` resolves to `DebugConnectivityMonitor`. Task 16's harness could add it.
- Open: Task 11's 500-body cancellation test should cover `SafeRequest.kt` lines 71–72; Task 17's coverage run confirms it.
- Known: iOS builds and tests are deferred because Xcode is uninstalled, so common code added here isn't compiled for iOS.
- Known: this branch is cut from `main`, so it doesn't have the flaky-test fix on `fix/core-data-flaky-tests`. A flaky `core/data` failure may come from that.
- Open: the 82% coverage target comes from the 4 Nov report, not a fresh run. Task 17 measures it.

## How to verify

- Tasks 1 to 5: `./kotlin test -m testing -p android`
- Tasks 6 to 8: `./kotlin test -m shared -p android`
- Task 10: `./kotlin test -m shared -p android`
- Task 9: `./kotlin build -m shared -p android`, then open the `DebugMenuContent` previews in Android Studio at font scale 2.0.
- Task 11: `./kotlin test -m network -p android`
- Task 12: `./kotlin test -m local -p android`
- Task 13: `./kotlin test -m navigation -p android`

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

### Task 9: `DebugMenuContent`
- Added `shared/src/debug/DebugMenuScreen.kt` and 14 `debug_menu_*` strings with `Android254Strings` accessors. No new component. Read and write failures share one set of labels.
- One fix round: the content now scrolls, because Reset could be unreachable on a short sheet at 200% font.
- Previews compiled, but nobody has viewed them, because no Android Studio was available to the agents. By reading `SegmentedButton`, labels truncate with an ellipsis, and "Forbidden" will likely truncate at 200% on a 360dp phone.
- NOTE: the failure groups use four segments, against `core/ui/README.md`'s "two or three" guidance. R8 asks for four options and the task adds no component, so the reviewer accepted it.

### Task 10: Open the debug menu from Profile
- Added `DebugMenuKey`, registered and named `"DebugMenu"`, with `DebugMenuRoute` and its navigation entry. `PlaceholderRootViewModel` takes `isDebugBuild`, and `PlaceholderRootContent` shows a "Debug menu" button on Profile in debug builds.
- `OpenDebugMenuClicked` only navigates when `showDebugMenu` is true. The task text had it emit unconditionally, but this fits R7's "no other path", and a release-build test covers it.
- `AppModuleTest`'s entry installer count went from 8 to 9.
- R7's Profile test in `AppNavigationUiTest` comes with Task 16.

### Task 11: `safeRequest` tests
- Added `core/network/test/result/SafeRequestTest.kt` with six tests that call `safeRequest` directly over a `MockEngine` client. No production code changed.
- The 500-body cancellation case is reachable through `MockEngine` by responding with a `ByteChannel` cancelled with `CancellationException`.
- Reviewer NOTE: coverage wasn't measured, so lines 71–72 being hit is plausible but unconfirmed until Task 17.

### Task 12: `AesGcmCipher` tests
- Added `decryptRejectsCiphertextWithOneByteFlipped` and `decryptRejectsValueEncryptedUnderAnotherKey` to `core/local/test@android/secure/AesGcmCipherTest.kt`, with a `newAesKey()` helper. Both expect `AEADBadTagException`.
- Reviewer NOTE: `AesGcmCipherTest.kt:16` is missing a space after `=`; Task 17's `scripts/lint.sh --format` fixes it.
- Reviewer NOTE: R11's roadmap entry for the AndroidKeyStore path is Task 17's work.

### Task 13: `BottomSheetSceneStrategy` tests
- Added `core/navigation/test/BottomSheetSceneStrategyTest.kt` with five tests: a sheet over an entry gives an overlay scene; equal calls give equal scenes; a non-sheet top, a sheet alone and an empty list each give `null`.
- Sheet metadata comes from `sceneMetadataOf(SheetKey)`, the same call `navigation<K>` makes (`KoinNavigation.kt:31`), so the tests don't need `navigation<K>` wiring.
- Reviewer NOTE: R14's "dismissing a sheet calls onBack once" case belongs to Task 16's `AppNavigationUiTest`, as R14's Check names.

## Deviations from spec

### Tasks 14 to 16 paused: Compose UI tests can't run under the Kotlin Toolchain
- R12, R13 and R14's UI checks are not met. Task 14's gate stopped after these attempts:
  1. `$compose.uiTest` in `shared` `test-dependencies@android`. Robolectric: "Unable to resolve activity ... ComponentActivity". Adding `ui-test-manifest`, or a manifest in `shared/test@android/resources`, didn't help; the toolchain puts neither where Robolectric looks.
  2. Registering `ComponentActivity` with `shadowOf(packageManager).addOrUpdateActivity(...)` in a test helper fixed that. The next failure was `NoClassDefFoundError: androidx/customview/poolingcontainer/R$id` when `ComposeView` is created.
  3. The same test in `androidApp` (android/app, junit-4, Robolectric) failed with the same `R$id` error, so the app module doesn't expose merged resources to unit tests either.
- `./kotlin show settings` and the CLI 0.13.0 schema jars have no equivalent of Gradle's `includeAndroidResources`.
- The probe's files (test, helper, module.yaml diff) were reverted. Copies are in the session scratchpad, not the repo.
- Retry when the toolchain can include Android resources in unit tests. Start from the `ComponentActivity` registration helper.

- R2: `FakeAuthRepository.authState` ignores `latency` and `readFailure`. It can't carry a failure, and the task allows this. Its KDoc says why.
