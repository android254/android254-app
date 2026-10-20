# Requirements

What the app does today. This file describes current behaviour and is updated as each phase is archived.

## Code quality
- `scripts/lint.sh` runs ktlint, then detekt, over every `*.kt` and `*.kts` file except `build/` output and nested `.claude/worktrees/`. It runs both tools and exits non-zero if either reports a violation.
- `scripts/lint.sh --format` runs only ktlint's auto-format. Any other argument exits 2. It needs `bash`, `curl` and Java 17+, on macOS or Linux.
- Tool versions are pinned in the script and verified by SHA-256 before use. Downloads are cached in `${XDG_CACHE_HOME:-~/.cache}/android254-lint`.
- ktlint settings live in `.editorconfig`, and detekt settings in `config/detekt/detekt.yml`, layered on detekt's defaults. Composable functions are exempt from naming and parameter-count rules, and Previews from magic-number and unused-member rules.
- No lint baseline files exist.

## CI
- `.github/workflows/ci.yml` runs on pull requests, merge groups, and pushes to `main`, with a read-only token. A newer run on the same ref cancels the older one.
- Jobs `Tests (Android)`, `Build (Android)` and `Lint` run on every PR. `Lint` uploads its reports when it fails.

## Repository rules
- `main`:
  - Requires `Tests (Android)`, `Build (Android)` and `Lint`, each pinned to GitHub Actions, with the branch up to date.
  - Requires 1 approval, with stale approvals dismissed, and code-owner review.
  - Requires linear history and resolved conversations.
  - Allows no force-pushes or deletion.
  - donald-okara may bypass the PR requirement. Admins aren't bound by the rules.
- Merges are squash-only, merged branches are deleted, and auto-merge is available.
- `releases/*` branches can't be force-pushed.
- `.github/CODEOWNERS` assigns every path to @donald-okara.
- These rules are applied by `scripts/github/branch-rules.sh --apply`.

## Design system (`core/ui`)

- `core/ui` is a KMP library (android, iosArm64, iosSimulatorArm64) with no project-module dependencies. `shared` depends on it.
- `Android254Theme(darkTheme = isSystemInDarkTheme())` provides the colour scheme, typography, shapes and the Android254 extras to its content. The app's `App()` is wrapped in it.

### Colour
- The light and dark schemes fill every Material 3 role with the Figma Foundations values. Roles Figma doesn't define are derived: `onBackground` = `onSurface`, `surfaceVariant` = `surfaceContainerHighest`, `surfaceTint` = `primary`, `scrim` = black, and dark `inversePrimary` = `#6633E5`.
- The extended colours are the success and warning families (4 roles each) and `surfaceCard`, which is `surfaceContainerLowest` in light and `surfaceContainerLow` in dark.
- The Kotlin gradient (`#7F52FF` → `#C757BC` → `#FF7597`) is a `Brush`, for accents only.

### Typography
- Space Grotesk (display, headline and title L), Inter (all other Material styles) and JetBrains Mono (the mono styles) are bundled.
- All 15 Material styles and the mono styles (Meta, Overline, Code) use Figma's size, line height, weight and letter spacing. No style is smaller than 11sp; the smallest is 12sp.

### Shape, spacing, size and elevation
- Radius: xs 4, sm 8, md 12, lg 16, xl 24, and full. Semantic shapes: card and sheet = xl, button = pill, toast = 28.
- Spacing: the scale 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64, and the aliases screenMargin 16, cardPadding 16, stackGap 12, inlineGap 8, sectionGap 32. The values 6, 10 and 14 don't exist.
- Sizes: the minimum touch target is 48, the icon container is 40, and icons are 16/20/24. There are also component sizes (skeleton row and lines, state icon tile, toast minimum height).
- Elevation levels 1–3 and Primary Glow are Figma's exact drop shadows in light theme. Dark theme has no shadows.

### Preview tooling
- `ComponentPreviewWrapper` is the theme, then a `Surface`, then 16dp padding. `ScreenPreviewWrapper` is the theme, then a full-size `Surface`, with no padding.
- `@Android254ComponentPreviews` covers light and dark at font scale 1.0 and 2.0. `@Android254ScreenPreviews` adds 360×800, 412×915 and 600×960.

### State components
- `Skeleton` is a caller-sized placeholder that pulses (alpha 0.4–1, 1s, reversing) on `surfaceContainerHighest`. `SkeletonListItem` is a ready-made 72dp loading row.
- `StateMessage` has a centred icon tile, a title, a body and at most one action. Its typed overload (Empty, Error, Offline) picks Figma's tile colours and action style: tonal for Empty, outlined for Error and Offline. A styled base overload takes the colours and style directly.
- `InlineNote` has an icon, an optional title, body text and an optional action. Its tone defaults to Neutral (`surfaceContainer`), and Info, Success, Warning and Error use their container roles. The icon is centred on the first line (of the title, or of the body when there is no title) and scales with the system font size. The action label starts at the same x as the text.
- `TextLineIcon` is an icon centred in a box one text line tall, sized `base × fontScale` (default base `iconMd`). `fontScaledSize(base, fontScale)` is the pure helper behind it.
- `Toast` is an `inverseSurface` pill with a tone badge (Success, Info, Warning, Error, Celebrate), a message and an optional action, through typed and styled overloads. The message stops at `maxLines` (default 2) and ends with an ellipsis. The Celebrate badge is currently plain. `SnackbarHostState.showToast(...)` and `Android254ToastHost` carry the tone. Plain snackbars show as Success. Toasts use the default snackbar motion and placement.
- Every action in these components is shown only when both a label and a callback are given, and has at least a 48dp touch target.

### Rules
- Outside `core/ui/src/theme/`, UI code has no raw hex colours and no ad-hoc dp values.
- The theme and components are common code. Only font loading and preview tooling may be platform-specific.
- `core/ui/README.md` documents every public component, the theme and tokens, and the preview helpers. It is updated in the same commit as any component or token change.
