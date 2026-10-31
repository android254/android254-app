# Phase 7: Design

Source: the ramble `koin-shared-snackbar-scope` (`.spec/rambles/2026-10-25-koin-shared-snackbar-scope.md`).

### One host above the navigation display
**Decision:** `ToastProvider` owns the `SnackbarHostState` and renders the toast host over its content; it goes above the nav display.
**Why:** a toast must survive the navigation that follows it, and what keeps it alive is the host staying composed, not the state being a singleton. Calling `showSnackbar` from a popped screen's scope cancels it and dismisses the toast.
**Tradeoff:** the host is laid out over the content, so a screen's own FAB or bottom sheet can overlap it. Placement defaults to the top.

### Fire-and-forget controller over a channel
**Decision:** `ToastController.show` queues into an unlimited `Channel` that the provider drains in its own scope, and returns a `ToastHandle`.
**Why:** a sender never suspends and is never cancelled with its screen. A toast sent before the host is collecting is kept.
**Tradeoff:** a toast on screen when the app stops is dismissed and not re-queued.

### Events, not callbacks into the ViewModel
**Decision:** a ViewModel owns `Events<E>` and sends plain events. The Route collects them with `CollectEvents` and decides what each means.
**Why:** a ViewModel outlives the composition, so a callback or controller handed to it goes stale after a rotation. Mapping events to presentation in the Route keeps `ToastMessage` out of ViewModels and lets the Route resolve strings.
**Tradeoff:** each Route writes its own event-to-presentation mapping. An event is delivered once and is lost if the ViewModel is cleared before the Route collects it.

### Collect only while started
**Decision:** `CollectEvents` and the provider's queue run inside `repeatOnLifecycle(STARTED)` on `Dispatchers.Main.immediate`.
**Why:** an event or toast that arrives in the background would otherwise be handled unseen. `Main.immediate` stops a cancellation at a stop from dropping a received event.
**Tradeoff:** adds the `androidx.lifecycle.runtime.compose` dependency to `core/ui`. The gating has no UI test yet.

### Screen-bound by default, app-scoped by name
**Decision:** `rememberToastController()` returns a `ScreenToastController`. `show` toasts are dismissed when the screen leaves composition. `showAppScoped` outlives it, for a success toast sent just before navigating and for an Undo.
**Why:** the easy call is the safe one. A forgotten choice shows a toast that disappears early, which is harmless, not a stale action running against a cleared ViewModel. The risky call is named and greppable.
**Tradeoff:** leaving composition includes another screen being pushed on top, so a `show` toast on the screen below is dismissed. A typed-action registry, a lint rule and runtime capture detection were rejected as more machinery than a few Undo-style toasts justify.

### Failing actions don't stop the queue
**Decision:** `onAction` runs inside a `try/catch` that rethrows cancellation and passes anything else to `ToastProvider(onActionError)`.
**Why:** an exception in an action would end the drain loop and crash through the `LaunchedEffect`.
**Tradeoff:** the app must wire `onActionError` to crash reporting; the default does nothing.

### No Koin binding
**Decision:** the root creates the controller with `remember`. Nothing is added to `appModule`, and `core/ui` stays Koin-free.
**Why:** the controller's lifetime is the provider's composition, and Routes get it through `rememberToastController()`.
**Tradeoff:** the controller isn't reachable from non-UI code.
