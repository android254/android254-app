# Phase 27: Walkthrough

## Summary

- Event detail warns when fewer than 15% of seats are left: a "Few seats left · Free entry" badge, and the seats-left number in the warning colour.
- A full event shows "Full · Waitlist open" and a red 0, and the button becomes "Join the waitlist".
- When you’re going, "Show my ticket" is the main button, and it and "Add to calendar" have icons.
- Cancelling from the waitlist says you’ll lose your place, instead of saying it goes to someone else on the waitlist.
- The debug menu has a "Waitlist promoted" RSVP scenario: an RSVP is waitlisted, and the next refresh gives it a seat.
- When a seat opens up for someone on the waitlist, event detail shows a celebration toast once: "A seat opened up. You’re in!" with "View ticket".
- At font sizes of 150% and above, a toast's button moves below its message, so the message isn't cut off. This applies to every toast with a button.

## Needs your decision

1. "You’ll lose your place on the waitlist." (the cancel dialog for waitlisted members) isn't from Figma.
   Suggested: keep it, unless design has other wording.
2. The toast with its button below the message (150% font and above) isn't from Figma either.
   Suggested: keep it, and show design the 200% screenshots.
3. "View ticket" on the toast only dismisses it, because there’s no ticket screen yet.
   Suggested: keep it for now and connect it when the ticket screen is built.
4. The toast is missed if Home or the Events list picks up the new seat before event detail does.
   Suggested: accept it for this phase.
5. Event detail refreshes after a pull of only 32dp, so scrolling up quickly can refresh by accident. It was like this before the phase.
   Suggested: handle it in a separate issue.

## Deviations from spec

None

## Test it yourself

Setup: a debug build in demo mode (the Maestro flows launch it with `demo: true`), or the previews at the bottom of `EventDetailContent.kt`.

1. Open an event with fewer than 15% of seats left that you haven't RSVP'd to. Expected: an orange "Few seats left · Free entry" badge, the seats-left number in the warning colour, and a filled "RSVP for free".
2. Open a full event that you haven't RSVP'd to. Expected: a red "Full · Waitlist open" badge, 0 seats left in the error colour, and a tonal "Join the waitlist".
3. Open an event you’re going to. Expected: a filled "Show my ticket" with a ticket icon, above a tonal "Add to calendar" with a calendar icon. "Show my ticket" does nothing yet.
4. On an event you’re waitlisted for, tap "Cancel RSVP". Expected: the dialog says "You’ll lose your place on the waitlist."
5. In Profile, open Debug menu, choose "Waitlist promoted" and close it. RSVP to an event, then pull to refresh. Expected: "You’re on the waitlist" first, then "You’re RSVP’d" after the refresh, with the toast "A seat opened up. You’re in!" and "View ticket". Refreshing again shows no second toast.
6. With a phone connected, run `scripts/screenshots.sh -d <serial> --flow event-waitlist`. Expected: four screenshots for each of light and dark at 100% and 200% font: few seats, full, waitlisted and promoted.

## Evidence

Full check: `./kotlin test -p android --include-module=events-impl --include-module=ui --include-module=testing --include-module=shared`; `./kotlin build -p android`; `scripts/lint.sh` (672 tests passed, 0 failed)

| Area | Where | What it covers |
|---|---|---|
| Badge and tile tone | `EventDetailPresentationTest` | All six badges and their order, and the tone for all four seat statuses |
| Seat status and joining a full event | `EventDetailViewModelTest` | Few left, full, and an RSVP to a full event ending waitlisted with no sheet and no effects |
| Few seats and full on screen | Previews in `EventDetailContent.kt` | Few seats (168 of 180), full, and full with the RSVP pending, in light, dark and 200% |
| RSVP’d and waitlisted actions | Previews in `EventDetailContent.kt` | Going, waitlisted, and the waitlisted cancel dialog |
| Promoted demo scenario | `FakeRsvpRepositoryTest` | Waitlisted first, going with a ticket after a refresh, staying going, and an offline refresh changing nothing |
| Detecting a promotion | `EventDetailViewModelTest` | Sent once on refresh and when it arrives by itself; not for an RSVP already going, a normal RSVP, another event, or while a cancel is pending |
| Promotion toast | `EventDetailWaitlistPromotedPreview` | The toast over a going event, in light, dark and 200% |
| Screenshot flow | `.maestro/flows/event-waitlist.yaml` | Few seats, full, waitlisted, promoted. Run on an emulator (Medium Phone, API 37): 4 of 4 combinations passed, 16 screenshots checked. On a phone (OnePlus CPH2363), the same four states were captured over adb in light and dark at normal font; the flow itself hasn't passed there |
| Toast at large font sizes | `ToastTest`, `ToastCelebrateActionPreview` | When the button moves below the message, and the 200% layout |

---

*Below this line is for agents.*

## Current state

- Shipped: all 7 tasks, plus the toast layout for large font sizes. Merged in PR #209 (`Closes #95`).
- Screenshots: `event-waitlist` passed on an emulator (16 shots). On a OnePlus phone, the four states were captured over adb in light and dark at normal font, because the flow timed out over wireless debugging.
- Carried over:
  - Run `event-waitlist`, `event-detail` and `event-rsvp` on a real phone. The last two haven't been rerun since this phase's changes.
- Deferred: a ticket screen (it must connect both "View ticket" and "Show my ticket"), promotion notifications, and seat states on the Events list, calendar and Home.
- Open: the five points under "Needs your decision".
- Known issues: none in the code.

## Changes by task

### Task 1: Seat status, badge and tile tone logic
- `EventDetailUiState.Content` gets a computed `seatStatus`. `EventDetailPresentation.kt` gets `EventDetailBadge`, `eventBadge` and `seatsLeftTone`.
- Tests added to `EventDetailPresentationTest` and `EventDetailViewModelTest`.
- The implementer ran on Sonnet from the start (more than six tests). Review passed first time.

### Task 2: Few seats left and Full on the screen
- Three strings with accessors: `EventDetailStatusFewSeats`, `EventDetailStatusFull`, `EventDetailJoinWaitlist`.
- `EventDetailContent.kt`: the badge is a `when` over `eventBadge`, the seats-left tile uses `seatsLeftTone`, and a full event's action is the tonal "Join the waitlist".
- Previews: few seats, full, and full with a pending RSVP.
- The implementer hit its turn limit while waiting on background builds, then finished by itself. Review passed first time.
- Reviewer NOTE: no test asserts the button change in `EventRsvpActions`; the previews show it.

### Task 3: RSVP’d and waitlisted actions
- `EventDetailContent.kt`: "Show my ticket" is `Filled` with `ConfirmationNumber` and a glow; "Add to calendar" has `CalendarMonth`; the cancel dialog body depends on `Waitlisted`.
- String `event_detail_cancel_waitlist_body` with its accessor.
- The implementer skipped the preview step and said so; a fix round added it. Review passed.

### Task 4: "Waitlist promoted" demo scenario
- `RsvpScenario.WaitlistPromoted`. `FakeRsvpRepository.refreshRsvp` promotes a waitlisted RSVP once through a private `promoteWaitlisted(eventId)`, which also issues the ticket.
- String `debug_menu_rsvp_waitlist_promoted`, its accessor, the `label()` case, and a `refreshRsvp` line in `core/testing/README.md`.
- Review passed first time.

### Task 5: Detect a promotion in the ViewModel
- `EventDetailEffect.WaitlistPromoted`, sent by a private `notifyIfPromoted(new)` from the `observeRsvp` collector and `refreshNow`, just before `visibleRsvp` is overwritten. `applyRsvp` never sends it.
- Six new tests; the test helper now takes any `RsvpRepository`.
- The implementer ran on Sonnet, as planned. Review passed first time.
- Reviewer NOTE: the `checkingStatus` guard has no test of its own.

### Task 6: Promotion toast
- `EventDetailRoute.kt`: `CollectEffects` is an exhaustive `when`; `WaitlistPromoted` shows a `ToastTone.Celebrate` toast with a "View ticket" action that does nothing else.
- Strings `event_detail_waitlist_promoted` and `event_detail_view_ticket` with accessors, and `EventDetailWaitlistPromotedPreview`.
- Review passed first time.

### Task 7: Maestro flow and full checks
- `.maestro/flows/event-waitlist.yaml` (new): `01-few-seats`, `02-full`, `03-waitlisted`, `04-promoted`. `docs/screenshots.md` lists the flow.
- Nothing changed under `backend`, `docs/api`, `core/domain`, `core/data` or `core/network` compared with `origin/main`.
- Review passed first time, including a check against the device-screenshots skill’s known quirks.

### After the tasks: emulator run
- The first runs failed at light 200%: the flow's swipe back to the top pulled past 32dp and refreshed, which promoted the RSVP too early. The flow now scrolls to the title, then in steps shorter than 32dp.
- The 200% shots showed the toast cut off to "A seat opened …", which broke NF2. `ToastPill` now stacks the action under the message when `stacksToastAction(hasAction, fontScale)` is true (1.5 and above). Review passed.
