# Phase 2: Core UI Foundations Review

## Goal

Fix what the preview check of phase 1's components turned up, and document `core/ui` so developers reuse its components instead of building their own.

## What This Phase Delivers

- InlineNote: the icon lines up with the first line of text, it grows with the system font size, and the action label starts in line with the text above it.
- Toast: a `maxLines` limit, because toasts carry short messages.
- StateMessage: a larger icon inside its tile.
- `core/ui/README.md`, covering every component, the theme tokens, the preview wrappers and annotations, and how to use each one.
- A reuse-first instruction in the root `CLAUDE.md` and `README.md` that points to the `core/ui` README.

## Out of Scope

- Everything phase 1 deferred:
  - the Celebrate toast's visuals
  - toast motion
  - Skeleton reduce-motion support
  - the other MVP components (`core-ui-components` phase, epic #9)
- Font-scaled icons outside InlineNote. Toast and StateMessage icons sit in fixed-size tiles.
- Screenshot test setup.

## Success Criteria

- At 100% and 200% font, the InlineNote previews show:
  - the icon centred on the first line, whether or not there is a title
  - the icon larger at 200%
  - the action label starting at the same x as the body text
- A Toast preview with a long message stops at the line limit and ends with an ellipsis.
- The StateMessage previews show the larger icon.
- `core/ui/README.md` documents every public component and lists the theme, the tokens and the preview helpers.
- Root `CLAUDE.md` and `README.md` say to check `core/ui` before building UI, and link its README.
- `./kotlin test -m ui` passes.

## Related Docs

- Preferences: `docs/preferences.md`; UI rules: `.claude/rules/android-ui.md`
- Architecture (the `core/ui` packages, typed overloads, "bind, never paste"): `docs/architecture.md`
- Previous phase: `.spec/archive/2026-10-18-phase1-core-ui-foundations/`
