# Phase 11: Walkthrough

## Current state

- Shipped: `Effects`/`CollectEffects` (renamed from `Events`/`CollectEvents`), the `Android254ViewModel<S, E, F>` base in `core/ui/src/mvi/`, and the placeholder root and list screens on ViewModels with tests. The user confirmed the device check.
- Shipped: one resources home, `core/ui/src/resources/`, with `Android254Strings`, `Android254Images` (empty) and `Android254Icons`. `shared/composeResources/` is gone.
- Docs: `docs/architecture.md` → Key patterns describes the MVI and Resources conventions, and `core/ui/README.md` covers all three.
- Deferred: iOS builds and tests (Xcode uninstalled), Kiswahili `values-sw/` (#139), `core/testing` and the fake/real switch (#39), Koin-provided ViewModels until one needs injection.
- Open: root `README.md:443` still describes `shared/composeResources`.
- Known: the shell `timeout` command is missing on this macOS. The Res grep hits 2 lines in `Android254StringsTest.kt`, by design.
- Carried over: none.

## How to verify

- Phase: `scripts/lint.sh` exits 0, `./kotlin test -p android` passes, `grep -rn "CollectEvents\|Events<" --include='*.kt' core shared` prints nothing, `ls shared/composeResources` fails, and on a device every placeholder button navigates and "Say hello" shows a toast.
- Task 1: `./kotlin test -m ui -p android` and `./kotlin build -m shared -p android` pass. `grep -rn "CollectEvents\|Events<\|EventsTest\|inbox.events" core shared` hits only the tab label XML.
- Task 2: `./kotlin test -m ui -p android` passes, including `Android254ViewModelTest` (223 tests).
- Task 3: `grep -rn "core.ui.icons" core shared` prints nothing. `./kotlin test -m ui -p android` and `./kotlin build -m shared -p android` pass.
- Task 4: `ls shared/composeResources` fails. `grep -rn "Res\.string\.\|Res\.drawable\." --include='*.kt' core shared | grep -v "core/ui/src/resources/"` hits only `Android254StringsTest.kt`. `./kotlin test -m ui -p android` (225 tests) and `./kotlin build -m androidApp -p android` pass.
- Task 5: `./kotlin test -m shared -p android` passes (48 tests), including `PlaceholderRootViewModelTest`. `grep -n "Navigator\|ToastController\|ToastMessage\|StringResource" shared/src/navigation/PlaceholderRootViewModel.kt` prints nothing.
- Task 6: `./kotlin test -m shared -p android` passes (51 tests), including the 3 in `PlaceholderListViewModelTest`.
- Task 7: `scripts/lint.sh` exits 0, and `./kotlin test -p android` passes. On a phone: each placeholder button navigates as before, and "Say hello" shows a toast (confirmed by the user).

## Changes by task

### Task 1: Rename Events to Effects
- `Events.kt` → `Effects.kt` and `EventsTest.kt` → `EffectsTest.kt`. `Events`/`CollectEvents` are renamed to `Effects`/`CollectEffects` (parameters `effects`, `onEffect`), and the KDoc now says "effect". Test assertions are unchanged.
- In the `ToastController.kt` preview, `PreviewSaveEvent` is now `PreviewSaveEffect`. `DeepLinkInbox.effects` and `AppNavigation` now use `CollectEffects`.
- README section retitled. It now says ViewModel input is an event (`onEvent`) and output is an effect.
- Follow-up: `docs/requirements.md:109` still uses the old names.
- Reviewer NOTE: the README still says "event" where it means a conference event (`EventCard`), which is correct.
- Tokens: ~97k (implementer 73k, review 23k)

### Task 2: Android254ViewModel
- `core/ui/module.yaml` now depends on `androidx.lifecycle.viewmodel.compose`. The new `core/ui/src/mvi/Android254ViewModel.kt` has a read-only `state` StateFlow over a private MutableStateFlow, an `effects: Effects<F>`, `setState` (using `update`) and `sendEffect`.
- `Android254ViewModelTest` uses a private `CounterViewModel` for three cases: the initial state, two increments giving 2, and `Announce` sending `Announced(1)`.
- README: a new "Screen ViewModels: `Android254ViewModel`" section. Its example calls `navigator.goBack()` because Navigator has no `pop()`.
- Reviewer NOTE: R2's Check also asks that effects arrive in order. The test checks one effect, as the task text says. Ordering is not tested.
- Tokens: ~90k (implementer 70k, review 20k)

### Task 3: Move icons into the resources package
- `Android254Icons.kt`, `IconCatalog.kt`, `IconCatalogEntry.kt` and `Android254IconsTest.kt` moved with `git mv` into the `ke.kotlinke.android254.core.ui.resources` package. The `Res` and `ic_*` imports were dropped because they are now same-package.
- 32 importing files updated: 28 in core/ui/src/components, 2 in core/ui/test/components, and `AppShell.kt` and `PlaceholderScreens.kt` in shared. The formatter re-sorted their imports.
- README: "Icons" is now "Resources", with an "Icons" subsection and the new package name.
- The implementer reverted the formatter's changes to Task 2's mvi files to stay in scope. Those files still fail lint (see Current state).
- Tokens: ~102k (implementer 78k, review 24k)

### Task 4: Strings and images in core/ui
- New `core/ui/composeResources/values/strings.xml` holds the 15 strings from `shared`, plus `Android254Strings` (PascalCase accessors), `Android254Images` (empty for now) and `Android254StringsTest`. `shared/composeResources` is deleted, along with the `compose.resources` settings in `shared/module.yaml`. `AppShell`, `AppSheet` and `PlaceholderScreens` now use `Android254Strings`.
- Literals moved into strings.xml: SearchField ("Search", "Clear search", "Filters", "%1$d applied"), JobCard ("Save job"), SponsorRow ("%1$d more sponsors") and Toast ("Dismiss"). `filtersStateDescription` now takes the template and formats it, and `SearchFieldTest` passes the template, with the same expected results.
- Left literal: preview and sample text, the MotionCatalog showcase labels, `AppKeys.screenName` (analytics names), the "Android254" brand name, and the `Greeting` template.
- README: "Strings" and "Images" subsections under Resources.
- Reviewer NOTE: the Check's grep prints the 2 lines in `Android254StringsTest.kt`. Exclude `core/ui/test/resources/` from it, or accept them as known.
- Reviewer NOTE: the README has an extra blank line before "## Components", which is harmless.
- Follow-up: root `README.md:443` still describes `shared/composeResources`.
- Tokens: ~177k (implementer 150k, review 27k)

### Task 5: Placeholder root ViewModel
- New `PlaceholderRootViewModel` with `PlaceholderRootUiState(tab, showSupporting)`, four events, and the `Navigate`/`ShowHello` effects. Supporting is ignored unless the tab is Community.
- `PlaceholderRootRoute` uses `viewModel { }`, `collectAsStateWithLifecycle` and `CollectEffects`. It maps `Navigate` to `navigator.push` and `ShowHello` to a toast whose text the Route resolves with `stringResource(PlaceholderHello, title)`. `PlaceholderRootContent` takes `title`, `showSupporting` and `onEvent`, and has a "Say hello" text button.
- New strings `placeholder_say_hello` and `placeholder_hello` with accessors. `shared/module.yaml` adds `kotlinx.coroutines.test` to its test dependencies.
- Reviewer NOTE: `UiState.tab` is used only inside the ViewModel, which matches the task text.
- Tokens: ~116k (implementer 95k, review 21k)

### Task 6: Placeholder list ViewModel
- New `PlaceholderListViewModel` with `items = 1..PLACEHOLDER_ITEM_COUNT`, the events `ItemClicked`/`OpenSheetClicked`, and a `Navigate` effect giving the Events item and sheet keys.
- `PlaceholderListRoute` follows the Task 5 shape. `PlaceholderListContent` takes `items` and `onEvent`, and its preview is updated.
- `PLACEHOLDER_ITEM_COUNT` moved out of `PlaceholderScreens.kt` (where it was private) and into `PlaceholderListViewModel.kt` as an `internal const`, so the test can use it.
- Tokens: ~88k (implementer 70k, review 18k)

### Task 7: Architecture docs, lint and device check
- `docs/architecture.md`: the MVI bullet now spells out the R3 convention (`Android254ViewModel`, `onEvent` in, `Effects` out, navigation and toasts only in the Route's `CollectEffects`, Content taking fields plus `onEvent`, `viewModel { }` until Koin is needed, no ViewModel for logic-free screens) with a `PlaceholderRootViewModel` example. New Resources bullet.
- The formatter rewrapped 5 files (`SearchField.kt`, `Android254ViewModel.kt`, `Android254ViewModelTest.kt`, `PlaceholderListViewModel.kt`, `PlaceholderRootViewModel.kt`), clearing the 6 known `class-signature` hits. Committed separately as `style:`.
- `core/ui/README.md` needed no change; Tasks 2–4 already covered it.
- Reviewer NOTE: lint rerun exited 0; the formatter-only changes have no behavior changes.
- Tokens: ~84k (implementer 67k, review 17k)

## Deviations from spec

None
