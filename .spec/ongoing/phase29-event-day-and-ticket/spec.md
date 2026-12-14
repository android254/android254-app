# Phase 29: Specification

## Requirements

### R1. Ticket screen
- The top bar reads "Your ticket", with Back.
- The card shows "YOUR TICKET · TODAY" on the event day and "YOUR TICKET · SAT 23 JAN" on any other day, the QR code of the ticket's payload, the attendee's name, the event title, "Sat 23 Jan, 9:00 AM" and "FREE ENTRY · GENERAL ADMISSION · #M4XK7Q". The last part is the ticket's short code.
- The entry type reads General admission, Speaker, Organiser, Sponsor or Volunteer.
- Under the card, a note reads "Screen brightness is turned up while this is open. Works offline."
- **Check:** unit tests for the labels; ViewModel tests; previews of the screen in light, dark and 200% font.

### R2. Ticket screen without a ticket
- Loading shows a skeleton until both the ticket and its event are read.
- When the member has no ticket yet, the screen shows "Your ticket isn’t ready yet", "We’ll show it here once it’s issued." and Try again.
- When the ticket or its event can't be read and nothing is cached, it shows "Couldn’t load your ticket", "Check your connection and try again." and Try again.
- A ticket already on screen stays there when a refresh fails. It goes away only when the server says there is no ticket.
- **Check:** ViewModel tests for no ticket, failure, retry and a kept ticket; previews of the three states.

### R3. Screen brightness
- While a ticket is on screen, the display is at full brightness. Leaving the screen restores the previous setting.
- Loading, no-ticket and error states don't change the brightness.
- **Check:** on a real phone with brightness low, open and leave the ticket.

### R4. Opening the ticket
- "Show my ticket" on event detail, "View ticket" on the waitlist toast, and "Show my ticket" on the Events tab's featured card open the ticket. Back returns to where the member was.
- Tapping the featured card itself still opens event detail.
- The screen is reported to analytics as `Ticket` and survives process death.
- **Check:** `AppKeysTest` for the name and saved state; an `EventsViewModel` test; opening and leaving the ticket on a real phone.

### R5. When Home is in event-day mode
- Home is in event-day mode when its next meetup is in person, the member's RSVP is Going, and `isEventDay(event, now)` is true.
- It changes by itself when the day starts or ends while Home is open.
- In this mode Home shows only the event-day sections. The chapter switcher, shortcuts and trending topics are hidden.
- In any other case Home is unchanged.
- **Check:** ViewModel tests for going, waitlisted, not going, online, the day before, and the change at midnight EAT.

### R6. Event-day sections
- **Header:** "TODAY · DOORS OPEN 8:30 AM", then "It’s meetup day, Njeri" ("It’s meetup day" without a name).
- **Ticket card:** "YOUR TICKET · TODAY", the attendee's name, "Free entry · Show at the door" and the QR code. Tapping it opens the ticket. It's hidden when there is no ticket.
- **Now and next:** the overline is the ticket's hall and floor ("MAIN HALL · GROUND FLOOR"), left out when both are null. "See all" opens event detail. One row is the session on now ("NOW · 09:15 – 09:45 AM") and one is the next to start ("NEXT · 09:45 AM"), each with its title. Under the title are the speakers, and the next row adds the length ("Amina Yusuf · 30 min").
- Tapping a session opens it. Breaks can't be tapped. A row with no session is left out, and the section goes when both are.
- The rows change by themselves as sessions start and end.
- **At the venue:** the overline is the venue's name. The Wi-Fi row reads "Wi-Fi: Hub-Guest" and "Password welcome-254" with a Copy button, and is hidden without Wi-Fi details. The directions row shows the address and directions, and opens the map when there is one.
- **Today’s host:** a `SponsorRow` labelled "Hosted by" for the event's Host sponsor. Tapping it opens the sponsor's website, or event detail when it has none. The section is hidden without a host.
- **Check:** unit tests for now, next and the change times; ViewModel tests for each tap; previews in light, dark, 200% font and the wide layout.

### R7. Copying the Wi-Fi password
- Copy puts the password on the clipboard, marked as sensitive, and shows "Wi-Fi password copied".
- If copying fails, it shows "Couldn’t copy the Wi-Fi password."
- **Check:** ViewModel tests with `FakeClipboardService`; an Android test that the clip holds the text and the sensitive flag.

### R8. Offline
- Offline, event-day Home starts with the note "You’re offline. Your ticket and venue details still work. Times may be out of date."
- Offline, the ticket's note becomes "You’re offline, and that’s fine" with "This ticket was saved when you RSVP’d. The door scanner checks it without your phone needing a connection."
- The notes come and go with the connection. The ticket, sessions and venue stay on screen.
- Home outside event-day mode shows no note.
- **Check:** ViewModel tests with `FakeConnectivityMonitor`; previews of both states; airplane mode on a real phone.

### R9. Ticket contract
- The contract's Attendance section marks each endpoint Live or Pending, and the Home section lists what event-day mode reads.
- **Check:** read the two tables against the functions in `backend/supabase/functions/`.

### R10. Event day in demo mode
- A debug build launched with `demo: true` and `eventDay: true` runs its clock at 23 January 2027, 9:20 AM EAT, so Home opens in event-day mode with the opening talk on now.
- Without `eventDay`, or in a release build, the clock is the system clock.
- **Check:** `DemoModeTest`; launching with both arguments on a real phone.

## Non-Functional Requirements

- **NF1. Accessibility:** every tappable row and button is at least 48dp, section titles are headings, the QR code has the description "Your ticket’s QR code", and nothing is cut off at 200% font. Checked in previews and with TalkBack on a phone.
- **NF2. Theme:** only theme roles and spacing tokens, no raw hex and no ad-hoc dp. Checked in review.
