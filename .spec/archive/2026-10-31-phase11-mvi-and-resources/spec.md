# Phase 11: Specification

## Requirements

### R1. Effects (renamed from Events)
- `core/ui` exposes `Effects<E>` and `CollectEffects(effects, onEffect)` in place of `Events<E>` and `CollectEvents`. The behavior is unchanged: effects come out in the order sent, each goes to one collector once, one sent before anyone collects is kept, and collection runs only while `STARTED`.
- No code or doc in `core/` or `shared/` refers to the old names.
- **Check:** `./kotlin test -m ui -p android` passes with `EffectsTest`. `grep -rn "CollectEvents\|Events<\|EventsTest" core shared docs/architecture.md` prints nothing.

### R2. Android254ViewModel
- `Android254ViewModel<S, E, F>(initialState: S)` is an abstract multiplatform `ViewModel`. It exposes `state: StateFlow<S>` (starting at `initialState`), `effects: Effects<F>` and `abstract fun onEvent(event: E)`.
- Subclasses change state with `protected fun setState(reduce: S.() -> S)` and send effects with `protected fun sendEffect(effect: F)`.
- **Check:** `./kotlin test -m ui -p android` passes `Android254ViewModelTest`, which asserts that `state` starts at the initial value, that `setState` emits the reduced value, and that sent effects come out of `effects.flow` in order.

### R3. Screen convention
- A screen with state or logic has `XViewModel : Android254ViewModel<XUiState, XEvent, XEffect>`. `XUiState` is an immutable data class, and `XEvent` and `XEffect` are sealed interfaces.
- A ViewModel never receives a navigator, a toast controller, a callback, a `ToastMessage` or a `StringResource`. Navigation and toasts are effects.
- `XRoute` gets the ViewModel, collects `state` with `collectAsStateWithLifecycle`, and handles every effect in `CollectEffects`: pushing or popping through `LocalNavigator`, or showing a toast through `rememberToastController()`. It passes `XContent` the state fields it needs and `onEvent`.
- `XContent` is stateless and is what previews render.
- A screen with no state or logic may skip the ViewModel, and its Route then calls the navigator directly.
- **Check:** reading the placeholder Routes and ViewModels shows this shape, and `grep -n "Navigator\|ToastController\|ToastMessage\|StringResource" shared/src/navigation/*ViewModel.kt` prints nothing.

### R4. Placeholder ViewModels
- `PlaceholderRootViewModel(tab)` backs every tab root. Its events are open detail, open sheet, open supporting pane (Community only) and say hello. Its effects are navigate to a given key and show a hello toast.
- `PlaceholderListViewModel` backs the Events list root. Its state holds the item ids, and its events (item clicked, open sheet) produce navigate effects.
- Tapping each button on a device does what it did before this phase. "Say hello" shows a toast.
- **Check:** `./kotlin test -m shared -p android` passes `PlaceholderRootViewModelTest` and `PlaceholderListViewModelTest`, which assert the initial state and the effect for each event. Then, on a device, the user confirms the buttons and the toast.

### R5. One resources home in core/ui
- Every string the app shows lives in `core/ui/composeResources/values/strings.xml`. The one exception is `app_name` in `androidApp/res/values/strings.xml`, because the Android manifest needs it.
- `core/ui/src/resources/` (package `ke.kotlinke.android254.core.ui.resources`) holds `Android254Strings` (a `StringResource` accessor per string), `Android254Images` (non-icon drawables; empty until the first one is added) and `Android254Icons` with its catalog, moved from `core/ui/src/icons/`.
- Code outside `core/ui/src/resources/` reads strings and drawables only through these objects, never through `Res.string` or `Res.drawable`.
- `shared` has no `composeResources/` folder and no compose resources `packageName` setting.
- Preview sample data (titles, names, sample text inside `@Preview` functions and preview parameter providers) stays as literals.
- **Check:** `ls shared/composeResources` fails. `grep -rn "Res\.string\.\|Res\.drawable\." --include='*.kt' core shared | grep -v "core/ui/src/resources/"` prints nothing. `./kotlin build -m androidApp -p android` passes.

### R6. Docs
- `docs/architecture.md` → Key patterns describes the MVI convention from R3, with a short example of a ViewModel, a Route and a Content.
- `core/ui/README.md` documents `Effects` and `CollectEffects`, `Android254ViewModel`, and a Resources section for the three objects. Each change lands in the same commit as its code.
- **Check:** `grep -n "Android254ViewModel\|CollectEffects\|Android254Strings\|Android254Images" core/ui/README.md docs/architecture.md` lists each name.

## Non-Functional Requirements

- **NF1. Lint:** `scripts/lint.sh` exits 0 at the end of the phase.
- **NF2. iOS:** iOS builds and tests are deferred (Xcode uninstalled). Record them as deferred in the walkthrough.
