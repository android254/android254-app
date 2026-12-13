# Phase 27: Design

### Promotion is detected in `EventDetailViewModel`
**Decision:** The ViewModel compares the last RSVP it showed for the event with the new one, and sends a `WaitlistPromoted` effect when the status goes from `Waitlisted` to `Going` with no write pending. Both places that take in a fresh RSVP (the `observeRsvp` collector and `refreshNow`) use the same check.
**Why:** `observeRsvp` already emits the cached RSVP and then the fresh one, so a promotion that happened while the app was closed is caught on open without new storage. It needs no API or database change.
**Tradeoff:** If Home or the Events list stores the fresh "going" status first, event detail never sees the change and shows no toast. The RSVP'd badge and the ticket button are still right. Covering every case needs the `WAITLIST_PROMOTED` notification, which is separate work.

### The promotion is an effect, shown with the existing Celebrate toast
**Decision:** `EventDetailRoute` shows `ToastMessage(tone = Celebrate, actionLabel = "View ticket")` for the effect. Nothing about the promotion is kept in `EventDetailUiState`.
**Why:** Figma draws the shared Celebrate toast, and `docs/architecture.md` makes toasts effects that only the Route shows. Effects wait for a collector and are delivered once, so rotation can't repeat the toast.
**Tradeoff:** The toast is drawn by the app's toast host, so the screen preview has to place a static `Toast` over the content.

### "View ticket" is there but only dismisses the toast
**Decision:** Show the action as Figma draws it, with an empty handler.
**Why:** There's no ticket screen. "Show my ticket" on the same screen already does nothing for the same reason, and issue #95 asks for every Figma state to be built.
**Tradeoff:** It's a button that doesn't do what it says until the ticket screen lands. That work must wire up both buttons.

### Seat status is derived from the event, not stored
**Decision:** `EventDetailUiState.Content` exposes `seatStatus` as a computed property over `seatStatus(event)`. The badge, tile tone and action follow from it and the RSVP.
**Why:** It can't drift from the event's counts, and ViewModel tests can assert it on the emitted state.
**Tradeoff:** The seat counts are as old as the cached event. A member can tap "RSVP for free" and end up waitlisted if the last seat has just gone; the screen then shows what the server returned.

### The waitlisted screen keeps its current look
**Decision:** Only the cancel dialog's body changes for a waitlisted member.
**Why:** Issue #95 links no frame for that state, and the dialog's current text is wrong for someone who has no seat to give up.
**Tradeoff:** The new sentence, "You’ll lose your place on the waitlist.", isn't from Figma, so it needs a copy check in review.
