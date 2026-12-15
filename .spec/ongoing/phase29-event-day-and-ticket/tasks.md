# Phase 29: Tasks

Module names differ from paths: `core/platform` is `platform`, `core/testing` is `testing`, the features are `events-impl` and `home-impl`. Use `-p android --include-module=<name>`, not `-m`. On Windows the wrapper is `kotlin.bat`. Don't boot an emulator, run `./kotlin run` or use adb. Don't add comments or KDoc (see `.claude/rules/code-structure.md`). Copy uses the typographic apostrophe (’). Every new string goes in `core/ui/composeResources/values/strings.xml` with an accessor in `core/ui/src/resources/Android254Strings.kt`.

```
PR 1 (#98)    1. Contract status

PR 2 (#100)   2. Full brightness ──────────┐
              3. Ticket key and ViewModel ─┴─> 4. Ticket screen ─> 5. Open it from event detail and Events

PR 3 (#99)    6. Clipboard service ─┐
              7. Event-day model ───┴─> 8. HomeViewModel ─> 9. Sections ─> 10. Event-day Home ─> 11. Demo event day

PR 4 (#101)   12. Ticket offline ─> 13. Home offline ─> 14. Final checks
```

## Pull requests

- One branch and one PR per sub-issue, in the order above. Each starts from `main` after the one before it is merged.
- Each PR has `Closes #<its issue>`. Before opening it, run `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh`.
- #98 also needs the backend team's agreement. If that hasn't happened, PR 1 says `Part of #98` and the issue stays open.

## Screenshots

No Maestro. After the last coding task of PRs 2, 3 and 4, stop and give the maintainer that PR's list with the launch command. The maintainer takes the shots on a real phone and shares the folder. The main session then views every image, compares it with Figma and lists what needs fixing. The PR is opened once they look right.

Take each shot in light and dark at normal font size. Take the ones marked (200%) again at 200% font, in light only. Name files like `ticket-light.png`.

Launch with `adb shell am start -S -n ke.kotlinke.android254/.MainActivity --ez demo true`. For event day, add `--ez eventDay true`.

| PR | Shot | How to get there |
|---|---|---|
| 2 | `ticket` (200%) | Events → 23 January 2027 → the meetup → Show my ticket |
| 3 | `event-day-top` (200%) | Event-day launch; Home opens on it |
| 3 | `event-day-bottom` (200%) | Scroll Home to the end |
| 3 | `ticket-today` | Tap the ticket card |
| 3 | `wifi-copied` | Tap Copy on the Wi-Fi row |
| 3 | `home-normal` | Normal demo launch, to show Home is unchanged |
| 4 | `event-day-offline` (200%) | Event-day launch, then airplane mode on |
| 4 | `ticket-offline` (200%) | From there, tap the ticket card |

PR 4 also needs a screen recording in airplane mode that opens Home and the ticket, as #101 asks.


---

### Task 1: Contract status
**Serves:** R9
**Files:** `docs/api/contract.md` (edit)
**Pattern:** the table in the contract's Home section, with its Status column

- [x] Add a Status column to the Attendance endpoints table. The three `/rsvp` endpoints are Live. The ticket and the check-in endpoints are Pending. Confirm against `backend/supabase/functions/`.
- [x] Under the `Ticket` model, say that the app caches the ticket, shows it offline, prints `shortCode` on it, and treats `NOT_FOUND` as "no ticket yet".
- [x] Add Home table rows for event-day mode: ticket card (`GET /v1/events/{eventId}/ticket`, `observeTicket`, Pending), now and next (sessions, Live), venue, Wi-Fi and host (from the event, Live).
- [x] Add a changelog entry dated with the day of the work. Payload shapes don't change.
- [x] Check: read the tables against the functions; `git diff --stat` shows only this file.
- [x] Commit: `docs(api): mark ticket and event-day endpoints live or pending`

### Task 2: Full brightness
**Serves:** R3
**Files:** `core/platform/src/brightness/FullScreenBrightness.kt` (new), `core/platform/src@android/brightness/FullScreenBrightness.android.kt` (new), `core/platform/src@ios/brightness/FullScreenBrightness.ios.kt` (new), `core/platform/README.md` (edit)
**Pattern:** `rememberCameraPermission` in `core/platform/src/permission/` and its `src@android` and `src@ios` actuals

- [x] Declare `@Composable expect fun FullScreenBrightness()`.
- [x] Android: in a `DisposableEffect`, find the `Activity` by unwrapping `LocalContext`'s `ContextWrapper`s, keep the window's current `attributes.screenBrightness`, set `BRIGHTNESS_OVERRIDE_FULL`, and put the kept value back in `onDispose`. Do nothing when there is no Activity, as in previews.
- [x] iOS: the same with `UIScreen.mainScreen.brightness` and `1.0`.
- [x] Add a "Screen brightness" section to the README: what it does, when to use it, that it restores on leaving, and that iOS is unverified.
- [x] Check: `./kotlin build -m platform -p android`
- [x] Commit: `feat(platform): add full screen brightness`

### Task 3: Ticket key and ViewModel
**Serves:** R1, R2, R4
**Files:** `feature/events/events-api/src/EventsKeys.kt` (edit), `shared/src/navigation/AppKeys.kt` (edit), `shared/test/navigation/AppKeysTest.kt` (edit), `feature/events/events-impl/src/ticket/viewmodel/TicketUiState.kt` (new), `feature/events/events-impl/src/ticket/viewmodel/TicketViewModel.kt` (new), `feature/events/events-impl/test/ticket/viewmodel/TicketViewModelTest.kt` (new)
**Pattern:** `feature/events/events-impl/src/session/viewmodel/SessionDetailViewModel.kt`, its `SessionDetailUiState.kt` and its test

Heavy task: dispatch the implementer on Sonnet.

- [x] Add `@Serializable data class TicketKey(val eventId: String) : NavKey` and register it. In `AppKeys.kt` its screen name is `"Ticket"`. Extend `AppKeysTest` for the saved state and the name.
- [x] `TicketUiState` is sealed: `Loading`, `NoTicket`, `Error` and `Content(ticket: Ticket, event: Event, today: Boolean)`. `TicketEvent` has `Retry`. `TicketEffect` is an empty sealed interface.
- [x] `TicketViewModel(rsvpRepository, eventRepository, clock, eventId)` combines `observeTicket(eventId)` and `observeEvent(eventId)`. Both succeeded gives `Content`, with `today = isEventDay(event, clock.now())`. A ticket `NotFound` gives `NoTicket`. Any other failure with nothing shown gives `Error`.
- [x] Keep `Content` when a later read fails with anything but a ticket `NotFound`. `Retry` shows `Loading` unless `Content` is shown, then reads again.
- [x] Tests on `FakeRsvpRepository` and `FakeEventRepository`: the January meetup gives `Content` with `Fixtures.meTicket`; `today` is true on 23 January 2027 EAT and false the day before; an event with no ticket gives `NoTicket`; a read failure gives `Error`; clearing the failure and sending `Retry` gives `Content`; a failure after `Content` keeps it.
- [x] Check: `./kotlin test -p android --include-module=events-impl --include-module=shared`
- [x] Commit: `feat(events): add the ticket key and view model`

### Task 4: Ticket screen
**Serves:** R1, R2, R3, NF1, NF2
**Files:** `feature/events/events-impl/src/ticket/TicketPresentation.kt` (new), `feature/events/events-impl/src/ticket/TicketContent.kt` (new), `feature/events/events-impl/src/ticket/TicketRoute.kt` (new), `feature/events/events-impl/src/EventsModule.kt` (edit), `feature/events/events-impl/test/ticket/TicketPresentationTest.kt` (new), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `SessionDetailPresentation.kt`, `SessionDetailContent.kt` and `SessionDetailRoute.kt` in `feature/events/events-impl/src/session/`

Heavy task: dispatch the implementer on Sonnet. Read `core/ui/README.md` (TicketCard, InlineNote, StateMessage, TopBar) and `core/platform/README.md` (QR) first.

- [x] `TicketPresentation.kt` has pure helpers, using `EventDates.kt`: `ticketDay(startsAt)` gives "Sat 23 Jan", and `ticketDateLine(startsAt)` gives "Sat 23 Jan, 9:00 AM". Both are in EAT. Test both, plus a time that falls on the next day in EAT.
- [x] `TicketContent(state, onEvent, onBack)` is an `Android254Scaffold` with `TopBar(title = "Your ticket")`. `Content` scrolls and shows `TicketCard` at full width, with the spec's R1 copy and `QrCode(ticket.qrPayload, "Your ticket’s QR code")`, then an `InlineNote` (Neutral, `Android254Icons.Info`) with the brightness text.
- [x] `Loading` shows `Skeleton`s in the shape of the card. `NoTicket` and `Error` use `StateMessage` with the R2 copy and Try again.
- [x] Map `EntryType` to its label with string resources.
- [x] `TicketRoute(eventId)` gets its ViewModel as `SessionDetailRoute` does. It calls `FullScreenBrightness()` only while the state is `Content`. Register `navigation<TicketKey>` and the ViewModel in `EventsModule.kt`, next to the session entries.
- [x] Previews at the bottom of the file: a `@PreviewParameter` provider with today, another day, a Speaker ticket, Loading, NoTicket and Error, using `@Android254ScreenPreviews` and `ScreenPreviewWrapper`.
- [x] Check: `./kotlin test -p android --include-module=events-impl --include-module=shared`; `./kotlin build -m androidApp -p android`; look at the previews.
- [x] Commit: `feat(events): add the ticket screen`

### Task 5: Open the ticket from event detail and Events
**Serves:** R4
**Files:** `feature/events/events-impl/src/detail/EventDetailContent.kt` (edit), `feature/events/events-impl/src/detail/EventDetailRoute.kt` (edit), `feature/events/events-impl/src/list/EventsContent.kt` (edit), `feature/events/events-impl/src/list/EventsRoute.kt` (edit), `feature/events/events-impl/src/list/viewmodel/EventsUiState.kt` (edit), `feature/events/events-impl/src/list/viewmodel/EventsViewModel.kt` (edit), `feature/events/events-impl/test/list/viewmodel/EventsViewModelTest.kt` (edit)
**Pattern:** `onSessionClick` in `EventDetailContent.kt` and `EventDetailRoute.kt`; `OpenEventClicked` and `OpenEvent` in the Events list

- [x] Give `EventDetailContent` an `onShowTicket: () -> Unit = {}` and pass it to the "Show my ticket" button in `EventRsvpActions`. In `EventDetailRoute`, it pushes `TicketKey(eventId)`, and so does the waitlist toast's `onAction`.
- [x] Add `EventsEvent.ShowTicketClicked(eventId)` and `EventsEffect.OpenTicket(eventId)`. `EventsRoute` pushes `TicketKey` for it.
- [x] Give `FeaturedDayEventCard` an `onShowTicket`. Its action button calls it when the label is "Show my ticket", and `onOpen` otherwise. The card itself always calls `onOpen`.
- [x] Test: `ShowTicketClicked` emits `OpenTicket` with the event's ID.
- [x] Check: `./kotlin test -p android --include-module=events-impl`
- [x] Commit: `feat(events): open the ticket from event detail and the Events tab`

### Task 6: Clipboard service
**Serves:** R7
**Files:** `core/platform/src/clipboard/ClipboardService.kt` (new), `core/platform/src@android/clipboard/AndroidClipboardService.kt` (new), `core/platform/src@ios/clipboard/IosClipboardService.kt` (new), `core/platform/src/di/ClipboardModule.kt` (new), `core/platform/src@android/di/ClipboardModule.android.kt` (new), `core/platform/src@ios/di/ClipboardModule.ios.kt` (new), `core/platform/src/di/PlatformModule.kt` (edit), `core/platform/test@android/clipboard/AndroidClipboardServiceTest.kt` (new), `core/testing/src/fakes/FakeClipboardService.kt` (new), `core/platform/README.md` (edit), `core/testing/README.md` (edit)
**Pattern:** `ShareService` with its Android, iOS and `ShareModule` files; `FakeCalendarService.kt` for the fake; `core/platform/test@android/permission/CameraPermissionTest.kt` for the test

Heavy task: dispatch the implementer on Sonnet. If the `di` file names above don't match `ShareModule`'s, follow `ShareModule`'s.

- [x] `interface ClipboardService { fun copyText(label: String, text: String, sensitive: Boolean = false): DomainResult<Boolean> }`.
- [x] Android: set a plain-text `ClipData` on the `ClipboardManager`. When `sensitive`, add the boolean extra `"android.content.extra.IS_SENSITIVE"` to the clip's description. Return `Success(true)`, or `Failure(DomainError.Unknown(...))` when setting the clip throws.
- [x] iOS: set `UIPasteboard.generalPasteboard.string` and return `Success(true)`.
- [x] Bind it with `singleOf(::AndroidClipboardService) { bind<ClipboardService>() }` in an `expect fun clipboardModule()`, included by `platformModule`. Do the same on iOS.
- [x] `FakeClipboardService` has `copied: List<String>` and `failWith: DomainError?`.
- [x] Robolectric test: after `copyText("Wi-Fi password", "welcome-254", sensitive = true)`, the primary clip holds the text and the sensitive extra is true. Without `sensitive`, the extra isn't set.
- [x] Add a "Clipboard" section to the platform README and the fake to the testing README.
- [x] Check: `./kotlin test -p android --include-module=platform --include-module=testing --include-module=shared`
- [x] Commit: `feat(platform): add a clipboard service`

### Task 7: Event-day model
**Serves:** R5, R6
**Files:** `feature/home/home-impl/src/home/viewmodel/HomeEventDay.kt` (new), `feature/home/home-impl/src/home/viewmodel/HomeEventDayMappers.kt` (new), `feature/home/home-impl/test/home/viewmodel/HomeEventDayMappersTest.kt` (new)
**Pattern:** `feature/home/home-impl/src/home/viewmodel/HomeMappers.kt`

- [x] `HomeEventDay.kt` has these data classes:
  - `HomeEventDay(eventId, doorsOpenAt: Instant, ticket: HomeTicket?, now: HomeAgendaItem?, next: HomeAgendaItem?, venue: HomeVenue, host: HomeHost?)`
  - `HomeTicket(attendeeName, qrPayload, hall: String?, floor: String?)`
  - `HomeAgendaItem(sessionId, title, startsAt: Instant, endsAt: Instant, speakerNames: List<String>, opens: Boolean)`, with `opens` false for a Break
  - `HomeVenue(name, address, directions: String?, mapUrl: String?, wifi: HomeWifi?)` and `HomeWifi(network, password)`
  - `HomeHost(name, description: String?, logoUrl, websiteUrl: String?)`
- [x] `toHomeEventDay(event, rsvp: RsvpStatus, ticket: Ticket?, sessions: List<Session>, now: Instant): HomeEventDay?` returns null unless the event is in person, `rsvp` is `Going` and `isEventDay(event, now)`.
- [x] `now` is the earliest-starting session whose `sessionPhase` is `Live`, and `next` is the earliest `Upcoming` one. `host` is the first sponsor with `SponsorRole.Host`.
- [x] `nextEventDayChange(event, sessions, now): Instant?` is the earliest moment after `now` among the EAT start of the event's first day, the EAT start of the day after its last day, and every session's start and end. It's null when none is left.
- [x] Tests with `Fixtures.meetup` and `Fixtures.meetupSessions`: null for waitlisted, not responded, an online event and the day before; at 8:30 AM EAT nothing is on and the opening talk is next; at 9:20 AM the talk is on and the break is next with `opens` false; after the last session both are null; the host is Savanna Cloud; the change times before the day, during a session and after the day.
- [x] Check: `./kotlin test -p android --include-module=home-impl`
- [x] Commit: `feat(home): work out the event-day state`

### Task 8: HomeViewModel in event-day mode
**Serves:** R5, R6, R7
**Files:** `feature/home/home-impl/module.yaml` (edit), `feature/home/home-impl/src/HomeModule.kt` (edit), `feature/home/home-impl/src/home/viewmodel/HomeUiState.kt` (edit), `feature/home/home-impl/src/home/viewmodel/HomeViewModel.kt` (edit), `feature/home/home-impl/src/home/HomeRoute.kt` (edit), `feature/home/home-impl/test/home/viewmodel/HomeViewModelTest.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** the boundary loop at the end of `init` in `SessionDetailViewModel.kt`, and its moving test clock in `SessionDetailViewModelTest.kt`

Heavy task: dispatch the implementer on Sonnet. Needs tasks 3, 6 and 7.

- [x] Add `//core/platform` and `//feature/events/events-api` to the module's dependencies.
- [x] Add `clipboardService: ClipboardService` to the ViewModel and drop the default on `clock`. `HomeModule` passes both with `get()`. It stays a lambda because `timeZone` is defaulted, so correct its comment.
- [x] Add `eventDay: HomeEventDay? = null` to `HomeUiState`. In `observeNextMeetup`, also collect `rsvpRepository.observeTicket(event.id)`, and set `eventDay` from `toHomeEventDay` whenever the event, RSVP, ticket or sessions change. A failed ticket read other than `NotFound` keeps the ticket already shown.
- [x] Wait until `nextEventDayChange` and work it out again, in a loop that ends when it returns null. Clear `eventDay` when the next meetup changes or goes.
- [x] Add events: `TicketClicked` navigates to `TicketKey`, `AgendaSeeAllClicked` to `EventDetailKey`, `AgendaItemClicked(sessionId)` to `SessionDetailKey`, `DirectionsClicked` opens `mapUrl` when there is one, and `HostClicked` opens `websiteUrl` or else navigates to `EventDetailKey`.
- [x] `WifiCopyClicked` copies the password as sensitive. Add `HomeMessage.WifiCopied` and `WifiCopyFailed`. `HomeRoute` shows them with the R7 copy, in `ToastTone.Success` and `ToastTone.Error`.
- [x] Tests: going on the day sets `eventDay` with the ticket; waitlisted, and the day before, leave it null; with a moving clock the mode starts at midnight EAT, and the opening talk moves from next to now at 9:15 AM; every event above gives its effect; copying records `welcome-254` and emits `WifiCopied`; a failing clipboard emits `WifiCopyFailed`. Existing tests still pass.
- [x] Check: `./kotlin test -p android --include-module=home-impl --include-module=shared`
- [x] Commit: `feat(home): switch Home to event-day mode on the day`

### Task 9: Event-day sections
**Serves:** R6, NF1, NF2
**Files:** `feature/home/home-impl/src/home/HomeEventDaySections.kt` (new), `feature/home/home-impl/src/home/HomeLabels.kt` (edit), `feature/home/home-impl/src/home/HomePreviewData.kt` (edit), `feature/home/home-impl/test/home/HomeLabelsTest.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/home/home-impl/src/home/HomeSections.kt`

Heavy task: dispatch the implementer on Sonnet. Read `core/ui/README.md` (SectionHeader, ListItem, ListItemIcon, TicketCardCompact, SponsorRow) first. Needs task 8 for the module's dependencies.

- [x] In `HomeLabels.kt`, add `doorsTimeLabel(instant)` ("8:30 AM", no leading zero) and `startTimeLabel(instant)` ("09:45 AM"), both in EAT. Test both.
- [x] `EventDayHeader(doorsOpenAt, firstName: String?)`: the overline and greeting from R6, styled like `HomeHeaderSection`.
- [x] `EventDayTicketSection(ticket, onClick)`: `TicketCardCompact` with `QrCode`.
- [x] `NowAndNextSection(hall, floor, now, next, onSeeAllClick, onSessionClick)`: a `SectionHeader`, then a `ListItem` per session. Now leads with `ListItemIcon(Android254Icons.PlayCircle)` and next with `Schedule`. A row has a chevron and a click only when `opens`.
- [x] `VenueSection(venue, onCopyClick, onDirectionsClick)`: a `SectionHeader`, the Wi-Fi row (`Wifi` icon, a text-style Copy button) and the directions row (`LocationOn`, with `OpenInNew` and a click only when there is a `mapUrl`).
- [x] `HostSection(host, onClick)`: `SectionHeader` "Today’s host", then `SponsorRow` with the label "Hosted by", the logo, and the sponsor's description as `roleLine`, or "Venue partner" without one.
- [x] Each section takes only the fields it needs, and hides what the spec says to hide.
- [x] Add a `HomeEventDay` to `HomePreviewData`. Preview each section with `@Android254ComponentPreviews` and `ComponentPreviewWrapper`. Include a Break as next, no Wi-Fi, no map and no directions.
- [x] Check: `./kotlin test -p android --include-module=home-impl`; look at the previews, including 200% font.
- [x] Commit: `feat(home): add the event-day sections`

### Task 10: Event-day Home
**Serves:** R5, R6, NF1
**Files:** `feature/home/home-impl/src/home/HomeEventDayBody.kt` (new), `feature/home/home-impl/src/home/HomeContent.kt` (edit)
**Pattern:** `CompactHomeBody` and `ExpandedHomeBody` in `HomeContent.kt`

- [x] `HomeEventDayBody(eventDay, firstName, wideLayout, onEvent)` shows the header, ticket card, now and next, venue and host, in that order and `sectionGap` apart.
- [x] From 840dp (`WideLayout.Expanded`), the ticket card and now and next are on the left, and the venue and host on the right, with `ExpandedHomeBody`'s weights.
- [x] In `HomeContent`, show it in place of the header and body when `state.eventDay` isn't null. The top bar, scrolling and margins stay shared. Otherwise nothing changes.
- [x] Add previews: full event day, one without a ticket, and one after the last session, with `@Android254ScreenPreviews`; and the full one with `@Android254WidePreviews`.
- [x] Check: `./kotlin test -p android --include-module=home-impl`; `./kotlin build -m androidApp -p android`; compare the previews with Figma `199:6970` and `199:21833`.
- [x] Commit: `feat(home): show event-day mode on Home`

### Task 11: Demo event day
**Serves:** R10
**Files:** `shared/src/demo/DemoMode.kt` (edit), `shared/src/demo/EventDayClock.kt` (new), `shared/src/di/RepositoryModule.kt` (edit), `androidApp/src/MainActivity.kt` (edit), `iosApp/src/ViewController.kt` (edit), `shared/test/demo/DemoModeTest.kt` (edit)
**Pattern:** `DEMO_MODE_ARGUMENT` and `enableDemoMode()` in `DemoMode.kt`

- [x] `internal object EventDayClock : Clock` always returns `2027-01-23T06:20:00Z`.
- [x] Add `const val EVENT_DAY_ARGUMENT = "eventDay"` and `enableDemoMode(eventDay: Boolean = false)`. When true, also load a module that overrides `Clock` with `EventDayClock`.
- [x] `RepositoryModule` passes `clock = get()` to `FakeEventRepository`.
- [x] `MainActivity` and `ViewController` read the argument the way they read `demo`, inside the same debug-only check.
- [x] Tests in `DemoModeTest`: with `eventDay = true`, `koin.get<Clock>().now()` is that instant; with the default, it isn't.
- [x] Check: `./kotlin test -p android --include-module=shared`; `./kotlin build -m androidApp -p android`
- [x] Commit: `feat(demo): add an event-day clock to demo mode`

### Task 12: Ticket offline
**Serves:** R8
**Files:** `feature/events/events-impl/src/ticket/viewmodel/TicketUiState.kt` (edit), `feature/events/events-impl/src/ticket/viewmodel/TicketViewModel.kt` (edit), `feature/events/events-impl/src/ticket/TicketContent.kt` (edit), `feature/events/events-impl/src/EventsModule.kt` (edit), `feature/events/events-impl/test/ticket/viewmodel/TicketViewModelTest.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `core/testing/src/connectivity/FakeConnectivityMonitor.kt` for the tests

- [x] Add `connectivityMonitor: ConnectivityMonitor` to `TicketViewModel` and its Koin binding, and `offline: Boolean = false` to `Content`. Going offline or online changes only that flag.
- [x] When `offline`, the note is the R8 title and body with `Android254Icons.CheckCircle`. Otherwise it's the brightness note.
- [x] Tests: going offline sets the flag and keeps the same ticket; coming back clears it; opening while offline starts with it set.
- [x] Add an offline preview to the provider.
- [x] Check: `./kotlin test -p android --include-module=events-impl --include-module=shared`; compare the preview with Figma `199:21965`.
- [x] Commit: `feat(events): show the offline note on the ticket`

### Task 13: Home offline
**Serves:** R8
**Files:** `feature/home/home-impl/src/home/viewmodel/HomeUiState.kt` (edit), `feature/home/home-impl/src/home/viewmodel/HomeViewModel.kt` (edit), `feature/home/home-impl/src/HomeModule.kt` (edit), `feature/home/home-impl/src/home/HomeEventDayBody.kt` (edit), `feature/home/home-impl/src/home/HomeContent.kt` (edit), `feature/home/home-impl/test/home/viewmodel/HomeViewModelTest.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** task 12's change to `TicketViewModel`

- [x] Add `connectivityMonitor: ConnectivityMonitor` to `HomeViewModel` and `HomeModule`, and `offline: Boolean = false` to `HomeUiState`.
- [x] When `offline`, `HomeEventDayBody` starts with a Neutral `InlineNote` with `Android254Icons.Warning` and the R8 text, above the header. Normal Home doesn't use the flag.
- [x] Tests: going offline on the event day sets the flag and leaves `eventDay` unchanged; coming back clears it.
- [x] Add an offline preview to `HomeContent`.
- [x] Check: `./kotlin test -p android --include-module=home-impl --include-module=shared`; compare the preview with Figma `199:21854`.
- [x] Commit: `feat(home): show the offline note on event day`

### Task 14: Final checks
**Serves:** R1 to R10, NF1, NF2
**Files:** `.spec/ongoing/phase29-event-day-and-ticket/walkthrough.md` (edit)

- [ ] List these for a person in the walkthrough's "Test it yourself": brightness rises on the ticket and returns on leaving; another phone can scan the QR code; the Wi-Fi password copies and pastes; Home and the ticket work in airplane mode; both screens read well with TalkBack.
- [ ] Check: `./kotlin test -p android`; `./kotlin build -m androidApp -p android`; `scripts/lint.sh --format`, then `scripts/lint.sh`
- [ ] Commit: `docs: add the phase 29 manual checks`
