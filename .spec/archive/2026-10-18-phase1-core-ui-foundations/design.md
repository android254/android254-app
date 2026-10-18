# Phase 1: Design

### Figma is the token source
**Decision:** Read the token values from the Figma **Foundations** page (`https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT?node-id=50-235`, file key `DsYW3jrxkn1IyYGIQKwstT`) with the Figma MCP `get_variable_defs` on these nodes:

| Tokens | Node |
|---|---|
| Light colour roles | `55:10` (Theme / Light) |
| Dark colour roles | `55:95` (Theme / Dark) |
| Typography | `56:263` |
| Spacing | `56:340` |
| Shape | `56:378` |
| Elevation and Kotlin gradient | `56:407` (gradient stops: `get_design_context` on `56:424`) |
| Rules | `56:426` |

The README tables are a cross-check.
**Why:** The README lists only 14 of the colour roles and is behind Figma in places. Figma is the design source of truth (architecture.md).
**Tradeoff:** Implementers need Figma MCP access.

### Figma wins over the README
**Decision:** Where the README and Figma disagree, use Figma. Known differences as of 2026-10-18:
- `Label/Small` is 12/16 (README says 11/16).
- `Mono/Meta` and `Mono/Overline` are 12/16 (README says 11/16).
- Every type style has a letter spacing, which the README leaves out (e.g. Display L −1, Title L −0.3, Label M 0.2, Label S 0.3, Mono/Overline 0.5).
- The spacing scale also has `space/2`, `space/40`, `space/48` and `space/64`.

Task 4 updates the README typography table to match.
**Why:** Two sources of truth drift. Figma is the one the designers maintain.
**Tradeoff:** Tests are written against Figma values, so a later Figma change means updating the tests too. That's intended, since it makes token changes visible in review.

### Tertiary and success share values
**Decision:** Keep `tertiary*` (Material) and `success*` (extended) as separate roles even though Figma currently gives them identical values.
**Why:** They mean different things. Status colour means status (README rule 5), while tertiary is a brand accent. Either one can change later without a code sweep.
**Tradeoff:** The values are duplicated, which the tests make explicit.

### Elevation is a shadow spec, not a dp value
**Decision:** Model each elevation level as the exact Figma drop shadows (colour, offset, blur, spread; levels 1 and 2 are two-layer), applied with `Modifier.dropShadow(shape, Shadow(...))`. Dark theme resolves every level to no shadow. Primary Glow is defined as a token now; it's applied in the components phase.
**Why:** Material's single `elevation: Dp` can't reproduce Figma's layered, negative-spread, upward (Level 3) shadows.
**Tradeoff:** It relies on the Compose `dropShadow` API (Compose 1.9+). If the Toolchain's Compose doesn't have it, task 5 stops and reports, and the fallback (mapping to `Modifier.shadow(elevation)`) becomes a design decision.

### Split Track A into two phases
**Decision:** This phase covers the foundations (theme, tokens, preview tooling, state components). The other MVP components go in a later `core-ui-components` phase.
**Why:** Track A has a theme plus 23 components, which is too much for one reviewable phase. Feature developers need the theme and preview tooling first.
**Tradeoff:** Feature modules can't use Button, Card and the other components until the second phase lands.

### Theme API shape
**Decision:** `Android254Theme` is both a composable that wraps `MaterialTheme` and an object exposing the extras (`extendedColors`, `monoTypography`, `spacing`, `elevation`) through CompositionLocals, the same pattern as `MaterialTheme`.
**Why:** Standard Material 3 roles stay on `MaterialTheme.*`. Project-specific tokens get a single, discoverable entry point.
**Tradeoff:** There are two places to look for tokens. The rule is that Material roles come from `MaterialTheme` and Android254 extras come from `Android254Theme`.

### Package layout
**Decision:** Package `ke.kotlinke.android254.core.ui`, with sub-packages `theme`, `preview` and `components`. The resources package is `ke.kotlinke.android254.core.ui.resources`.
**Why:** It matches the app's namespace and keeps the token files (where raw values are allowed, see NF1) in one place.
**Tradeoff:** None significant.

### Toast is built on SnackbarHostState
**Decision:** `Toast` is a stateless visual. `Android254ToastHost` wraps `SnackbarHost` and renders a `Toast` for each `SnackbarData`.
**Why:** It reuses Material's queueing, timing and accessibility announcements on both platforms, with no custom state machine.
**Tradeoff:** Toast behaviour is limited to what `SnackbarHostState` supports (one at a time, three standard durations).

### Dark inversePrimary
**Decision:** Dark `inversePrimary` is `#6633E5`, the light primary.
**Why:** Figma doesn't define it. This is the standard Material inverse, and the user confirmed it on 2026-10-18.
**Tradeoff:** If Figma later adds the role with a different value, `Color.kt` and `ColorTest.kt` change.

### StateMessage: a typed overload on top of a styled base
**Decision:** `StateMessage` has two overloads.
- **Base:** takes the style explicitly: `iconTileColors` (container and content colour) and `actionStyle: StateMessageActionStyle` (`Tonal`, `Outlined`).
- **Convenience:** takes `type: StateMessageType` (`Empty`, `Error`, `Offline`), maps it to Figma's tile colours and action style (Empty is tonal; Error and Offline are outlined), and calls the base.

The icon stays a parameter on both. The user chose this on 2026-10-18.
**Why:** Most screens just say which state they're in and get Figma's styling for free. The base overload leaves room for states Figma hasn't drawn without forking the component.
**Tradeoff:** There's more API surface, and callers of the base overload can drift from Figma. The KDoc points to the typed overload as the default.

### InlineNote: Figma's neutral note as the default, plus tones
**Decision:** `InlineNote(text, modifier, title: String? = null, tone: InlineNoteTone = InlineNoteTone.Neutral, actionLabel, onAction)`.
- `Neutral` is Figma's design (node `117:615`): a `surfaceContainer` panel, 12dp padding, gap and radius, a 20dp icon, the title in Label/Large and the body in Body/Small.
- `Info`, `Success`, `Warning` and `Error` reuse the same layout with their container colour roles.
- The action is optional.

The user chose this on 2026-10-18.
**Why:** Figma only designs the neutral note, but status notes (offline warnings, errors) are expected on feature screens, and tones keep them consistent.
**Tradeoff:** Figma doesn't design the tones or the action yet, so a designer should confirm them. Until then they follow the neutral layout with status container colours.

### Toast: tones through overloads; Celebrate visuals and motion deferred
**Decision:** `Toast` follows the StateMessage pattern.
- **Styled base overload:** takes the badge directly: `badgeColors` (container and icon colour) and `icon`, plus `message`, `actionLabel` and `onAction`.
- **Typed overload:** takes `tone: ToastTone` (`Success`, `Info`, `Warning`, `Error`, `Celebrate`), maps it to Figma's badge colour and icon, and calls the base.
- **Celebrate:** a tone already, but its badge background is left bare (no gradient medallion or confetti) for now.
- **Host:** `Android254ToastHost` reads a custom `Android254ToastVisuals : SnackbarVisuals` (message, tone, action label, duration) so the tone reaches the toast. A `SnackbarHostState.showToast(...)` helper builds it. Plain `SnackbarVisuals` fall back to a default tone.
- **Motion:** uses SnackbarHost's default enter and exit for now.

The user chose this on 2026-10-18.
**Why:** The overloads make toasts easy to extend, matching StateMessage. The Celebrate visual (Kotlin gradient medallion and confetti) and Figma's toast motion (spring drop-in, badge pop, swipe to dismiss, durations per tone) are each their own `core/ui` scope.
**Tradeoff:**
- The Celebrate toast looks plain until its scope lands.
- Toasts don't animate as Figma specifies yet.
- The custom visuals type means callers should use `showToast(...)` rather than `showSnackbar(...)` to get a tone.
