# Phase 20: Walkthrough

## Current state

- Shipped: Call for Speakers in `feature/talks`, on fakes. The 4-step Submit a talk flow (drafts, validation, first-name greeting, Tracks on wide screens, animated steps), panel speakers with invites, the invitee's Panel invite screen, and read-only Talk details after submit. `core/ui` gained `Android254Scaffold`, `TopBar`, `StepProgressHeader`, `BottomActionBar` (with a single-action overload), `SelectableCard`, `ConfirmDialog`, `WideLayout` and `@Android254WidePreviews`.
- Reviews: changes requested (rounds 1 and 2), approved (round 3). Full `./kotlin test -p android` (739 tests) and `scripts/lint.sh` pass (2026-11-18).
- Deferred (overview Out of Scope): a My talks list (GitHub #174); Kiswahili strings; `SpeakerHistoryCard` and Session detail (Events); switching to the real `TalkSubmissionRepository` (endpoints in "Pending real API"); screenshot tests; a closed-CFP state after 10 Feb; iOS checks (no Xcode).
- Open: maintainer device checks for Talk details, wide Tracks (possible one-frame flash of topics on step 2) and the Leave panel bar; wide previews may render compact in Studio (`WideLayout` reads `containerSize`); the backend must accept empty `materialLinks` entries (#171).
- Carried over: none.
- Known issues: Figma MCP and REST API (images and nodes) are both rate-limited on the Starter plan until ~2026-11-22; the maintainer exports PNGs by hand to `~/Desktop/Figma exports` (zips; unzip with Python, names contain non-ASCII). All exported frames are in `~/Desktop/Figma exports/<page>/`; copies for agents in the session scratchpad `figma/adaptive/` (Task 19: `Submit-a-talk-Panel-Speakers-{Medium-600,Expanded-840,Foldable-673-841}.png`, `Panel-invite-Pending-{Medium-600,Expanded-840}.png`). Frames include an 80dp nav rail (app shell); subtract it when reading margins. Amper prints build errors as `ERROR:` blocks, not `e: ` lines; grep logs with `grep -n -A4 "ERROR"`. Unscoped `./kotlin test -m <module>` exits 1 on iOS/Xcode (and `core/local` iOS) errors; use `-p android`.

## How to verify

- Whole phase: `./kotlin test -p android` (739 tests) and `scripts/lint.sh` pass. On device (fake build): Home → Call for Speakers, fill every step (also a Panel with 2–4 invites and one moderator), Save draft, leave and reopen (fields kept, each link in its own field), Submit → "Talk submitted" toast and Talk details, Back → Home. Home → Panel invite (demo): accept, decline, leave with confirm. Repeat at 600, 673 and 840dp, at 200% font and with TalkBack. Per-task checks follow.
- Task 1: read `docs/api/contract.md` "Talks and notifications"; every R1 item is present with a JSON example.
- Task 3: `./kotlin build -p android` compiles; `scripts/lint.sh` exits 0.
- Task 2: `./kotlin test -p android --include-module=domain` passes; `./kotlin build -p android` compiles; `--include-module=data` passes with 2 skipped (see Deviations).
- Task 4: `./kotlin test -p android --include-module=testing` passes (174 tests).
- Task 5: `./kotlin test -p android --include-module=network` passes (126 tests); `--include-module=data` passes; `scripts/lint.sh` exits 0.
- Task 6: `./kotlin test -p android --include-module=local` passes (125 tests, incl. `panelRolesAndInviteExpiryReadBackEqual`); `--include-module=data` passes.
- Task 7: `./kotlin test -p android --include-module=data` passes (277 tests, 0 skipped); `scripts/lint.sh` exits 0.
- Task 8: `./kotlin build -p android -m ui` passes; previews in `TopBar.kt`, `StepProgressHeader.kt`, `BottomActionBar.kt` compared with Figma 112:689 (not rendered by agents).
- Task 19: `scripts/lint.sh` exits 0; `./kotlin test -p android` passes (10 modules, 1,210 tests). Wide previews for `PanelInviteContent` (Pending, Accepted) and the panel step via `SubmitTalkContent`.
- Task 18: `./kotlin build -p android -m impl` and `./kotlin test -p android --include-module=impl` pass; `@SubmitWidePreviews` (673x841, 840x900) on `SubmitTalkContent` and `SubmittedContent` vs the Medium / Expanded / Foldable frames (not rendered by agents).
- Task 17: `./kotlin build -p android -m impl` and `./kotlin test -p android --include-module=impl` pass; previews in `PanelInviteContent.kt` vs Figma 435:45546, 435:46487, 440:46358, 440:46373, 440:46388, 441:46559, 441:46574, 441:46589, 443:49182. On device: Home → Panel invite (demo) shows "expires in 5 days"; Accept / Decline / Leave panel work.
- Task 16: `./kotlin test -p android --include-module=impl` passes (31 tests).
- Task 15: `./kotlin build -p android -m impl` and `./kotlin test -p android --include-module=impl` pass; previews vs Figma 435:4442, 441:46488, 441:46504, 435:46269, 441:46683, 443:49150, 443:49197. On device: confirm the invite sheet opens (Koin `parametersOf(submissionId)` path) and closing it refreshes the speaker list.
- Task 14: `./kotlin test -p android --include-module=impl` and `--include-module=testing` pass.
- Task 13: `./kotlin build -p android -m impl`, `./kotlin test -p android --include-module=impl`, `./kotlin build -p android -m ui` pass; previews in `ExperienceStep.kt` / `MaterialsStep.kt` / `SubmittedContent.kt` vs Figma 257:1988, 257:2048, 257:2107, 113:425, 268:1071, 113:497.
- Task 12: `./kotlin build -p android -m impl` and `./kotlin test -p android --include-module=impl` pass; previews in `PitchStep.kt` / `ContentStep.kt` / `SubmitTalkContent.kt` vs Figma 112:689, 112:828, 112:963, 115:4566, 268:1021, 435:46123, 113:323, 115:4537 (not rendered by agents). On device: Home → Call for Speakers opens the form; Save draft shows a success toast each time.
- Task 11: `./kotlin test -p android --include-module=impl` passes (10 `SubmitTalkViewModelTest` tests).
- Task 10: `./kotlin test -p android --include-module=shared` passes (114 tests); Home preview (`PlaceholderHomeContentPreview`) should show "Call for Speakers" and "Panel invite (demo)" (not rendered by agents).
- Task 9: `./kotlin build -p android -m ui` passes; on a device, tapping beside the ConfirmDialog card dismisses it and tapping the card doesn't.
- Task 20: `./kotlin build -p android -m ui` and `./kotlin test -p android --include-module=shared` pass (114 tests); the `Android254Scaffold` preview (TopBar + BottomActionBar) in `core/ui/src/components/Scaffold.kt` was not rendered by agents.
- Task 21: `./kotlin build -p android -m impl`, `./kotlin test -p android --include-module=impl` (31 tests) and `scripts/lint.sh` pass; 200% font previews in the talks screens show the bottom bar (not rendered by agents).
- Task 22: `./kotlin test -p android --include-module=shared` (114 tests) and `scripts/lint.sh` pass; placeholder and Debug menu previews render through `ScreenPreviewWrapper` (not rendered by agents).

- Task 23: `./kotlin build -p android -m impl` and `./kotlin test -p android -m ui` pass; `InviteSpeakerSheet.kt` previews (incl. long name + supporting line at 200% font) not rendered by agents. On device with TalkBack: an invitable row reads "Invite <name> as panelist"; an invited row reads name, supporting line and status together.
- Task 24: `./kotlin test -p android --include-module=domain` (96 tests) and `--include-module=impl` (33 tests) and `scripts/lint.sh` pass; previews (returning speaker named/anonymous, Submitted named/anonymous) not rendered by agents. On device: signed in, step 1 reads "Welcome back, <first name>" for a returning speaker and Submitted reads "Thanks, <first name>.".
- Task 25: `./kotlin test -p android --include-module=impl` (37 tests), `--include-module=testing` (174 tests) and `scripts/lint.sh` pass. On device: Submit shows "Talk submitted" over Submitted; with no network it shows "Talk submitted. We'll send it when you're back online." (fake binding never queues, so this needs the real repository).
- Task 26: `./kotlin build -p android -m impl`, `./kotlin test -p android --include-module=impl` (37 tests) and `scripts/lint.sh` pass; previews render the target step (AnimatedContent). On device: Continue slides in from the end edge, Back from the start edge, bars stay still, the progress bar animates, Submitted fades in; with reduce motion on, all snap.
- Task 27: `./kotlin build -p android -m impl` and `scripts/lint.sh` pass; previews render the field's end state. On device: on step 3, "Yes, I have" expands and fades the field in, "Not yet" collapses it; with reduce motion on, it snaps.
- Task 28: `./kotlin test -p android --include-module=impl` (39 tests) and `scripts/lint.sh` pass. On device: tapping Submit on step 4 shows Submitted with the "Talk submitted" toast; an invalid link shows its error and stays.
- Task 31: `./kotlin test -p android --include-module=impl` (42 tests) and `scripts/lint.sh` pass. On device: fill only "Demo repo", Save draft, leave and reopen: the URL is back in Demo repo and Slide deck is empty.
- Task 33: `./kotlin test -p android --include-module=impl` and `scripts/lint.sh` pass. Previews in `PanelSpeakersStep.kt`: named, guest, long name (not rendered by agents). On device with TalkBack: your row reads "<name>, you, <role>, accepted".
- Task 34: `./kotlin build -p android -m ui` and `-m impl`, and `scripts/lint.sh` pass. In Studio: the 673 and 840 previews of `SubmitTalkContent` / `PanelInviteContent` look as before (Medium/Expanded margins), not compact.
- Task 29: `./kotlin test -p android --include-module=impl` and `--include-module=shared`, and `scripts/lint.sh` pass. Previews in `feature/talks/impl/src/details/TalkDetailsContent.kt` (phone: loaded, panel, sending, loading, error; wide: loaded, panel) vs `~/Desktop/Figma exports/Session detail/` (not rendered by agents). Not reachable on device until Task 30.
- Task 30: `./kotlin test -p android --include-module=impl` (47 tests) and `scripts/lint.sh` pass. On device: Home → Call for Speakers → Submit on the last step shows the "Talk submitted" toast and opens Talk details; Back returns to Home.
- Task 32: `./kotlin test -p android --include-module=impl` and `scripts/lint.sh` pass. Previews: Expanded step 1 with Tracks (and 3 selected, 4th disabled), Expanded step 2 without topics, phone step 2 with 3 selected. On device at 840dp: Tracks + Blind review note on step 1; with 3 picked, other chips are disabled and TalkBack reads "Maximum 3 tracks selected".
- Task 35: `./kotlin build -p android -m ui` and `-m impl`, and `scripts/lint.sh` pass. Previews: `BottomActionBarSinglePreview` (filled, disabled, outlined Leave, long label at 200%). On device: an accepted Panel invite shows the full-width outlined "Leave panel" bar as before.
## Changes by task

### Task 1: Update the talks contract
- `docs/api/contract.md`: talk formats `LIGHTNING`/`FULL_SESSION`/`WORKSHOP`/`PANEL`, `ownRole`, PanelInvite `role` + `expiresAt`, `role` on `POST …/panelists`, `GET /v1/me/panel-invites/{submissionId}` and `POST …/response` with examples, open questions list, changelog entry dated 2026-11-17.
- `PanelInvitation` uses `topicIds` (not `topics`), matching the existing `TalkSubmission` field; nests `MemberSummary`.
- The submitter's own speaker entry is documented as status `ACCEPTED`.
- Added a fifth open question: the JSON field name `submit` reports for a missing moderator.
- Response endpoint: 409 for expired or already answered (R1 says expired only).
- NOTE: 409 documented as `CONFLICT`; Task 7 maps it to `Validation` in the repository. Settle when Task 7 runs.

### Task 2: Domain formats, panel roles and rules
- `core/domain`: `TalkFormat` is now Lightning(15) / FullSession(35) / Workshop(60) / Panel(45); `PanelRole`; `PanelInvite.role` + `expiresAt`; `TalkSubmission.ownRole`; `TalkField.Moderator`; `missingFields()` applies the panel rule (2–4 active invites, exactly one moderator). New `CallForSpeakers.closesAt`. `Member.summary()` moved next to `Member`; duplicates in `PeopleFixtures` and `FakeConnectionRepository` removed.
- `core/data` placeholders until Tasks 5–7: stored invites map to role Panelist and `expiresAt` epoch 0; DTO `TALK` ↔ `FullSession`, Lightning/Workshop → `TALK`. Missing moderator reported to the API as `"moderator"` (contract question open).
- `core/testing`: fake invite expiry fixed at 2026-11-07T09:00Z; submitted-panel fixture made complete under the rule.
- Lint: `@Suppress("LargeClass")` (with reason) on the writes test class.
- Fix round: formatting and the two ignored tests below.
- NOTE: the class was already ~734 lines at HEAD; unclear whether HEAD already needed the suppression.

### Task 3: Repository additions and PanelInvitation
- `core/domain`: new `SubmissionStart`, `PanelInvitation` + `PanelSpeaker`; `TalkSubmissionRepository` gains `startSubmission`, `observeInvitation`, `respondToInvite` (KDoc per R3) and `role` on `invitePanelist`.
- Fake and real repository stub the new functions with `TODO(PENDING_TASK)` (`"Task 4"` in the fake, `"Task 7"` in the real one); `role` accepted but not stored yet. Fake also extracts `ALREADY_SUBMITTED` (detekt StringLiteralDuplication).
- Data test `invitePanelist` call sites pass `PanelRole.Panelist`.
- NOTE: KDoc states `Guest: Failure(Unauthorized)` on `observeInvitation` and `respondToInvite` too (R3 states it only for `startSubmission`); kept to match the other methods.
- Escalated to Sonnet (lint round); final string fix applied at the maintainer's request after a third review.

### Task 4: Fake repository and fixtures
- `core/testing`: `FakeTalkSubmissionRepository` implements `startSubmission` (newest Draft, else a new prefilled draft; guest `Unauthorized`), `invitePanelist` stores `role`, `observeInvitation` (NotFound when not invited), `respondToInvite` (Validation when Expired or already answered).
- Fixtures: `Fixtures.fixedNow` (2026-11-02T09:00Z); `panelInvitationForMe` (Kevin's panel, Brian Accepted Moderator, me Pending Panelist, expires fixedNow + 5d) and `expiredInvitationForMe` (Zawadi's, me Expired). Kept in a separate `invitations` store in the fake, so existing paging assertions are unchanged.
- New invites expire at fixedNow + 5 days (replaces `INVITE_EXPIRES_AT`). `respondToInvite` checks status only, not `expiresAt` against the clock.
- `startSubmission` doesn't store the new prefilled draft; the newest non-draft is the last in store order (Accepted has no timestamp).
- NOTE: new `fixedNow`; not checked whether another fixed clock in `core/testing` should be reused.

### Task 5: Network DTOs and API
- `core/network`: DTO formats `LIGHTNING`/`FULL_SESSION`/`WORKSHOP`/`PANEL`, `PanelRoleDto`, `ownRole`, invite `role` + `expiresAt`, invite request `role`, `PanelInvitationDto` / `PanelSpeakerDto`. `TalkSubmissionsApi` gains `getPanelInvitation` and `respondToPanelInvite` (no idempotency key; the contract lists none); `invitePanelist` takes `role` before `idempotencyKey`.
- `TalkFixtures` holds each Task 1 JSON example; contract tests decode them and assert path, method and body for both new calls, plus 404 and 409.
- `PanelInvitationDto` uses `topicIds` (per the contract); Task 7 maps it to topics.
- `core/data` kept compiling: all four formats mapped both ways, `ownRole` sent, `invitePanelist` passes role; queued-invite re-send hardcodes `PANELIST` until Task 7.
- Fix round: three lint findings (detekt braces, ktlint import order and function signature).

### Task 6: Room columns
- `core/local`: `TalkSubmissionEntity.ownRole: String`; `PanelistEntity.role: String` and `expiresAt: Instant?` (nullable: a local invite not yet sent has no server expiry). Database version stays 1.
- DAO test `panelRolesAndInviteExpiryReadBackEqual`: ownRole Moderator, panelist roles and expiresAt read back equal.
- `core/data` kept compiling: `toEntities` stores placeholder role/ownRole "Panelist" and passes the DTO's invite `expiresAt`; `toLocalDraftRow` passes the domain ownRole; local `invitePanelist` writes `role.name` and `expiresAt = null`. Read-side placeholder unchanged for Task 7.
- NOTE: nullable entity `expiresAt` vs non-null domain `PanelInvite.expiresAt`; Task 7's mapper decides the null case and logs it.

### Task 7: Real repository
- `core/data`: mappers carry formats, roles, `expiresAt` and `PanelInvitation` both ways; placeholders from Tasks 2/5/6 removed. `startSubmission` refreshes the first page then answers from Room (cache on failed refresh; `Unauthorized` or empty cache return the mapped failure). Queued invites store and re-send their role. `observeInvitation` fetches on collect; `respondToInvite` is Persistent, 409 → `Validation(field = null)`, 404 → `NotFound`.
- `core/local`: new `TalkSubmissionDao.allByPosition` (used by `startSubmission`).
- Tests: both Task 2 `@Ignore`d tests re-enabled (now queue a moderator + a panelist invite to satisfy the panel rule); queued moderator re-sent as moderator; new `OfflineFirstTalkSubmissionStartTest` (resume, cache fallback, empty-cache Network, returning-speaker prefill, observeInvitation mapped/NotFound, respond success/409/404).
- Escalated to Sonnet (the first implementer hit its turn limit; Sonnet finished from its partial work).

### Task 8: core/ui TopBar, StepProgressHeader, BottomActionBar
- New `TopBar`, `StepProgressHeader` (requires 1 ≤ step ≤ total; overline uppercased in code, TalkBack reads "Step 2 of 4, Content" with a progress range), `BottomActionBar` (navigation-bar insets).
- `Button` gained a `trailingIcon` parameter (last, both overloads) for the primary's arrow. New size tokens `topBarHeight` 64dp, `stepProgressHeight` 4dp. Three strings with accessors. README documents all of it.
- Figma colours mapped to theme roles; icons `ArrowBack` / `ArrowForward` (matched by name).
- Built from Figma REST (PNG + node JSON) after the MCP limit was hit.
- NOTE: not confirmed that `@Android254ComponentPreviews` includes a 200% font scale; README's default Button signature line omits `trailingIcon` (cosmetic).

### Task 9: core/ui SelectableCard and ConfirmDialog
- New `SelectableCard` (radio-style, `shapes.tile`, `StatusBadge(Neutral)` badge top-aligned with the title) and `ConfirmDialog` (a `Dialog` window around a stateless `ConfirmDialogContent` that previews render). Size tokens `selectableRadio`, `selectableRadioBorder`, `selectableRadioDot`, `selectedCardBorder`. README updated.
- Fix round: tapping beside the dialog card now dismisses (full-size Box with a no-indication clickable; the card consumes its own taps); badge top-aligned per Figma 112:689.
- NOTE: Figma's badge clock glyph omitted (signature takes a string only). Figma 440:46388 uses primary for both dialog buttons; destructive uses error per the task text. Figma scrim 40% black vs the platform dialog dim.
- NOTE: `androidx.compose.ui.window.Dialog` is new to the repo; iOS build deferred.

### Task 10: feature/talks modules and Home links
- New `feature/talks/api` (`SubmitTalkKey`, `PanelInviteKey(submissionId)`, `talksKeyRegistration`) and `feature/talks/impl` (`talksModule` with placeholder screens). Amper accepted the duplicate `api`/`impl` names; no rename. Both in `project.yaml`; `appModule` includes `talksModule`.
- `screenName`: "SubmitTalk", "PanelInvite". Home-only links via `PlaceholderRootUiState.showTalkLinks`; the demo link uses `Fixtures.panelInvitationForMe` (core/testing is already a main dependency of shared). Four strings + accessors in core/ui.
- Tests: keys round-trip, screen names, navigate effects on Home; `AppModuleTest` installer count 9 → 11.

### Task 11: SubmitTalk ViewModel
- `feature/talks/impl/src/submit/`: `SubmitTalkUiState` / `SubmitTalkEvent` / `SubmitTalkEffect` and `SubmitTalkViewModel` (loads `startSubmission()`, per-step validation, save-and-advance, submit maps `Validation(field)` to its step, tracks `talk_draft_saved` and `talk_submitted(format)`). Steps per design.md: Panel = Pitch, PanelSpeakers, Content, Materials; others = Pitch, Content, Experience, Materials.
- `module.yaml`: test deps (core/testing, coroutines-test) and the Koin compiler plugin (`:feature:talks:impl`); `viewModelOf(::SubmitTalkViewModel)` in `talksModule`.
- 10 tests on fakes + a local `RecordingAnalytics`: all listed cases plus failed start with retry and non-http links blocking submit.
- Escalated to Sonnet (the first implementer hit its turn limit; its work was kept, plus a lint fix).
- NOTE: `talkFieldNamed` accepts both `topicIds` and `topics` because the fake reports the enum name; consider aligning the fake with the real repository.

### Task 12: Steps 1 and 2 UI
- `feature/talks/impl/src/submit/`: `SubmitTalkRoute` (koinViewModel, effects → navigation/toasts), stateless `SubmitTalkContent`, `PitchStep`, `ContentStep`; 55 strings + accessors in core/ui.
- `libs.versions.toml` + `impl/module.yaml`: new `koin-compose-viewmodel` (Koin 4.2.2 via `version.ref`). `navigation<SubmitTalkKey>` → `SubmitTalkRoute()`; `TalksPlaceholder.SubmitTalk` removed.
- ViewModel change: `draftSaved` state replaced by a `ShowToast(DraftSaved)` effect on every save/Continue (Success tone); test covers two saves in a row.
- Fix rounds: toast fired once only; "Add a takeaway" hidden (not disabled) at 3; one ViewModel path; imports. Escalated to Sonnet (second review: DraftSaved toast used the Error tone).
- NOTE: no takeaway-remove control (Figma draws none); R7 sets no topic cap.

### Task 13: Steps 3, 4 and Submitted UI
- `ExperienceStep` (info note, Not yet / Yes cards, optional where-and-when field, Figma footnote), `MaterialsStep` (two labelled link fields + "Blind review" note), `SubmittedContent` (own `TopBar("Your talk")` with close X, `StateMessage` CheckCircle, Done).
- ViewModel: `slideDeckLink` / `demoRepoLink` with `linkErrors: Set<MaterialLink>` replace the link list; saved as `materialLinks = [slide, repo]`, blanks dropped. `back()` emits `Close` once submitted (Done and close reuse Back).
- core/ui: `TopBar` gained optional `navigationIcon` / `navigationDescription` (defaults: arrow, "Back"); new `TopBarClose` string; README updated. Unused materials strings removed.
- Implemented on Sonnet. The first build had only one of the six frames (a coordinator download bug, since fixed); the review against the frames needed maintainer decisions, then a fix round.
- NOTE: ViewModel test coverage for the slide/demo events and `back()` after submit is thin (existing link test updated only).

### Task 14: Panel speakers and invite sheet ViewModel
- Submit state: `ownRole`, `invites`, `inviteFailed`; events `OwnRoleChanged`, `RetryInvite`, `OpenInviteSheet` (saves the draft, then emits `OpenInviteSheet(submissionId)`), `InvitesChanged` (extra: re-observes after the sheet closes, since the fake's `observeSubmission` emits once). Continue on Panel speakers is blocked on `Panelists` / `Moderator` from `missingFields()`. A failed retry sets `inviteFailed` (no toast).
- New `InviteSpeakerViewModel`: debounced (300 ms) paged `results`, state with query, panel, inviting, inviteFailed, activeCount, `canInvite` (max 4 active); members already on the panel aren't invitable; tracks `panelist_invited(role, result)`. Registered with `viewModelOf(::InviteSpeakerViewModel)`.
- New deps: `androidx.paging.common` (impl), `paging.testing` (impl tests). `RecordingAnalytics` / `Tracked` made `internal` for reuse.
- `FakeTalkSubmissionRepository.invitePanelist` replaces a sync-Failed invite with a new Pending one (per the repository KDoc) instead of Conflict.
- Implemented on Sonnet (heavy-task rule).
- NOTE: the blank-query path of `results` is untested (`asSnapshot` hung). The submitter isn't excluded from search results (R8 doesn't require it).

### Task 15: Panel speakers and invite sheet UI
- `PanelSpeakersStep` (speaker rows with `Avatar` + `StatusBadge`: Invited Primary, Accepted Success, Declined Neutral, Expired Warning, Sending Neutral, Invite failed Error + Retry; own-role `SegmentedButton`; "Invite a speaker"; rule note) and `InviteSpeakerSheet` (`Android254BottomSheet`, `SearchField`, "Invite as" role choice, results as `InviteResults` Idle/Loading/Empty/Failed/Found, Invite failed note). 31 strings in core/ui.
- Sheet shown from `SubmitTalkRoute` local state (no sheet scene strategy in the app); `OpenInviteSheet` opens it, closing sends `InvitesChanged`. No sheet key in `talksModule`.
- Koin: `viewModel { params -> InviteSpeakerViewModel(params.get(), get(), get(), get()) }` with a comment; the constructor reference failed (KOIN-D001, missing `TalkSubmissionId`). Not run on device.
- New dep `androidx-paging-compose` (shared paging version ref).
- Implemented on Sonnet (heavy-task rule). Frames checked in two review passes (all seven).
- NOTE: loading frame 441:46504 has no overline/title above the skeletons; the code keeps them.

### Task 16: PanelInvite ViewModel
- `feature/talks/impl/src/panelinvite/`: `PanelInviteUiState` (sealed: Loading, Error, Loaded(invitation, daysLeft, responding, showLeaveConfirm)), effects `Close` / `ShowToast(PanelInviteMessage: RespondFailed, LeaveFailed, Left)`; `PanelInviteViewModel` observes `observeInvitation`, answers via `respondToInvite` (state from its result; Accept/Decline only while Pending), leave via `leavePanel`, tracks `panel_invite_answered(accepted)` on success. Retry restarts the observe job.
- `clock: Clock = Clock.System` as a defaulted last param (repo convention); `daysLeft` = floor whole days, min 0. Registered in `talksModule` with a params lambda (TalkSubmissionId, KOIN-D001). The navigation entry still shows the placeholder (Task 17).
- Tests (FixedClock at `Fixtures.fixedNow`): all listed cases, plus failed answer, leave open/dismiss and failed leave.
- Implemented on Sonnet (heavy-task rule).
- NOTE: the Error test's Retry half doesn't show recovery to Loaded. LeaveFailed toast goes slightly beyond the task.

### Task 17: PanelInvite UI
- `PanelInviteRoute` (koinViewModel + `parametersOf(submissionId)`) and stateless `PanelInviteContent`: header, inviter line, talk card, "On the panel" rows, info note, `BottomActionBar("Decline", "Accept invite")` while Pending; Accepted shows one full-width outlined "Leave panel" (file-private `AcceptedActionBar`, since `BottomActionBar` has no single-action form) and `ConfirmDialog` to leave; Error `StateMessage`. `navigation<PanelInviteKey>` → `PanelInviteRoute`.
- Talks placeholder enum and screens deleted, with their strings.
- Fix round: removed a permanently disabled "Add to calendar" button and the unused placeholder strings.
- NOTE: `AcceptedActionBar` duplicates ~25 lines of `BottomActionBar` styling; a single-action variant in core/ui would be cleaner. The info note scrolls with content; Figma pins it above the action bar.

### Task 18: Adaptive layouts for Submit a talk
- New `SubmitLayout.kt`: `SubmitLayout` (Compact < 600, Medium ≥ 600, Expanded ≥ 840 via `currentWindowAdaptiveInfo().windowSizeClass`; 673dp → Medium), per-layout side margins from tokens (Medium `space40`, Expanded `space32`, Expanded pitch `space64 + space12`), and the feature-local `@SubmitWidePreviews` (673x841, 840x900).
- `PitchStep` gains `formatColumns` (2 on Expanded; Workshop fills its row); step columns share a private `StepScroll`. Compact unchanged. Expanded steps 2–4 are plain wide columns, as in the frames.
- Built from the maintainer's PNG exports (no node JSON). Implemented on Sonnet (heavy-task rule; the first attempt stopped when the session ended, with no changes).
- NOTE: `@SubmitWidePreviews` and the width helper could move to core/ui once another feature needs them. The Expanded pitch frame shows a "Tracks" chip section ("Pick 1 to 3") that Medium/Foldable don't; not implemented (topics are on the Content step).

## Pending real API

Phase 20 runs against the fake repository; the real endpoints below are not live yet (`docs/api/contract.md`, "Open questions (Call for Speakers)").

- `GET /v1/me/talk-submissions` and `PUT /v1/me/talk-submissions/{id}` (list, save draft, submit).
- `POST /v1/me/talk-submissions/{id}/panelists` (invite a panelist).
- `GET /v1/me/panel-invites/{submissionId}` (the viewer's invitation).
- `POST /v1/me/panel-invites/{submissionId}/response` (accept, decline, leave).
- Contract open questions: panel rule counts and the `field` reported for a missing moderator or panelist; invite expiry (7 days, server-set `expiresAt`); CFP close date (hard-coded 10 Feb 2027 23:59 EAT in `CallForSpeakers.closesAt`); takeaways stored in `outline`, one per line; who issues the ID for a new draft (the app assumes it generates it).
- Open question from Deviations (Task 13): the live poll question has no field in the contract.

### Task 19: Adaptive layouts for panel screens, and final checks
- The Panel speakers and Panel invite frames keep 16dp side margins at 600 / 673 / 840 (after the 80dp nav rail) with full-width content and bottom bars, so `SubmitLayout.sideMargin` returns `screenMargin` for `PanelSpeakers` at every width and `PanelInviteContent` only gains `@SubmitWidePreviews` previews (Pending, Accepted).
- Final checks: lint clean; full Android test run green. Walkthrough gains "Pending real API".
- Implemented on Sonnet (heavy-task rule).
- NOTE: `@SubmitWidePreviews` is now used from panelinvite too.

### Task 20: core/ui Android254Scaffold and the app background
- Files: `core/ui/src/components/Scaffold.kt` (new), `shared/src/App.kt`, `core/ui/README.md`, `.claude/rules/android-ui.md`.
- `Android254Scaffold` wraps material3 `Scaffold` with `containerColor = colorScheme.background`; the topBar slot always sits in a `Box` with `windowInsetsPadding(statusBars)`, since M3 Scaffold leaves status-bar insets to the top bar on edge-to-edge.
- `App()` wraps `AppNavigation` in a root `Surface(fillMaxSize, background)` inside `Android254Theme`; `ToastProvider` sits inside that Surface.
- One `@Android254ScreenPreviews` sample (TopBar + BottomActionBar) through `ScreenPreviewWrapper`; not rendered, and no 200% font check (needs an emulator).
- NOTE: the topBar slot is always status-bar padded, so a screen with no top bar still clears the status bar. Insets not checked on a device.

### Task 21: Talks screens on Android254Scaffold
- Files: `feature/talks/impl/src/submit/SubmitTalkContent.kt`, `SubmittedContent.kt`, `feature/talks/impl/src/panelinvite/PanelInviteContent.kt`.
- SubmitTalk: TopBar + StepProgressHeader in `topBar`, BottomActionBar in `bottomBar`, step scroll takes the scaffold padding; Loading/Error render in `content`, header and bar only when ready. `SubmitLayout` margins and previews unchanged.
- Submitted: TopBar in `topBar`, StateMessage in `content`.
- PanelInvite: new private `PanelInviteActionBar` in `bottomBar` (Pending → BottomActionBar, Accepted → AcceptedActionBar, Declined/Expired → none); leave-confirm dialog stays in the Loaded content.
- NOTE: 200% font bottom-bar visibility judged from code, not rendered; loading/error previews not re-read.

### Task 22: shared screens on Android254Scaffold
- Files: `shared/src/navigation/PlaceholderScreens.kt`, `shared/src/debug/DebugMenuScreen.kt`.
- Root, list, detail, item and supporting (via private `PlaceholderPaneContent`) and `DebugMenuContent` have an `Android254Scaffold` root taking the modifier; content sits inside the scaffold padding, and the debug menu scroll sits inside it too. `PlaceholderSheetContent` unchanged.
- `DebugMenuContent` preview moved from `ComponentPreviewWrapper` to `ScreenPreviewWrapper`; the annotation is still `@Android254ComponentPreviews` (light/dark + 2.0 font only).
- NOTE: previews and `./kotlin build -p android` not run; only the task's Check.

### Task 23: Invite row with the status on top
- Files: `core/ui/src/components/ListItem.kt`, `core/ui/README.md`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`, `feature/talks/impl/src/invite/InviteSpeakerSheet.kt`.
- `ListItem` (and `ListItemBase`) gain an optional `status` slot rendered above the headline; README updated.
- `InviteCandidateRow` drops the trailing Invite button; the row is clickable only when `canInvite`, not invited and not sending, and sends `Invite(memberId, role)`. Non-invitable rows are plain merged rows (no visual disabled state; the "panel is full" note explains it).
- New string `talks_invite_row_label` ("Invite %1$s as %2$s") replaces the unused `talks_invite_action`.
- Previews: added a long name + supporting line row with Invited status (200% via the component annotation).
- NOTE: in public `ListItem`, `status` is declared after `onClick`, not beside `leading`/`trailing` (ordering preference only).
- NOTE: an invitable row's content description replaces the merged text, so TalkBack skips its supporting line (matches the task's wording).

### Task 24: Greet the speaker by first name
- Files: `core/domain/src/people/Member.kt`, new `core/domain/test/people/MemberFirstNameTest.kt`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`, `feature/talks/impl/src/submit/{SubmitTalkUiState,SubmitTalkViewModel,PitchStep,SubmittedContent,SubmitTalkContent}.kt`, `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`; fix round: `feature/talks/impl/src/invite/InviteSpeakerSheet.kt`.
- `val Member.firstName`; sealed `Greeting` (`Named(firstName)` / `Anonymous`) in state, default `Anonymous`. `SubmitTalkViewModel` takes `MemberRepository` and collects `observeMe()`; any `Failure`, or a blank display name, gives `Anonymous`. Koin unchanged (`viewModelOf`).
- Strings: `talks_returning_title` "Welcome back, %1$s", `talks_greeting_speaker`, `talks_submitted_thanks(_named)`; `talks_submitted_body` now takes the thanks line as its first argument.
- Fix round: braces on the Task 23 if-expressions in `InviteSpeakerSheet.kt` (lint BracesOnIfStatements left by Task 23), written as multi-line blocks for ktlint wrapping rules.

### Task 25: Toasts on submit
- Files: `feature/talks/impl/src/submit/{SubmitTalkUiState,SubmitTalkViewModel,SubmitTalkRoute}.kt`, `core/ui/composeResources/values/strings.xml`, `core/ui/src/resources/Android254Strings.kt`, `core/testing/src/fakes/FakeTalkSubmissionRepository.kt`, `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`.
- `SubmitTalkMessage.Submitted` / `SubmittedQueued` (queued when the returned `sync` is `Pending`); the Route maps both to `ToastTone.Success`.
- Fake gains two default-off test switches (KDoc'd): `queueSubmits` (successful submit returns `sync = Pending`) and `submitError` (fails `submit` itself while saves succeed).
- Task text vs spec: the task's "guest's Unauthorized gives Submit failed" test can't hold, since the save before submit rejects a guest first ("Couldn't save your draft", per R7). Following R13, the test uses a `Conflict` from `submit` via `submitError`. ViewModel mapping unchanged.
- First implementer stopped on that case; one follow-up round added the test.

### Task 26: Animate between steps
- Files: `feature/talks/impl/src/submit/SubmitTalkContent.kt`, `core/ui/src/components/StepProgressHeader.kt`, `core/ui/README.md`.
- Step body in `AnimatedContent` keyed on `currentStep`: forward `SlideDirection.Start` (enters from the end edge), back `End`; RTL-aware. Springs from `Android254MotionTokens`, so reduce motion snaps.
- Each step's side margin is computed from the step being drawn, so the outgoing step keeps its margin while sliding out.
- `StepProgressHeader` fill animates (`animateFloatAsState`, spatial spring); semantics still report the target step. README updated.

### Task 27: Animate the experience field
- Files: `feature/talks/impl/src/submit/ExperienceStep.kt`.
- The field sits in `AnimatedVisibility` on `!isFirstTimeSpeaker` (expandVertically + fadeIn / shrinkVertically + fadeOut), specs from `Android254MotionTokens` with `reduceMotion`, as in Task 26.
- Footnote and field share an inner Column with the field's top padding inside the animated content, so a hidden field leaves no extra gap.

### Task 28: Submit from the last step
- Files: `feature/talks/impl/src/submit/{SubmitTalkContent,SubmitTalkViewModel}.kt`, `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`.
- Bug since Task 12: the last step's "Submit" button sent `Continue`, and `continueStep()` returned silently with no next step. Found by the maintainer on device; ViewModel tests sent `Submit` directly, so none caught it.
- The last step's primary now sends `Submit`; `continueStep()` delegates to `submit()` on the last step (which keeps its own saving/draft guards and link validation).
- Tests: Continue on the last step of a complete draft gives `submitted` + Submitted toast; with an invalid link it shows `linkErrors` and stays on Materials.

### Task 31: Materials keep their fields
- Files: `feature/talks/impl/src/submit/SubmitTalkViewModel.kt`, `feature/talks/impl/test/submit/SubmitTalkViewModelTest.kt`.
- Save writes `[slideDeck, demoRepo]` trimmed with `dropLastWhile { isEmpty }`: a leading blank is kept (`["", url]`), a trailing blank dropped; resume (`getOrElse(0/1)`) was already right. `core/data` unchanged: `"\nurl"` splits back to `["", url]`. Fixes the Task 13 deviation (demo repo URL resuming in the slide field).
- Tests: demo-only, both filled, both blank, read back from the fake's stored draft (test helper gained a `talks` parameter).
- NOTE: the backend may reject blank entries in `materialLinks` (open question, see design.md and #171).

### Task 33: Your name on your panel row
- Files: `feature/talks/impl/src/submit/{PanelSpeakersStep,SubmitTalkUiState,SubmitTalkViewModel,SubmitTalkContent}.kt`, `SubmitTalkViewModelTest.kt`, core/ui strings.
- `Greeting.Named` gained `displayName` (defaults to `firstName`); `PanelSpeakersStep` takes the greeting. Named row: headline = display name, supporting "You · <role>", TalkBack label `talks_panel_own_row_label`; Anonymous: headline "You", supporting = role.
- Previews: named, guest, 52-char name (200% via the component annotation).
- NOTE: files changed on disk during the run (Android Studio open); the reviewer confirmed every hunk belongs to Task 33.
- NOTE: no test for the guest fallback; previews only, as the task asks. A blank display name already gives `Anonymous` (Task 24).

### Task 34: core/ui wide form layout
- Files: new `core/ui/src/layout/WideLayout.kt`, `core/ui/src/preview/PreviewAnnotations.kt`, `core/ui/README.md` (new Layout section), `feature/talks/impl/src/submit/{SubmitLayout,SubmitTalkContent,SubmittedContent}.kt`, `feature/talks/impl/src/panelinvite/PanelInviteContent.kt`.
- `WideLayout` (Compact/Medium/Expanded at 600/840dp), `rememberWideLayout()`, `WideLayout.sideMargin()` in core/ui; `@SubmitWidePreviews` → `@Android254WidePreviews`. Talks keeps its own rules (`submitSideMargin`: Pitch at Expanded, PanelSpeakers compact; `formatColumns`).
- Width now from `LocalWindowInfo.containerSize` (density-converted, as shared's `NavigationLayout`) instead of `currentWindowAdaptiveInfo()`, so core/ui needs no adaptive dependency. Thresholds and margins unchanged; both sources are the whole window (the rail isn't subtracted).
- NOTE (reviewer): `containerSize` may be 0 in the Studio preview renderer, making wide previews compact; unverified.

### Task 29: Talk details screen
- Files: new `feature/talks/impl/src/details/{TalkDetailsUiState,TalkDetailsViewModel,TalkDetailsRoute,TalkDetailsContent}.kt`, new `feature/talks/impl/test/details/TalkDetailsViewModelTest.kt`; `feature/talks/api/src/TalksKeys.kt` (`TalkDetailsKey`), `TalksModule.kt`, `PitchStep.kt` (`formatTitle` made internal for reuse), core/ui strings, `shared/src/navigation/AppKeys.kt` (`screenName` "TalkDetails"), `shared/test/navigation/TalksKeysTest.kt`, `shared/test/AppModuleTest.kt` (installer count 11 → 12).
- ViewModel: Loading / Error / Loaded (author first in panel speakers, `isSending` from `sync`); Koin registration uses a lambda with a comment (parameter passing).
- Content on `Android254Scaffold`: status badge, FORMAT · N MIN overline, title, topic chips, Panel · N speakers, About this talk, What attendees will learn, Resources via `LocalUriHandler`; empty sections hidden.
- First Sonnet implementer hit its turn limit after writing the files; a second Sonnet implementer finished (lint fix, AppModuleTest count). Escalated to Sonnet (heavy task, per preferences).
- NOTE (reviewer): wide previews cover loaded and panel only; the frames show a single column at every width.

### Task 30: Submit opens Talk details
- Files: `feature/talks/impl/src/submit/{SubmitTalkContent,SubmitTalkRoute,SubmitTalkUiState,SubmitTalkViewModel}.kt`, deleted `SubmittedContent.kt`, core/ui strings (removed `talks_submitted_title/_thanks/_thanks_named/_body/_done`), `SubmitTalkViewModelTest.kt`.
- `SubmitTalkEffect.OpenDetails(submissionId)` follows the success toast (synced and queued). core/navigation has no replace API, so the Route does `goBack()` then `push(TalkDetailsKey)` (KDoc on the effect); from Home the stack ends `[Home, Details]`. Edge case: if SubmitTalk were alone on a non-Home tab, details would land on Home's stack (not reachable today).
- Removed `submitted`, the outer `AnimatedContent` and the Submitted previews; the Task 26 step animation is unchanged.
- Fix round: the failure tests (repository failure, topics rejection, bad link) assert no `OpenDetails` via an `effectsAfterSubmit` helper (buffered effects, `withTimeoutOrNull(1)`).

### Task 32: Tracks on wide step 1
- Files: `feature/talks/impl/src/submit/{PitchStep,ContentStep,SubmitTalkContent,SubmitTalkRoute,SubmitTalkUiState,SubmitTalkViewModel}.kt`, `SubmitTalkViewModelTest.kt`, core/ui strings (`talks_topics_max_reached`).
- At Expanded width step 1 shows "PICK 1 TO 3" + Tracks chips + Blind review note; step 2 omits topics. The Route sends `TopicsPlacementChanged(onPitch)` from `rememberWideLayout()` in a `LaunchedEffect`; Continue validates topics on that step and `Validation(Topics)` jumps there (`stepIn`). The ViewModel refuses a 4th topic; the UI disables unselected chips at 3 with a `stateDescription`.
- Tests: topics on the pitch → Continue without topics errors on step 1; step 2 doesn't require them; a 4th topic is refused.
- First implementer hit its turn limit; a Sonnet implementer finished (tests, detekt fixes). Fix round 1 disabled chips at the cap; the 3-selected preview needed a second round. Escalated to Sonnet.
- NOTE (reviewer): the placement event lands after the first frame, so at Expanded width topics may flash on step 2 for one frame.

### Task 35: core/ui single-action BottomActionBar
- Files: `core/ui/src/components/BottomActionBar.kt`, `core/ui/README.md`, `feature/talks/impl/src/panelinvite/PanelInviteContent.kt`.
- Task text vs spec: the task says "`secondaryLabel`/`onSecondary` become optional"; the implementer added a single-action overload `BottomActionBar(primaryLabel, onPrimary, modifier, primaryEnabled, primaryStyle = Filled, trailingIcon = ArrowForward)` instead, which meets R5 (a single primary fills the bar) without a nullable pair. Two-action call sites unchanged; shared private `ActionBarBand`.
- Panel invite's `AcceptedActionBar` removed; Leave panel uses the overload with `primaryStyle = Outlined`, `trailingIcon = null` (same look: band, top rule, nav-bar inset).
- Previews: `BottomActionBarSinglePreview` (filled, disabled, outlined Leave, long label); `CONTINUE_LABEL` constant for detekt.

## Deviations from spec

- Task 2's two `@Ignore`d `core/data` tests were re-enabled in Task 7.
- Task 7: a null `PanelistEntity.expiresAt` (invite queued locally, not yet sent) maps to the far-future `UNDATED_INVITE_EXPIRY` (9999-12-31T23:59:59Z), so an unsent invite never reads as expired.
- Task 7: the contract's 409 `CONFLICT` on `POST …/response` maps to `Validation(field = null)` in the repository (per the task text).
- Task 7: `core/local` changed (`TalkSubmissionDao.allByPosition`), though the task's file list names only `core/data`.
- Task 12: Level uses Filter `Chip`s, not `SegmentedButton` (level is null until picked; Figma shows chips).
- Task 12: the draft-saved toast has no Undo action (Figma shows one; the ViewModel has no undo).
- Task 12: weekday/month words in the CFP close label are English literals, pending localisation.
- Task 13 (maintainer decision): Materials follows Figma 113:425 / 268:1071 minus the poll question: two fixed fields, "Slide deck link" and "Demo repo", not R7's add/remove link list. "Live poll question" is dropped; it has no field in the contract (open question).
- Task 13: with only "Demo repo" filled, blanks are dropped on save, so a resumed draft shows the repo URL in the slide field. Fixing it needs a data-layer change (materialLinks is a plain list).
- Task 13 (maintainer decision): Submitted follows Figma 113:497 (top bar, copy "Thanks. The committee will reply by Wed, 10 Feb. You can edit your talk until then.") with "Done" instead of "View my talks" (no My talks screen yet). The first name is omitted: the ViewModel has no member/session source.
- Task 15: Figma's "Copy invite link" button and its notes ("Share the link. They sign up, then see your invite.") are omitted (no spec requirement, no data); the empty-state body reads "Check the spelling and try again." instead of mentioning the link.
- Task 15: the invite sheet adds a Failed state with Try again (not in the spec).
- Task 17: Accepted has no "Add to calendar" (no calendar support); Declined and Expired have no actions (Figma: Undo/Done, Close/Back to invites; R9 gives Expired none); Error omits the header copy; the talk card omits date, time, duration, hall, the viewer's "You" label and "View panel details" (not in `PanelInvitation`).
- Task 26: Submitted fades in through an outer `AnimatedContent` on `submitted` that wraps the whole screen, so the form's top bar fades out with it (Submitted has its own scaffold). Bars stay still between steps, as R13 asks.
