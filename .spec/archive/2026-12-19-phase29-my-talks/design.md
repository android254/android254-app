# Phase 29: Design

### Where My talks opens from
**Decision:** From Home's Submit a talk shortcut (which now opens My talks instead of the form), from a My talks row in
the Profile placeholder, and by Back from Your talk, which now sits above My talks on the back stack.
**Why:** The maintainer's choice on #174. Members need their older talks, not only the newest draft.
**Tradeoff:** One more tap to start a talk from Home. Profile's real "Your talks" card waits for Track 1 (#80).

### Editing a submitted talk
**Decision:** A submitted talk can be edited until `CallForSpeakers.closesAt`. The contract's `PUT
/v1/me/talk-submissions/{id}` accepts a `SUBMITTED` talk while the call is open; the talk stays `SUBMITTED` with
`editedAt` set, every submit field is checked, and `CONFLICT` comes back after the call closes. The repository gains
`saveChanges(submission)`, which is OfflineFirst like `saveDraft`. A rejected change keeps the edited talk on the phone
with `sync = Failed(error)`. `discardChange(id)` fetches the server's version and replaces the local one, so it works
only online.
**Why:** The maintainer's choice ("Yes, until 10 Feb"), and the Submitted screen already promises it. Re-fetching on
discard avoids storing a second copy of every talk.
**Tradeoff:** Discard change fails while offline, with the usual network error. The backend must agree to the PUT
change; it's listed as Pending in the contract.

### Status shape
**Decision:** `Submitted` gains `editedAt: Instant?`. `Accepted` becomes `Accepted(submittedAt, slot:
TalkSlotDomain?)` and `Declined` becomes `Declined(submittedAt)`. `TalkSlotDomain` holds `eventId`, `sessionId`,
`eventTitle`, `startsAt` and `venueName`.
**Why:** The progress timeline shows the submit date in every state, and an accepted talk shows its scheduled session.
**Tradeoff:** `Accepted` and `Declined` stop being objects, so every `when` on the status changes in the first task.

### Starting and resuming
**Decision:** `SubmitTalkKey` becomes `SubmitTalkKey(submissionId: String? = null)`. With no ID the form starts a new
draft: `startSubmission()` now always prepares a new draft (prefilled for a returning speaker) instead of resuming the
newest one. With an ID, `startSubmission(id)` returns that talk with the same `isReturningSpeaker`: a draft resumes,
and a submitted talk opens as Edit talk.
**Why:** The list has a Start a new talk button and opens each draft from its own row, so the form can't guess.
**Tradeoff:** Nothing resumes "the newest draft" by itself any more. The list makes that one tap.

### List order
**Decision:** `observeMySubmissions(decidedFirst: Boolean)` returns Drafts, then Submitted, then Decided (Accepted, then
Declined), each most recently changed first. With `decidedFirst`, the groups run Decided, Submitted, Drafts. My talks
passes `decidedFirst` once the call has closed. The real repository sorts in its Room query; the API order doesn't
change.
**Why:** The design groups the list into sections, and flips the order after the call closes. Paging can only insert
section headers if the rows arrive already grouped.
**Tradeoff:** A list that's still loading groups only the pages fetched so far.

### Reusing a talk
**Decision:** `reuseAsDraft(id)` creates a new draft with a fresh ID, copying the title, format, abstract, outline,
level, topics, materials and prior speaking, but not the panelists or own role. It returns the draft, and Your talk
opens it in the form.
**Why:** The "Not selected" state offers Reuse as a new draft. The repository already makes draft IDs.
**Tradeoff:** A panel has to invite its speakers again.

### Your talk sections
**Decision:** Follow Figma: Abstract, Topics, Progress ("Where your talk is") and Outline (the takeaways, numbered).
Panel speakers and Resources stay, below Outline, when a talk has them. The top bar reads "Your talk".
**Why:** Figma has no panel or resources example, but dropping them would hide data the member entered.
**Tradeoff:** The order of those two sections is our guess until design reviews it.

### Progress timeline component
**Decision:** A new `core/ui` component, `StatusTimeline(steps)` with `StatusTimelineStep(title, supporting, state)`,
where the state is `Done`, `Current`, `Upcoming` or `Closed`. Talks builds the steps in a pure presentation function.
**Why:** No existing component draws a vertical stepper (`StepProgressHeader` is a horizontal bar). Figma's
`TalkStatusStep` has these four states.
**Tradeoff:** None noted.

### View session
**Decision:** View session opens `EventDetailKey(slot.eventId)` for now. Once phase 28 merges, a follow-up switches it
to the session key using `slot.sessionId`.
**Why:** The two phases run side by side, and phase 28's key doesn't exist on main yet.
**Tradeoff:** Until the follow-up, the member lands on the event and has to find their session in the agenda.

### States Figma doesn't show
**Decision:** A draft whose save was rejected shows "DRAFT · NOT SAVED" in the error tone, with "Your last change
wasn't saved. Open it to try again." A guest, or any other load failure, gets the Error state. A queued change shows
"SENDING…". Share the news shares "I'm speaking at Android254: <title>", adding " · <event title>, <date>" when the talk
has a slot.
**Why:** These cases exist in the data but have no frame.
**Tradeoff:** Copy to confirm with the designer.
