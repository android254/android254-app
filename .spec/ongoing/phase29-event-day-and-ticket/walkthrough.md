# Phase 29: Walkthrough

## Summary

- The API contract now says which ticket, check-in and event-day endpoints are live and which are pending.
- The app can turn the screen to full brightness and restore it afterwards. Nothing uses it until the ticket screen lands.

## Needs your decision

1. PR #215 is merged, but #98 also asks for the backend team's agreement to the Attendance section.
   Suggested: ask them, and close #98 once they agree.
2. Nothing serves `GET /v1/events/{eventId}/ticket`, so real members have no ticket until it's built.
   Suggested: open a backend issue for it now, due before 23 January.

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

---

*Below this line is for agents.*

## Current state

- Done: task 1 (PR #215, merged) and task 2.
- Now: PR 2 (#100, tasks 2 to 5) on branch `feat/ticket-screen`. Next is task 3.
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
