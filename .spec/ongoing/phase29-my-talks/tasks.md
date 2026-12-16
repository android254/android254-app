# Phase 29: Tasks

Figma file `DsYW3jrxkn1IyYGIQKwstT`, section "My talks (new)" `2455:8351`. Read the frames with the Figma MCP tools
(`get_screenshot`) when a task names them. UI tasks read `core/ui/README.md` and `core/platform/README.md` first.
Strings go in `core/ui/composeResources/values/strings.xml` and `core/ui/src/resources/Android254Strings.kt`.

```
1. Contract, status shape and fixtures
   ├─> 2. List order and starting a chosen talk
   │     ├─> 3. Saving and discarding changes ──┐
   │     └─> 4. Reuse as a new draft ───────────┤
   │                                            │
5. StatusTimeline component (core/ui) ──────────┤
                                                │
2 ─> 6. Keys and opening a chosen talk          │
1 ─> 7. My talks presentation                   │
6, 7 ─> 8. My talks ViewModel ─> 9. My talks screen
1 ─> 10. Your talk presentation                 │
3, 4, 6, 10 ─> 11. Your talk ViewModel ─> 12. Your talk screen (needs 5)
3, 6 ─> 13. Edit talk ViewModel ─> 14. Edit talk screen
9, 12, 14 ─> 15. Entry points ─> 16. Screenshot flow and full checks
```

---

### Task 1: Contract, status shape and fixtures
**Serves:** R1
**Files:** `docs/api/contract.md` (edit), `core/domain/src/talks/TalkSubmission.kt` (edit), `core/domain/src/talks/models/TalkSlotDomain.kt` (new), `core/network/src/talks/TalkDtos.kt` (edit), `core/network/test/talks/TalkSubmissionsApiContractTest.kt` (edit), `core/local/src/talks/TalkSubmissionEntity.kt` (edit), `core/local/test/talks/TalkSubmissionDaoTest.kt` (edit), `core/data/src/talks/TalkMappers.kt` (edit), `core/data/test/talks/OfflineFirstTalkSubmissionRepositoryTest.kt` (edit), `core/testing/src/fixtures/CommunityFixtures.kt` (edit), `core/testing/src/fixtures/Fixtures.kt` (edit), `core/testing/src/fakes/FakeTalkSubmissionRepository.kt` (edit), `core/testing/test/fakes/FakeTalkSubmissionRepositoryTest.kt` (edit), `feature/talks/talks-impl/src/details/TalkDetailsContent.kt` (edit), `core/domain/README.md`, `core/network/README.md`, `core/local/README.md`, `core/testing/README.md` (edit)
**Pattern:** `core/domain/src/talks/PanelInvitation.kt`

Heavy task: run the implementer on Sonnet.

- [x] In the contract's Talk submissions section: let `PUT /v1/me/talk-submissions/{id}` take a `SUBMITTED` talk while the call is open (it stays `SUBMITTED` with `editedAt` set, every submit field is checked, and the reply is `CONFLICT` after the call closes), and mark this Pending. Change the `TalkSubmissionStatus` cases to `SUBMITTED { at, editedAt? }`, `ACCEPTED { submittedAt, slot? }` and `DECLINED { submittedAt }`, and document `slot` (`eventId`, `sessionId`, `eventTitle`, `startsAt`, `venueName`). Add a dated entry to the change log at the top.
- [x] Domain: `TalkSubmissionStatus.Submitted(at, editedAt: Instant? = null)`, `Accepted(submittedAt: Instant, slot: TalkSlotDomain? = null)`, `Declined(submittedAt: Instant)`, and `data class TalkSlotDomain(eventId: EventId, sessionId: SessionId, eventTitle: String, startsAt: Instant, venueName: String)`. Update the existing KDoc so it stays true.
- [x] Carry the new fields through the DTOs, `TalkMappers` (both ways), the Room entity and the fake. Fix every `when` on the status, including `TalkDetailsContent.kt`, without changing what that screen shows.
- [x] Fixtures: keep `draftTalk`, `submittedPanel` and `acceptedTalk` (no slot), and add `submittedTalk` (a Full session, not a panel, submitted 3 Dec 2026), `declinedTalk` (a Lightning talk) and `scheduledTalk` (accepted, with a slot on the 23 Feb 2027 meetup at 18:30 EAT, "Main hall, iHub Nairobi"). Add them to `talkSubmissions` and expose them on `Fixtures`.
- [x] Tests: round-trip each status (with and without `editedAt` and `slot`) in the contract test, the DAO test and the repository test.
- [x] Check: `./kotlin test -p android --include-module=domain --include-module=network --include-module=local --include-module=data --include-module=testing --include-module=talks-impl`
- [x] Commit: `feat(talks): edited, accepted and declined talks carry their dates and slot`

### Task 2: List order and starting a chosen talk
**Serves:** R2
**Files:** `core/domain/src/repository/TalkSubmissionRepository.kt` (edit), `core/local/src/talks/TalkSubmissionDao.kt` (edit), `core/local/test/talks/TalkSubmissionDaoTest.kt` (edit), `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (edit), `core/data/test/talks/OfflineFirstTalkSubmissionRepositoryTest.kt` (edit), `core/data/test/talks/OfflineFirstTalkSubmissionStartTest.kt` (edit), `core/testing/src/fakes/FakeTalkSubmissionRepository.kt` (edit), `core/testing/test/fakes/FakeTalkSubmissionRepositoryTest.kt` (edit), `feature/talks/talks-impl/test/submit/SubmitTalkViewModelTest.kt` (edit), `core/domain/README.md`, `core/data/README.md` (edit)
**Pattern:** `core/data/test/talks/OfflineFirstTalkSubmissionStartTest.kt`

- [x] `observeMySubmissions(decidedFirst: Boolean = false)`: Drafts, Submitted, Accepted, Declined, each most recently changed first; with `decidedFirst`, Accepted, Declined, Submitted, Drafts. In Room, sort with a status rank in the paging query. Unsynced rows keep their place inside their group.
- [x] `startSubmission(id: TalkSubmissionId? = null)`: with no ID, always a new draft (fresh ID, `FullSession`, blank, prefilled `priorSpeaking` for a returning speaker); with an ID, that talk in any status, or `Failure(NotFound)`. `isReturningSpeaker` is unchanged. Update the KDoc.
- [x] Tests: the order for both values, in the fake and in `core/data`; a new draft is returned when a draft already exists; a given ID returns that talk; an unknown ID gives `NotFound`.
- [x] Update `SubmitTalkViewModelTest` cases that relied on resuming the newest draft, so they assert the new behaviour.
- [x] Check: `./kotlin test -p android --include-module=local --include-module=data --include-module=testing --include-module=talks-impl`
- [x] Commit: `feat(talks): group my submissions by status and start a chosen talk`

### Task 3: Saving and discarding changes to a submitted talk
**Serves:** R3
**Files:** `core/domain/src/repository/TalkSubmissionRepository.kt` (edit), `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (edit), `core/data/src/talks/TalkMappers.kt` (edit), `core/data/test/talks/OfflineFirstTalkSubmissionWritesTest.kt` (edit), `core/testing/src/fakes/FakeTalkSubmissionRepository.kt` (edit), `core/testing/test/fakes/FakeTalkSubmissionRepositoryTest.kt` (edit), `core/domain/README.md`, `core/data/README.md`, `core/testing/README.md` (edit)
**Pattern:** `saveDraft` in `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt`

Heavy task: run the implementer on Sonnet.

- [x] Add `suspend fun saveChanges(submission: TalkSubmission): DomainResult<TalkSubmission>` with KDoc: `Failure(Validation(field))` for the first missing field before storing anything; `Failure(Conflict)` when the talk isn't `Submitted` or `now` is after `CallForSpeakers.closesAt`; otherwise store and push through `PUT` like `saveDraft`, returning `Submitted(at, editedAt = now)`, `Synced` or `Pending`. On rejection, keep the edited talk with `sync = Failed(error)`.
- [x] Add `suspend fun discardChange(id: TalkSubmissionId): DomainResult<TalkSubmission>`: fetch the talk, replace the local row and return it `Synced`; `Failure(Network)` offline, leaving the row as it was.
- [x] Add the pending op `EDIT` (next to `PENDING_SAVE_THEN_SUBMIT`) and re-send it in `resendUnsynced()`.
- [x] Fake: implement both functions, with an `editError: DomainError?` switch (off by default) that rejects `saveChanges` with `sync = Failed(error)`.
- [x] Tests (fake and `core/data`): success, queued, rejected, missing field, closed call (a fixed clock after 10 Feb), not submitted, re-sent by `resendUnsynced`, and discard online and offline.
- [x] Check: `./kotlin test -p android --include-module=data --include-module=testing`
- [x] Commit: `feat(talks): save and discard changes to a submitted talk`

### Task 4: Reuse as a new draft
**Serves:** R4
**Files:** `core/domain/src/repository/TalkSubmissionRepository.kt` (edit), `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt` (edit), `core/data/test/talks/OfflineFirstTalkSubmissionWritesTest.kt` (edit), `core/testing/src/fakes/FakeTalkSubmissionRepository.kt` (edit), `core/testing/test/fakes/FakeTalkSubmissionRepositoryTest.kt` (edit), `core/domain/README.md`, `core/data/README.md` (edit)
**Pattern:** `startSubmission` in `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt`

- [x] Add `suspend fun reuseAsDraft(id: TalkSubmissionId): DomainResult<TalkSubmission>` with KDoc: a new `Draft(lastSavedAt = now)` with a fresh ID, copying title, format, abstract, outline, level, topics, material links, prior speaking and first-time flag; no panelists, default `ownRole`; saved through `saveDraft`'s path. `Failure(NotFound)` for an unknown ID.
- [x] Implement it in the fake and in `core/data`.
- [x] Tests: reusing `Fixtures.declinedTalk` gives a draft with a new ID, the copied fields and no panelists, and it appears in `observeMySubmissions()`; an unknown ID gives `NotFound`.
- [x] Check: `./kotlin test -p android --include-module=data --include-module=testing`
- [x] Commit: `feat(talks): reuse a talk as a new draft`

### Task 5: StatusTimeline component
**Serves:** R5
**Files:** `core/ui/src/components/StatusTimeline.kt` (new), `core/ui/test/components/StatusTimelineTest.kt` (new), `core/ui/README.md` (edit)
**Pattern:** `core/ui/src/components/StepProgressHeader.kt`

Figma: `TalkStatusStep` `2455:10586`, and the timeline in `2456:9916`.

- [x] Add `enum class StatusTimelineStepState { Done, Current, Upcoming, Closed }`, `data class StatusTimelineStep(title: String, supporting: String?, state: StatusTimelineStepState)` and `@Composable fun StatusTimeline(steps: List<StatusTimelineStep>, modifier: Modifier = Modifier)`. Draw a 24dp marker (Done: filled primary circle with a check; Current: primary ring with a dot; Upcoming: outline ring; Closed: outline ring with a cross), a connector to the next step (primary after Done, outline otherwise), the title in `titleSmall` and the supporting line in `bodyMedium`. Use theme tokens only.
- [x] Merge each step for TalkBack as "<title>, <state label>, <supporting>", with state labels "done", "current", "not started" and "closed" from string resources.
- [x] Add a pure helper `statusTimelineContentDescription(step, stateLabel)` and test it in `StatusTimelineTest`.
- [x] `StatusTimelinePreview` at the bottom of the file with `@Android254ComponentPreviews`, showing all four states.
- [x] Document it in `core/ui/README.md` under the components list.
- [x] Check: `./kotlin test -p android --include-module=ui`; compare the preview with `2455:10586`
- [x] Commit: `feat(ui): StatusTimeline component`

### Task 6: Keys and opening a chosen talk
**Serves:** R11, R2
**Files:** `feature/talks/talks-api/src/TalksKeys.kt` (edit), `shared/src/navigation/AppKeys.kt` (edit), `shared/test/navigation/TalksKeysTest.kt` (edit), `feature/talks/talks-impl/src/TalksModule.kt` (edit), `feature/talks/talks-impl/src/submit/SubmitTalkRoute.kt` (edit), `feature/talks/talks-impl/src/submit/SubmitTalkViewModel.kt` (edit), `feature/talks/talks-impl/test/submit/SubmitTalkViewModelTest.kt` (edit), `feature/home/home-impl/src/home/viewmodel/HomeViewModel.kt` (edit), `feature/home/home-impl/test/home/viewmodel/HomeViewModelTest.kt` (edit)
**Pattern:** `TalkDetailsKey` in `feature/talks/talks-api/src/TalksKeys.kt`

- [x] Add `@Serializable data object MyTalksKey : NavKey` and change `SubmitTalkKey` to `@Serializable data class SubmitTalkKey(val submissionId: String? = null) : NavKey`. Register both in `talksKeyRegistration`, and map `MyTalksKey` to the screen name "MyTalks" in `AppKeys.kt`.
- [x] Pass the key's ID to `SubmitTalkViewModel` (a `parametersOf` lambda in `TalksModule`, with the existing one-line comment style), which calls `startSubmission(id)`.
- [x] Update `HomeViewModel` to send `SubmitTalkKey()` for now (task 15 switches it to My talks), and fix its test.
- [x] Tests: `TalksKeysTest` round-trips `MyTalksKey` and `SubmitTalkKey` with and without an ID and checks both screen names; `SubmitTalkViewModelTest` opens a given draft by ID with its fields, and starts a blank draft without one.
- [x] Check: `./kotlin test -p android --include-module=talks-impl --include-module=home-impl --include-module=shared`
- [x] Commit: `feat(talks): My talks key and opening a chosen talk in the form`

### Task 7: My talks presentation
**Serves:** R6
**Files:** `feature/talks/talks-impl/src/mytalks/MyTalksPresentation.kt` (new), `feature/talks/talks-impl/test/mytalks/MyTalksPresentationTest.kt` (new), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/events/events-impl/src/detail/EventDetailPresentation.kt`

- [x] Add `data class MyTalkRow(id, title, icon, tone, overline, supporting, opensForm: Boolean)` and `fun TalkSubmission.toMyTalkRow(now: Instant, callClosed: Boolean): MyTalkRow` (with strings passed in, or as resource keys plus arguments, following `EventDetailPresentation`), giving every case in R6: icons `Edit`/`Groups`/`Schedule`/`CheckCircle`/`Info`/`Error`, tone Normal or Error, the relative "saved" time, the panel "Waiting for <n> speaker(s) to accept", "<n> field(s) left", "Ready to submit", the slot line, closed-call text, Sending and Not sent/Not saved. `opensForm` is true for drafts only.
- [x] Add `enum class MyTalksSection { Drafts, Submitted, Decided }` and `fun TalkSubmission.section()`.
- [x] Tests: assert the row for each fixture and each sync state, the relative times (just now, 5 min, 2 h, yesterday, 9 days), singular and plural counts, and both call states.
- [x] Check: `./kotlin test -p android --include-module=talks-impl`
- [x] Commit: `feat(talks): My talks row presentation`

### Task 8: My talks ViewModel
**Serves:** R7
**Files:** `feature/talks/talks-impl/src/mytalks/viewmodel/MyTalksUiState.kt` (new), `feature/talks/talks-impl/src/mytalks/viewmodel/MyTalksViewModel.kt` (new), `feature/talks/talks-impl/test/mytalks/viewmodel/MyTalksViewModelTest.kt` (new), `feature/talks/talks-impl/src/TalksModule.kt` (edit)
**Pattern:** `feature/jobs/jobs-impl/src/board/JobBoardViewModel.kt`

- [x] `MyTalksUiState(callClosed: Boolean, offline: Boolean, closesAt: Instant)`, with `rows: Flow<PagingData<MyTalksItem>>` exposed by the ViewModel, where `MyTalksItem` is a `Header(section)` or a `Row(MyTalkRow)`; headers come from `insertSeparators` when the section changes. `sealed interface MyTalksEvent` (`StartNewTalkClicked`, `RowClicked(id, opensForm)`, `RetryClicked`) and `sealed interface MyTalksEffect` (`Navigate(key)`).
- [x] `MyTalksViewModel(repository, connectivity: ConnectivityMonitor, clock: Clock = Clock.System)` extends `Android254ViewModel`; reads `observeMySubmissions(decidedFirst = callClosed)`. Start a new talk sends `Navigate(SubmitTalkKey())`; a draft row `Navigate(SubmitTalkKey(id))`; any other `Navigate(TalkDetailsKey(id))`.
- [x] Register it with `viewModelOf(::MyTalksViewModel)` in `TalksModule`.
- [x] Tests on fakes (`asSnapshot`, a fixed clock, `FakeConnectivityMonitor`): sections and order while open and after closing, `offline` following the monitor, and the three navigation effects.
- [x] Check: `./kotlin test -p android --include-module=talks-impl`
- [x] Commit: `feat(talks): My talks ViewModel`

### Task 9: My talks screen
**Serves:** R7, NF1
**Files:** `feature/talks/talks-impl/src/mytalks/MyTalksRoute.kt` (new), `feature/talks/talks-impl/src/mytalks/MyTalksContent.kt` (new), `feature/talks/talks-impl/src/TalksModule.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/jobs/jobs-impl/src/board/JobBoardContent.kt`

Figma: Default `2455:8352`, Full scroll `2456:8512`, 412 `2456:8540`, Dark `2456:8560`, Empty `2456:8580`, Error `2456:8635`, Loading `2456:8680`, Call closed `2456:8734`, Changes not sent `2456:8822`.

- [x] `MyTalksContent(state, items: LazyPagingItems<MyTalksItem>, onEvent, onBack)` with `Android254Scaffold`, a top bar "My talks" with Back, the `InlineNote` for open, offline or closed, the filled "Start a new talk" button while open, `SectionHeader`s and `ListItem` rows (`ListItemIcon`, the overline as `status`, a `ChevronRight` trailing), and the Loading (`SkeletonListItem`), Empty and Error (`StateMessage`) states from R7.
- [x] `MyTalksRoute(onNavigate, onBack)` with `val viewModel: MyTalksViewModel = koinViewModel()`, collecting effects. Register `navigation<MyTalksKey> { MyTalksRoute(...) }` in `TalksModule`.
- [x] Previews at the bottom with `@Android254ScreenPreviews` through a `@PreviewParameter` provider: Default, Call closed, Changes not sent (offline, with Sending and Not sent rows), Empty, Error and Loading, using `PagingData.from` on fixtures.
- [x] Check: `./kotlin test -p android --include-module=talks-impl`; `./kotlin build -p android`; compare the previews with the Figma frames
- [x] Commit: `feat(talks): My talks screen`

### Task 10: Your talk presentation
**Serves:** R8
**Files:** `feature/talks/talks-impl/src/details/TalkDetailsPresentation.kt` (new), `feature/talks/talks-impl/test/details/TalkDetailsPresentationTest.kt` (new), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/events/events-impl/src/detail/EventDetailPresentation.kt`

- [x] `fun TalkSubmission.badge(...)`, `fun TalkSubmission.note(callClosed)`, `fun TalkSubmission.actions(callClosed): List<TalkAction>` (`EditTalk`, `DiscardChange`, `FixAndResend`, `ShareNews`, `ViewSession`, `ReuseAsDraft`, each Filled or Outlined) and `fun TalkSubmission.timeline(now, closesAt): List<StatusTimelineStep>`, giving every badge, note, action and step listed in R8, and the meta line (format · minutes · level).
- [x] Tests: every state in R8 (Submitted open, closed, queued, rejected with and without a field, edited; Accepted with and without a slot; Declined), asserting badge text and tone, note, actions in order and every timeline step's title, supporting line and state.
- [x] Check: `./kotlin test -p android --include-module=talks-impl`
- [x] Commit: `feat(talks): Your talk status presentation`

### Task 11: Your talk ViewModel
**Serves:** R9, NF2
**Files:** `feature/talks/talks-impl/src/details/viewmodel/TalkDetailsUiState.kt` (new, moved from `details/`), `feature/talks/talks-impl/src/details/viewmodel/TalkDetailsViewModel.kt` (new, moved from `details/`), `feature/talks/talks-impl/test/details/viewmodel/TalkDetailsViewModelTest.kt` (new, moved from `test/details/`), `feature/talks/talks-impl/src/details/TalkDetailsRoute.kt` (edit), `feature/talks/talks-impl/src/TalksModule.kt` (edit)
**Pattern:** `feature/events/events-impl/src/detail/viewmodel/`

- [x] Move the ViewModel, UiState and test into `viewmodel/` folders (package `…details.viewmodel`), as `.claude/rules/code-structure.md` asks for rewritten screens.
- [x] Add `ShareService` and `clock: Clock = Clock.System` to the ViewModel and put `callClosed` in the state. Events: `EditClicked`, `FixAndResendClicked` (both `Navigate(SubmitTalkKey(id))`), `DiscardChangeClicked` (`discardChange`, failure as the error toast effect), `ShareNewsClicked` (`shareText` with R9's text), `ViewSessionClicked` (`Navigate(EventDetailKey(slot.eventId))`), `ReuseClicked` (`reuseAsDraft`, then `ReplaceWith(SubmitTalkKey(newId))`).
- [x] Add `//feature/events/events-api` to `talks-impl`'s `module.yaml` dependencies if `EventDetailKey` isn't reachable yet.
- [x] Tests on fakes: each event's effect, the shared text with and without a slot (`FakeShareService.shared`), discard online (the talk is `Synced` again) and offline (toast, talk unchanged), and reuse (a new draft exists in the fake).
- [x] Check: `./kotlin test -p android --include-module=talks-impl`
- [x] Commit: `feat(talks): Your talk actions`

### Task 12: Your talk screen
**Serves:** R8, NF1
**Files:** `feature/talks/talks-impl/src/details/TalkDetailsContent.kt` (edit), `feature/talks/talks-impl/src/details/TalkDetailsSections.kt` (new), `feature/talks/talks-impl/src/details/TalkDetailsRoute.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/events/events-impl/src/detail/EventDetailContent.kt`

Figma: Submitted `2455:10587`, Full scroll `2456:9916`, Dark `2456:9957`, Editing closed `2456:9985`, Changes not sent `2456:10106`, Accepted `2456:10166`, Scheduled `2456:10298`, Not selected `2456:10460`, Changes saved `2456:19537`.

- [x] Rebuild the screen as "Your talk": `StatusBadge`, title, meta line, `InlineNote`, the "Your session" card for a slot, Abstract, Topics (`Chip`s), the "PROGRESS" `SectionHeader` with "Where your talk is" and `StatusTimeline`, Outline (numbered takeaways), then Panel speakers and Resources when present, and a `BottomActionBar` with the state's actions. Put the sections in `TalkDetailsSections.kt`, each taking only the fields it needs.
- [x] Keep Loading and Error as they are.
- [x] Previews at the bottom with `@Android254ScreenPreviews` and a provider over every R8 state, built from fixtures with a fixed `now`.
- [x] Check: `./kotlin test -p android --include-module=talks-impl`; `./kotlin build -p android`; compare the previews with the Figma frames
- [x] Commit: `feat(talks): Your talk screen with progress timeline`

### Task 13: Edit talk ViewModel
**Serves:** R10, NF2
**Files:** `feature/talks/talks-impl/src/submit/SubmitTalkUiState.kt` (edit), `feature/talks/talks-impl/src/submit/SubmitTalkViewModel.kt` (edit), `feature/talks/talks-impl/test/submit/SubmitTalkViewModelTest.kt` (edit)
**Pattern:** the submit handling in `feature/talks/talks-impl/src/submit/SubmitTalkViewModel.kt`

- [x] Add `mode: SubmitMode` (`NewTalk`, `Draft`, `EditSubmitted`) to the state, set from the loaded talk's status. In `EditSubmitted`, don't save drafts along the way, and track `hasUnsavedChanges` against the loaded talk.
- [x] The last step's action calls `saveChanges`: `Validation(field)` jumps to that field's step with its error; success (queued included) sends `ReplaceWith(TalkDetailsKey(id))` and the "Changes saved. Reviewers see the new version." toast; other failures show "Save failed".
- [x] Leaving (`BackClicked`/`CancelClicked`) with unsaved changes sets `showDiscardDialog`; `KeepEditingClicked` hides it, and `DiscardClicked` sends `Close`. Without changes, `Close` straight away.
- [x] Opening a submitted talk after `CallForSpeakers.closesAt` (fixed clock) sends `ReplaceWith(TalkDetailsKey(id))`.
- [x] Tests on fakes: mode for each status, no draft saved while editing, save success, queued, validation jump, failure, the discard dialog paths, and the closed-call redirect.
- [x] Check: `./kotlin test -p android --include-module=talks-impl`
- [x] Commit: `feat(talks): edit a submitted talk until the call closes`

### Task 14: Edit talk screen
**Serves:** R10, NF1
**Files:** `feature/talks/talks-impl/src/submit/SubmitTalkContent.kt` (edit), `feature/talks/talks-impl/src/submit/SubmitLayout.kt` (edit), `feature/talks/talks-impl/src/submit/PitchStep.kt` (edit), `feature/talks/talks-impl/src/submit/SubmitTalkRoute.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/talks/talks-impl/src/submit/SubmitTalkContent.kt`

Figma: Step 1 `2456:19469`, Step 4 `2456:19496`, Discard changes `2456:19510`.

- [ ] In `EditSubmitted` mode: top bar "Edit talk", the "Submitted · Edit until Wed, 10 Feb" `StatusBadge` under the step header, step 1 heading "Update your pitch" with the R10 intro, "Cancel" in place of Back on step 1, and "Save changes" on the last step.
- [ ] Show `ConfirmDialog` "Discard your changes?" with the R10 text, "Keep editing" and a destructive "Discard", and route system back through `BackClicked`.
- [ ] Add edit-mode previews (step 1, last step, and the dialog) to the existing preview provider.
- [ ] Check: `./kotlin test -p android --include-module=talks-impl`; `./kotlin build -p android`; compare the previews with the Figma frames
- [ ] Commit: `feat(talks): Edit talk screen and discard dialog`

### Task 15: Entry points
**Serves:** R11
**Files:** `feature/home/home-impl/src/home/viewmodel/HomeViewModel.kt` (edit), `feature/home/home-impl/test/home/viewmodel/HomeViewModelTest.kt` (edit), `shared/src/navigation/PlaceholderRootViewModel.kt` (edit), `shared/src/navigation/PlaceholderScreens.kt` (edit), `shared/test/navigation/PlaceholderRootViewModelTest.kt` (edit), `shared/test/AppModuleTest.kt` (edit), `docs/architecture.md` (edit)
**Pattern:** `PanelInviteDemoClicked` in `shared/src/navigation/PlaceholderRootViewModel.kt`

- [ ] Home's Submit a talk shortcut sends `Navigate(MyTalksKey)`.
- [ ] The Profile placeholder shows a "My talks" row (as it shows "Panel invite (demo)") that sends `Navigate(MyTalksKey)`.
- [ ] Make sure `AppModuleTest` resolves `MyTalksViewModel` and the changed `TalkDetailsViewModel`.
- [ ] In `docs/architecture.md`, replace the decision "A submit lands on read-only Talk details; there's no My talks list yet" with one line on My talks, dated today.
- [ ] Tests: `HomeViewModelTest` and `PlaceholderRootViewModelTest` assert `MyTalksKey`.
- [ ] Check: `./kotlin test -p android --include-module=home-impl --include-module=shared`; on a device, Home → My talks → Start a new talk → Back
- [ ] Commit: `feat(talks): open My talks from Home and Profile`

### Task 16: Screenshot flow and full checks
**Serves:** R12
**Files:** `.maestro/flows/my-talks.yaml` (new), `.maestro/flows/submit-talk.yaml` (edit), `docs/screenshots.md` (edit)
**Pattern:** `.maestro/flows/submit-talk.yaml`
**Skill:** device-screenshots

- [ ] Add `my-talks.yaml`: Home → Submit a talk (My talks), open the submitted talk (Your talk), tap Edit talk (step 1). Capture each in light and dark at 100% and 200%.
- [ ] Update `submit-talk.yaml` for the extra My talks step (tap Start a new talk).
- [ ] List the flow in `docs/screenshots.md`.
- [ ] Check: `scripts/screenshots.sh --flow my-talks` and `--flow submit-talk` pass; then `./kotlin test -p android --include-module=talks-impl --include-module=home-impl --include-module=shared --include-module=ui --include-module=data --include-module=testing`, `./kotlin build -p android` and `scripts/lint.sh`
- [ ] Commit: `test(talks): My talks screenshot flow`
