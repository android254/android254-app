# Phase 20: Specification

## Requirements

### R1. Contract covers the whole flow
- `docs/api/contract.md` → Talk submissions lists the format values `LIGHTNING`, `FULL_SESSION`, `WORKSHOP`, `PANEL`; `ownRole` on a submission; `role` and `expiresAt` on a panel invite; `role` in the invite request body.
- It adds `GET /v1/me/panel-invites/{submissionId}` (returns a `PanelInvitation`) and `POST /v1/me/panel-invites/{submissionId}/response` with `{ "accept": Boolean }` (returns the updated `PanelInvitation`; 409 when expired), with JSON examples.
- An "Open questions" list for the backend team covers: the panel rule (one moderator, 2 to 4 panelists), the 7-day expiry, the CFP close date, takeaways stored in `outline`, and who issues a submission ID.
- **Check:** read the section; every field and endpoint above is present with an example.

### R2. Formats and panel rules in the domain
- `TalkFormat` is `Lightning`, `FullSession`, `Workshop`, `Panel`, with `minutes` 15, 35, 60 and 45.
- `PanelRole` is `Moderator` or `Panelist`. `PanelInvite` has `role` and `expiresAt`. `TalkSubmission` has `ownRole` (default `Panelist`).
- `TalkField` order: Title, Abstract, Outline, Level, Topics, Panelists, Moderator.
- For a Panel, `missingFields()` has `Panelists` unless there are 2 to 4 active (Pending or Accepted) invites, and `Moderator` unless exactly one of `ownRole` and the active invites' roles is `Moderator`. Other formats never report either.
- `CallForSpeakers.closesAt` is 10 Feb 2027 23:59 EAT. `Member.summary()` is in `core/domain`.
- **Check:** `./kotlin test -p android --include-module=domain`.

### R3. Repository additions
- `startSubmission()` returns the newest `Draft`, or else a new draft (fresh ID, format `FullSession`, blank fields) prefilled with `priorSpeaking` and `isFirstTimeSpeaker = false` from the newest non-draft submission. `isReturningSpeaker` is true when any non-draft submission exists. A guest gets `Unauthorized`.
- `invitePanelist(id, memberId, role)` stores the invite with that role. A non-Panel still fails with `Validation`.
- `observeInvitation(submissionId)` emits the viewer's invitation, or `Failure(NotFound)` when the viewer isn't invited. `respondToInvite(submissionId, accept)` sets the viewer's status to Accepted or Declined; it fails with `Validation` when the invite is Expired or already answered.
- Each new or changed function's KDoc states what it returns, its errors and guest access.
- The fake implements all of it. `Fixtures` adds a Panel with `me` invited (Pending, Panelist), an expired invitation for `me`, and a Draft for `me` (existing) used for resume.
- **Check:** `./kotlin test -p android --include-module=testing` (fake tests assert on returned values).

### R4. Network, Room and real repository
- DTOs, `TalkSubmissionsApi` and JSON fixtures cover R1's fields and endpoints. Contract tests decode every new example.
- Room stores `ownRole`, each panelist's `role` and `expiresAt`, and new format names, at version 1 (no migration).
- `OfflineFirstTalkSubmissionRepository` implements R3: `startSubmission` reads the Room cache after refreshing the first page of my submissions (a failed refresh with a cache still answers from cache); `observeInvitation` fetches on collect with no cache; `respondToInvite` is Persistent and maps 409 to `Validation`. Invite writes carry `role` through the outbox.
- **Check:** `./kotlin test -p android --include-module=network`, `--include-module=local`, `--include-module=data`.

### R5. New `core/ui` components
- `TopBar(title, onBack)`, `StepProgressHeader(step, total, label)` ("STEP 2 OF 4 · CONTENT" plus a progress bar), `BottomActionBar(secondary, primary)` (two buttons, the primary filled with a trailing arrow; the secondary is optional, so a single primary fills the bar), `SelectableCard(selected, title, description, trailingBadge, onClick)` (radio card), and `ConfirmDialog(title, body, confirmLabel, dismissLabel, destructive)`.
- Wide form layout helpers (the Medium/Expanded/Foldable side margins and a 673x841 + 840x900 preview annotation) live in `core/ui`, not in a feature.
- Each has previews with `@Android254ComponentPreviews` through `ComponentPreviewWrapper`, and `core/ui/README.md` documents it in the same commit.
- TalkBack: `SelectableCard` is a radio button with its selected state; the progress header announces "Step 2 of 4, Content".
- **Check:** `./kotlin build -p android -m ui`; previews in the IDE.

### R6. Feature module and Home links
- `:feature:talks:api` holds `SubmitTalkKey` and `PanelInviteKey(submissionId: String)` and their `NavKeyRegistration`. `:feature:talks:impl` holds the screens, ViewModels and `talksModule` (with `navigation<K>` and `navKeys("talks", …)`). Both are in `project.yaml`, and `shared` loads `talksModule`.
- `screenName` reports "SubmitTalk" and "PanelInvite".
- The fake Home tab shows "Call for Speakers" (opens `SubmitTalkKey`) and "Panel invite (demo)" (opens `PanelInviteKey` for the fixture invitation). Other tabs don't show them.
- **Check:** `./kotlin test -p android --include-module=shared` (keys round-trip, screen names); Home preview shows both buttons.

### R7. Submit a talk: steps, validation and drafts
- On open, the flow calls `startSubmission()` and shows Loading, then step 1 of the result. A failure shows the Error state with Retry.
- Step 1 (The pitch): "Open · Closes Wed, 10 Feb" pill, title (max 65, counter), format cards with durations. A returning speaker sees the returning-speaker note (Figma 268:1021) titled "Welcome back, <first name>", or "Welcome back, speaker" when no member is signed in.
- Step 2 (Content): abstract (max 600, counter), 1 to 3 takeaways ("Add a takeaway" hidden at 3), level, topics (from `TopicRepository`).
- Step 3 (Experience): "Not yet" or "Yes, I have"; "Yes" shows the optional where-and-when field. "Not yet" sets `isFirstTimeSpeaker = true`.
- Step 4 (Materials): material links (add and remove; each must be an `http(s)` URL or it shows an error). A resumed draft shows each saved link in the field it was entered in (an empty slide deck link doesn't move the demo repo link up).
- Panel step order follows design.md (Panel speakers replaces Experience as step 2).
- Continue from a step with a missing required field on that step shows the field's error (e.g. Title missing, 112:963) and stays. Back goes to the previous step; back on step 1 leaves.
- Save draft calls `saveDraft` and shows "Draft saved" (115:4566). Continue also saves. A `Pending` save still counts as saved; a `Failure` shows an error toast and keeps the edits.
- Submit on the last step calls `submit`. `Validation(field)` jumps to that field's step with its error. Success replaces the form with Talk details for the submission (R14); Back from there returns to Home.
- **Check:** `./kotlin test -p android --include-module=talks-impl` (ViewModel tests on fakes assert on emitted state and effects).

### R8. Panel speakers and the invite sheet
- The Panel speakers step lists the submitter (their display name, with "You · <role>" as supporting text and a role picker; "You" when no member is signed in) then each invite with name, role and status (Invited, Accepted, Declined, Expired). An invite with `sync = Pending` shows "Sending…"; one with `Failed` shows "Invite failed" and a Retry action that re-invites the member with the same role.
- The info note states the panel rule; Continue is blocked with the rule's message while `Panelists` or `Moderator` is missing.
- "Invite a speaker" opens the InviteSpeaker sheet: a search field over `MemberRepository.searchMembers`, results with an Invite action and a role choice, Loading, No results (441:46683), and Invite failed (443:49150) when `invitePanelist` returns `Failure`. Members already on the panel show as added, not invitable. A fifth active invite can't be added.
- Each result shows the name and supporting line at full width beside the avatar, with its status (Invited, Sending…) as a chip above the name. Tapping an invitable result invites the member with the chosen role; there is no trailing button.
- **Check:** ViewModel tests for invite success, failure, retry, the cap of 4 and blocked Continue; previews of each state.

### R9. Panel invite (invitee)
- `PanelInviteKey` shows the invitation: "Panel invite · Expires in N days", who invited, the talk card, "On the panel" speakers with role and status, and Decline / Accept invite.
- States: Loading, Pending, Accepted (with Leave panel), Declined, Expired (no actions), Error with Retry, and Leave confirm (a `ConfirmDialog`; confirming calls `leavePanel`, then returns to Home with the toast "You left the panel").
- Accept or Decline calls `respondToInvite`; a failure shows an error toast and keeps the buttons.
- **Check:** ViewModel tests on the fake; previews of each state.

### R10. Adaptive layouts and previews
- Submit a talk, Panel speakers, Submitted and Panel invite follow the Medium (600), Expanded (840) and Foldable (673) frames, picked by window width (design.md).
- At Expanded width, step 1 shows the topic chips as "Tracks" (pick 1 to 3) and the "Blind review" note (Figma Step 1 · Expanded 840); step 2 then omits topics. Continue validates topics on the step that shows them. At every width, more than 3 topics can't be picked.
- Every screen-level `...Content` has previews through `ScreenPreviewWrapper` with `@Android254ScreenPreviews` plus 673x841 and 840x900 devices, with state variants through `@PreviewParameter`. Previews render Content, never Route.
- **Check:** IDE previews match the Figma frames named in each task.

### R11. Analytics
- The flow tracks `talk_draft_saved`, `talk_submitted` (with `format`), `panelist_invited` (with `role`, `result`), and `panel_invite_answered` (with `accepted`) through `Analytics.track`.
- **Check:** ViewModel tests with a recording fake `Analytics` assert the events and properties (the call to an external service is the result).

### R12. Screen structure and app background
- `App()` paints `colorScheme.background` with a root `Surface`.
- Every screen-level composable, in features and in `shared` (placeholder screens, Debug menu), has an `Android254Scaffold` root (core/ui), never a `Column`: top bar, bottom bar and content slots, the background colour and system-bar insets. Bottom sheets keep `Android254BottomSheet`.
- `.claude/rules/android-ui.md` states the rule, and `core/ui/README.md` documents `Android254Scaffold`.
- **Check:** `./kotlin build -p android`; `./kotlin test -p android --include-module=shared` and `--include-module=impl`.

### R13. Step motion and submit feedback
- Moving between Submit a talk steps animates: Continue slides the next step in from the end edge, Back slides the previous step in from the start edge. The top bar, progress header and bottom bar stay in place; the progress bar animates to the new step.
- On step 3 (Experience), choosing "Yes, I have" expands and fades in the optional "where and roughly when" field; choosing "Not yet" collapses and fades it out. Reduce motion snaps.
- A submit that returns `Success` opens Talk details with a Success-tone toast "Talk submitted". When the returned submission's `sync` is `Pending` (queued in the outbox), the toast is Success-tone and reads "Talk submitted. We'll send it when you're back online."
- A submit `Failure` is unchanged: `Validation(field)` jumps to the field's step; any other failure shows the "Submit failed" toast and stays on the last step.
- **Check:** `./kotlin test -p android --include-module=impl` (ViewModel tests assert the toast effect per result); previews still render the target step.

### R14. Talk details
- `TalkDetailsKey(submissionId)` in the talks api opens a read-only screen that observes `observeSubmission(id)`, laid out after the Session detail frames (Panel · Upcoming, Live, Medium 600, Expanded 840): `TopBar` with back; a status `StatusBadge` ("Submitted · Reply by Wed, 10 Feb", or "Sending…" while `sync` is Pending); "FORMAT · N MIN" overline; title; topic chips; for a Panel, "Panel · N speakers" (submitter and invites with role and status); "About this talk" (abstract); "What attendees will learn" (takeaways); "Resources" (slide deck, demo repo; tapping opens the URL). Empty sections are hidden.
- Loading uses `Skeleton`; NotFound or other failures show `StateMessage` with Retry.
- No share, bookmark or check-in (the talk isn't scheduled).
- **Check:** ViewModel tests on the fake (loaded, panel speakers, queued shows Sending…, NotFound → Error); previews per state at phone, 673 and 840.

## Non-Functional Requirements

- **NF1. Font scale:** every screen works at 200% font: no clipped text, the bottom action bar stays visible. Checked in the 2.0 previews.
- **NF2. Accessibility:** format and experience cards are radio buttons in TalkBack; status labels are read with the name ("Amina Otieno, panelist, invited"); touch targets are at least 48dp.
- **NF3. No new null state:** new domain fields aren't nullable (requirements: "No state is expressed as null").
