# Phase 29: Walkthrough

## Current state

- Shipped (PR #251, 2026-12-19): My talks (grouped list, Start a new talk), Your talk (status badge, notes, actions,
  progress timeline via the new `core/ui` `StatusTimeline`), Edit talk with a discard dialog until the call closes,
  `saveChanges` / `discardChange` / `reuseAsDraft`, the new status shape with `editedAt` and slot, Home and Profile
  (signed-in) entry points, Koin `verify()` in `shared/test@android`, and the `my-talks` Maestro flow.
- Not reviewed with `/donatello:phase-review`; archived anyway.
- Open: Figma comparisons of the previews (tasks 5, 9, 12, 14, incl. "Back" on later Edit talk steps) and TalkBack on
  Your talk's topic chips. A new submission's timeline showed "Submitted Sat, 31 Oct" in demo mode, not today.
- Open: the `PUT` edit of a `SUBMITTED` talk is Pending in the contract (backend to confirm). View session opens the
  event, not the session, until a follow-up uses `slot.sessionId`.
- Carried over: none.

## How to verify

Whole phase: `./kotlin build -p android`, `./kotlin test -p android` and `scripts/lint.sh`; then
`scripts/screenshots.sh -d <serial> --flow my-talks --flow submit-talk --flow panel-talk --flow panel-invite` (folded
and unfolded on a foldable) and, on a device, Home → My talks → a submitted talk → Edit talk → change the title → Back
(discard dialog) → Save changes (toast, Your talk shows the edit). Per task:

- Task 1: `./kotlin test -p android --include-module=domain --include-module=network --include-module=local
  --include-module=data --include-module=testing --include-module=talks-impl`; `scripts/lint.sh`.
- Task 2: `./kotlin test -p android --include-module=local --include-module=data --include-module=testing
  --include-module=talks-impl` (order for both `decidedFirst` values, new draft with a draft present, start by ID,
  unknown ID → `NotFound`).
- Task 3: `./kotlin test -p android --include-module=data --include-module=testing` (save: success, queued, rejected,
  missing field, closed call, not submitted, re-sent; discard: online and offline).
- Task 4: `./kotlin test -p android --include-module=data --include-module=testing` (reusing `Fixtures.declinedTalk`;
  unknown ID → `NotFound`).
- Task 5: `./kotlin test -p android --include-module=ui`; open `StatusTimelinePreview` in Android Studio and compare
  it with Figma `2455:10586`.
- Task 6: `./kotlin test -p android --include-module=talks-impl --include-module=home-impl --include-module=shared`.
- Task 7: `./kotlin test -p android --include-module=talks-impl` (`MyTalksPresentationTest`).
- Task 8: `./kotlin test -p android --include-module=talks-impl --include-module=shared` (`MyTalksViewModelTest`).
- Task 9: `./kotlin test -p android --include-module=talks-impl`; `./kotlin build -p android`; open the previews at
  the bottom of `MyTalksContent.kt` and compare them with Figma `2455:8352`, `2456:8512`, `2456:8540`, `2456:8560`,
  `2456:8580`, `2456:8635`, `2456:8680`, `2456:8734` and `2456:8822`.
- Task 10: `./kotlin test -p android --include-module=talks-impl` (`TalkDetailsPresentationTest`: every R8 state).
- Task 11: `./kotlin test -p android --include-module=talks-impl --include-module=shared` (`TalkDetailsViewModelTest`).
- Task 12: `./kotlin test -p android --include-module=talks-impl`; `./kotlin build -p android`; compare the Your talk
  previews with Figma `2455:10587`, `2456:9916`, `2456:9957`, `2456:9985`, `2456:10106`, `2456:10166`, `2456:10298`,
  `2456:10460` and `2456:19537`.
- Task 13: `./kotlin test -p android --include-module=talks-impl` (`SubmitTalkViewModelTest`: modes, no draft saved
  while editing, save success, queued, validation jump, failure, discard dialog, closed-call redirect).
- Task 14: `./kotlin test -p android --include-module=talks-impl`; `./kotlin build -p android`; compare the edit-mode
  previews in `SubmitTalkContent.kt` with Figma `2456:19469`, `2456:19496` and `2456:19510`.
- Task 15: `./kotlin test -p android --include-module=home-impl --include-module=shared --include-module=profile-impl`
  (`AppModuleVerifyTest`, `ProfileViewModelTest`); on a device, Home → My talks → Start a new talk → Back, and
  Profile → My talks when signed in (no button as a guest).
- Task 16: `scripts/screenshots.sh -d <serial> --out build/screenshots/pr --flow my-talks --flow submit-talk --flow
  panel-talk --flow panel-invite` folded and unfolded (each its own `--out`), then `scripts/contact-sheets.sh`.

## Changes by task

### Task 1: Contract, status shape and fixtures
- Contract: `PUT` on a `SUBMITTED` talk while the call is open (Pending); `SUBMITTED.editedAt`, `ACCEPTED.submittedAt`
  and `slot`, `DECLINED.submittedAt`.
- Domain `Submitted(at, editedAt)`, `Accepted(submittedAt, slot)`, `Declined(submittedAt)`, and
  `talks/models/TalkSlotDomain.kt`. DTOs, `TalkMappers`, the Room entity and fixtures carry them.
- Room: nullable `editedAt` and `slot*` columns; database version 3 → 4 (destructive fallback, `exportSchema = false`).
- Fixtures: `submittedTalk`, `declinedTalk`, `scheduledTalk` (slot 23 Feb 2027, 15:30Z, "Android254 February meetup").
- The fake and its test needed no change; `TalkDetailsContent.kt` only gained `is` checks.
- Round trips are tested by decoding in the contract test, through the mappers and in the DAO. No test encodes the new
  statuses back to JSON.
- Fix round: lint formatting and removed KDoc on `TalkSlotDto` and the new fixtures. Implementer ran on Sonnet (heavy
  task, as planned).
- Reviewer NOTE: the slot's IDs match no event fixture (see Current state).

### Task 2: List order and starting a chosen talk
- `observeMySubmissions(decidedFirst)`: Room sorts by a status rank in `TalkSubmissionDao`'s paging query; the fake
  sorts with a `listRank` helper.
- `startSubmission(id = null)`: no ID always makes a new draft (the fake's resume-newest path is gone); an ID returns
  that talk or `NotFound`.
- `SubmitTalkViewModelTest` uses a private `StartingTalk` wrapper that starts the chosen draft by ID, until task 6
  passes the key's ID; a new test opens a blank draft when a draft exists.
- Escalated to Sonnet: Haiku ran out of turns partway. A fix round then fixed two `data` tests that didn't compile and
  a `BracesOnIfStatements` lint error in the fake.

### Task 3: Saving and discarding changes to a submitted talk
- `saveChanges` checks the first missing field, then `NotFound`, then `Conflict` (not `Submitted`, or after
  `CallForSpeakers.closesAt`), stores the row with the new pending op `EDIT` (`PENDING_EDIT`) and pushes through PUT.
  `resendUnsynced` re-sends `EDIT` rows. A rejection keeps the edited row `Failed(error)` and `Submitted`.
- `discardChange` fetches the talk, stores it as server-confirmed and reads it back; a failure leaves the row alone.
- Fake: `editError: DomainError?`, a `clock` defaulting to `Fixtures.fixedNow`, and a private `serverCopies` map
  (the last confirmed version) that discard restores from, through `conditions.call` so offline gives `Network`.
- 9 new `core/data` writes tests and 7 fake tests. Implementer ran on Sonnet (heavy task, as planned).
- Reviewer NOTE: the fake doesn't model a queued `saveChanges` (`Pending`); that case is tested only in `core/data`.

### Task 4: Reuse as a new draft
- `reuseAsDraft(id)` on the interface (with KDoc), in `core/data` and in the fake: a fresh ID, the copied fields, no
  panelists and the default `ownRole`, saved through `saveDraft`'s path. `core/data` reads the source from the cache,
  so an uncached ID gives `NotFound`. The fake gives `Unauthorized` when no member is signed in, like its other writes.
- Escalated to Sonnet: Haiku ran out of turns. Its edits were right, and Sonnet added the README lines.
- Reviewer NOTE: the `core/data` test checks only the title among the copied fields; the fake test checks all of them.

### Task 5: StatusTimeline component
- `core/ui/src/components/StatusTimeline.kt`: `StatusTimelineStepState`, `StatusTimelineStep`, `StatusTimeline`,
  `statusTimelineContentDescription`, and `StatusTimelinePreview` (`@Android254ComponentPreviews`). Tested in
  `StatusTimelineTest`.
- Also touched, not in the task's list: `Android254Sizes.kt` (`statusTimelineMarker` 24dp, `statusTimelineStroke`
  2dp; the dot reuses `badgeDot`), 4 `status_timeline_*` strings, and the README's sizes row and component section.
- Colours come from the screenshot (primary for Done and Current; outline for Upcoming and Closed; outlineVariant
  connector) and weren't checked against Figma's variables.
- Fix round: the step Row is intrinsic-height and the marker column fills it, so connectors reach the next step (from
  layout rules; not rendered). README sizes row and preview annotation name fixed.

### Task 6: Keys and opening a chosen talk
- `MyTalksKey` (data object) and `SubmitTalkKey(submissionId: String? = null)` (data class), both registered;
  `screenName` maps them to "MyTalks" and "SubmitTalk".
- `SubmitTalkViewModel(submissionId: TalkSubmissionId?, …)` calls `startSubmission(submissionId)`. Its Koin binding is
  now a `parametersOf` lambda with `params.getOrNull()`, covered by the existing reason comment.
  `SubmitTalkRoute(submissionId)` passes it.
- `HomeViewModel` sends `SubmitTalkKey()`. The test's `StartingTalk` wrapper is gone; tests pass `submissionId`, and a
  new test opens a given draft with its fields.
- Reviewer NOTE: no test asserts a blank draft when `submissionId` is null (task 2's fake test covers it at the
  repository level). Implemented on Sonnet, as planned.

### Task 7: My talks presentation
- `mytalks/MyTalksPresentation.kt`: `MyTalkRow`, `MyTalkTone`, `MyTalksSection`, `section()`, and
  `toMyTalkRow(now, callClosed, closesAt)`. `closesAt` was added because R6 needs the "Edit until" date. The overline
  and supporting line are `List<MyTalkText>` (`Verbatim`, `Text(res, args)`, `Plural(res, quantity)`); all internal.
- 22 strings and 2 plurals (`talks_mine_*`). A failed sync gets the `Error` icon and tone; "Sends when you're back
  online" appears on queued drafts only.
- Fix round: dates reuse `callClosesLabel` from `submit/PitchStep.kt`; the slot time is EAT (UTC+3, no DST) worked
  out from epoch time, so `talks-impl` didn't need `kotlinx.datetime`.
- Reviewer NOTES: the hours and days relative-time cases check only the argument, not the string key; the slot test
  covers only 6:30 pm, not 12 am/pm or crossing midnight. Implemented on Sonnet (6+ tests).

### Task 8: My talks ViewModel
- `mytalks/viewmodel/MyTalksUiState.kt` (state, `MyTalksItem`, events, effects) and `MyTalksViewModel.kt`, all
  internal; bound with `viewModelOf(::MyTalksViewModel)`.
- `MyTalksItem.Row(row, section)` rather than `Row(MyTalkRow)`: `insertSeparators` needs the section.
- `callClosed` is worked out once in `init`; `rows` reads `observeMySubmissions(decidedFirst = callClosed)`; Retry
  re-subscribes through a counter.
- 6 ViewModel tests: section order open and closed, `offline` following the monitor, and the three navigation effects.
- Reviewer NOTES: Koin gets `Clock` from `PlatformModule`'s `single<Clock>`; no test resolves the ViewModel. No test
  covers Retry. Implemented on Sonnet, as planned.

### Task 9: My talks screen
- `mytalks/MyTalksContent.kt` (top bar, open/offline/closed note with closed taking precedence, Start a new talk,
  section headers from the paged `Header` items, rows, Loading with 4 skeleton rows, Empty, Error, and the previews
  through one provider) and `mytalks/MyTalksRoute.kt`; `navigation<MyTalksKey> { MyTalksRoute() }` in `TalksModule`.
- `MyTalksRoute()` takes no parameters and navigates through `LocalNavigator` (push, goBack) like `TalkDetailsRoute`
  and `JobBoardRoute`, not the task's `MyTalksRoute(onNavigate, onBack)`.
- Start a new talk also shows during Loading and Error while the call is open; Empty drops its action once closed.
- Implemented on Sonnet; the first run ran out of turns after writing the code, and a second verified it (build,
  tests and lint pass) without changes. Previews still need comparing with Figma.

### Task 10: Your talk presentation
- `details/TalkDetailsPresentation.kt`: `badge(closesAt)`, `note(callClosed, closesAt)` (null for drafts),
  `actions(callClosed)` as `TalkAction(kind, style)`, `metaLine()`, and `timeline(now, closesAt)`. The date
  parameters were added because the text needs "Wed, 10 Feb".
- `timeline()` returns `List<TalkTimelineStep>` (`MyTalkText` title and supporting text, plus a
  `StatusTimelineStepState`), not the task's `List<StatusTimelineStep>`, so every line is a string resource
  (`talks_your_timeline_*`) for Kiswahili later. Task 12 resolves them.
- A rejected change wins over the call state: the "Submitted · Not sent" badge, the error note (with or without the
  field) and Discard change and Fix and resend. "<Field> was rejected" capitalises the raw `Validation.field`.
- `@Suppress("LargeClass")` with a reason comment on `Android254Strings`: the new keys pushed it past detekt's limit.
- Fix round: full badge, note, action and five-step assertions for every state; the timeline text moved to resources.
- Reviewer NOTES: `yearOf` hand-rolls the year with a fixed +3 h, duplicating `callClosesLabel`'s arithmetic;
  extract a shared date helper later. Mapping field keys to labels can wait for the Kiswahili work.

### Task 11: Your talk ViewModel
- Moved `TalkDetailsUiState`, `TalkDetailsViewModel` and its test into `details/viewmodel/`. The ViewModel takes
  `ShareService` and `clock`, and `Loaded` gains `callClosed` and `closesAt` (with defaults, so previews are
  unchanged). The Koin lambda passes four `get()`s.
- Effects: `Navigate(key)`, `ReplaceWith(key)`, and `ShowToast(DiscardFailed | ReuseFailed)`. `ReuseFailed` wasn't in
  the task. The share text follows R9 and uses `callClosesLabel(slot.startsAt)` for the date.
- `talks-impl/module.yaml` now depends on `//core/platform` and `//feature/events/events-api`.
- 7 ViewModel tests. The discard-online result is checked against the repository, because the fake's
  `observeSubmission` emits only once.
- Fix round: `AppModuleTest` expected 15 navigation entries; task 9's `MyTalksKey` entry made it 16 (task 9's review
  didn't run `shared`).

### Task 12: Your talk screen
- Rebuilt `TalkDetailsContent` as "Your talk": badge, title, meta line, note, the "Your session" card for a slot,
  Abstract, Topics, "PROGRESS" with `StatusTimeline`, Outline, Panel speakers, Resources and a `BottomActionBar`.
  The sections live in `TalkDetailsSections.kt`. Loading and Error are unchanged.
- `TalkDetailsRoute` handles `Navigate`, `ReplaceWith` (`goBack()` then `push`, with a one-line comment why) and both
  failure toasts (2 new strings).
- `TalkDetailsPresentation.kt` gains `TalkResource` and `slotLabel()`; `MyTalksContent`'s `joined()` and `resolve()`
  became `internal` so the sections can reuse them.
- Previews: `@Android254ScreenPreviews` with a provider over every R8 state, plus panel, Loading and Error, at a fixed
  `previewNow`.
- Fix round: `./kotlin build -p android` failed in `profile-impl`, broken since task 1's status change (`Accepted` and
  `Declined` used as objects, a non-exhaustive `when`) and task 6 (`SubmitTalkKey` without `()`). Fixed without
  changing what Profile shows.
- Review notes: topic chips get `onClick = {}`, so they may read as tappable (check with TalkBack); previews still
  need comparing with the Figma frames by a person.

### Task 13: Edit talk ViewModel
- `SubmitTalkUiState.kt`: `SubmitMode` (`NewTalk`, `Draft`, `EditSubmitted`), `mode`, `hasUnsavedChanges`,
  `showDiscardDialog`; events `CancelClicked`, `KeepEditingClicked`, `DiscardClicked`; effect `ReplaceWith`; messages
  `ChangesSaved` and `ChangesSaveFailed`.
- `SubmitTalkViewModel`: takes `clock: Clock = Clock.System` (no `TalksModule` change). In `EditSubmitted`, Continue only
  advances, SaveDraft is ignored and the invite sheet opens without saving. The last step calls `saveChanges`
  (`onSuccess`/`onFailure`). `hasUnsavedChanges` compares with a baseline taken after load.
- Outside the file list: `SubmitTalkRoute.kt` handles `ReplaceWith` and the two toasts (`ChangesSaved` on the
  app-scoped toast so it survives the close), with two new strings, "Changes saved. Reviewers see the new version." and
  "Save failed". The reviewer accepted this: the `when`s must stay exhaustive.
- The existing `Back` event is kept, not renamed to `BackClicked`; it goes through the discard check on step 1.
  Task 14 wires system back to `Back`.
- Accepted and Declined talks also send `ReplaceWith(TalkDetailsKey)` on open, since they can't be edited.
- The queued case is tested with a delegating repository wrapper that returns `Pending`; the fake doesn't model it.
  No "Save changes" analytics event.
- Fix round: `saveChanges` handling moved to `onSuccess`/`onFailure`; new KDoc removed (only `@param`/`@property` kept).
- Reviewer NOTE: `load()` still branches with `when (… startSubmission(…)) is DomainResult.Success` (pre-existing).

### Task 14: Edit talk screen
- `SubmitTalkContent.kt`: in `EditSubmitted` mode, top bar "Edit talk", the "Submitted · Edit until …" badge under the
  step header on every step, "Save changes" on the last step, and the `ConfirmDialog` ("Discard your changes?",
  "Keep editing", destructive "Discard") driven by `showDiscardDialog`. `PitchStep.kt`: "Update your pitch" with the
  R10 intro.
- The bottom bar's secondary button in edit mode is "Cancel" (`CancelClicked`) on step 1 and "Back" (`Back`) on later
  steps, replacing Save draft; the bar had no Back button to replace. `SubmitLayout.kt` is unchanged.
- `SubmitTalkRoute.kt`: `NavigationBackHandler` sends `Back`, enabled only in edit mode. On a later step back goes one
  step back; only leaving from step 1 asks to discard.
- 11 `talks_edit_*` strings; three edit-mode previews (step 1, last step, dialog) in the existing provider.
- Reviewer NOTEs: previews not compared with Figma `2456:19469`, `2456:19496`, `2456:19510` (a person must); check
  "Back" on later steps against step 4. The dialog preview may not render in a screenshot (`Dialog` window).

### Task 15: Entry points
- `HomeViewModel`: Submit a talk sends `Navigate(MyTalksKey)`; `HomeViewModelTest` asserts it.
- The task's file list was stale: `PlaceholderRootViewModel` no longer exists (phase 32 replaced the Profile
  placeholder). The "My talks" button went into `ProfileDebugSection` beside "Panel invite (demo)" as
  `ProfileEvent.MyTalksClicked` (`ProfileUiState`, `ProfileViewModel`, `ProfileContent`, `ProfileSections`), using the
  existing `TalksMineTitle` string, tested in `ProfileViewModelTest`.
- `docs/architecture.md`: the "no My talks list yet" decision replaced with a dated (2026-12-16) My talks line.
- On-device check: done inside task 16's my-talks flow.
- Fix round (user decisions, Sonnet): the `AppModuleTest` step is done with Koin's `appModule.verify(extraTypes = …)`
  in `shared/test@android/di/AppModuleVerifyTest.kt` (`koin-test` added to `libs.versions.toml` and `shared`'s
  Android test dependencies). It checks every constructor dependency, `talksModule` included, without creating
  anything, so `SecureDataStore`'s `Context` and `MyTalksViewModel` being `internal` don't matter. Shown to fail on a
  temporarily broken `TalkDetailsViewModel` dependency, then reverted. `shared/test/AppModuleTest.kt` is unchanged.
- Fix round: Profile's My talks button shows only to signed-in users (`ProfileUiState.showMyTalks = header != null`),
  hidden for guests and on error; `ProfileViewModelTest` covers signed-in, guest, error and retry. It still sits in
  `ProfileDebugSection`, whose name no longer fits.

### Task 16: Screenshot flow and full checks
- `Fixtures.scheduledTalk`'s slot now points at `meetup`/`onDeviceTalk` ("Hall A, Westlands Tech Hub"); two
  presentation tests updated for the new dates.
- New `.maestro/flows/my-talks.yaml`: My talks, Your talk, Edit talk step 1 (3 shots), then task 15's device check
  (Start a new talk → Back, Profile shows "My talks"). Listed in `docs/screenshots.md`; skill shot counts updated.
- Differs from the task text: Home's Submit a talk now opens My talks, so `open-call-for-speakers.yaml` taps the
  demo draft row, not "Start a new talk", which keeps the prefilled shots in submit-talk (still 8), panel-talk and
  panel-invite. `submit-talk.yaml` only gained a comment.
- Fix round: after leaving My talks the flow waits for the bottom-nav "Profile", not the chapter switcher, which can
  scroll off Home.
- Device run (Pixel Fold, 2026-12-19): my-talks, submit-talk, panel-talk and panel-invite pass folded and unfolded,
  light/dark × 1.0/2.0 (32 runs). Contact sheets in `build/screenshots/pr` and `build/screenshots/pr-unfolded`.
  Task 15's device check passed inside my-talks.
- The USB link dropped five times; runs were split per theme and font so a drop loses one chunk.
- Reviewer NOTE: the "Profile" wait matches any "Profile" text, not only the nav tab.

## Deviations from spec

- R3: `discardChange` returns the talk with `sync = Pending`, not `Synced`, when one of its invites is still queued.
  This follows the existing rule that a talk with a queued invite isn't settled, and it keeps the invite. The KDoc
  doesn't say so yet, and no test covers this case.
- R8: the timeline's Submitted step shows the date without a year ("Thu, 3 Dec"), while Figma shows
  "Thu, 3 Dec 2026". R8 only says "the submit date". The year appears only on "Call closed" ("Wed, 10 Feb 2027").
