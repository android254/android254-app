# Phase 17: Tasks

Rules for every task: run Android only (`-p android`), since iOS checks are deferred. Don't boot an emulator or use `adb`. Send `./kotlin` output to a scratchpad log and grep it for failures.

```
1. FakeConditions and helpers
   ├─> 2. Event, Rsvp, CheckIn fakes ──> 5. Waitlist
   ├─> 3. Auth, Member, Chapter, Topic fakes
   └─> 4. Job, Connection, Talk, Notification fakes
         (2, 3, 4) ──> 6. App binding and DebugConnectivityMonitor
                         └─> 8. DebugMenuViewModel ──> 9. DebugMenuContent ──┐
7. BuildFlags ───────────────────────────────────────────────────────────> 10. Route, key, Profile entry
11. SafeRequest tests            (independent)
12. AesGcmCipher tests           (independent)
13. BottomSheetSceneStrategy tests (independent)
14. Compose UI tooling (gate) ──> 15. AppShell UI tests
                              └─> 16. AppNavigation UI tests (also needs 10)
All ──> 17. Coverage and docs
```

---

### Task 1: `FakeConditions` and its helpers
**Serves:** R1, R2, R3, R4, NF1
**Files:** `core/testing/src/conditions/FakeConditions.kt`, `core/testing/src/conditions/FakePaging.kt`, `core/testing/test/conditions/`, `core/testing/README.md`

- [x] Add `data class FakeConditionsState(latency: Duration = Duration.ZERO, readFailure: DomainError? = null, writeFailure: DomainError? = null, offline: Boolean = false, pageSize: Int = 50)`.
- [x] Add `class FakeConditions(initial: FakeConditionsState = FakeConditionsState())` with `val state: StateFlow<FakeConditionsState>` and `fun set(state: FakeConditionsState)`, shaped like `FakeSession`, with KDoc.
- [x] Add `internal suspend fun <T> FakeConditions.call(block: suspend () -> DomainResult<T>): DomainResult<T>`. It delays `latency`, returns `Failure(Network)` when `offline`, returns `Failure(writeFailure)` when set, and otherwise returns `block()`.
- [x] Add `internal fun <T> FakeConditions.read(whenFailed: (DomainError) -> T, source: Flow<T>): Flow<T>`. On each distinct `(latency, readFailure)` it restarts: delay `latency`, then emit `whenFailed(failure)` when `readFailure` is set, otherwise emit all of `source`.
- [x] Add `internal class FakePagingSource<T : Any>(items: () -> List<T>, conditions: FakeConditions, gate: () -> DomainError? = { null })` keyed by `Int` offset. Each load delays `latency`, returns `LoadResult.Error(DomainException(error))` for `readFailure` and then for `gate()`, and otherwise serves `pageSize` items with `nextKey` null at the end. Add `internal fun <T : Any> FakeConditions.pager(gate: () -> DomainError? = { null }, items: () -> List<T>): Flow<PagingData<T>>` with `PagingConfig(pageSize, initialLoadSize = pageSize)`.
- [x] Test `FakeConditionsTest`: defaults; `set` is seen on `state`; `call` returns `block`'s result by default, `Failure(Network)` when offline (over `writeFailure` too), and `writeFailure` otherwise, without running `block`; latency passes in virtual time; `read` emits the source, then `whenFailed(error)` after `set`, then the source again after clearing it.
- [x] Test `FakePagingTest` with `asSnapshot()`: 5 items at page size 2 load in order; `readFailure` fails the first load with `DomainException`; `readFailure` set after the first page leaves that page and fails the append; `gate` fails a load.
- [x] Add the public declarations to `core/testing/README.md`, with a short "Simulating conditions" section (slow, failing, offline, offline with no cache).
- [x] Check: `./kotlin test -m testing -p android`
- [x] Commit: `feat(core/testing): add FakeConditions for latency, failures and paging`

### Task 2: Event, RSVP and check-in fakes honour conditions
**Serves:** R2, R3, R4
**Files:** `core/testing/src/fakes/FakeEventRepository.kt`, `FakeRsvpRepository.kt`, `FakeCheckInRepository.kt`, and their tests in `core/testing/test/fakes/`

- [x] Add `conditions: FakeConditions = FakeConditions()` as the last constructor parameter of each fake, with a `@param` line.
- [x] Wrap each `observe*` flow in `conditions.read`, with `whenFailed` following the interface KDoc: `Failure(error)` for `DomainResult`, an empty list for `observeSessions`, `NotResponded` for `observeRsvp`.
- [x] Wrap each `suspend` `DomainResult` function in `conditions.call`.
- [x] Replace each private paging source with `conditions.pager`, passing today's guest or organiser failure as `gate`. Delete the private classes and `PAGE_SIZE`.
- [x] Reads now stay open like the real ones. If a test collects a read to completion, change it to `first()` and leave its assertion the same.
- [x] Test, per fake: one read under `readFailure`, one write under `writeFailure`, one write under `offline` with state unchanged afterwards, and one paged read split across pages where the fake has one. Use `FakeRsvpRepository`'s `observeRsvp` to assert `NotResponded` under `readFailure`.
- [x] Check: `./kotlin test -m testing -p android`
- [x] Commit: `feat(core/testing): apply conditions to event, RSVP and check-in fakes`

### Task 3: Auth, member, chapter and topic fakes honour conditions
**Serves:** R2, R3, R4
**Files:** `core/testing/src/fakes/FakeAuthRepository.kt`, `FakeMemberRepository.kt`, `FakeChapterRepository.kt`, `FakeTopicRepository.kt`, and their tests

- [x] Apply the same four changes as Task 2 to these fakes, following each interface's KDoc for `whenFailed`. In `FakeMemberRepository`, pass the existing guest check as `gate`.
- [x] If `AuthRepository` has a read that can't represent a failure, leave it unwrapped and note it in the task report.
- [x] Test, per fake: one read under `readFailure`, one write under `writeFailure`, one write under `offline` with state unchanged, and member search split across pages.
- [x] Check: `./kotlin test -m testing -p android`
- [x] Commit: `feat(core/testing): apply conditions to auth, member, chapter and topic fakes`

### Task 4: Job, connection, talk and notification fakes honour conditions
**Serves:** R2, R3, R4
**Files:** `core/testing/src/fakes/FakeJobRepository.kt`, `FakeConnectionRepository.kt`, `FakeTalkSubmissionRepository.kt`, `FakeNotificationRepository.kt`, and their tests

- [x] Apply the same four changes as Task 2 to these fakes, following each interface's KDoc for `whenFailed`, including the count flow that must emit 0.
- [x] Test, per fake: one read under `readFailure`, one write under `writeFailure`, one write under `offline` with state unchanged, and each paged read split across pages.
- [x] Check: `./kotlin test -m testing -p android`
- [x] Commit: `feat(core/testing): apply conditions to job, connection, talk and notification fakes`

### Task 5: RSVP on a full event joins the waiting list
**Serves:** R5
**Files:** `core/testing/src/fakes/FakeRsvpRepository.kt`, `core/testing/test/fakes/FakeRsvpRepositoryTest.kt`, `core/testing/README.md`

- [x] In `rsvp`, when `seatStatus(event)` is `Full`, record `RsvpStatus.Waitlisted(position = 1)`, issue no ticket and return it. Update the class KDoc.
- [x] Test with `Fixtures.fullEvent`: `rsvp` returns `Waitlisted(1)`; `observeRsvp` emits it; `observeTicket` emits `Failure(NotFound)`; a second `rsvp` gives `Conflict`; `cancelRsvp` gives `Cancelled`. Test that `Fixtures.openEvent` still gives `Going` and a ticket.
- [x] Check: `./kotlin test -m testing -p android`
- [x] Commit: `feat(core/testing): put an RSVP on a full event on the waiting list`

### Task 6: Bind one `FakeConditions` and wrap connectivity
**Serves:** R8, R9
**Files:** `shared/src/di/RepositoryModule.kt`, `shared/src/debug/DebugConnectivityMonitor.kt`, `shared/test/debug/DebugConnectivityMonitorTest.kt`, `shared/test/di/RepositoryModuleTest.kt`

- [x] In `repositoryModule`, add `single { FakeConditions() }` and pass `conditions = get()` to each of the 11 fakes.
- [x] Add `class DebugConnectivityMonitor(delegate: ConnectivityMonitor, conditions: FakeConditions) : ConnectivityMonitor`. `isOnline` combines `delegate.isOnline` with `conditions.state`, emits `false` while `offline` is on, and has no repeats.
- [x] In `repositoryModule`, bind `single<ConnectivityMonitor> { DebugConnectivityMonitor(get<PlatformConnectivityMonitor>(), get()) }`, with a one-line comment saying a lambda is needed to forward to the class `dataPlatformModule` binds.
- [x] Test `DebugConnectivityMonitorTest` with `FakeConnectivityMonitor` as the delegate: default conditions pass through online and offline; `offline` on gives `false`; off restores the delegate's value; no repeated values.
- [x] Test in `RepositoryModuleTest`: setting `readFailure` on the bound `FakeConditions` makes `EventRepository.observeEvent` and `MemberRepository`'s read emit a failure, so both fakes share it.
- [x] Check: `./kotlin test -m shared -p android`
- [x] Commit: `feat(shared): bind one FakeConditions and let it take connectivity offline`

### Task 7: `BuildFlags`
**Serves:** R6
**Files:** `shared/src/di/BuildFlags.kt`, `shared/src/di/AppModule.kt`, `shared/src@android/di/AndroidContextModule.kt`, `shared/test/di/`, `shared/test@android/di/`

- [x] Add `data class BuildFlags(val isDebug: Boolean)` with KDoc.
- [x] In `appModule`, add `single { BuildFlags(isDebug = false) }`, with a one-line comment that a lambda supplies a constant, and that platform modules override it.
- [x] In `androidContextModule`, add `single { BuildFlags(isDebug = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) }`, with the same kind of comment.
- [x] Test in common: `appModule` alone resolves `BuildFlags(isDebug = false)`.
- [x] Test on Robolectric: `androidContextModule` gives `true` with the flag set on the context's `applicationInfo`, and `false` without it. `initKoin(listOf(androidContextModule(context)))` resolves the Android value over the default.
- [x] Check: `./kotlin test -m shared -p android`
- [x] Commit: `feat(shared): bind BuildFlags from the Android debuggable flag`

### Task 8: `DebugMenuViewModel`
**Serves:** R8
**Files:** `shared/src/debug/DebugMenuViewModel.kt`, `shared/test/debug/DebugMenuViewModelTest.kt`

- [ ] Add `enum class DebugLatency(val duration: Duration)` with `None`, `Short` (500 ms) and `Long` (3 s), and `enum class DebugFailure(val error: DomainError?)` with `None`, `Network`, `Forbidden` and `Unknown` (`DomainError.Unknown(null)`).
- [ ] Add `data class DebugMenuUiState(latency, readFailure, writeFailure, offline, smallPages)`, and `sealed interface DebugMenuEvent` with `LatencySelected`, `ReadFailureSelected`, `WriteFailureSelected`, `OfflineChanged`, `SmallPagesChanged` and `ResetClicked`.
- [ ] Add `class DebugMenuViewModel(conditions: FakeConditions) : Android254ViewModel<DebugMenuUiState, DebugMenuEvent, Nothing>`. Its state starts from `conditions.state`, each event updates the conditions and the state, `smallPages` maps to a page size of 2 or the default 50, and `ResetClicked` restores `FakeConditionsState()`.
- [ ] Test, asserting on `state` and on `conditions.state`: each event applies; `SmallPagesChanged(true)` gives `pageSize` 2; `ResetClicked` restores the defaults; a ViewModel built on already-changed conditions shows them.
- [ ] Check: `./kotlin test -m shared -p android`
- [ ] Commit: `feat(shared): add DebugMenuViewModel over FakeConditions`

### Task 9: `DebugMenuContent`
**Serves:** R8
**Files:** `shared/src/debug/DebugMenuScreen.kt`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`

- [ ] Read `core/ui/README.md` first, per `CLAUDE.md`. Reuse `SectionHeader`, `SegmentedButton`, `SettingsRow` with `SettingsRowTrailing.Switch`, and `Button`. Add no new component.
- [ ] Add the strings as `debug_menu_*` keys with `Android254Strings` accessors: title, the three section titles, each latency and failure label, Offline, Small pages, Reset.
- [ ] Add stateless `DebugMenuContent(state: DebugMenuUiState, onEvent: (DebugMenuEvent) -> Unit, modifier: Modifier = Modifier)`: a title, then latency, read failure and write failure segmented buttons, then Offline and Small pages rows, then Reset. Use spacing tokens only, and follow `PlaceholderSheetContent`'s layout.
- [ ] Add a preview at the bottom of the file, using `@Android254ComponentPreviews`, `ComponentPreviewWrapper` and a `@PreviewParameter` provider with default, failing and offline states. Use a literal string only for preview sample text.
- [ ] Check: `./kotlin build -m shared -p android`, and open the `DebugMenuContent` previews at font scale 2.0. Segment labels must end in an ellipsis without clipping.
- [ ] Commit: `feat(shared): add the debug menu content`

### Task 10: Open the debug menu from Profile
**Serves:** R7, R8
**Files:** `shared/src/debug/DebugMenuScreen.kt`, `shared/src/navigation/AppKeys.kt`, `PlaceholderNavigation.kt`, `PlaceholderRootViewModel.kt`, `PlaceholderScreens.kt`, `shared/test/navigation/`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`

- [ ] Add `@Serializable data object DebugMenuKey : AppKey, SheetKey`. Register it in `appKeyRegistration`, and have `screenName` return `"DebugMenu"` for it. Don't add a deep link.
- [ ] Add `DebugMenuRoute()`: get `FakeConditions` with `koinInject`, build the ViewModel with `viewModel { DebugMenuViewModel(conditions) }`, collect `state`, and render `DebugMenuContent`. Add `navigation<DebugMenuKey> { DebugMenuRoute() }` to `placeholderNavigationModule`.
- [ ] Change `PlaceholderRootViewModel` to take `isDebugBuild: Boolean = false`. Add `showDebugMenu` to `PlaceholderRootUiState`, true only when `isDebugBuild` and the tab is Profile. Add `OpenDebugMenuClicked`, which emits `Navigate(DebugMenuKey)`.
- [ ] In `PlaceholderRootRoute`, read `BuildFlags` with `koinInject` and pass `isDebug` to the ViewModel. In `PlaceholderRootContent`, show a Text-style `Button` labelled from a new `debug_menu_open` string when `showDebugMenu` is true. Pass only that field, and add a preview state for it.
- [ ] Test `PlaceholderRootViewModelTest`: Profile with `isDebugBuild = true` shows the entry and `OpenDebugMenuClicked` sends `Navigate(DebugMenuKey)`; Profile with `false` and Home with `true` don't show it.
- [ ] Test `AppKeysTest`: `DebugMenuKey` round-trips through saved state and its screen name is `"DebugMenu"`. Test `DeepLinkTest`: `android254://debug` returns `null`.
- [ ] Check: `./kotlin test -m shared -p android`
- [ ] Commit: `feat(shared): open the debug menu from Profile in debug builds`

### Task 11: `safeRequest` tests
**Serves:** R10
**Files:** `core/network/test/result/SafeRequestTest.kt`

- [ ] Call `safeRequest` directly, with `block` and `decode` lambdas, using a `MockEngine`-backed `HttpClient` for responses. Follow the helpers in `NetworkErrorMappingTest`.
- [ ] Test: `CancellationException` from `block` is rethrown; `IllegalStateException` from `block` gives `Unknown(status = null, message = its message)`; `CancellationException` from `decode` is rethrown; `IOException` from `decode` gives `Unreachable`; `IllegalStateException` from `decode` gives `Unknown(status = 200, message = null)`; a 500 whose body read throws `CancellationException` rethrows it.
- [ ] If the last case can't be reached through `MockEngine`, say so in the task report and leave lines 71–72 uncovered. Don't change production code for it.
- [ ] Check: `./kotlin test -m network -p android`
- [ ] Commit: `test(core/network): cover safeRequest's cancellation and failure branches`

### Task 12: `AesGcmCipher` failure tests
**Serves:** R11
**Files:** `core/local/test@android/secure/AesGcmCipherTest.kt`

- [ ] Test: flipping one byte in the decoded ciphertext and re-encoding makes `decrypt` throw `AEADBadTagException`.
- [ ] Test: a value encrypted under one in-memory key makes `decrypt` throw under another.
- [ ] Check: `./kotlin test -m local -p android`
- [ ] Commit: `test(core/local): cover AesGcmCipher tampering and wrong keys`

### Task 13: `BottomSheetSceneStrategy` tests
**Serves:** R14
**Files:** `core/navigation/test/BottomSheetSceneStrategyTest.kt`

- [ ] Build `NavEntry`s directly, using the sheet metadata `navigation<K>` attaches for a `SheetKey`, and call `calculateScene` on a `SceneStrategyScope`. See `WithTabTest` for building entries.
- [ ] Test: a sheet over one entry gives a scene whose `entries` is the sheet and whose `overlaidEntries` is the entry beneath; two equal calls give equal scenes; a non-sheet top entry, a sheet alone and an empty list each give `null`.
- [ ] Check: `./kotlin test -m navigation -p android`
- [ ] Commit: `test(core/navigation): cover BottomSheetSceneStrategy's scene choice`

### Task 14: Compose UI test tooling (gate)
**Serves:** R12
**Files:** `libs.versions.toml`, `shared/module.yaml`, `shared/test@android/navigation/AppShellUiTest.kt`

- [ ] Add the Compose UI test library, at the version of the project's Compose, to `test-dependencies@android` in `shared/module.yaml`. Add whatever manifest support Robolectric needs for a `ComponentActivity`. Follow the `$compose.*` catalog first, then `libs.versions.toml`.
- [ ] Add `AppShellUiTest` with one test under `RobolectricTestRunner`: compose `AppShellContent` in `Android254Theme` in the `Bar` layout, and assert the Home tab's label is displayed.
- [ ] Gate: if this can't run under the Kotlin Toolchain after two approaches, stop and report BLOCKED with what was tried. Don't work around it by changing the build. Tasks 15 and 16 wait for a decision in the main session.
- [ ] Check: `./kotlin test -m shared -p android`, and confirm `AppShellUiTest` ran by grepping the log.
- [ ] Commit: `test(shared): add Compose UI test tooling on Robolectric`

### Task 15: `AppShell` UI tests
**Serves:** R13
**Files:** `shared/test@android/navigation/AppShellUiTest.kt`

- [ ] Test `AppShellContent`: the `Bar` and `Rail` layouts each show four tabs; tapping Events reports `TopLevelDestination.Events` to `onTabClick`; `selectedTab` reports as selected; content stays displayed.
- [ ] Test: with `showsNavigation = false` and reduce motion on, no tab is displayed; switching back to `true` shows them again.
- [ ] Check: `./kotlin test -m shared -p android`
- [ ] Commit: `test(shared): cover AppShell's layouts and tab handling`

### Task 16: `AppNavigation` UI tests
**Serves:** R7, R13, R14
**Files:** `shared/test@android/navigation/AppNavigationUiTest.kt`

- [ ] Add a test harness that starts Koin with `appModule` and `androidContextModule`, composes `AppNavigation` inside `Android254Theme` and `ToastProvider`, and stops Koin after each test. See `DataWiringTest`.
- [ ] Test at a phone width: tapping Events shows Events' root; opening a detail from Home hides the tabs; back shows them again.
- [ ] Test: opening the placeholder sheet keeps the tabs; closing it removes the sheet and leaves the root showing.
- [ ] Test with `StateRestorationTester`: after selecting Community and opening a detail, a restore shows that detail with Community still selected.
- [ ] Test with `BuildFlags(isDebug = true)` bound: Profile shows the debug menu button and tapping it shows the menu. With `isDebug = false`, the button doesn't exist.
- [ ] Check: `./kotlin test -m shared -p android`
- [ ] Commit: `test(shared): cover AppNavigation's tabs, sheets and restored state`

### Task 17: Coverage and docs
**Serves:** R15
**Files:** `docs/roadmap.md`, `core/testing/README.md`, the phase's `walkthrough.md`

- [ ] Run `scripts/coverage.sh` and record the total. Read the per-file line figures for the R15 files from `build/reports/coverage/coverage.xml`, and record them in the walkthrough.
- [ ] For any file below its target, record which lines are missed and why. Don't add tests only to raise the number.
- [ ] In `docs/roadmap.md`, update the Phase 2 coverage note and the "Fakes in `core/testing` are completed" item to what's done. Add to Hardening's QA: `AesGcmCipher`'s AndroidKeyStore path on a real device, and removing `DebugConnectivityMonitor` and the debug menu when fakes leave the app. Add to the Profile + Settings row that it must keep a debug menu entry.
- [ ] Confirm `core/testing/README.md` lists every new public declaration.
- [ ] Check: `./kotlin test -p android`, `./kotlin build -m androidApp -p android`, then `scripts/lint.sh --format` and `scripts/lint.sh`.
- [ ] Commit: `docs: record phase 17 coverage and roadmap status`
