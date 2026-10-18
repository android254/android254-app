# Phase 1: Specification

## Requirements

### R1. core/ui module
- `core/ui` is a KMP library module targeting `android`, `iosArm64` and `iosSimulatorArm64`, with Compose enabled and its own resources package.
- It is listed in `project.yaml`, and `shared` depends on it.
- It depends on no other project module.
- **Check:** `./kotlin build` passes, and `core/ui/module.yaml` lists no project-module dependencies.

### R2. Colour roles
- The light and dark colour schemes fill every Material 3 role from the Figma Color collection (Foundations, Theme / Light and Theme / Dark): primary, secondary, tertiary and error families (4 roles each); surface, surfaceDim, surfaceBright, background, the 5 surfaceContainer tones, onSurface, onSurfaceVariant, inverseSurface, inverseOnSurface, inversePrimary; outline and outlineVariant.
- Material roles that Figma doesn't define are derived and documented in code: `onBackground` = `onSurface`, `surfaceVariant` = `surfaceContainerHighest`, `surfaceTint` = `primary`, `scrim` = black.
- Extended colours are exposed through `Android254Theme.extendedColors`:
  - the success and warning families (4 roles each)
  - `surfaceCard`, which follows the card recipe: `surfaceContainerLowest` in light, `surfaceContainerLow` in dark
- The Kotlin gradient is exposed as a `Brush` (`Android254Theme.brand.kotlinGradient`), for accents only.
- Every value matches Figma in both modes.
- **Check:** `./kotlin test -m ui` (the colour tests), and the colour showcase preview compared side by side with Figma Foundations.

### R3. Typography
- Space Grotesk, Inter and JetBrains Mono are bundled as resources in `core/ui`.
- Every one of the 15 Material styles on the Figma Foundations typography specimen maps to its `MaterialTheme.typography` slot, with Figma's font, weight, size, line height and letter spacing.
- The mono styles (Meta, Overline, Code) are exposed through `Android254Theme.monoTypography`, with the same fidelity.
- No style is smaller than 11sp.
- The README typography table matches Figma (see design.md → Figma wins over the README).
- **Check:** `./kotlin test -m ui` (the type scale tests), and the typography showcase preview.

### R4. Shape, spacing and elevation
- Shapes:
  - radius xs 4, sm 8, md 12, lg 16, xl 24, mapped to the Material 3 `Shapes` slots
  - full (pill)
  - semantic aliases: card and sheet = xl, button = full
- Spacing:
  - the Figma scale space 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64
  - the layout aliases screenMargin 16, cardPadding 16, stackGap 12, inlineGap 8, sectionGap 32
  - the retired values 6, 10 and 14 don't exist
- Size: touch min 48, icon container 40, icon sm/md/lg 16/20/24.
- Elevation:
  - levels 1, 2 and 3 and Primary Glow are the exact Figma drop shadows in light theme
  - every level has no shadow in dark theme
  - see design.md → Elevation is a shadow spec
- **Check:** `./kotlin test -m ui` (the token tests), and the shape, spacing and elevation showcase preview compared with Figma Foundations.

### R5. Android254Theme
- The `Android254Theme(darkTheme: Boolean = isSystemInDarkTheme(), content)` composable provides the colour scheme, typography, shapes, extended colours, mono typography and elevation for its content.
- The `Android254Theme` object gives access to the extended values (`extendedColors`, `brand`, `monoTypography`, `spacing`, `sizes`, `shapes`, `elevation`).
- `shared`'s `App()` is wrapped in it.
- **Check:** the showcase previews switch correctly between light and dark, and the app launches with `./kotlin run -m androidApp` showing the themed surface.

### R6. Preview tooling
- `ComponentPreviewWrapper`: theme → `Surface` → small padding (spacing token).
- `ScreenPreviewWrapper`: theme → `Surface(Modifier.fillMaxSize())`, with no padding.
- `@Android254ComponentPreviews`: light and dark × font scale 1.0 and 2.0.
- `@Android254ScreenPreviews`: the component set, plus the 360×800 and 412×915 phone sizes and one 600dp-wide size.
- **Check:** a sample preview annotated with each annotation renders every configuration in Android Studio.

### R7. State components
- `Skeleton`: a placeholder block with a loading animation, sized by its caller, using theme colours.
- `StateMessage`: a centred icon, title, body and optional single action, for Empty, Error and Offline.
- `InlineNote`: a compact note with an icon, an optional title, body text and an optional action. Its tone defaults to Neutral (Figma's `surfaceContainer` design), and Info, Success, Warning and Error are coloured from their container roles. See design.md → InlineNote.
- `Toast`: an `inverseSurface` pill with a tone badge (Success, Info, Warning, Error, Celebrate), a message and an optional action, through a typed overload on top of a styled base. `Android254ToastHost` shows a `Toast` for each message in a `SnackbarHostState`, keeping the tone sent with `showToast(...)`. Celebrate's special visuals and Figma's toast motion are out of scope. See design.md → Toast.
- Each one matches its Figma component, takes only the parameters it needs, and has previews covering its states through a `@PreviewParameter` provider.
- **Check:** each component's previews in Android Studio, compared with Figma.

## Non-Functional Requirements

- **NF1. Bind, never paste:** outside the token files, `core/ui` code has no raw hex colours and no ad-hoc dp values. Check by grepping for `Color(0x` and `.dp` outside `theme/`.
- **NF2. 200% font:** the state components don't clip or overlap at font scale 2.0. Check the fontScale 2.0 previews.
- **NF3. Touch targets:** actions in StateMessage, InlineNote and Toast have at least a 48dp touch target. Check the previews (layout bounds) or the code.
- **NF4. Multiplatform:** the theme and components live in `src/` (common), and only font loading or preview tooling may be platform-specific. Check with `./kotlin build`, which builds every target.
