---
status: closed
mode: in-place
branch: ramble/koin-shared-snackbar-scope
worktree:
started: 2026-10-25
closed: 2026-10-25
---

# Ramble: Koin and where shared deps like SnackbarHostState live

## Question

Does Koin give the Hilt-style benefit of providing a class from `shared` so feature modules can use it without depending on the shared module? Is that how SnackbarHostState should be provided, and where would it live?

## Log

- Koin 4.2.2 is wired in shared/src/di/AppModule.kt (global container). Features resolve by type and need only koin-core/koin-compose, not the shared module.
- Leaning: SnackbarHostState stays in the Scaffold host; expose a Compose-free event interface bound in appModule; ViewModels never hold SnackbarHostState.
- Tested: with the compiler plugin, a DSL binding with a missing dependency (get<Missing>()) AND koinInject<Unbound>() in a composable both fail the shared iOS build (KOIN-D002). Plugin does give compile-time safety within a module. Needs DEVELOPER_DIR set for iOS builds.
- Open: how the plugin treats a koinInject in a feature module whose binding lives in shared (cross-module). Untested; no feature module exists yet.
- Survive-navigation requirement is about where SnackbarHost lives (above NavDisplay), not singleton state. Real gotcha: showSnackbar from a popped screen's viewModelScope gets cancelled and dismisses the snackbar, so use a fire-and-forget Channel-backed controller collected at the root.
- Chose option 2 (Route handles effects). Built core/ui/src/effects: ToastController + ToastProvider (root owns host, channel-backed), UiEffects<N> (toast/navigate/toastThenNavigate), CollectEffects. App() wrapped in ToastProvider with a demo toast. Shared iOS build and ui tests pass.
- Open: message is a String (no StringResource yet); onAction lambda outlives its ViewModel; collection is not lifecycle-aware (LaunchedEffect only); no koin binding needed.
- Refactored to Events<E> + CollectEvents: ViewModel emits plain events, Route maps them to toast/navigation (strings resolve in Route, no ToastMessage in VM). Callbacks passed into a VM rejected: VM outlives composition, so stale controller/navigator after rotation.
- Added: STARTED gating (CollectEvents + provider drain, Main.immediate), try/catch around onAction with ToastProvider(onActionError), ToastHandle.dismiss, rememberScreenToastController for screen-bound actions, README rule for app-scoped actions. 5 controller tests pass. Not verified on a device: lifecycle gating itself (no UI test).
- Flipped defaults: rememberToastController() returns ScreenToastController; show() is screen-bound (every toast dismissed when the screen leaves composition, with or without action), showAppScoped() outlives it (success-before-navigate, Undo). Safe path is the easy one; risky one is named and greppable. Rejected typed-action registry, lint rule, runtime capture detection.

## Learnings

1. The Koin compiler plugin gives build-time safety for missing bindings, in DSL modules and for `koinInject` in composables (tested: `KOIN-D002`). A feature module whose binding lives in `shared` is untested.
2. A toast survives navigation because the host sits above the nav display, not because the state is a singleton. Calling `showSnackbar` from a popped screen's scope cancels it and dismisses the toast.
3. Built in `core/ui/src/effects`: `ToastProvider` (root host and channel queue, collected only while `STARTED`), `Events<E>` and `CollectEvents` (ViewModel emits plain events, the Route maps them to toast and navigation), and `rememberToastController()`.
4. `show` is screen-bound and `showAppScoped` outlives the screen, for success-before-navigate and Undo. The safe path is the default, and the risky one is named.
5. Rejected: callbacks passed into a ViewModel (stale after rotation), a typed-action registry, a lint rule, runtime capture detection.
6. Open: `String` message with no `StringResource`; where an app-scoped Undo function comes from; the `STARTED` gating has no UI test; Navigation 3 interaction is untested; nothing has run on a device.

## Outcome

- branch kept: ramble/koin-shared-snackbar-scope (5 wip commits: e6b70a5..fd92734)
- skill added: compose-transient-messages
- promoted: phase7-toast-events-pipeline
