# Phase 2: Walkthrough

## Current state

- Tasks 1 and 2 are done: the `TextLineIcon` helper, and the InlineNote icon and action alignment.
- Next: Task 3 (Toast maxLines), then Task 5 and Task 6.
- Open: the iOS step of `./kotlin test -m ui` fails because it can't find an Xcode installation. The JVM tests pass (39 of 39).
- Open: the comma-named tests in `InlineNoteTest.kt` and `ToastTest.kt` failed in Task 1's run but were not reported as failing in Task 2's run.
- Open: the visual checks for the `TextLineIcon` and `InlineNotePreview` previews at 100% and 200% still need a look in Studio.

## How to verify

- `./kotlin test -m ui`: the `TextLineIconTest` tests pass (`fontScaledSize` at 1f, 1.5f and 2f).
- Task 1: in Studio, open the `TextLineIcon` preview and check that the icon is centred on the text line at 100% and 200%.
- Task 2: in the `InlineNotePreview` set (Light, Dark, 200%):
  - the icon is centred on the first line, with and without a title
  - the icon is larger at 200%
  - "Refresh" and "Learn more" start at the same x as the body text

## Changes by task

### Task 1: Font-scaled, first-line icon helper
- Added `core/ui/src/components/TextLineIcon.kt`:
  - `fontScaledSize(base, fontScale)` is a top-level pure function.
  - `TextLineIcon` is a `Box` as tall as `lineStyle.lineHeight`, with a centred, font-scaled `Icon` (`contentDescription = null`), a KDoc and a preview.
- Added `core/ui/test/components/TextLineIconTest.kt`, which asserts results only.
- No `.dp` literals in the component file (NF2).
- The box height assumes `lineStyle.lineHeight` is set. Theme typography always sets it, but a style without one would break the layout.
- NOTE (reviewer): the `./kotlin test -m ui` failure (missing Xcode, commas in the existing test names) is environmental or pre-existing, not caused by this task.

### Task 2: InlineNote alignment and scaling fixes
- `core/ui/src/components/InlineNote.kt`: the icon is now `TextLineIcon`, with `lineStyle` set to `labelLarge` when there's a title and `bodySmall` otherwise.
- The action `TextButton` uses `contentPadding = PaddingValues()` and `defaultMinSize(touchMin, touchMin)`, which keeps the 48dp touch target (NF1) with no `.dp` literal (NF2).
- Updated the KDoc and removed the unused `Icon` and `size` imports. `InlineNotePreviewProvider` is unchanged.
- NOTE (reviewer): labels wider than 48dp sit flush with the text. Only a very short label would be centred inside the 48dp minimum.

## Deviations from spec

None.
