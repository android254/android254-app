# Phase 2: Tasks

```
1. Font-scaled, first-line icon helper
   └─> 2. InlineNote alignment and scaling fixes
3. Toast maxLines            (independent)
2, 3 ─> 5. core/ui README
            └─> 6. Reuse-first instruction in CLAUDE.md and README
```

---

### Task 1: Font-scaled, first-line icon helper
**Serves:** R1, R2
**Files:** `core/ui/src/components/TextLineIcon.kt` (new), `core/ui/test/components/TextLineIconTest.kt` (new)

- [x] Add a pure function `fontScaledSize(base: Dp, fontScale: Float): Dp` that returns `base * fontScale`.
- [x] Add `@Composable fun TextLineIcon(imageVector: ImageVector, tint: Color, lineStyle: TextStyle, modifier: Modifier = Modifier, baseSize: Dp = Android254Theme.sizes.iconMd)`. It's a `Box` whose height is `lineStyle.lineHeight` converted to dp with `LocalDensity`. Inside it, an `Icon` sized `fontScaledSize(baseSize, LocalDensity.current.fontScale)`, centred, with `contentDescription = null`. Add a KDoc in the style of the other components.
- [x] Add a preview at the bottom of the file: `@Android254ComponentPreviews`, inside `ComponentPreviewWrapper`, showing a `TextLineIcon` in a `Row` next to a `Text` with the same style.
- [x] Test (`kotlin.test`, results only): `fontScaledSize(20.dp, 1f) == 20.dp`, `fontScaledSize(20.dp, 1.5f) == 30.dp`, `fontScaledSize(20.dp, 2f) == 40.dp`.
- [x] Check: `./kotlin test -m ui` passes, and the preview shows the icon centred on the text line at 100% and 200%.
- [x] Commit: `feat: add font-scaled TextLineIcon`

### Task 2: InlineNote alignment and scaling fixes
**Serves:** R1, R2, R3, NF1, NF2
**Files:** `core/ui/src/components/InlineNote.kt`

- [x] Replace the `Icon` in `InlineNote` with `TextLineIcon(tone.icon(), colors.icon, lineStyle = if (title != null) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall)`.
- [x] Change the action `TextButton` to `contentPadding = PaddingValues(0.dp)` and `Modifier.defaultMinSize(minWidth = sizes.touchMin, minHeight = sizes.touchMin)`, so the label starts in line with the body text. Keep `0.dp` as the only literal, or use `PaddingValues()`.
- [x] Update the KDoc: the icon centres on the first line and scales with the font size.
- [x] Leave `InlineNotePreviewProvider` as it is. It already covers titled, untitled, long text and action samples.
- [x] Check: `./kotlin test -m ui` passes. In the `InlineNotePreview` set (Light, Dark, 200%):
  - the icon is centred on the first line
  - the icon is larger at 200%
  - "Refresh" and "Learn more" line up with the body text
- [x] Commit: `fix: align InlineNote icon and action with its text`

### Task 3: Toast maxLines
**Serves:** R4, NF1
**Files:** `core/ui/src/components/Toast.kt`

- [x] Add `maxLines: Int = 2` to the styled base `Toast` overload and pass it to the message `Text` with `overflow = TextOverflow.Ellipsis`.
- [x] Add `maxLines: Int = 2` to the typed `Toast` overload and pass it through. `Android254ToastHost` keeps the default.
- [x] Update both KDocs: toasts are for short messages, and longer text is cut off at `maxLines`.
- [x] Add a long-message sample (at least 3 lines' worth at 100%) to `ToastPreviewProvider`.
- [x] Check: `./kotlin test -m ui` passes, and the long-message preview shows 2 lines ending in "…" at 100% and 200%.
- [x] Commit: `feat: limit Toast message lines`

### Task 4: StateMessage icon size (removed: StateMessage stays as is)

### Task 5: core/ui README
**Serves:** R6
**Files:** `core/ui/README.md` (new). Read `core/ui/src/**` and `module.yaml`.

- [ ] Write the intro: what `core/ui` is, and the dependency line a feature module adds (`//core/ui`, following `docs/architecture.md`).
- [ ] Write a "Theme and tokens" section: `Android254Theme`, and how to read `MaterialTheme.colorScheme`, `Android254Theme.extendedColors`, `spacing`, `sizes`, `shapes` and `elevation`. Include the "raw values live only in `theme/`" rule.
- [ ] Write a "Previews" section covering:
  - `ComponentPreviewWrapper` and its screen and scene counterparts
  - `@Android254ComponentPreviews` and `@Android254ScreenPreviews`
  - one example preview
- [ ] Write a "Components" section with one entry each for Skeleton, StateMessage, InlineNote, and Toast (with `Android254ToastHost` and `showToast`). Each entry covers:
  - purpose
  - when to use it and when not
  - its overloads and parameters
  - its tones or types
  - a Kotlin snippet matching the current signatures
- [ ] End with a "Reuse first" section:
  - look here before building UI
  - extend a component (a new tone or type, or the styled overload) instead of forking it
  - update this README in the same commit as any component or token change
- [ ] Check: every `public` `@Composable` and `enum class` under `core/ui/src/components` appears in the README (grep), and each snippet's parameter names match the source.
- [ ] Commit: `docs: add core/ui README`

### Task 6: Reuse-first instruction in CLAUDE.md and README
**Serves:** R7
**Files:** `CLAUDE.md`, `README.md`

- [ ] In `CLAUDE.md`, add a `## UI components` section after `## Git` with three points:
  - before building any UI, read `core/ui/README.md` and reuse or extend an existing component
  - add a new component to `core/ui` only when none fits
  - update the README in the same commit as a component change
- [ ] Say that the section applies to every agent and subagent.
- [ ] In `README.md`, add a short "Reusing core/ui" note with the same message and a link to `core/ui/README.md`. Put it in the development or contributing area, or next to "Component library (Figma → Compose)".
- [ ] Check: both files link `core/ui/README.md` and state reuse-first.
- [ ] Commit: `docs: add reuse-first instruction for core/ui`
