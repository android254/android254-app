# Phase 27: Specification

## Requirements

### R1. Seat states on event detail
- The badge shows the first of these that applies:
  1. the event is cancelled: "Event cancelled" (Error);
  2. the viewer is going: "You’re RSVP’d" (Success);
  3. the viewer is waitlisted: "You’re on the waitlist" (Warning);
  4. the event is full: "Full · Waitlist open" (Error);
  5. fewer than 15% of seats are left: "Few seats left · Free entry" (Warning);
  6. otherwise, including an event with no capacity limit: "RSVP open · Free entry" (Success).
- The seats-left tile is Warning with few seats left, Error at 0, and Neutral otherwise, whatever the viewer's RSVP. The Going and Sessions tiles don't change.
- The thresholds come from `seatStatus(event)` in `core/domain`. The feature doesn't compute its own.
- **Check:** `EventDetailPresentationTest` covers all six badges and the three tile tones. `EventDetailViewModelTest` asserts the seat status on the emitted content. The Few seats left and Full · Waitlist previews match Figma `187:15359` and `187:15574`.

### R2. Join the waitlist
- When the event is full and the viewer hasn't responded or has cancelled, the action is a tonal "Join the waitlist" button. Otherwise it stays the filled "RSVP for free".
- Joining uses the existing RSVP write, with the same pending, failure, timeout and unresolved behaviour. The server decides whether the result is going or waitlisted, and the screen shows what it returns.
- A waitlisted result shows "You’re on the waitlist", with no confirmation sheet, no celebration and no ticket button.
- **Check:** `EventDetailViewModelTest`: `RsvpClicked` on `Fixtures.fullEvent` ends in content with `Waitlisted(1)`, no confirmation sheet and no effects. The Full · Waitlist preview shows the button.

### R3. Waitlist promoted
- When the viewer's RSVP for the open event goes from waitlisted to going, the screen shows one Celebrate toast: "A seat opened up. You’re in!" with the action "View ticket".
- It applies when the new status arrives on its own while the screen is open, when a cached waitlisted status is replaced by a fresh going one as the screen opens, and after pull-to-refresh.
- It shows once per promotion. Refreshing again, rotating, or reopening the event doesn't repeat it.
- It doesn't show for a normal RSVP, for an RSVP that was already going when first read, while the viewer's own RSVP or cancel is pending, or when the screen changes to another event.
- The "RSVP confirmed" sheet doesn't open for a promotion.
- "View ticket" dismisses the toast and does nothing else.
- **Check:** `EventDetailViewModelTest` asserts the emitted effects for each case. The Waitlist promoted preview matches Figma `291:32220` (light) and `291:32265` (dark).

### R4. RSVP'd and waitlisted actions
- When going, "Show my ticket" is a filled button with the ticket icon, above a tonal "Add to calendar" with the calendar icon. "Cancel RSVP" stays a text button.
- When waitlisted, the actions stay "Add to calendar" (now with its icon) and "Cancel RSVP".
- The cancel dialog's body is "You’ll lose your place on the waitlist." when waitlisted, and stays "Your place will be given to someone on the waitlist." when going. Its title and buttons don't change.
- **Check:** the going, waitlisted, and waitlisted cancel dialog previews.

### R5. Reproducing the states in demo mode
- The debug menu's RSVP scenarios include "Waitlist promoted". With it on, an RSVP is waitlisted at position 1, and the next refresh of that RSVP returns going and issues the ticket. Further refreshes stay going.
- `.maestro/flows/event-waitlist.yaml` starts from a fresh demo launch and shoots few seats left, full, on the waitlist, and promoted, in that order, each after asserting the state's key text.
- **Check:** `FakeRsvpRepositoryTest` covers the scenario. `maestro check-syntax` passes on the flow, and the flow passes on a device before the code PR.

## Non-Functional Requirements

- **NF1. Scope:** nothing changes under `backend/`, `docs/api/`, `core/domain/`, `core/data/` or `core/network/`. Checked with `git diff --stat origin/main -- backend docs/api core/domain core/data core/network`, which prints nothing.
- **NF2. Accessibility:** every seat state is readable as text in the badge, not only by colour. At 200% font, no new label is cut off in a way that hides its meaning. Checked in the 200% previews.
- **NF3. Tokens:** theme roles and `Android254Theme` tokens only, with no raw hex and no ad-hoc dp. Checked in review.
