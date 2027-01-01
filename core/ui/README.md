# core/ui

`core/ui` holds the Android254 theme, its design tokens, the shared components, and the preview wrappers and annotations. Every screen and component in the app is built from it.

Packages: `theme`, `preview` and `components`, all under `ke.kotlinke.android254.core.ui`.

## Depending on core/ui

A feature module depends on `core/ui` the same way it depends on `core/domain` and `core/platform`. Add it to `commonMain.dependencies` in the module's `build.gradle.kts`:

```kotlin
implementation(project(":core:ui"))
```

Features depend only on `core/domain`, `core/ui` and `core/platform`, never on each other (see `docs/architecture.md`).

## Theme and tokens

Wrap screens and previews in `Android254Theme`. It provides Material's `MaterialTheme` and the Android254 tokens together.

```kotlin
Android254Theme(darkTheme = isSystemInDarkTheme()) {
    // content
}
```

Read the tokens like this:

| Token | Where it comes from | Example |
|---|---|---|
| Colour roles | `MaterialTheme.colorScheme` | `MaterialTheme.colorScheme.primary` |
| Status and card colours | `Android254Theme.extendedColors` | `Android254Theme.extendedColors.success`, `.successContainer`, `.warning`, `.warningContainer`, `.surfaceCard`, `.checkInCardContainer` (organiser check-in card: primaryContainer in light, grey surfaceVariant in dark), `.qrPlate` (white behind a QR in both themes), `.qrModule` (black QR modules in both themes) |
| Brand accent | `Android254Theme.brand` | `Android254Theme.brand.kotlinGradient` (accents only), `.onGradient` (white content on it, both themes) |
| K mark gradient | `Android254Theme.brand` | `Android254Theme.brand.kotlinMark` is the K's radial gradient, for `AppLogo` and launcher art only |
| Type | `MaterialTheme.typography` | `MaterialTheme.typography.bodyLarge` |
| Mono type | `Android254Theme.monoTypography` | `.meta`, `.overline`, `.code` |
| Material shapes | `MaterialTheme.shapes` | `.small`, `.medium`, `.large` |
| Semantic shapes | `Android254Theme.shapes` | `.card` (24dp), `.tile` (16dp), `.iconTile` (10dp), `.mark` (6dp), `.checkbox` (2dp), `.sheet` (top corners 24dp), `.toast`, `.button`, `.pill` |
| Spacing | `Android254Theme.spacing` | `.space4` to `.space64`, `.screenMargin`, `.cardPadding`, `.stackGap`, `.inlineGap`, `.sectionGap` |
| Component sizes | `Android254Theme.sizes` | `.touchMin`, `.iconContainer`, `.listItemOneLine`, `.listItemTwoLines`, `.listItemThreeLines`, `.iconSm`, `.iconMd`, `.iconLg`, `.stateIconTile`, `.toastMinHeight`, `.outlineBorder`, `.focusRing`, `.focusGap`, `.cardMaxWidth`, `.shortcutTileMinHeight`, `.shortcutTilePaddingStart`, `.shortcutIconTile`, `.chipHeight`, `.chipCountHeight`, `.segmentedHeight`, `.segmentedCheck`, `.fieldMinHeight`, `.fieldMultilineMinHeight`, `.fieldFocusBorder`, `.switchWidth`, `.switchHeight`, `.switchThumbChecked`, `.switchThumbUnchecked`, `.switchTrackBorder`, `.switchInsetChecked`, `.switchInsetUnchecked`, `.avatarXs` to `.avatarXl`, `.avatarStackOverlap`, `.avatarStackBorder`, `.eventDateBlockWidth`, `.eventDateBlockHeight`, `.badgeDot`, `.badgeCountMin`, `.logoTile`, `.sponsorMark`, `.sponsorMarkWide`, `.sponsorOverflowWidth`, `.topBarHeight`, `.stepProgressHeight`, `.statusTimelineMarker`, `.statusTimelineStroke`, `.selectableRadio`, `.selectableRadioBorder`, `.selectableRadioDot`, `.selectedCardBorder`, `.selectableCheckbox`, `.selectableCheck`, `.networkSpokeMin`, `.networkSpokeMax`, `.networkLinkStroke`, `.networkLinkDash`, `.networkCentreRing`, `.networkLegendLine`, `.scannerFrame`, `.scannerFrameMin`, `.scannerCorner`, `.scannerStroke`, `.scannerIndicator` |
| State layers | `Android254StateLayer` | `.DISABLED_CONTENT_OPACITY` (0.38), for a drawing a screen shows as not ready yet; `.SCANNER_SURROUND_OPACITY` (0.60), for the dark scheme's `scrim` over the camera outside the scanner frame |
| Elevation | `Android254Theme.elevation` | `.level1`, `.level2`, `.level3`, `.primaryGlow` |
| Motion tokens | `Android254Theme.motion` | `.DURATION_SHORT_MILLIS` (150), `.DURATION_MEDIUM_MILLIS` (300), `.STAGGER_STEP_MILLIS` (40), `.toastTravel` (24dp), `.BADGE_POP_FROM_SCALE`, `.swipeDismissDistance`, `.TOAST_TIMEOUT_MILLIS`, `.LONG_TOAST_TIMEOUT_MILLIS`, `.toastSpring()`, `.spatial(speed)`, `.effects(speed)` (springs, see Motion) |
| Logo backdrop | `Android254Theme.logoBackdrop` | `.MIN_CONTRAST_RATIO` (3f), `.SAMPLE_SIZE` (32 px), `.ALPHA_THRESHOLD` (128): the wide sponsor logo's plate choice |
| Reduce motion | `Android254Theme.reduceMotion` | `true` when the platform asks for reduced motion (Android animator scale 0, iOS Reduce Motion) |

Usage:

```kotlin
Column(
    Modifier
        .fillMaxWidth()
        .padding(horizontal = Android254Theme.spacing.screenMargin),
    verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.stackGap),
) {
    Text("Upcoming", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
}
```

Elevation is a list of drop shadows, so apply it with the `elevation` modifier and the shape it should follow:

```kotlin
Modifier.elevation(Android254Theme.elevation.level2, Android254Theme.shapes.card)
```

Dark theme resolves every elevation level to no shadow.

### Raw values live only in `theme/`

Hex colours and dp values are defined only in `core/ui/src/theme/`. Everywhere else, bind to a token and never paste a value. A screen or component that writes `Color(0xFF...)`, `16.dp` or `RoundedCornerShape(...)` is off-system. If a value you need is missing, add a token in `theme/` first, then use it.

## Previews

Previews are part of testing, so every composable has one. Put previews at the bottom of the file, and render the stateless component or `...Content`, never the `...Route`.

### Wrappers

- `ComponentPreviewWrapper`: theme, then a `Surface`, then a small inset. Use it for components.
- `ScreenPreviewWrapper`: theme, then a full-size `Surface` with no padding, which matches what a screen gets at runtime. Use it for screens.
- Scene wrappers: none yet. When a screen is shown as a Navigation 3 scene (dialog, bottom sheet, list-detail), add a wrapper here that reproduces that scene's decoration.

### Annotations

- `@Android254ComponentPreviews`: light and dark, each at font scale 1.0 and 2.0. Use it on component previews.
- `@Android254ScreenPreviews`: the same four, plus 412x915 and 600x960 sizes. Use it on screen previews.
- `@Android254WidePreviews`: the Foldable book-portrait (673x841) and Expanded (840x900) sizes, for screens that lay out wider than a phone. Use it with `@Android254ScreenPreviews` on a screen's wide preview.

Use these grouped annotations rather than stacking individual `@Preview`s. For states, use a `@PreviewParameter` provider instead of one preview per state.

### Example

```kotlin
@Android254ComponentPreviews
@Composable
private fun InlineNotePreview(@PreviewParameter(InlineNotePreviewProvider::class) sample: InlineNoteSample) {
    ComponentPreviewWrapper {
        InlineNote(
            text = sample.text,
            title = sample.title,
            tone = sample.tone,
            actionLabel = sample.actionLabel,
            onAction = if (sample.actionLabel != null) ({}) else null,
        )
    }
}
```

## Motion

Springs drive state changes, such as selection, press and enabled. Read them through `Android254Theme.motion`, which holds the M3 Expressive values in `Android254MotionTokens`.

| Family | Use it for | Speed | Damping / stiffness |
|---|---|---|---|
| Spatial | Position, size and scale: a thumb sliding, a check scaling in, an icon bounce | fast, default, slow | 0.6 / 800, 0.8 / 380, 0.8 / 200 |
| Effects | Colour and alpha: container and content colour, a press overlay, a focus ring | fast, default, slow | 1.0 / 3800, 1.0 / 1600, 1.0 / 800 |

- **Spatial or effects?** If something moves or changes size, use spatial. If it only changes colour or alpha, use effects. Spatial springs have damping below 1, so they overshoot and bounce. Effects springs have damping 1, so they settle without overshoot.
- **Speed:** fast for small or quick changes, default for most, slow for large moves across the screen.
- **Shorthands:** `Android254Theme.motion.spatial<T>(speed)` and `Android254Theme.motion.effects<T>(speed)` are composable and read `Android254Theme.reduceMotion`. Pass the result as `animationSpec`, for example `animateColorAsState(target, Android254Theme.motion.effects())`.
- **Pure helpers:** `Android254MotionTokens.spatialSpec<T>(speed, reduceMotion)` and `effectsSpec<T>(speed, reduceMotion)` return the spring, or `snap()` when `reduceMotion` is true. Use them where there's no composable scope, and in tests.
- **Reduce motion:** with `Android254Theme.reduceMotion` on, every spring snaps to its end value. Components keep their final state and drop the animation.
- **Shared toast helpers** (`ke.kotlinke.android254.core.ui.motion`, `MotionSpecs.kt`): `motionSpringsOn(reduceMotion)` is false under reduce motion, and gates spring-driven moves such as a drop-in, a pop or a snap back. `toastFadeSpec<T>()` is the short fade (`DURATION_SHORT_MILLIS`) for exits, and for enters under reduce motion. `toastEnterSpec<T>(reduceMotion)` picks the drop-in spring or that fade. Android254ToastHost uses them, so other components can match its reduce-motion behaviour.
- **Shared state layer and focus ring:** `Modifier.stateLayer(overlay, active, shape)` (`theme/Android254StateLayer.kt`, internal) fades a pressed overlay in and out, and `Modifier.focusRing` (`theme/FocusRing.kt`) fades the focus ring, both on `effects(MotionSpeed.Fast)`. Controls don't animate these themselves. Button, IconButton, Chip, SegmentedButton, Card, ListItem, EventCard, JobCard and ShortcutTile get the fade through the shared helpers, and so do SearchField and Switch for the focus ring.
- **Enabled colours:** wherever a component switches its colours or alpha on `enabled`, it animates them on `effects()` (default speed): Button, IconButton, Chip, Switch and TextField. Under reduce motion they snap.
- **`toastSpring()`:** the toast's own spring (damping 0.6, stiffness 438.6), kept for the drop-in, the badge pop and the snap back after a drag. It's unchanged.

### StateMotionCatalog

`StateMotionCatalog()` (`core/ui/src/theme/StateMotionCatalog.kt`) is the interactive preview for the shared fades. A Button, a Chip, a Card and a ListItem sit under an Enabled switch. Press a control to watch its state layer fade in and out, Tab to a control to watch its focus ring fade, and flip Enabled to watch the colours fade between enabled and disabled. The rows sit in a `LazyColumn` with stable keys, and the Enabled switch state is held above the list so it survives rows scrolling off screen. Its preview is `@Android254ComponentPreviews`, and it works in interactive mode.

### MotionCatalog

`MotionCatalog()` (`core/ui/src/theme/MotionCatalog.kt`) shows every motion token on its own track: the seven springs (including the bouncy spatial spring that moves the navigation selection pill), `toastSpring()`, and the `DURATION_SHORT_MILLIS` and `DURATION_MEDIUM_MILLIS` tweens. Each track moves a circle from point A to point B and back. Tap a track, or use Play all, to run it. Effects tracks also animate the circle's colour and alpha, so the lack of bounce is visible. The reduce-motion switch starts from the platform setting and shows the snap. The rows sit in a `LazyColumn` keyed by label, and Play all still runs every track, including ones scrolled off screen, because each track's progress and animation are held above the list. Its preview is `@Android254ComponentPreviews`, and it works in interactive mode.

### Shared elements

`Modifier.sharedMorph(key, kind)` (`ke.kotlinke.android254.core.ui.motion`, `SharedElement.kt`) morphs an element from one screen into the next: from a tapped card into the detail's header, and back on back.

- Mark the element on both screens with the same `key`. `SharedMorphKind.Element` carries the same content (a photo). `Bounds` is for content that differs, such as a logo tile and an avatar: the two cross-fade inside the moving bounds. `Text` is for a title in two text styles: the bounds move and the text scales to fit, anchored at its start edge. The bounds move on `Android254Theme.motion.spatial()`.
- It needs `LocalSharedTransitionScope` and `LocalSharedVisibilityScope`. The app's navigation host provides both (`SharedElementHost` and a per-entry decorator in `shared/navigation`). Everywhere else, such as previews and tests, they're null and the modifier returns the modifier unchanged.
- It's also a no-op under reduce motion, and while the host shows two panes (the detail sits beside its list, so there's nothing to morph).
- A key must match one source on screen. A list that can show the same item twice keys only the card that was opened. Jobs remembers the opened card (`openedCard` in `JobBoardContent`) and gives only that one the keys.
- Talks and Events reuse it the same way: pass `Modifier.sharedMorph(...)` to the card's hook modifiers and apply the same key in the detail.

### Timelines

For choreographed sequences such as the celebration, use `ke.kotlinke.android254.core.ui.motion` (`Timeline.kt`) instead of one animation per element. One clock runs from 0 to 1, and each element reads its own window of it. This mirrors Figma's keyframe tracks.

- `TimelineWindow(startMillis, durationMillis, easing)` is one keyframe window, and `fractionAt(timeMillis)` is the eased 0..1 inside it. Compose's `EaseOut` and `EaseInOut` match Figma's CSS curves. `Android254MotionTokens.emphasizedDecelerate` is M3's emphasized decelerate curve.
- `springEasing(spring: SpringToken, durationMillis)` turns a spring into an easing curve, so it can sit in a window (Figma exports these as `linear(...)`). Only use it with springs that have damping below 1.
- `rememberTimelinePlayback(durationMillis, key)` plays the timeline once, and changing `key` replays it. It returns a `TimelinePlayback` holding two lambdas, `progress` and `alpha`. Under reduce motion it jumps to the resting frame and fades it in over `DURATION_SHORT_MILLIS`.
- `Modifier.timelineFadeIn(playback, timelineMillis, window, riseBy)` fades an element in on its window and raises it into place.
- Read a playback only in the draw phase (`drawWithCache`/`onDrawBehind`, or the lambda form of `graphicsLayer`). A running timeline then redraws without recomposing. To show a fixed frame in a preview, pass `TimelinePlayback(progress = { 0.3f })`.

## Resources

App resources live in `core/ui/src/resources` (package `ke.kotlinke.android254.core.ui.resources`).

### Icons

`Android254Icons` is the Figma icon set, drawn from `composeResources/drawable`. Use it instead of Material icons, which lack some of Figma's glyphs (`event`, `error`, the brand marks).

- Each accessor is a `DrawableResource`, such as `Android254Icons.Event` or `Android254Icons.BrandGithub`. Draw one with `painterResource`, or pass it to a component's `icon` parameter.
- `IconCatalog()` shows every icon with its Figma name. Its preview is the check that the set matches Figma.
- `Icon/open_in_full` isn’t in Figma. It is the Material glyph, for the button that opens a sheet as a full screen.
- To add an icon, export it from Figma as an Android vector drawable named `ic_<name>.xml` in snake_case after the Figma name, then add an accessor to `Android254Icons` and an entry to the catalog.

```kotlin
Icon(painter = painterResource(Android254Icons.Search), contentDescription = "Search")
```

### Strings

Every string the app shows lives in `core/ui/composeResources/values/strings.xml`, one file for the whole app. The one exception is `app_name` in `androidApp/res/values/strings.xml`, because the Android manifest needs it.

- Read a string only through `Android254Strings`, such as `Android254Strings.TabHome`. Never call `Res.string` outside `core/ui/src/resources/`.
- To add a string, add a snake_case key to `strings.xml`, then an accessor in PascalCase to `Android254Strings`, such as `profile_sign_out` and `ProfileSignOut`.
- Only blame the connection when the server couldn't be reached. For an error body, call `failureText(offline, whenOffline = …)` (`resources/FailureText.kt`), which returns the connection text when `offline` is true and the shared `Android254Strings.ServerError` otherwise. For a toast, use `ServerError` for every failure that isn't `DomainError.Network`.
- Labels wrap rather than truncate, so every text must still fit when the translation is longer. This keeps the app ready for Swahili (`sw`).

```kotlin
Text(text = stringResource(Android254Strings.ProfileSignedInAs, account))
```

### Images

`Android254Images` holds the non-icon drawables, such as illustrations and photos, from `composeResources/drawable`. It is empty until the first one is added. Read drawables only through this object, never through `Res.drawable`. Icons stay in `Android254Icons`.


## Components

Every public component lives in `core/ui/src/components`.

### Focus ring

Every focusable control draws the same focus indicator through `Modifier.focusRing(focused: Boolean, shape: Shape)` (`core/ui/src/theme/FocusRing.kt`, internal). Don't draw a focus border by hand.

- **Gap:** a `Sizes.focusGap` (2dp) `surface` band, drawn just outside the shape's edge, so the fill and the ring never touch.
- **Ring:** a `Sizes.focusRing` (3dp) `onSurface` ring, drawn outside the gap. The ring's outer edge sits 5dp out from the shape.
- **Outline:** the indicator follows the shape's outline, so pills and rounded corners get a matching ring. Only the area outside the shape is painted, so the control's fill, own border and content don't change, focused or not.
- **Layout:** the indicator draws past the bounds and doesn't change the control's size or touch target. A parent that clips cuts it off.
- **Fade:** the ring fades in and out on `effects(MotionSpeed.Fast)` as `focused` changes. Under reduce motion it snaps.
- **Input mode:** the ring shows only when the user is navigating by keyboard or D-pad (`LocalInputModeManager.inputMode == InputMode.Keyboard`), like Material's focus-visible. Compose can give the first focusable focus on its own in touch mode (for example the Jobs search field on a large screen), and that shows no ring. Inspection mode (previews and screenshot tests) always draws it, so forced Focused samples render. A touch-focused text field still shows its caret and the IME.
- **When:** nothing is drawn unless `focused` is true. Each control passes the `focused` flag from its interaction source. Controls with a disabled state (Button, IconButton, Chip) pass `showFocus`, which is `focused` and enabled, and Switch also requires `onCheckedChange` to be set, so disabled and non-focusable controls never show a ring. SegmentedButton and SearchField have no disabled state and pass `focused` directly.

The indicator draws up to 5dp outside the control. A parent that clips to its bounds, or puts edge-to-edge controls flush against its edge, cuts it off. Give the parent room: use inner padding on a Card or container, and `contentPadding` on a `LazyColumn`, `LazyRow` or similar list, so that a control at the edge still has 5dp of clear space around it. Don't clip the parent to its exact bounds.

Apply it to the control's shape, after the fill and border, as Button, Chip, IconButton, Switch and SearchField do. Don't put it inside a `clip`, or the indicator gets cut off. SegmentedButton applies it just outside its `clip`, which is equivalent because only the area outside the shape is painted. A control whose siblings can draw over the indicator should raise the focused item with `zIndex`, as SegmentedButton does.

Contrast, computed from the theme colours (light, then dark):

| Pair | Light | Dark |
|---|---|---|
| Ring (`onSurface`) on surface, its outer side | 16.32:1 | 14.32:1 |
| Ring on gap (`surface`) | 16.32:1 | 14.32:1 |
| Gap on primary fill | 6.30:1 | 10.87:1 |
| Gap on surface parent | 1.00:1 | 1.00:1 |

The ring always has its gap on its inner side, so it never sits on the fill. Against its outer side it has 14:1 or more in both themes, above the 3:1 non-text target. The gap is the surface colour, so it is invisible on a surface parent. It only shows where the parent isn't surface.

Where the 5dp outset lands, per control:

- **Button:** the pill is the whole Row, so there's no touch-target padding. The ring spills 5dp into the parent's padding and any neighbour closer than 5dp.
- **IconButton:** the 40dp icon sits in a 48dp touch target, so the ring fits the 4dp side padding, with 1dp past the target.
- **Chip:** the 32dp pill sits in a 48dp target, so the ring fits the 8dp top and bottom padding. It spills 5dp sideways into a neighbouring chip or the parent's edge.
- **SegmentedButton:** the pill is inset 4dp in the 48dp target, so the ring reaches 1dp past it above and below, and 5dp past the group's start and end. The focused segment has `zIndex` 1, so its ring and gap draw over the next segment's fill and divider, which would otherwise cover them. The group outline is drawn over the segments, inside the pill's bounds, so on the outer sides of the first and last segment it never meets the indicator. On a segment's inner side (every side facing a neighbour, so both sides of a middle segment) the ring and gap spill into the neighbour, and the outline's 1dp top and bottom lines cross that band. The draw order is unchanged, so the outline stays on top there.
- **Switch:** the 32dp track sits in a 48dp target, so the ring fits vertically. It spills 5dp past the 52dp width into neighbours.
- **SearchField:** the field fills the width and has no touch-target padding. The ring spills 5dp past both edges into the screen margin and 5dp above and below into neighbours. A parent clip cuts it.

### Single-line control labels

Labels on controls and badges are single-line (R11, NF2). At 200% font a long label is cut off with an ellipsis (`maxLines = 1` and `TextOverflow.Ellipsis`) instead of wrapping, so the control keeps its height and shape and nothing overlaps. Screen readers still read the full text. Body and card text keeps wrapping.

The rule covers `Button`, `Chip` (label and count), `SegmentedButton`, `StatusBadge` and `CountIndicator`, `ShortcutTile` (label and meta), and the `Value` text of `SettingsRow`. Keep labels short, because at 200% a long label shows only part of its text.

### Button

A pill button for an action, in five styles from Figma: `Filled`, `Tonal`, `Outlined`, `Text` and `Inverse`.

- **Use when** a screen or dialog needs an action. Use `Filled` for the one primary call to action, and `Tonal` or `Outlined` for secondary actions.
- **Don't use when** the control is an icon only (use `IconButton`), or when the action is a row or chip. Keep to one `Filled` button per screen.

Styles (`ButtonStyle`):

| Style | Container | Content | Border |
|---|---|---|---|
| `Filled` | primary | onPrimary | none |
| `Tonal` | primaryContainer | onPrimaryContainer | none |
| `Outlined` | none | primary | 1dp outline |
| `Text` | none | primary | none |
| `Inverse` | inverseSurface | inverseOnSurface | none |

Every style is at least 48dp tall, with a pill shape. `Text` uses 12dp horizontal padding, and the others use 24dp. The icon and label are centred in the pill, so a button wider than its content (for example `Modifier.fillMaxWidth()`) keeps its label in the middle. The label is single-line and truncates with an ellipsis (see [Single-line control labels](#single-line-control-labels)). The label has no weight, so the button's width follows its content, in a bounded or unbounded row alike (a `LazyRow` or `horizontalScroll` works, and so does an `IntrinsicSize` parent). A long label in a narrow bounded parent may push a trailing element instead of truncating. Pressed draws a 10% state layer over the container. Focused draws the shared focus ring (see [Focus ring](#focus-ring)). Disabled draws the labels at onSurface 38%, and the Filled, Tonal and Inverse containers at onSurface 12%. Pressed and focused come from the interaction source, so the caller doesn't set them.

Overloads and parameters:

- `Button(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, style: ButtonStyle = ButtonStyle.Filled, enabled: Boolean = true, leadingIcon: DrawableResource? = null, glow: Boolean = false)`: the default. `leadingIcon` comes from `Android254Icons` and is drawn at `iconMd`.
- `Button(text, onClick, colors: ButtonColorsSpec, horizontalPadding: Dp, modifier, enabled, leadingIcon, glow)`: the styled overload, for colours Figma doesn't draw. `ButtonColorsSpec` is public, and `ButtonStyle.colors(colorScheme)` returns the default spec for each style.
- `glow = true` applies `elevation.primaryGlow`. It only takes effect on `Filled`, see `ButtonStyle.allowsGlow()`.
- `trailingIcon: DrawableResource? = null` (last parameter on both overloads) draws an icon after the label at `iconMd`, in the same colour, such as the arrow on the primary action of `BottomActionBar`. Like the leading icon, it is decorative, so the label alone is announced.

```kotlin
Button(
    text = "Continue with GitHub",
    onClick = onContinue,
    style = ButtonStyle.Inverse,
    leadingIcon = Android254Icons.BrandGithub,
)

Button(text = "Save event", onClick = onSave, glow = true)
```

### IconButton

An icon-only button in a 40dp container, inside a touch target of at least 48dp, in four styles from Figma: `Standard`, `Tonal`, `Filled` and `Outlined`. Pass `selected` as `null` for a plain button, or as `true` or `false` for a toggle, such as a bookmark that's saved.

- **Use when** the action is an icon with no text, such as a toolbar action, a bookmark or a clear button in a field.
- **Don't use when** the action has a label. Use `Button`, or a text action, instead.

Styles (`IconButtonStyle`):

| Style | Plain (`null`) | Toggle unselected (`false`) | Toggle selected (`true`) |
|---|---|---|---|
| `Standard` | no container, onSurfaceVariant icon (Figma) | same as plain | primary icon (Figma) |
| `Tonal` | primaryContainer, onPrimaryContainer icon (Figma) | secondaryContainer, onSecondaryContainer icon (M3) | secondary, onSecondary icon (M3) |
| `Filled` | primary, onPrimary icon (Figma) | surfaceContainer, onSurfaceVariant icon (M3) | primary, onPrimary icon (M3) |
| `Outlined` | 1dp outline border, onSurfaceVariant icon (Figma) | outlineVariant border, onSurfaceVariant icon (M3) | inverseSurface, inverseOnSurface icon, no border (M3) |

Figma draws no toggle state for Tonal, Filled or Outlined, so their toggle colours are Material 3 defaults. Pressed draws a 10% state layer over the container, or over the icon when there's no container. Focused draws the shared focus ring (see [Focus ring](#focus-ring)). Disabled draws the icon at onSurface 38%, and the Filled, Tonal and selected Outlined containers at onSurface 12%.

Overloads and parameters:

- `IconButton(icon: DrawableResource, contentDescription: String?, onClick: () -> Unit, modifier: Modifier = Modifier, style: IconButtonStyle = IconButtonStyle.Standard, selected: Boolean? = null, enabled: Boolean = true)`: the default. `icon` comes from `Android254Icons`, and is drawn at `iconLg`.
- `IconButton(icon, contentDescription, onClick, colors: ButtonColorsSpec, modifier, selected, enabled)`: the styled overload, for colours Figma doesn't draw. `IconButtonStyle.colors(selected, colorScheme)` returns the default spec for each style and selection. The spec type is `ButtonColorsSpec`, shared with `Button`.
- Always set `contentDescription`, because TalkBack reads it. A toggle (`true` or `false`) exposes its checked state through `selectable`. A plain button (`null`) does not.
- Figma swaps the bookmark glyph to its filled version when `Standard` is selected. The API takes one `icon`, so pass the filled icon (`Android254Icons.BookmarkFilled`) when the button is selected.
- **Animation:** the container, content and border colours fade on the effects default spring when `selected` or `enabled` changes. When `icon` changes (Bookmark to BookmarkFilled), the new icon scales and fades in on the spatial fast spring, so it bounces, and the old one scales and fades out. With reduce motion on, both snap.
- **Previews:** `IconButtonInteractivePreview` holds its own toggle, so tapping it plays the colour fade and icon bounce. `IconButtonReduceMotionPreview` is the same toggle under `LocalReduceMotion`, where everything snaps.

```kotlin
IconButton(
    icon = if (isSaved) Android254Icons.BookmarkFilled else Android254Icons.Bookmark,
    contentDescription = "Save event",
    onClick = onSave,
    style = IconButtonStyle.Standard,
    selected = isSaved,
)

IconButton(
    icon = Android254Icons.Close,
    contentDescription = "Clear search",
    onClick = onClear,
    style = IconButtonStyle.Tonal,
)
```

### Chip

A pill that filters, tags or labels, in three styles from Figma: `Assist`, `Filter` and `Topic`. Filter and Topic toggle with `selected`. Assist does not.

- **Use when** a row of tags or filters needs one short label each. `Assist` is an action with an optional leading icon, such as add to calendar. `Filter` narrows a list. `Topic` is a hashtag with an optional count.
- **Don't use when** the control is a button with a label (use `Button`), or an icon only (use `IconButton`). Keep at least 8dp between rows of chips.

Styles (`ChipStyle`):

| Style | Unselected | Selected | Shows |
|---|---|---|---|
| `Assist` | outline border, onSurface label | none (ignores `selected`) | leading icon |
| `Filter` | outline border, onSurfaceVariant label | primaryContainer, onPrimaryContainer label, check | check when selected |
| `Topic` | outline border, onSurfaceVariant mono label | primaryContainer, onPrimaryContainer mono label, check | count pill when set |

The count pill is surfaceContainerHighest when unselected and primary when selected. Only `Topic` shows it.

Figma draws no Topic Disabled state and no selected Topic Pressed state. Those two are derived from the shared rules, so they are not from Figma yet. Topic Disabled uses an onSurface 12% container and onSurface 38% content, with no border. Topic selected Pressed uses the onPrimaryContainer overlay at 10%. Update both when Figma draws them.

Pressed draws a 10% state layer, and focus draws the shared focus ring (see [Focus ring](#focus-ring)). Disabled draws the label at onSurface 38%. Filter's disabled selected state has an onSurface 12% container, as in Figma. A chip is 32dp tall, and its touch target is at least 48dp. The icon, check, label and count stay together as one group. The label is single-line and truncates with an ellipsis when the parent bounds the chip. A chip is a plain wrap-content row with no weighted label, so its width follows its content in any parent (`LazyRow`, `horizontalScroll` and `IntrinsicSize` included). The width animates with `animateContentSize` on the spatial spring when the check appears or disappears, and the container, content and border colours fade on selection. Both snap under reduce motion. A long label in a narrow bounded parent may push a trailing element (the count) instead of truncating.

Overloads and parameters:

- `onClick = null` draws the same pill as a label: it can't be pressed or focused, and TalkBack doesn't call it a button. Use it for topics that only describe something. Never pass an empty `{}`.
- `Chip(label: String, onClick: (() -> Unit)?, modifier: Modifier = Modifier, style: ChipStyle = ChipStyle.Assist, selected: Boolean = false, enabled: Boolean = true, leadingIcon: DrawableResource? = null, count: String? = null)`: the default. `leadingIcon` comes from `Android254Icons` and is drawn at `iconMd`, for any style. `count` shows only for `Topic`, and is ignored for the others.
- `Chip(label, onClick, colors: ButtonColorsSpec, labelStyle: TextStyle, insets: ChipInsets, modifier, leadingIcon, showCheck, selected: Boolean?, count, countColors: ChipCountColors?, enabled)`: the styled overload, for colours Figma doesn't draw. `ChipStyle.colors(selected, colorScheme)` returns the colours for each style, and `ChipStyle.countColors`, `labelStyle` and `insets` return the rest.
- Pure mappers, all unit-tested in `ChipTest`: `allowsSelected()`, `showsCheck(selected)`, `showsCount()`, `colors`, `countColors`, `labelStyle` and `insets`.
- Pass `selected = null` to the styled overload for a plain chip. Pass a boolean for a toggle, which exposes its checked state through `selectable`. The typed overload sets this for you.
- The label is single-line: at 200% font a long label truncates with an ellipsis instead of wrapping or clipping. The count is single-line too.
- **Animation:** the container, content, border and count-pill colours fade on the effects default spring when `selected` or `enabled` changes. The check scales and fades in and out on the spatial default spring, and the label shifts with it as the width changes. With reduce motion on, both snap.
- **Previews:** `ChipInteractivePreview` holds its own selection, so tapping the Filter chip plays the animation. `ChipReduceMotionPreview` is the same toggle under `LocalReduceMotion`, where everything snaps.

```kotlin
Chip(
    label = "Kotlin 2.0+",
    onClick = onFilter,
    style = ChipStyle.Filter,
    selected = isSelected,
)

Chip(
    label = "Jetpack Compose",
    onClick = onTopic,
    style = ChipStyle.Topic,
    selected = true,
    count = "12",
)
```

### SegmentedButton

A single-select pill that switches between two or more views of one screen, such as Scan and My code.

- **Use when** a screen has two or more views of the same content, and exactly one must be shown at a time.
- **Don't use when** the choice is a filter that can take several values (use `Chip` with `Filter`), or when it's an action (use `Button`). Use two or three segments, not more.

Each segment shows its label. The selected segment has a `secondaryContainer` fill, `onSecondaryContainer` text and a check, so selection isn't shown by colour alone. Unselected segments have no fill and `onSurface` text. A 1dp `outline` border surrounds the group, with a divider between segments. The pill draws 40dp tall, inside a touch target of at least 48dp for each segment. The label is single-line: at 200% font it truncates with an ellipsis, and the segment keeps its height, so nothing clips or overlaps. The check and label stay together as one centred group in each segment.

Figma draws two and a selected First or Second, and the API takes any count. Pressed draws a 10% state layer over the segment, and focus draws the shared focus ring (see [Focus ring](#focus-ring)). There is no disabled state, because Figma doesn't draw one.

- `SegmentedButton(options: List<String>, selectedIndex: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)`. It requires at least two options, and `selectedIndex` must be within them, or `null` for a question nobody has answered yet, such as "Was this your first Android254 meetup?". `onSelect` receives the index of the tapped segment, and the caller updates `selectedIndex`.
- Segments are radio buttons in a `selectableGroup`, so TalkBack announces the selected one.
- **Animation:** a segment's fill and content colour fade on the effects default spring when its selection changes. Its check scales and fades in and out on the spatial default spring, and the label shifts with it. With reduce motion on, both snap.
- **Previews:** `SegmentedButtonInteractivePreview` holds its own selection, so tapping a segment plays the animation. `SegmentedButtonReduceMotionPreview` is the same selection under `LocalReduceMotion`, where everything snaps.
- `segmentCorners(index, count)` and `segmentShape(index, count)` give the outer-corner rounding. The first segment rounds its start, the last rounds its end, and a single segment rounds both. Pure, and unit-tested in `SegmentedButtonTest`.

```kotlin
var view by remember { mutableIntStateOf(0) }

SegmentedButton(
    options = listOf("Scan", "My code"),
    selectedIndex = view,
    onSelect = { view = it },
)
```

### TabRow

A row of two or more equal-width tabs, one selected, for switching between the top-level sections of a screen, such as Jobs and People in Community.

- **Use when** a screen has two or more sections that sit side by side under one top bar, and exactly one is shown at a time.
- **Don't use when** the views sit inside a screen's content (use `SegmentedButton`, such as Scan and My code), or when the choice is a filter (use `Chip`).

Each tab is at least 48dp tall. Its label wraps, so at 200% font it grows instead of cutting off. The selected label is `primary` and the others are `onSurfaceVariant`. An indicator sits under the selected label, drawn in `primary` at `Sizes.tabIndicatorHeight` (3dp), with a 1dp `outlineVariant` divider under the row. Tabs are selectables with `Role.Tab`, so TalkBack announces each one and whether it is selected. Focus draws the shared focus ring (see [Focus ring](#focus-ring)) around the label.

- `TabRow(tabs: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)`. It requires at least two tabs, and `selectedIndex` must be within them. `onSelect` receives the index of the tapped tab, and the caller updates `selectedIndex`.
- **Animation:** the indicator's offset and width move on the spatial default spring, following the selected label's measured position, so a label that is wider than its neighbours stretches the indicator. The label colour fades on the effects default spring. Under reduce motion, the indicator and colours snap.
- **Previews:** `TabRowPreview` shows two and three tabs. `TabRowInteractivePreview` holds its own selection, so tapping a tab plays the animation. `TabRowReduceMotionPreview` is the same selection under `LocalReduceMotion`, where everything snaps.

```kotlin
var section by remember { mutableIntStateOf(0) }

TabRow(
    tabs = listOf("Jobs", "People"),
    selectedIndex = section,
    onSelect = { section = it },
)
```

### PickerField

A labelled field that opens a picker instead of the keyboard, drawn like `TextField`. Designed here, because Figma has no picker field yet.

- **Use when** a form asks for something picked from a list, a date or a time.
- **Don't use when** the user types the answer (use `TextField`) or picks from two to four short choices (use `SegmentedButton`).
- `PickerField(value: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: DrawableResource = Android254Icons.ExpandMore, placeholder: String? = null, supportingText: String? = null, errorText: String? = null)`. An empty `value` shows `placeholder`. `errorText` replaces `supportingText` and is announced by TalkBack. The label and value are read as one button.

### Android254DatePicker and Android254TimePicker

Material's date and time pickers in a dialog, with the app's buttons. Show them while a flag in the screen's state is set, opened from a `PickerField`.

- `Android254DatePicker(selected: LocalDate?, earliest: LocalDate, confirmLabel: String, dismissLabel: String, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit)`. Days before `earliest` can't be picked.
- `Android254TimePicker(title: String, selected: LocalTime, confirmLabel: String, dismissLabel: String, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit)`. The time is typed, with AM and PM.

### TextField

A labelled text field for a form, single-line or multiline, from Figma's TextField. The label sits above the field, never as a placeholder.

- **Use when** a form needs one piece of typed text, such as a title. Use `singleLine = false` with `minLines` for a longer description.
- **Don't use when** the field is a search box (use `SearchField`), or when the input is a choice from a fixed set (use `SegmentedButton` or `Chip`).

States, from Figma: Enabled, Focused, Error and Disabled. The field has a 12dp radius and a `surfaceContainerLowest` fill. Enabled draws a 1dp `outline` border, Focused draws 2dp `primary`, and Error draws 2dp `error`, with a trailing error icon and the error text. Disabled draws a `surfaceContainerHighest` fill, an `outlineVariant` border, and the whole field at 60%. Single-line fields are at least 56dp tall, and multiline fields at least 136dp. The field grows with its text.

- `TextField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, supportingText: String? = null, errorText: String? = null, singleLine: Boolean = true, minLines: Int = 1, enabled: Boolean = true, maxLength: Int? = null, placeholder: String? = null, keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default)`.
- `keyboardOptions` and `keyboardActions` go to the underlying text field. Pass `KeyboardType.Uri` with `autoCorrectEnabled = false` and `KeyboardCapitalization.None` for a link field, so Gboard doesn't insert a space after the period. The default is the plain text keyboard.
- `placeholder` is a hint in `onSurfaceVariant` at `bodyLarge`, drawn only while `value` is empty (`showPlaceholder(value, placeholder)`, unit-tested). Figma's Enabled variant shows one.
- Semantics, as Material 3 does it: the label and the field are merged into one node (`mergeDescendants`), with the error on that node. TalkBack reads the label, then the value. While the value is empty it reads the placeholder instead, because the placeholder is only composed then. Nothing is announced twice. No `contentDescription` is set on the text field, so the typed value is never replaced.
- `errorText` puts the field in the Error state, and replaces `supportingText` with the error text. The error is also announced to TalkBack.
- `maxLength` shows a counter as "length/max" under the field, and stops input at the max. The counter is drawn in every state, and faded when disabled, as in Figma.
- Pure helpers, unit-tested in `TextFieldTest`: `textFieldMessage(supportingText, errorText)`, `counterText(value, maxLength)`, `limitToMaxLength(value, maxLength)`, and `showPlaceholder(value, placeholder)`.
- The SearchField's search icon and text field are merged into one node (`mergeDescendants`), so TalkBack reads "Search, <placeholder>" while it's empty and "Search, <query>" once there's one. The icon's `contentDescription` is "Search". Its clear and Filters buttons stay separate nodes.
- Focus is tracked inside the field. The Focused state can't be forced from outside, so previews use the internal `TextFieldContent`.

```kotlin
var title by remember { mutableStateOf("") }

TextField(
    value = title,
    onValueChange = { title = it },
    label = "Talk title",
    supportingText = "Keep it under 60 characters",
    errorText = if (title.isBlank()) "Title is required" else null,
    maxLength = 60,
)
```

### SearchField

A single-line search pill with a search icon, a placeholder, and a clear button. It's from Figma's SearchField.

- **Use when** a screen filters or searches a list. The placeholder says what can be searched, such as "Search roles, companies, skills".
- **Don't use when** the field is a form input with a label (use `TextField`).

The pill has a `surfaceContainerHigh` fill, a 1dp `outline` border, and a 56dp minimum height. Focused draws the shared focus ring (see [Focus ring](#focus-ring)). The clear button shows while the query isn't empty, and sets the query to "". Both trailing buttons are 48dp touch targets.

- `SearchField(query: String, onQueryChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, onSearch: () -> Unit = {}, onFilters: (() -> Unit)? = null, appliedFilters: Int = 0)`.
- `onFilters` shows a Filters button, using `Android254Icons.Tune`. The button is a toggle. It's selected while `appliedFilters` is above zero, and its state reads "N applied".
- `onSearch` runs when the keyboard's search action is pressed.
- Pure helpers, unit-tested in `SearchFieldTest`: `showClear(query)` and `filtersStateDescription(appliedFilters)`.

```kotlin
SearchField(
    query = query,
    onQueryChange = { query = it },
    placeholder = "Search roles, companies, skills",
    onFilters = onOpenFilters,
    appliedFilters = activeFilterCount,
)
```

### ManualCodeField

A `TextField` for a six-character code, as in Figma's check-in frames: a label above, a placeholder, and a help line below. It's for typing a short code, such as a ticket code at the door.

- **Use when** a screen needs a short alphanumeric code typed by hand, such as a ticket code the scanner can't read.
- **Don't use when** the input is free text (use `TextField`), a search (use `SearchField`), or the code can be scanned.

- `ManualCodeField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, placeholder: String? = null, supportingText: String? = null, errorText: String? = null, enabled: Boolean = true, onDone: () -> Unit = {})`.
- The field keeps only letters and digits, uppercases them and stops at six characters before `onValueChange` is called. `filterManualCode(input)` does that filtering, and `MANUAL_CODE_LENGTH` is the length. Both are public, so a ViewModel can apply the same rule.
- The keyboard starts in capitals with autocorrect off, and its action is Done. `onDone` runs when Done is pressed, so a caller can submit the code there.
- Focus, error and disabled states and TalkBack come from `TextField`. A disabled field loses focus, so keep it enabled while a code is being checked if the keyboard should stay up.
- Previews: empty, partial (`M4X`), full (`M4XK7Q`), error and disabled, in `@Android254ComponentPreviews`.

```kotlin
var code by remember { mutableStateOf("") }

ManualCodeField(
    value = code,
    onValueChange = { code = it },
    label = "Ticket code",
    placeholder = "e.g. KK7F3Q",
    onDone = onCheckIn,
)
```

### Switch

A two-state on/off switch, 52×32dp, drawn from Figma's Switch. It's on when `checked` is true.

- **Use when** a setting turns something on or off, usually inside a `SettingsRow` that is the touch target.
- **Don't use when** the choice has more than two options (use `SegmentedButton` or a list of radio choices), or when the action runs something rather than setting a value (use `Button`).

On draws a primary track, an onPrimary thumb with a primary check. Off draws a surfaceContainerHighest track, a 2dp outline border and an outline thumb. Disabled fades the whole switch to 38%. Figma draws no pressed state, so the switch has none.

Focus draws the shared focus ring (see [Focus ring](#focus-ring)) around the track's pill. The off track keeps its 2dp border while focused. This is derived from the shared focus rule, not from Figma. The ring sits outside the 52dp track and doesn't change the layout or the 48dp touch target: it fits in the 48dp touch target's height, but spills past its width. It shows only when the switch is focusable, that is when `onCheckedChange` is set and the switch is enabled.

- `Switch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true)`.
- Pass `onCheckedChange` to make the switch interactive. It has `Role.Switch` toggle semantics, and receives the new value. Pass `null` when a row around the switch handles the toggle, as in `SettingsRow`. Then the switch has no toggle semantics of its own, and the row must expose them.
- The touch target is at least 48dp in both width and height. The 32dp track is centred in it.
- **Animation:** the track, its border, the thumb and the check colour fade on the effects default spring when `checked` changes. The thumb slides from one end to the other and resizes, and its inset moves, on the spatial default spring. The check pops in and out with a scale and fade on the same spring. With reduce motion on, all of it snaps.
- **Previews:** `SwitchInteractivePreview` holds its own value, so tapping it plays the animation. `SwitchReduceMotionPreview` is the same toggle under `LocalReduceMotion`, where everything snaps.
- Previews include a Focused sample for each checked state. They render the stateless `SwitchContent`, because the public API can't force focus.
- Pure helpers, unit-tested in `SwitchTest`: `switchColors(checked, colorScheme)` and `switchAlpha(enabled)`.

```kotlin
Switch(
    checked = notificationsOn,
    onCheckedChange = onNotificationsChange,
)

Switch(
    checked = true,
    onCheckedChange = null,
    enabled = false,
)
```

### SectionHeader

A heading for a group of content on a screen: an optional mono overline above a title, with an optional text action at the end of the title row. The title is a heading for TalkBack.

- **Use when** a screen groups content under a title, such as "Upcoming events", and may offer "See all" for the group.
- **Don't use when** the text is a list row (use `ListItem`), or a title for the whole screen (use the top bar).

- `SectionHeader(title: String, modifier: Modifier = Modifier, overline: String? = null, actionLabel: String? = null, onAction: (() -> Unit)? = null)`.
- The overline uses `monoTypography.overline` in primary, and sits directly above the title with no gap, as in Figma. The title uses `titleLarge`, and the action sits 8dp after it.
- The action is a `Button` in the `Text` style, shown only when both `actionLabel` and `onAction` are set. It has a 48dp touch target.

```kotlin
SectionHeader(
    title = "Upcoming events",
    overline = "THIS WEEK",
    actionLabel = "See all",
    onAction = onSeeAll,
)
```

### ListItem

A row in a list: an optional mono overline, an optional status above the headline, a headline and supporting text, with optional leading and trailing slots. The whole row is one button when it's clickable.

- **Use when** a list shows one entry per row, such as people, events or jobs. Put a `ListItemIcon` or an `Avatar` in `leading`, and a meta label such as "4h" or a `Chevron` in `trailing`.
- **Don't use when** the row is a setting with a switch or value (use `SettingsRow`), or a card-sized entry (use a card).
- `trailing` is for display content, such as a meta label or a chevron. Interactive rows should use `SettingsRow`.
- `status` is a slot above the headline, usually a `StatusBadge` such as Invited or Sending. It reads as part of the row, so the row's TalkBack text includes it. A row with a status and no `onClick` is a plain, merged item, so the status can't be acted on from the row.

- `ListItem(headline: String, modifier: Modifier = Modifier, overline: String? = null, supporting: String? = null, leading: @Composable (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null, onClick: (() -> Unit)? = null, status: (@Composable () -> Unit)? = null)`.
- Line count sets the minimum height: one line (headline only) is 56dp, two (headline and supporting text) is 72dp, and three (overline, headline and supporting text) is 88dp. Vertical padding is 8dp for one line and 12dp for two or three. Three lines align the slots to the top, and one or two centre them. Longer text grows the row. The row is never shorter than the 48dp touch target. Horizontal padding is 16dp, with 16dp between the slots and 2dp between the text lines.
- The overline is primary, the headline is `titleSmall` (Inter SemiBold 16/24), and the supporting text is `bodyMedium` in onSurfaceVariant, as in Figma.
- The row merges its descendants, so TalkBack reads it as one item. `onClick` makes it clickable, with a 10% pressed state and the shared focus ring. Leave it null for a row that isn't interactive.
- Pure helpers, unit-tested in `ListItemTest`: `listItemLineCount(hasOverline, hasSupporting)` and `listItemMinHeight(lineCount)`.
- Figma's Tertiary text line isn't in the API. Add it when a screen needs one.

```kotlin
ListItem(
    headline = "Kotlin meetup",
    overline = "NEXT UP",
    supporting = "Nairobi · 18:30",
    leading = { ListItemIcon(icon = Android254Icons.Event) },
    trailing = { Text("4h", style = Android254Theme.monoTypography.meta) },
    onClick = onOpen,
)
```

### RadioListItem

A list row that is one choice out of several (Figma: the chapters sheet's home-chapter rows). A radio sits on the leading edge, with a headline and optional supporting text.

- **Use when** a list offers one choice, such as picking a home chapter in a sheet.
- **Don't use when** the choice is a card-sized option (use `SelectableCard`).
- `RadioListItem(headline: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, supporting: String? = null)`.
- The whole row is one radio button for TalkBack, with its selected state (`Role.RadioButton`). It has the 10% pressed state and the shared focus ring.
- The radio is the same 20dp ring and 10dp dot as `SelectableCard`'s, in a 48dp slot. The headline is `bodyLarge` (as in `SettingsRow`), and the row follows `ListItem`'s heights and padding.
- Preview: `RadioListItemPreview` shows a selected and an unselected row, in light, dark and at 200%.

```kotlin
RadioListItem(
    headline = "Nairobi",
    supporting = "1,240 members · Next meetup Sat 24 Jan",
    selected = homeChapterId == "chp_nairobi",
    onClick = { onPick("chp_nairobi") },
)
```

### ListItemIcon

The 40dp leading tile for a `ListItem`: a 20dp icon on a primaryContainer tile with 12dp corners and an onPrimaryContainer icon, as in Figma.

- `ListItemIcon(icon: DrawableResource, modifier: Modifier = Modifier, containerColor: Color = primaryContainer, contentColor: Color = onPrimaryContainer)`. `icon` comes from `Android254Icons`. Keep the default colours unless Figma draws the tile in others, as it does for a read `NotificationItem`.
- It's decorative (no content description), because the row's headline carries the meaning.
- In `trailing`, Figma puts the meta label and a 24dp chevron 4dp apart.

### NotificationItem

One row of the notifications inbox (Figma NotificationItem), in `components/NotificationItem.kt`: an icon tile, a mono category with the age at the end of the line, a title and a body.

- **Use when** a list shows messages that can be unread.
- **Don't use when** the rows have no read state. Use `ListItem` for those.
- `NotificationItem(category: String, icon: DrawableResource, title: String, body: String, age: String, unread: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier, horizontalPadding: Dp = spacing.screenMargin)`.
- An unread row has a surfaceContainerLow background across its full width, a primaryContainer tile, a primary category and an 8dp primary dot after the age. A read row has no background or dot, a surfaceContainerHighest tile, and its category in onSurfaceVariant.
- The title wraps. The body stops at two lines with an ellipsis.
- The row is full width, so don't put it in a padded container. On wide screens, pass the screen's side margin as `horizontalPadding`.
- TalkBack reads the row as one item, with the state "New" while it's unread. Pass a null `onClick` for a row that does nothing when tapped.
- Preview: `NotificationItemPreview` shows an unread and a read row.

```kotlin
NotificationItem(
    category = "EVENTS",
    icon = Android254Icons.Event,
    title = "Meetup in 3 days",
    body = notification.body,
    age = "4H AGO",
    unread = true,
    onClick = onOpen,
)
```

### NotificationsButton

The bell in a tab's top bar, in `components/NotificationsButton.kt`. It's `NotificationsButton(hasUnread: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier)`.

- It's a standard `IconButton`, with a `DotIndicator` on the bell while `hasUnread` is true.
- TalkBack says "Notifications", or "New notifications" while there's a dot.
- A Route reads both values from `core/navigation`: `LocalHasUnreadNotifications.current` and `LocalOpenNotifications.current`.
- Preview: `NotificationsButtonPreview` shows the bell with and without the dot.

### SettingsRow

A settings list row: a title with optional supporting text, an optional leading icon, and a trailing control. The whole row is the touch target, and it's at least 56dp tall, as in Figma.

- **Use when** a row is a setting: it turns something on or off (`Switch`), opens a sub-screen (`Chevron`), shows the current choice (`Value`), opens a browser (`External`), opens a confirmation (`Destructive`), or runs one action (`Action`).
- **Don't use when** the row is a list entry such as a person, event or job (use `ListItem`), or the control has more than one choice (use `SegmentedButton` or a sheet).

- `SettingsRow(title: String, modifier: Modifier = Modifier, subtitle: String? = null, icon: DrawableResource? = null, trailing: SettingsRowTrailing = SettingsRowTrailing.Chevron, onClick: (() -> Unit)? = null)`.
- `SettingsRowTrailing` is a sealed interface: `Switch(checked, onCheckedChange, enabled = true)`, `None` (a row that only shows information), `Chevron`, `Value(text)`, `External`, `Destructive` and `Action(label, onClick, style = ButtonStyle.Text, leadingIcon = null, contentDescription = null)`. `Action`'s `style` and `leadingIcon` go to its `Button`. A `contentDescription` replaces the button's TalkBack label, for a short label such as "Copy" that needs to say what it acts on. For example, a Follow toggle is `Outlined` "Follow" and `Tonal` "Following" with `Android254Icons.Check`.
- Figma's leading icon is a bare 24dp glyph, not a `ListItemIcon` tile. `icon` comes from `Android254Icons`, and its colour is onSurfaceVariant (Destructive uses `error`). The onSurfaceVariant colour is assumed from the Figma render, because the icon colour isn't a Figma variable.
- The title uses `bodyLarge` (Inter Regular 16/24), in onSurface. Destructive uses `error`, from the pure `SettingsRowTrailing.titleColor(colorScheme)`, which is unit-tested in `SettingsRowTest`. The subtitle uses `bodyMedium` in onSurfaceVariant, as in Figma.
- `Switch` makes the whole row the toggle (`Role.Switch`, one TalkBack node with its checked state), so `onClick` is ignored. The switch inside is display-only. With `enabled = false` the whole row fades to the disabled switch's opacity and can't be toggled; say why near the row. `Value` and `External` use a chevron or an external-link icon in the trailing slot, with no interaction of their own.
- `Action` is a `Button` (in the `Text` style by default), a 48dp touch target. It stays a separate TalkBack node, so the row doesn't merge it. The button is the row's only interactive element, so `onClick` is ignored.
- The `Value` text is single-line and truncates with an ellipsis at 200% font, so the row keeps its height.
- `SettingsRow` is built on an internal base shared with `ListItem`, which takes the headline style and colour. `ListItem` keeps its own API and look.

```kotlin
SettingsRow(
    title = "Notifications",
    subtitle = "Event reminders",
    icon = Android254Icons.Tune,
    trailing = SettingsRowTrailing.Switch(checked = notificationsOn, onCheckedChange = onNotificationsChange),
)

SettingsRow(
    title = "Theme",
    icon = Android254Icons.Tune,
    trailing = SettingsRowTrailing.Value("System"),
    onClick = onThemeClick,
)
```

### Android254Card

The shared card container for a grouped block of content, such as an event, a job or a session. It draws a `surfaceCard` fill, a 1dp `outlineVariant` border, the `shapes.card` corners (24dp, as in Figma's content cards), `spacing.cardPadding` (16dp) and `elevation.level1`. It's at most 560dp wide, so a card on a tablet stays readable.

- **Use when** a block of content is grouped in one surface, such as an event, a job, a session, a promo or a recap.
- **Don't use when** the surface is one stat (use `StatTile`), a home shortcut (use `ShortcutTile`), or a row in a list (use `ListItem`).

- `Android254Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)`.
- The card hugs its content, so pass `Modifier.fillMaxWidth()` for a full-width card. The 560dp cap applies either way.
- When `onClick` is set, the whole card is one button: it merges its content into one TalkBack node with `Role.Button`, it has a 10% pressed state, and it shows the shared focus ring. Leave `onClick` null for a card that isn't interactive.
- Dark theme takes `surfaceCard` from `extendedColors` (`#1A1B22`), and the elevation resolves to no shadow.

```kotlin
Android254Card(modifier = Modifier.fillMaxWidth(), onClick = onOpenJob) {
    Text("Android engineer", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    Text("Nairobi · Full time", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
```

### StatTile

A stat in a small card: a large value, with a status glyph for the non-neutral tones, and a label under it. Figma's StatTile is 16dp-cornered (`shapes.tile`), not a content card, so it doesn't use `Android254Card`.

- **Use when** a number needs a label and an optional status, such as meetups attended or sessions submitted. Put several in a row for a stats strip.
- **Don't use when** the number is a count on an icon (use `CountIndicator`), or the value needs a whole card of content (use `Android254Card`).

- `StatTile(value: String, label: String, modifier: Modifier = Modifier, tone: StatTileTone = StatTileTone.Neutral)`.
- `StatTileTone` is `Neutral`, `Primary`, `Success`, `Warning` and `Error`. The value colour comes from the pure `StatTileTone.valueColor(colorScheme, extendedColors)`: onSurface, primary, extended success, extended warning and error. The glyph comes from `StatTileTone.icon()`: none for Neutral and Primary, `CheckCircle` for Success, `Warning` for Warning and `Error` for Error, each 20dp in the value colour.
- The value uses `displayMedium` (Space Grotesk Bold 40/48, -0.5 tracking), and the label uses `bodySmall` (Inter 12/18) in onSurfaceVariant, with 4dp between them, as in Figma. The tile is 16dp padding and `outlineVariant` border on `surfaceCard`.
- The tile hugs its content and has no fixed width, so the caller's layout sets it.
- The value and label read as one TalkBack node. The glyph is decorative, because the tone isn't part of the spoken text, so its status isn't announced. Colour and glyph show it on screen only.
- Pure helpers, unit-tested in `StatTileTest`: `valueColor`, and `icon()`.

```kotlin
StatTile(value = "8", label = "Meetups attended", tone = StatTileTone.Success)
```

### AchievementBadge

A badge a member can earn (Figma `151:11686`), in `components/AchievementBadge.kt`: a card with a round medallion, a title and a caption. An earned badge has the Kotlin gradient and a white icon. A locked one is grey with a dashed outline and a small lock.

- **Use when** showing an achievement that is either earned or still locked. Lay them out three to a row, or two when the font scale is 1.5 or more, with 8dp gaps.
- **Don't use when** the tile is a number (use `StatTile`) or a link (use `ShortcutTile`). It isn't clickable.

- `AchievementBadge(title: String, caption: String, icon: DrawableResource, earned: Boolean, modifier: Modifier = Modifier, unlocking: Boolean = false)`.
- `unlocking` plays Figma's unlock motion once (`168:14644`, 2 seconds): the lock pops off, then the gradient medallion springs in. It only applies to an earned badge. Under reduce motion the earned badge crossfades in and nothing moves.
- TalkBack reads the tile as one item, such as "First talk, locked. Give your first talk".
- The tile is at least `sizes.achievementMinHeight` tall. Title and caption take up to two lines each at the default font size, and grow at larger ones.
- **Previews:** `AchievementBadgePreview` (earned and locked), `AchievementBadgeUnlockFramePreview` (the motion at set moments).

### ShortcutTile

A home shortcut: a 32dp primaryContainer icon tile (10dp corners, 20dp icon), a label, and an optional live meta line such as "48 open roles". The tile has `surfaceCard`, a 1dp `outlineVariant` border and 16dp corners (`shapes.tile`), as in Figma.

- **Use when** a home screen links to a section, such as Jobs, People, Quick connect or Submit a talk. Lay them out in a two-column grid with 8dp gaps.
- **Don't use when** the row is a list entry (use `ListItem`), or the tile is a setting (use `SettingsRow`).

- `ShortcutTile(label: String, icon: DrawableResource, onClick: () -> Unit, modifier: Modifier = Modifier, meta: String? = null)`. `icon` comes from `Android254Icons`.
- The width is the caller's (Figma uses 160dp in a two-column grid). The tile is at least 56dp tall, with 10dp padding at the start and 8dp elsewhere, and 8dp between the icon tile and the text.
- The label uses `labelLarge` (Inter SemiBold 14/20) in onSurface, and the meta uses `bodySmall` (Inter 12/18) in onSurfaceVariant.
- The label and meta are single-line and truncate with an ellipsis at 200% font, so the tile keeps its size.
- The whole tile is one button: TalkBack reads the label and meta together with the button role. It has a 10% pressed state and the shared focus ring.
- The icon is decorative, because the label carries the meaning.

```kotlin
ShortcutTile(
    label = "Jobs",
    icon = Android254Icons.Work,
    meta = "48 open roles",
    onClick = onJobs,
    modifier = Modifier.width(160.dp),
)
```

### EventCard

Two event cards from Figma (Cards, Event). `EventCardFeatured` is the hero card on Home, with one per screen. `EventCardCompact` is a row in an Events list. Both sit on `Android254Card`, at 24dp corners (`shapes.card`).

- **Use when** an event needs a card: Featured for the one upcoming event to highlight, and Compact in a list of events.
- **Don't use when** the item is a job, a session or a talk (use `JobCard` or `SessionCard` when they exist), or a ticket (use `TicketCard`).

- `EventCardFeatured(overline, title, venueLine, modifier, rsvpBadge: (@Composable () -> Unit)? = null, attendees: List<String> = emptyList(), extraAttendees: Int = 0, sessionsLabel: String? = null, actionLabel: String?, onAction: () -> Unit, onClick: () -> Unit)`. With a null `actionLabel` the card has no button. The overline is Mono/Overline in primary, the title is `headlineSmall`, and the venue line is `bodySmall` with a 16dp location icon. `rsvpBadge` is a `StatusBadge`, usually with `Success` and `showIcon`. The overline, venue line and sessions label wrap rather than truncate, so at 200% font the card grows taller (Figma: Home / Font scale 200%). The sessions label takes the width left after the avatars and "+N going", end-aligned.
- The Featured card has a 4dp brand strip along its top edge (`Android254Theme.brand.kotlinGradient`), clipped to the card's corners. The strip is decorative.
- The information above the button is one button node: TalkBack reads the overline, title, venue, RSVP state, and "+N going" with the button role, and `onClick` runs on tap. The primary button is its own node, so TalkBack reaches it separately. The card's 16dp padding isn't part of that target.
- The attendee stack shows at most three avatars (`avatarStack`), 32dp, overlapping by 8dp, each with a 2dp `surfaceCard` ring. The avatars are decorative and cleared from TalkBack. `extraAttendees` and any names past three make up the "+N going" label, which carries the meaning. `sessionsLabel` is Mono/Meta on the right.
- `EventCardCompact(month, day, title, metaLine, modifier, spotsBadge: (@Composable () -> Unit)? = null, onClick: () -> Unit)`. A date block of at least 56 × 64dp (`medium` corners, primaryContainer, Mono month and Headline day), which grows with the font, sits beside the title (`titleSmall`, up to two lines), the meta line (`bodySmall`, up to three lines), an optional `spotsBadge` and a chevron. The whole row is one button, like `Android254Card` with `onClick`.
- `avatarStack(names, max = 3)` returns `AvatarStack(shown, overflow)`. It's pure and tested in `EventCardTest`.

```kotlin
EventCardFeatured(
    overline = "UPCOMING MEETUP · JAN 24, 2027",
    title = "January Android254 & Kotlin Meetup",
    venueLine = "iHub Nairobi, Senteu Plaza · 09:30 AM EAT",
    rsvpBadge = { StatusBadge("You're RSVP'd", tone = StatusBadgeTone.Success, showIcon = true) },
    attendees = listOf("Amani Kimani", "Faith Jeptoo", "Mwangi Waweru"),
    extraAttendees = 42,
    sessionsLabel = "4 SESSIONS",
    actionLabel = "View event & sessions",
    onAction = onViewEvent,
    onClick = onViewEvent,
)
```

### JobCard

A job listing from Figma (Cards, JobCard, `69:230`). It sits on `Android254Card` with a 24dp radius and is the whole card's button. Use it for each job in a job board list.

- `JobCard(title, companyLine, tags, highlightedTag, salary, postedAge, saved, onToggleSave, onClick, modifier, logo: Painter? = null, logoUrl: String? = null, logoInitials, featuredLabel: String? = null, verified: Boolean = false, logoModifier: Modifier = Modifier, titleModifier: Modifier = Modifier)`. The logo is a 48dp tile with `medium` corners: the `logo` cropped to fill it, else the `logoUrl` that Coil loads, or `logoInitials` on tertiaryContainer (also shown while the URL loads or if it fails).
- The title is `titleSmall`, the company line is `bodyMedium` and one line, and the salary and posted age are Mono/Meta. The tags are `StatusBadge`s with no icon, wrapped in a `FlowRow`. The tag equal to `highlightedTag` is Success, and the rest are Neutral (`jobTagTone`, pure and tested in `JobCardTest`).
- The bookmark is an `IconButton` (Standard) in the top corner, with `saved` as its selected state. It's its own node, so TalkBack reaches it separately. Its icon is `BookmarkFilled` when saved. Its label is "Save job". TalkBack announces its state as selected or not selected, through the toggle semantics that `IconButton` gets from a non-null `selected`.
- The rest of the card is one merged button node with the pressed overlay and the shared focus ring. `onClick` runs on tap.
- **Animation:** the bookmark inherits its animation from `IconButton`: the colours fade and the icon bounces when it's saved. The card itself doesn't change.
- **Previews:** `JobCardBookmarkInteractivePreview` holds its own saved state, so tapping the bookmark plays the animation. `JobCardBookmarkReduceMotionPreview` is the same toggle under `LocalReduceMotion`, where everything snaps.
- **Featured label:** with `featuredLabel` set, a star and the label sit above the header, in the primary Mono/Overline style. The caller passes the text in capitals, as with `EventCardFeatured`'s overline. The label stays clear of the bookmark.
- **Verified check:** with `verified = true`, a 16dp check-circle sits after the company line, in primary. Its content description is "Verified company". The check stays in view when the company name is long, because the name is what gets truncated.
- With the defaults, the card has neither, and it's the same as before.
- **Hooks:** `logoModifier` goes on the 48dp logo tile and `titleModifier` on the title. They default to nothing. A caller uses them to mark the logo and title for a shared-element morph into a detail screen (`sharedMorph`, see Motion), so `JobCard` doesn't depend on it.

```kotlin
JobCard(
    title = "Senior Android Engineer (KMP)",
    companyLine = "Safaricom · Nairobi",
    tags = listOf("Remote OK", "Full-time", "Kotlin"),
    highlightedTag = "Remote OK",
    salary = "KES 450K – 600K / MO",
    postedAge = "2D AGO",
    saved = isSaved,
    onToggleSave = onToggleSave,
    onClick = onOpenJob,
    logoInitials = "SF",
)
```

### MemberCard

A member in the People you should meet row, from Figma (People tab, Developer network, the Default and New member frames). It sits on `Android254Card` at a fixed `Android254Sizes.memberCardWidth` (152dp).

- **Use when** a member is offered as a connection: one card in a horizontal row of suggestions. Use `Avatar` inside a list row for a member in a plain list.
- **Don't use when** the item is a job, a talk or a session (use `JobCard`, `EventCard` or `TicketCard`), or the row is a full-width list item (use `ListItem`).
- `MemberCard(name: String, overline: String?, sharedTopics: String, connected: Boolean, onConnect: () -> Unit, modifier: Modifier = Modifier, avatarUrl: String? = null, fillHeight: Boolean = false, requested: Boolean = false)`. `avatarUrl` goes to Coil through `Avatar`, and without it the card shows the initials of `name`.
- `requested` marks a connection request already sent. The button reads "Requested", shows a clock and is disabled, the same as `connected` with its check. Pass `requested = true` for a member the user has asked to connect with, and `connected` for one who has accepted.
- The avatar is `AvatarSize.MD`. The overline is the mono overline style in primary (the caller passes the first tag, or null to hide it). The name is `titleSmall` over up to two lines, and the shared-topics line is `bodyMedium` over up to two.
- The Connect button is a full-width `Tonal` `Button`. When `connected` it reads "Connected", shows a check and is disabled. `onConnect` is the only action.
- The name, overline and shared-topics text merge into one TalkBack item, separate from the button.
- The card's height follows its content. To keep cards level, put them in a non-lazy `Row` (with `Modifier.horizontalScroll(rememberScrollState())` if it overflows) with `Modifier.height(IntrinsicSize.Max)`, and pass `fillHeight = true` to each card, which stretches it and pins the Connect button to the bottom. Only use `fillHeight` in a parent with a fixed or intrinsic height: in a merely bounded parent the card expands to fill it. Don't use a `LazyRow` for this: lazy layouts can't be asked for intrinsic sizes and crash. Keep such rows short (People suggestions cap at 10).
- `MemberCardLayout` (internal) takes the avatar as a slot. The previews use it with a flat Painter for the photo case, since they never reach Coil.
- **Previews:** `MemberCardPreview` takes `MemberCardPreviewProvider` and renders four samples: a photo, initials, connected, and a long name that wraps to two lines. `MemberCardFixedHeightPreview` shows two cards with `fillHeight` in an `IntrinsicSize.Max` row.

```kotlin
MemberCard(
    name = member.displayName,
    overline = member.tags.firstOrNull()?.label?.uppercase(),
    sharedTopics = sharedTopicsLine,
    connected = member.id in connectedIds,
    onConnect = { onConnect(member.id) },
    avatarUrl = member.photoUrl,
)
```

### SponsorRow and SponsorLogoRow

Sponsor attribution from Figma (Indicators & identity, SponsorRow, `193:780`). Both take the overline as `label`, which is "Supported by" or "Hosted by". Always label them.

- `SponsorLogo(iconUrl: String? = null, wideUrl: String? = null)` holds a sponsor's logos. `iconUrl` is the square logo for the 48dp tile, and `wideUrl` is the wide logo. Both are optional, and Coil loads them.
- `Sponsor(name: String, logo: SponsorLogo? = null)` is one sponsor for a `SponsorLogoRow`.
- `SponsorRow(label, name, roleLine, onClick, modifier, logo: SponsorLogo? = null)` is the headline sponsor, with the name and a `roleLine` such as "Venue partner · Gold sponsor". The whole row is one button. It's a `ListItem` built on the shared row base, with the overline in onSurfaceVariant and the role line in `bodySmall`, as Figma draws them. The 48dp tile loads `logo.iconUrl` through Coil and draws it fitted. While it loads, on error, or with no icon, the tile shows a monogram of the name. The logo is decorative, because the name is in the text. The row has a 16dp side inset, as list rows do.
- `SponsorLogoRow(label, sponsors: List<Sponsor>, maxVisible = 3, modifier)` shows up to `maxVisible` sponsors as Wide tiles at equal widths. With more, the last tile becomes a "+N" overflow tile, so the row holds `maxVisible` tiles at most. `maxVisible` must be at least 2. The tiles are display-only, so they aren't buttons.
- Each Wide tile draws the sponsor's `iconUrl` when it has one, otherwise its `wideUrl`, otherwise a monogram and the name. The choice is `sponsorRowLogoUrl(logo)`, a pure helper. While the logo loads, on error, or with no URL, the tile shows the monogram and name on the default plate. The plate keeps its shape and border.
- **Backdrop.** When a Wide tile draws a logo, the plate's fill is chosen from the logo's luminance, so a light or dark logo stays readable. The logo is drawn once into a small `ImageBitmap` (`Android254Theme.logoBackdrop.SAMPLE_SIZE`, 32 px square). Transparent pixels (alpha under `ALPHA_THRESHOLD`) are skipped, and the mean luminance is taken. `wideLogoBackdrop(logoLuminance, plate, inverse)` returns the default plate when the logo reaches `MIN_CONTRAST_RATIO` (3:1) against it. Otherwise it returns whichever of the plate and `inverseSurface` contrasts more. A fully transparent logo keeps the default plate.
- **Platform option.** On Android, Coil's hardware bitmaps can't be drawn into a software `ImageBitmap`, so the wide tile's request turns them off through `measurableLogoOptions()` (`allowHardware(false)`). The 48dp icon keeps Coil's default. iOS needs no change, and its `actual` is a no-op.
- Pure helpers, unit-tested in `SponsorRowTest`: `sponsorMonogram`, `sponsorLogoStack`, `sponsorRowLogoUrl`, `averageLuminance`, `contrastRatio` and `wideLogoBackdrop`.
- Previews don't reach Coil. They pass a flat-colour painter through the stateless `SponsorRowBody`, `SponsorWideTileBody` and `SponsorLogoRowLayout`, which are the same shape as Avatar's Painter overload. The previews show light, dark and mid-tone logos on both themes, plus the monogram fallback. Font scale 2.0 comes from the annotation.

```kotlin
SponsorRow(
    label = "Supported by",
    name = "Kasha Health",
    roleLine = "Venue partner · Gold sponsor",
    onClick = onOpenSponsor,
    logo = SponsorLogo(iconUrl = "https://example.com/kasha-icon.png"),
)

SponsorLogoRow(
    label = "Supported by",
    sponsors = listOf(
        Sponsor("Kasha", SponsorLogo(iconUrl = "https://example.com/kasha-icon.png")),
        Sponsor("Twiga", SponsorLogo(wideUrl = "https://example.com/twiga-wide.png")),
        Sponsor("Pesa"),
        Sponsor("Safaricom"),
    ),
)
```

### PromoCard

A tinted promo for one call to action, such as a call for speakers, from Figma's PromoCard (`70:210`). Max one per screen.

- **Use when** a campaign or call needs one clear action on a screen, such as submitting a talk.
- **Don't use when** the item is an event, a job or a session (use the matching card), or a ticket (use `TicketCard`).

- `PromoCard(overline, title, body, actionLabel, onAction, modifier, icon: DrawableResource? = null, badge: (@Composable () -> Unit)? = null)`. It's a `primaryContainer` card at 24dp corners with `spacing.cardPadding`, and no border or shadow. It doesn't use `Android254Card`, because Figma's promo has neither.
- The top row has a 40dp primary icon tile (`shapes.medium`, 20dp icon in `onPrimary`), the mono overline in `onPrimaryContainer` (up to two lines, for large text), and an optional `badge` on the right. The badge is usually a `StatusBadge` with `Warning` and `showIcon`, for a deadline. `icon` is the campaign glyph when it's null, and it's decorative.
- The title is `titleLarge` and the body is `bodyMedium`, both in `onPrimaryContainer`. The action is a filled `Button` at its natural width, which is its own TalkBack node. The card isn't a click target.
- Figma's optional "Presented by" line isn't in this API yet. It's off by default in Figma.

```kotlin
PromoCard(
    overline = "ANDROID254 MEETUP",
    title = "Call for Speakers is open",
    body = "Submit a talk for the Kotlin Kenya & Android254 meetup. First-time speakers get a mentor.",
    actionLabel = "Submit a talk",
    onAction = onSubmitTalk,
    modifier = Modifier.fillMaxWidth(),
    badge = { StatusBadge("All year", tone = StatusBadgeTone.Success, showIcon = true) },
)
```

### OrganiserCheckInCard

The organiser's door check-in card on an event, from Figma's Event detail (Organiser). It shows the check-in state for the day and opens the scanner. It holds no domain types, so Home's event day can reuse it.

- **Use when** an organiser needs to see door check-in progress for an in-person event on its day, and start scanning.
- **Don't use when** the viewer isn't an organiser, or the event is online. The caller decides who sees it.

- `OrganiserCheckInCard(state: OrganiserCheckInCardState, onOpenScanner: () -> Unit, modifier: Modifier = Modifier)`.
- `OrganiserCheckInCardState` has three states. `BeforeDoors(opensAt, expected)` reads "Check-in opens 9:15 AM" and "141 expected", with no progress bar. `Open(checkedIn, total)` reads "Check-in open" and "12 of 141 checked in" with a progress bar. `Closed(checkedIn, total)` reads "Check-in closed" with the same count line and no button. `checkedIn` is null while the count hasn't loaded or failed, which hides the bar. The count line is hidden too, unless `Open` or `Closed` has `countFailed = true`, where it reads "Couldn’t load the check-in count". A `checkedIn` value is shown whatever `countFailed` says. The card has no retry button, so the caller retries. `opensAt` is already formatted by the caller.
- It's a card at 24dp corners with an outline border. It draws `extendedColors.checkInCardContainer`: primaryContainer in light, and a grey surfaceVariant in dark, where the lavender onPrimaryContainer text and the lavender primary button stay legible. The top row has a primary icon tile with the scanner glyph, the mono "ORGANISER" overline and a `titleMedium` title. The filled "Open check-in scanner" button is full width, and shows in `BeforeDoors` and `Open`.
- The progress is `checkedIn / total`, or 0 when `total` is 0.

```kotlin
OrganiserCheckInCard(
    state = OrganiserCheckInCardState.Open(checkedIn = 12, total = 141),
    onOpenScanner = onOpenScanner,
    modifier = Modifier.fillMaxWidth(),
)
```

### TicketCard and TicketCardCompact

Two tickets from Figma (Cards, Ticket, `199:5121`), both with the QR in a slot. The QR is the caller's: the app renders the real member code at runtime, and the previews use a grey placeholder box. Both sit on `Android254Card`, at 24dp corners.

- **Use when** a member needs their entry ticket. `TicketCardCompact` is the event-day row on Home, and `TicketCard` is the full ticket on the Ticket screen.
- **Don't use when** the item is an event (use `EventCard`).

- `TicketCardCompact(overline, name, detail, qr: @Composable () -> Unit, onClick: () -> Unit, modifier = Modifier)`. A 6dp-padded white plate (`shapes.medium`, 12dp) holds the QR at 64dp. Beside it are the overline (`overline`, in primary), the name (`titleSmall`), and the detail (`bodySmall`, in onSurfaceVariant), then a 24dp chevron. The whole row is one button, with the pressed state and focus ring, like `Android254Card` with `onClick`.
- `TicketCard(overline, name, detail: String, footer, qr: @Composable () -> Unit, modifier = Modifier, badge: (@Composable () -> Unit)? = null)`. `badge` sits between the overline and the QR: a Success `StatusBadge` such as "Checked in · 9:41 AM" once the holder is checked in, with `maxLines = Int.MAX_VALUE` so it wraps at 200% font. The QR stays visible. The rest is a centred column that fills the card's width: the overline, a 12dp-padded white plate (`shapes.tile`, 16dp) holding the QR at 216dp, the name (`headlineSmall`), the detail line (`bodyMedium`, in onSurfaceVariant), and the footer (Mono/Meta). It has 24dp padding in total (`cardPadding` plus 8dp). It isn't a click target.
- The white plate uses `extendedColors.qrPlate` in both themes, so the QR stays scannable in Dark, as Figma requires.
- **The QR's label:** give the QR a `contentDescription` such as "Your Android254 member code". In `TicketCardCompact` the row merges its descendants, so that label joins the row's TalkBack label. In `TicketCard` the QR is its own node, and it needs the label directly.
- Figma's full ticket has one line for the event and the date. The API takes that as one `detail` string, so the event and the date share a single paragraph. Build it as `"$title · $date"`.

```kotlin
TicketCardCompact(
    overline = "YOUR TICKET · TODAY",
    name = member.name,
    detail = "Free entry · Show at the door",
    qr = { MemberQrCode(modifier = Modifier.fillMaxSize(), description = "Your Android254 member code") },
    onClick = onOpenTicket,
    modifier = Modifier.fillMaxWidth(),
)
```

### Skeleton

A loading placeholder that keeps the shape of the content it stands in for. It pulses between alpha 0.4 and 1 over one second.

- **Use when** content will appear and the loading state should match the real layout.
- **Don't use when** you need a spinner or progress indicator, or when nothing is loading.

Overloads and parameters:

- `Skeleton(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small)`: a block sized by `modifier`. With `Android254Theme.reduceMotion` on, it stays at full alpha and doesn't pulse.
- `SkeletonListItem(modifier: Modifier = Modifier)`: a fixed-height list row with a rounded avatar block and two text lines. Use it for list loading states.

```kotlin
Skeleton(Modifier.fillMaxWidth().height(Android254Theme.spacing.space64), shape = Android254Theme.shapes.card)
SkeletonListItem()
```

### PullToRefresh

Pull to refresh with a rubber band, in `components/PullToRefresh.kt`. It is `PullToRefresh(refreshing, onRefresh, refreshDescription, modifier, content)`, built on Material's `PullToRefreshBox`.

- **Use when** a whole page refreshes on a pull. The content follows the finger with growing resistance, the spinner shows in the gap above it, and the content springs back. While `refreshing` is true the content rests below the spinner.
- **Don't use when** the content doesn't scroll vertically (the pull comes from the scroll), or the list should stay still under a floating spinner. Use Material's `PullToRefreshBox` for that, as Notifications does.
- **Content:** it fills the component, which clips it. Make it a `verticalScroll` or a lazy list that fills the size, so a short page can be pulled too.
- **Accessibility:** the spinner carries `refreshDescription` while pulled or refreshing.
- **Reduce motion:** the content still follows the finger, and it snaps instead of springing back.
- **Previews:** `PullToRefreshPreview` (`PullToRefreshPreviewProvider`) covers at rest and refreshing.

### StateMessage

A centred full-area state for a list or screen: an icon in a tile, a title, a body and at most one action.

- **Use when** a screen or list is empty, failed to load, or is offline.
- **Don't use when** the message is small and sits beside other content. Use `InlineNote` for that.

Types (`StateMessageType`), styled from Figma:

| Type | Tile colours | Action style |
|---|---|---|
| `Empty` | primaryContainer | `Tonal` |
| `Error` | errorContainer | `Outlined` |
| `Offline` | surfaceContainerHighest | `Outlined` |

The action is a `Button` in the style from the table (`ButtonStyle`). Empty's action is "Turn on reminders", Error's is "Try again" and Offline's is "Retry".

The offline icon tint is an assumption, since Figma gives no icon colour for it.

Overloads and parameters:

- `StateMessage(type: StateMessageType, title: String, body: String, modifier: Modifier = Modifier, icon: DrawableResource? = type.icon(), actionLabel: String? = null, onAction: (() -> Unit)? = null)`: the default. It applies the type's colours and action style.
- `StateMessage(title: String, body: String, iconTileColors: StateMessageIconTileColors, actionStyle: ButtonStyle, modifier: Modifier = Modifier, icon: DrawableResource? = null, actionLabel: String? = null, onAction: (() -> Unit)? = null)`: the styled overload, for states Figma doesn't draw.
- `actionStyle` takes a `ButtonStyle`, and the action is drawn with `Button`. Use `Tonal` or `Outlined`, the two styles Figma uses for a StateMessage action.
- `StateMessageIconTileColors(container, content)`: the tile's container and icon tint.
- The action shows only when both `actionLabel` and `onAction` are set, with a 48dp touch target.

```kotlin
StateMessage(
    type = StateMessageType.Error,
    title = "Couldn’t load events",
    body = "Check your connection and try again.",
    icon = Android254Icons.Warning,
    actionLabel = "Try again",
    onAction = onRetry,
)
```

Styled overload, for a state Figma doesn't draw:

```kotlin
StateMessage(
    title = "Nothing saved yet",
    body = "Save an event and it will show up here.",
    iconTileColors = StateMessageIconTileColors(
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.onSecondaryContainer,
    ),
    actionStyle = ButtonStyle.Outlined,
    icon = Android254Icons.Event,
    actionLabel = "Browse events",
    onAction = onBrowse,
)
```

### DetailPlaceholder

The detail pane's content while a list shows beside no open detail, in `components/DetailPlaceholder.kt`. It is `DetailPlaceholder(title, body, modifier = Modifier, icon = Android254Icons.Info)`: an `Android254Scaffold` with an Empty `StateMessage` centred in it, so it clears the system bars like any detail pane.

- **Use when** a list-pane key registers `detailPlaceholder` and you own the copy. Say what to pick, such as "Pick a role".
- **Don't use when** the screen is empty because it has no data. Use `StateMessage` for that.

### StatusTimeline

The vertical progress of a talk through its status steps (Figma: TalkStatusStep, 2455:10586), in `components/StatusTimeline.kt`. It is `StatusTimeline(steps: List<StatusTimelineStep>, modifier)`, where a `StatusTimelineStep(title, supporting: String?, state: StatusTimelineStepState)` has one of four states.

- **States:** `Done` is a filled primary circle with a check, `Current` is a primary ring with a dot, `Upcoming` is an outline ring, and `Closed` is an outline ring with a cross. The marker is `sizes.statusTimelineMarker` (24dp) with a `sizes.statusTimelineStroke` (2dp) ring.
- **Connectors:** a primary line joins a Done step to the next one, and an outline line joins the rest. Steps are separated by `spacing.stackGap`.
- **Text:** the title is `titleSmall` in onSurface, and the supporting line is `bodyMedium` in onSurfaceVariant. A missing supporting line is left out.
- **Accessibility:** each step merges into one item that reads "<title>, <state>, <supporting>". The state words ("done", "current", "not started", "closed") come from `Android254Strings.StatusTimeline*`, through the pure helper `statusTimelineContentDescription(step, stateLabel)`.
- **Previews:** `StatusTimelinePreview` shows all four states in one timeline, with the light, dark and font-scale variants from `@Android254ComponentPreviews`.

### InlineNote

A compact, non-interactive note with a tone icon, an optional title and body text. Use it sparingly, about one per screen.

- **Use when** a section needs a short, inline hint, status or warning.
- **Don't use when** the message blocks the screen or needs a full-area layout. Use `StateMessage` for that, or `Toast` for a transient message.

Tones (`InlineNoteTone`):

| Tone | Container | Icon |
|---|---|---|
| `Neutral` | surfaceContainer, primary icon | `Info` |
| `Info` | secondaryContainer | `Info` |
| `Success` | extended successContainer | `CheckCircle` |
| `Warning` | extended warningContainer | `Warning` |
| `Error` | errorContainer | `Clear` |

Neutral follows Figma. The other tones reuse the same layout, and Figma doesn't design them yet.

Overload and parameters:

- `InlineNote(text: String, modifier: Modifier = Modifier, title: String? = null, tone: InlineNoteTone = InlineNoteTone.Neutral, actionLabel: String? = null, onAction: (() -> Unit)? = null, icon: DrawableResource? = null)`. `icon` replaces the tone's icon, for example `Android254Icons.Hub`.
- The icon centres on the first line of text and scales with the system font size, through `TextLineIcon`.
- The action shows only when both `actionLabel` and `onAction` are set, with a 48dp touch target. Its label takes the icon's colour, so it's primary on a Neutral note.

```kotlin
InlineNote(
    title = "Blind review",
    text = "Community leads review talks anonymously.",
    tone = InlineNoteTone.Warning,
    actionLabel = "Refresh",
    onAction = onRefresh,
)
```

### TextLineIcon

A decorative icon centred on the first line of a text block. Its box is as tall as the line height of `lineStyle`, so it lines up with a `Text` that uses the same style. The icon grows with the system font scale, from `baseSize`.

- **Use when** an icon sits beside text and should follow the first line, not the whole block. `InlineNote` uses it.
- **Don't use when** the icon has to be announced by TalkBack or act as a control. It sets `contentDescription = null`.

Overload and parameters:

- `TextLineIcon(imageVector: ImageVector, tint: Color, lineStyle: TextStyle, modifier: Modifier = Modifier, baseSize: Dp = Android254Theme.sizes.iconMd)`.
- `fontScaledSize(base: Dp, fontScale: Float): Dp` is the scaling helper it uses. It returns `base * fontScale`.

```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
    TextLineIcon(
        imageVector = Icons.Filled.Info,
        tint = MaterialTheme.colorScheme.primary,
        lineStyle = MaterialTheme.typography.bodyLarge,
    )
    Text("Centred on the first line of text", style = MaterialTheme.typography.bodyLarge)
}
```

### Toast

A floating pill with a badge, a message and an optional action, for short messages that appear over the content.

- **Use when** a short, transient result needs to be shown, such as "Draft saved" or an undo action. Show it through `showToast` and `Android254ToastHost`.
- **Don't use when** the message is long, needs the user to act before continuing, or must stay on screen. Use `InlineNote` or `StateMessage`.

Tones (`ToastTone`), from Figma's Toast component:

| Tone | Badge | Icon |
|---|---|---|
| `Success` | extended success role | `CheckCircle` |
| `Info` | primary | `Info` |
| `Warning` | extended warning role | `Warning` |
| `Error` | error | `Error` |
| `Celebrate` | `brand.kotlinGradient` with confetti, white icon (drawn by `CelebrateToastBadge`) | `StarFilled` |

Overloads and parameters:

- `Toast(message: String, modifier: Modifier = Modifier, tone: ToastTone = ToastTone.Success, actionLabel: String? = null, onAction: (() -> Unit)? = null, maxLines: Int = 2)`: the default. It applies the tone's badge and icon.
- `Toast(message: String, badgeColors: ToastBadgeColors, icon: DrawableResource?, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null, maxLines: Int = 2)`: the styled overload, for tones or icons Figma doesn't draw.
- `maxLines` caps the message and cuts it off with an ellipsis. The default is 2.
- The action shows only when both `actionLabel` and `onAction` are set, with a 48dp touch target.
- At a font scale of 1.5 or more, a toast with an action stacks the action under the message, end-aligned, beside the badge, so the message gets the full width. The toast grows in height, keeps the same `shapes.toast` (28dp corners, not a full pill) and the 48dp action target. Below 1.5, and for toasts without an action, the action stays beside the message. The decision is `stacksToastAction(hasAction, fontScale)`.
- The host's motion and placement are below.

### Showing toasts from a screen: `ToastProvider`, `Effects` and `CollectEffects`

One host serves the whole app, so a toast survives the navigation that follows it. A screen never touches `SnackbarHostState`.

- `ToastProvider { ... }` (package `ke.kotlinke.android254.core.ui.effects`) owns the `SnackbarHostState` and the `Android254ToastHost`, and provides `LocalToastController`. Put it once at the app root, above the navigation display. Outside a provider, such as in a preview, `LocalToastController` drops toasts.
- `rememberToastController()` is what a Route uses. Its `show(ToastMessage)` and `showAppScoped(ToastMessage)` never suspend. They queue the toast in a channel that the provider drains in its own scope, so the pop that follows doesn't cancel it. `LocalToastController` is the plumbing under it, and a Route doesn't read it. `ToastMessage` takes `message`, `tone`, `actionLabel`, `onAction` and `durationMillis`. It returns a `ToastHandle`, and `handle.dismiss()` skips the toast if it's still queued or takes it off screen if it's showing.
- `Effects<E>` is a ViewModel's one-off effect channel, with `send(effect)`. `E` is the screen's own effect type, such as `SaveEffect.Saved`. The ViewModel owns it and knows nothing about toasts or navigation. A Route gets only the read-only `EffectFlow<E>` (`val flow: Flow<E>`), which `Effects<E>` implements and `CollectEffects` takes. A ViewModel exposes an `EffectFlow` and sends only through its own `sendEffect`, so a Route can't send an effect. Effects come out in the order sent, and one sent before a Route collects waits for it. A ViewModel's input is an event (`onEvent`), and its output is an effect.
- `CollectEffects(effects) { effect -> ... }` goes in the `XRoute`. The Route decides what each effect means on screen, so it resolves strings, shows toasts and navigates. The handler always runs the latest lambda.
- Toast then navigate is two lines in the handler. A toast sent with `showAppScoped` lives in the root host, so the pop that follows doesn't dismiss it.

```kotlin
// ViewModel
private val mutableEffects = Effects<SaveEffect>()
val effects: EffectFlow<SaveEffect> = mutableEffects
fun onSaved() = mutableEffects.send(SaveEffect.Saved)

// Route
val toasts = rememberToastController()
CollectEffects(viewModel.effects) { effect ->
    when (effect) {
        SaveEffect.Saved -> {
            toasts.showAppScoped(ToastMessage(message = "Draft saved"))
            onBack()
        }
    }
}
```

An effect is delivered once. If the ViewModel is cleared before the Route collects it, it is lost.

#### Lifecycle

`CollectEffects` and the provider's toast queue run only while the app is started (`repeatOnLifecycle(STARTED)`, on `Dispatchers.Main.immediate`). An effect or toast that arrives in the background waits in its channel and is handled when the user comes back. A toast on screen when the app stops is dismissed.

#### Screen toasts and app-scoped toasts

Pick the lifetime when you send the toast. `rememberToastController()` gives the Route a controller with two methods, and the default is the safe one.

- **`show(toast)`: belongs to the screen.** The toast is dismissed, or skipped if still queued, when the screen leaves composition. Its action may use the screen, such as "Retry" calling `viewModel.load()`. Leaving composition includes another screen being pushed on top, when the one below stops being composed.
- **`showAppScoped(toast)`: outlives the screen.** Use it for a success toast sent just before navigating, and for a toast with an "Undo". Its `onAction` can run after the screen is gone, so capture only ids and app-scoped functions, as in `onAction = { undoDelete(id) }`. Never capture a ViewModel, a navigator or the screen's state. Search for `showAppScoped` to review these.
- **A failing action** is passed to `ToastProvider(onActionError = ...)` and doesn't stop later toasts. Wire it to crash reporting.

`ToastProviderInteractivePreview` (`effects/ToastController.kt`) is meant for interactive mode: "Save and go back" on a fake Detail screen sends an effect, its Route shows a toast and navigates to Home, and the toast stays up over Home.

### Screen ViewModels: `Android254ViewModel`

A screen with state or logic has a ViewModel that extends `Android254ViewModel<State, Event, Effect>` (package `ke.kotlinke.android254.core.ui.mvi`). The base class gives it `state: StateFlow<State>`, starting at the initial state, and `effects: EffectFlow<Effect>`, a read-only view. The Route can collect it but can't send to it. Only the ViewModel sends, through `sendEffect(effect)`, which is the only way an effect leaves the ViewModel. The screen sends in events through `onEvent`. Inside the ViewModel, `setState { copy(...) }` changes the state and `sendEffect(effect)` sends an effect out. The ViewModel never receives a navigator, a toast controller or a callback. Navigation and toasts are effects, handled in the Route.

- `XUiState` is an immutable data class, and `XEvent` and `XEffect` are sealed interfaces.
- The Route creates the ViewModel with `viewModel { }`, collects `state` with `collectAsStateWithLifecycle()`, and handles every effect in `CollectEffects`. It pushes or goes back through `LocalNavigator` and shows toasts through `rememberToastController()`.
- The Content takes the state fields it needs and `onEvent`. It is stateless, and it is what previews render.
- A screen with no state or logic skips the ViewModel. Its Route then calls the navigator directly.

```kotlin
// ViewModel
data class SaveUiState(val title: String = "", val saving: Boolean = false)

sealed interface SaveEvent {
    data object SaveClicked : SaveEvent
}

sealed interface SaveEffect {
    data object Saved : SaveEffect
}

class SaveViewModel : Android254ViewModel<SaveUiState, SaveEvent, SaveEffect>(SaveUiState()) {
    override fun onEvent(event: SaveEvent) {
        when (event) {
            SaveEvent.SaveClicked -> {
                setState { copy(saving = true) }
                sendEffect(SaveEffect.Saved)
            }
        }
    }
}

// Route
@Composable
fun SaveRoute(viewModel: SaveViewModel = viewModel { SaveViewModel() }) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SaveEffect.Saved -> {
                toasts.showAppScoped(ToastMessage(message = "Draft saved"))
                navigator.goBack()
            }
        }
    }
    SaveContent(title = state.title, saving = state.saving, onEvent = viewModel::onEvent)
}

// Content
@Composable
fun SaveContent(title: String, saving: Boolean, onEvent: (SaveEvent) -> Unit) {
    // Stateless layout. Preview this one.
}
```

### Toast host and motion

`Android254ToastHost(hostState, modifier, placement: ToastPlacement = ToastPlacement.Top)` shows the toasts sent by `SnackbarHostState.showToast(message, tone, actionLabel, durationMillis: Long? = null)`.

- **Placement:** `Top` (default) sits 8dp below the status bar, inside the 16dp side margins. `Bottom` sits at the bottom of the space the host is given.
- **Durations:** `ToastTone.defaultDuration(hasAction)` gives 4000ms for Success, Info and Celebrate, and 6000ms for Warning and Error. `showToast` uses it when no `durationMillis` is passed. The host times the toast itself, so the Snackbar's own timeout is off. The timer then goes through `LocalAccessibilityManager.calculateRecommendedTimeoutMillis`, which lengthens it when an accessibility service such as TalkBack is on, and more so when the toast has an action.
- **Rendering:** the host draws `hostState.currentSnackbarData` itself, not through `SnackbarHost`, because SnackbarHost adds its own fade and scale on top of the toast's motion. The queue and dismissal still come from `hostState`.
- **Drop-in:** each toast starts 24dp above its resting place and springs down with `Android254Theme.motion.toastSpring()`. Figma's spring/bounce-expressive (0.4) is used as a damping ratio of 0.6 (1 − bounce), with a stiffness of 438.6 for a 300ms period.
- **Badge pop:** the badge scales from 0.6 to 1 with the same spring, 40ms after the toast starts to drop in.
- **Exit:** the toast moves up 24dp and fades over `DURATION_SHORT_MILLIS` (150ms). This runs on timeout, on drag and on action.
- **Swipe:** drag the toast up or sideways. Release past 48dp to dismiss it, or it springs back. Dragging down holds at the resting place.
- **TalkBack:** the toast has a `Dismiss` custom action, so TalkBack users dismiss it without the drag. It's a polite live region, so the message is announced without taking focus.
- **Reduce motion:** no spring, no drop-in and no pop. The toast only fades in and out over `DURATION_SHORT_MILLIS`, and the drag still follows the finger.
- **Partly built:** Figma's rule to keep a toast with an action on screen while TalkBack is on. The accessibility timeout only lengthens it, so a toast with an action can still time out under TalkBack. Full "never auto-dismiss" needs a TalkBack-specific signal, which common code doesn't have.
- **Haptics:** `ToastTone.haptic()` gives Confirm for Success and Celebrate, Reject for Error, and none for Info and Warning. The host plays it through `LocalHapticFeedback` as the toast appears, including under reduce motion.
- **Celebrate:** the badge is Figma's BadgeWrap (`289:1183`). It's the Kotlin gradient with a white star, plus five confetti specks drawn outside the 40dp badge. Figma draws the specks only at rest, so their burst is ours. The specks start 300ms in, once the badge rests (Figma's storyboard, `289:25594`), 40ms apart, landing over `DURATION_MEDIUM_MILLIS`, on a 910ms timeline (`rememberCelebrateToastPlayback`). The pop scales the badge but not the specks. Under reduce motion the specks are drawn at rest, and the toast only fades.
- **Previews:** the static previews show each settled toast. `ToastHostInteractivePreview` in `Toast.kt` is meant for interactive mode: buttons send a toast per tone and one with an action through `Android254ToastHost`, and a reduce-motion switch sets `LocalReduceMotion` so the spring path and the fade-only path can be compared side by side.

```kotlin
Toast(
    message = "Draft saved",
    tone = ToastTone.Success,
    actionLabel = "Undo",
    onAction = onUndo,
)
```

#### Showing a toast: `showToast` and `Android254ToastHost`

Use `showToast` instead of `showSnackbar`, so the tone reaches the toast. `Android254ToastHost` renders each snackbar as a `Toast`. Place the host where the screen's snackbar goes, and pass the `SnackbarHostState` to it.

```kotlin
val snackbarHostState = remember { SnackbarHostState() }
val scope = rememberCoroutineScope()

Scaffold(
    snackbarHost = { Android254ToastHost(hostState = snackbarHostState) },
) { padding ->
    Button(
        onClick = {
            scope.launch {
                snackbarHostState.showToast(
                    message = "Draft saved",
                    tone = ToastTone.Success,
                    actionLabel = "Undo",
                )
            }
        },
        modifier = Modifier.padding(padding),
    ) { Text("Save") }
}
```

`showToast` takes `message`, `tone` (default `Success`), `actionLabel` and `durationMillis: Long? = null` (default `ToastTone.defaultDuration(hasAction)`, see Durations below). It suspends until the toast is dismissed or its action is pressed. Plain `SnackbarVisuals` have no tone, so they render as `Success`.

### CelebrationSection and CelebrationMedallion

Figma's Celebration (`151:652`) is the body of a bottom sheet for an achievement, such as an RSVP confirmed, a talk accepted, a first connection or onboarding complete. It lives in `components/Celebration.kt` and is still a ramble sketch (`ramble/celebration-animations`).

- `CelebrationSection(title, body, playback, modifier, icon = Android254Icons.Event)`: the medallion, then the title (a heading, `headlineSmall`) and the body (`bodyMedium`, onSurfaceVariant). The title and body fade up 12dp after the burst.
- `CelebrationMedallion(playback, modifier, icon)`: the 240x136dp burst, drawn in a single `drawWithCache`. It has a primaryContainer halo, a medallion filled with `brand.kotlinGradient`, a white icon that lands with a 25° twist, and 12 confetti pieces in primary, inversePrimary, success, warning and error. It's decorative, so it has no semantics.
- `rememberCelebrationPlayback(key)` plays the 2s timeline (`CELEBRATION_TIMELINE_MILLIS`) once. Play it once per achievement, never on revisit. Under reduce motion the resting frame fades in over 150ms.
- **Previews:** `@PreviewLightDark` for frames along the timeline, the reduce-motion fade and the playground. Each achievement at rest uses `@Android254ComponentPreviews`, so long titles are checked at 200%. The playground is interactive, with Replay, a slider to move through the timeline, and a reduce-motion switch.
- **Haptics:** `rememberCelebrationPlayback` plays a Confirm haptic at the burst's peak (390ms, when the medallion overshoots), including under reduce motion.
- **Tokens:** the burst, medallion and icon sizes, the text rise, and the confetti pieces (`Pieces` for the burst, `ToastPieces` for the Celebrate toast) live in `theme/Android254CelebrationTokens.kt` (internal). The confetti colours come from `confettiColors()`, which maps each token to the theme. The white icon is `brand.onGradient`.
- **Sheet:** `CelebrationSheet` puts it in a modal sheet (below).

### CelebrationSheet

A celebration in `Android254BottomSheet` (`components/CelebrationSheet.kt`). The sheet has no header title, because the celebration's title is the heading. The title is also the sheet's pane title, so TalkBack announces it when the sheet opens.

- `CelebrationSheet(title, body, onDismissRequest, closeContentDescription, modifier, icon = Android254Icons.Event, primaryAction = null, key = Unit)`: the modal. The celebration plays once per `key` while the sheet is composed; change `key` to replay it.
- **Caller's job:** decide when an achievement fires, and compose the sheet once per achievement, so the celebration doesn't replay on revisit.
- `CelebrationSheetContent(title, body, playback, onClose, closeContentDescription, modifier, icon, primaryAction)`: the stateless body with no modal, for previews. `CelebrationSheet` doesn't go through it, because `Android254BottomSheet` already draws the content's `BottomSheetContent`.
- **Previews:** `CelebrationSheetContentPreview` (settled frame, with and without "View ticket", at 100% and 200%, in light and dark) and `CelebrationSheetPlaygroundPreview` (interactive: Open sheet replays the burst).

```kotlin
if (achievement != null) {
    CelebrationSheet(
        title = "You’re in!",
        body = "See you at iHub on Sun, 24 Jan at 9:30 AM.",
        onDismissRequest = { achievement = null },
        closeContentDescription = "Close",
        primaryAction = BottomSheetAction("View ticket") { achievement = null },
        key = achievement,
    )
}
```

### AppLogo

The Android254 mark: the Kotlin K on a tile, from Figma `280:1130`. The tile is 36dp by default, with an 8/36 corner radius, and the K is a 20/36 glyph filled with `brand.kotlinMark`.

- **Use when** the mark is needed in the app, such as in a TopAppBar (36dp), on hero art (120dp), or next to the wordmark.
- **Don't use when** the mark is needed for launcher or store art. That art is fixed at `#2F3037` and isn't drawn with this composable.

`AppLogo(modifier: Modifier = Modifier, size: Dp = 36.dp, contentDescription: String? = null)`.

- The tile follows `MaterialTheme.colorScheme.inverseSurface`, so it is dark in light theme and light in dark theme.
- Sizes below 24dp draw at 24dp (`appLogoMetrics`, unit-tested in `AppLogoTest`).
- It's decorative by default (`contentDescription = null`), with no semantics node. Pass `"Android254"` when the logo stands alone.

```kotlin
AppLogo(size = 36.dp)
AppLogo(size = 36.dp, contentDescription = "Android254")
```

### Avatar

A round avatar for a person, in five sizes from Figma: `XS` 24dp, `SM` 32dp, `MD` 40dp, `LG` 48dp and `XL` 64dp.

- **Use when** a person is shown: a member, an attendee, a speaker. Use it beside the person's name.
- **Don't use when** the image is an event or sponsor logo (use a logo tile, not a round avatar).

It shows a photo loaded by Coil 3 from a model, or the initials of `name`, or the person placeholder icon when `name` is blank. The initials (or placeholder) show while the photo loads, when it fails, and when there is no model. Initials sit on primaryContainer with onPrimaryContainer text. The photo and placeholder sit on surfaceContainerHighest, and the placeholder glyph is onSurfaceVariant.

- `Avatar(name: String, modifier: Modifier = Modifier, size: AvatarSize = AvatarSize.MD, model: Any? = null)`: the base. `model` goes to Coil as is (a URL `String`, a `Uri`, a file, and so on). Null shows the fallback only.
- `Avatar(name: String, imageUrl: String, modifier: Modifier = Modifier, size: AvatarSize = AvatarSize.MD)`: the same, for a URL.
- `Avatar(name: String, image: Painter, modifier: Modifier = Modifier, size: AvatarSize = AvatarSize.MD)`: draws the caller's `Painter` directly, without Coil.
- The name is the accessible label (merged into one node), so TalkBack reads the name only. Don't label the avatar again in the caller. A blank name makes the avatar unlabelled.
- Coil needs a singleton `ImageLoader` with a network fetcher. The app roots set it (`setSingletonImageLoaderFactory` in `MainActivity` and `ViewController`), with `KtorNetworkFetcherFactory`. Previews never reach Coil: they cover the name-only and `model = null` calls, and a stand-in for Coil's loading/error slot. That slot propagates min constraints, so the fallback sits in a full-size centred Box there; a bare Text would draw at the top-left.
- Pure helpers, unit-tested in `AvatarTest`: `initialsOf(name)` (first and last word's initials, at most two, uppercased), `AvatarSize.diameter()` and `AvatarSize.placeholderIconSize()`.

```kotlin
Avatar(name = "Zawadi Ochieng", size = AvatarSize.LG)

Avatar(name = member.name, imageUrl = member.photoUrl, size = AvatarSize.SM)

Avatar(name = member.name, image = memberPainter, size = AvatarSize.SM)
```

### StatusBadge

A non-interactive status label as a pill, in five tones from Figma: `Primary`, `Success`, `Warning`, `Error` and `Neutral`. It's used for states such as an RSVP, a call for speakers that's open, or a read marker.

- **Use when** a short status needs a label and a colour, such as "Going" or "Open".
- **Don't use when** the status can be changed by the user (use a `Chip`), or when the text is a count (use `CountIndicator`).

`StatusBadge(label: String, modifier: Modifier = Modifier, tone: StatusBadgeTone = StatusBadgeTone.Neutral, showIcon: Boolean = false, maxLines: Int = 1)`.

- The label is single-line by default and truncates with an ellipsis at 200% font, so the pill keeps its height. `maxLines` raises that cap: pass `Int.MAX_VALUE` where the label must wrap in full, such as the RSVP and cancelled badges on event cards. The label has no weight, so the badge's width follows its content, and it works in a `LazyRow`, `horizontalScroll` and `IntrinsicSize` parents.
- `showIcon = true` draws the tone's fixed glyph before the label: Primary bolt, Success check_circle, Warning schedule, Error error, Neutral info. The glyph can't be changed, so a status is never shown by colour alone. It's decorative, because the label carries the meaning. The pill has 12dp on both sides of the label, or 8dp before the glyph.
- Tone colours come from `StatusBadgeTone.colors(colorScheme, extendedColors)`: Primary uses primaryContainer, Success and Warning use the extended container colours, Error uses errorContainer, and Neutral uses surfaceContainerHighest with onSurfaceVariant text.
- Pure helpers, unit-tested in `StatusBadgeTest`: `colors`, `icon()` and `countLabel(count)`.

```kotlin
StatusBadge(label = "Going", tone = StatusBadgeTone.Success, showIcon = true)
```

### DotIndicator and CountIndicator

Small error-coloured markers for something new, or for an unread count, usually placed on an icon or an avatar.

- `DotIndicator(modifier)` is a 6dp dot. It's decorative, so the screen must describe what's new in some other way.
- `CountIndicator(count: Int, modifier)` is a pill at least 16dp tall that grows with its label. Counts above 99 show "99+" through `countLabel`. The count is single-line.

```kotlin
BadgedBox(badge = { CountIndicator(count = unreadCount) }) {
    Icon(painter = painterResource(Android254Icons.Notifications), contentDescription = "Notifications")
}
```

### BottomSheet

The body of a bottom sheet (Figma BottomSheet, `70:279`), in `components/BottomSheet.kt`. It draws the surfaceContainerLow container with top-only 24dp corners, the 32x4dp drag handle (onSurfaceVariant at 40%), a header with an optional title and a close `IconButton`, the content slot, and an optional actions row.

- **Use when** a sheet needs a header, a body and up to two actions. `BottomSheetContent` is stateless, so previews render it without the modal.
- **Don't use when** the sheet's content is the whole screen. Use a screen. Don't put a Material drag handle on the modal, because the content draws its own.
- **Title:** pass a `title` for most sheets. A `null` title shows only the close button, for content that brings its own heading (such as a celebration). The title is a heading and wraps onto more lines at large text sizes, as in Figma (`2636:13045`).
- **Actions:** `primaryAction` is a `Button(style = Filled)` and `secondaryAction` an outlined `Button` to its left, both sharing the row equally. A secondary action shows only with a primary (`bottomSheetActionCount`: 0, 1 or 2).
- **Close:** `onClose` runs from the close `IconButton`, and `closeContentDescription` names it for TalkBack. A `null` `onClose` hides the button, as in Figma's Report sheet (`2730:12139`).
- The sheet hugs its content. Callers with long content should put a scrolling column in the content slot.

```kotlin
BottomSheetContent(
    title = "Update topics",
    onClose = onDismiss,
    closeContentDescription = "Close",
    primaryAction = BottomSheetAction("Save topics", onSave),
    secondaryAction = BottomSheetAction("Not now", onDismiss),
) {
    TopicsList(topics)
}
```

Theme values for the sheet's handle, handle opacity and scrim are in `theme/Android254BottomSheetTokens.kt`. The sheet's corners are `Android254Theme.shapes.sheet`, the one 24dp top-corner shape that both the modal and the content use. Previews: `BottomSheetContentPreview` covers a title with a primary action, a title with both, no title and no actions, and a long title, in light, dark, and at 200%.

#### Android254BottomSheet (the modal)

`Android254BottomSheet` shows `BottomSheetContent` in Material's `ModalBottomSheet`. Use it for a sheet that opens over a screen. It takes the same title, close, and action parameters, plus:

- **Scrim:** `colorScheme.scrim` at 32% (`SCRIM_ALPHA`). The sheet has no Material drag handle, because the content draws its own.
- **Elevation:** no Figma Level 3 shadow is drawn. Material's modal has no upward shadow, and a drop shadow on `modifier` lands at the sheet's un-offset bounds (the top of the screen) rather than on the sheet. A shadow inside the content would be clipped by the sheet shape. Drawing it needs a custom overlay that tracks the sheet offset, which isn't built yet.
- **Hiding:** the ✕ and the primary and secondary actions hide the sheet first, then call `onDismissRequest`. Dragging down or tapping the scrim calls it too. The caller removes the sheet from composition there.
- **`paneTitle`:** TalkBack announces it when the sheet opens. It defaults to `title`, and `null` skips it.
- **`lightStatusBarIcons`:** `false` by default. Pass `true` for a sheet that opens over a dark top bar, so the status bar icons stay light while it is open; the navigation bar icons still follow the sheet's own colour. Android only.
- **`sheetState`:** defaults to `rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))`, so the sheet opens fully and skips the partially expanded state.

```kotlin
if (showSheet) {
    Android254BottomSheet(
        onDismissRequest = { showSheet = false },
        title = "Update topics",
        closeContentDescription = "Close",
        primaryAction = BottomSheetAction("Save topics") { showSheet = false },
    ) {
        TopicsList(topics)
    }
}
```

The interactive preview is `Android254BottomSheetPlaygroundPreview`: Open sheet shows the sheet, and the ✕, the scrim, and dragging it down all close it.

### Navigation bar

`Android254NavigationBar` is the bottom tab bar for compact widths (Figma: NavigationBarItem and NavigationBar, node 67:160). Use it for the top-level tabs of the app, with one `NavigationItem` per tab.

- **Use when** the app has two to four top-level destinations and the window is narrow (below 600dp). Wider windows use `Android254NavigationRail` instead.
- **Don't use when** the choice is a filter or a view switch inside a screen (use `SegmentedButton` or `Chip`), or when there are more than four tabs.
- **Signature:** `Android254NavigationBar(items: List<NavigationItem>, selectedIndex: Int, onItemClick: (Int) -> Unit, modifier: Modifier = Modifier)`. `NavigationItem(label: String, icon: DrawableResource, selectedIcon: DrawableResource = icon)` takes its icons from `Android254Icons`. Pass the filled glyph as `selectedIcon` when the design has one, such as `HomeFilled`. Each tab item passes an outlined `icon` and a filled `selectedIcon` (Home `Home`/`HomeFilled`, Events `CalendarMonth`/`CalendarMonthFilled`, Community `Groups`/`GroupsFilled`, Profile `Person`/`PersonFilled`), so the selected tab shows its filled glyph.
- The bar is stateless: the caller holds `selectedIndex` and decides whether a tap changes it.
- **Icon motion:** when a tab's selection changes, its icon crossfades between the outlined `icon` and the filled `selectedIcon` on the effects spring, and reduce motion snaps it.
- Each tab is 90dp wide in Figma and its touch target is at least 48dp. The selected tab has a 64x32dp primaryContainer pill behind its icon, with an onSurface label. Unselected tabs use onSurfaceVariant.
- **Accessibility:** the tabs are a `selectableGroup` of `Role.Tab` with selected semantics. The icon has no content description, because the label names the tab. Labels are single-line and truncate with an ellipsis at 200% font, so screen readers still get the full text.
- **Focus and motion:** the pill draws the shared focus ring when focused and the shared pressed state layer. Selection fades the label colour on the effects spring, and reduce motion snaps it.
- **Selection indicator:** the 64x32dp primaryContainer pill is drawn once behind the tabs and slides to the selected tab on the bouncy spatial spring (`Android254MotionTokens.spatialBouncy`, damping 0.6, stiffness 400). The first placement doesn't animate, and reduce motion snaps it.
- **Insets:** the bar pads for the navigation-bar window insets.
- **Figma:** node 67:160 (Components / 04 — Navigation / NavigationBar). Its NavigationBarItem is node 67:42. Figma draws the focus ring inside the pill, but this component uses the shared focus ring, which sits outside the pill as the rest of core/ui does.

### Navigation rail

`Android254NavigationRail` is the side navigation for medium and expanded widths (Figma: NavigationRail, node 312:1451). It holds the same `NavigationItem`s as `Android254NavigationBar`, stacked from the top, and it shares the bar's item composable, so the two stay in step.

- **Use when** the window is 600dp or wider and the app has top-level destinations. Below 600dp use `Android254NavigationBar`.
- **Don't use when** the destinations are a filter or a view switch inside a screen (use `SegmentedButton` or `Chip`).
- **Signature:** `Android254NavigationRail(items: List<NavigationItem>, selectedIndex: Int, onItemClick: (Int) -> Unit, modifier: Modifier = Modifier, header: @Composable (ColumnScope.() -> Unit)? = null, footer: List<NavigationRailSecondaryItem>? = null, onFooterItemClick: (Int) -> Unit = {})`. `header` sits above the items, for example a logo or a create button.
- **Footer:** `footer` is a group of secondary actions, such as Submit, Conduct, About, Sponsors and Settings (Figma: NavigationRailSecondaryItem, node 384:1541). It sits at the bottom of the rail, below a 1dp `outlineVariant` divider 48dp wide, with 8dp above and below it. Each entry is a `NavigationRailSecondaryItem(label, icon)`, and tapping one calls `onFooterItemClick` with its index. When `footer` is null or empty, the rail renders no divider and no spacer, so it looks the same as a rail without a footer.
- **Footer items are actions:** they have the button role, not the tab role, and no selected state. Each is at least 56dp tall, with a 48x28dp icon pill (20dp icon, no fill) and a single-line `labelSmall` label in onSurfaceVariant, which truncates with an ellipsis at 200% font. The whole item is one touch target, with the shared focus ring and pressed state layer on the pill.
- Each `NavigationItem` passes an outlined `icon` and a filled `selectedIcon`, as in the bar, so the selected rail item shows its filled glyph. The icon crossfades between the two on selection change, as in the bar, because both share `NavigationItemContent`.
- **Selection indicator:** the rail uses the same shared pill as the bar, so it slides between items on the bouncy spatial spring and snaps under reduce motion.
- The rail is stateless, like the bar: the caller holds `selectedIndex`. It fills the height it is given, so the caller sets the height, usually by filling the window.
- Figma sizes: the rail is 80dp wide (`Sizes.navigationRailWidth`). Each item is 80x80dp with the same 64x32dp pill, 24dp icon and Label/Medium as the bar, and the items sit 16dp from the top. The surface is `surfaceContainer` with the Elevation level 3 shadow (`Android254Theme.elevation.level3`, offset 4dp upward).
- **Accessibility:** the same as the bar. The items are a `selectableGroup` of `Role.Tab` with selected semantics, the icon has no content description, and labels are single-line with an ellipsis at 200% font.
- **Focus and motion:** the same as the bar. Each pill draws the shared focus ring and pressed state layer, and selection fades on the effects spring.
- **Insets:** the rail pads for the system bars and display cutout on its start side, and for the system bars at the top and bottom. Its background covers that padding.
- **Figma:** node 312:1451 (Components / 04 — Navigation / NavigationRail). The Figma focus ring is inside the pill, as for the bar, and this component uses the shared focus ring.

### Android254Scaffold

The root of every screen, in `components/Scaffold.kt`. It wraps Material's `Scaffold` with the app background and the edge-to-edge insets. It is `Android254Scaffold(modifier, topBar = {}, bottomBar = {}, content: @Composable (PaddingValues) -> Unit)`.

- **Use when** you build any screen or screen-level Content. Its root is always `Android254Scaffold`, never a `Column`. Put the `TopBar` in `topBar`, the `BottomActionBar` in `bottomBar`, and the scrolling content in `content`, which takes the padding it receives.
- **Background:** `containerColor` is `colorScheme.background`, so the screen doesn't paint its own. `shared`'s `App()` paints the same background at the root.
- **Insets:** edge-to-edge is on. The `topBar` slot is padded for the status bar, so the bar's height includes it. Pass a `bottomBar` that pads for the navigation bar itself, as `BottomActionBar` does. Content gets the side insets, and the top and bottom insets only where a bar is absent.
- **Previews:** `Android254ScaffoldPreview` (screen annotation) renders a `TopBar` and `BottomActionBar` through `ScreenPreviewWrapper`.

### TopBar

The top app bar for a screen that isn't a tab (Figma: TopAppBar, 112:690), in `components/TopBar.kt`. It is `TopBar(title: String, onBack: (() -> Unit)?, modifier, navigationIcon, navigationDescription, actions)`.

- **Use when** a screen or step needs a back arrow and a title. Use the navigation bar for the top-level tabs, not this.
- **Layout:** a surface-coloured row, `sizes.topBarHeight` (64dp) tall, with `spacing.space4` side padding. The back arrow is an `IconButton` (`ArrowBack`) in a 48dp target, `spacing.inlineGap` from the title. The title is `titleLarge` in onSurface and a TalkBack heading.
- **Back:** the arrow shows only when `onBack` is set. Without it, a 48dp gap keeps the title where it is on a screen with an arrow. The arrow's description is "Back" (`Android254Strings.TopBarBack`).
- **Close instead of back:** a screen that ends a flow passes `navigationIcon = Android254Icons.Close` and `navigationDescription = stringResource(Android254Strings.TopBarClose)`. The icon still runs `onBack`. The defaults are the arrow and "Back".
- **Actions:** `actions` is a `RowScope` slot after the title for trailing buttons, such as a Share `IconButton`. Empty by default.
- **200% font:** the row grows to fit a wrapped title, instead of clipping it.
- **Previews:** `TopBarPreview` (`TopBarPreviewProvider`) covers a title with and without the arrow, with the close icon, with a trailing action, and a long title.

### LogoTopBar

The top bar of a tab's root: the app logo and a title, with no navigation icon, in `components/LogoTopBar.kt`. It is `LogoTopBar(title: String, modifier, actions: @Composable RowScope.() -> Unit = {})`. `actions` sits at the end of the row, for an `IconButton` such as the Notifications bell.

- **Use when** a tab's root screen needs its bar, such as Home ("Android254") or Community ("Community").
- **Don't use when** the screen can go back. Use `TopBar` for that.
- **Layout:** a row at least `sizes.topBarHeight` (64dp) tall, with `spacing.screenMargin` side padding. It holds a 36dp `AppLogo`, then, `spacing.inlineGap` away, the title in `titleLarge` and onSurface. The title is a TalkBack heading, and the logo is decorative.
- **Staging badge:** when `LocalStagingBuild` (`components/StagingBuild.kt`) is true, a Warning `StatusBadge` reading "Staging" follows the title. Title and badge sit in a `FlowRow`, so at large font sizes the badge moves under the title instead of squeezing it. `androidApp`'s `MainActivity` provides the flag from the `staging_build` resource, which only the staging flavour sets to true. It defaults to false, so iOS and the prod build never show it.
- **Previews:** `LogoTopBarPreview`, `LogoTopBarActionPreview` with a trailing action, and `LogoTopBarStagingPreview` with the staging badge.

### StepProgressHeader

The header of a multi-step flow: a mono overline and a determinate progress bar (Figma: StepIndicator, 112:717), in `components/StepProgressHeader.kt`. It is `StepProgressHeader(step: Int, total: Int, label: String, modifier)`.

- **Use when** a flow has a fixed number of steps. `step` is 1-based and must be within `1..total`, or the component throws.
- **Overline:** `"Step 2 of 4 · Content"`, shown uppercase as `STEP 2 OF 4 · CONTENT` in `monoTypography.overline` and primary. The string is `Android254Strings.StepProgressLabel`.
- **Bar:** a `sizes.stepProgressHeight` (4dp) pill track in surfaceVariant, with a primary fill at `step / total`. The track and fill use `shapes.pill`. The fill animates to a new `step / total` on the spatial spring (`motion.spatial`), and snaps under reduce motion.
- **Layout:** the header takes `spacing.screenMargin` on both sides and `spacing.inlineGap` between the overline and the bar. It doesn't add a top margin, so the screen decides its spacing.
- **Accessibility:** the header merges into one item, which reads "Step 2 of 4, Content" (`Android254Strings.StepProgressDescription`) and carries a progress range of `step / total`. The uppercase text isn't read on its own.
- **Previews:** `StepProgressPreview` (`StepProgressPreviewProvider`) covers the first, a middle, the last step, and a long label.

### BottomActionBar

The action bar at the foot of a multi-step flow: an outlined secondary and a filled primary with a trailing arrow (Figma: BottomActionBar, 112:706), in `components/BottomActionBar.kt`. It is `BottomActionBar(secondaryLabel, onSecondary, primaryLabel, onPrimary, modifier, primaryEnabled = true)`. For a single action there is an overload without the secondary: `BottomActionBar(primaryLabel, onPrimary, modifier, primaryEnabled = true, primaryStyle = ButtonStyle.Filled, trailingIcon = ArrowForward)`.

- **Use when** a flow step has one main action and one alternative, such as "Save draft" and "Continue". Keep the primary to one per bar.
- **Layout:** surfaceContainer background, a 1dp outlineVariant rule (`sizes.outlineBorder`) along the top edge, and `spacing.screenMargin` padding on the sides and top and bottom. The buttons are separated by `spacing.stackGap`. The secondary is a `Button(style = Outlined)` that wraps its label, and the primary is a `Button(style = Filled, trailingIcon = ArrowForward)` that takes the rest of the width.
- **Insets:** it pads for the navigation bar (`WindowInsets.navigationBars`), and its background covers that padding, as `Android254NavigationBar` does.
- **Icons:** the two-action overload also takes `secondaryIcon: DrawableResource? = null` (a leading icon on the secondary) and `primaryTrailingIcon: DrawableResource? = ArrowForward` (`null` for none). Job detail uses a bookmark and an open-in-new icon.
- **Secondary style:** `secondaryStyle = ButtonStyle.Outlined` by default. The rating form passes `ButtonStyle.Text` for its quiet "Skip".
- **Disabled:** `primaryEnabled = false` disables the primary only. `secondaryEnabled = false` disables the secondary, for a bar that waits for an answer.
- **200% font:** both buttons keep their height and truncate their labels with an ellipsis (see [Single-line control labels](#single-line-control-labels)).
- **Previews:** `BottomActionBarPreview` (`BottomActionBarPreviewProvider`) covers the default, a disabled primary, and long labels.
- **Single action:** use the overload without `secondaryLabel` and `onSecondary` when a bar has one action. The primary fills the bar on the same band and inset. It defaults to the filled primary with the trailing arrow. Pass `primaryStyle` and `trailingIcon` for another treatment: the panel's Leave button is `primaryStyle = ButtonStyle.Outlined, trailingIcon = null`. Two overloads, not nullable secondary parameters, so the two-action call sites stay as they are.
- **Single-action previews:** `BottomActionBarSinglePreview` (`BottomActionBarSinglePreviewProvider`) covers the filled primary, a disabled primary, the outlined Leave style, and a long label.


### RatingFaces

Five faces for rating something from 1 to 5, from angry to laughing (Figma: "How was it?"), in `components/RatingFaces.kt`. It is `RatingFaces(stars: Int?, onRate: (Int?) -> Unit, modifier, enabled = true)`.

- **Use when** a member rates a talk or a meetup. **Don't use when** showing a result (use `StatTile`).
- **Layout:** five `shapes.tile` tiles of equal width, `sizes.ratingFaceTile` (64dp) tall, `spacing.space8` apart, with a `sizes.ratingFace` (28dp) icon, or `sizes.ratingFaceSelected` (36dp) on the chosen one. The label sits under them: "Tap a face to rate" in onSurfaceVariant, or the chosen face's name in primary.
- **Selected:** a primaryContainer fill, a `sizes.selectedCardBorder` primary outline and a larger icon. The other faces fade to 60% once one is chosen.
- **Clearing:** tapping the chosen face again calls `onRate(null)`.
- **Animation:** the icon grows on the bouncy spatial spring and the colours fade on the effects spring. With reduce motion on, both snap. A tap plays a Confirm haptic.
- **Accessibility:** the tiles are radio buttons in a `selectableGroup`, each read by its name, such as "Loved it!".
- `ratingLabel(stars)` gives the face's name, for a screen that shows the results in words.
- **Previews:** `RatingFacesPreview` covers no answer, each end, and disabled. `RatingFacesInteractivePreview` holds its own answer.

### UpdateCard

One update an organiser sent about a meetup, in `components/UpdateCard.kt`. It is `UpdateCard(text, sentAt, modifier, actionLabel?, onAction?)`, a flat `Android254Card` with "Update · 23 Jan, 9:14 AM" above the text. It isn't in Figma yet.

- **Use when** showing a meetup's updates: all of them on its page and in Manage meetup, or the newest on Home with an action that opens the rest.
- **`sentAt`** is ready to show, from `formatEatShortDateTime()` in `core/domain`.
- **Previews:** `UpdateCardPreview` shows it with and without an action.

### RatePromptCard

The "How was the January meetup?" card that opens the rating form (Figma: Home and Events after a meetup), in `components/RatePromptCard.kt`. It is `RatePromptCard(month: Month, closesOn: DayOfWeek, onRate, modifier)`, a `PromoCard` with a star, "30 SECONDS" and an "Until Fri" badge.

- **Use when** the signed-in member can still rate a meetup. It sits under the greeting on Home, and between the filters and the calendar on Events.
- `Month.title()` and `DayOfWeek.title()` give the full English name, for text about the same meetup.

### SelectableCard

An option card for a choice, such as a talk format, a speaking experience or a topic (Figma: OptionCard, 112:689 and 257:2048), in `components/SelectableCard.kt`. It is `SelectableCard(selected, title, description: String?, onClick, modifier, trailingBadge: String? = null, control: SelectableCardControl = Radio)`.

- **Use when** a question has a few options, each with a short description. Use a `Chip` for filters and a `SegmentedButton` for a view switch.
- **Radio (`SelectableCardControl.Radio`, the default):** for one choice out of several. The whole card is one `selectable` with `Role.RadioButton` and the selected state, so TalkBack reads it as a radio button. The 20dp radio sits in a 48dp touch slot at the leading edge.
- **Checkbox (`SelectableCardControl.Checkbox`):** for picking any number of options, such as onboarding topics. The whole card is one `toggleable` with `Role.Checkbox`, and `onClick` runs on each toggle. The `sizes.selectableCheckbox` (18dp) box has `shapes.checkbox` (2dp) corners and sits in the same 48dp slot. Checked is a primary fill with a `sizes.selectableCheck` (14dp) `Check` icon in onPrimary. Unchecked is a 2dp onSurfaceVariant outline.
- **Layout:** a `shapes.tile` (16dp) card. The title is `titleSmall` in onSurface, the optional description is `bodySmall` in onSurfaceVariant, with `spacing.space2` between them. With no description, the title sits alone. The text has `spacing.space16` above and below, and the radio and text are centred vertically, so the card is as tall as its text plus 32dp. The optional `trailingBadge` is a neutral `StatusBadge` at the top edge.
- **Selected:** a primaryContainer fill, a `sizes.selectedCardBorder` (2dp) primary outline, and a 10dp primary dot in the radio or a checked box. **Unselected:** a surfaceContainerLowest fill, a `sizes.outlineBorder` (1dp) outline, and an empty radio or box.
- **Width:** the card hugs its content, capped at `sizes.cardMaxWidth`. Pass `Modifier.fillMaxWidth()` for a full-width option.
- **Pressed and focus:** a 10% state layer while pressed, and the shared focus ring (see [Focus ring](#focus-ring)).
- **200% font:** the card grows to fit wrapped text. The badge keeps its single-line label.
- **Previews:** `SelectableCardPreview` (`SelectableCardPreviewProvider`) covers unselected and selected, with and without a badge, a long title, and a checked and an unchecked checkbox, one without a description.

### ConfirmDialog

A modal that asks the user to confirm an action (Figma: AlertDialog, 440:46388), in `components/ConfirmDialog.kt`. It is `ConfirmDialog(title, body, confirmLabel, dismissLabel, onConfirm, onDismiss, destructive = false, modifier, icon = null)`.

- **Use when** an action needs a yes or no before it runs, such as leaving a panel. Keep the copy short. Name both actions with what they do ("Leave panel", "Stay on panel"), not "Yes" and "No".
- **Destructive:** `destructive = true` draws the confirm label in the error colour, for an action that can't be undone. The dismiss label is always primary.
- **Icon:** `icon` is for asking the user to do something first, such as signing in to RSVP (Figma: Event detail / Notification ask, `2621:23859`). It sits in a `primaryContainer` circle (`sizes.dialogIconTile`) above a centred title and body, and the confirm becomes a filled `Button`. With `destructive` the confirm stays a text button.
- **Layout:** a Dialog window with the scrim, and a surfaceContainerHigh card with the card shape (24dp) and `spacing.space24` padding. The title is `headlineSmall` in onSurface, the body is `bodyMedium` in onSurfaceVariant, and the parts are separated by `spacing.space16`. The two text buttons (`ButtonStyle.Text`) sit at the end, `spacing.inlineGap` apart, with the dismiss first. When they don't fit on one line, such as at 200% font, the confirm moves below the dismiss.
- **Dismiss:** `onDismiss` runs for the dismiss button, the back gesture and a tap outside the card.
- **Accessibility:** the title is a heading and the dialog's pane title, so TalkBack announces it when the dialog opens.
- **Content:** `ConfirmDialogContent` is the stateless card without the window. Previews render it, since a Dialog window doesn't show in a preview.
- **Previews:** `ConfirmDialogPreview` (`ConfirmDialogPreviewProvider`) covers a destructive confirm, a non-destructive one and one with an icon.

### Menu

A dropdown of actions anchored to a button, from Figma (the card menu, node `2636:12969`), in `components/Menu.kt`. It is `Menu(expanded, onDismiss, items: List<MenuItem>, modifier)` with `MenuItem(label, onClick, destructive = false)`, and `OverflowMenuButton(items, modifier)` is the usual entry point.

- **Use when** a card or row has several secondary actions that don't need a screen of their own, such as Report and Block on a member's card. `OverflowMenuButton` is an `IconButton` with the more-vert icon and the "More options" content description. It owns the open state, so the caller passes only the items.
- **Don't use when** there's one action (use a `Button` or `IconButton`), or the choice is a set of options with a current value (use a `RadioListItem` in a sheet).
- **Layout:** a `DropdownMenu` on `surfaceContainer` with the medium (12dp) shape. Each item is a row at least `touchMin` (48dp) tall, `bodyLarge` in onSurface, with `spacing.space16` side padding. The menu is `menuMinWidth` to `menuMaxWidth` wide (112dp to 280dp). `destructive = true` draws the label in the error colour, for Block and similar actions.
- **Behaviour:** tapping an item closes the menu, then runs its `onClick`. Dismissing (outside tap or back) closes the menu without running anything.
- **Accessibility:** the trigger's content description is "More options". Each item is a button role.
- **Content:** `MenuContent(items, onItemClick, modifier)` is the stateless list, and previews render it on a `surfaceContainer` surface, since a popup doesn't draw in a preview. `OverflowMenuButtonPreview` shows the trigger.
- **Previews:** `MenuContentPreview` (`MenuPreviewProvider`) covers a two-item menu with a destructive item and a longer three-item menu, in light, dark and 200% font.

```kotlin
OverflowMenuButton(
    items = listOf(
        MenuItem(label = "Report", onClick = onReport),
        MenuItem(label = "Block ${member.firstName}", onClick = onBlock, destructive = true),
    ),
)
```

## Layout

Helpers for screens that adapt to window width, in `layout/WideLayout.kt`.

### WideLayout

`WideLayout` is the width class a screen lays out for: `Compact` below 600dp, `Medium` from 600dp, `Expanded` from 840dp. The Foldable book-portrait width (673dp) is `Medium`.

- **`rememberWideLayout()`** returns the class for the window's current width. It reads the window container, the same source the app shell's navigation uses.
- **`WideLayout.sideMargin()`** is the default side margin: `spacing.screenMargin` when compact, `spacing.space40` at Medium and `spacing.space32` at Expanded. A feature overrides it for a step or a frame when its Figma frames differ, as Talks does in `SubmitLayout.kt`.
- **Use when** a screen's side margin or column count changes with width. Keep feature rules, such as which step gets a narrower column, in the feature.
- **Previews:** use `@Android254WidePreviews` with a `ScreenPreviewWrapper`.

## Reuse first

- Look here before building UI. Check the components above and the tokens in `theme/`.
- Extend a component instead of forking it. Add a new tone or type to an existing enum, or use a styled overload, rather than copying the composable into a feature.
- Add a new component to `core/ui` only when none fits.
- Update this README in the same commit as any component or token change.
