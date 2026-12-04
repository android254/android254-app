# Phase 26: Specification

## Requirements

### R1. The Events tab opens on the next event
- Under the Upcoming filter, once the window's events arrive, the selected date is:
  - today, when today (EAT) has an event that ends at or after now;
  - otherwise the window's earliest later date with such an event;
  - otherwise today, which shows the empty-day message.
- The pick happens once. After the user selects a date or moves the calendar (Previous, Next, SelectDate), no later window emission changes the selected date.
- A home chapter change picks again. Switching the filter doesn't move the date. With the Past filter at open, the date stays today.
- **Check:** `EventsViewModelTest` (fakes from `core/testing`, assert emitted state):
  - With an event today, it stays on today.
  - With none today and one on a later date, it moves to that date.
  - With none upcoming, it stays on today.
  - After `SelectDate(d)` and a later window emission, the date is still `d`.
  - A home chapter change picks again.

### R2. The day heading says how soon the day is
- The overline above the day's list reads `<lead-up> · <count>`, where lead-up is worked out from the selected date and today in EAT:
  - "TODAY" for today;
  - "TOMORROW" for one day ahead;
  - "IN N DAYS" for 2 to 7 days ahead;
  - "NEXT UP" for more than 7 days ahead, when it is the first date after today with an event matching the filter.
- Any other date (past, or more than 7 days ahead but not the next) shows only the count. An empty day keeps "NO EVENTS".
- The count reads "1 EVENT" or "N EVENTS".
- **Check:** unit tests for the label function: today, tomorrow, 3 days, 7 days, 8 days when next, 8 days when not next, a past date, and a count of 1. Previews: Event today, Lead-up tomorrow, In 3 days and Next up, each matching its Figma frame (`2396:16427`, `2400:16198`, `2400:16462`, the list in `2400:17394`).

### R3. Today's first event gets the featured card
- When the selected date is today and the filter is Upcoming, the first event in the day's list shows as `EventCardFeatured`:
  - **Overline:** "MEETUP · 9:30 AM – 1:30 PM EAT", or "WORKSHOP · …" when the event has a Workshop session.
  - **Title** and **venue line:** "iHub Nairobi, Senteu Plaza · Doors 9:15 AM", or "Online".
  - **RSVP badge:** "You're RSVP'd" when the viewer is going.
  - **Attendees:** up to three attendee avatars with "+N going".
  - **Sessions:** "N SESSIONS".
  - **Action:** "Show my ticket" when going to an in-person event, otherwise "View event & sessions". The action and the card both open that event's detail.
- The rest of the day's events stay compact cards. Other dates are unchanged.
- **Check:** `EventsViewModelTest` or a state test: today with two events gives a featured item for the earlier one, with the expected overline, venue line and action label. A tomorrow selection gives no featured item. Previews: Event today (light, dark, 200% font, 412 wide via the screen preview annotation).

## Non-Functional Requirements

- **NF1. No backend, contract or repository change:** `git diff --stat fix/events-calendar -- backend docs/api core/domain core/data` prints nothing.
- **NF2. Accessibility:** the featured card keeps `EventCardFeatured`'s TalkBack reading (one node for the details, the button separate), and the overline wraps at 200% font.
