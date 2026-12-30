# core/platform

`core/platform` holds the platform services that features need but that plain Compose can't provide: image loading, QR
codes and scanning, the photo picker, the camera permission hook, vibration, and push token registration. It's a Kotlin Multiplatform library for
android, iosArm64 and iosSimulatorArm64.

It depends on `core/domain`, `core/ui`, Compose, Koin and kotlinx-coroutines. Features may depend on `core/platform`;
`core/ui` never does, because `core/platform` depends on it (see `docs/architecture.md`).

## Koin

`platformModule` (in `ke.kotlinke.android254.core.platform.di`) holds the module's bindings. `appModule` includes `platformModule()`.

## Images

`newImageLoader(context: PlatformContext): ImageLoader` builds the app-wide Coil loader. It has a memory cache (Coil's
default size), a 50 MB disk cache (`IMAGE_DISK_CACHE_BYTES`) in `image_cache` under the platform cache directory, and
Ktor 3 for network fetches. `App()` installs it as Coil's singleton with `setSingletonImageLoaderFactory`, so
Avatar, sponsor logos and any other Coil image in the app share one cache.

`RemoteImage(url: String?, contentDescription: String?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop)`
shows a remote image through `SubcomposeAsyncImage`.

- **Use when** a feature shows a photo or image from a URL that isn't a person's avatar (use `Avatar` in `core/ui`) or a
  sponsor logo (use the logo tile in `core/ui`).
- **Don't use when** the image is a person (`Avatar`) or a logo (`core/ui`), or the image is already on the device.
- **States:** a `Skeleton` from `core/ui` while it loads; the image once loaded, fading in over `DURATION_SHORT_MILLIS`
  with no fade under reduce motion; and a neutral `surfaceVariant` plate when `url` is null or the load fails. The plate
  has no glyph yet, because Figma has no image icon; the glyph is pending a Figma icon, so none is added to `core/ui`.
- **Previews:** `RemoteImagePreview` takes a `RemoteImageState` (`Loading`, `Loaded`, `Error`, `NoUrl`) through
  `RemoteImagePreviewProvider`, using Coil's preview handler. It is wrapped in `ComponentPreviewWrapper` and annotated
  with `@Android254ComponentPreviews`.

## QR

`QrCode(payload: String, contentDescription: String, modifier: Modifier = Modifier)` draws a scannable QR code for `payload`
with qrose, filling `modifier`'s size. Error correction is level M. Dark modules are `Android254Theme.extendedColors.qrModule`
(black in both themes), so the code scans in Dark mode too.

- **Plate:** `QrCode` has no plate. The caller supplies the white plate, and that plate is the quiet zone. `TicketCard`
  and `TicketCardCompact` in `core/ui` already put their QR on `qrPlate` with the Figma padding, so pass the code into
  their `qr` slot.
- **Content description:** say what the code is, for example "Your Android254 member code". TalkBack reads it. In
  `TicketCardCompact` the row merges its children, so the description joins the row's label; in `TicketCard` it is its
  own node.
- **Previews:** `QrCodePreview` shows the code alone, and `QrCodeInTicketCardPreview` and `QrCodeInTicketCardCompactPreview`
  show it in each card's slot. They use `@Android254ComponentPreviews`.
- **Tests:** the decode test is deferred. Robolectric can't render the QR painter (the Compose test rule fails under this toolchain, and native graphics draws it almost blank), so scanning a ticket with a phone is the manual check.

`QrScanner(onScanned: (String) -> Unit, modifier: Modifier = Modifier, torchOn: Boolean = false, onReady: (hasTorch: Boolean) -> Unit = {}, onError: () -> Unit = {})` shows the camera and calls `onScanned` with each QR
payload it reads. It reads QR codes only.

- **Torch and readiness:** `torchOn` switches the torch while the camera runs, and the torch goes off when the scanner
  leaves. `onReady` is called on the main thread once the camera delivers frames, with whether it has a torch. iOS never
  calls it.
- **Errors:** `onError` is called on the main thread when the camera can't start (no back camera, or CameraX fails to set
  up) or its `CameraState` reports an error. CameraX retries recoverable errors itself, such as the camera being in use,
  so keep the scanner composed: `onReady` is called again once frames return. Other failures need a new `QrScanner`, for
  example by changing its `key`. Closing when the app goes to the background isn't an error. There is no error for a
  camera that never delivers frames, so time that out in the caller. iOS never calls it.
- **Permission:** it assumes the camera permission is granted. Check `rememberCameraPermission()` first (see Camera
  permission) and show the scanner only when the status is `Granted`.
- **Dedup rule:** `ScanDeduplicator` (common code) accepts a payload it hasn't accepted in the last 2 s, and rejects a
  repeat inside that window without restarting it. Each payload keeps only its last accepted time, so a different payload
  is accepted at once.
- **iOS:** shows a `StateMessage` saying scanning isn't available yet, and never calls `onScanned`.
- **Android:** CameraX shows the back camera and ML Kit's bundled barcode model, restricted to QR, reads each frame. The model is bundled, so scanning works offline; it adds about 3 MB to the app. Each payload goes through `ScanDeduplicator` before `onScanned` is called.
- **Previews:** none. The camera can't render in a Compose preview, so `QrScanner` has no preview annotation.
- **Tests:** `ScanDeduplicatorTest` (common) uses a fake clock for the 2 s window. A printed QR read by a phone is the manual check.

## Screen brightness

`FullScreenBrightness()` (`brightness/FullScreenBrightness.kt`) raises the display to full brightness for as long as the
calling composable is in the composition, and restores the previous setting when it leaves.

- **Use when** a screen must be readable in bright light, such as a ticket shown at an entrance. Put it in the screen that
  needs it, only while that screen's content is on show, so loading and error states can opt out by not calling it.
- **Don't use when** the screen is just bright content, or the brightness should follow the user's setting.
- **Restores on leaving:** the value from before is put back in `onDispose`, so leaving the screen (or the composition
  going away) returns the display to what it was.
- **Android:** sets the Activity window's `screenBrightness` to `BRIGHTNESS_OVERRIDE_FULL`. The Activity is found by
  unwrapping `LocalContext`'s `ContextWrapper`s; with no Activity (as in previews) it does nothing.
- **iOS:** sets `UIScreen.mainScreen.brightness` to `1.0`. Unverified: iOS builds are deferred.
- **Tests:** none in code. Check it on a device with brightness low: open the screen, confirm full brightness, leave it,
  confirm the previous level is back.

## System appearance

`SystemAppearance(darkTheme: Boolean, followsSystem: Boolean)` (`appearance/SystemAppearance.kt`) makes the parts of the
screen the app doesn't draw match the app's theme. `AppTheme` in `shared` calls it once, at the app root.

- **Don't use when** building a screen. A second call would compete with the one at the root.
- **Android:** calls `enableEdgeToEdge` again with `darkTheme`, so the status and navigation bar icons stay readable when
  the app's theme differs from the phone's. With no Activity (as in previews) it does nothing.
- **iOS:** sets the windows' `overrideUserInterfaceStyle`, or clears it when `followsSystem` is true. Unverified on a device.
- **Tests:** none in code. Check it on a device: choose the theme the phone isn't using, and read the status bar.

`LightSystemBarIcons(navigationBar: Boolean = true)` (`appearance/LightSystemBarIcons.kt`) is for a screen that is dark in both themes, such as the
check-in scanner. While it is in the composition, the status and navigation bar icons are light and the navigation bar
has no scrim; leaving restores what was there. Pass `navigationBar = false` while a sheet in the app's theme covers the
bottom of the screen, so the navigation icons keep that theme's colour.

- **Android:** changes the Activity window through `WindowInsetsControllerCompat`. With no Activity it does nothing.
- **iOS:** overrides the windows' style to dark and restores it. Unverified on a device.
- **Tests:** none in code. Check it on a device in the light theme.

`ResizeForKeyboard()` (`appearance/ResizeForKeyboard.kt`) is for a screen whose text field sits low, such as the
check-in code sheet. While it is in the composition, the keyboard only changes the window insets, so the screen must use
`imePadding()` or `WindowInsets.safeDrawing`. Without it, Android may also slide the whole window up.

- **Android:** sets the Activity window's soft input mode to `ADJUST_RESIZE` and restores the previous mode on
  leaving. It asks twice, because Android drops a change made while the screen first appears, such as after a rotation.
- **iOS:** does nothing.
- **Tests:** none in code. Check it on a device by opening the keyboard for a field near the bottom.

## Camera permission

`rememberCameraPermission(): CameraPermissionState` remembers the camera permission for the calling composable. It exposes
`status` (`CameraPermissionStatus`), `hasAnswered`, `request()` and `openSettings()`.

- **Status:** `Granted`; `NotGranted(shouldShowRationale)`, where the flag is true when Android suggests explaining the camera
  before asking again; or `Unavailable` on iOS, where `request()` does nothing.
- **Android:** `request()` asks for `CAMERA`, and the status is read again once the user answers. It is also re-read on
  resume, so a change made in system Settings shows on return. `androidApp`'s manifest
  declares the permission, with `android.hardware.camera` not required, so devices without a camera still install.
- **Answered and settings:** `hasAnswered` turns true once a `request()` is answered, including a refusal Android gives
  without a dialog, and survives recreation. `openSettings()` opens the app's details in system Settings on Android and
  does nothing on iOS.
- **Check before `QrScanner`:** show the scanner only when the status is `Granted`, and offer `request()` otherwise.

```kotlin
val camera = rememberCameraPermission()
when (camera.status) {
    CameraPermissionStatus.Granted -> QrScanner(onScanned = ::onPayload, modifier = Modifier.fillMaxSize())
    is CameraPermissionStatus.NotGranted -> Button(onClick = camera::request) { Text("Allow camera") }
    CameraPermissionStatus.Unavailable -> Unit // iOS: QrScanner shows its own message
}
```

- **Tests:** `CameraPermissionTest` (Robolectric) checks `cameraPermissionStatus(context)` with and without `CAMERA` granted.
  The launcher and `request()` are checked by hand on a device.

## Notification permission

`rememberNotificationPermission(): NotificationPermissionState` tells whether the phone shows this app's notifications. It
exposes `status` (`NotificationPermissionStatus`), `request()` and `openSettings()`.

- **Status:** `Granted`, `NotGranted`, or `Unavailable` on iOS and in builds without push (`NoPushTokenSource`). Hide
  notification settings when it's `Unavailable`. The status is read again each time the app resumes.
- **Android:** `request()` asks for `POST_NOTIFICATIONS` on Android 13 and later, and does nothing before that, where
  notifications start on. After two refusals Android stops showing the dialog, so offer `openSettings()`, which opens the app's
  notification settings.
- **When to ask:** once, after the member's first RSVP (`EventDetailRoute`). Don't ask at launch.
- **Tests:** `NotificationPermissionTest` (Robolectric) checks `notificationPermissionStatus(context, source)`. The dialog is
  checked by hand.

## Push tokens

Push plumbing is split in two so the token source can change without touching registration.

- `PushTokenSource` (`push/PushTokenSource.kt`): `val tokens: Flow<String?>` emits the current push token and each refresh.
  A null means no token is available yet. `deleteToken()` makes the current token stop working. `NoPushTokenSource` emits only null, and is what `platformModule` binds when
  there's no Firebase config.
- `PushTokenRegistration(source, registrar, authRepository)` (`push/PushTokenRegistration.kt`): while a member is signed in,
  `run()` collects the source, skips nulls, and passes each distinct token to `PushTokenRegistrar` (in `core/domain`). Guests
  and signed-out viewers register nothing. A failed registration doesn't stop collection, so a later token still registers.
  Start `run()` once for the app's life. Signing out removes the phone through `PushTokenRegistrar.unregister()`, and `run()`
  then deletes the token, trying again every minute while the app runs, which covers a sign-out without a connection.
- `FcmPushTokenSource(context, config)` (Android, `push/FcmPushTokenSource.kt`) emits FCM's token, then each refresh that
  `Android254MessagingService` receives. It initialises Firebase from a `FirebaseConfig(applicationId, apiKey, projectId,
  senderId)` on first collection, and creates the `events` notification channel first. A failed fetch emits null.
- **Showing a push:** Firebase shows one that arrives in the background. `Android254MessagingService` shows one that arrives
  while the app is open, with the same channel, tag and extras, and publishes it to `PushArrivals` (`push/PushArrivals.kt`),
  whose `arrivals` flow refreshes the unread dot. Both use the icon in `androidApp`'s manifest
  (`default_notification_icon`).
- **Time alerts:** a `TIME_ALERT` push has no `notification`, so it always reaches `Android254MessagingService`, which shows it
  with buttons on its own vibrating `time-alerts` channel (`push/TimeAlert.kt`). A button goes to `TimeAlertReceiver`, declared in
  `androidApp`'s manifest, which answers through `AgendaRepository` without opening the app and shows the result in the same
  notification.
- **Opening a push:** the launch intent carries `notificationId` and `target`. `shared`'s `handlePushIntent` checks them and
  opens the right screen.
- **Switching FCM on:** bind a `FirebaseConfigSource` (`push/FirebaseConfigSource.kt`) whose `load()` returns a
  `FirebaseConfig` built from the Firebase console's app values. Android then binds `FcmPushTokenSource`; iOS always stays on
  `NoPushTokenSource`. `shared` reads the values from `firebase.properties`, a gitignored asset that
  `scripts/firebase-key.sh` writes, so push is off without it. The app's manifest disables FCM auto-init, so nothing starts
  without a config. Don't add the google-services plugin or file, and don't put the values in the code.
- **Tests:** `PushTokenRegistrationTest` (common) uses `FakePushTokenRegistrar` from `core/testing`, which records accepted
  tokens and can be set to fail. `PushNotificationsTest` (Robolectric) checks the notification shown while the app is open.

## Share

`ShareService` (`share/ShareService.kt`) opens the system share sheet with plain text: `shareText(text: String)`. It returns
without waiting for the user's choice.

- **Android:** `AndroidShareService` starts an `ACTION_SEND` chooser with `text/plain` from the application context, with
  `FLAG_ACTIVITY_NEW_TASK`.
- **iOS:** `IosShareService` presents a `UIActivityViewController` from the key window's root view controller, anchored to
  its centre on iPad. Unverified: iOS builds are deferred.
- **Koin:** `platformModule` includes `shareModule()`, which binds the platform's implementation as `ShareService`. Inject
  the interface in features.
- **Usage:**

```kotlin
class InviteViewModel(private val shareService: ShareService) : ViewModel() {
    fun onShareClicked(link: String) = shareService.shareText("Join me at Android254: $link")
}
```

- **Tests:** `FakeShareService` (in `core/testing`) records each text in `shared`. Feature ViewModel tests assert on
  `shared`; the platform share sheet itself is checked by hand on a device.

## Photo picker

`rememberPhotoPicker(shape: PhotoShape, onPicked: (DomainResult<ByteArray>) -> Unit): PhotoPicker` (`photo/PhotoPicker.kt`)
lets the user pick one picture. Call `pick()` to open the phone's picker. It needs no permission.

- **Shape:** `PhotoShape.Profile` is a 512×512 square, cut a little nearer the top, where faces are. `PhotoShape.Poster` is
  1200×675 (16:9), the size Meetup uses for event photos, cut from the middle.
- **Result:** a JPEG in that shape, upright, with white behind any transparency. Saving it again also drops details such as
  where it was taken. `onPicked` runs on the main thread. It gets a `Failure(Validation)` for a picture that can't be opened,
  and isn't called when the user picks nothing.
- **Android:** `PickVisualMedia`, then `croppedPhoto` off the main thread.
- **iOS:** `PHPickerViewController`. It hasn't been tried on an iPhone.
- **Tests:** `CroppedPhotoTest` (Robolectric) checks both sizes, the rotation and a file that isn't a picture.

## Clipboard

`ClipboardService` (`clipboard/ClipboardService.kt`) puts plain text on the system clipboard: `fun copyText(label: String, text: String, sensitive: Boolean = false): DomainResult<Boolean>`. It returns `Success(true)` once the text is copied.

- **Android:** `AndroidClipboardService` sets a plain-text `ClipData` on the `ClipboardManager`. When `sensitive`, it adds the boolean extra `android.content.extra.IS_SENSITIVE` to the clip's description, so the system hides the text in its copy preview. If setting the clip throws, it returns `Failure(DomainError.Unknown)`.
- **iOS:** `IosClipboardService` sets `UIPasteboard.generalPasteboard.string` and returns `Success(true)`; `label` and `sensitive` are ignored. Unverified: iOS builds are deferred.
- **Koin:** `platformModule` includes `clipboardModule()`, which binds the platform's implementation as `ClipboardService`. Inject the interface in ViewModels.
- **Tests:** `AndroidClipboardServiceTest` (Robolectric) checks the clip's text and the sensitive extra. `FakeClipboardService` (in `core/testing`) records each copied text in `copied`; set `failWith` to make `copyText` return a `Failure`.

## Vibration

`VibrationService` (`vibration/VibrationService.kt`) vibrates the phone: `fun vibrate(pattern: VibrationPattern): DomainResult<Boolean>`. It returns `Success(true)` once the phone has been asked to vibrate, and a `Failure` when it can't.

- **Patterns:** `Accepted` is one long buzz (400 ms). `NeedsAttention` is two short ones.
- **Use when** someone must feel a result without looking at the screen, such as at the check-in door.
- **Don't use when** it's light feedback for a touch. Use Compose's `LocalHapticFeedback` there, which follows the phone's touch feedback setting. Some phones play nothing for its `Confirm` and `Reject`, so never rely on it alone.
- **Android:** `AndroidVibrationService` plays timed buzzes, not the built-in effects, because some phones don't support those. They count as an alarm, so the touch feedback strength doesn't weaken them. `androidApp`'s manifest declares `VIBRATE`.
- **iOS:** `IosVibrationService` uses `UINotificationFeedbackGenerator`: success for `Accepted`, error for `NeedsAttention`. Unverified on a device.
- **Koin:** `platformModule` includes `vibrationModule()`, which binds the platform's implementation as `VibrationService`. Inject the interface in ViewModels.
- **Tests:** `AndroidVibrationServiceTest` (Robolectric) checks both patterns and a phone that can't vibrate. `FakeVibrationService` (in `core/testing`) records each pattern in `played`; set `failWith` to make it return a `Failure`. How they feel is checked by hand on a device.

## App version

`AppVersionReader` (`appversion/AppVersionReader.kt`) reads the installed app's version, such as "0.1.0": `fun readVersionName(): DomainResult<String>`. It returns a `Failure` when the platform has none.

- **Android:** `AndroidAppVersionReader` reads the package's `versionName`.
- **iOS:** `IosAppVersionReader` reads `CFBundleShortVersionString` from the main bundle.
- **Koin:** `platformModule` includes `appVersionModule()`, which binds the platform's implementation as `AppVersionReader`. Inject the interface in ViewModels.
- **Tests:** `AndroidAppVersionReaderTest` (Robolectric) checks the name it reads. `FakeAppVersionReader` (in `core/testing`) returns the version it was built with; set `failWith` to make it return a `Failure`.

## Calendar

`CalendarService` (`calendar/CalendarService.kt`) adds an event to the user's calendar: `suspend fun addEvent(event: Event):
DomainResult<Boolean>`. It returns `Success(true)` once a calendar app has been opened, without waiting for the user to
save, and a `Failure` when none could be opened or the file couldn't be written.

`IcsCalendarFileBuilder.build(event: Event): String` (common) builds the iCalendar (RFC 5545) document both platforms hand
over. It uses CRLF line endings and folds lines at 75 octets. The one `VEVENT` has `UID` `<eventId>@android254.ke`, `DTSTAMP`
from the injected `Clock`, `DTSTART` and `DTEND` in UTC, the title as `SUMMARY`, the venue's name and address (or "Online")
as `LOCATION`, the description, and `URL` `android254://events/<eventId>`. Text values escape `\`, `;`, `,` and newlines.

- **Android:** `AndroidCalendarService` writes `cacheDir/calendar/<eventId>.ics` (overwriting), gets a content URI from an
  `androidx.core.content.FileProvider` with authority `${applicationId}.calendar`, and starts `ACTION_VIEW` with
  `text/calendar`, `FLAG_GRANT_READ_URI_PERMISSION` and `FLAG_ACTIVITY_NEW_TASK` from the application context. If no
  activity handles it (`ActivityNotFoundException`), it falls back to `ACTION_INSERT` on `CalendarContract.Events` with the
  title, location, description and begin and end times. With neither, it returns `Failure(DomainError.NotFound)`; a file
  write failure returns `Failure(DomainError.Unknown)`.
- **Manifest:** the provider and its `cache-path` file (`androidApp/res/xml/calendar_file_paths.xml`) live in `androidApp`,
  next to the other app-level declarations (the push service is declared there too), not in `core/platform`.
- **iOS:** `IosCalendarService` writes the `.ics` to `NSTemporaryDirectory()` and presents a `UIActivityViewController` with
  the file URL, the way `IosShareService` does. Unverified: iOS builds are deferred.
- **Koin:** `platformModule` includes `calendarModule()`, which binds the platform's `CalendarService` and
  `IcsCalendarFileBuilder`. `platformModule` also binds the app-wide `Clock` (`Clock.System`), which the builder uses. Inject `CalendarService` in features.
- **Usage:**

```kotlin
class EventDetailViewModel(private val calendarService: CalendarService) : ViewModel() {
    fun onAddToCalendarClicked(event: Event) = viewModelScope.launch {
        calendarService.addEvent(event)
            .onFailure { sendEffect(ShowCalendarError) }
    }
}
```

- **Tests:** `IcsCalendarFileBuilderTest` (common) checks the document text with a fixed clock. `FakeCalendarService` (in
  `core/testing`) records each event in `added` and can be set to fail with `failWith`. The calendar hand-off itself is
  checked by hand on a device.
