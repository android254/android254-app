# Phase 17: Design

### One `FakeConditions`, shared like `FakeSession`
**Decision:** Every fake takes a `FakeConditions` as its last constructor parameter, defaulting to a new instance. The app binds one instance, so the debug menu moves every fake at once. A test that wants one repository failing gives only that fake its own instance.
**Why:** It follows the `FakeSession` pattern developers already know, and existing call sites keep compiling.
**Tradeoff:** The menu can't fail Events alone. That needs per-repository instances, which can be added later without changing the fakes.

### Reads and writes fail separately
**Decision:** `readFailure` covers `observe*` flows and paged loads. `writeFailure` covers every `suspend` call returning `DomainResult`, including `refresh`. `offline` fails those calls with `Network` and leaves reads alone.
**Why:** The common scenario is a failed RSVP over an event still on screen, and an app offline with a cache keeps showing data while refresh fails. One failure switch can't show either.
**Tradeoff:** Offline with an empty cache takes two settings: `offline` plus `readFailure = Network`.

### Injected failures come before a fake's own rules
**Decision:** An injected failure returns before guest, validation or lookup rules run, and changes no state.
**Why:** A network failure happens before the server can answer, so this matches the real repositories.
**Tradeoff:** A guest under `writeFailure` sees that failure, not `Unauthorized`.

### Debug menu in the app, in debug builds only
**Decision:** The user chose a debug menu over a one-line code change. It lives in `shared/src/debug/`, because `shared` is the module allowed to see `core/testing`. It opens as a `SheetKey` scene from a button on Profile's placeholder root, gated by `BuildFlags.isDebug`, with no deep link.
**Why:** Changing states without a rebuild is what the user asked for. One entry means one gate to test, and fakes must never be switchable in a release build.
**Tradeoff:** Play internal builds aren't debuggable, so beta testers don't get the menu. The Profile feature phase must keep an entry, or the menu becomes unreachable. The menu only controls repositories still on fakes.

### No new Koin ViewModel dependency for the menu
**Decision:** `DebugMenuRoute` gets `FakeConditions` with `koinInject`, then builds `DebugMenuViewModel` with lifecycle's `viewModel { }`.
**Why:** The catalog has no `koin-compose-viewmodel`, and one debug screen doesn't justify adding it.
**Tradeoff:** It departs from the "`koinViewModel` once a ViewModel needs a dependency" rule. The first feature ViewModel with dependencies should settle this.

### `offline` also drives `ConnectivityMonitor`
**Decision:** `repositoryModule` binds `ConnectivityMonitor` to `DebugConnectivityMonitor`, which wraps `PlatformConnectivityMonitor` and reports offline while `offline` is on.
**Why:** Offline notes read `ConnectivityMonitor`, which is real even in fake mode. Without this, the menu's Offline would fail writes while the app claims to be online.
**Tradeoff:** The wrapper runs in release builds too. It passes the real value through, because nothing there can turn `offline` on. It goes when fakes leave the app in hardening.

### `isDebug` defaults to false, and iOS stays there
**Decision:** `appModule` binds `BuildFlags(isDebug = false)`. `androidContextModule` overrides it from `FLAG_DEBUGGABLE`. iOS gets no override this phase.
**Why:** A missed binding must leave the menu off. Xcode is uninstalled, so iOS code here couldn't be compiled.
**Tradeoff:** No debug menu on iOS until the iOS checks return.

### The waiting list position is always 1
**Decision:** An RSVP on a `Full` event returns `Waitlisted(position = 1)`.
**Why:** `RsvpRepository`'s KDoc asks for the waiting list, and the fake has no queue of other members. One fixed value keeps results deterministic.
**Tradeoff:** Waitlist positions other than 1 need a seeded `rsvps` map.

### Compose UI tests run on Robolectric, Android only
**Decision:** UI tests live in `shared/test@android/` and run on Robolectric, as `docs/preferences.md` allows for Android-only UI tests. Task 14 proves the tooling under the Kotlin Toolchain before more tests are written, and stops for a decision if it fails.
**Why:** The regressions that matter here (bar visibility, sheet dismiss, state restore) only show when composed, and CI's `Tests (Android)` runs these with no device.
**Tradeoff:** iOS shell behaviour stays untested. Tests through `AppNavigation` use placeholder screens, so feature phases will rewrite them as placeholders go.

### AndroidKeyStore stays out of host tests
**Decision:** `AesGcmCipherTest` gains tamper and wrong-key tests. The keystore path is left for real-device QA in hardening, with no fake JCA provider.
**Why:** A fake provider would test the fake, and wouldn't catch a phone failing to create a key.
**Tradeoff:** `AesGcmCipher.kt`'s line coverage barely moves, so R15 sets no target for it.
