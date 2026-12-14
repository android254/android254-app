# Phase 29: Walkthrough

## Summary

- The API contract now says which ticket, check-in and event-day endpoints are live and which are pending.
- There is a "Your ticket" screen with the QR code, the attendee, the event and the door code. It also covers loading, no ticket yet and a failed load. No button opens it yet.
- The screen goes to full brightness while a ticket is showing, and back afterwards.

## Needs your decision

1. PR #215 is merged, but #98 also asks for the backend team's agreement to the Attendance section.
   Suggested: ask them, and close #98 once they agree.
2. Nothing serves `GET /v1/events/{eventId}/ticket`, so real members have no ticket until it's built.
   Suggested: open a backend issue for it now, due before 23 January.
3. The spec gives no text for what TalkBack reads while the ticket loads. The app says "Loading your ticket".
   Suggested: keep it.
4. Nobody has looked at the ticket's previews yet.
   Suggested: open `TicketContent.kt` in Android Studio and check light, dark and 200% font.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Attendance. The three `/rsvp` endpoints are Live; the ticket and the four check-in endpoints are Pending.
2. In the same file, open Home. The event-day ticket card is Pending. Now and next, and the venue, Wi-Fi and host, are Live.

## Evidence

Full check, before each code PR: `./kotlin test -p android`, `./kotlin build -m androidApp -p android`, `scripts/lint.sh`.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Read against the routes in `backend/supabase/functions/events/index.ts` |
| Screen brightness | `core/platform/src/brightness/` | Builds for Android. No automated test: it needs a real phone |
| Ticket states | `events-impl` → `TicketViewModelTest` | Ticket shown, today or not, no ticket, failures, retry, and one read failing while the other is slow |
| Ticket key | `shared` → `AppKeysTest` | Saved state and the `Ticket` screen name |
| Ticket labels | `events-impl` → `TicketPresentationTest` | Day and date line in EAT, entry type labels |

---

*Below this line is for agents.*

## Current state

- Done: task 1 (PR #215, merged), tasks 2 to 4.
- Now: PR 2 (#100, tasks 2 to 5) on branch `feat/ticket-screen`. Next is task 5.
- After task 5, stop and give the maintainer PR 2's screenshot list from `tasks.md`.
- Known issues: iOS can't be built here. `QrScanner.android.kt:94` has an existing `@OptIn` build warning. `kotlin.bat build` has no quiet flag, so send its output to a log.

## Changes by task

### Task 1: Contract status
- `docs/api/contract.md`: Status column on the Attendance table, a caching note under `Ticket`, three event-day rows in the Home table, and a changelog entry.
- One fix round: the venue, Wi-Fi and host row named `observeEvent`, which Home doesn't call. It now reads from the next meetup event.
- Reviewer note: the older "Your next meetup" row still names `observeEvents(chapterId)`, but the code uses `observeNextEvent`. Left as it is.

### Task 2: Full brightness
- New `FullScreenBrightness()` in `core/platform/src/brightness/`, with Android and iOS actuals, and a README section.
- The iOS actual is unverified.

### Task 3: Ticket key and ViewModel
- `TicketKey(eventId)` in `events-api`, named `Ticket` in `AppKeys.kt`. `TicketViewModel` and `TicketUiState` in `events-impl/src/ticket/viewmodel/`. The ViewModel takes an `EventId`, so the route wraps the key's string.
- On Sonnet from the start, as a heavy task. One fix round: a failed read now shows straight away instead of waiting for the other read, and each read handles its own failure.
- Reviewer note: no test covers a repository flow that throws.

### Task 4: Ticket screen
- `TicketContent`, `TicketRoute` and `TicketPresentation` in `events-impl/src/ticket/`, registered in `EventsModule.kt`, with new `ticket_*` strings.
- `AppModuleTest` now expects 17 screens instead of 16. That file wasn't in the task's list.
- On Sonnet from the start, as a heavy task. It passed review, then had one fix round so the no-ticket and error messages scroll at 200% font.
- Reviewer notes: at 320dp wide the QR plate fits with no room to spare. The loading skeleton doesn't announce when loading ends.
