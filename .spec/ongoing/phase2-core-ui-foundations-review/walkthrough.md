# Phase 2: Walkthrough

## Current state

- Task 1 (font-scaled `TextLineIcon` helper) is done.
- Next: Task 2 (InlineNote alignment and scaling fixes), then Task 3, Task 5 and Task 6.
- Open: `./kotlin test -m ui` exits 1 for reasons outside this phase's changes so far:
  - the iOS step can't find an Xcode installation
  - existing test names in `InlineNoteTest.kt` and `ToastTest.kt` contain commas, which the Kotlin toolchain rejects
- Open: the `TextLineIcon` preview at 100% and 200% still needs a visual check in Studio.

## How to verify

- `./kotlin test -m ui`: the `TextLineIconTest` tests pass (`fontScaledSize` at 1f, 1.5f and 2f).
- Task 1: in Studio, open the `TextLineIcon` preview and check that the icon is centred on the text line at 100% and 200%.

## Changes by task

### Task 1: Font-scaled, first-line icon helper
- Added `core/ui/src/components/TextLineIcon.kt`:
  - `fontScaledSize(base, fontScale)` is a top-level pure function.
  - `TextLineIcon` is a `Box` as tall as `lineStyle.lineHeight`, with a centred, font-scaled `Icon` (`contentDescription = null`), a KDoc and a preview.
- Added `core/ui/test/components/TextLineIconTest.kt`, which asserts results only.
- No `.dp` literals in the component file (NF2).
- The box height assumes `lineStyle.lineHeight` is set. Theme typography always sets it, but a style without one would break the layout.
- NOTE (reviewer): the `./kotlin test -m ui` failure (missing Xcode, commas in the existing test names) is environmental or pre-existing, not caused by this task.

## Deviations from spec

None.
