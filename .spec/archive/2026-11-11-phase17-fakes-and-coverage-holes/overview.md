# Phase 17: Fakes and Coverage Holes

## Goal

Finish the Data layer sprint's testing groundwork before features start on 23 Nov. Every Loading, Error and Offline state must be reproducible on fakes, in tests and in the running app, and the risky shell and network code the roadmap lists as coverage holes must have tests that catch real regressions.

## What This Phase Delivers

- `FakeConditions` in `core/testing`: one control for latency, read failures, write failures, offline and page size, honoured by all 11 fake repositories.
- Multi-page paging in the fakes, so append loading and append errors can be shown.
- A realistic RSVP on a full event: the viewer lands on the waiting list.
- A debug menu in the running app, in debug builds, that changes those conditions without a rebuild.
- Compose UI test tooling for Android, running on Robolectric.
- Tests for `SafeRequest`, `AesGcmCipher`, `BottomSheetSceneStrategy`, `AppShell`, `AppNavigation`, `AppSheet` and `rememberNavigationState`.

## Out of Scope

- The AndroidKeyStore path in `AesGcmCipher`. A host JVM can't run it, so it goes to real-device QA in hardening.
- iOS: the debug menu stays off there, and iOS builds and tests stay deferred because Xcode is uninstalled.
- Beta and release builds: the menu is debug-only, so Play internal testers won't have it.
- An Empty toggle in the menu. Tests and previews already seed empty lists through fake constructors.
- Cross-fake state, such as an event's going count rising after an RSVP.
- Other coverage gaps not named in the roadmap (`HttpClientFactory`, `PostHogAnalytics`, `Sentry`).
- `core/platform` and real repositories.
- Screenshot tests.

## Success Criteria

- A test can make any fake repository slow, failing or offline with one `FakeConditions`, and flip it back mid-test.
- In a debug build on Android, a developer opens the debug menu from Profile, turns on read failures, and the fake-backed reads show failures with no rebuild.
- In a non-debug build, no path opens the menu.
- `./kotlin test -p android`, `scripts/lint.sh` and `./kotlin build -m androidApp -p android` pass.
- `scripts/coverage.sh` reports at least 82%, with the per-file targets in R15 met or their shortfall explained in the walkthrough.

## Related Docs

- `docs/roadmap.md`: Phase 2 → Track C (fakes) and the coverage-holes note.
- `docs/architecture.md`: Testing, Dependency injection, Navigation and the fake repository decisions.
- `core/testing/README.md` and `core/ui/README.md`.
- `docs/preferences.md`: Testing.
