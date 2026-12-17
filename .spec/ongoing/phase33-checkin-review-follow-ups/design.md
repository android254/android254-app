# Phase 33: Design

### Organisers are profile-wide
**Decision:** A member is an organiser everywhere or nowhere. An organiser from another chapter who opens our meetup can check people in.
**Why:** It's what `Member.isOrganiser` and phase 30's gating already assume, and the January meetup has one organising team.
**Tradeoff:** No per-chapter or per-event limits. Adding them later means a per-event flag the app reads instead of `/me`'s boolean.

### The organiser flag lives outside the member profile
**Decision:** The backend keeps organisers in their own team-managed record (not a column on `members`), and `GET /v1/me` reads `isOrganiser` from it. The backend developer builds it, along with `FORBIDDEN` on the check-in endpoints. This phase documents it and writes the handover.
**Why:** Members update their own `members` row through `PUT /v1/me`. Keeping the flag elsewhere means no grant or function change can ever let a member make themselves an organiser.
**Tradeoff:** One more join on `/me`. Until the backend ships it, a real account always reads `false`, and only demo mode shows the scanner entry point.

### TicketCard takes one detail line
**Decision:** `TicketCard`'s `eventLine` and `dateLine` become a single `detail`, the name `TicketCardCompact` already uses. The caller joins event and date with " · ".
**Why:** Figma `199:21901` shows one line. One `Text` wraps naturally when a long event name doesn't fit. This reverses phase 29's "leave the ticket card's split lines".
**Tradeoff:** Callers build the joined string. The Ticket screen does it in `ticketDetailLine`, beside `ticketDateLine`, which already builds the date without a string resource.

### Event-day section gap
**Decision:** Pending: decided in task 4 from device screenshots set beside Figma `199:6970` and `199:21854`.
**Why:** The maintainer asked to compare screenshots before choosing between Figma's 16dp and the app's `sectionGap` (32dp).
**Tradeoff:** Task 5 waits on the decision.
