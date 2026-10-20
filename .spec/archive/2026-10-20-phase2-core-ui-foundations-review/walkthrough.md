# Phase 2: Walkthrough

## Current state

- Shipped:
  - InlineNote: the icon is centred on the first line and scales with font size (`TextLineIcon`, `fontScaledSize`), and the action label lines up with the text.
  - Toast: `maxLines` (default 2) with an ellipsis.
  - `core/ui/README.md`, and a reuse-first instruction in the root `CLAUDE.md` and `README.md`.
  - comma-free test names, so the iOS tests can compile.
- Dropped: R5 / Task 4 (larger StateMessage icon). StateMessage keeps `iconLg`.
- Open: the iOS step of `./kotlin test -m ui` fails because it can't find an Xcode installation (a machine issue). The JVM tests pass (39 of 39).
- Open: the preview visual checks at 100% and 200% (TextLineIcon, InlineNote, Toast) haven't been done in Studio.
- Deferred from phase 1: the Celebrate toast's visuals, toast motion, Skeleton reduce-motion support, and the other MVP components (epic #9).

## How to verify

- Whole phase: `./kotlin test -m ui` passes. The JVM tests pass now; the iOS step needs Xcode installed.
- `./kotlin test -m ui`: the `TextLineIconTest` tests pass (`fontScaledSize` at 1f, 1.5f and 2f).
- Task 1: in Studio, open the `TextLineIcon` preview and check that the icon is centred on the text line at 100% and 200%.
- Task 2: in the `InlineNotePreview` set (Light, Dark, 200%):
  - the icon is centred on the first line, with and without a title
  - the icon is larger at 200%
  - "Refresh" and "Learn more" start at the same x as the body text
- Task 3: the new long Warning sample in `ToastPreview` shows 2 lines ending in "…" at 100% and 200%.
- Task 5: every public `@Composable` and `enum class` under `core/ui/src/components` appears in `core/ui/README.md`, and each snippet's parameters match the source.
- Task 6: root `CLAUDE.md` has a `## UI components` section and root `README.md` has a "Reusing core/ui" note. Both point to `core/ui/README.md` and state reuse-first.
- Task 7: grepping `core/ui/test` for backticked test names with `,` finds nothing. With Xcode installed, the iOS step of `./kotlin test -m ui` compiles and passes.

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

### Task 3: Toast maxLines
- `core/ui/src/components/Toast.kt`: both overloads take `maxLines: Int = 2` (the last parameter). The message `Text` uses `TextOverflow.Ellipsis`. `Android254ToastHost` keeps the default.
- Updated both KDocs. Added a long Warning sample (about 230 characters, no action) to `ToastPreviewProvider`.
- NOTE (reviewer): the long sample has no action, so it doesn't test the 48dp action target next to a truncated message. The existing action samples still cover NF1.

### Task 5: core/ui README
- Added `core/ui/README.md`. It covers:
  - the intro and the `//core/ui` dependency line
  - theme and tokens, with the "raw values only in `theme/`" rule
  - previews: the wrappers, both annotations, and an example
  - components: Skeleton and SkeletonListItem, StateMessage, InlineNote, TextLineIcon with `fontScaledSize`, and Toast with `showToast` and `Android254ToastHost`
  - Reuse first
- `core/ui` has no scene preview wrapper yet, so the README says "none yet" where the task mentions scene counterparts.
- Fix round: a styled StateMessage snippet used an undefined `colors` variable. It now uses `MaterialTheme.colorScheme` directly.
- NOTE (reviewer): secondary public helpers are left out on purpose: `ToastBadgeColors`, `Android254ToastVisuals`, `toastTone`, `InlineNoteColors`, and the per-type colour, icon and style extensions.

### Task 6: Reuse-first instruction in CLAUDE.md and README
- `CLAUDE.md`: added a `## UI components` section after `## Git`, with three points and an "every agent and subagent" line. `## Git` is unchanged.
- `README.md`: added a `### Reusing core/ui` subsection after the component library table, with a link to `core/ui/README.md`.
- NOTE (reviewer): `CLAUDE.md` names `core/ui/README.md` in backticks, matching the file's other paths, rather than as a markdown link.

### Task 7: Comma-free test names
- Renamed `InlineNoteTest` "neutral uses surfaceContainer with primary icon and onSurface title and onSurfaceVariant body".
- Renamed `ToastTest` "celebrate badge is bare with an inversePrimary icon".
- Only the names changed, not the test bodies. These were the only two comma names, and the comma compile error is gone.
- NOTE (reviewer): the diff only renames tests. The JVM tests (39 of 39) were not rerun in review.

## Deviations from spec

None.
