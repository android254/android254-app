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
**Decision:** Match Figma: 16dp between event-day Home sections (maintainer, 2026-12-17). Normal Home keeps `sectionGap` (32dp).
**Why:** Figma's layout data puts 16dp between the event-day sections, online and offline. On the Pixel Fold's outer screen at font 1.0, the app's visible gaps are about twice Figma's: greeting to ticket 34dp vs 19dp, ticket to "Now and next" 35dp vs 19dp, last session to "At the venue" 58dp vs 37dp, offline note to greeting 49dp vs 19dp. Overlines and titles already separate the sections, and at 200% font the extra space pushes the second session under the tab bar.
**Tradeoff:** Event-day Home and normal Home space their sections differently.

### The offline note must not open out of sight
**Decision:** Fix it in this phase (maintainer, 2026-12-17).
**Why:** In one of four offline launches of demo event-day Home (light, font 1.0), the note had scrolled up under the top bar, and only "…of date." showed. The other three showed it normally, so it depends on timing. The note is how a member learns that times may be out of date, so a hidden note defeats #218.
**Tradeoff:** The cause isn't known yet. Task 6 starts by finding it.
