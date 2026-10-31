# Phase 11: Walkthrough

## Current state

- Tasks 1 (Events → Effects) and 2 (Android254ViewModel) are done and committed.
- Next: Task 3 (icons into resources), then Task 4 and Task 5.
- Known: iOS builds and tests are deferred (Xcode uninstalled), so run `-p android` only.
- Known: until Task 4 deletes `shared/composeResources/values/strings.xml`, the Task 1 grep hits line 4 of that file (the `Events` tab label). That hit is a false positive.
- Open: `docs/requirements.md:109` still says `Events<E>`/`CollectEvents`. No task covers it, so it needs a follow-up edit. Task 7 covers `docs/architecture.md:195`.

## How to verify

- Task 1: `./kotlin test -m ui -p android` and `./kotlin build -m shared -p android` pass. `grep -rn "CollectEvents\|Events<\|EventsTest\|inbox.events" core shared` hits only the tab label XML.
- Task 2: `./kotlin test -m ui -p android` passes, including `Android254ViewModelTest` (223 tests).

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
- Tokens: ~70k implementer + review (pending)

## Deviations from spec

None
