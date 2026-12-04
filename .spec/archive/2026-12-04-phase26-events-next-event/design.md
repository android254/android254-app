# Phase 26: Design

### Open on the next event, picked from the cached window
**Decision:** Under the Upcoming filter, the tab first selects today if today has an event that hasn't ended. Otherwise it selects the window's earliest later date with one (the existing `nextEventDate`), and with none it stays on today. The pick is made once the window's events arrive. It isn't made again after the user selects or moves a date, and it is made again when the home chapter changes (maintainer, 2026-12-02: "the default is upcoming, today is special").
**Why:** Meetups are monthly, and the window (from the month before to the month after) almost always holds the next one. Reusing `nextEventDate` adds no repository call. `observeNextEvent` would start another full `refresh(chapterId)`.
**Tradeoff:** When the next event is past the end of next month, the tab opens on today's empty day. Its "Go to <day>" button doesn't appear either, because that also uses the window.

### Lead-up labels use a one-week horizon
**Decision:** The selected date's overline is "TODAY", "TOMORROW", "IN N DAYS" (2 to 7 days), or "NEXT UP" (more than 7 days away, when it is the first later date with an upcoming event), followed by " · " and the event count. Any other date shows only the count. Dates are EAT (maintainer, 2026-12-02: "use a week for the label rules").
**Why:** Matches the Lead-up frames, and "In 23 days" says less than "Next up".
**Tradeoff:** A tapped date eight or more days out that isn't the next event gets no lead-up label.

### Today's first event is featured
**Decision:** When the selected date is today and the filter is Upcoming, the first event in the day's list (earliest start) shows as `EventCardFeatured`. The rest of the day stays `EventCardCompact`.
- **Overline:** "MEETUP" or "WORKSHOP" (workshop when it has a Workshop session, the same test as the calendar's square mark), then " · " and the EAT time range.
- **Venue line:** "<venue> · Doors <time>", or "Online" for an online event.
- **Action:** "Show my ticket" when the viewer is going to an in-person event, otherwise "View event & sessions". The action and the card both open `EventDetailKey`.
**Why:** Matches "Events / Event today", and reuses Home's featured card. There's no ticket screen, and event detail already shows the ticket (maintainer, 2026-12-02: leave out "Get notified"; the "Show my ticket" target is proposed here).
**Tradeoff:** The event's kind is inferred from its sessions, because `Event` has no kind field.
