# Phase 7: Toast host and events pipeline

## Goal

Give every screen one way to show a toast that survives the navigation that follows it, and give ViewModels one way to tell their screen that something happened, without either knowing about the other. This turns the ramble `koin-shared-snackbar-scope` into reviewed, shippable code before the first real screen needs it.

## What This Phase Delivers

- `ToastProvider`, the one toast host, owned above the navigation display, with a queue that shows toasts one after another while the app is started.
- `Events<E>` and `CollectEvents` in `core/ui`, so a ViewModel sends plain events and its Route decides what each one means (toast, navigation, or both).
- `rememberToastController()` for Routes, with `show` (belongs to the screen) and `showAppScoped` (outlives it).
- Safe toast actions: a failing action is reported and doesn't stop the queue, and a toast can be dismissed through its handle.
- `App()` wrapped in the provider, with a demo toast.
- `core/ui/README.md` documentation and an interactive preview for the whole pipeline.

## Out of Scope

- Toast messages as `StringResource`. `ToastMessage.message` stays a `String` for now.
- Wiring to a real Navigation 3 display and the first screen that uses `Events`. This phase can't test how a pushed screen interacts with screen-bound toasts.
- Where an app-scoped Undo function comes from (an app scope for use cases).
- A Compose UI test of the `STARTED` gating.
- A typed-action registry, a custom lint rule, and runtime detection of captured screen state.
- Re-queuing a toast that was on screen when the app stopped.

## Success Criteria

- `./kotlin test -m ui -p iosSimulatorArm64` passes, including the new `Events` and toast controller tests.
- `./kotlin build -m shared -p iosSimulatorArm64` passes.
- `scripts/lint.sh` passes.
- In interactive mode, the `ToastProviderInteractivePreview` shows a toast staying up over Home after "Save and go back" on Detail.
- `core/ui/README.md` documents every new public declaration.

## Related Docs

- `.spec/rambles/2026-10-25-koin-shared-snackbar-scope.md` (on `main`; its code is on branch `ramble/koin-shared-snackbar-scope`, last commit `fd92734`).
- `docs/architecture.md`: Key patterns (Route + Content, MVI one-off effects).
- `docs/preferences.md`: Testing, Naming.
- `core/ui/README.md`: Toast, Toast host and motion.
