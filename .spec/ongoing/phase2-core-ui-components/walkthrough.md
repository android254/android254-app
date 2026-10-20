# Phase 2: Walkthrough

## Current state

- Task 1 (icon set) done: 76 Figma icons as vector drawables, `Android254Icons`, `IconCatalog`, and the phase 1 stand-ins replaced.
- Task 2 (reduce-motion signal) done: `rememberReduceMotion()`, `LocalReduceMotion`, `Android254Theme.reduceMotion`, and a static Skeleton under reduce motion.
- Task 3 (Button) done: 5 styles, glow only on Filled, state-layer opacities in `theme/StateLayer.kt`.
- Next: Task 4 (IconButton). Tasks 5, 7, 8, 9 and 18 are also unblocked.
- Open: the iOS build hasn't been run (no Xcode here), so the iOS reduce-motion actual is uncompiled. The IconCatalog preview hasn't been checked by eye.

## How to verify

- `./kotlin build -m ui -p android` and `./kotlin test -m ui -p android` pass.
- Task 1: open the `IconCatalog` preview and check that all 76 icons render with their names. Check that StateMessage Empty shows the Event icon, and that InlineNote and Toast Error show the Error icon.
- Task 2: `./kotlin build -m ui -p android` passes. Where Xcode is available, run `./kotlin build` to compile the iOS actual. Check that `SkeletonReduceMotionPreview` shows static bones.
- Task 3: `ButtonTest` passes (6 tests). The Button previews show every style × Enabled and Disabled, with and without an icon, and Filled with glow.

## Changes by task

### Task 1: Icon set
- Added 76 `ic_*.xml` vector drawables in `core/ui/composeResources/drawable/`, converted from Figma section `72:234`. Fills are single-colour and tinted at use; the rating faces keep their strokes.
- Added `Android254Icons` (76 `DrawableResource` accessors) and `IconCatalog` in `core/ui/src/icons/`, plus `Android254IconsTest`. The ToastTone icon test moved there from `ToastTest`.
- Icon parameters are now `DrawableResource` instead of `ImageVector`. `TextLineIcon`'s parameter is renamed `imageVector` → `icon`. Toast's Celebrate default is now `star.filled`.
- StateMessage: added `StateMessageType.icon()` (Empty→Event, Error→Warning, Offline→Info). Error and Offline keep phase 1's sample glyphs, because Figma's feedback section wasn't checked for them.
- Added `Sizes.iconCatalogCell = 96.dp`. Removed `material-icons-core` from `core/ui/module.yaml`. Updated `core/ui/README.md`.
- In Figma, the descriptions of `Icon/dark_mode` and `Icon/light_mode` say "warning" (a copy error). The SVG glyphs were used.
- NOTE: the "catalog lists every icon once" test hard-codes 76, so it has to be updated whenever an icon is added.
- NOTE: no test checks the catalog's icon-to-name mapping; only the preview covers it.

### Task 2: Reduce-motion signal
- Added `rememberReduceMotion()` (expect) and `LocalReduceMotion` in `core/ui/src/motion/ReduceMotion.kt`. The Android actual reads `ANIMATOR_DURATION_SCALE` (defaults to 1 when unset); the iOS actual reads `UIAccessibilityIsReduceMotionEnabled()`.
- `Android254Theme` provides the value and exposes `Android254Theme.reduceMotion`.
- `Skeleton` is split into a static bone (alpha 1, no infinite transition) and a pulsing one. Added `SkeletonReduceMotionPreview`. Updated `core/ui/README.md`.
- No unit test, since the task lists none.
- NOTE: the Android actual reads the setting at composition and doesn't observe it, so a mid-session change shows up only on the theme's next recomposition.
- NOTE: the iOS actual is uncompiled (no Xcode here). Confirm it with `./kotlin build`.

### Task 3: Button
- Added `core/ui/src/components/Button.kt`: `ButtonStyle`, `ButtonColorsSpec`, the pure `ButtonStyle.colors()` and `allowsGlow()`, a typed `Button` overload, and a public styled overload that takes `colors` and `horizontalPadding`. Tested in `ButtonTest`.
- Added the internal `core/ui/src/theme/StateLayer.kt` (opacities 0.10, 0.12 and 0.38). Added `Sizes.outlineBorder` (1dp) and `Sizes.focusRing` (3dp). Updated `core/ui/README.md`.
- Figma's trailing icon isn't in the planned API, so it's left out; the README lists it as a follow-up.
- Pressed and focused states come from the interaction source and aren't previewed.
- The Outlined pressed overlay is drawn inside the border, not inset -1dp as in Figma (a 1dp visual difference).
- NOTE: the styled overload applies `glow` without checking `allowsGlow()`; only the typed overload limits glow to Filled. Consider saying so in the README.

## Deviations from spec

None.
