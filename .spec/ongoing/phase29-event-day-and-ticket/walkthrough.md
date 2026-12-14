# Phase 29: Walkthrough

## Summary

- The API contract now says which ticket, check-in and event-day endpoints are live and which are pending. Nothing in the app has changed yet.

## Needs your decision

1. The backend team hasn't agreed to the Attendance section of the contract yet, and #98 asks for that.
   Suggested: ask them to review the PR. Write `Part of #98` in it, and `Closes #98` only once they agree.
2. Nothing serves `GET /v1/events/{eventId}/ticket`, so real members have no ticket until it's built.
   Suggested: open a backend issue for it now, due before 23 January.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Attendance. The three `/rsvp` endpoints are Live; the ticket and the four check-in endpoints are Pending.
2. In the same file, open Home. The event-day ticket card is Pending. Now and next, and the venue, Wi-Fi and host, are Live.

## Evidence

Full check, before each code PR: `./kotlin test -p android`, `./kotlin build -m androidApp -p android`, `scripts/lint.sh`. Not run yet, because task 1 is docs only.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Read against the routes in `backend/supabase/functions/events/index.ts` |

---

*Below this line is for agents.*

## Current state

- Done: task 1 (PR 1, #98), on branch `docs/ticket-contract-status`.
- Next: merge PR 1, then start task 2 on a new branch from `main` (PR 2, #100, tasks 2 to 5).
- After task 5, stop and give the maintainer PR 2's screenshot list from `tasks.md`.
- Known issues: none.

## Changes by task

### Task 1: Contract status
- `docs/api/contract.md`: Status column on the Attendance table, a caching note under `Ticket`, three event-day rows in the Home table, and a changelog entry.
- One fix round: the venue, Wi-Fi and host row named `observeEvent`, which Home doesn't call. It now reads from the next meetup event.
- Reviewer note: the older "Your next meetup" row still names `observeEvents(chapterId)`, but the code uses `observeNextEvent`. Left as it is.
