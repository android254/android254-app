# Phase 11: Walkthrough

## Current state

- Task 1 (Events → Effects) is done and committed.
- Next: Task 2 (Android254ViewModel). Task 3 (icons into resources) can run on its own.
- Known: iOS builds and tests are deferred (Xcode uninstalled), so run `-p android` only.
- Known: until Task 4 deletes `shared/composeResources/values/strings.xml`, the Task 1 grep hits line 4 of that file (the `Events` tab label). That hit is a false positive.
- Open: `docs/requirements.md:109` still says `Events<E>`/`CollectEvents`. No task covers it, so it needs a follow-up edit. Task 7 covers `docs/architecture.md:195`.

## How to verify

- Task 1: `./kotlin test -m ui -p android` and `./kotlin build -m shared -p android` pass. `grep -rn "CollectEvents\|Events<\|EventsTest\|inbox.events" core shared` hits only the tab label XML.

## Changes by task

### Task 1: Rename Events to Effects
- `Events.kt` → `Effects.kt` and `EventsTest.kt` → `EffectsTest.kt`. `Events`/`CollectEvents` are renamed to `Effects`/`CollectEffects` (parameters `effects`, `onEffect`), and the KDoc now says "effect". Test assertions are unchanged.
- In the `ToastController.kt` preview, `PreviewSaveEvent` is now `PreviewSaveEffect`. `DeepLinkInbox.effects` and `AppNavigation` now use `CollectEffects`.
- README section retitled. It now says ViewModel input is an event (`onEvent`) and output is an effect.
- Follow-up: `docs/requirements.md:109` still uses the old names.
- Reviewer NOTE: the README still says "event" where it means a conference event (`EventCard`), which is correct.
- Tokens: ~97k (implementer 73k, review 23k)

## Deviations from spec

None
