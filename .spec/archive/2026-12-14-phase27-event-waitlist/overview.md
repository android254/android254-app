# Phase 27: Event waitlist

## Goal

Make event detail honest about capacity: warn when seats are running out, offer the waitlist when the event is full, and celebrate when a waitlisted member gets a seat. This is issue #95. Event detail (#202) and RSVP (#203) are in place, but every event still shows "RSVP open · Free entry" whatever its seat count.

## What This Phase Delivers

- **Few seats left:** below 15% of capacity, event detail shows the "Few seats left · Free entry" badge, and the seats-left number turns to the warning colour.
- **Full · Waitlist:** at 0 seats, it shows the "Full · Waitlist open" badge, the 0 in the error colour, and "Join the waitlist" in place of "RSVP for free".
- **Waitlist promoted:** when a waitlisted member's RSVP becomes going, a celebration toast says "A seat opened up. You’re in!" with a "View ticket" action, over the normal RSVP'd screen.
- The RSVP'd actions match Figma: "Show my ticket" is the filled button, and it and "Add to calendar" have icons.
- Cancelling from the waitlist no longer says the place goes to someone else on the waitlist.
- A debug menu scenario that promotes a waitlisted RSVP, and a Maestro flow that shoots the new states.

## Out of Scope

- A ticket screen. "View ticket" only dismisses the toast, and "Show my ticket" still does nothing, until one exists.
- A new design for a member who is on the waitlist. Issue #95 links none, so the "You’re on the waitlist" badge and its actions stay as they are, without the position.
- Push or inbox notifications for a promotion, and the toast on any screen other than event detail.
- Seat states on the Events list, the calendar and Home.
- Backend and API contract changes. The server already waitlists a full event's RSVP and promotes the first waitlisted member when someone cancels.
- The iOS frame (`291:33201`). It's a native chrome reference, and iOS can't be run from this project's Windows or Android setup.

## Success Criteria

- `EventDetailViewModelTest` covers the seat status on the emitted state, joining the waitlist of a full event, and when the promotion effect is and isn't sent.
- Previews show Few seats left, Full · Waitlist and Waitlist promoted in light, dark and at 200% font.
- `./kotlin build -p android`, the tests of every touched module and `scripts/lint.sh` pass.
- Before the code PR: the `event-waitlist`, `event-detail` and `event-rsvp` Maestro flows pass on a real phone in light and dark, and the PR includes those shots. The main session runs this with the user's OK; it isn't an implementer task.

## Related Docs

- Issue #95 (closed by the code PR, not the plan PR). Parent epic: #90.
- Figma file `DsYW3jrxkn1IyYGIQKwstT`: Few seats left `187:15359`, Full · Waitlist `187:15574`, Waitlist promoted `291:32220`, Waitlist promoted · Dark `291:32265`.
- `docs/requirements.md` → Events (`feature/events`), Domain rules (`seatStatus`), State components (the Celebrate toast), Debug menu.
- `README.md` → Capacity states, and "Status colour means status".
- `core/ui/README.md` → StatusBadge, StatTile, Button, Toast.
- Rules: `.claude/rules/code-structure.md`, `.claude/rules/android-ui.md`; `docs/preferences.md`.
