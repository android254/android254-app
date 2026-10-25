# Phase 7: Tasks

The code for this phase already exists on branch `ramble/koin-shared-snackbar-scope` (last commit `fd92734`). Each task brings its piece in with `git show ramble/koin-shared-snackbar-scope:<path>` (write the output to the file), then makes it meet the preferences: KDoc on public declarations, previews at the bottom of the file, and tests that assert results. Don't `git checkout` or merge the branch.

iOS builds need `export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`. Send build output to a log file and grep it for `^e: ` and `ERROR`.

```
1. Events and dependencies
   └─> 2. Toast controller and provider
          └─> 3. Screen toast controller
                 ├─> 4. README
                 └─> 5. App wiring
                        └─> 6. Format and lint
```

---

### Task 1: Events, CollectEvents and module dependencies
**Serves:** R3, NF1, NF3
**Files:** `core/ui/module.yaml` (edit), `core/ui/src/effects/Events.kt` (new), `core/ui/test/effects/EventsTest.kt` (new)
**Pattern:** `core/ui/src/components/Toast.kt` (KDoc style)

- [x] In `core/ui/module.yaml`, add `$libs.kotlinx.coroutines.core` and `$libs.androidx.lifecycle.runtime.compose` under `dependencies`, and a `test-dependencies` list with `$libs.kotlinx.coroutines.test`. Copy the exact entries from the ramble branch's `core/ui/module.yaml`.
- [x] Create `Events.kt` with `class Events<E>` (`send(event)`, `val flow: Flow<E>` over an unlimited `Channel`) and `@Composable fun <E> CollectEvents(events: Events<E>, onEvent: (E) -> Unit)`. Copy from the ramble branch's `Events.kt`. `CollectEvents` collects only while the lifecycle is `STARTED`, on `Dispatchers.Main.immediate`, and always runs the latest `onEvent`.
- [x] Create `EventsTest.kt` with two tests using `runTest`: events come out in the order sent, and an event sent before anyone collects is kept (assert the list from `events.flow.take(n).toList()`).
- [x] Check: `./kotlin test -m ui -p iosSimulatorArm64` passes and the log shows both `EventsTest` tests as `Passed`.
- [x] Commit: `feat(core/ui): add Events and CollectEvents`

---

### Task 2: Toast controller, handle and provider
**Serves:** R1, R2, NF1, NF3
**Files:** `core/ui/src/effects/ToastController.kt` (new), `core/ui/test/effects/ToastControllerTest.kt` (new)
**Pattern:** `core/ui/src/components/Toast.kt`

- [ ] Create `ToastController.kt` with these declarations from the ramble branch's file, and nothing else yet: `data class ToastMessage`, `class ToastHandle` (`dismiss()`), `interface ToastController` (with a `None` object whose `show` returns an already-dismissed handle), `val LocalToastController`, internal `ChannelToastController` (with `collectInto(hostState, onActionError)`), and `@Composable fun ToastProvider(modifier, placement, onActionError, content)`.
- [ ] `collectInto` skips a dismissed entry, shows the next with `showToast`, runs `onAction` when the result is `ActionPerformed`, rethrows `CancellationException`, and passes any other `Exception` to `onActionError`. `ToastProvider` drains inside `repeatOnLifecycle(STARTED)` on `Dispatchers.Main.immediate`, draws `Android254ToastHost` over `content`, and provides `LocalToastController`.
- [ ] Add KDoc to every public declaration.
- [ ] Create `ToastControllerTest.kt` with `SnackbarHostState` and a `ChannelToastController`, collecting in `backgroundScope` and reading `hostState.currentSnackbarData?.visuals?.message`. Four tests: a dismissed queued toast never shows; dismissing a showing toast lets the next show; `currentSnackbarData?.performAction()` runs `onAction`; a throwing `onAction` is reported through `onActionError` and the next toast still shows.
- [ ] Check: `./kotlin test -m ui -p iosSimulatorArm64` passes with the four tests `Passed`.
- [ ] Commit: `feat(core/ui): add ToastProvider and ToastController`

---

### Task 3: Screen toast controller and interactive preview
**Serves:** R4, R6, NF3
**Files:** `core/ui/src/effects/ToastController.kt` (edit), `core/ui/test/effects/ToastControllerTest.kt` (edit)
**Pattern:** `core/ui/src/components/Toast.kt` (the `ToastHostInteractivePreview` at the bottom)

- [ ] In `ToastController.kt`, add `@Composable fun rememberToastController(): ScreenToastController` and `class ScreenToastController` (internal constructor taking the parent `ToastController`), copied from the ramble branch. `show(toast)` forwards to the parent and remembers the handle; `showAppScoped(toast)` forwards without remembering it; an internal `dismissScreenToasts()` dismisses the remembered handles. `rememberToastController` calls it from `DisposableEffect`'s `onDispose`.
- [ ] Update the KDoc of `ToastMessage` and `LocalToastController` as in the ramble branch: Routes use `rememberToastController()`, and an app-scoped action may capture only ids and app-scoped functions.
- [ ] At the bottom of the file, add the private `ToastProviderInteractivePreview` (annotated `@Android254ScreenPreviews`, inside `ScreenPreviewWrapper`) and the two private enums it uses, copied from the ramble branch.
- [ ] Add a test to `ToastControllerTest`: through a `ScreenToastController` over the `ChannelToastController`, send one `showAppScoped` toast and two `show` toasts, collect, call `dismissScreenToasts()`, and assert the app-scoped toast is still the one showing and that after dismissing it nothing is showing.
- [ ] Check: `./kotlin test -m ui -p iosSimulatorArm64` passes, and `./kotlin build -m ui -p iosSimulatorArm64` passes.
- [ ] Commit: `feat(core/ui): add rememberToastController with screen and app-scoped toasts`

---

### Task 4: README
**Serves:** R6
**Files:** `core/ui/README.md` (edit)
**Pattern:** `core/ui/README.md` (the existing `### Toast` and `### Toast host and motion` sections)

- [ ] Insert the section `### Showing toasts from a screen: ToastProvider, Events and CollectEvents` before `### Toast host and motion`, copied from the ramble branch's `core/ui/README.md`. It has the bullet list, the ViewModel and Route example, `#### Lifecycle`, `#### Screen toasts and app-scoped toasts` and the interactive-preview note.
- [ ] Confirm the section names every declaration listed in R6 and states: collection runs only while started, an event is delivered once and is lost if the ViewModel is cleared first, and a `showAppScoped` action may capture only ids and app-scoped functions.
- [ ] Check: `grep -n "rememberToastController\|showAppScoped\|CollectEvents\|onActionError" core/ui/README.md` lists each name, and `grep -c "rememberScreenToastController\|UiEffects" core/ui/README.md` prints 0.
- [ ] Commit: `docs(core/ui): document toast provider and events`

---

### Task 5: Wrap App in ToastProvider
**Serves:** R5
**Files:** `shared/src/App.kt` (edit)
**Pattern:** `shared/src/App.kt`

- [ ] In `App()`, wrap the existing content of `Android254Theme { ... }` in `ToastProvider { ... }`.
- [ ] Inside it, get `val toasts = rememberToastController()` and make the existing "Click me" `Button` also call `toasts.show(ToastMessage("Toggled"))`.
- [ ] Keep `AppPreview` working: it renders `App()` inside `KoinApplication`, which still resolves.
- [ ] Check: `./kotlin build -m shared -p iosSimulatorArm64` passes, and `./kotlin test -m shared -p iosSimulatorArm64` still passes.
- [ ] Commit: `feat(shared): host toasts at the app root`

---

### Task 6: Format and lint
**Serves:** NF2, NF3
**Files:** `core/ui/src/effects/Events.kt` (edit), `core/ui/src/effects/ToastController.kt` (edit), `core/ui/test/effects/EventsTest.kt` (edit), `core/ui/test/effects/ToastControllerTest.kt` (edit), `shared/src/App.kt` (edit)

- [ ] Run `scripts/lint.sh --format`, then `scripts/lint.sh` once, with output sent to a log file.
- [ ] Fix any violation in the files above. Don't add a baseline file and don't suppress a rule without a reason in a comment.
- [ ] Check: `scripts/lint.sh` exits 0, and `./kotlin test -m ui -p iosSimulatorArm64` still passes.
- [ ] Commit: `chore: format and lint toast pipeline`
