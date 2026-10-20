# Phase 2: Specification

## Requirements

### R1. InlineNote icon lines up with the first line of text
- The icon is centred vertically on the first line of the title, or on the first line of the body when there is no title.
- This holds at every font scale and for single- and multi-line text.
- **Check:** in the `InlineNotePreview` set at Light and Light 200%, the icon is centred on the first line in the titled, untitled and long-text samples. A unit test covers the offset helper.

### R2. InlineNote icon scales with the system font size
- The icon's size is its base size (`iconMd`) times the font scale. At 200% font it is twice as large.
- **Check:** the icon is visibly larger in the 200% InlineNote previews. A unit test asserts the scaled size at font scales 1.0, 1.5 and 2.0.

### R3. InlineNote action lines up with the text
- The action label's text starts at the same x as the title and body text.
- The action keeps a touch target of at least 48dp.
- **Check:** in the `InlineNotePreview` samples that have an action ("Refresh", "Learn more"), the label's left edge lines up with the body text's left edge.

### R4. Toast limits its message length
- Both `Toast` overloads take a `maxLines` parameter. The default is 2.
- Text past the limit is cut off with an ellipsis. `Android254ToastHost` uses the default.
- **Check:** a Toast preview with a long message shows 2 lines ending in "…" at 100% and at 200% font.

### R5. StateMessage icon is larger (dropped 2026-10-20)

### R6. `core/ui` README
- `core/ui/README.md` documents:
  - how a feature module depends on `core/ui`
  - the theme and its tokens: colour, extended colours, type, shapes, spacing, sizes, elevation
  - the preview wrappers and annotations, and when to use each one
  - every public component: what it's for, when to use it and when not, its overloads and parameters, its tones or types, and a Kotlin usage snippet
- The Toast entry also covers `Android254ToastHost` and `showToast`.
- It ends with a rule: any change to a component or token updates this README in the same commit.
- **Check:** every public composable, and every public enum under `core/ui/src/components`, appears in the README. Each snippet matches the current signatures.

### R7. Reuse-first instruction
- Root `CLAUDE.md` and root `README.md` each have a short section with three points:
  - check `core/ui` (and its README) before building any UI
  - reuse or extend an existing component instead of making a new one
  - keep the README up to date when components change
- **Check:** read both files. Each one links `core/ui/README.md`, and the `CLAUDE.md` section applies to every agent.

### R8. core/ui tests compile on every target
- Test function names under `core/ui/test` contain no commas, which the iOS (Kotlin/Native) compile rejects.
- **Check:** a grep for backticked test names containing `,` under `core/ui/test` finds nothing, and the JVM tests in `./kotlin test -m ui` pass.

## Non-Functional Requirements

- **NF1. Accessibility:** InlineNote and Toast actions keep a touch target of at least 48dp. Checked in the R3 and R4 previews.
- **NF2. Bind, never paste:** new dp values go only in `theme/`. Check with a grep for `.dp` under `core/ui/src/components`: there are no new hits.
