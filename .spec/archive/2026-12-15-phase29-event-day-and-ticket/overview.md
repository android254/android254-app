# Phase 29: Event day and ticket

## Goal

Get a member from home to the door and through the day: a QR ticket they can show without a connection, and a Home screen that becomes the day's guide. This is the epic #97, one of the flows the 23 January meetup depends on.

## What This Phase Delivers

- **Ticket (#98, #100):** a "Your ticket" screen with the QR code, the attendee's name, the event and the door code. It turns the screen brightness up while it's open. The ticket buttons on event detail, the waitlist toast and the Events tab open it.
- **Event day on Home (#99):** on the day of a meetup the member is going to, Home shows the doors-open time, their ticket, what's on now and next, the venue with Wi-Fi details to copy, and the host.
- **Offline (#101):** both screens keep working from the cache, with a note that says so.
- The ticket contract section reviewed, with live and pending endpoints listed (#98).
- A demo-mode launch argument that sets the app's clock to the meetup, so a person can take the event-day screenshots.

## Pull Requests

One PR per sub-issue, merged in this order:

1. #98: task 1
2. #100: tasks 2 to 5
3. #99: tasks 6 to 11
4. #101: tasks 12 to 14

## Out of Scope

- **Serving tickets from Supabase.** `GET /v1/events/{eventId}/ticket` stays pending. Until it lands, real members see "Your ticket isn’t ready yet", and the full ticket works only on fakes.
- **The "Checked in · Welcome" toast** (Figma `291:32144`). Issue #100 says to confirm it first, and check-in is the next Track 2 feature.
- **The organiser's check-in scanner.**
- **"Live poll open"** on the session that's on now. There is no poll to open (phase 28 left it out).
- **Maestro flows.** The maintainer takes the screenshots by hand from the list in `tasks.md`.
- Tablet and foldable ticket layouts (post-MVP), the drawer and the notification bell.
- Event-day mode for online events, for members who aren't going, and for meetups outside the chapter Home shows.

## Success Criteria

- In demo mode on the event day, Home → ticket card → "Your ticket" → Back works on a real phone, in light and dark.
- In airplane mode, a ticket and venue seen once still show, with the offline notes.
- Every Figma state listed in #99, #100 and #101 has a preview in light, dark and 200% font.
- On any other day, Home looks and behaves as it does now.
- `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.

## Related Docs

- Issues #98, #99, #100 and #101, closed by the code PRs, not the plan PR. Parent epic: #97.
- `docs/roadmap.md` → Features. `README.md` → Event day mode, ticket & check-in. `docs/requirements.md` → Home, Events, Platform services.
- `docs/api/contract.md` → Attendance, Home.
- Figma (file `DsYW3jrxkn1IyYGIQKwstT`): Home event day `199:6970`, dark `199:21833`, offline `199:21854`. Ticket `199:21901`, dark `199:21933`, offline `199:21965`. Components: TicketCard `199:5121`, SponsorRow `193:780`.
