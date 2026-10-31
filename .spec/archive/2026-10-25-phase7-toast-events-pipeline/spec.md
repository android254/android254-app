# Phase 7: Specification

## Requirements

### R1. Toast provider and queue
- `ToastProvider(modifier, placement, onActionError, content)` owns one `SnackbarHostState` and one `Android254ToastHost`, draws the host over `content`, and provides `LocalToastController`.
- Toasts sent to the controller never suspend the sender. They show one after another in the order sent.
- The queue is drained only while the app is `STARTED`. A toast sent while stopped waits and shows when the app starts again.
- Outside a provider, `LocalToastController` drops toasts.
- **Check:** the controller tests assert the order and the dismissal below; `ToastProvider` appears in the interactive preview; the README states the `STARTED` rule.

### R2. Toast handles and actions
- `ToastController.show(ToastMessage)` returns a `ToastHandle`. `dismiss()` skips a toast still queued and removes one that is showing; the next toast then shows.
- Pressing a toast's action runs its `onAction` once.
- If `onAction` throws, the exception goes to `onActionError` and later toasts still show. Cancellation is never swallowed.
- **Check:** tests in `ToastControllerTest`: a dismissed queued toast never shows, dismissing a showing toast lets the next show, pressing the action runs it, and a throwing action is reported while the next toast shows.

### R3. Events and CollectEvents
- `Events<E>` has `send(event)` and a `flow`. Events come out in the order sent, each to one collector, and one sent before anyone collects is kept.
- `CollectEvents(events, onEvent)` hands each event to the latest `onEvent`, only while the screen is `STARTED`.
- **Check:** `EventsTest` asserts order and keep-before-collect; the README states the `STARTED` rule.

### R4. Screen toast controller
- `rememberToastController()` returns a `ScreenToastController`.
- `show(toast)` toasts are dismissed (or skipped if queued) when the calling composition leaves, whether or not they have an action.
- `showAppScoped(toast)` toasts are not dismissed when the calling composition leaves.
- Routes get their controller from `rememberToastController()`; `LocalToastController` is plumbing and is documented as such.
- **Check:** a test in `ToastControllerTest` shows that after the screen leaves, `show` toasts are gone and the `showAppScoped` toast remains; the README example uses `rememberToastController()` and `showAppScoped`.

### R5. App wiring
- `App()` is wrapped in `ToastProvider` inside `Android254Theme`, and a button press shows a toast through `rememberToastController()`.
- **Check:** `./kotlin build -m shared -p iosSimulatorArm64` passes; on a simulator or device, pressing the button shows the toast.

### R6. Documentation and previews
- `core/ui/README.md` documents `ToastProvider`, `LocalToastController`, `rememberToastController`, `ScreenToastController.show` and `showAppScoped`, `ToastMessage`, `ToastHandle`, `Events`, `CollectEvents`, the `STARTED` rule, and the rule that an app-scoped action may capture only ids and app-scoped functions.
- An interactive `@Android254ScreenPreviews` preview at the bottom of `ToastController.kt` shows a toast staying up over Home after a send from Detail. It goes through `ScreenPreviewWrapper`.
- **Check:** open `ToastProviderInteractivePreview` in interactive mode; read the README section.

## Non-Functional Requirements

- **NF1. No Koin in `core/ui`:** `core/ui` gains no Koin dependency and `appModule` gains no binding. Check: `grep -ri koin core/ui` finds nothing.
- **NF2. Lint:** `scripts/lint.sh` exits 0 with no baseline files added.
- **NF3. Public KDoc:** every new public declaration has KDoc.
