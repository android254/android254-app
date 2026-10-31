# Phase 11: Design

### "Event" means input, "effect" means output
**Decision:** ViewModels take `XEvent` through `onEvent`. One-off outputs are `XEffect`, sent through `Effects<E>` and collected with `CollectEffects`, which are renamed from phase 7's `Events<E>` and `CollectEvents`.
**Why:** the team calls ViewModel input "events". Keeping `Events<E>` for output would give one word two opposite meanings.
**Tradeoff:** renames a shipped `core/ui` API and its README, tests and two `shared` callers. Behavior doesn't change.

### UI work is a side effect in the Route
**Decision:** ViewModels never receive callbacks, navigators, toast controllers or `ToastMessage`. They send effects, and the Route maps each one to navigation or a toast.
**Why:** carried over from phase 7 (ramble `koin-shared-snackbar-scope`). A ViewModel outlives the composition, so anything UI-bound handed to it goes stale after a rotation, and the Route is where strings resolve.
**Tradeoff:** every Route writes its own effect mapping.

### A tiny shared base class
**Decision:** `Android254ViewModel<S, E, F>` in `core/ui` owns the `MutableStateFlow` and the `Effects`, and offers `setState { }` and `sendEffect()`. Subclasses implement only `onEvent`.
**Why:** every screen gets the same shape with almost no boilerplate, and the base stays small enough to read in a minute.
**Tradeoff:** `core/ui` gains the lifecycle ViewModel dependency, and screens inherit instead of composing. Anything beyond state and effects stays out of the base.

### ViewModels created with `viewModel { }` for now
**Decision:** Routes create ViewModels with lifecycle's `viewModel { XViewModel(args) }`, which is scoped to the entry's `ViewModelStore` that the navigation shell already provides.
**Why:** the placeholder ViewModels have no dependencies, and the catalog has no `koin-compose-viewmodel`.
**Tradeoff:** switch to Koin's `koinViewModel` when the first ViewModel needs an injected repository.

### Resources live in `core/ui`, behind named objects
**Decision:** all strings and drawables live in `core/ui/composeResources`. Code reads them through `Android254Strings`, `Android254Images` and `Android254Icons` in `core/ui/src/resources/`, the same package as the generated `Res`. `shared` loses its own resources.
**Why:** one place to translate (the `sw` slot) and one accessor style, as `Android254Icons` already has.
**Tradeoff:** feature-specific strings collect in one large file. `app_name` stays in `androidApp/res` for the manifest.

### No `values-sw/` yet
**Decision:** being "ready for sw" means every string is in one file with stable keys, and labels wrap rather than truncate. The folder arrives with the translation (#139).
**Why:** an empty or partial locale folder ships untranslated fallbacks without anyone noticing.
**Tradeoff:** none now.
