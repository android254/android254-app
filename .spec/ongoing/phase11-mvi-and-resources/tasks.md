# Phase 11: Tasks

```
1. Rename Events to Effects
   └─> 2. Android254ViewModel
         └─> 5. Placeholder root ViewModel
               └─> 6. Placeholder list ViewModel
                     └─> 7. Architecture docs and lint
3. Move icons into resources
   └─> 4. Strings and images in core/ui
         └─> 5.
```

Before each task, read the walkthrough's "Current state". iOS builds and tests are deferred (Xcode uninstalled), so run `-p android`, and send build output to a scratchpad log as `docs/preferences.md` asks.

---

### Task 1: Rename Events to Effects
**Serves:** R1, R6
**Files:** core/ui/src/effects/Events.kt → core/ui/src/effects/Effects.kt (edit, `git mv`), core/ui/test/effects/EventsTest.kt → core/ui/test/effects/EffectsTest.kt (edit, `git mv`), core/ui/src/effects/ToastController.kt (edit), shared/src/navigation/DeepLinkInbox.kt (edit), shared/src/navigation/AppNavigation.kt (edit), core/ui/README.md (edit)
**Pattern:** core/ui/src/effects/Events.kt

- [x] Rename class `Events<E>` to `Effects<E>` and `CollectEvents(events, onEvent)` to `CollectEffects(effects, onEffect)`. Keep the bodies as they are, and rewrite the KDoc to say "effect" where it means this output. In `ToastController.kt`, update KDoc and the interactive preview's fake ViewModel to use `Effects` and `CollectEffects`.
- [x] Rename the test class to `EffectsTest`. Its existing assertions stay the same.
- [x] Update `DeepLinkInbox` (`val effects = Effects<String>()`) and its use in `AppNavigation` (`CollectEffects(inbox.effects) { … }`).
- [x] README: retitle the section "Showing toasts from a screen: `ToastProvider`, `Effects` and `CollectEffects`" and replace every `Events`/`CollectEvents`/"event" that means this output. Say that ViewModel input is called an event (`onEvent`) and output an effect.
- [x] Check: `./kotlin test -m ui -p android` passes, `./kotlin build -m shared -p android` passes, and `grep -rn "CollectEvents\|Events<\|EventsTest\|inbox.events" core shared` prints nothing.
- [x] Commit: `refactor(core/ui): rename Events to Effects`

### Task 2: Android254ViewModel
**Serves:** R2, R6
**Files:** core/ui/module.yaml (edit), core/ui/src/mvi/Android254ViewModel.kt (new), core/ui/test/mvi/Android254ViewModelTest.kt (new), core/ui/README.md (edit)
**Pattern:** core/ui/test/effects/EffectsTest.kt (for the test)

- [x] Add `$libs.androidx.lifecycle.viewmodel.compose` to `core/ui/module.yaml` dependencies.
- [x] Add `abstract class Android254ViewModel<S, E, F>(initialState: S) : ViewModel()` in package `ke.kotlinke.android254.core.ui.mvi`, with `val state: StateFlow<S>` (backed by a private `MutableStateFlow(initialState)`), `val effects: Effects<F>`, `abstract fun onEvent(event: E)`, `protected fun setState(reduce: S.() -> S)` (uses `update`) and `protected fun sendEffect(effect: F)`. Add KDoc saying a subclass never receives callbacks, navigators or toast controllers.
- [x] Test with a small `CounterViewModel` defined in the test file (events `Increment` and `Announce`, effect `Announced(count)`). Assert that `state.value` starts at the initial state, that `Increment` twice gives `count == 2`, and that `Announce` after one `Increment` puts `Announced(1)` on `effects.flow` (read with `first()` inside `runTest`). Assert on results only.
- [x] README: add a "Screen ViewModels: `Android254ViewModel`" subsection next to the effects section, with a ViewModel, Route and Content example in the R3 shape (`collectAsStateWithLifecycle`, `CollectEffects` for navigation and a toast, Content taking fields and `onEvent`).
- [x] Check: `./kotlin test -m ui -p android` passes, including `Android254ViewModelTest`.
- [x] Commit: `feat(core/ui): add Android254ViewModel`

### Task 3: Move icons into the resources package
**Serves:** R5, R6
**Files:** core/ui/src/icons/Android254Icons.kt, IconCatalog.kt, IconCatalogEntry.kt → core/ui/src/resources/ (edit, `git mv`), core/ui/test/icons/Android254IconsTest.kt → core/ui/test/resources/Android254IconsTest.kt (edit, `git mv`), every file importing `ke.kotlinke.android254.core.ui.icons` (edit: 28 in core/ui/src/components, 2 in core/ui/test/components, 2 in shared/src/navigation; list them with `grep -rln "core.ui.icons" core shared`), core/ui/README.md (edit)

- [x] `git mv` the three files and the test, and change their package to `ke.kotlinke.android254.core.ui.resources`. Drop the `…core.ui.resources.Res` and `ic_*` imports that become same-package. Keep the generated-accessor imports if the compiler still needs them.
- [x] Replace `ke.kotlinke.android254.core.ui.icons.` with `ke.kotlinke.android254.core.ui.resources.` in every importing file.
- [x] README: rename "Icons" to "Resources" with an "Icons" subsection, and update the package name.
- [x] Check: `grep -rn "core.ui.icons" core shared` prints nothing. `./kotlin test -m ui -p android` passes, and `./kotlin build -m shared -p android` passes.
- [x] Commit: `refactor(core/ui): move icons into the resources package`

### Task 4: Strings and images in core/ui
**Serves:** R5, R6
**Files:** core/ui/composeResources/values/strings.xml (new), core/ui/src/resources/Android254Strings.kt (new), core/ui/src/resources/Android254Images.kt (new), core/ui/test/resources/Android254StringsTest.kt (new), shared/composeResources/ (delete, `git rm -r`), shared/module.yaml (edit), shared/src/navigation/PlaceholderScreens.kt (edit), shared/src/navigation/AppShell.kt (edit), shared/src/navigation/AppSheet.kt (edit), core/ui/README.md (edit)
**Pattern:** core/ui/src/resources/Android254Icons.kt

- [ ] Move all 15 strings from `shared/composeResources/values/strings.xml` into `core/ui/composeResources/values/strings.xml` with the same keys. `shared/composeResources/drawable/compose-multiplatform.xml` is unused, so delete it with the rest of the folder.
- [ ] Add `object Android254Strings` with one `StringResource` accessor per key, in PascalCase like the icons (`TabHome`, `PlaceholderRootBody`, …), and `object Android254Images` holding non-icon drawables, empty for now, with KDoc saying so. Both get KDoc stating that code reads strings and drawables only through these objects.
- [ ] In `shared`: replace every `Res.string.x` with `Android254Strings.X`, and drop the `ke.kotlinke.android254.resources` imports. In `shared/module.yaml`, remove the `compose.resources` block from `settings` and keep `$compose.components.resources`. Leave `androidApp/res/values/strings.xml` (`app_name`) alone.
- [ ] Scan `core/ui/src` and `shared/src` for user-facing string literals outside previews and preview parameter providers (`grep -rn '"[A-Z][a-z]' …`, then read each hit). Move any you find into strings.xml and `Android254Strings`. List what you moved in NOTES. Preview sample text stays literal.
- [ ] Test: `Android254StringsTest` asserts that `Android254Strings.TabHome` equals `Res.string.tab_home`, and the same for one formatted string. This guards the accessor wiring.
- [ ] README: add "Strings" and "Images" subsections under Resources: one file for every app string, how to add one (key in snake_case, accessor in PascalCase), the `app_name` exception, and that labels wrap rather than truncate, ready for `sw`.
- [ ] Check: `ls shared/composeResources` fails. `grep -rn "Res\.string\.\|Res\.drawable\." --include='*.kt' core shared | grep -v "core/ui/src/resources/"` prints nothing. `./kotlin test -m ui -p android` passes, and `./kotlin build -m androidApp -p android` passes.
- [ ] Commit: `feat(core/ui): keep every app string and image in core/ui`

### Task 5: Placeholder root ViewModel
**Serves:** R3, R4
**Files:** shared/src/navigation/PlaceholderRootViewModel.kt (new), shared/src/navigation/PlaceholderScreens.kt (edit), shared/test/navigation/PlaceholderRootViewModelTest.kt (new), shared/module.yaml (edit), core/ui/composeResources/values/strings.xml (edit), core/ui/src/resources/Android254Strings.kt (edit)
**Pattern:** core/ui/test/mvi/Android254ViewModelTest.kt (for the test); the README "Screen ViewModels" example from Task 2

- [ ] Add `PlaceholderRootViewModel(tab: TopLevelDestination) : Android254ViewModel<PlaceholderRootUiState, PlaceholderRootEvent, PlaceholderRootEffect>`. State: `data class PlaceholderRootUiState(val tab: TopLevelDestination, val showSupporting: Boolean)`, where `showSupporting` is true only for Community. Events: `OpenDetailClicked`, `OpenSheetClicked`, `OpenSupportingClicked`, `SayHelloClicked`. Effects: `Navigate(key: NavKey)` and `ShowHello`. Open detail sends `Navigate(PlaceholderDetail(tab, 1))`, sheet sends `Navigate(PlaceholderSheet(tab))`, supporting sends `Navigate(PlaceholderSupporting(tab))` (ignored unless `showSupporting`), and hello sends `ShowHello`.
- [ ] Rewrite `PlaceholderRootRoute(tab)`: `viewModel { PlaceholderRootViewModel(tab) }`, `collectAsStateWithLifecycle()`, and `CollectEffects(vm.effects)`, mapping `Navigate` to `navigator.push(key)` and `ShowHello` to `rememberToastController().show(ToastMessage(message = stringResource(Android254Strings.PlaceholderHello …)))` (resolve the string in the Route with `getString` or a remembered `stringResource`). `PlaceholderRootContent` takes `title`, `showSupporting` and `onEvent: (PlaceholderRootEvent) -> Unit`, and adds a "Say hello" text button. Update its preview.
- [ ] Add `placeholder_say_hello` ("Say hello") and `placeholder_hello` ("Hello from %1$s.") to strings.xml, with their `Android254Strings` accessors.
- [ ] Add `$libs.kotlinx.coroutines.test` to `shared/module.yaml` test-dependencies.
- [ ] Test, asserting results only: the initial state for Home has `showSupporting == false` and for Community `true`. Each event produces the expected effect on `effects.flow`, and `OpenSupportingClicked` on Home produces no effect (check with `withTimeoutOrNull` or by sending a following event and asserting it arrives first).
- [ ] Check: `./kotlin test -m shared -p android` passes, including `PlaceholderRootViewModelTest`. `grep -n "Navigator\|ToastController\|ToastMessage\|StringResource" shared/src/navigation/PlaceholderRootViewModel.kt` prints nothing.
- [ ] Commit: `feat(shared): drive placeholder tab roots with a ViewModel`

### Task 6: Placeholder list ViewModel
**Serves:** R3, R4
**Files:** shared/src/navigation/PlaceholderListViewModel.kt (new), shared/src/navigation/PlaceholderScreens.kt (edit), shared/test/navigation/PlaceholderListViewModelTest.kt (new)
**Pattern:** shared/src/navigation/PlaceholderRootViewModel.kt

- [ ] Add `PlaceholderListViewModel : Android254ViewModel<PlaceholderListUiState, PlaceholderListEvent, PlaceholderListEffect>`. State: `items: List<Int>` = `1..PLACEHOLDER_ITEM_COUNT`. Events: `ItemClicked(id)` and `OpenSheetClicked`. Effect: `Navigate(key)`, giving `PlaceholderItem(TopLevelDestination.Events, id)` and `PlaceholderSheet(TopLevelDestination.Events)`.
- [ ] Rewrite `PlaceholderListRoute` in the Task 5 shape. `PlaceholderListContent` takes `items` and `onEvent`. Update its preview.
- [ ] Test: the initial `items` has `PLACEHOLDER_ITEM_COUNT` entries starting at 1, `ItemClicked(3)` produces `Navigate(PlaceholderItem(Events, 3))`, and `OpenSheetClicked` produces the sheet key.
- [ ] Check: `./kotlin test -m shared -p android` passes, including `PlaceholderListViewModelTest`.
- [ ] Commit: `feat(shared): drive the Events placeholder list with a ViewModel`

### Task 7: Architecture docs, lint and device check
**Serves:** R3, R4, R6, NF1
**Files:** docs/architecture.md (edit)

- [ ] In `docs/architecture.md` → Key patterns, expand the MVI bullet into the R3 convention. Cover `Android254ViewModel`, `onEvent` in and `Effects` out, navigation and toasts handled only in the Route's `CollectEffects`, Content taking fields plus `onEvent`, ViewModels created with `viewModel { }` until they need Koin, and screens without logic skipping the ViewModel. Add a short example pointing at `PlaceholderRootViewModel`. Add a Resources bullet: strings and drawables only through `Android254Strings`, `Android254Images` and `Android254Icons` in `core/ui`.
- [ ] Run `scripts/lint.sh --format`, then `scripts/lint.sh` once, and fix what remains.
- [ ] Check: `scripts/lint.sh` exits 0, and `./kotlin test -p android` passes. Then ask the user to confirm on their phone that each placeholder button navigates as before and "Say hello" shows a toast. Don't run the app or adb yourself.
- [ ] Commit: `docs: describe the MVI screen convention` (and `style: format MVI and resources files` if the formatter changed anything)
