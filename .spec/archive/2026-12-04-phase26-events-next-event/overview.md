# Phase 26: Events next event

## Goal

Make the Events tab open on the next event instead of an empty today. A label above the day's list says how soon it is, and when there's an event today it gets a featured card. This follows the new Figma frames "Events / Event today" (`2396:16427`) and "Lead-up" (`2400:16198`, `2400:16462`, and the "Next up" list in `2400:17394`).

## What This Phase Delivers

- With the Upcoming filter, the tab opens on today when today has an upcoming event, and otherwise on the next date with one. With none in the cached window, it opens on today and shows the empty-day message, as now.
- The day heading's overline says how soon the selected day is: "TODAY · 2 EVENTS", "TOMORROW · 2 EVENTS", "IN 3 DAYS · 2 EVENTS" (up to a week), or "NEXT UP · 1 EVENT" for the next event's date beyond a week. It also says "1 event" in the singular.
- On today, the first event shows as an `EventCardFeatured`. It has the kind and time, the venue with the doors-open time, the RSVP badge, attendee avatars with "+N going", the session count, and "Show my ticket" (or "View event & sessions"). Both the button and the card open event detail.

## Out of Scope

- The "Next meetup · Date TBC" card and "Get notified" (frame `2402:23554`). They need a TBC event the backend doesn't have.
- The "How was the January meetup?" rating banner (frames `2400:16592`, `2400:17394`). It belongs to the post-event rating work.
- A ticket screen. "Show my ticket" opens event detail, which already shows the ticket.
- Medium and expanded Events layouts. They wait for new wide designs.
- Picking the open date when the next event is past the end of next month. That needs a read beyond the cached window (see design).
- The other audit items listed in phase 25's Out of Scope.

## Success Criteria

- `EventsViewModelTest` covers each case:
  - Opening on a day with an event stays on today.
  - Opening on a day without one moves to the next event's date.
  - With nothing upcoming, it stays on today.
  - A date the user picked isn't overridden.
  - A home chapter change picks again.
- Unit tests cover the overline labels for today, tomorrow, 2–7 days, "next up" beyond a week, a non-next date beyond a week, a past date and the singular count.
- The previews show the Event today, Lead-up tomorrow, In 3 days and Next up states, in light and dark and at 200% font.
- `./kotlin build -p android`, `./kotlin test -p android --include-module=events-impl --include-module=ui` and `scripts/lint.sh` pass.

## Related Docs

- `docs/requirements.md` → Events (`feature/events`), Home (the featured meetup card it matches).
- `docs/architecture.md` Decisions → the Events calendar date window (2026-12-01).
- `core/ui/README.md` → EventCard (`EventCardFeatured`, `EventCardCompact`).
- Rules: `.claude/rules/code-structure.md`, `.claude/rules/android-ui.md`; `docs/preferences.md`.
- Phase 25 walkthrough (`.spec/archive/2026-12-02-phase25-events-fixes/walkthrough.md`): the "Go to <day>" empty-day action stays.
