# Phase 20: Tasks

Figma file key `DsYW3jrxkn1IyYGIQKwstT`. The Figma MCP is on the Starter plan and hit its call limit during planning: fetch only the frames a task names, and report "blocked: Figma limit" rather than guessing a layout.

```
1. Contract
└─> 2. Domain models + rules
    └─> 3. Repository interface + PanelInvitation
        ├─> 4. Fake + fixtures
        └─> 5. Network ─> 6. Room ─> 7. Real repository
8. core/ui: TopBar, StepProgressHeader, BottomActionBar
9. core/ui: SelectableCard, ConfirmDialog
4 + 8 + 9 ─> 10. feature/talks modules + Home links
             └─> 11. SubmitTalk ViewModel
                 ├─> 12. Steps 1–2 UI
                 ├─> 13. Steps 3–4 + Submitted UI
                 └─> 14. Panel speakers + invite sheet ViewModel
                     └─> 15. Panel speakers + invite sheet UI
             └─> 16. PanelInvite ViewModel ─> 17. PanelInvite UI
12, 13, 15, 17 ─> 18. Adaptive layouts: Submit a talk
                  └─> 19. Adaptive layouts: Panel screens + final checks
Review 1 (2026-11-17):
20. core/ui: Android254Scaffold + app background
├─> 21. Talks screens on Android254Scaffold
└─> 22. shared screens on Android254Scaffold
23. Invite row with the status on top
24. Greet the speaker by first name
Review 2 (2026-11-17):
25. Toasts on submit
26. Animate between steps
27. Animate the experience field
Maintainer bug report (2026-11-17):
28. Submit from the last step
Device test follow-ups (2026-11-18):
34. core/ui: wide form layout
├─> 29. Talk details screen ─> 30. Submit opens Talk details
└─> 32. Tracks on wide step 1
31. Materials keep their fields
33. Your name on your panel row
35. core/ui: single-action BottomActionBar
```

---

### Task 1: Update the talks contract
**Serves:** R1
**Files:** `docs/api/contract.md` (Talks and notifications, lines ~513–591)

- [x] In the Talk submissions model, change `format` values to `LIGHTNING`, `FULL_SESSION`, `WORKSHOP`, `PANEL`, and add `ownRole` (`MODERATOR` or `PANELIST`). Update the JSON example.
- [x] In the PanelInvite model, add `role` and `expiresAt` (ISO-8601 instant). Add `role` to the `POST …/panelists` request body.
- [x] Add `GET /v1/me/panel-invites/{submissionId}` → `PanelInvitation` (`submissionId`, `title`, `format`, `topics`, `invitedBy` member, `expiresAt`, `myStatus`, `myRole`, `speakers` [member, role, status], submitter first) and `POST /v1/me/panel-invites/{submissionId}/response` with `{ "accept": true }` → updated `PanelInvitation`; 404 when not invited, 409 when expired or already answered. Add both to the endpoint table with JSON examples.
- [x] Add an "Open questions (Call for Speakers)" list: panel rule (one moderator, 2–4 panelists), 7-day expiry set by the server, the CFP close date (10 Feb 2027, hard-coded in the app), takeaways stored one per line in `outline`, and who issues a submission ID.
- [x] Check: read the section; every item in R1 is present.
- [x] Commit: `docs(contract): talk formats, panel roles and panel invite endpoints`

### Task 2: Domain formats, panel roles and rules
**Serves:** R2, NF3
**Files:** `core/domain/src/talks/TalkSubmission.kt`, new `core/domain/src/talks/CallForSpeakers.kt`, `core/domain/src/people/` (Member), `core/domain/test/talks/TalkSubmissionTest.kt`, `core/testing/src/fixtures/PeopleFixtures.kt`

- [x] Replace `TalkFormat` with `Lightning(15)`, `FullSession(35)`, `Workshop(60)`, `Panel(45)`, each with `val minutes: Int`. Fix compile errors in other modules by mapping old `Talk` usages to `FullSession` only (no behavior changes there; Tasks 4–7 update them properly).
- [x] Add `enum class PanelRole { Moderator, Panelist }`; add `role: PanelRole` and `expiresAt: Instant` to `PanelInvite`, and `ownRole: PanelRole = PanelRole.Panelist` to `TalkSubmission`. Add `TalkField.Moderator` after `Panelists`. KDoc each.
- [x] Update `missingFields()`: for a Panel, `Panelists` unless 2–4 invites are Pending or Accepted; `Moderator` unless exactly one of `ownRole` and those invites' roles is `Moderator`. Other formats never report either.
- [x] Add `object CallForSpeakers { val closesAt: Instant }` = 2027-02-10T23:59 EAT. Move `Member.summary()` from `PeopleFixtures.kt` into `core/domain` next to `Member` and update its callers.
- [x] Tests in `TalkSubmissionTest`: a Panel with 1, 2, 4 and 5 active invites (Declined and Expired ignored); no moderator, one moderator (submitter or invitee), two moderators; a FullSession never reports Panelists or Moderator; `minutes` per format. Assert on the returned set.
- [x] Check: `./kotlin test -p android --include-module=domain`, plus `./kotlin build -p android` compiles (log output to scratchpad, grep `e:`).
- [x] Commit: `feat(core/domain): talk formats, panel roles and the panel rule`

### Task 3: Repository additions and PanelInvitation
**Serves:** R3
**Files:** `core/domain/src/repository/TalkSubmissionRepository.kt`, new `core/domain/src/talks/PanelInvitation.kt`, `core/domain/src/talks/SubmissionStart.kt`

- [x] Add `data class SubmissionStart(val draft: TalkSubmission, val isReturningSpeaker: Boolean)` and `data class PanelInvitation(submissionId, title, format, topics, invitedBy: MemberSummary, expiresAt: Instant, myStatus: PanelInviteStatus, myRole: PanelRole, speakers: List<PanelSpeaker>)` with `data class PanelSpeaker(member: MemberSummary, role: PanelRole, status: PanelInviteStatus)`.
- [x] Add to the interface, with KDoc stating returns, errors, order and guest access exactly as in R3: `suspend fun startSubmission(): DomainResult<SubmissionStart>`, `fun observeInvitation(submissionId: TalkSubmissionId): Flow<DomainResult<PanelInvitation>>`, `suspend fun respondToInvite(submissionId: TalkSubmissionId, accept: Boolean): DomainResult<PanelInvitation>`. Add `role: PanelRole` to `invitePanelist`.
- [x] Leave fakes and the real repository with `TODO("Task 4")` / `TODO("Task 7")` bodies so the build compiles.
- [x] Check: `./kotlin build -p android` compiles.
- [x] Commit: `feat(core/domain): start, invitation and respond on TalkSubmissionRepository`

### Task 4: Fake repository and fixtures
**Serves:** R3
**Files:** `core/testing/src/fakes/FakeTalkSubmissionRepository.kt`, `core/testing/src/fixtures/CommunityFixtures.kt`, `core/testing/test/fakes/FakeTalkSubmissionRepositoryTest.kt`

- [x] Fixtures: give existing invites a `role` and `expiresAt`; add `Fixtures.panelInvitationForMe` (Panel by another member, `me` Pending Panelist, a Moderator Accepted, expires in 5 days from the fixed clock) and `Fixtures.expiredInvitationForMe`. IDs stay unique and references resolve.
- [x] Implement `startSubmission` (newest Draft, else new prefilled draft per R3; `Unauthorized` for a guest), `invitePanelist` with `role`, `observeInvitation` (NotFound when not invited), and `respondToInvite` (Validation when Expired or already answered), following `FakeSession` guest rules.
- [x] Tests asserting returned values: resume returns the existing Draft; with no draft but a Submitted talk, returns a new Draft with `priorSpeaking` copied and `isReturningSpeaker = true`; a guest gets `Unauthorized`; accept then observe shows Accepted; responding to the expired invitation returns `Validation`; an invite keeps its role.
- [x] Check: `./kotlin test -p android --include-module=testing`
- [x] Commit: `feat(core/testing): fake start, invitation and respond for talks`

### Task 5: Network DTOs and API
**Serves:** R4
**Files:** `core/network/src/talks/TalkDtos.kt`, the `TalkSubmissionsApi` service and its Ktor implementation, `core/network/test/fixtures/TalkFixtures.kt`, `core/network/test/talks/TalkSubmissionsApiContractTest.kt`

- [x] Update DTO enums (formats, `PanelRoleDto`), add `ownRole`, `role`, `expiresAt`, the invite request `role`, and `PanelInvitationDto` / `PanelSpeakerDto` matching Task 1's contract.
- [x] Add `getPanelInvitation(submissionId)` and `respondToPanelInvite(submissionId, accept)` to `TalkSubmissionsApi` and its Ktor implementation.
- [x] Add each Task 1 JSON example to `TalkFixtures`; contract tests decode them and assert field values, and assert the request path, method and body for the two new calls.
- [x] Check: `./kotlin test -p android --include-module=network`
- [x] Commit: `feat(core/network): panel roles, formats and panel invite endpoints`

### Task 6: Room columns
**Serves:** R4
**Files:** `core/local/src/talks/TalkSubmissionEntity.kt`, `core/local/src/talks/PanelistEntity.kt`, the talk DAO, `core/local/test/` talk DAO tests

- [x] Add `ownRole` to the submission entity and `role` + `expiresAt` to the panelist entity. Keep database version 1 (no migration; design.md).
- [x] Extend the DAO round-trip test: a submission with `ownRole = Moderator` and panelists with roles and `expiresAt` reads back equal.
- [x] Check: `./kotlin test -p android --include-module=local`
- [x] Commit: `feat(core/local): store panel roles and invite expiry`

### Task 7: Real repository
**Serves:** R4
**Files:** `core/data/src/talks/TalkMappers.kt`, `core/data/src/talks/OfflineFirstTalkSubmissionRepository.kt`, `core/data/test/support/FakeTalkSubmissionsApi.kt`, `core/data/test/talks/`

- [x] Map the new fields both ways (formats, roles, `expiresAt`, `PanelInvitation`).
- [x] `startSubmission`: refresh the first page of my submissions, then answer from Room per R3. If the refresh fails and nothing is cached, return the mapped failure.
- [x] `invitePanelist` stores and pushes `role` through the outbox (queued and re-sent invites keep it). `observeInvitation` fetches on collect (no cache). `respondToInvite` is Persistent; 409 → `Validation`, 404 → `NotFound`.
- [x] Tests asserting results: resume from cache when the refresh fails; returning-speaker prefill; a queued invite re-sent with its role; respond 409 → `Validation`; observeInvitation emits the mapped invitation.
- [x] Check: `./kotlin test -p android --include-module=data`
- [x] Commit: `feat(core/data): start, invitation and respond in the real talk repository`

### Task 8: core/ui TopBar, StepProgressHeader, BottomActionBar
**Serves:** R5
**Files:** `core/ui/src/components/` (new files), `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`, `core/ui/README.md`

- [x] Read `core/ui/README.md` first. Build against Figma 112:689 (top bar, progress header, bottom bar).
- [x] `TopBar(title: String, onBack: (() -> Unit)?, modifier)`: back arrow `IconButton` with content description "Back" and the title.
- [x] `StepProgressHeader(step: Int, total: Int, label: String)`: "STEP 2 OF 4 · CONTENT" label and a determinate bar at `step / total`; merged semantics read "Step 2 of 4, Content".
- [x] `BottomActionBar(secondaryLabel, onSecondary, primaryLabel, onPrimary, primaryEnabled = true)`: Outlined + Filled `Button`s, the primary with a trailing arrow, honouring navigation-bar insets.
- [x] Previews at the bottom of each file with `@Android254ComponentPreviews` and `ComponentPreviewWrapper` (include a 200%-font case with a long label). Document all three in `core/ui/README.md` in the same commit.
- [x] Check: `./kotlin build -p android -m ui`; previews render.
- [x] Commit: `feat(core/ui): top bar, step progress header and bottom action bar`

### Task 9: core/ui SelectableCard and ConfirmDialog
**Serves:** R5, NF2
**Files:** `core/ui/src/components/` (new files), `core/ui/README.md`

- [x] `SelectableCard(selected, title, description, onClick, trailingBadge: String? = null)`: radio-style card per Figma 112:689 (format cards) and 257:2048 (experience cards); `Modifier.selectable(role = Role.RadioButton)`.
- [x] `ConfirmDialog(title, body, confirmLabel, dismissLabel, onConfirm, onDismiss, destructive = false)` per Figma 440:46388; destructive uses the error colour for confirm.
- [x] Previews (selected/unselected via `@PreviewParameter`, destructive/non-destructive) with `@Android254ComponentPreviews`. README entries in the same commit.
- [x] Check: `./kotlin build -p android -m ui`
- [x] Commit: `feat(core/ui): selectable card and confirm dialog`

### Task 10: feature/talks modules and Home links
**Serves:** R6
**Files:** `feature/talks/api/`, `feature/talks/impl/`, `project.yaml`, `shared/module.yaml`, `shared/src/di/AppModule.kt`, `shared/src/navigation/AppKeys.kt`, `shared/src/navigation/PlaceholderScreens.kt`, `PlaceholderRootViewModel.kt`, `shared/test/`

- [x] Create `feature/talks/api/module.yaml` (kmp/lib like `core/navigation`: serialization on, depends on `core/navigation`) with `@Serializable data object SubmitTalkKey : NavKey` and `@Serializable data class PanelInviteKey(val submissionId: String) : NavKey`, and `talksKeyRegistration`. If Amper rejects two modules both named `api`/`impl`, rename the directories to stay unique (e.g. `feature/talks/talks-api`) and log it as a deviation.
- [x] Create `feature/talks/impl/module.yaml` (depends on the api, `core/ui`, `core/domain`, `core/navigation`, Koin, lifecycle-viewmodel) with `talksModule`: `navigation<SubmitTalkKey>` and `navigation<PanelInviteKey>` showing placeholder text for now, and `navKeys("talks", talksKeyRegistration)`. Add both modules to `project.yaml`; `appModule` includes `talksModule`.
- [x] `screenName`: `SubmitTalkKey` → "SubmitTalk", `PanelInviteKey` → "PanelInvite".
- [x] Home only: add "Call for Speakers" (`CallForSpeakersClicked` → navigate to `SubmitTalkKey`) and "Panel invite (demo)" (`PanelInviteDemoClicked` → `PanelInviteKey(Fixtures.panelInvitationForMe.submissionId.value)`) buttons. Strings in `core/ui` strings.
- [x] Tests: keys round-trip through the saved-state Json; `screenName` values; `PlaceholderRootViewModel` emits the navigate effect for each new event on Home.
- [x] Check: `./kotlin test -p android --include-module=shared`; the Home preview shows both buttons.
- [x] Commit: `feat(talks): feature modules and Home links to Call for Speakers`

### Task 11: SubmitTalk ViewModel
**Serves:** R7, R11
**Files:** `feature/talks/impl/src/submit/SubmitTalkUiState.kt`, `SubmitTalkViewModel.kt`, `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`, `talksModule`

- [x] `SubmitTalkUiState` (loading, error, steps list for the format per design.md, current step, the draft's editable fields, takeaways list, field errors keyed by `TalkField`, `isReturningSpeaker`, saving, `draftSaved`, `submitted`, topics). `SubmitTalkEvent` for each edit, Continue, Back, SaveDraft, Submit, Retry. `SubmitTalkEffect`: `Close`, `ShowToast`.
- [x] `SubmitTalkViewModel(talks: TalkSubmissionRepository, topics: TopicRepository, analytics: Analytics) : Android254ViewModel` loads `startSubmission()` on init. Continue validates the current step's fields (title, abstract, ≥1 takeaway, level, topics, link URLs), saves the draft and advances; Submit calls `submit` and maps `Validation(field)` to that step and error. Track `talk_draft_saved` and `talk_submitted(format)`. Register with `viewModelOf(::SubmitTalkViewModel)`.
- [x] Tests on fakes asserting state/effects: loads a resumed draft; Continue with blank title shows the Title error and stays on step 1; Save draft sets `draftSaved`; switching to Panel changes the steps; a failed save keeps edits and emits a toast; Submit success sets `submitted`; Submit `Validation(Topics)` jumps to step 2; Back on step 1 emits `Close`; analytics events recorded with properties.
- [x] Check: `./kotlin test -p android --include-module=<talks impl module>`
- [x] Commit: `feat(talks): submit a talk ViewModel`

### Task 12: Steps 1 and 2 UI
**Serves:** R7, R10, NF1, NF2
**Files:** `feature/talks/impl/src/submit/SubmitTalkRoute.kt`, `SubmitTalkContent.kt`, `PitchStep.kt`, `ContentStep.kt`

- [x] `SubmitTalkRoute` collects state and effects and navigates through `LocalNavigator`; `SubmitTalkContent(state, onEvent)` is stateless: `TopBar("Submit a talk")`, `StepProgressHeader`, the current step, `BottomActionBar("Save draft", "Continue")`; Loading uses `Skeleton`, Error uses `StateMessage` with Retry.
- [x] `PitchStep` per Figma 112:689 / 112:828 / 112:963 / 115:4566 / 268:1021 / 435:46123: CFP `StatusBadge` from `CallForSpeakers.closesAt`, title `TextField` (max 65, counter, error), format `SelectableCard`s with "N min" badges, returning-speaker `InlineNote`, draft-saved toast.
- [x] `ContentStep` per 113:323 / 115:4537: abstract (max 600, counter), takeaways 1–3 with "Add a takeaway", level `SegmentedButton`, topic `Chip`s (Filter).
- [x] Previews at the bottom with `@Android254ScreenPreviews` + `ScreenPreviewWrapper`, states via a `@PreviewParameter` provider (default, title missing, draft saved, returning speaker, panel format, step 2 filled, loading, error). Each step composable takes only the fields it needs.
- [x] Check: previews match the named frames; `./kotlin build -p android -m <talks impl module>`
- [x] Commit: `feat(talks): the pitch and content steps`

### Task 13: Steps 3, 4 and Submitted UI
**Serves:** R7, R10, NF1, NF2
**Files:** `feature/talks/impl/src/submit/ExperienceStep.kt`, `MaterialsStep.kt`, `SubmittedContent.kt`

- [x] `ExperienceStep` per 257:1988 / 257:2048 / 257:2107: info `InlineNote`, "Not yet" / "Yes, I have" `SelectableCard`s, the optional where-and-when field when Yes.
- [x] `MaterialsStep` per 113:425 / 268:1071: link fields with add/remove and URL errors; the last step's primary label is "Submit".
- [x] `SubmittedContent` per 113:497: "Talk submitted. We'll reply by 10 Feb." and a Done action (`Close`).
- [x] Previews with `@PreviewParameter` states (not yet, yes answered, dark via the annotation, materials empty/filled/invalid, returning speaker, submitted).
- [x] Check: previews match the frames.
- [x] Commit: `feat(talks): experience, materials and submitted`

### Task 14: Panel speakers and invite sheet ViewModel
**Serves:** R8, R11
**Files:** `feature/talks/impl/src/submit/` (panel state in `SubmitTalkUiState`, `SubmitTalkViewModel`), new `feature/talks/impl/src/invite/InviteSpeakerViewModel.kt`, tests

- [x] Panel speakers in `SubmitTalkUiState`: own role, invites (member, role, status, sync). Events: `OwnRoleChanged`, `RetryInvite(memberId)`, `OpenInviteSheet`. Continue from Panel speakers is blocked with the rule's message while `Panelists` or `Moderator` is missing. Observe the submission after each invite so `sync` updates show.
- [x] `InviteSpeakerViewModel(submissionId, members: MemberRepository, talks: TalkSubmissionRepository, analytics)`: debounced query → `searchMembers` paging, `Invite(memberId, role)` → `invitePanelist`; state marks members already on the panel and disables invites at 4 active; `Failure` → Invite failed state. Track `panelist_invited(role, result)`.
- [x] Tests: invite success adds a Pending invite; failure shows Invite failed; retry re-invites with the same role; a 5th invite is refused; Continue blocked without a moderator; analytics recorded.
- [x] Check: `./kotlin test -p android --include-module=<talks impl module>`
- [x] Commit: `feat(talks): panel speakers and invite ViewModels`

### Task 15: Panel speakers and invite sheet UI
**Serves:** R8, R10, NF1, NF2
**Files:** `feature/talks/impl/src/submit/PanelSpeakersStep.kt`, `feature/talks/impl/src/invite/InviteSpeakerSheet.kt`, `talksModule` (sheet key if a scene is used)

- [x] `PanelSpeakersStep` per 435:4442 / 441:46488 / 441:46504: speaker `ListItem`s with `Avatar` and a `StatusBadge` (Invited, Accepted, Declined, Expired, Sending…, Invite failed + Retry), own-role choice, "Invite a speaker" Tonal button, rule `InlineNote`.
- [x] `InviteSpeakerSheet` per 435:46269 / 441:46683 / 443:49150 / 443:49197 using `BottomSheetContent` + `SearchField`: results with role choice and Invite, loading skeletons, No results `StateMessage`, Invite failed `InlineNote`.
- [x] Previews with `@PreviewParameter` states for each named frame; the sheet uses a sheet scene wrapper if `core/ui` has one, otherwise `ComponentPreviewWrapper` (log it).
- [x] Check: previews match the frames.
- [x] Commit: `feat(talks): panel speakers step and invite sheet`

### Task 16: PanelInvite ViewModel
**Serves:** R9, R11
**Files:** `feature/talks/impl/src/panelinvite/PanelInviteUiState.kt`, `PanelInviteViewModel.kt`, tests

- [x] `PanelInviteViewModel(submissionId, talks, analytics)` observes `observeInvitation`; state: Loading, Error, Loaded(invitation, `daysLeft` from a `Clock`, responding, showLeaveConfirm). Events: Accept, Decline, Leave, ConfirmLeave, DismissLeave, Retry. Effects: `ShowToast`, `Close`.
- [x] Accept/Decline → `respondToInvite`; failure → error toast, buttons back. ConfirmLeave → `leavePanel` → `Close` + "You left the panel" toast. Track `panel_invite_answered(accepted)`.
- [x] Tests on the fake with a fixed clock: Pending shows "5 days"; accept → Accepted; decline → Declined; the expired fixture shows Expired with no actions; leave confirm → `Close`; NotFound → Error; analytics recorded.
- [x] Check: `./kotlin test -p android --include-module=<talks impl module>`
- [x] Commit: `feat(talks): panel invite ViewModel`

### Task 17: PanelInvite UI
**Serves:** R9, R10, NF1, NF2
**Files:** `feature/talks/impl/src/panelinvite/PanelInviteRoute.kt`, `PanelInviteContent.kt`; `talksModule` entry replaces the placeholder

- [x] `PanelInviteContent` per 435:45546 / 435:46487 / 440:46358 / 440:46373 / 440:46388 / 441:46559 / 441:46574 / 441:46589 / 443:49182: header "PANEL INVITE · EXPIRES IN N DAYS", inviter line, talk `Android254Card`, "On the panel" `ListItem`s, info note, `BottomActionBar("Decline", "Accept invite")`; Accepted shows Leave panel; `ConfirmDialog` for leave; Error `StateMessage`.
- [x] Previews via `@PreviewParameter` for every state above.
- [x] Check: previews match the frames. Don't boot an emulator; on-device checks are the maintainer's.
- [x] Commit: `feat(talks): panel invite screen`

### Task 18: Adaptive layouts for Submit a talk
**Serves:** R10
**Skill:** adaptive
**Files:** `feature/talks/impl/src/submit/` (Content and steps), `SubmittedContent.kt`

- [x] Pick Compact / Medium / Expanded from `currentWindowAdaptiveInfo()` width (design.md); Foldable 673dp uses Medium.
- [x] Match 345:1183 / 345:1317 / 345:1404 (step 1), 393:1752 / 393:1845 / 393:1938 / 409:2717 (step 2 incl. error), 393:2031 / 393:2115 / 393:2199 (step 3), 393:2283 / 393:2368 / 393:2453 (step 4), 345:1468 / 345:1532 / 393:42815 (Submitted).
- [x] Add 673x841 and 840x900 device previews alongside `@Android254ScreenPreviews` for the Content composables (a feature-local multipreview annotation if needed; log it if it belongs in `core/ui`).
- [x] Check: previews at 600, 673 and 840 match the frames.
- [x] Commit: `feat(talks): adaptive layouts for submit a talk`

### Task 19: Adaptive layouts for panel screens, and final checks
**Serves:** R10, NF1
**Skill:** adaptive
**Files:** `PanelSpeakersStep.kt`, `PanelInviteContent.kt`, phase walkthrough

- [x] Match 443:9934 / 443:10040 / 443:10146 (Panel speakers) and 443:47361 / 443:47466 (Panel invite) using the same width rule; add the wide previews.
- [x] Run `scripts/lint.sh --format` then `scripts/lint.sh`, and `./kotlin test -p android` (log to scratchpad, grep failures).
- [x] In the walkthrough, list the real API as pending: `GET/PUT /v1/me/talk-submissions…`, `POST …/panelists`, `GET /v1/me/panel-invites/{id}`, `POST …/response`, and the contract open questions.
- [x] Check: lint clean; all tests pass.
- [x] Commit: `feat(talks): adaptive panel screens`

### Task 20: core/ui Android254Scaffold and the app background
**Serves:** R12
**Files:** new `core/ui/src/components/Scaffold.kt`, `core/ui/README.md`, `shared/src/App.kt`, `.claude/rules/android-ui.md`

- [x] `Android254Scaffold(modifier, topBar = {}, bottomBar = {}, content: @Composable (PaddingValues) -> Unit)` over material3 `Scaffold`, with `containerColor = colorScheme.background` and the insets the app needs (edge-to-edge is on). KDoc.
- [x] `App()`: a root `Surface(Modifier.fillMaxSize(), color = colorScheme.background)` inside `Android254Theme`.
- [x] Previews through `ScreenPreviewWrapper` with a `TopBar` + `BottomActionBar` sample. Add the README entry in the same commit.
- [x] `.claude/rules/android-ui.md`: "Every screen's root is `Android254Scaffold`, never a `Column`; top and bottom bars go in its slots."
- [x] Check: `./kotlin build -p android -m ui`; `./kotlin test -p android --include-module=shared`.
- [x] Commit: `feat(core/ui): Android254Scaffold and the app background`

### Task 21: Talks screens on Android254Scaffold (revises Tasks 12, 13, 17)
**Serves:** R12, R10, NF1
**Files:** `feature/talks/impl/src/submit/SubmitTalkContent.kt`, `SubmittedContent.kt`, `feature/talks/impl/src/panelinvite/PanelInviteContent.kt`

- [x] `SubmitTalkContent`: `TopBar` + `StepProgressHeader` in `topBar`, `BottomActionBar` in `bottomBar`, and the step scrolling in the content with the scaffold's padding. Loading and Error sit inside the scaffold too.
- [x] `SubmittedContent` and `PanelInviteContent` the same; PanelInvite's `BottomActionBar` / `AcceptedActionBar` move to `bottomBar`.
- [x] Keep the `SubmitLayout` margins and every existing preview (states, wide devices). At 200% font the bottom bar stays visible.
- [x] Check: `./kotlin build -p android -m impl`; `./kotlin test -p android --include-module=impl`.
- [x] Commit: `refactor(talks): screens on Android254Scaffold`

### Task 22: shared screens on Android254Scaffold
**Serves:** R12
**Files:** `shared/src/navigation/PlaceholderScreens.kt`, `shared/src/debug/DebugMenuScreen.kt`

- [x] Every screen-level Content in `PlaceholderScreens.kt` (root, list, item, detail, supporting; the sheet body stays in its bottom sheet) and `DebugMenuContent` gets an `Android254Scaffold` root. Behaviour and copy stay the same.
- [x] Previews still render through `ScreenPreviewWrapper`.
- [x] Check: `./kotlin test -p android --include-module=shared`; `scripts/lint.sh`.
- [x] Commit: `refactor(shared): placeholder and debug screens on Android254Scaffold`

### Task 23: Invite row with the status on top (revises Task 15)
**Serves:** R8, NF1, NF2
**Files:** `feature/talks/impl/src/invite/InviteSpeakerSheet.kt` (and `core/ui/src/components/ListItem.kt` + README if a slot is added)

- [x] `InviteCandidateRow`: the avatar plus full-width name and supporting line; the status (Invited, Sending…) as a `StatusBadge` above the name; no trailing button. If `ListItem` can't host a badge above the headline, add a composable slot to it and update the README in the same commit.
- [x] Tapping an invitable row sends `Invite(memberId, role)` with the sheet's "Invite as" role. It is disabled when `canInvite` is false or the member is already on the panel.
- [x] TalkBack: an invitable row reads "Invite Amina Otieno as panelist" (Role.Button), and an added row reads its name, supporting line and status as one node. Touch targets are at least 48dp.
- [x] Previews: the existing states plus 200% font with a long name and supporting line.
- [x] Check: `./kotlin build -p android -m impl`; previews.
- [x] Commit: `fix(talks): invite row with the status on top`

### Task 24: Greet the speaker by first name (revises Tasks 11, 12, 13)
**Serves:** R7
**Files:** `core/domain/src/people/Member.kt` (+ test), `feature/talks/impl/src/submit/SubmitTalkUiState.kt`, `SubmitTalkViewModel.kt`, `PitchStep.kt`, `SubmittedContent.kt`, core/ui strings, `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`

- [x] Domain: `val Member.firstName: String` is the first whitespace-separated word of the trimmed `displayName`. Tests cover one word, several words and extra spaces.
- [x] `SubmitTalkViewModel` takes `members: MemberRepository` and collects `observeMe()`. State gains a non-null greeting (e.g. sealed `Named(firstName)` / `Anonymous`, per the no-null-state rule); `Failure` of any kind gives `Anonymous`. Koin stays `viewModelOf`.
- [x] Strings: `talks_returning_title` becomes "Welcome back, %1$s", with "speaker" as its own string for `Anonymous`. Submitted reads "Thanks, %1$s." for `Named`, else "Thanks.".
- [x] Tests: a signed-in member gives `Named("Amina")`; a guest gives `Anonymous`.
- [x] Previews: returning speaker named and anonymous; Submitted named.
- [x] Check: `./kotlin test -p android --include-module=domain` and `--include-module=impl`.
- [x] Commit: `feat(talks): greet the speaker by first name`

### Task 25: Toasts on submit (revises Task 11)
**Serves:** R13
**Files:** `feature/talks/impl/src/submit/SubmitTalkUiState.kt`, `SubmitTalkViewModel.kt`, `SubmitTalkRoute.kt`, core/ui strings (`composeResources/values/strings.xml`, `Android254Strings.kt`), `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`; `core/testing/src/fakes/FakeTalkSubmissionRepository.kt` if a switch is needed

- [x] On submit `Success`, emit `ShowToast(Submitted)`; when the returned submission's `sync` is `Pending`, emit `ShowToast(SubmittedQueued)` instead. Both set `submitted` as today. The Route maps both to `ToastTone.Success`; the toast shows over Submitted.
- [x] Strings: "Talk submitted" and "Talk submitted. We'll send it when you're back online."
- [x] If `FakeTalkSubmissionRepository` can't return a submit with `sync = Pending`, add a test switch for it (KDoc), keeping its other behaviour.
- [x] Tests asserting state and effects: a synced submit gives `submitted` and the Submitted toast; a queued submit gives `submitted` and the queued toast; a guest's `Unauthorized` gives the "Submit failed" toast and stays on the last step. `talk_submitted` is recorded for both successes.
- [x] Check: `./kotlin test -p android --include-module=impl` (and `--include-module=testing` if the fake changed).
- [x] Commit: `feat(talks): toasts on submit, including queued`

### Task 26: Animate between steps (revises Task 12)
**Serves:** R13, NF1
**Files:** `feature/talks/impl/src/submit/SubmitTalkContent.kt` (and `core/ui/src/components/StepProgressHeader.kt` + README if the bar's progress isn't animated yet)

- [x] Inside the scaffold's content slot, `AnimatedContent` keyed on the current step: a step forward slides in from the end edge, a step back from the start edge (direction from the step index change); Submitted fades in. `TopBar`, `StepProgressHeader` and `BottomActionBar` don't animate with the content.
- [x] The progress bar animates to `step / total` (`animateFloatAsState`); if that changes `StepProgressHeader`, update `core/ui/README.md` in the same commit.
- [x] Every existing preview still renders its step (wide and 200% font included).
- [x] Check: `./kotlin build -p android -m impl`; `./kotlin test -p android --include-module=impl`; `scripts/lint.sh`. Don't boot an emulator; the motion is an on-device check for the maintainer.
- [x] Commit: `feat(talks): animate between submit steps`

### Task 27: Animate the experience field (revises Task 13)
**Serves:** R13, NF1
**Files:** `feature/talks/impl/src/submit/ExperienceStep.kt`

- [x] Wrap the "where and roughly when" field in `AnimatedVisibility` (expand vertically + fade in; shrink + fade out), driven by the "Yes, I have" answer, using `Android254MotionTokens` springs like Task 26 so reduce motion snaps.
- [x] Existing previews (not yet, yes answered, 200% font, wide) still render the field's end state.
- [x] Check: `./kotlin build -p android -m impl`; `scripts/lint.sh`. Don't boot an emulator; the motion is an on-device check.
- [x] Commit: `feat(talks): animate the experience field`

### Task 28: Submit from the last step (revises Task 12)
**Serves:** R7, R13
**Files:** `feature/talks/impl/src/submit/SubmitTalkContent.kt`, `SubmitTalkViewModel.kt`, `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`

- [x] Bug: on the last step the primary button is labelled "Submit" but sends `SubmitTalkEvent.Continue`; `continueStep()` finds no next step and returns silently, so tapping Submit does nothing.
- [x] `SubmitTalkContent`: the last step's primary sends `SubmitTalkEvent.Submit`; other steps keep `Continue`.
- [x] `SubmitTalkViewModel`: `Continue` on the last step runs the submit path (same as `Submit`), so it can never be dropped silently.
- [x] Tests asserting state and effects: `Continue` on the last step of a complete draft gives `submitted` and the Submitted toast; `Continue` on the last step with an invalid link URL shows that field's error and stays.
- [x] Check: `./kotlin test -p android --include-module=impl`; `scripts/lint.sh`. Don't boot an emulator; tapping Submit on a device is the maintainer's check.
- [x] Commit: `fix(talks): submit from the last step`

### Task 29: Talk details screen
**Serves:** R14, R10, NF1, NF2
**Files:** `feature/talks/api` (key + registration), new `feature/talks/impl/src/details/{TalkDetailsUiState,TalkDetailsViewModel,TalkDetailsRoute,TalkDetailsContent}.kt`, `talksModule`, core/ui strings, `feature/talks/impl/test/details/TalkDetailsViewModelTest.kt`, `shared` screenName + key round-trip test

- [ ] `@Serializable data class TalkDetailsKey(val submissionId: String) : NavKey`, registered with the talks keys; `screenName` "TalkDetails".
- [ ] `TalkDetailsViewModel(submissionId, talks, members)` observes `observeSubmission`; state Loading / Error / Loaded (submission fields, panel speakers, `isSending` from `sync`). `viewModelOf` + `parametersOf` as the invite sheet does.
- [ ] `TalkDetailsContent` on `Android254Scaffold` per R14 and Figma `~/Desktop/Figma exports/Session detail/` (Panel · Upcoming, Panel · Live, Medium 600, Expanded 840), using the core/ui wide layout (Task 34). Resources open URLs with `LocalUriHandler`.
- [ ] Tests: loaded FullSession; Panel lists speakers with roles; a queued submission shows Sending…; NotFound → Error; Retry reloads.
- [ ] Previews via `@PreviewParameter` (loaded, panel, sending, loading, error) at phone and wide.
- [ ] Check: `./kotlin test -p android --include-module=impl` and `--include-module=shared`; `scripts/lint.sh`.
- [ ] Commit: `feat(talks): talk details screen`

### Task 30: Submit opens Talk details (revises Tasks 13, 25, 26)
**Serves:** R7, R13, R14
**Files:** `feature/talks/impl/src/submit/{SubmitTalkUiState,SubmitTalkViewModel,SubmitTalkRoute,SubmitTalkContent}.kt`, delete `SubmittedContent.kt`, strings, `SubmitTalkViewModelTest.kt`

- [ ] On submit `Success`, emit `OpenDetails(submissionId)` together with the existing toast; the Route replaces `SubmitTalkKey` with `TalkDetailsKey` on the back stack (Back goes Home). Remove `submitted`, `SubmittedContent`, its previews, the outer `AnimatedContent`, and unused strings.
- [ ] Tests: synced and queued submits each emit `OpenDetails` with the id plus their toast; failures unchanged.
- [ ] Check: `./kotlin test -p android --include-module=impl`; `scripts/lint.sh`.
- [ ] Commit: `feat(talks): submit opens talk details`

### Task 31: Materials keep their fields (revises Task 13)
**Serves:** R7
**Files:** `feature/talks/impl/src/submit/SubmitTalkViewModel.kt`, `SubmitTalkViewModelTest.kt` (and `core/data/src/talks/TalkMappers.kt` + test if Room drops an all-blank list)

- [ ] Save sends `[slideDeck, demoRepo]` trimmed, keeping `""` for a blank slot; resume reads slot 0 and slot 1. An all-blank pair still round-trips.
- [ ] Tests: only Demo repo filled → save → resume shows it in Demo repo with an empty slide deck; both filled round-trip.
- [ ] Check: `./kotlin test -p android --include-module=impl` (and `--include-module=data` if touched).
- [ ] Commit: `fix(talks): material links keep their fields`

### Task 32: Tracks on wide step 1 (revises Task 18)
**Serves:** R10, R7, NF2
**Files:** `feature/talks/impl/src/submit/{PitchStep,ContentStep,SubmitTalkContent,SubmitTalkRoute,SubmitTalkUiState,SubmitTalkViewModel}.kt`, strings, tests

- [ ] At Expanded width, step 1 shows "PICK 1 TO 3 · Tracks" topic chips and the "Blind review" `InlineNote` per `~/Desktop/Figma exports/Submit a talk/Step 1 · The pitch — Expanded 840.png`; step 2 omits topics there.
- [ ] The Route sends `TopicsPlacementChanged(onPitch)` from the window width; Continue validates topics on that step, and `Validation(Topics)` jumps there. A fourth topic can't be selected at any width.
- [ ] Tests: with topics on the pitch, Continue on step 1 without topics shows the Topics error; step 2 doesn't require them; a 4th topic is refused.
- [ ] Previews: Expanded step 1 with tracks; Expanded step 2 without topics.
- [ ] Check: `./kotlin test -p android --include-module=impl`; `scripts/lint.sh`.
- [ ] Commit: `feat(talks): tracks on the wide pitch step`

### Task 33: Your name on your panel row (revises Task 15)
**Serves:** R8, NF2
**Files:** `feature/talks/impl/src/submit/PanelSpeakersStep.kt`, `SubmitTalkUiState.kt` (reuse the Task 24 member greeting), strings

- [ ] `OwnSpeakerRow`: headline = the member's display name, avatar initials from it, supporting "You · <role>"; falls back to "You" when anonymous. TalkBack reads "<name>, you, <role>, accepted".
- [ ] Previews: named and anonymous, 200% font with a long name.
- [ ] Check: `./kotlin build -p android -m impl`; `scripts/lint.sh`.
- [ ] Commit: `feat(talks): your name on your panel row`

### Task 34: core/ui wide form layout (revises Task 18)
**Serves:** R5, R10
**Files:** `feature/talks/impl/src/submit/` (`SubmitLayout`, `@SubmitWidePreviews`) → `core/ui/src/`, `core/ui/README.md`, talks callers

- [ ] Move the width-based margin helper and the 673x841 + 840x900 preview annotation to `core/ui` with feature-neutral names (per README naming); talks uses them. No visual change.
- [ ] README entries in the same commit.
- [ ] Check: `./kotlin build -p android -m ui` and `-m impl`; `scripts/lint.sh`.
- [ ] Commit: `refactor(core/ui): wide form layout and previews`

### Task 35: core/ui single-action BottomActionBar (revises Task 17)
**Serves:** R5, NF1
**Files:** `core/ui/src/components/BottomActionBar.kt`, `core/ui/README.md`, `feature/talks/impl/src/panelinvite/PanelInviteContent.kt`

- [ ] `secondaryLabel`/`onSecondary` become optional; with none, the primary fills the bar. Previews for the single-action case (200% font included). README in the same commit.
- [ ] Panel invite's `AcceptedActionBar` is replaced by it (Leave panel, same style as today).
- [ ] Check: `./kotlin build -p android -m ui` and `-m impl`; `scripts/lint.sh`.
- [ ] Commit: `refactor(core/ui): single-action bottom action bar`
