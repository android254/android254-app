# Requirements

What the app does today. This file describes current behaviour and is updated as each phase is archived.

## Code quality
- `scripts/lint.sh` runs ktlint, then detekt, over every `*.kt` and `*.kts` file except `build/` output and nested `.claude/worktrees/`. It runs both tools and exits non-zero if either reports a violation.
- `scripts/lint.sh --format` runs only ktlint's auto-format. Any other argument exits 2. It needs `bash`, `curl` and Java 17+, on macOS or Linux.
- Tool versions are pinned in the script and verified by SHA-256 before use. Downloads are cached in `${XDG_CACHE_HOME:-~/.cache}/android254-lint`.
- ktlint settings live in `.editorconfig`, and detekt settings in `config/detekt/detekt.yml`, layered on detekt's defaults. Composable functions are exempt from naming and parameter-count rules, and Previews from magic-number and unused-member rules.
- No lint baseline files exist.

## Build
- The project builds with Gradle through the wrapper (`./gradlew`). A fresh checkout needs `local.properties` with `sdk.dir`, or `ANDROID_HOME`.
- Every module applies `android254.*` convention plugins from `build-logic/`. Versions, plugins and dependency bundles live only in `gradle/libs.versions.toml`, and no module build file names a version.
- Modules use the standard Kotlin Multiplatform source layout (`src/commonMain`, `src/androidMain`, `src/iosMain`, `src/commonTest`, `src/androidHostTest`, `src/iosTest`). Library modules target `android`, `iosArm64` and `iosSimulatorArm64`.
- `./gradlew testAndroidHostTest` runs every module's common and Android host tests. Robolectric tests pin `@Config(sdk = [36])`, because Robolectric 4.16.1 can't run targetSdk 37.
- `./gradlew :androidApp:assembleDebug` builds the app as `ke.kotlinke.android254`, minSdk 26, targetSdk 37. `:androidApp:bundleRelease` builds the release bundle with R8. The app bundles the gitignored key files in `androidApp/src/main/assets/` when they exist.
- `iosApp/iosApp.xcodeproj` builds the static `Shared` framework through `./gradlew :shared:embedAndSignAppleFrameworkForXcode`, links Sentry Cocoa as a Swift package, and copies `iosApp/iosApp/supabase.properties` only when it exists.
- Gradle's configuration cache and build cache are on.

## CI
- `.github/workflows/ci.yml` runs on pull requests, merge groups, and pushes to `main`, with a read-only token. A newer run on the same ref cancels the older one.
- Jobs `Tests (Android)`, `Build (Android)` and `Lint` run on every PR. `Lint` uploads its reports when it fails.
- `.github/workflows/release.yml` runs only on manual dispatch, with a read-only token. It builds the release AAB, runs `prepare`, rebuilds, runs `upload` with `SENTRY_AUTH_TOKEN` from a repository secret set on that step only, then uploads the AAB as an artifact and fails if none is found.
- `.github/workflows/coverage.yml` runs on pushes to `main` and publishes a coverage badge to a separate `badges` branch, with no outside service or added secret. A failed test run leaves the old badge.
- `scripts/coverage.sh` runs the Android host tests with Kover (`./gradlew koverXmlReport`) and prints line coverage as a whole percentage. Generated code, `core/ui`, `androidApp`, `iosApp` and the feature `-api` modules are left out. `core/testing` counts until the app uses real data.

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
- The Kotlin gradient (`#7F52FF` → `#C757BC` → `#FF7597`, `brand.kotlinGradient`) is a `Brush`, for accents only. Content on it uses `brand.onGradient` (white, Figma neutral-100, the same in both themes).
- `brand.kotlinMark` is the K's radial gradient (`#E44857` at 0, `#C711E1` at 0.504, `#7F52FF` at 1). It's centred on the top-right corner, with a radius equal to the filled width. It's the same in both themes and is used only for the K mark.

### Typography
- Space Grotesk (display, headline and title L), Inter (all other Material styles) and JetBrains Mono (the mono styles) are bundled.
- All 15 Material styles and the mono styles (Meta, Overline, Code) use Figma's size, line height, weight and letter spacing. No style is smaller than 11sp; the smallest is 12sp.

### Shape, spacing, size and elevation
- Radius: xs 4, sm 8, md 12, lg 16, xl 24, and full. Semantic shapes: card = xl, sheet = xl on the top corners only, button = pill, toast = 28.
- Spacing: the scale 2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 64, and the aliases screenMargin 16, cardPadding 16, stackGap 12, inlineGap 8, sectionGap 32. The values 6, 10 and 14 don't exist.
- Sizes: the minimum touch target is 48, the icon container is 40, and icons are 16/20/24. There are also component sizes (skeleton row and lines, state icon tile, toast minimum height).
- Elevation levels 1–3 and Primary Glow are Figma's exact drop shadows in light theme. Dark theme has no shadows.

### Icons
- `Android254Icons` (package `ke.kotlinke.android254.core.ui.resources`) exposes the Figma icon set (77 icons, including the filled variants and the GitHub, Google Play and Kotlin brand glyphs) as `DrawableResource`s from common code. Glyphs are single-colour and tinted where they're used. `core/ui` doesn't use `material-icons`.
- `IconCatalog` previews every icon with its name.

### Strings and images
- Every string the app shows lives in `core/ui/composeResources/values/strings.xml`, except `app_name` in `androidApp/res/values/strings.xml`, which the manifest needs.
- `core/ui/src/resources/` holds `Android254Strings` (one `StringResource` accessor per string), `Android254Images` (non-icon drawables, empty for now) and `Android254Icons`. Code outside that package never reads `Res.string` or `Res.drawable`.
- `shared` has no compose resources of its own. Preview sample text stays literal.

### Motion
- `rememberReduceMotion()` reports the platform setting: Android's animator duration scale is 0, or iOS's `UIAccessibilityIsReduceMotionEnabled()`. `Android254Theme` provides it as `LocalReduceMotion` (also `Android254Theme.reduceMotion`), and previews can override it.
- `Android254MotionTokens` defines spatial springs (fast, default and slow; with bounce, for size, offset and scale) and effects springs (fast, default and slow; no bounce, for colour and alpha), seeded from M3 Expressive's values, plus `spatialBouncy` (damping 0.6, stiffness 400) for the sliding navigation indicator. `spatialSpec` and `effectsSpec` return `snap()` when reduce motion is on.
- Selection controls animate state changes: colours use effects springs, and check marks, the Switch thumb and icon swaps use spatial springs. Pressed overlays, focus rings and enabled/disabled colours fade through the shared state layer and `Modifier.focusRing`. All of these snap with reduce motion on.
- Timeline helpers: `TimelineWindow.fractionAt(t)` is 0 before its window, 1 after it, and eased in between. `springEasing(spring, durationMillis)` starts at 0, ends exactly at 1, and overshoots like the spring. `rememberTimelinePlayback(durationMillis, key)` plays once per key; with reduce motion on it jumps to the end and fades in over `DURATION_SHORT_MILLIS`. `Modifier.timelineFadeIn` fades and raises an element during its window.
- Haptics: a celebration plays one Confirm haptic at the burst's peak (390ms). Toasts play Confirm for Success and Celebrate, Reject for Error, and nothing for Info and Warning when they appear. Haptics also play with reduce motion on.
- `MotionCatalog` moves a circle on each token, and `StateMotionCatalog` shows press, focus and enabled fading. Every animated component has an interactive preview.

### Navigation bar and rail
- `Android254NavigationBar` and `Android254NavigationRail` follow Figma's NavigationBar (`67:160`) and NavigationRail (`312:1451`) with theme tokens only. Each item shows an icon and a single-line label that ends in an ellipsis. Items are a `selectableGroup` with `Role.Tab`, report their selected state, and have at least a 48dp touch target and the shared focus ring.
- Every item passes an outlined `icon` and a filled `selectedIcon`: Home, Events (`CalendarMonth` / `CalendarMonthFilled`), Community (`Groups` / `GroupsFilled`) and Profile. The icon crossfades between them on the effects spring when the selection changes.
- One selection pill (64x32dp, primaryContainer) is drawn per bar or rail. It slides from the previously selected item to the new one on `spatialBouncy`, at the same spot in LTR and RTL. It snaps on first show, on a resize with the same selection, and with reduce motion on.

### Controls
- `Button`: Filled, Tonal, Outlined, Text and Inverse, as a pill at least 48dp tall with an optional leading icon. Primary Glow is opt-in and, on the typed overload, Filled only.
- `IconButton`: Standard, Tonal, Filled and Outlined, with `selected: Boolean?` (null means it isn't a toggle), and a 48dp target.
- `Chip`: Assist, Filter and Topic. Topic has an optional count, Assist ignores `selected`, and a selected Filter or Topic shows a check.
- `SegmentedButton`: two or more segments with exactly one selected, each a 48dp target with a 40dp pill drawn inside.
- `TabRow`: two or more equal-width tabs, each at least 48dp tall with a label that wraps, an indicator under the selected label that moves on the spatial spring (snapping with reduce motion), and a divider under the row. TalkBack reads each as a tab with its selected state. Use it for a screen's top-level sections, and `SegmentedButton` for views inside a screen.
- `TextField` (single-line or multiline, with a label, supporting or error text, an optional placeholder, an optional `maxLength` counter and optional `keyboardOptions`) and `SearchField` (a search icon labelled "Search", a clear action, and an optional Filters toggle showing how many filters are applied). Both are built on `BasicTextField`.
- `Menu` (a dropdown of `MenuItem` rows, each at least 48dp, with an optional destructive item in the error colour) and `OverflowMenuButton` (a ⋮ `IconButton` that opens it).
- `Switch`: checked and unchecked, Enabled and Disabled, with the focus ring. It has no semantics of its own when `onCheckedChange` is null, so a row can own the toggle.
- Every focusable control draws the shared outset focus ring: a 2dp surface gap, then a 3dp onSurface ring, outside the shape.
- Labels on controls and badges stay on one line and end in an ellipsis, including at 200%: Button, Chip, SegmentedButton, StatusBadge, ShortcutTile and the SettingsRow value. Body and card text wraps.

### Identity
- `AppLogo`: the Kotlin K filled with `kotlinMark` on an `inverseSurface` tile. The corner is 8/36 and the mark 20/36 of the size. The size is 36dp by default and never below 24dp. It's decorative unless given a `contentDescription`.
- `Avatar`: XS to XL (24–64dp), showing initials from `initialsOf(name)`, a photo loaded from a URL with Coil, or a placeholder glyph. The name is its accessible label.
- `StatusBadge`: Primary, Success, Warning, Error and Neutral tones, each with a fixed glyph shown when `showIcon` is on. `DotIndicator` and `CountIndicator` are separate components.

### Lists
- `SectionHeader`: an optional mono overline, a title, and at most one action.
- `ListItem`: one to three lines (an optional overline, the headline, and supporting text), a `ListItemIcon` or `Avatar` leading, and optional trailing content. The whole row is the tap target and is at least 48dp tall. An optional `status` slot sits above the headline.
- `SettingsRow`: Switch, None, Chevron, Value, External, Destructive and Action trailing. A Switch row toggles as one switch, and on an Action row only the button acts.

### Cards
- `Android254Card` follows the README card recipe (surfaceCard fill, 1dp outlineVariant stroke, 24dp shape, 16dp padding, elevation 1 in light theme, the whole card as the tap target, at most 560dp wide). It can be static or clickable.
- `EventCard` (Featured and Compact), `TicketCard` (a compact row and the full ticket, with a caller-supplied QR slot; the full ticket fills its width, centres its content and shows one `detail` line), `JobCard` (with an animated bookmark, an optional Featured label with a star above the header, and an optional Verified check after the company line), `StatTile` (neutral by default, or a success, warning or error tone set by the caller) and `ShortcutTile` are built on it. `PromoCard` isn't, because Figma gives it no border or shadow.
- `MemberCard` (People you should meet) shows the avatar, a tag overline, the name over up to two lines, "<n> shared topics · A, B" and a Tonal Connect button, which reads "Connected" with a check, or "Requested" with a clock, and is disabled once connected or requested. It has a fixed width.
- Images and QR codes come in as a `Painter` or a slot, except Avatar and sponsor logos, which `core/ui` loads from URLs with Coil.
- `SponsorRow` and `SponsorLogoRow` take a `SponsorLogo(iconUrl, wideUrl)`, and the row takes a list of `Sponsor(name, logo)`. Tiles load the icon URL first, then the wide URL, and show the monogram while loading, on error, or with no URL.
- `SponsorWideTile` draws the wide logo when there is one. After it loads, the tile averages the logo's non-transparent luminance and keeps the default plate when the contrast is at least 3:1, or otherwise uses whichever of the plate and `inverseSurface` contrasts more. Without a logo it shows the monogram and name on the plate.

### Preview tooling
- `ComponentPreviewWrapper` is the theme, then a `Surface`, then 16dp padding. `ScreenPreviewWrapper` is the theme, then a full-size `Surface`, with no padding.
- `@Android254ComponentPreviews` covers light and dark at font scale 1.0 and 2.0. `@Android254ScreenPreviews` adds 360×800, 412×915 and 600×960.
- `@Android254WidePreviews` adds 673×841 and 840×900 devices for wide layouts.

### State components
- `Skeleton` is a caller-sized placeholder that pulses (alpha 0.4–1, 1s, reversing) on `surfaceContainerHighest`, and holds still with reduce motion on. `SkeletonListItem` is a ready-made 72dp loading row.
- `StateMessage` has a centred icon tile (Event for Empty, Warning for Error, Info for Offline), a title, a body and at most one action, drawn with `Button`. Its typed overload (Empty, Error, Offline) picks Figma's tile colours and button style: Tonal for Empty, Outlined for Error and Offline. A styled base overload takes the colours and style directly.
- `InlineNote` has an icon (Error uses the Figma `error` glyph), an optional title, body text and an optional action. Its tone defaults to Neutral (`surfaceContainer`), and Info, Success, Warning and Error use their container roles. The icon is centred on the first line (of the title, or of the body when there is no title) and scales with the system font size. The action label starts at the same x as the text.
- `TextLineIcon` is an icon centred in a box one text line tall, sized `base × fontScale` (default base `iconMd`). `fontScaledSize(base, fontScale)` is the pure helper behind it.
- `Toast` is an `inverseSurface` pill with a tone badge (Success, Info, Warning, Error, Celebrate), a message and an optional action, through typed and styled overloads. The message stops at `maxLines` (default 2) and ends with an ellipsis. At font scale 1.5 and above, the action sits below the message instead of beside it. The Celebrate badge is `kotlinGradient` with a `StarFilled` icon in `onGradient`, and five confetti specks just outside it (Figma BadgeWrap `289:1183`). `SnackbarHostState.showToast(...)` and `Android254ToastHost` carry the tone. Plain snackbars show as Success.
- `Android254ToastHost` places toasts at the top (default, 8dp below the status bar) or bottom. A toast drops in on a spring, its badge pops in, and swiping up or sideways dismisses it. Default durations are about 4s for Success, Info and Celebrate and 6s for Warning and Error; `showToast` takes `durationMillis` to override them. With reduce motion on, toasts only fade (150ms).
- For a Celebrate toast, the specks burst out after the badge rests: from 300ms, 40ms apart, ending by 910ms (Figma storyboard `289:25594`). The badge pop doesn't scale the specks. The static toast and reduce motion show the specks at rest.
- `ToastProvider` draws one toast host over its content and provides `LocalToastController`. Toasts sent to the controller never suspend the sender and show in the order sent, only while the app is `STARTED`. Outside a provider, toasts are dropped.
- `ToastController.show` returns a `ToastHandle`. `dismiss()` skips a queued toast or removes one that is showing, and the next toast then shows. A toast's action runs once. If it throws, the error goes to `onActionError` and later toasts still show.
- `rememberToastController()` returns a `ScreenToastController`. `show` toasts are dismissed when the calling screen leaves composition; `showAppScoped` toasts aren't.
- `Effects<E>` delivers effects in order, each to one collector, and keeps one sent before anyone collects. Its read-only view `EffectFlow<E>` (`flow`) is what `CollectEffects` takes, and it hands each effect to the latest `onEffect`, only while `STARTED`.
- `Android254ViewModel<S, E, F>(initialState)` exposes `state: StateFlow<S>`, `effects: EffectFlow<F>` (read-only, so a Route can't send) and `abstract fun onEvent(event: E)`. Subclasses use `setState { }` and `sendEffect()`, which is the only way to send an effect.
- `App()` is wrapped in `ToastProvider`, and the demo button shows a "Toggled" toast.
- Every action in these components is shown only when both a label and a callback are given, and has at least a 48dp touch target.

### Celebrations and sheets
- `CelebrationSection(title, body, playback, modifier, icon)` matches Figma's Celebration (`151:652`): `CelebrationMedallion`, then a centred title (heading, `headlineSmall`, onSurface) and body (`bodyMedium`, onSurfaceVariant).
- The medallion draws a primaryContainer halo, a `kotlinGradient` medallion, the icon in `onGradient` landing with a 25° twist, and 12 confetti pieces in primary, inversePrimary, success, warning and error, at Figma's sizes and resting positions. One 2000ms timeline drives every layer with Figma's keyframe windows. The title fades up 12dp from 700ms and the body from 780ms. With reduce motion on, the resting frame crossfades in over 150ms. The burst is decorative and has no semantics.
- Celebration sizes and confetti geometry live in `theme/Android254CelebrationTokens`.
- `BottomSheetContent(title, onClose, closeContentDescription, modifier, primaryAction, secondaryAction, content)` is stateless and matches Figma's BottomSheet (`70:279`): a surfaceContainerLow container with the top-rounded sheet shape and 24dp bottom padding; a 32x4dp drag handle (onSurfaceVariant at 40%); a header with an optional `titleLarge` heading that wraps and a close `IconButton` (hidden when `onClose` is null); a padded content slot that doesn't scroll (callers with long content scroll their own body); and an optional actions row in which an Outlined secondary and a Filled primary share the width. A secondary without a primary isn't shown. It draws no upward Level 3 shadow, because `ModalBottomSheet` gives no place for one that follows the sheet.
- `Android254BottomSheet` shows `BottomSheetContent` in Material's `ModalBottomSheet`, fully expanded and hugging its content, with the scrim at 32% and no Material drag handle. The close button hides the sheet, then calls `onDismissRequest`. `paneTitle` (defaulting to `title`) is announced when the sheet opens.
- `CelebrationSheet(title, body, onDismissRequest, closeContentDescription, modifier, icon, primaryAction, key)` shows `CelebrationSection` in `Android254BottomSheet` with no header title. The celebration's title is the pane title, and the burst plays once per `key`. `CelebrationSheetContent` renders the same thing without the modal for previews. Callers decide when an achievement fires and make sure it plays only once.

### Screen structure and form components
- Every screen's root is `Android254Scaffold(topBar, bottomBar, content)`, in features and in `shared`, never a `Column`: a material3 `Scaffold` with `colorScheme.background` and the system-bar insets. `App()` paints the background with a root `Surface`. Bottom sheets keep `Android254BottomSheet`.
- `TopBar(title, onBack)`: a back `IconButton` labelled "Back", then the title.
- `StepProgressHeader(step, total, label)`: a "STEP 2 OF 4 · CONTENT" label and a bar that animates to `step / total`. TalkBack reads "Step 2 of 4, Content".
- `BottomActionBar`: an Outlined secondary and a Filled primary with a trailing arrow, or a single-action overload whose primary (Filled or Outlined, optional icon) fills the bar. It honours the navigation-bar inset.
- `SelectableCard(selected, title, description, trailingBadge, onClick)`: a radio card, read by TalkBack as a radio button with its selected state.
- `StatusTimeline(steps)`: a vertical progress timeline. Each `StatusTimelineStep` has a title, an optional supporting line and a state: `Done` (filled check), `Current` (ringed dot), `Upcoming` (empty ring) or `Closed` (ring with a cross). Done steps are joined by a primary line, the rest by an outline line. TalkBack reads each step as "<title>, <state>, <supporting>".
- `ConfirmDialog(title, body, confirmLabel, dismissLabel, destructive)`: a destructive confirm uses the error colour. The buttons stack when they don't fit on one line.
- `WideLayout` is Compact below 600dp, Medium from 600dp and Expanded from 840dp, from `rememberWideLayout()` (the window width). `sideMargin()` gives each class's margin. A 673dp foldable is Medium.

### Rules
- Outside `core/ui/src/theme/`, UI code has no raw hex colours and no ad-hoc dp values.
- The theme and components are common code. Only font loading, the reduce-motion signal and preview tooling may be platform-specific.
- `core/ui/README.md` documents every public component, the theme and tokens, and the preview helpers. It is updated in the same commit as any component or token change.

## Platform services (`core/platform`)

- `core/platform` is a KMP library (android, iosArm64, iosSimulatorArm64) on `core/domain` and `core/ui`. It provides `platformModule(firebaseConfig: FirebaseConfig? = null)`, and `core/platform/README.md` documents every public API.
- `newImageLoader(context)` builds a Coil loader with a memory cache, a 50 MB disk cache named `image_cache` in the platform cache directory, and the Ktor 3 network fetcher. `App()` installs it as Coil's singleton, so Avatar and sponsor logos use it.
- `RemoteImage(url, contentDescription, modifier, contentScale = Crop)` shows a skeleton while loading, then the image with a crossfade over `DURATION_SHORT_MILLIS` (none under reduce motion). A null URL or a failed load shows a plain `surfaceVariant` plate; its image glyph waits for a Figma icon.
- `QrCode(payload, contentDescription, modifier)` draws a scannable code with qrose, styled after Figma's QRCode component, filling its size with no plate of its own (`TicketCard` supplies the white plate).
- `QrScanner(onScanned, modifier)` shows the camera and reports each QR payload at most once per 2 s (`ScanDeduplicator`). Android uses CameraX with ML Kit's bundled model, restricted to QR, and works offline. iOS shows "Scanning isn't available on iOS yet" and never calls `onScanned`. Callers check the camera permission first.
- `rememberCameraPermission()` gives `status` (`Granted`, `NotGranted(shouldShowRationale)` or `Unavailable`), `hasAnswered`, `request()` and `openSettings()`.
- The check-in scanner is dark in both themes. It shows "Checked in, N of M", asks for the camera once on opening, shows "Starting camera…" until frames arrive, then "Scan an attendee’s ticket" with a Torch button when the phone has one. A refused camera shows "Camera access is off" with "Open settings". Entering a code and doors are not built. `androidApp`'s manifest declares `CAMERA`, with the camera feature not required. iOS is `Unavailable`. On Android the rationale flag is read only when the composition's context is an `Activity`, and status is read again on every resume, so a change made in system Settings shows on return.
- `PushTokenSource.tokens` emits the current push token and each refresh; `NoPushTokenSource` emits only `null` and is the default. `PushTokenRegistration(source, registrar).run()` registers each distinct non-null token once, and a failure doesn't stop it.
- Android's `FcmPushTokenSource` initialises Firebase from a `FirebaseConfig` in code, emits the token (`null` if fetching fails), then tokens from `Android254MessagingService.onNewToken`. It's bound only when a config is supplied, and none is. The manifest registers the service unexported and turns FCM auto-init off.
- A share service opens the system share sheet with plain text (Android's `ACTION_SEND` chooser, iOS `UIActivityViewController`); Koin provides it and a fake records what was shared.
- `CalendarService.addEvent(event)` builds an RFC 5545 .ics file: UTC `DTSTART` and `DTEND`, `UID <id>@android254.ke`, `URL android254://events/<id>`, escaped text, CRLF line endings, and lines folded at 75 octets without splitting a character.
  - **Android:** it writes the file to the cache and opens it with `ACTION_VIEW` `text/calendar` through a `FileProvider` (`${applicationId}.calendar`). If no app takes it, it falls back to `ACTION_INSERT` with `CalendarContract` extras.
  - **Result:** `Success(true)` when an app opened, otherwise a failure.
  - **iOS:** it shares the file.
  - **Fake:** `FakeCalendarService` records added events.
- `FullScreenBrightness()` sets the display to full brightness while it's in the composition and restores the previous level when it leaves. Android sets the window's `screenBrightness`, with no permission and no change to the system setting. iOS sets `UIScreen.mainScreen.brightness`, unverified.
- `ClipboardService.copyText(label, text, sensitive = false)` puts text on the clipboard and returns `Success(true)` or a failure. On Android, sensitive text is flagged so the system doesn't preview it. `FakeClipboardService` records what was copied.
- `platformModule` binds the app's one `Clock` (`Clock.System`).
- iOS `actual`s exist but aren't built yet.

## Domain (`core/domain`)

- `core/domain` is a KMP library (android, iosArm64, iosSimulatorArm64) in `ke.kotlinke.android254.core.domain`. Its only dependencies are kotlinx-datetime, kotlinx-coroutines-core and androidx paging-common; no Compose, Ktor, Room or serialization. Every public type has KDoc.
- `core/domain/README.md` lists every public declaration, one line each, grouped by package, with the dependency rule and how to add a model.

### Values and results
- Typed IDs are `@JvmInline value class`es over `String`: `MemberId`, `ChapterId`, `TopicId`, `EventId`, `SessionId`, `SpeakerId`, `VenueId`, `SponsorId`, `TicketId`, `JobId`, `TalkSubmissionId`, `NotificationId`.
- `Money(cents: Long)` is KES. `Money.ofShillings`, `plus` and ordering are supported. `toDisplayString()` gives `KES 1,500`, `KES 1,500.50`, `KES 0`, comma thousands and a leading minus for negatives.
- `Eat` is the `Africa/Nairobi` zone. `kotlin.time.Instant.toEatDate()` and `toEatDateTime()` convert to EAT (21:00:00 UTC is the next EAT date).
- `DomainError` is `Network`, `Unauthorized`, `Forbidden`, `NotFound`, `Conflict(reason?)`, `Validation(field?, reason)` or `Unknown(message?)`. `DomainResult<out T>` is `Success` or `Failure` with `map`, `onSuccess`, `onFailure` and `getOrNull`. `DomainException(error)` carries a `DomainError` where a `Throwable` is needed.
- `SyncStatus` is `Synced` (sent), `Pending` (stored, waiting to send) or `Failed(error)` (the server rejected a queued change, and why).
- `CappedList<out T>(items, totalCount)` holds the first items of a relation and its full size, with `remaining`. A `totalCount` below `items.size` throws.

### Models
- People: `Member` (with a nullable `homeChapter`, null until the member sets one, capped `followedChapters` and `topics`, `links`, `openToWork`, `joinedOn`), `MemberSummary` for lists and rows, `ProfileUpdate`, `ProfileLink`, `Chapter` (`City` or `Online`; online chapters have no city), `Topic` and `TrendingTopic`.
- Events: `Event` with `location` (`InPerson(venue)` or `Online(joinUrl)`), `capacity: Int?` (null is no limit), capped `attendees` (whose `totalCount` is the going count), sponsors with a Host or Support role, and `status` Scheduled or Cancelled. `Session` (Talk, Panel, Workshop, Lightning, Break, with speakers, an optional `LivePoll`, and ordered topics, takeaways and resources that may be empty), `Speaker` (with an optional tag), `Venue` with optional `WifiInfo`, `Sponsor`. `Event` and `Session` reject `endsAt` before `startsAt`, and `Event` rejects `doorsOpenAt` after `startsAt`.
- Attendance: `RsvpStatus` (`NotResponded`, `Going`, `Waitlisted(position)`, `Cancelled`), `Rsvp`, `Ticket` (its `shortCode` must be 6 uppercase letters or digits), `CheckInResult` (`CheckedIn`, `AlreadyCheckedIn`, `NotOnList`) and `CheckInSummary` (`stillToArrive` never below 0).
- Community: `Job` (Standard or Featured with a `Sponsor`; a Featured job needs a salary range; `employmentType` FullTime, PartTime, Contract or Internship; an optional `seniority` Junior, Mid, Senior or Lead; `responsibilities` as a title and an optional detail; an optional `companyAbout`), `JobFilters` (including `employmentTypes`), `SalaryRange` (min ≤ max), `Connection`, `ConnectionState`.
- Talks: `TalkSubmission` (`level` is null until chosen in a draft; status `Draft(lastSavedAt)`, `Submitted(at, editedAt)`, `Accepted(submittedAt, slot)` or `Declined(submittedAt)`, where `editedAt` is null until a submitted talk is edited and `slot` (`TalkSlotDomain`: event and session IDs, event title, start time and venue) is null until the talk is placed in a meetup; `sync` defaults to `Synced`; `format` is `Lightning`, `FullSession`, `Workshop` or `Panel`, with `minutes` 15, 35, 60 and 45; `ownRole` is the submitter's `PanelRole`, default `Panelist`; takeaways are stored in `outline`, one per line; `materialLinks` keeps the slot order slide deck, demo repo, with `""` for a blank slide deck) and `PanelInvite` (`role` `Moderator` or `Panelist`, `expiresAt`; `sync` is `Pending` while queued, `Failed(error)` when rejected, else `Synced`). `PanelInvitation` is the invitee's view: the talk's title, format and topics, who invited, `expiresAt`, the viewer's status and role, and the speakers, submitter first. `SubmissionStart(draft, isReturningSpeaker)`. `CallForSpeakers.closesAt` is 10 Feb 2027 23:59 EAT. `missingFields()` lists what's needed to submit: title, abstract, outline, level, a topic, and for a Panel, 2 to 4 active (Pending or Accepted) invites (`Panelists`) and exactly one moderator among the submitter and those invites (`Moderator`).
- `Member.isOrganiser` has no default; whoever builds a `Member` says whether it's an organiser. `MemberDto.isOrganiser` defaults to `false`, as the contract reads an omitted field.
- `Member.firstName` is the first word of the trimmed `displayName`, and `Member.summary()` gives its `MemberSummary`.
- Notifications: `Notification` with a type and a sealed `target` (`Event`, `Session`, `TalkSubmission`, `Job`, `Member`, `Topic` or `None`). Each type belongs to one category: Events, Talks, Mentorship, Content or Community. A type or target the app doesn't know decodes as `General` or `None`.
- Models hold the related objects a screen shows. IDs remain only for links back to a parent, `Event.chapterId`, `Speaker.memberId` and `NotificationTarget`. No state is expressed as null.

### Rules
- `seatStatus(event)`: `Unlimited` with no capacity; otherwise `Full` at 0 seats left, `FewLeft` below 15% of capacity, `Available` at 15% and above. Seats left come from `attendees.totalCount`.
- `eventPhase(event, now)` and `sessionPhase(session, now)`: `Upcoming` before start, `Live` from start until end, `Ended` from end; a cancelled event is `Cancelled`.
- `isEventDay(event, now)`: true on every EAT date from the event's start date to its end date.
- `jobStatus(job, now)`: `Closed` when the job is Closed or `now` is at or after `closesAt`, otherwise `Open`.

### Repositories
- `AuthRepository`, `MemberRepository`, `ChapterRepository`, `TopicRepository`, `EventRepository`, `RsvpRepository`, `CheckInRepository`, `JobRepository`, `ConnectionRepository`, `ConnectionRequestRepository`, `BlockRepository`, `ReportRepository`, `TalkSubmissionRepository` and `NotificationRepository`. Each has an in-memory fake in `core/testing`. Every repository except `AuthRepository` also has a real implementation in `core/data`. The app binds the real member, chapter, topic, event, RSVP and notification repositories, and the fakes for the rest.
- Reads return `Flow`; a read of one item returns `Flow<DomainResult<T>>`, so a missing item is `NotFound`. Writes and `refresh()` are `suspend` and return `DomainResult`.
- Member search, recent check-ins, jobs, connections, my talk submissions and notifications are paged (`Flow<PagingData<T>>`) and fail through `LoadState.Error(DomainException)`. Chapters, topics, trending topics, an event's sessions, saved job IDs and a chapter's events between two dates (`observeEvents(chapterId, from, to)`) are plain lists.
- `MemberRepository.observeDirectory(query, tag, openToWork)` pages members other than the viewer, most shared topics first, then by name; an empty query is allowed and a guest fails with `Unauthorized`. `observeSuggestions()` emits up to 10 unconnected members (empty for a guest), `observeTalks(id)` a member's accepted talks newest first, and `requestMentorship(id)` returns `Conflict` when already asked, `Validation` when the member doesn't accept mentees. `ConnectionRepository.observeNetwork()` emits `Network` (counts, connections most shared first, and links between connections who know each other). `ConnectionState` adds `RequestSent(sentAt)` and `RequestReceived(request)`. `ConnectionRequestRepository` sends (optional note, up to 200 characters), withdraws, accepts, ignores, restores and observes requests (received, plus the sent count). `BlockRepository.block` and `ReportRepository.report(reason)` complete it. Every action returns a `DomainResult`. `Member` and `MemberSummary` carry `tags: List<MemberTag>` in server order, and `Member` carries `acceptsMentees`.
- `JobRepository.observeJobCount(query, filters)` emits the number of jobs matching a search, or null while it's unknown or can't be read. It never fails and works for a guest.
- `SavedSessionRepository` emits `savedSessionIds`, and `setSaved(id, saved)` returns `DomainResult<Boolean>`. It works for guests and offline, and the app binds the real one.
- `ThemeRepository` emits `theme` (`System` by default), and `setTheme(theme)` returns `DomainResult<Boolean>`. The whole app follows it at once, including the system bars, and nothing is drawn until the stored value is read.
- Chapter and topic writes return `DomainResult<Unit>`, and the updated member arrives through `observeMe()`. `updateProfile` takes a `ProfileUpdate`; the topic picker reads the complete `observeMyTopics()`.
- An online event takes RSVPs but has no ticket or check-in: `observeTicket` emits `NotFound` and `checkIn` fails with `Conflict`. Organiser-only calls fail with `Forbidden`.
- `PushTokenRegistrar.register(token)` registers this device's push token with the backend (`POST /v1/devices`, a Planned area). It has only a fake.
- `saveDraft`, `submit` and `invitePanelist` store a change the server can't reach and return `Success` with `sync = Pending`. A queued change the server later rejects leaves `sync = Failed(error)`.
- `TalkSubmissionRepository.startSubmission(id)`: with no ID it always returns a new `FullSession` draft (fresh ID, prefilled with `priorSpeaking` from the newest non-draft submission), even when a draft exists; with an ID it returns that talk in any status, or `NotFound`. `isReturningSpeaker` is true when a non-draft submission exists. `observeMySubmissions(decidedFirst)` pages Drafts, Submitted, Accepted, then Declined, each most recently changed first; with `decidedFirst`, Accepted, Declined, Submitted, then Drafts. `saveChanges(submission)` saves an edit to a `Submitted` talk: `Validation(field)` before storing anything when a field is missing, `Conflict` when the talk isn't `Submitted` or the call has closed, else it returns the talk with `editedAt = now`. `discardChange(id)` replaces the local talk with the server's version, and fails with `Network` offline. `reuseAsDraft(id)` stores a new draft copying the title, format, abstract, outline, level, topics, links and prior speaking, but no panelists, or fails with `NotFound`. `observeInvitation(submissionId)` emits the viewer's `PanelInvitation`, or `NotFound` when not invited. `respondToInvite(submissionId, accept)` is online-only and fails with `Validation` when the invite is expired or already answered. `invitePanelist` takes a `role`.
- Each function's KDoc states what it emits or returns, its errors, the order of any list, and guest access. Public reads (events, sessions, chapters, topics, trending, jobs) work for a guest; writes and "my" reads fail with `Unauthorized`, and flows that can't carry an error emit an empty list, 0 or `NotResponded`.

## Test fakes (`core/testing`)

- `core/testing` is a KMP library (android, iosArm64, iosSimulatorArm64) in `ke.kotlinke.android254.core.testing`. Its `dependencies:` are only `core/domain`, kotlinx-coroutines-core, kotlinx-datetime and paging-common: no Koin, Compose or test library. `core/testing/README.md` lists every public declaration and explains how to seed a fake and switch a repository to real.
- `Fixtures` exposes valid domain models with fixed instants. People: Nairobi, Mombasa, Kisumu and an online chapter with no city, at least 8 topics, at least 5 members with `Fixtures.me` (home chapter Nairobi) as the default viewer, and trending topics for Nairobi. Events: venues (one with Wi-Fi), speakers, Host and Support sponsors, and the 23 Jan 2027 Nairobi meetup (`FewLeft`), plus full, unlimited, online, past and cancelled events. The meetup has Talk, Panel and Break sessions, and `me` has a ticket for it. Community: Standard jobs, two Featured with salaries and one closed, covering every employment type and seniority, with two jobs that have responsibilities and a company about, connections for `me`, a Draft talk with missing fields, a Submitted panel and an Accepted talk, and read and unread notifications targeting an event and a talk. IDs are unique per kind and every reference resolves.
- `FakeSession(initial = SignedIn(Fixtures.me.id))` exposes `state` and `set(state)`. Every fake with guest rules reads it: for `Guest` or `SignedOut`, writes and "my" reads fail with `Unauthorized`, flows that can't carry an error emit an empty list, 0 or `NotResponded`, and public reads work.
- Each of the 11 repositories has a `Fake…Repository` that keeps state in memory, takes its initial data as constructor parameters (defaulting to `Fixtures`), and follows its interface's KDoc. Writes change what the observe flows emit next, unknown IDs give `NotFound`, and paged reads emit the KDoc's order. Notable results:
  - Auth: `completeGitHubSignIn` signs in as `me` for any non-blank code, and returns `Validation` for a blank one.
  - Topics: `setMyTopics` returns `Validation` for an unknown topic ID.
  - Check-in: `checkIn` returns `CheckedIn` for the first use of a known ticket code and `AlreadyCheckedIn` after that. An unknown code gives `NotOnList`, and a lowercase or malformed code gives `Validation`. A non-organiser gets `Forbidden` and an online event gets `Conflict`. `undoLastCheckIn` returns `Conflict` when there's nothing to undo.
  - Connections: `resetMyCode` returns a new code that `observeMyCode` then emits.
  - Talks: `submit` returns `Validation` while `missingFields()` isn't empty. `startSubmission`, `observeInvitation` and `respondToInvite` follow the KDoc; `Fixtures.panelInvitationForMe` (Pending, expires in 5 days) and `Fixtures.expiredInvitationForMe` cover the invitee. Three test switches, off by default: `queueSubmits` (a successful submit returns `sync = Pending`), `submitError` (fails `submit` itself while saves succeed) and `editError` (rejects `saveChanges`). Fixtures cover a draft, a submitted talk, a submitted panel, an accepted talk with and without a slot, and a declined talk.
  - RSVP: `rsvp` on a `Full` event returns `Waitlisted(position = 1)` and issues no ticket. A second `rsvp` then gives `Conflict`, and `cancelRsvp` gives `Cancelled`.
- `FakeConditions(initial)` holds a `FakeConditionsState` (`latency`, `readFailure`, `writeFailure`, `offline`, `pageSize`), exposed as `state` and replaced with `set(state)`. The defaults are no latency, no failures, online and a page size of 50. Every fake takes one as its last constructor parameter, defaulting to a new instance.
- Reads wait for `latency` before their first emission. With `readFailure` set, each read follows its interface's KDoc for a failure with no cache: `Failure` for a `DomainResult` flow, an empty list, 0 for a count, `NotResponded` for an RSVP. Changing the conditions changes what an open read emits next. `offline` alone leaves reads emitting, as cached data does. `FakeAuthRepository.authState` ignores latency and read failures.
- Every `suspend` call returning `DomainResult` waits for `latency`, then returns `Failure(Network)` when `offline`, otherwise `writeFailure` when it's set. Both come before guest and validation rules and leave the fake's state unchanged.
- Paged reads serve `pageSize` items per load, in the KDoc's order. A load waits for `latency`, and `readFailure` fails it as `LoadState.Error` holding `DomainException`, leaving pages already loaded.
- `FakePushTokenRegistrar` records accepted tokens in order in `registered`; with `failWith` set, `register` returns that failure and records nothing.
- `FakeConnectivityMonitor(initial = true)` has `set(online)` and emits the initial value, then each change, without repeats.

## Navigation (`core/navigation`, `shared`)

- There are four top-level destinations, in this order: Home, Events, Community and Profile. Each has its own back stack, kept when the user switches away. The app starts on Home. The keys shown are Home's stack, then the current tab's stack when it isn't Home.
- There is no side drawer: the bottom bar or rail is the only tab navigation.
- Back pops the current tab's top key. At the root of Events, Community or Profile it switches to Home with Home's stack unchanged. At Home's root the navigator doesn't handle back (`goBack()` returns `false`), so the platform leaves the app. Selecting the current tab pops it to its root.
- Every navigation key is a `@Serializable` `NavKey`. Each module that owns keys provides a `NavKeyRegistration` through `navKeys(name, registration)`, and entries are declared with `navigation<K> { … }`; both are qualified so modules never override each other. `shared` builds `NavDisplay`'s entry provider and saved-state configuration from every declaration in Koin.
- The current tab and every tab's stack survive configuration changes and process death on Android. Each entry keeps its own saveable state and `ViewModelStore`, keyed by the string `<tab>:<contentKey>`, because Android's saved state can't store a `NavKey` object.
- `core/navigation` holds `TopLevelDestination` (no keys), `NavigationState`, `Navigator` and `AppNavigator`, `DeepLink`, `NavKeyRegistration`, the scene markers and `LocalNavigator`, and doesn't depend on `shared`, `core/ui` or a feature. `LocalNavigator` fails with a clear message when nothing provides it. Routes read it; Content composables take callbacks only.
- The shell shows the bar below 600dp and the rail from 600dp (`navigationLayoutFor`). The bar or rail shows when every key above the current tab's root is a `SheetKey`, or, from 600dp, a `DetailPaneKey`, `SupportingPaneKey` or `SheetKey`. Otherwise it hides, animated. While it shows, the content doesn't pad again for the insets the bar or rail already covers (the bottom navigation bar under the bar, the start side beside the rail), so a tab screen's content reaches the bar.
- A key's scene role is stated only by its marker (`ListPaneKey`, `DetailPaneKey`, `MainPaneKey`, `SupportingPaneKey`, `SheetKey`); a key without one shows as a single pane. Pushing a `DetailPaneKey` first pops any `DetailPaneKey` and `SheetKey` on top, so a list shows one detail at a time.
- `NavDisplay` tries the bottom-sheet strategy, then list-detail, then supporting pane, then a single pane. Panes sit side by side from 600dp. Dismissing a sheet calls `goBack()`.
- When the shown screen's tab changes, it slides in horizontally by tab order (from the right for a later tab). This covers tab selection, back to Home and deep links. Within a tab, a push zooms in and back or reselecting zooms out. Panes and sheets keep their own animations. With reduce motion on, every scene change crossfades over `DURATION_SHORT_MILLIS`.
- Android opts into predictive back. The gesture previews the zoom out or the slide to Home, and at Home's root the system back-to-home preview.
- Deep links use the `android254://` scheme. `parseDeepLink(uri)` matches exactly and in lowercase (an optional trailing `/` allowed) and returns `null` for anything else. `Navigator.open(link)` makes the link's tab current and replaces only that tab's stack, so back then follows the rules above. A `null` link changes nothing. `events/<eventId>`, with an ID of 1 to 64 characters of `a-z`, `0-9`, `_` and `-`, opens the Events tab with `[EventsRoot, EventDetailKey(eventId)]`; `events/item/<n>` and other IDs return `null`. Feature phases add their own patterns.
- Android registers a `VIEW` intent filter for the scheme on a `singleTop` `MainActivity`, handled on a fresh `onCreate` and in `onNewIntent`. iOS registers the URL scheme and forwards `onOpenURL`. Both hand raw URIs to one `DeepLinkInbox`. A cold-start link is applied once the UI is composed and replaces restored state for its tab.
- Tab labels stay readable at 360dp and 200% font size (one line, ellipsis, full label in semantics), and TalkBack announces "tab, selected".
- A screen with state or logic has a ViewModel that never receives a navigator, toast controller, callback, `ToastMessage` or `StringResource`. Its Route collects `state` and handles every effect in `CollectEffects`, and its Content takes state fields plus `onEvent`. A screen without logic skips the ViewModel.
- Every tab has its own root screen. The placeholder detail opens only from a `detail` deep link, and the placeholder supporting pane and sheet stay registered but nothing opens them.

## Profile (`feature/profile`)

- Profile's root is `ProfileKey`. It shows the member's header, season stats, topics, badges, talks, mentorships and account. A guest sees a prompt to sign in with GitHub instead. It links GitHub to the guest's account, so the account keeps its ID and saved sessions, and onboarding follows. If that GitHub account is already a member, the app opens the normal GitHub sign-in and signs in to it. A failure shows "Couldn’t sign you in. Try again."
- Stats, topic counts and badges come from `GET /v1/me/activity` and are cached. When they can't load and nothing is cached, the screen says so and offers a retry. It never shows a made-up zero.
- Topics are listed by how often they came up in sessions the member attended. A topic with no count shows no number.
- "Edit topics" opens a sheet that saves only on "Save topics". A member can create up to 10 topics of their own, 2 to 30 characters each, with no links. A name that already exists picks that topic. Topics a member created don't appear in onboarding, filters or trending.
- A newly earned badge plays its unlock motion once per member on a device, when it is on screen. Badges a member already had the first time a device loads them don't play it.
- Edit profile keeps the fields it doesn't show (`bio`, `openToWork`, other links), because `PUT /v1/me` replaces the profile. Leaving with changes asks first.
- Mentorships opens a "Coming soon" screen until it is built.
- Settings (`SettingsKey`) shows Developer network, Theme, Chapter, the GitHub account and the installed version. Each choice opens a sheet.
- Theme is Light, Dark or System (the default). It applies at once to the whole app, survives a restart, belongs to the device and isn't cleared by signing out.
- Developer network is "Everyone" or "No one", and is the same setting as "Show me in the developer network" in Edit profile. Changing it keeps every other profile field.
- Chapter offers city chapters only, and sets the member's home chapter.
- A change shows "Saving…" until it's saved. A failed change keeps the old value and says what to do. When the account can't load and nothing is cached, Theme still works and the rest offers a retry.
- "Delete account" asks first, then deletes the account for good and returns to the welcome screen. It clears everything about the member from the device except the theme. It needs a connection and is never queued. A failure changes nothing and says what to do.
- A signed-in member gets a "My talks" link that opens My talks. Guests and the error state don't show it.
- In a debug build, Profile also links to the debug menu and the panel invite demo.

## Debug menu (`shared`)

- In a debug build, the end of the Profile screen shows a "Debug menu" button that opens the menu as a bottom sheet (`DebugMenuKey`, screen name `DebugMenu`). With `isDebug` false the button isn't shown, and no deep link or other path opens the menu.
- The menu shows and sets the shared `FakeConditions`: latency (None, 500 ms, 3 s), read failure and write failure (each None, Network, Forbidden, Unknown), Offline, and Small pages (a page size of 2). Reset restores the defaults. Changes apply to every fake right away, and paged lists pick them up on their next load. They last until the process ends.
- "View as" at the top switches the demo member between Organiser (the default) and Member. It changes the profile's organiser badge, the check-in card on event detail and whether check-in is allowed. Event day only moves the clock, and its description says what the chosen role sees. Home picks up the new time when you return to it. Both roles can have a ticket, but organisers see theirs on Home only, and organisers see no RSVP or cancel buttons, so RSVP scenarios need View as Member. The "Check-in closed" event day says "The meetup moves to Past in Events."
- The RSVP scenarios include "Waitlist promoted": an RSVP is waitlisted at position 1, and its next refresh returns going and issues the ticket. Further refreshes stay going.

## Dependency injection (`shared`)

- `shared` defines `appModule` (Koin DSL, no annotations) and `initKoin(platformModules)`, which starts Koin once per process with `appModule` then the platform modules (a later binding overrides an earlier one) and is safe to call again.
- Android calls `initKoinWithPostHog(applicationContext)` or `initKoinWithContext(applicationContext)` in `Android254Application`, and iOS calls `initKoin()` in `viewController()`, before any UI is composed.
- `appModule` includes `networkModule`, `localModule`, `dataModule` and `platformModule()`, and binds `NetworkConfig` from the `SupabaseConfig` in use.
- `SupabaseConfig` comes from `supabase.properties` when the app bundles a valid one, in debug and release. Without one, every build uses the placeholder `https://example.supabase.co`, which can't sign in. On Android, `FirebaseConfig` comes from `firebase.properties` the same way, and push is off without it. No backend URL or key is in the code.
- The release workflow fails if the Supabase or Firebase secrets are missing, or if `scripts/check-release-backend.sh` finds that the bundle doesn't use production's projects.
- `App()` resolves its dependencies with `koinInject`, not from globals. `appName` ("Android254") is provided as a named `String`.
- `core/domain` and `core/ui` stay free of Koin.
- `repositoryModule` in `shared/src/di/RepositoryModule.kt` binds one `FakeSession` and one `FakeConditions`, each of the 11 repository interfaces to its fake with both, one line per repository, and `ConnectivityMonitor` to `DebugConnectivityMonitor` over the platform monitor. That monitor emits `false` while `offline` is on, and the real value otherwise. `appModule` includes it. It also binds `PushTokenRegistrar` to `FakePushTokenRegistrar` and provides `PushTokenRegistration`; the call to `initKoin` that starts Koin launches registration once on a process-wide scope. `MemberRepository`, `ChapterRepository`, `TopicRepository`, `EventRepository`, `RsvpRepository`, `JobRepository`, `ConnectionRepository` and `TalkSubmissionRepository` are real, unless demo mode is on (`DemoModeSwitch`), which keeps their fakes. Changing one line switches `CheckInRepository` or another remaining fake to real.

## API contract

- `docs/api/contract.md` is the draft contract for the backend team, with a version line and a changelog. It is linked from `README.md` and `docs/roadmap.md`.
- It covers the GitHub OAuth flow through the backend (token exchange, refresh, sign-out) and, for every repository area, endpoints, JSON shapes, cursor pagination with a fixed order, whether each endpoint is public, and errors mapped to `DomainError`.
- Conventions: ISO-8601 UTC instants, money as integer cents with a currency, string IDs, `SCREAMING_SNAKE_CASE` enums, 403 → `Forbidden`, 409 → `Conflict`, and an `Idempotency-Key` UUID on writes that change server state.
- Payloads carry IDs. `Connection` and `PanelInvite` replies nest the full `Member`, and a featured job's `placement` nests the full `Sponsor`; requests are ID-only.
- `Session` embeds `topics`, `takeaways` and `resources`, and a speaker has a nullable `tag`. The backend doesn't send these yet; the app reads a missing field as empty or null.
- Talks: formats `LIGHTNING`, `FULL_SESSION`, `WORKSHOP` and `PANEL`; `ownRole` on a submission; `role` and `expiresAt` on a panel invite, and `role` in the invite request. `GET /v1/me/panel-invites/{submissionId}` returns a `PanelInvitation`, and `POST /v1/me/panel-invites/{submissionId}/response` with `{ "accept": Boolean }` answers it (404 when not invited, 409 when expired or already answered). `PUT /v1/me/talk-submissions/{id}` also takes a `SUBMITTED` talk while the call is open: it stays `SUBMITTED` with `editedAt` set, every submit field is checked, and the reply is `CONFLICT` after the call closes. `SUBMITTED` carries `editedAt`, `ACCEPTED` carries `submittedAt` and an optional `slot`, and `DECLINED` carries `submittedAt`. The app issues the submission ID, and `PUT` ignores `panelists`. Call for Speakers rules: a panel has one moderator and 2 to 4 panelists, an invite expires 7 days after it's sent, and the call closes 10 Feb 2027, 23:59 EAT.
- Jobs: `GET /v1/jobs` takes a repeatable `employmentType` (`FULL_TIME`, `PART_TIME`, `CONTRACT`, `INTERNSHIP`) and replies with `totalCount`. A `Job` carries `employmentType`, `seniority`, `responsibilities` and `companyAbout`. These are settled (#115).
- Connections: the connection code is `kke254:member:<code>`, the `qrPayload` of `GET /v1/me/connection-code`. A connection is mutual and either member can remove it; after a code reset the old code returns `NOT_FOUND`. `GET /v1/me/network` is served. A request (`/v1/me/connection-requests/{memberId}`: send, withdraw, accept, ignore, restore; list with `received` and `sentCount`) carries an optional note of up to 200 characters and notifies the recipient (`CONNECTION_REQUEST`, which opens the sender's profile). Sending to someone who already asked you connects you both. Ignoring is private: the sender still sees `REQUEST_SENT`. A scan connects at once and clears any request between the two members.
- Blocking: `POST`/`DELETE /v1/me/blocks/{memberId}` and `GET /v1/me/blocks`. A block deletes any connection, request and pending panel invite between the two members, and hides each from the other in the directory, suggestions, search, profiles, talks, network, requests, scans, mentorship and panel invites. Reports (`POST /v1/members/{id}/reports`, reason `SPAM`, `HARASSMENT` or `OTHER`) store the request note and can be read only by organisers, with SQL.
- Members: `GET /v1/members/directory`, `GET /v1/me/suggested-members`, `GET /v1/members/{id}/talks` and `POST /v1/members/{id}/mentorship-requests` are served and need a member's token.
  - The directory leaves out the viewer and members with `showInNetwork` off. `q` matches name, GitHub handle, headline or a topic, ignoring case. `tag` is `speaker`, `mentor` or `collaborate`, and an unknown tag returns an empty page. `openToWork=true` filters to members open to work. Results are ordered by most shared topics, then name, then ID.
  - Suggestions: at most 10, with the same exclusions plus connected members, in the same order.
  - Talks: newest first.
  - Mentorship request: `201`. `VALIDATION_FAILED` when the member doesn't accept mentees or is the viewer, `CONFLICT` when already asked, `NOT_FOUND` for an unknown ID.
- Member tags come in the order Speaker (a member linked to a speaker on a session), Mentor (`acceptsMentees`), Open to collaborate. `GET /v1/members/{id}` returns `NOT_FOUND` for an ID that isn't a member ID.
- Every paged endpoint takes `limit` from 1 to 100, default 20; 101 or more returns `VALIDATION_FAILED`.
- `PUT /v1/me` replaces the profile: an omitted or `null` `headline` or `bio` clears it. It ignores an `isOrganiser` field.
- `isOrganiser` on `GET /v1/me` comes from a team-managed organisers record, not the member profile, and is `false` when omitted. It is only accurate on the signed-in member's own profile: an organiser can read only their own record, so it is always `false` on another member's. The backend sends it since #247. The four check-in endpoints return `FORBIDDEN` to a non-organiser once they're built.
- The check-in summary's `capacity` is nullable (`null` = unlimited, as for `Event.capacity`), and `stillToArrive` isn't computed then.
- A ticket's `hall` and `floor` are nullable, for venues without them.
- `DELETE /v1/me` deletes the member's account and data in one step and returns `204`. Their spots at upcoming events go to the waitlist, and a speaker entry stays without the link to them.
- A Planned areas section lists backend needs without domain models (push, ratings, polls, content, sponsors, challenges, badges, mentorship, privacy, public profile, role insights, impact reports, offline check-in), each with rough endpoints, an owning feature phase and an **Open:** marker.

## Network (`core/network`)

- `core/network` is a KMP library (android, iosArm64, iosSimulatorArm64) that depends on Ktor, kotlinx and `koin-core` only, with no `//core/...` module. Android uses OkHttp and iOS uses Darwin.
- `createHttpClient(config, tokenStore, engine)` sends JSON to `<NetworkConfig.baseUrl>/v1/`. One shared JSON setup ignores unknown fields, uses a `type` discriminator for sealed types, reads ISO-8601 instants and `YYYY-MM-DD` dates, and decodes a missing or `null` optional field as `null`.
- Every request except `/v1/auth/...` waits for `TokenStore.awaitLoaded()`, then carries `Authorization: Bearer <accessToken>` when the store holds tokens, including tokens saved after the client was built.
- A 401 triggers one `POST /v1/auth/refresh`, saves the rotated tokens and retries once. Concurrent 401s share one refresh. A 400 or 401 from the refresh clears the store, and the call returns `Failure(Unauthorized)`. A timeout, lost connection or 5xx keeps the tokens, and the call returns `Failure(Unreachable)` or `Failure(Server)`.
- Every service call returns `NetworkResult<T>` and never throws, except on cancellation. Errors map as the contract's table says: no response → `Unreachable`; 401/403/404 → `Unauthorized`/`Forbidden`/`NotFound` (even with an unreadable body); 400/422 → `Validation(field, message)`; 409 → `Conflict(message)`; 5xx → `Server`; anything else or an unparseable body → `Unknown`. A 204 gives `Success(Unit)`.
- Paged calls send `cursor` and `limit` only when they aren't null and decode `{ items, nextCursor }`. The seven writes the contract lists send a caller-supplied `Idempotency-Key`.
- There are 11 services (`AuthApi`, `MembersApi`, `ChaptersApi`, `TopicsApi`, `EventsApi`, `RsvpApi`, `CheckInApi`, `JobsApi`, `ConnectionsApi`, `TalkSubmissionsApi`, `NotificationsApi`) covering every endpoint in the contract, plus `gitHubAuthorizeUrl(redirectUri, state)`, which builds the sign-in URL without making a request.
- Every endpoint and every error-table row has a `MockEngine` contract test against fixtures copied from the contract.
- `networkModule` binds one `HttpClient` and every `*Api`; the app binds `NetworkConfig`, and `dataModule` binds `TokenStore`.
- iOS builds and tests are not yet verified.

## Local storage (`core/local`)

- `core/local` is a KMP library (android, iosArm64, iosSimulatorArm64) on Room (with paging and the bundled SQLite driver), DataStore preferences, okio and `koin-core`, with no `//core/...` module.
- `Android254Database` opens `android254.db` with `BundledSQLiteDriver` and `Dispatchers.IO`: from `Context.getDatabasePath` on Android, and in the documents directory on iOS. `Instant` columns read back equal to the millisecond.
- `EventDao` writes one event or many in one transaction, each with its venue, sponsors (with role) and attendee previews, emits one as `EventWithDetails?` (`null` for an unknown ID), and deletes by ID. Deleting an event also deletes its cross-refs, chapter membership, sessions and their speaker links.
- `chapter_event_list` holds a chapter's events in server order and `event_remote_keys` its `nextCursor` and `lastSyncedAt`. Replacing and clearing a chapter's list touch only that chapter, and clearing leaves event and session rows in place. `chapterEventIds` returns IDs in `position` order. `observeChapterEventsBetween(chapterId, fromInclusive, toExclusive)` emits the chapter's listed events starting in that interval, by `startsAt` then `id`, and emits again when they change.
- `SessionDao.upsertSessions` updates sessions in the payload, deletes only the event's sessions missing from it, replaces their speaker links in one transaction, and emits them by `startsAt` then `id`, with speakers in order and the poll sponsor when set. It writes no sponsor rows, so a poll sponsor resolves only if it's already cached.
- `sessions` stores topics, takeaways and resources as JSON text, in order; malformed text reads as empty. Speakers store `tag`. The database is at version 4, with destructive migration.
- `DatabaseTransactionRunner.inTransaction(block)` runs `block` in one write transaction; if it throws, none of its writes remain.
- Sponsor, attendee and speaker lists read back in the order they were written.
- `MyAttendanceDao` upserts and emits my RSVP and my ticket per event (`null` when absent). A ticket with a new ID for an event that already has one replaces it. `deleteTicket(eventId)` removes one event's ticket, and `clearMine()` deletes both, for sign-out.
- `remote_keys(listKey, nextCursor)` holds one cursor per cursor-paged list (`connections`, `notifications`, `talk_submissions`).
- People: tables for chapters, topics, the viewer's topics, trending topics per chapter (with `count` and `position`) and full member profiles (links in order, followed chapter IDs, topic IDs, a nullable home chapter ID), plus a single-row viewer table. Chapters and topics read by `name`, trending topics by `position`. Chapters, topics, my topics and a chapter's trending list are replaced in one transaction each, and clearing the viewer removes only the viewer's own rows.
- Jobs are stored with their topic IDs, an optional sponsor ID, employment type, seniority, responsibilities and company about; saved job IDs have their own table.
- Connections store `memberId`, `connectedAt` and `position`, joined to `member_summaries`, and page by `position`. The viewer's connection code is a single row.
- Notifications store every domain field, page by `createdAt` newest first, and count unread rows. Writes mark one or all as read.
- Each cursor-paged list has a refresh write that replaces its rows and cursor in one transaction, and an append write.
- A talk submission row holds every `TalkSubmission` field plus `synced`, `pendingOp` (`SAVE`, `SUBMIT`, `SAVE_SUBMIT`, `EDIT` or null), `editedAt`, the slot's fields, `idempotencyKey`, the last server-confirmed status, failure columns that rebuild a `DomainError`, and `position`. Topic IDs are stored in order, and panelists are rows with member ID, status, `position` and the `pendingInviteKey` of an unsent invite. Submissions page unsynced rows first, then by `position`. Server writes skip rows whose `synced` is false, and a query returns every unsynced submission with its panelists. Submissions store `ownRole`, and panelist rows store `role` and `expiresAt` (database version 1, no migration).
- `AppPreferences` stores theme (`System`, `Light` or `Dark`; defaults to `System`, and an unknown stored value reads as `System`), home chapter (defaults to `null`), the onboarded member's ID (defaults to `null`) and saved session IDs (cleared on sign-out), with a setter for each and `clear()`, in `android254.preferences_pb`.
- `SecureStorage` (`get`, `put`, `remove` on string keys): on Android, AES-256/GCM ciphertext in `android254.secure.preferences_pb` under the Keystore key `android254.secure`, encrypting the same value differently each time and never storing plaintext, and a tampered value or one encrypted under another key fails to decrypt; on iOS, one Keychain generic-password item per key (service `ke.kotlinke.android254.secure`).
- `localModule` binds the database, each DAO, `AppPreferences` and `SecureStorage`. The app must bind an Android `Context` before loading it, and `Android254Application` does. `App()` relies on Koin already running; only its preview starts a `KoinApplication`.
- `core/local/README.md` lists every public declaration by package and explains how to add an entity.
- iOS builds and tests are not yet verified.

## Data (`core/data`)

- `core/data` is a KMP library (android, iosArm64, iosSimulatorArm64) that depends on `core/domain`, `core/network`, `core/local`, Koin core, coroutines, datetime, serialization and paging, with no feature or `core/ui` dependency. `core/data/README.md` lists every public declaration.
- `SecureTokenStore` writes tokens to `SecureStorage` as JSON under one key and loads them once on `awaitLoaded()`. `clear` removes the key. A stored value that isn't valid JSON reads as signed out and is removed.
- `NetworkError.toDomainError()`: `Unreachable` → `Network`; `Unauthorized`, `Forbidden`, `NotFound` and `Conflict` → the same case; `Validation(field, message)` → `Validation(field, message ?: "")`; `Server` and `Unknown` → `Unknown(message ?: "HTTP <status>")`, or `Unknown(null)` when both are null.
- `ConnectivityMonitor.isOnline` emits the current state on collect, then each change, without repeats. Android is online when the active network has internet capability, iOS when `NWPathMonitor` reports a satisfied path.
- `OfflineFirstEventRepository` emits the cached value first when there is one, then the fresh one after a fetch started on collect. A failed fetch with a cache emits nothing more. With no cache, `observeEvent` and `observeSession` emit the mapped failure, and `observeSessions` emits an empty list. A 404 for a cached event or session deletes it and emits `Failure(NotFound)`. `observeNextEvent` emits the cached next event (the first `Scheduled` one in the chapter's list, by `startsAt`, that ends after now), then the result after `refresh`: `Success(null)` when there is none, or the failure when the refresh fails with nothing cached.
- A session read whose parent event isn't cached makes one extra `getEvent` call and stores the event first. If that call fails, nothing is stored, even though the session fetch succeeded.
- `refresh(chapterId)` fetches every page of the chapter's events before writing anything, then replaces the chapter's full list in one transaction, as the sync does, and stores the listed events' sessions. A failed page leaves the previous list unchanged. It returns the first failure mapped.
- `observeEvents(chapterId, from, to)` emits the chapter's cached events whose start falls on an EAT date from `from` to `to`, both inclusive, by `startsAt` then ID. It reads Room only, emits again when the cache changes, never fails, and emits an empty list when nothing is cached. `FakeEventRepository` uses the same bounds and order.
- `refreshEvent(id)` fetches the event and its sessions and stores both, returning `Success(true)` or the first failure mapped. A 404 on the event deletes the cached event and returns `Failure(NotFound)`; any other failed event fetch leaves the cache unchanged. When only the sessions fetch fails, the fresh event is stored, the cached sessions are kept, and the failure is returned. Guests may call it.
- Attendee previews aren't written, because `EventDto` has no attendee list, so an event's domain `attendees` are `CappedList(emptyList(), goingCount)` until the backend provides a source.
- `OfflineFirstRsvpRepository`: `observeRsvp` emits the cached RSVP (or `NotResponded`) then the fresh one, and never fails. `rsvp` and `cancelRsvp` store the returned RSVP. After `rsvp` the ticket is fetched and stored when the RSVP is Going, and `cancelRsvp` deletes the cached ticket. `observeTicket` emits the cached ticket then the fresh one; a 404 deletes the cache and emits `Failure(NotFound)`.
- `NetworkCheckInRepository`: `checkIn` and `undoLastCheckIn` return `CheckedIn`, `AlreadyCheckedIn` or `NotOnList`. A six-character `[A-Z0-9]` input is sent as `SHORT_CODE` and anything else as `QR_PAYLOAD`, so the check-in UI must uppercase typed codes. `observeSummary` emits the last in-memory summary, then the fresh one, and a successful check-in or undo refetches it. `observeRecentCheckIns` pages from the network, newest first, and a successful check-in or undo invalidates it.
- `write(WriteStrategy.Persistent, …)` pushes first and stores nothing. It retries only `Unreachable` and `Server`, 3 attempts by default, waiting 1 s then 2 s, doubling, capped at 10 s, and never swallows cancellation. It returns `Synced` or `NeedsAttention`, never `Pending`. `rsvp`, `cancelRsvp`, `checkIn` and `undoLastCheckIn` use it, with one `Idempotency-Key` per call, reused on every attempt.
- `write(WriteStrategy.OfflineFirst, …)` runs `localWrite`, then pushes with the same retry rules. `resendWrite` does the same without `localWrite`. They return `Synced`, `Pending` (attempts ran out, row left unsynced) or `NeedsAttention`. `OfflineFirstTalkSubmissionRepository` uses them. Background re-sends go through `ResendRunner` (see Sync and background work).
- `cacheThenFetch` serves single reads: it emits the cached value first when there is one, then fetches once per collection and lets the cache emit the result. A failed fetch with a cache emits nothing more, with no cache it emits the mapped failure, and `Unauthorized` is always emitted.
- `NetworkPagingSource` pages a cursor API with no Room list. A `null` cursor ends the list, and a failure is `LoadResult.Error(DomainException)`.
- `CursorRemoteMediator` refreshes and appends through `remote_keys`, storing each page in one transaction. A `null` cursor, or an append with no stored key, ends pagination without a fetch. A failure is `MediatorResult.Error(DomainException)`, and `Unauthorized` on the first load is an error.
- Real repositories learn that the viewer is a guest from an `Unauthorized` reply, never from the session fake.
- `OfflineFirstMemberRepository`: `observeMe` and `observeMember` use cache-then-fetch and join home chapter, followed chapters and topics from Room; IDs not in Room are left out of the capped lists, whose `totalCount` is the stored ID count. `searchMembers` pages from the network and stores each loaded member. Profile, home chapter, follow and topic writes are Persistent and store the returned member as the viewer.
- `OfflineFirstChapterRepository` and `OfflineFirstTopicRepository` read chapters, topics, my topics and trending topics cache-then-fetch; trending keeps the server's order.
- `OfflineFirstJobRepository`: `observeJobs` pages from the network and stores each loaded job, a featured job maps its embedded sponsor, and `observeJob` uses cache-then-fetch. `observeSavedJobIds` never fails (a guest gets an empty list), `setSaved` changes the saved row after the server confirms, and `refresh` fetches postings and saved IDs, returning `Success` for a guest. The employment-type filter is passed to the network, and `observeJobCount` reads the first page's `totalCount` for the same query and filters (null before it loads or on failure).
- `ConnectionRequestRepositoryImpl` holds received requests in memory (not Room), refetches after each action, and clears them on sign-out, dropping any fetch still in flight. `BlockRepositoryImpl` and `ReportRepositoryImpl` call the network directly.
- `OfflineFirstConnectionRepository`: `observeConnections` pages through `CursorRemoteMediator`, newest first. `observeConnectionState` emits a cached `Connected(since)`, then the fetched state, which stores or deletes the row. `connectByCode` and `removeConnection` are Persistent with one `Idempotency-Key` per call; a new connection goes to the top of the list and a removed one leaves it. `observeMyCode` uses cache-then-fetch, and `resetMyCode` stores the new code.
- `OfflineFirstNotificationRepository`: `observeNotifications` pages through `CursorRemoteMediator`, newest first. Given a category, it filters the cache and keeps loading pages until it finds matches or the list ends. `observeUnreadCount` counts cached unread rows and never fails (a guest gets 0). `markRead` and `markAllRead` update Room after the server confirms, and `refresh` replaces the first page.
- `OfflineFirstTalkSubmissionRepository` reads: `observeMySubmissions` pages through `CursorRemoteMediator`, `observeSubmission` uses cache-then-fetch, topics and panelists are joined from Room, and `sync` comes from the row. `leavePanel` is Persistent and deletes the cached submission on success.
- Talk writes are OfflineFirst. `saveDraft` stores `Draft(lastSavedAt = now)` and pushes: `Synced` with the server's draft, `Pending` when retries run out, or `Failure` with the local draft left `Failed(error)` when rejected. `submit` returns `Failure(Validation(field))` before storing anything when a field is missing (the first in `TalkField` order); otherwise it stores `Submitted(at = now)` with a new key and pushes, sending the draft save first only when an edit is unsaved. A rejected submit restores the last server-confirmed status with `sync = Failed(error)`. `invitePanelist` returns `Failure(Validation)` for a non-panel and `Validation(field = "memberId")` for a member not in `member_summaries`; otherwise it stores a `Pending` invite with its own key and pushes. A rejected invite fails only that invite: its row keeps `sync = Failed(error)` and no key, and the talk stays `Synced` unless its own save or submit was rejected. Re-inviting the member replaces the failed row with a new `Pending` invite. `resendUnsynced()` sends each unsynced talk's pending save or submit first (unless the talk's own change was rejected), then, when the talk has a server-confirmed version and nothing else is queued, its queued invites. Failed invites are never re-sent. `saveChanges` is OfflineFirst like `saveDraft` and queues as `EDIT`; a rejected change keeps the edited talk with `sync = Failed(error)` and the status `Submitted`. `discardChange` returns the server's version `Synced`, or `Pending` while one of the talk's invites is still queued.
- `startSubmission` refreshes the first page of my submissions, then answers from Room: from the cache when the refresh fails, or the mapped failure when nothing is cached. `observeInvitation` fetches on collect with no cache. `respondToInvite` is Persistent: 409 maps to `Validation` and 404 to `NotFound`. Invites carry `role` through the outbox, and an unsent invite's missing `expiresAt` reads as a far-future instant, so it never shows as expired.
- `dataModule` binds `SecureTokenStore` as `TokenStore`, `ConnectivityMonitor` and each real repository by concrete class.
- A ticket and an event's venue loaded once online still emit from new repository instances on the same database when every request fails as unreachable.
- iOS builds and tests are not yet verified.

## Sync and background work

- A repository's sync takes a full snapshot of a chapter's event list. Every page is fetched before anything is written, then the list is stored in server order, with a `null` cursor and a new `lastSyncedAt`, in one transaction. A failed fetch leaves the local data as it was, and the sync reports failure.
- An event the server no longer lists is deleted with its sessions, unless another chapter's list holds it. In that case it only leaves this chapter's list. A successful empty remote list changes nothing.
- Sessions are fetched and stored only for events whose `endsAt` is after now. A failed session fetch makes the sync report failure, keeps the chapter's list, and doesn't stop the other events.
- The chapters synced are the home chapter plus every chapter with a stored remote key, without duplicates. With none, sync does nothing and reports success. One chapter's failure doesn't stop the others, and the sync reports failure.
- Only one sync runs at a time. A sync runs on app start and every 6 hours, and only while a network is available. A failed sync is retried by WorkManager.
- An unsynced write is re-sent while a network is available, at WorkManager's minimum periodic interval. A transient failure leaves the row unsynced for the next run. A permanent failure stops retrying and reaches the feature's `onNeedsAttention`.
- Background work runs only when `BackendConfig.BACKGROUND_WORK_ENABLED` is true. It is Android only, and iOS has no background work.
- The Android app's minimum API level is 26 (Android 8.0), set by `minSdk` in `androidApp/build.gradle.kts`.
- `Android254Application` starts Sentry, then PostHog, then Koin, then background work, once per process and before any activity. `Application.onCreate` doesn't build the HTTP client or repositories.
- The merged manifest has no `SCHEDULE_EXACT_ALARM`.
- `SyncWorker` tracks `sync_started` and `sync_finished` with a `success` property. Neither holds personal data.
- `SyncManager` in `core/domain` has `isSyncing` and `requestSync()`, and every platform has a binding. Without background work, `isSyncing` emits false and `requestSync` does nothing. On Android, `isSyncing` is true while either sync task runs.
- A feature joins the outbox by binding one `Resendable`. `ResendRunner` runs each of them even after one throws. `OfflineFirstTalkSubmissionRepository` is the only `Resendable` bound.
- Only events sync in the background. The member, chapter, topic, job, connection, notification and talk repositories aren't `Syncable`; their reads refresh on collect.
- With the switch off, the library is still initialized, so a task scheduled by an earlier build has a factory.

## Call for Speakers (`feature/talks`)

- `:feature:talks:talks-api` holds `MyTalksKey`, `SubmitTalkKey(submissionId)`, `PanelInviteKey(submissionId)` and `TalkDetailsKey(submissionId)`; `:feature:talks:talks-impl` holds the screens, ViewModels and `talksModule`. Screen names are MyTalks, SubmitTalk, PanelInvite and TalkDetails. Home's Submit a talk shortcut and Profile's My talks link open My talks. `SubmitTalkKey()` starts a new draft, a draft's ID resumes it, and a submitted talk's ID opens Edit talk.
- My talks: a top bar with Back and a note for the call (open, open and offline, or closed). While the call is open, a "Start a new talk" button. Sections Drafts, Submitted and Decided, each shown only when it has rows, decided first once the call has closed. Each row shows an icon tile, a status overline ("DRAFT · SAVED <when>", "SUBMITTED", "ACCEPTED", "NOT SELECTED", with "· SENDING…" while queued, or "· NOT SAVED" / "· NOT SENT" in the error tone when rejected), the title and a supporting line (format and minutes, then what's next: fields left, waiting panelists, ready to submit, edit until the close date, the slot, slot to be confirmed, or reuse it as a new draft). A draft row opens the form; any other row opens Your talk. Loading shows skeleton rows; Empty and Error have their own messages, with Start a new talk and Try again.
- Submit a talk opens with `startSubmission(id)`: Loading, then step 1, or Error with Retry. The steps are The pitch, Content, Experience and Materials; a Panel runs The pitch, Panel speakers, Content and Materials.
- The pitch: an "Open · Closes Wed, 10 Feb" badge from `CallForSpeakers.closesAt`, a title (max 65, with a counter), format cards with their minutes, and for a returning speaker a note titled "Welcome back, <first name>" ("speaker" when signed out). Content: the abstract (max 600), 1 to 3 takeaways, level (Filter chips) and 1 to 3 topics. At Expanded width the topics move to step 1 as "Tracks" with a Blind review note. Once 3 topics are picked, the other chips are disabled and TalkBack reads "Maximum 3 tracks selected". Experience: "Not yet" or "Yes, I have", which reveals the optional where-and-when field. Materials: "Slide deck link" and "Demo repo", each an `http(s)` URL typed on the URL keyboard with autocorrect off; a resumed draft puts each link back in its own field.
- Continue validates the step's fields, saves the draft and advances; Back goes to the previous step and leaves from step 1. Save draft shows "Draft saved"; a failed save keeps the edits and shows an error toast. The last step's primary action is Submit.
- Submit: `Validation(field)` jumps to that field's step with its error. Success shows "Talk submitted" (or "Talk submitted. We'll send it when you're back online." when queued) and replaces the form with Your talk, so Back returns to My talks. Any other failure shows "Submit failed" and stays.
- Steps slide in the direction of travel while the bars stay still, the progress bar animates, and the experience field expands and collapses. All of it snaps with reduce motion.
- Panel speakers lists the submitter (name, "You · <role>" and a role picker) and each invite with role and status: Invited, Accepted, Declined, Expired, Sending…, or Invite failed with Retry. Continue is blocked with the rule's message until the panel rule holds. The invite sheet searches members and starts with an empty search each time it opens; each result shows its status above the name, and a row tap invites with the chosen role ("Invite <name> as <role>" in TalkBack). At most 4 invites are active.
- Your talk (Talk details): a status badge, the title and a "FORMAT · MINUTES · LEVEL" line, a note and actions for the state: Submitted with the call open ("Edit talk"), Submitted after the call closes (no actions), a rejected change ("Discard change" and "Fix and resend"), queued ("Sending…"), Accepted without a slot ("Share the news"), Accepted with a slot (a "Your session" card, "Share the news" and "View session", which opens the event), and Not selected ("Reuse as a new draft"). Then Abstract, Topics, a "Where your talk is" timeline (Submitted, Open for edits or Call closed, In review, Decision, On the programme), Outline (the takeaways, numbered), Panel speakers and Resources. Empty sections are hidden. The Submitted step shows the date without a year.
- Edit talk is the form opened on a submitted talk while the call is open: top bar "Edit talk", a "Submitted · Edit until Wed, 10 Feb" badge, step 1 "Update your pitch", Cancel on step 1, Back on later steps, and "Save changes" on the last step. Nothing is saved as a draft along the way. Save changes jumps to a missing field's step, or replaces the form with Your talk and shows "Changes saved. Reviewers see the new version." (queued too); any other failure shows "Save failed". Leaving from step 1 with unsaved edits asks "Discard your changes?" with Keep editing and Discard. Opening it after the call has closed shows Your talk instead.
- Panel invite shows "Panel invite · Expires in N days", who invited, the talk, the speakers, and Decline / Accept invite. Accepted offers Leave panel, behind a confirm dialog, which goes back to the previous screen with "You left the panel" (also when the panel is known only through the invitation). Declined and Expired have no actions. Answering needs a connection; a failure shows an error toast and keeps the buttons.
- Every talks screen follows the Medium (600), Expanded (840) and Foldable (673) frames, keeps its bottom bar visible at 200% font, and has previews for each state at phone and wide sizes.
- Analytics: `talk_draft_saved`, `talk_submitted` (`format`), `panelist_invited` (`role`, `result`) and `panel_invite_answered` (`accepted`).

## Community (`feature/community`)

- Tapping Community shows `CommunityRoute`: the app logo and "Community" in the top bar (no navigation icon), a `TabRow`, then the selected tab's content. The selected tab survives rotation and process death.
- The tabs are every `CommunityTab` in Koin, sorted by `order`, with ties kept in input order: Jobs (10), then People (20), contributed by `feature/jobs` and `feature/people`.
- From 600dp, Community is the list pane of a list-detail scene. With nothing open, the detail pane shows a centred placeholder whose copy follows the selected tab ("Pick a role" on Jobs, "Pick a member" on People).
- `community-api` holds `CommunityTabOrder` (`JOBS` 10, `PEOPLE` 20) and `OpenCommunityTab`. Calling it with an order selects that tab the next time Community shows; an order no tab has changes nothing.

## Events (`feature/events`)

- The Events tab shows the home chapter's events, or Nairobi's for a guest, as a calendar, in week or month mode, above a list of the selected day's events filtered by Upcoming (`endsAt` at or after now) or Past.
- The screen observes one window from Room: the first day of the month before the selected date's month to the last day of the month after it. The window is the same in both modes and changes only with the selected month. Selecting a date, moving a week or month and switching mode never call the network.
- `refresh(chapterId)` runs when the home chapter arrives or changes, and on Retry. Skeletons show while a refresh runs and the window has no events. An offline note shows when the last refresh failed and the window has events. The error state shows when the home chapter failed to load, or the refresh failed and the window has no events. A changed home chapter replaces the window's events.
- A day shows the round dot only when it has an event matching the filter, and the square workshop mark only when one of those events has a Workshop session. The "You're RSVP'd" badge and the workshop mark are worked out only for the window's events and update when RSVPs or sessions change.
- Under Upcoming, the tab opens on today when today has an event that hasn't ended, otherwise on the window's next date with one, otherwise on today. It picks once per home chapter, after the window holds an upcoming event or the refresh settles. A date the user picks or moves to is never overridden, and switching filters doesn't move it.
- The day heading's overline is `<lead-up> · <count>`: "TODAY", "TOMORROW", "IN N DAYS" (2 to 7 days ahead), or "NEXT UP" (more than 7 days ahead and the first later date with a matching event). Any other date shows only the count, which is singular-aware ("1 EVENT").
- On today under Upcoming, the day's first event shows as `EventCardFeatured`:
  - "MEETUP" or "WORKSHOP" (by Workshop session) with the EAT time range;
  - the venue and "Doors <time>", or "Online";
  - "You're RSVP'd" when going, which on any card for an event that has ended (`endsAt` is past) reads "You RSVP’d" (a cancelled event keeps its badge);
  - up to three attendees with "+N going";
  - "N SESSIONS".
  Its action is "Show my ticket" when going to an in-person event, which opens the ticket, otherwise "View event & sessions", which opens event detail. The card itself opens event detail, and the rest of the day stays compact.

  An organiser (`Member.isOrganiser`) is never shown an RSVP or a ticket in the Events list: the badge is "You're organising" (also on the compact cards of events that aren't cancelled; on a card for an event that has ended (`endsAt` is past) it reads "You organised", while cancelled events keep their badges), and the action is "Open check-in scanner" from the start of the event's day until it ends, opening the scanner, otherwise "View event & sessions". This applies only while check-in is available (`CheckInAvailability`), which today means demo mode; otherwise an organiser sees the list as a member does.
- Calendar day numbers stay on one line, shrinking to fit their 48dp circle at large font sizes.
- When the selected day has no event matching the filter, the empty message shows, offline too (below the offline note). When the window has a later matching date, it has a "Go to <day>" action that selects that date; otherwise there is no action.
- Both "Add to calendar" buttons on event detail add the event through `CalendarService`. One is under the RSVP. The other is the confirmation sheet's primary action, which then closes the sheet. A failure shows "Couldn’t open your calendar."
- Event detail's badge shows the first that applies: "Event cancelled", "You’re RSVP’d", "You’re on the waitlist", "Full · Waitlist open", "Few seats left · Free entry", "RSVP open · Free entry". The seats-left tile is Warning with few seats left, Error at 0 and Neutral otherwise, using `seatStatus(event)`. A full event's action is a tonal "Join the waitlist" instead of "RSVP for free", and the server decides whether the result is going or waitlisted. Once an event has ended (`endsAt` is past) and isn't cancelled, the badge is the first of "You organised", "You RSVP’d", "You were on the waitlist" or "Event ended" (the last two Neutral), there are no actions, progress or error messages for anyone, the "Going" tile reads "RSVP’d", the seats-left tile is hidden, "Doors open at" reads "Doors opened at", RSVP and cancel events are ignored, an open cancel dialog closes and no promotion toast is sent. The state updates when the event is next worked out or an action is tapped, not on a timer.
- For an organiser, whatever their RSVP status, the badge is "You’re organising" ("Event cancelled" still wins) and the only action is "Add to calendar" (none when cancelled): no Show my ticket (their ticket is on Home only), RSVP, cancel, waitlist or RSVP messages (an ended event, above, has no actions at all). RSVP and cancel events are ignored. The role updates live. This applies only while check-in is available (`CheckInAvailability`), which today means demo mode; otherwise an organiser sees event detail as a member does.
- When going, event detail shows a filled "Show my ticket", which opens the ticket, above a tonal "Add to calendar". When waitlisted, it shows "Add to calendar" and no ticket button, and the cancel dialog says "You’ll lose your place on the waitlist."
- When the viewer's RSVP goes from waitlisted to going, event detail shows one Celebrate toast, "A seat opened up. You’re in!", with "View ticket", which opens the ticket. It doesn't show for a normal RSVP, one already going when first read, or while a write is pending.
- Pulling down on event detail stretches the page like a rubber band: the content follows the finger with growing resistance, a spinner shows in the gap above it, and the page springs back when the refresh ends. Pull-to-refresh on event detail refreshes only that event and its sessions (`refreshEvent`) and the viewer's RSVP, within 3 seconds. A failure or timeout keeps the shown event and shows the "couldn't refresh" toast once, as an effect. When the event was deleted on the server, the screen shows the same error state as opening a missing event, with no toast.
- Tapping an agenda card on event detail opens its session (`SessionDetailKey`). Breaks don't open.
- "Your ticket" (`TicketKey(eventId)` in `events-api`, screen name Ticket, kept through process death) has Back and a card:
  - "YOUR TICKET · TODAY" on the event day, else "YOUR TICKET · SAT 23 JAN";
  - the QR code of the ticket's payload, the attendee's name, and one line "<event title> · <EAT day, time>" (e.g. "January Android254 & Kotlin Meetup · Sun 24 Jan, 9:30 AM") that wraps when it doesn't fit;
  - "FREE ENTRY · <entry type> · #<short code>", where the entry type is General admission, Speaker, Organiser, Sponsor or Volunteer.
- Under the ticket card, a neutral note reads "Screen brightness is turned up while this is open. Works offline." While the ticket shows, `FullScreenBrightness()` keeps the display at full brightness. Loading, no-ticket and error states leave it alone.
- Ticket states:
  - **Loading:** a skeleton until both the ticket and its event are read.
  - **No ticket:** "Your ticket isn’t ready yet", "We’ll show it here once it’s issued." and Try again.
  - **Error:** with nothing cached, "Couldn’t load your ticket", "Check your connection and try again." and Try again.
  - A ticket on screen stays when a refresh fails, and goes only when the server says there is none.
- Offline, the ticket's note becomes "You’re offline, and that’s fine" with "This ticket was saved when you RSVP’d. The door scanner checks it without your phone needing a connection." and a check icon. It goes back when the connection returns, and the ticket stays on screen.
- `GET /v1/events/{eventId}/ticket` is still pending on the backend, so real members see "Your ticket isn’t ready yet" until it's served. The full ticket works on fakes.
- Session detail's badge reads "Starts <time>", "Live now" or "Ended", plus the room when known, and changes while the screen is open. A cancelled event always shows "Event cancelled".
- Session detail's meta line shows the session's number (breaks aren't counted), EAT time range and length. Topic chips aren't tappable.
- Session detail shows speakers, the description, takeaways and resources, and hides empty sections. A speaker who is a member opens their profile. A ready resource opens in the browser; one that isn't ready can't be tapped.
- Session detail's bookmark saves the session on the device, for guests too. A failed save shows "Couldn’t save this session. Try again." and keeps the old state.
- Sharing a session sends its title, date, start time and room as text, with no link.
- A session that can't be read shows "Couldn’t load this session" with Try again. A failed refresh keeps cached content.
- Switching between week and month animates (Material 3 medium duration, emphasized decelerate; snaps under reduce motion): the selected week slides between the top row and its row in the month while the other rows are revealed or hidden around it. In week mode the hidden rows can't be tapped and aren't in the accessibility tree. Each day reads as a radio button with its date, today, event count and selected state.
- Moving a month keeps the day where it can and clamps it to the month's last day (31 Jan 2027 → 28 Feb 2027; 31 Jan 2028 → 29 Feb 2028).
- `CalendarPanel`, `CalendarGrid` and the day list take only the fields they use. Weekday letters, accessibility labels, "You're RSVP'd" and "Online" come from `Android254Strings`. The day list is a `LazyColumn` whose scroll resets when the date or filter changes, and event times use `events-impl`'s shared EAT formatting.

## Home (`feature/home`)

- `:feature:home:home-api` holds `HomeKey`, Home's tab root; `:feature:home:home-impl` holds the screen, `HomeViewModel` and `homeModule`. The screen name is Home.
- The top bar shows the logo, "Android254" (`LogoTopBar`) and the notifications bell, with no menu.
- The chapter is the member's home chapter, or Nairobi for a guest or a member with none (the first chapter by name when Nairobi isn't listed). Home and Events share this rule (`observeShownChapter`). Its name shows as the overline ("NAIROBI CHAPTER ⌄"). The overline is a button that opens the Chapters sheet. TalkBack reads it as "Change chapter, Nairobi chapter".
- Chapters sheet (`HomeChapterSheet`):
  - **Your home chapter** lists the city chapters by name as `RadioListItem`s ("1,240 members · Next meetup Sat 24 Jan", or "Next meetup TBC" from each chapter's `observeNextEvent`), with the home chapter selected. Picking one calls `setHomeChapter`, and Home moves to it.
  - **Also follow** lists every other chapter with "N members" and an Outlined Follow or Tonal ✓ Following button (`followChapter` / `unfollowChapter`).
  - A footer explains the difference: "Home shows your home chapter. Events from chapters you follow appear in Events → My chapters."
  - A failed change shows "Couldn’t update your chapters. Try again." and keeps the old choice. Guests always get it, because the backend needs a member.
  - With one city chapter, the sheet shows only that chapter, "<name> is our only chapter for now. More are in the works." and "Start a chapter in your city ↗". The link opens `START_CHAPTER_URL`, a prefilled GitHub new-issue form.
  - The sheet's chapter data is observed only while the sheet is open.
- The greeting is "Good morning", "Good afternoon" (from 12:00) or "Good evening" (from 17:00) in local time, followed by the member's first name when there is one. The time of day, the "Closes 10 Feb" label and event-day mode are read again from the clock each time Home is shown or the app returns to it, so a clock that jumped (or a phone that slept) is picked up.
- Your next meetup comes from `observeNextEvent` as an `EventCardFeatured`: "UPCOMING MEETUP · JAN 23, 2027", the venue (or Online) and time in EAT, "You’re RSVP’d" when going or "Waitlist #n" when waitlisted, up to three attendee avatars with "+N going", and "N SESSIONS". The card and View event & sessions open Events until it has a detail key. All events opens Events. The section is hidden when there is no next meetup. When the meetup ends while Home is open and event-day mode doesn't apply, Home reads the next meetup again: the card stays until the answer, then shows the following meetup, or the empty state when there is none. An ended meetup has no opening session.
- Shortcuts: Jobs ("N open roles" from `observeJobCount`) opens Community on Jobs; People opens Community on People; Quick connect ("Scan a code") opens Community; Submit a talk ("Closes 10 Feb" until `CallForSpeakers.closesAt`) opens My talks. Two columns below 840dp, one column beside the meetup from 840dp.
- From 840dp, the meetup's earliest session shows under it as Opening session.
- Trending topics are the chapter's `observeTrending` list as Topic chips with counts, hidden when empty.
- A failed chapter or next-meetup read with nothing to show sets `failed`; Try again reloads the feed.
- States (`HomeStates.kt`):
  - **Loading**, while `loading` with no chapter or meetup shown yet: a skeleton meetup card and three `SkeletonListItem`s, with no header.
  - **Error**, when `failed` with no meetup to show: a centred `StateMessage(Error)` "Couldn’t load your home feed", "Check your connection and try again. Your RSVPs are saved on this device." and Try again.
  - **Empty**, when loaded with no next meetup: "Your next meetup" with All events, then `StateMessage(Empty)` "No meetup on your calendar yet", "RSVP to the next Android254 meetup and it’ll show up here." and Browse events, which opens Events.
- A member who joined in the last 7 days (`joinedOn`, in EAT) is greeted "Karibu, <name>" with "Welcome to Android254. Start by RSVPing to a meetup or following a few topics."
- At 200% font the meetup card's overline, venue and sessions label wrap rather than truncate.
- Event-day mode applies when Home's next meetup is in person, the member's RSVP is Going and `isEventDay(event, now)` is true. It starts and ends by itself while Home is open, and is worked out again when Home is shown or the app returns to it, including after the clock moved backwards. It ends at midnight EAT after the meetup's end date, not when the meetup ends. From the meetup's `endsAt` the ticket card is hidden, for members and organisers, the header's overline reads "TODAY · MEETUP ENDED", the greeting stays, and the offline note doesn't mention the ticket. In this mode Home shows only the event-day sections, with no chapter switcher, shortcuts or trending topics. Otherwise Home is unchanged.
- An organiser gets event-day mode on the event day whatever their RSVP. Above the ticket card (the same compact one members get, opening the ticket; none when there is no ticket) is the check-in card (before doors, open, closed; checked-in count from `observeSummary`, expected from the attendee count), whose button opens the scanner. On other days the meetup card shows "You’re organising" instead of the going or waitlisted badge. This applies only while check-in is available (`CheckInAvailability`), which today means demo mode; otherwise an organiser sees Home as a member does.
- Event-day sections, 16dp apart, in two columns from 840dp:
  - **Header:** "TODAY · DOORS OPEN 8:30 AM" and "It’s meetup day, <first name>" ("It’s meetup day" without a name).
  - **Ticket card:** "YOUR TICKET · TODAY", the attendee, "Free entry · Show at the door" and the QR code. It opens the ticket and is hidden without a ticket.
  - **Now and next:** the overline is the ticket's hall and floor, left out when both are null; "See all" opens event detail. The rows are the session on now ("NOW · 09:15 – 09:45 AM") and the next to start ("NEXT · 09:45 AM"), each with its title, its speakers and, for next, its length. They change as sessions start and end. A session row opens the session; breaks don't open. A missing row is left out, and the section goes when both are.
  - **At the venue:** the overline is the venue's name. The Wi-Fi row ("Wi-Fi: <network>", "Password <password>") has Copy, read as "Copy Wi-Fi password", and is hidden without Wi-Fi details. The directions row shows the address and opens the map when there is one.
  - **Today’s host:** a `SponsorRow` with "HOSTED BY" for the event's Host sponsor, opening its website, or event detail without one. Hidden without a host.
- Copy puts the Wi-Fi password on the clipboard flagged sensitive and shows "Wi-Fi password copied". A failure shows "Couldn’t copy the Wi-Fi password."
- Offline in event-day mode, a neutral note with a warning icon tops Home: "You’re offline. Your ticket and venue details still work. Times may be out of date." It goes when the connection returns. Home outside event-day mode shows no note.

## Jobs (`feature/jobs`)

- `:feature:jobs:jobs-api` holds `JobDetailKey(jobId)`, and `:feature:jobs:jobs-impl` holds the board, detail, their ViewModels, `JobsCommunityTab` and `jobsModule`. Jobs reads `OfflineFirstJobRepository`, or `FakeJobRepository` in demo mode.
- Board: a `SearchField` ("Search roles or skills", a 300ms debounce, and a Filters toggle that shows the applied count and scrolls the chips into view), then Filter chips for Full-time, Part-time, Contract, Internship, Remote, Hybrid and On-site. Chips apply at once. In touch mode, the search field takes focus only from a tap, never on its own, and Clear search and filters drops its focus.
- For your topics, for a member with topics only: an overline of their topics, "For your topics" with See all (which adds the topics to the filters), and the first two matching jobs. With no match, it shows "No matches this week" and Update topics, which selects Profile.
- Full list: "KENYA & REMOTE", then "<n> open roles" ("Open roles" while the count is unknown), and the jobs in repository order. At most the first two featured jobs carry "Featured · Community sponsor" and the Verified check. A Community hiring `PromoCard` after the third job opens `POST_A_ROLE_URL` from Post a role.
- Cards: the company line "<company> · <location>, <work mode>"; tags for the work mode ("Remote OK", highlighted, when Remote), the employment type and the first topic; the salary "<CUR> <min>K – <max>K / MO", or "COMPETITIVE" with no range; the posted age "<n>H AGO", "TODAY", "<n>D AGO" or "<n>W AGO"; and initials from the company name.
- Board states: Loading (skeleton cards), No results ("No <type> roles match “<query>”" when exactly one employment type is selected, "No roles match “<query>”", or "No roles match these filters", with Clear search and filters), Error ("Couldn't load roles", Try again) and Offline.
- Saving: the card's bookmark and detail's Save call `setSaved`. A guest gets "Sign in to save jobs" and a failure "Couldn't save the job. Try again.", and neither changes the saved state.
- Detail: "Job details" with Back at every width and no Share; the logo, title, company line (with the Verified check when featured), tags (work mode, employment type, seniority) and a Mono meta line ("<salary> · POSTED <age>"); then About the role, What you'll do, Stack, About <company> and, for a featured job, the sponsor row, each hidden when empty. A bottom bar has Save or Saved, and Apply on company site, which opens `applyUrl`. Loading and Error ("Couldn't load this role", Try again) states.
- Closed (`jobStatus` is `Closed`): the meta line reads "CLOSED <d MMM>" ("CLOSED" with no `closesAt`), an "Applications closed" note offers Browse similar roles, which goes back to the board filtered by the job's topics, and the Apply button is disabled and reads "Applications closed". Save still works.
- Layout: below 600dp, detail opens as a single pane and the logo and title move across in a shared-element transition. From 600dp, it opens beside the board.
- Analytics: `job_opened` (once, when the job first loads), `job_saved`, `job_unsaved` and `job_apply_tapped`, each with `job_id` and `featured`, and `job_post_role_tapped`.

## Notifications (`feature/notifications`)

- `notifications-api` holds `NotificationsKey` and `NotificationDestinations`, which says which screen a notification's target opens. `shared` implements it. `notifications-impl` holds the inbox, its ViewModel and `notificationsModule`.
- The bell on Home, Events and Profile opens the inbox. It shows a red dot while the member has anything unread, and TalkBack reads it as "New notifications". A guest never sees the dot. The first page refreshes when the app opens or returns to the foreground, and when a guest becomes a member.
- The inbox groups notifications into Today, Earlier this week (the 6 days before today) and Earlier, in Nairobi time. A group with no items has no heading. Unread items are tinted, with a dot after their age.
- The filters are All, Events, Talks and Mentors. "<n> NEW" and Mark all read show only under All, on the first group, while anything is unread.
- Tapping an item opens its event, session, talk, job or member profile, and marks it as read. Back returns to the inbox. Offline it still opens, and stays unread with no message. An item with nowhere to go is only marked as read, and does nothing once it's read.
- A failed Mark all read changes nothing and says so. Pulling down refreshes the list, and a failed pull with items on screen says so.
- States: Loading (5 skeleton rows), "You’re all caught up", an empty message for each filter, and an error with Try again. Saved items show while offline.
- A guest sees "Sign in to see your notifications" and a button to Profile, where they sign in.

## Onboarding (`feature/onboarding`)

- Analytics, each with `variant` `B`:
  - Sign-in: `sign_in_started`, `sign_in_succeeded` and `sign_in_failed`, each with `provider` (`github`), and `guest_continued`.
  - Steps:
    - `onboarding_viewed` (`step`: `chapter`, `stack`, `architecture` or `emerging`) each time a step shows
    - `onboarding_skipped` (`step`) on Skip for now
    - `interest_selected` (`topic`, the topic ID) when a topic is ticked; unticking isn't tracked
    - `onboarding_completed` (`topics`, the number saved, and `signed_in`) once Go to Home succeeds

## People (`feature/people`)

- `people-api` holds `MemberProfileKey(memberId)`, a `DetailPaneKey`; `people-impl` holds Developer network, Member profile, their ViewModels, `PeopleCommunityTab` (order 20) and `peopleModule`. `people-api` also holds `ConnectionRequestsKey`. People reads the real `MemberRepository`, `ConnectionRepository`, `ConnectionRequestRepository`, `BlockRepository` and `ReportRepository` (fakes in demo mode), all served by the backend.
- Developer network: a `SearchField` ("Search by skill or name", 300ms debounce, clear), then single-select chips Everyone, Mentors (tag `mentor`), Speakers (tag `speaker`) and Open to work, from one `PeopleFilter` list.
- With an empty query and Everyone: the "Your network" card ("<n> connections · <m> shared topics", the first 6 avatars, Show map / Hide map), or for no connections the "Your network map starts here" note; then People you should meet (a row of `MemberCard`s, hidden with no suggestions; new members see "MATCHED TO YOUR ONBOARDING TOPICS" / "Start with these people"). With a query or filter, only the Members list shows.
- The map puts the viewer's avatar at the centre with up to 8 connections around it. Line weight follows shared topics (1 to 6+), dashed lines join connections who know each other, and a legend explains both. Nodes, then links, then the legend reveal in turn; reduce motion shows them at once. TalkBack reads one summary, "Network map: <n> connections".
- Members: "SORTED BY SHARED TOPICS" / "Members", one row per member with an overline of "OPEN TO WORK", the tag labels and "<n> SHARED", joined with " · ". A row opens the profile.
- States: Loading (skeletons), No results (with Clear search, which also resets the filter), filter-only No results, Error (Try again), Offline and guest.
- Member profile: "Member" with Back and Share ("<name> on Android254: <PROFILE_BASE_URL>/<id>"), the header with tag badge and link chips, Connect, Requested or Connected, "In common" topics, Talks (a row opens its session), and for a member who accepts mentees the mentorship note and Request mentorship (hidden on your own profile). Connected asks "Remove connection?" before removing. Connect opens "Connect with <name>" (topics in common, a note with a 200 counter; Send failed keeps the note with Try again), then shows Requested, which offers "Withdraw request?". Toasts: sent (with Undo), withdrawn, connected, ignored (with Undo). A received request shows a card with Ignore and Accept. A ⋮ menu (Report, Block <name>) appears on other members' profiles, and its items do nothing yet. Loading and Error states. Guest and failure toasts leave the state unchanged.
- Connection requests (`ConnectionRequestsKey`): received requests newest first, each with Accept (toast with View), Ignore (toast with Undo) and a ⋮ menu with Report (reason sheet) and Block (confirm). Empty, loading and error states, and a "Sent requests · N pending" row that doesn't open anything yet (#271). Opened from a "N connection requests" banner on People.
- Connect on a suggestion card opens the same sheet; the card then reads Requested.
- Layout: below 600dp the profile opens as a single pane; from 600dp it opens beside the list with the member's row highlighted.
- Analytics: `member_profile_opened`, `connection_request_sent`, `connection_request_withdrawn`, `connection_request_accepted`, `connection_request_ignored`, `connection_removed`, `mentorship_requested` (`result`), `member_profile_shared`, each with `member_id`, and `people_filter_selected` (`filter`).

## Screenshots (Maestro)

- `.maestro/` holds one flow per journey for `ke.kotlinke.android254`, each starting from a fresh launch: `submit-talk` (8 shots, from the returning speaker's draft through Your talk), `my-talks` (3: My talks, Your talk for a submitted talk and Edit talk step 1, then Start a new talk and Back, and the My talks link on Profile), `panel-talk` (6: panel speakers, the panel rule, the invite sheet, a moderator and two panelists), `panel-invite` (4: pending, accepted, leave confirm, left), `jobs` (6: the board, the Full-time chip, a search with no results, a saved card, a job detail and the closed job's detail), `event-waitlist` (4: few seats, full, waitlisted, promoted), `session-detail` (2: the top and the resources) and `people` (the default network, the map expanded, a search with no results, a profile not connected, the remove-connection dialog and a profile connected). In list-detail, `jobs` scrolls the board by swiping on the left of the screen. Shots are named in order (`01-pitch`…) and taken after asserting the state's key text.
- Subflows: `launch-home`, `open-call-for-speakers` (Home's Submit a talk, then the returning speaker's draft in My talks), `open-jobs` (Community, then Jobs), `clear-field` (tap the field, cursor to the end, erase) and `type-in-field` (clear, type, hide the keyboard).
- `launch-home` clears state and launches with the argument `demo: true`. In a debug build that turns on demo mode (`enableDemoMode()` in `shared/src/demo/`): auth, onboarding, members, chapters, topics, jobs, connections and talk submissions use their fakes, so the app opens on Home signed in as `Fixtures.me` with onboarding done, offline and without creating Supabase users. A release build ignores the argument. Adding `eventDay: true` picks the debug menu's "Check-in open" event day, so demo mode's clock starts at 9:20 AM EAT on 23 January 2027 and keeps ticking, and Home opens in event-day mode with the opening talk on now; without it the clock is the system clock. `onboarding` still signs in for real.
- `scripts/screenshots.sh -d <serial> [--flow]… [--theme light|dark]… [--font 1.0|2.0]… [--out <dir>] [--dry-run] [--help]` runs every flow × theme × font (16 runs by default) into `<out>/<flow>/<theme>-<font>/`, with Maestro logs and `FAILED-*.png` shots under `<out>/logs/` and the run folder. The default `<out>` is `build/screenshots/<timestamp>/`.
- Before running it checks for `adb`, `maestro`, the device and the installed app. It saves night mode, font scale, animation scales, stay-awake and Do Not Disturb, sets them per run (animations 0, stay-awake on, DND on), wakes the screen and closes the notification shade before each flow, and restores everything on exit, failure or Ctrl-C. It prints passed and failed runs and exits non-zero on any failure. `--dry-run` touches no device.
- `docs/screenshots.md` covers installing Maestro and Oh My Android, running the script, and adding a flow; `CONTRIBUTING.md` links it for PR screenshots.

## Maestro feature tests

- `.maestro/tests/people/` holds one assertion-only test per People behaviour (no screenshots): `search`, `filters`, `network-map`, `suggestion-connect`, `profile-connect-remove`, `mentorship` and `profile-navigation`. Each starts from a fresh launch through the `open-people` subflow and uses the visible English copy and `core/testing` fixture names. They work at single pane and at 600dp and wider.
- Run them all with `maestro test .maestro/tests`, or one with `maestro test .maestro/tests/people/search.yaml`. `.maestro/tests/config.yaml` picks up `people/*.yaml`; the top-level `.maestro/config.yaml` still runs only `flows/*.yaml`, so `scripts/screenshots.sh` never runs them.
- They aren't in CI and need a device or emulator with the app installed. The `open-member` subflow scrolls the directory to a member and taps it.

## Crash reporting

- Debug builds report environment `development` and release builds `production`. The release string is `ke.kotlinke.android254@<versionName>+<versionCode>`. Traces are sampled at 1.0 in development and 0.2 in production.
- `scripts/sentry-release-android.sh prepare` writes the UUID derived from the Play bundle's `mapping.txt` to the gitignored asset `androidApp/assets/sentry-debug-meta.properties` (key `io.sentry.ProguardUuids`). It needs no token.
- `scripts/sentry-release-android.sh upload` checks that the asset's UUID matches the mapping, then uploads the mapping with `sentry-cli upload-proguard`. It fails with a one-line message if the asset, mapping, `sentry-cli` or `SENTRY_AUTH_TOKEN` is missing or the UUIDs differ, and it never prints the token.
- With no argument, the script checks for `sentry-cli` and the token, builds the release AAB, runs `prepare`, rebuilds the AAB, then runs `upload`.
- The release AAB is R8-minified and carries the UUID asset. Its mapping is the one uploaded; the release APK's mapping is not used.
- After an upload, an error from a release build shows deobfuscated class and method names in Sentry.
- A throwing toast action is reported to Sentry through `ToastProvider(onActionError = ::reportError)` in `App()`.
- iOS starts Sentry the same way, but its build and reporting are not yet verified.
- No auth token is committed, logged or written to tracked files.

## Analytics

- `core/domain` exposes `Analytics` with `track(event, properties)` and `screen(name, properties)`; properties are a `Map<String, Any>` that defaults to empty. `core/domain` stays free of PostHog and Koin.
- `appModule` binds `NoOpAnalytics`. Android overrides it with `PostHogAnalytics` only when PostHog was set up; tests can swap in `RecordingAnalytics` (`shared/test`), which records every call in order.
- On Android, PostHog (posthog-android) is set up once at app start, after Sentry and before Koin, sending to `https://us.i.posthog.com`. Every event carries `environment`: `development` for debug builds and `production` for release.
- No person profiles are created before sign-in (`IDENTIFIED_ONLY`), and no names, emails or free-text input go into event properties.
- When the destination visible in the shell changes, `Analytics.screen` is called once with its stable screen name (Home, Events, Community, Profile, …; unnamed feature keys report `Unknown`). The same name twice in a row is tracked once. The SDK's automatic screen views are off; lifecycle events stay on.
- The key comes from `POSTHOG_API_KEY` at build time. `scripts/posthog-key.sh` writes it to the gitignored `androidApp/assets/posthog.properties`, or deletes the file when the variable is unset. Without the key nothing is set up and nothing is sent. The key is never committed, printed or logged.
- The release workflow fails if the `POSTHOG_API_KEY` secret is missing.
- iOS keeps `NoOpAnalytics` until posthog-ios is wired in a later phase.


- The app mark is the Kotlin-gradient K on a `#2F3037` tile, used as a community mark under JetBrains' Kotlin brand guidelines. `docs/brand.md` holds the guidelines, and `docs/decisions.md` records the decision.
- `docs/assets/brand/` holds the README cover, the logo tile, the light and dark lockups, the Play feature graphic and the share image. All are exported from Figma, and each is under 1 MB.
- Android: an adaptive launcher icon with a `#2F3037` background, the gradient K foreground inside the safe zone, and a monochrome layer for themed icons. The legacy mipmaps show the same art.
- iOS: the app icon is the 1024×1024 store icon: square, full-bleed `#2F3037`, with no alpha.
