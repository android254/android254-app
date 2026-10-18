# Phase 1: Specification

## Requirements

### R1. Design-system module
- A `core/ui` kmp/lib module exists, is listed in `project.yaml`, and `shared` depends on it.
- It targets the same platforms as `shared` (`android`, `iosArm64`, `iosSimulatorArm64`).
- **Check:** `./kotlin build` passes; `shared` code can import from `ke.kotlinke.android254.core.ui`.

### R2. Colour tokens
- Light and dark colour schemes carry the Figma colour roles (README → Design system → Colour), e.g. `primary` is `#6633E5` (light) and `#CDBDFF` (dark), and `surface` is `#FBF8FF` / `#12131A`.
- success, onSuccess, successContainer, onSuccessContainer, warning, onWarning, warningContainer and onWarningContainer are available as extended colours for both themes.
- **Check:** unit test in `core/ui/test/` asserts those values for both schemes; colour preview shows every role in light and dark.

### R3. Typography, shape and spacing tokens
- The type scale matches README → Design system → Typography:
  - Space Grotesk Bold for display, headline and titleLarge.
  - Inter for the rest of the UI text.
  - JetBrains Mono for the mono styles, exposed as extra styles.
  - The fonts ship as compose resources.
- Shapes: extraSmall 4, small 8, medium 12, large 16, extraLarge 24 (dp).
- Spacing tokens: screenMargin 16, cardPadding 16, stackGap 12, inlineGap 8, sectionGap 32 (dp).
- **Check:** unit test asserts the sizes and line heights of the styles and the shape and spacing values. The typography preview shows each style with its font.

### R4. Theme and preview tooling
- `Android254Theme(darkTheme = isSystemInDarkTheme())` provides the colour scheme, typography, shapes, extended colours and spacing.
- `core/ui` has a component preview wrapper (theme → Surface → small padding) and a screen preview wrapper (theme → full-size Surface, no padding).
- It also has two grouped multipreview annotations:
  - Components: light, dark, font scale 1.0 and 2.0.
  - Screens: the same, plus 360×800, 412×915, 600×960 and 840×1024.
- **Check:** the theme and token previews use the wrappers and annotations and render in all configurations.

### R5. Dependency injection
- Metro is configured, and an app graph in `shared` provides the tab ViewModels.
- Android and iOS create the graph once at startup.
- **Check:** `./kotlin build` passes; a test resolves each tab ViewModel from the graph.

### R6. Navigation
- Navigation 3 (multiplatform) is set up with one back stack per root tab: Home, Events, Community, Profile.
- Selecting a tab shows that tab's stack. Re-selecting the current tab pops it to its root. Back on a tab root exits (Android).
- **Check:** unit test on the navigation state holder asserts tab switching keeps each stack and re-select pops to root.

### R7. Adaptive app shell
- Below 600dp the shell shows a NavigationBar; from 600dp it shows a NavigationRail.
- Tab order is Home · Events · Community · Profile, with Material Symbols icons (filled when selected) and sentence-case labels.
- Each tab is a placeholder screen made of:
  - `XRoute`, `XContent`, `XViewModel` exposing `StateFlow<XUiState>`
  - a `TopAppBar` and a `StateMessage`-style "Coming soon" body
- **Check:** shell previews at 360 and 840 widths show the bar and the rail; ViewModel tests assert the initial state of each tab.

### R8. Platform entry points
- `MainActivity` and the iOS `ViewController` render the shell inside `Android254Theme`.
- The template `App` button, `Greeting`, and the `compose_multiplatform` drawable are removed.
- **Check:** `./kotlin run -m androidApp` and `./kotlin run -m iosApp` open on the Home tab.

## Non-Functional Requirements

- **NF1. Tokens only:** no raw hex colours or ad-hoc dp values in `shared` UI code; it uses theme roles and spacing tokens. Check: review of the diff.
- **NF2. Accessibility:** navigation items have text labels, and touch targets are at least 48dp. Check: shell previews at 200% font scale show labels without truncation at 360dp.
