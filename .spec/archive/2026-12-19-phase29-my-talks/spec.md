# Phase 29: Specification

Figma frames are in the "My talks (new)" section (`2455:8351`) of the Kotlin Kenya app file
(`DsYW3jrxkn1IyYGIQKwstT`). Dates use the existing short formats, e.g. "Wed, 10 Feb" and "Thu, 3 Dec 2026".

## Requirements

### R1. Contract and status shape
- `docs/api/contract.md`: `PUT /v1/me/talk-submissions/{id}` also accepts a `SUBMITTED` talk while the call is open. The
  talk stays `SUBMITTED`, `editedAt` is set, every submit field is checked (`VALIDATION_FAILED` with `field`), and the
  reply is `CONFLICT` after the call closes. This is marked Pending (backend to confirm).
- `SUBMITTED` gains `editedAt` (nullable). `ACCEPTED` carries `submittedAt` and an optional `slot` (`eventId`,
  `sessionId`, `eventTitle`, `startsAt`, `venueName`). `DECLINED` carries `submittedAt`.
- Domain: `TalkSubmissionStatus.Submitted(at, editedAt = null)`, `Accepted(submittedAt, slot = null)`,
  `Declined(submittedAt)`, and `TalkSlotDomain`. DTOs, mappers, Room storage and fixtures carry the new fields.
- Fixtures add a submitted full session (not a panel), a declined lightning talk, and an accepted talk with a slot
  on the 23 Feb 2027 meetup. The existing accepted talk has no slot.
- **Check:** `TalkMappers` and contract tests round-trip each status with its new fields; `./kotlin test -p android
  --include-module=domain --include-module=network --include-module=local --include-module=data
  --include-module=testing` passes.

### R2. My submissions order and starting a talk
- `observeMySubmissions(decidedFirst: Boolean = false)` emits Drafts, then Submitted, then Accepted, then Declined,
  each most recently changed first. With `decidedFirst = true`: Accepted, Declined, Submitted, Drafts. This holds in
  the fake and in `OfflineFirstTalkSubmissionRepository`.
- `startSubmission(id: TalkSubmissionId? = null)`: with no ID it always returns a new draft (fresh ID, `FullSession`,
  blank fields, prefilled `priorSpeaking` for a returning speaker), even when a draft already exists. With an ID it
  returns that talk in any status, or `Failure(NotFound)`. `isReturningSpeaker` keeps its meaning in both cases.
- **Check:** `FakeTalkSubmissionRepositoryTest`, `OfflineFirstTalkSubmissionRepositoryTest` and
  `OfflineFirstTalkSubmissionStartTest` assert the order for both values and the new start behaviour.

### R3. Saving and discarding changes to a submitted talk
- `saveChanges(submission)` saves a `Submitted` talk: `Failure(Validation(field))` before storing anything when a field
  is missing (first in `TalkField` order), `Failure(Conflict)` when the talk isn't `Submitted` or the call has closed,
  else OfflineFirst like `saveDraft`. `Success` comes with `editedAt = now` and `Synced`, or `Pending` when retries run
  out. On rejection the edited talk stays with `sync = Failed(error)`, and the status stays `Submitted`.
- `discardChange(id)` fetches the server's version, replaces the local talk with it and returns it `Synced`.
  `Failure(Network)` when offline, and the local talk is left as it was.
- `resendUnsynced()` re-sends a queued change (new pending op `EDIT`). The fake has a switch, `editError`, to reject
  `saveChanges`.
- **Check:** `OfflineFirstTalkSubmissionWritesTest` and `FakeTalkSubmissionRepositoryTest` cover success, queued,
  rejected, missing field, closed call, and discard online and offline.

### R4. Reusing a talk as a new draft
- `reuseAsDraft(id)` stores and returns a new `Draft` with a fresh ID and `lastSavedAt = now`, copying the title,
  format, abstract, outline, level, topics, material links, prior speaking and first-time flag. It has no panelists,
  and `ownRole` is the default. `Failure(NotFound)` for an unknown ID.
- **Check:** fake and `core/data` tests assert the copied and the reset fields.

### R5. Status timeline component
- `core/ui` gets `StatusTimeline(steps: List<StatusTimelineStep>)`, where a step has a `title`, an optional
  `supporting` line and a `state`: `Done` (filled check), `Current` (ringed dot), `Upcoming` (empty ring) or `Closed`
  (ring with a cross). Done steps are joined by a primary line, the rest by an outline line, as in Figma
  `TalkStatusStep` (`2455:10586`).
- TalkBack reads each step as "<title>, <state>, <supporting>".
- **Check:** `StatusTimelinePreview` shows all four states in light, dark and 200%, and `core/ui/README.md` documents
  the component.

### R6. My talks rows
- Each row shows an icon tile, a status overline, the title and a supporting line:
  - Draft: pencil icon, or a people icon for a Panel. Overline "DRAFT · SAVED <when>" ("just now", "<n> min ago",
    "<n> h ago", "yesterday", "<n> days ago"). Supporting "<Format> · <n> min · <detail>", where the detail is "Waiting
    for <n> speaker(s) to accept" when a panel has pending invites, else "<n> field(s) left", else "Ready to submit".
  - Submitted: clock icon, overline "SUBMITTED", supporting "<Format> · <n> min · Edit until Wed, 10 Feb", or "…
    · Editing closed · Decision after review" once the call has closed.
  - Accepted: check icon, overline "ACCEPTED", supporting "<event title> · Tue, 23 Feb, 6:30 pm" with a slot, else
    "<Format> · <n> min · Slot to be confirmed".
  - Declined: info icon, overline "NOT SELECTED", supporting "<Format> · <n> min · Reuse it as a new draft".
  - A queued talk's overline ends "· SENDING…", and a draft's supporting line ends "Sends when you're back online".
    A rejected one shows "· NOT SENT" (submitted) or "· NOT SAVED" (draft) with an error-tone tile and overline,
    and the supporting line "Your last edit wasn't saved. Open it to try again." (draft: "change").
- Format labels: "Lightning talk", "Full session", "Workshop", "Panel".
- **Check:** `MyTalksPresentationTest` asserts every case above.

### R7. My talks screen
- Top bar "My talks" with Back. Above the list, an `InlineNote`:
  - Open: "Call for speakers closes Wed, 10 Feb" / "You can edit drafts and submitted talks until then. Decisions are
    shared after the call closes."
  - Open and offline: "You're offline" / "Changes on this phone send when you reconnect. You can keep editing until
    Wed, 10 Feb."
  - Closed: "Call for speakers closed on Wed, 10 Feb" / "Submitted talks are with the committee. Drafts stay here, ready
    for the next call."
- While the call is open, a filled "Start a new talk" button with a plus icon. It's absent after the call closes.
- Sections "Drafts", "Submitted" and "Decided", each shown only when it has rows. The order follows R2, with
  `decidedFirst` once the call has closed.
- Loading: the note and button, then skeleton rows. Empty: "No talks yet" / "Pitch a lightning talk, a full session, a
  workshop or a panel. Drafts save as you go, so you can finish later." with a tonal "Start a new talk". Error:
  "Couldn't load your talks" / "Check your connection and try again. Your drafts on this phone are safe." with "Try
  again".
- Tapping a draft opens the form for it; tapping any other row opens Your talk.
- **Check:** `MyTalksViewModelTest` (on fakes, with a fixed clock and `FakeConnectivityMonitor`); previews of Default,
  Dark, Empty, Error, Loading, Call closed and Changes not sent at 360dp and 412dp, light, dark and 200%, matching
  Figma `2455:8352`, `2456:8512`, `2456:8540`, `2456:8560`, `2456:8580`, `2456:8635`, `2456:8680`, `2456:8734` and
  `2456:8822`.

### R8. Your talk
- Top bar "Your talk". A status badge, the title, and a meta line "FULL SESSION · 35 MIN · INTERMEDIATE" (the level is
  left out while null).
- The badge, note and bottom actions for each state:
  - Submitted, call open: "Submitted · Reply by Wed, 10 Feb"; pencil note "You can edit until Wed, 10 Feb" /
    "Reviewers always see your latest version. Editing closes when the call does."; filled "Edit talk".
  - Submitted, call closed: same badge; lock note "Editing closed on Wed, 10 Feb" / "The committee is reviewing the
    version you submitted. Decisions are shared in the app and by email."; no actions.
  - Submitted, rejected change: error badge "Submitted · Not sent"; error note "Your last change wasn't saved" /
    "<Field> was rejected, so reviewers still see your previous version. Fix it and send again, or discard the
    change." (without a field: "Reviewers still see your previous version. Send it again, or discard the change.");
    outlined "Discard change" and filled "Fix and resend".
  - Submitted, queued: "Sending…" badge, otherwise as Submitted.
  - Accepted, no slot: success badge "Accepted"; success note "Your talk is in" / "Organisers are fitting it into the
    programme. We'll notify you when your time slot is set. Details are locked now; message the organisers to change
    anything."; filled "Share the news".
  - Accepted, with a slot: a "Your session" section with the event title as its overline and a card "TUE, 23 FEB ·
    6:30 PM", the venue, and "Your session page is live."; lock note "Talk details are locked now that your talk is
    on the programme. To change your title or abstract, message the organisers."; outlined "Share the news" and
    filled "View session".
  - Declined: neutral badge "Not selected"; info note "Thanks for pitching" / "The committee couldn't fit this talk
    into this season's programme. It stays here, and you can reuse it as a new draft."; filled "Reuse as a new draft".
- Then Abstract, Topics (chips), a "PROGRESS" overline with "Where your talk is" and the timeline, Outline (the
  takeaways numbered), and Panel speakers and Resources when present. Empty sections are hidden.
- Timeline steps:
  - Submitted: done, with the submit date, plus " · Edited <when>" when edited.
  - Call open: "Open for edits", current, "Until the call closes on Wed, 10 Feb. Reviewers see your latest version."
    Call closed: "Call closed", done, "Wed, 10 Feb 2027".
  - "In review": upcoming, "The committee reads every pitch after the call closes."; current once closed, "The
    committee is reading every pitch."; done once decided.
  - "Decision": upcoming, "You'll get a notification and an email either way."; done with "Accepted" or "Not
    selected".
  - "On the programme": upcoming, "Accepted talks get a time slot and a session page in Events."; current when
    accepted without a slot, "Organisers are fitting it into the programme."; done with the slot's date; closed when
    declined.
- **Check:** `TalkDetailsPresentationTest` for the badge, note, actions and timeline in every state;
  `TalkDetailsViewModelTest`; previews of each state in light, dark and 200%, matching Figma `2455:10587`,
  `2456:9916`, `2456:9957`, `2456:9985`, `2456:10106`, `2456:10166`, `2456:10298`, `2456:10460` and `2456:19537`.

### R9. Your talk actions
- Edit talk and Fix and resend open the form for the talk (Edit talk mode).
- Discard change calls `discardChange`. Success shows the server's version; failure shows the error toast and keeps
  the screen.
- Share the news shares "I'm speaking at Android254: <title>", adding " · <event title>, <Tue, 23 Feb>" with a slot.
- View session opens `EventDetailKey(slot.eventId)`.
- Reuse as a new draft calls `reuseAsDraft` and replaces Your talk with the form on the new draft.
- **Check:** `TalkDetailsViewModelTest` asserts each effect, the shared text (`FakeShareService.shared`) and the
  repository state after Discard and Reuse.

### R10. Edit talk
- Opening the form with a submitted talk shows Edit talk: top bar "Edit talk", a "Submitted · Edit until Wed, 10 Feb"
  badge under the step header, step 1 heading "Update your pitch" with "Reviewers see your changes once you save them
  on the last step. Until then, they see the version you submitted.", "Cancel" in place of Back on step 1, and "Save
  changes" on the last step. Edits aren't saved as a draft along the way.
- Save changes calls `saveChanges`. `Validation(field)` jumps to that field's step with its error. Success, queued
  included, replaces the form with Your talk and shows the toast "Changes saved. Reviewers see the new version." Any
  other failure shows "Save failed" and stays.
- Leaving with unsaved edits (Back, Cancel or system back) asks "Discard your changes?" / "Reviewers will keep seeing
  the version you submitted. You can edit again until Wed, 10 Feb." with "Keep editing" and "Discard". Without edits,
  it just leaves.
- Opening Edit talk after the call has closed shows Your talk instead.
- **Check:** `SubmitTalkViewModelTest` cases for edit mode; previews matching Figma `2456:19469`, `2456:19496` and
  `2456:19510`.

### R11. Navigation and entry points
- `MyTalksKey` in `talks-api`, registered for saved state, with the screen name "MyTalks". `SubmitTalkKey(submissionId:
  String? = null)`: no ID starts a new draft, a draft's ID resumes it, and a submitted talk's ID opens Edit talk.
- Home's Submit a talk shortcut opens `MyTalksKey`. The Profile placeholder has a "My talks" row that opens it.
- A first submit from My talks lands on Your talk, and Back returns to My talks.
- **Check:** `TalksKeysTest`, `HomeViewModelTest` and `PlaceholderRootViewModelTest` assert the keys; on a device, Home →
  My talks → a draft → Submit → Back returns to My talks.

### R12. Screenshot flow
- A Maestro flow `my-talks` captures My talks, Your talk (submitted) and Edit talk step 1, in light and dark at 100%
  and 200% font, on the demo fakes.
- **Check:** `scripts/screenshots.sh --flow my-talks` passes on an emulator or a phone, and `docs/screenshots.md` lists it.

## Non-Functional Requirements

- **NF1. Accessibility:** rows read their status, title and supporting line as one item, and the timeline reads each
  step's state. Touch targets are at least 48dp. Checked in previews at 200% and with TalkBack on a device.
- **NF2. Results all the way up:** the new repository functions return `DomainResult`, and the ViewModels use
  `onSuccess` / `onFailure`. Checked in review.
