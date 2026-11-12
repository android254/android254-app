# Phase 17: Specification

## Requirements

### R1. Fake conditions control
- `FakeConditions` holds a `FakeConditionsState` with `latency`, `readFailure`, `writeFailure`, `offline` and `pageSize`, exposed as a `StateFlow` and replaced with `set(state)`.
- The defaults are no latency, no failures, online and a page size of 50, so a fake built without conditions behaves as it does today.
- `core/testing` keeps its dependency rule: no Koin, Compose or test library in `dependencies`.
- **Check:** `FakeConditionsTest` in `core/testing/test/conditions/`, and `core/testing/module.yaml` shows no new dependency.

### R2. Reads honour the conditions
- All 11 fake repositories wait for `latency` before a read's first emission.
- With `readFailure` set, each read follows its interface's KDoc for a failure with no cache: `Flow<DomainResult<T>>` emits `Failure`, a list flow emits an empty list, a count emits 0, and an RSVP emits `NotResponded`.
- Changing the conditions changes what an open read emits next.
- With `offline` on and no `readFailure`, reads keep emitting, as cached data does.
- **Check:** the conditions tests in each `Fake…RepositoryTest`, using virtual time for latency.

### R3. Writes and refresh honour the conditions
- Every `suspend` function that returns `DomainResult` waits for `latency`.
- With `offline` on it returns `Failure(Network)`. Otherwise, with `writeFailure` set, it returns that failure.
- An injected failure wins over the fake's own rules, as a network failure comes before any server answer, and leaves the fake's state unchanged.
- With no injected failure, every result in the interface KDoc is unchanged.
- **Check:** the conditions tests in each `Fake…RepositoryTest`.

### R4. Paged reads honour the conditions
- Every paged fake serves pages of `pageSize` items in the KDoc's order, so a list longer than `pageSize` needs more than one load.
- A load waits for `latency`. With `readFailure` set it fails as `LoadState.Error` holding `DomainException(error)`.
- Setting `readFailure` after the first page leaves that page loaded and fails the append.
- Guest rules for paged reads are unchanged.
- **Check:** `FakePagingTest` in `core/testing/test/conditions/`, plus the paged tests in each fake's test.

### R5. RSVP on a full event
- `FakeRsvpRepository.rsvp` on a `Full` event returns `RsvpStatus.Waitlisted(position = 1)`, and issues no ticket.
- A second RSVP then fails with `Conflict`, and `cancelRsvp` gives `Cancelled`.
- An event with seats still gives `Going` and a ticket.
- **Check:** `FakeRsvpRepositoryTest`, using `Fixtures.fullEvent`.

### R6. Build flag
- `BuildFlags(isDebug)` is bound in Koin, and `isDebug` is false by default.
- On Android it is true only when the app is debuggable.
- iOS keeps the default, so the menu stays off there.
- **Check:** a Koin test in `shared/test/di/` for the default, and a Robolectric test for both Android flag values.

### R7. Debug menu access
- In a debug build, Profile's placeholder root shows a "Debug menu" button that opens the menu as a bottom sheet.
- With `isDebug` false the button isn't shown, and no deep link or other path opens the menu.
- **Check:** `PlaceholderRootViewModelTest` for both flag values, and the Profile test in `AppNavigationUiTest`.

### R8. Debug menu controls
- The menu shows the current conditions and sets: latency (None, 500 ms, 3 s), read failure and write failure (each None, Network, Forbidden, Unknown), Offline, and Small pages (a page size of 2).
- A Reset action restores the defaults.
- Each change applies to the one `FakeConditions` every fake shares, right away and with no rebuild. Paged lists pick it up on their next load.
- Conditions last until the process ends, or until Reset.
- Its strings live in `strings.xml`, and it reuses `core/ui` components.
- **Check:** `DebugMenuViewModelTest`, and previews of `DebugMenuContent`.

### R9. Offline reaches the connectivity monitor
- With `offline` on, the bound `ConnectivityMonitor` emits `false`. With it off, it emits the real monitor's value.
- With default conditions, including in release builds, the monitor behaves as it does today.
- **Check:** `DebugConnectivityMonitorTest` in `shared/test/debug/`, and `shared/test@android/di/DataWiringTest.kt` still passes.

### R10. `safeRequest` coverage
- Tests cover every branch of `safeRequest`: cancellation is rethrown from the request, the decoder and the error-body read, an unexpected exception gives `Unknown`, and an `IOException` while decoding gives `Unreachable`.
- **Check:** `SafeRequestTest` in `core/network/test/result/`.

### R11. `AesGcmCipher` failure cases
- Tests show that a tampered value and a value encrypted under another key both throw on `decrypt`, and neither returns the plaintext.
- The AndroidKeyStore path stays untested on the host, and is recorded as a known hole for hardening.
- **Check:** `AesGcmCipherTest`, and the hole named in `docs/roadmap.md` under Hardening.

### R12. Compose UI test tooling
- Android tests in `shared/test@android/` can compose real Compose content on Robolectric, then find and tap nodes.
- `./kotlin test -p android`, which CI runs, runs these tests.
- **Check:** `AppShellUiTest` passes in `./kotlin test -m shared -p android`.

### R13. Shell behaviour under test
- `AppShellContent` shows the bar in the `Bar` layout and the rail in the `Rail` layout, reports a tab tap, and hides its navigation when `showsNavigation` is false.
- Through `AppNavigation`: tapping a tab shows that tab's root; pushing a detail hides the bar below 600dp; a sheet keeps the bar, and closing it pops it; the selected tab and its stack survive a state restore.
- **Check:** `AppShellUiTest` and `AppNavigationUiTest` in `shared/test@android/navigation/`.

### R14. Bottom sheet scene choice
- `BottomSheetSceneStrategy` gives a scene when the top entry has sheet metadata and something beneath it. It gives `null` for a top entry without that metadata, for a sheet alone, and for an empty list.
- Dismissing a shown sheet calls `onBack` once.
- **Check:** `BottomSheetSceneStrategyTest` in `core/navigation/test/`, and the sheet test in `AppNavigationUiTest`.

### R15. Coverage and docs
- `scripts/coverage.sh` reports at least 82%.
- By line: `SafeRequest.kt` at least 90%, and `AppShell.kt`, `AppNavigation.kt`, `AppSheet.kt`, `RememberNavigationState.kt` and `BottomSheetSceneStrategy.kt` each at least 70%.
- A file below its target is explained in the walkthrough, with no tests added only to raise the number.
- `core/testing/README.md`, `docs/roadmap.md` and the walkthrough reflect the phase.
- **Check:** `scripts/coverage.sh`, then per-file figures from `build/reports/coverage/coverage.xml` recorded in the walkthrough.

## Non-Functional Requirements

- **NF1. Tests stay fast:** latency tests use virtual time through `runTest`; no test waits on a real clock. Check by reading the tests.
- **NF2. Test results, not behaviour:** tests assert emitted values, returned results and what's on screen, not internal calls. Reviewer checks against `docs/preferences.md`.
- **NF3. No device needed:** nothing in this phase boots an emulator or uses `adb` unless the user agrees first.
- **NF4. iOS deferred:** common code added here isn't compiled for iOS, and the walkthrough says so.
