# Phase 11: MVI and Resources

## Goal

Set the screen convention every feature will follow: a ViewModel with one `UiState`, an `onEvent` handler for input, and one-off effects that the Route turns into navigation and toasts. This builds on phase 7's toast and events pipeline (ramble `koin-shared-snackbar-scope`). In the same pass, put every app string and image in one resources home in `core/ui`, so features don't each carry their own. Closes #38 and #41.

## What This Phase Delivers

- `Effects<E>` and `CollectEffects`, renamed from phase 7's `Events<E>` and `CollectEvents`, so "event" only means input to a ViewModel.
- `Android254ViewModel<State, Event, Effect>` in `core/ui`: holds the state flow and the effects, and subclasses implement `onEvent`.
- The placeholder root and list screens converted to ViewModels with tests. Their Routes collect effects to navigate and show a toast.
- One resources package in `core/ui` (`core/ui/src/resources/`) with `Android254Strings`, `Android254Images` and `Android254Icons` (moved from `icons/`). All app strings live in `core/ui/composeResources/values/strings.xml`.
- The MVI convention documented in `docs/architecture.md` with an example, and in `core/ui/README.md`.

## Out of Scope

- Kiswahili translations and a `values-sw/` folder (post-MVP #139).
- Fake/real environment switch and `core/testing` (#39), which waits on the domain repository interfaces.
- ViewModels for placeholder screens with no state or logic (detail, item, supporting pane, sheet).
- Koin-provided ViewModels (`koin-compose-viewmodel`), until a ViewModel needs injected dependencies.
- iOS builds and tests (Xcode uninstalled; logged as deferred).

## Success Criteria

- `grep -rn "CollectEvents\|Events<" --include='*.kt' core shared` prints nothing.
- The placeholder root and list ViewModels have tests asserting emitted state and effects, and `./kotlin test -p android` passes.
- No ViewModel takes a navigator, a toast controller, a callback or a `ToastMessage`.
- `shared/composeResources/` no longer exists. Every `Res.string` and `Res.drawable` use goes through `Android254Strings`, `Android254Images` or `Android254Icons`.
- On a device, tapping the placeholder buttons navigates and shows a toast as before.
- `scripts/lint.sh` exits 0.

## Related Docs

- `docs/architecture.md` → Key patterns (Route + Content, MVI)
- `docs/requirements.md` → core/ui effects and toasts, navigation
- `docs/preferences.md` → Naming, Testing
- `core/ui/README.md` → Icons; Showing toasts from a screen
- Phase 7 design: `.spec/archive/2026-10-25-phase7-toast-events-pipeline/design.md`
