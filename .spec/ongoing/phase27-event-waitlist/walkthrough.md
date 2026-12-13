# Phase 27: Walkthrough

## Summary

- Event detail now works out whether an event has few seats left or is full, and which badge and tile colour that means. Nothing looks different on screen yet.

## Needs your decision

1. "You’ll lose your place on the waitlist." (the cancel dialog for waitlisted members, Task 3) isn't from Figma.
   Suggested: keep it, unless design has other wording.

## Deviations from spec

None

## Test it yourself

Nothing visible yet.

## Evidence

Full check: `./kotlin test -p android --include-module=events-impl`; `scripts/lint.sh`

| Area | Where | What it covers |
|---|---|---|
| Badge and tile tone | `EventDetailPresentationTest` | All six badges and their order, and the tone for all four seat statuses |
| Seat status and joining a full event | `EventDetailViewModelTest` | Few left, full, and an RSVP to a full event ending waitlisted with no sheet and no effects |

---

*Below this line is for agents.*

## Current state

- Done: Task 1. Next: Task 2 (few seats left and Full on the screen).
- Branch `feat/95-waitlist`, not pushed. Running under `--all`.
- `Content.seatStatus`, `eventBadge(status, rsvp, seats)` and `seatsLeftTone(seats)` are ready for the UI.
- Known issues: none. `./kotlin` works in Git Bash on Windows with `-p android --include-module=<name>`.

## Changes by task

### Task 1: Seat status, badge and tile tone logic
- `EventDetailUiState.Content` gets a computed `seatStatus`. `EventDetailPresentation.kt` gets `EventDetailBadge`, `eventBadge` and `seatsLeftTone`.
- Tests added to `EventDetailPresentationTest` and `EventDetailViewModelTest`.
- The implementer ran on Sonnet from the start (more than six tests). Review passed first time.
