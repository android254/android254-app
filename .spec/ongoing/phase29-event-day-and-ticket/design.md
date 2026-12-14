# Phase 29: Design

### The ticket lives in Events and event-day mode lives in Home
**Decision:** `TicketKey(eventId)` goes in `events-api` and its screen in `events-impl`. Event-day mode is part of `home-impl`.
**Why:** Issue #99 imagined a separate feature module that `shared` switches to. Home has since become its own feature and already reads the next meetup, RSVP and sessions, so a new module would repeat that work. Home reaches the ticket through `events-api`, which the architecture allows.
**Tradeoff:** Home grows. The event-day logic sits in its own files so it can be moved out later.

### Event-day mode is for members who are going
**Decision:** The mode needs an in-person event, a Going RSVP and `isEventDay`.
**Why:** The greeting, ticket and Wi-Fi password are for people attending. Someone who hasn't RSVP'd needs normal Home, where the RSVP action is.
**Tradeoff:** A waitlisted member sees normal Home on the day, until they get a seat.

### Event day replaces the rest of Home
**Decision:** The chapter switcher, shortcuts and trending topics are hidden in this mode.
**Why:** Figma's frames and the README list only the event-day sections.
**Tradeoff:** For one day, switching chapter and Submit a talk aren't reachable from Home.

### Tickets stay pending on the backend
**Decision:** The app is built against the contract and the fakes. A missing ticket is an ordinary state, not an error.
**Why:** Issue #98 asks for pending endpoints to be listed so the feature can ship on fakes. The server answers 404 today, which the repository already reports as `NotFound`.
**Tradeoff:** No real member has a ticket until the endpoint is served. That must happen before 23 January.

### Brightness is a composable in `core/platform`
**Decision:** `FullScreenBrightness()` raises the brightness while it's in the composition and restores it on leaving. Android sets the window's `screenBrightness`; iOS sets `UIScreen.mainScreen.brightness`.
**Why:** Figma's note promises it, and it belongs to the screen's lifetime, not to a ViewModel. On Android the window setting needs no permission and leaves the system setting alone.
**Tradeoff:** It can't be unit-tested here, because Compose UI tests don't run under this toolchain. It's checked on a phone. The iOS part is unverified, like the other iOS services.

### Copying goes through a `ClipboardService`
**Decision:** A new interface in `core/platform`, shaped like `ShareService`, returning `DomainResult<Boolean>`. The password is flagged sensitive.
**Why:** The ViewModel can then report the result, and tests can read what was copied. The flag keeps the password out of Android's clipboard preview.
**Tradeoff:** Android 13 and later show their own "copied" message as well as our toast.

### Now and next follow the clock
**Decision:** The ViewModel works out the event-day state, waits until the next change (a session's start or end, or midnight EAT) and works it out again. Breaks count as sessions here.
**Why:** Same approach as the session badge in phase 28. Someone looking at their phone wants to know that tea is next.
**Tradeoff:** With parallel sessions only the first of each is shown. "See all" covers the rest.

### Copy that differs from Figma
**Decision:** Session times keep Home's existing format ("09:15 – 09:45 AM") where Figma has no AM or PM. "Live poll open" is left out. "Your ticket isn’t ready yet", "Couldn’t load your ticket", the copy toasts and the "Today’s host" section aren't drawn in the frames we could see.
**Why:** One time format on Home, no promise of a poll that can't be opened, and states that real data can reach.
**Tradeoff:** These need the designer's eye.

### Screenshots are taken by hand
**Decision:** No Maestro flow in this phase. `tasks.md` lists the screenshots for each PR, the maintainer takes them on a real phone and shares the folder, and the main session views them against Figma.
**Why:** The maintainer asked for it.
**Tradeoff:** The new screens have no repeatable screenshot run. A flow can be added later.

### Demo mode can pretend it's the meetup
**Decision:** The launch argument `eventDay` makes demo mode bind a fixed `Clock`. Home and `FakeEventRepository` take their clock from Koin.
**Why:** The mode shows on one real date, and the issues ask for real-device screenshots. An argument gives the same screen every time, without changing the phone's date.
**Tradeoff:** The clock stands still, so the change from now to next can't be watched this way. The ViewModel tests cover it.
