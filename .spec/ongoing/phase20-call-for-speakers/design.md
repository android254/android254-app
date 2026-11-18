# Phase 20: Design

### Full flow in one phase, opening straight into the form
**Decision:** One phase covers the submitter's flow, panel invites (both sides) and adaptive layouts. Home opens the form directly; there's no My talks list.
**Why:** User decision (2026-11-17). Call for Speakers is the one beta-ready feature and needs to be complete by about 11 Dec.
**Tradeoff:** A large phase (19 tasks). A member reaches older submissions only once Profile or a My talks list exists.

### Module is `feature/talks`
**Decision:** The feature is `:feature:talks:api` and `:feature:talks:impl`, package `ke.kotlinke.android254.feature.talks`. Keys: `SubmitTalkKey` and `PanelInviteKey(submissionId)`.
**Why:** The feature holds both the submitter's form and the invitee's screen, and both are about talks.
**Tradeoff:** The name differs from the product name "Call for Speakers". Screen names for analytics keep the product wording.

### Four formats, durations on the enum
**Decision:** `TalkFormat` becomes `Lightning` (15 min), `FullSession` (35), `Workshop` (60) and `Panel` (45), each with `minutes`. The old `Talk` value is removed.
**Why:** User decision (2026-11-17): follow Figma's Step 1 (112:689).
**Tradeoff:** A contract change the backend must confirm. Room is at version 1 with no exported schema and the app isn't released, so entities change in place with no migration.

### Panel roles and the 2-to-4 rule live in the domain
**Decision:** Add `PanelRole { Moderator, Panelist }`. `PanelInvite` gets `role` and `expiresAt`; `TalkSubmission` gets `ownRole` (the submitter's role, default `Panelist`). Active invites are `Pending` or `Accepted`. For a Panel, `missingFields()` reports `Panelists` unless there are 2 to 4 active invites, and `Moderator` (new `TalkField`, after `Panelists`) unless exactly one of the submitter and the active invitees is the moderator. `Expired` already exists; the server sets it.
**Why:** User decision (2026-11-17): enforce what Figma states (435:4442).
**Tradeoff:** The rule is ours until the backend confirms it. The submitter's own role is not in Figma; it's picked on the Panel speakers step.

### Takeaways are stored in `outline`
**Decision:** Step 2's 1 to 3 "Key takeaways" are stored in `outline`, one per line. Blank takeaways are dropped.
**Why:** Avoids another contract field; `outline` already exists and is required.
**Tradeoff:** A takeaway can't contain a line break.

### Start or resume through one repository call
**Decision:** Add `TalkSubmissionRepository.startSubmission(): DomainResult<SubmissionStart>`, where `SubmissionStart(draft, isReturningSpeaker)`. It returns the viewer's newest `Draft` if there is one. Otherwise it returns a new draft with a fresh ID, prefilled from the newest non-draft submission (`priorSpeaking`, `isFirstTimeSpeaker = false`) when one exists. `isReturningSpeaker` is true when the viewer has any non-draft submission.
**Why:** Home opens the form directly, so the flow needs "resume or start" without a list. No past-talks endpoint exists, so returning speaker is derived from the viewer's own submissions.
**Tradeoff:** Only talks submitted through this app count as speaking history.

### The CFP close date is a constant
**Decision:** `CallForSpeakers.closesAt` in `core/domain` is 10 Feb 2027, 23:59 EAT. Step 1's pill reads from it.
**Why:** No endpoint carries it, and only one CFP runs before release.
**Tradeoff:** Changing it needs a release. Logged as a contract question.

### The invitee reads a `PanelInvitation`, not a `TalkSubmission`
**Decision:** Add `observeInvitation(submissionId): Flow<DomainResult<PanelInvitation>>` and `respondToInvite(submissionId, accept): DomainResult<PanelInvitation>`. `PanelInvitation` holds the talk's title, format, topics, who invited, `expiresAt`, the viewer's status and role, and the speakers (submitter first, then invites in order). Answering is online-only (Persistent), like `leavePanel`.
**Why:** User decision (2026-11-17) to include the invitee side. The `/me/talk-submissions` endpoints only serve the submitter's own talks.
**Tradeoff:** Two new endpoints. Answering offline fails with `Network` and is shown as an error.

### Panel speakers is step 2 for a Panel
**Decision:** For a Panel the steps are The pitch, Panel speakers, Content, Materials. Experience is skipped, because each panellist's experience isn't collected. Other formats run The pitch, Content, Experience, Materials.
**Why:** Figma labels Panel speakers "Step 2 of 4" (435:4442).
**Tradeoff:** An assumption to confirm against Figma 435:46123.

### New shared UI goes in `core/ui`
**Decision:** Add `TopBar`, `StepProgressHeader`, `BottomActionBar`, `SelectableCard` and `ConfirmDialog` to `core/ui`.
**Why:** None exists (the scout found none), and Events, Jobs and Profile need the same pieces. CLAUDE.md requires reuse through `core/ui`.
**Tradeoff:** Two `core/ui` tasks come before any feature UI.

### Adaptive layout from the window width
**Decision:** Screens choose Compact (<600dp), Medium (600–839dp) or Expanded (≥840dp) layouts using `currentWindowAdaptiveInfo()` from material3-adaptive, which is already a dependency. Foldable book-portrait (673dp) uses the Medium layout.
**Why:** User decision (2026-11-17) to build the January-scope frames now; no window-size helper exists yet.
**Tradeoff:** A shared helper may move to `core/ui` later, when a second feature needs it.

### Every screen sits in `Android254Scaffold` (2026-11-17)
**Decision:** `core/ui` gets `Android254Scaffold` (material3 `Scaffold` with the background container colour, insets, and top/bottom bar slots). Every screen root uses it: talks, the `shared` placeholder screens and the Debug menu. `App()` paints the background with a root `Surface`. (R12)
**Why:** Maintainer review 1, a hard rule. Screens were Columns, and nothing painted the Material background at runtime; only `ScreenPreviewWrapper` did, so the previews misled.
**Tradeoff:** It touches throwaway placeholder screens, and adds one more `core/ui` component to document.

### Invite results put the status above the name (2026-11-17)
**Decision:** The result row drops the trailing Invite button. Name and supporting text take the full width, the status chip sits above the name, and a row tap invites with the sheet's role. (R8)
**Why:** Review 1: the trailing button squeezed the headline and supporting text, worst at 200% font.
**Tradeoff:** Inviting is a row tap, so TalkBack must say "Invite <name> as <role>". Task 14 (ViewModel) needs no change.

### Greet members by first name (2026-11-17)
**Decision:** `Member.firstName` (the first word of `displayName`) in core/domain. `SubmitTalkViewModel` reads `MemberRepository.observeMe()` for the returning note and Submitted, and falls back to "speaker" / "Thanks." for a guest or signed-out user. (R7)
**Why:** Review 1: "Welcome back, speaker" is impersonal.
**Tradeoff:** The first word is wrong for family-name-first names. The contract has no first-name field.

### Step motion and submit toasts (2026-11-17)
**Decision:** Steps slide horizontally in the direction of travel inside the scaffold's content slot; bars stay still. A submit lands on the existing Submitted screen with a Success toast; an offline submit (Success with `sync = Pending`) gets the same tone with "We'll send it when you're back online." (R13)
**Why:** Review 2: step changes were abrupt and Submit gave no feedback. Offline submits already go to the outbox and return Success, so the queued case is a variant of success, not a failure. "My talks" stays out of scope, so Submitted remains the landing screen.
**Tradeoff:** The fake can't produce a queued submit today and needs a test switch. Animation isn't visible in static previews; it's an on-device check.

### Talk details after submit (2026-11-18)
**Decision:** Submit replaces the form with a read-only Talk details screen modelled on Session detail; the Submitted step is removed. (R7, R13, R14)
**Why:** Maintainer, after the device test: land on the talk itself, not a dead-end success step. My talks is tracked in GitHub #174 for the designer and maintainer.
**Tradeoff:** A new screen with no frame of its own; the "Thanks, <first name>" line goes with Submitted.

### Material links keep their slots (2026-11-18)
**Decision:** Save sends both link slots, keeping an empty string for a blank one, so resume restores each to its field. (R7)
**Why:** Dropping blanks shifted a lone demo repo URL into the slide deck field.
**Tradeoff:** The backend must accept empty entries; recorded as an open question with #171. Typed links would be cleaner but need a contract change.

### Tracks are Topics on wide screens (2026-11-18)
**Decision:** At Expanded width, topics move to step 1 as "Tracks" (max 3) with the Blind review note, per the 840 frame; phones keep them on step 2. (R10)
**Why:** The wide frame shows them there; same data, no contract change.
**Tradeoff:** The ViewModel needs to know where topics are shown to validate the right step.
