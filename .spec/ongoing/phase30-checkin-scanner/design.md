# Phase 30: Design

### Ship on fakes
**Decision:** The feature uses `FakeCheckInRepository`. The check-in endpoints stay Pending in the contract, and the backend work gets its own issue.
**Why:** The epic allows it ("listed as pending in the phase walkthrough with its endpoint"), and Supabase serves only RSVP and session routes today.
**Tradeoff:** Real scan-to-result time over the network can't be measured until the backend lands. Switching to `NetworkCheckInRepository` is one line in `RepositoryModule.kt`.

### Organiser role on the profile
**Decision:** `Member` gains `isOrganiser: Boolean`, `false` when the payload omits it. The entry point reads it from `MemberRepository.observeMe()`.
**Why:** Chosen by the maintainer over the ticket's entry type or relying on `FORBIDDEN`. One flag matches the existing `acceptsMentees` and `openToWork` fields.
**Tradeoff:** It's app-wide, not per event or chapter, and the live `GET /v1/me` won't send it until the backend adds it, so real members see no entry point until then. The API still answers `FORBIDDEN` for non-organisers. The Room version goes up, and the existing destructive migration clears the cache once.

### Undo and live count left out
**Decision:** The scanner has no undo and no checked-in count.
**Why:** None of #103–#106 asks for them. The repository already supports both for a later phase.
**Tradeoff:** A wrong check-in can't be reversed from the app yet.

### No double check-ins on retry
**Decision:** The ViewModel remembers when a failed attempt for a code started. If a retry of that code returns Already checked in with a first check-in time at or after that moment, it shows Checked in.
**Why:** A retry is a new call with a new `Idempotency-Key`. If the first call landed but its reply was lost, the backend answers Already checked in, which would wrongly suggest the ticket was used before (see the architecture's persistent-writes decision).
**Tradeoff:** It relies on the device and server clocks being close. A real earlier check-in less than a few seconds before the failed attempt could be shown as Checked in.

### Scans pause while busy
**Decision:** The ViewModel ignores scans while a check-in is in progress, while a sheet is open, and while offline. `ScanDeduplicator`'s 2 s window stays as is.
**Why:** The camera keeps reading the same ticket while the organiser looks at the sheet.
**Tradeoff:** None that matters at the door; "Scan next" is one tap.

### Manual code field in core/ui
**Decision:** `ManualCodeField` goes in `core/ui` as a component, since Figma names it one (in the tabletop frame) and wraps `TextField`, which is how the frame draws it.
**Why:** The tabletop layout (post-MVP) will reuse it.
**Tradeoff:** A README entry and component previews in addition to the screen.

### Figma frames not read during planning
**Decision:** The copy in `spec.md` is a draft. The implementer follows it, and the main session compares the device screenshots with the Figma frames (Scanner / Checked in, Already checked in, Not on the list; Result=…; Tabletop — Idle) before each PR and lists copy or layout fixes.
**Why:** The Figma connector hit its plan's call limit while planning.
**Tradeoff:** Possibly one fix round per UI PR.

### A QR code that isn't a ticket gets its own message
**Decision:** When a scan returns `Validation` (the payload isn't an Android254 ticket), the scanner shows "This isn’t an Android254 ticket" with "Scan next", separate from Not on the list and from the connection error. Decided by the maintainer on 2026-12-15, after testing on a phone.
**Why:** A random QR code showed nothing at all, and the plan would have shown it as a connection error. Not on the list would suggest a real ticket that isn't registered.
**Tradeoff:** One more state with its own copy and preview, added in Tasks 11–12.

### Check-in is offered only in demo mode until the endpoints are live
**Decision:** Home, the Events list and event detail treat a member as an organiser only when `member.isOrganiser` and `CheckInAvailability.isAvailable` are both true. `DemoCheckInAvailability` returns whether demo mode is on. The Profile organiser badge is unchanged.
**Why:** The backend sends `isOrganiser` but has no check-in endpoints, and `CheckInRepository` is the fake, so a real organiser would lose RSVP and tickets and every scan would fail.
**Tradeoff:** When `NetworkCheckInRepository` is bound, the `CheckInAvailability` binding in `repositoryModule` must be switched too, or check-in stays hidden.

### Scanner follows the 27 Dec Figma frames; organisers get their ticket on Home
**Decision:** The camera screen is dark in both themes, while code entry and the scanned-ticket sheet follow the app’s theme, as the light sheet in Figma does. It follows the 27 Dec frames: count, corner frame, hint, torch, and a "Camera access is off" screen with "Open settings". The camera is requested once on opening, with no explanation screen. "Enter code" opens a quick sheet for one person, which grows to a full screen for typing many codes; with no camera the full screen opens at once. This is ours because Figma has no phone frame for it. Results show in place in a coloured panel with the person’s photo, and the scanned-ticket sheet uses the same panel. The door in the title is left out. On the event day an organiser's ticket card shows on Home below the check-in card; the Events list and event page still show none.
**Why:** Doors don't exist yet, and the Home frame shows the ticket.
**Tradeoff:** The dimming outside the frame is ours, for legibility; the frames show a plain black camera.

### Ended events speak in the past tense
One rule, `hasEnded` (`endsAt < now`), drives the Events badges and event detail with no timer; Home hides the ticket from `endsAt` itself, matching when check-in closes and when Home already recomputes.
