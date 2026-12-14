# Phase 28: Specification

## Requirements

### R1. Session header
- The top bar reads "Session", with Back, Share and the bookmark.
- The badge shows the state: "Starts 9:45 AM · Hall A" (Neutral) before the start, "Live now · Hall A" (Success) from start until end, "Ended · Hall A" (Neutral) after it. Without a room, the " · Hall A" part is dropped.
- When the event is cancelled, the badge is "Event cancelled" (Error) at any time.
- The badge changes by itself when the session starts or ends while the screen is open.
- The meta line reads "SESSION 1 · 9:45 – 10:30 AM EAT · 45 MIN". The first time drops AM or PM when both times share it. The number is the session's place among the event's sessions that aren't breaks, and is left out while unknown.
- Below it are the title and the session's topics as chips, in server order. Chips aren't tappable.
- **Check:** unit tests for the badge, time range and number; ViewModel tests with a test clock; previews for Upcoming, Live, Ended and cancelled.

### R2. Session content
- **Speaker** ("Speakers" when there are several): photo, tag overline when set, name, headline and company, then the bio. A speaker who is a member has a chevron, and tapping them opens their member profile. Others aren't tappable.
- **About this session:** the description.
- **You'll learn:** the overline "3 TAKEAWAYS" ("1 TAKEAWAY"), then a row per takeaway with a check icon, title and optional description.
- **Resources:** the overline "2 OF 3 READY", then a row each for Slides, Demo repo and Recording in server order. A ready resource shows its detail ("PDF · 14 MB") and a chevron, and opens in the browser. One that isn't ready can't be tapped, and reads "Ready about 48 hours after the meetup" for a recording and "Not ready yet" for anything else.
- A section with nothing to show is hidden.
- **Check:** previews of the full Live screen and of a session with only a title and description; ViewModel tests for opening a speaker and a resource.

### R3. Loading and Error
- Loading shows Figma's skeleton: one card, then three rows. The top bar has only Back.
- When the session can't be read and nothing is cached, or it doesn't exist, the screen shows "Couldn’t load this session", "Check your connection and try again." and Try again. The top bar has only Back.
- Try again reads the session again. Cached content stays on screen when a refresh fails.
- **Check:** ViewModel tests for load failure, unknown session, retry and cached content; previews of both states.

### R4. Saving a session
- The bookmark saves or removes the session. It is filled and announced as selected when saved.
- Saves survive an app restart, work for guests and offline, and are cleared on sign-out.
- A failed save shows "Couldn’t save this session. Try again." and keeps the old state.
- **Check:** repository and preferences tests (save, remove, sign-out clears); ViewModel tests for the saved state and the failure.

### R5. Sharing a session
- Share opens the system share sheet with the title, date, start time and room, for example "Compose previews that earn their place · Sat, 23 Jan 2027, 9:15 AM EAT · Hall A · Android254".
- **Check:** a ViewModel test on the text recorded by `FakeShareService`.

### R6. Opening a session
- On event detail, tapping an agenda card opens its session, and Back returns to the event. Break cards aren't tappable and have no "Talk details" row.
- On a member's profile, tapping a talk opens its session, and those rows have a chevron.
- The screen is reported to analytics as `SessionDetail` and survives process death.
- **Check:** `AppKeysTest` for the name and saved state; ViewModel test for the profile row; the Maestro flow.

### R7. Session data from the backend
- `GET /v1/sessions/{id}` and `GET /v1/events/{eventId}/sessions` return `topics`, `takeaways` and `resources` (each possibly empty, in a fixed order) and each speaker's nullable `tag`.
- The new data is publicly readable and can't be written by `anon` or `authenticated`.
- The app reads these fields offline once cached, and treats a missing field as empty or null.
- **Check:** `supabase test db`, `scripts/smoke.sh`, the contract tests in `core/network`, and round-trip tests in `core/local` and `core/data`.

## Non-Functional Requirements

- **NF1. Accessibility:** every action has at least a 48dp target and a label, section titles are headings, and nothing is clipped at 200% font on a 360dp screen. Checked in previews and on the device screenshots.
- **NF2. Design tokens:** no raw hex or ad-hoc dp, and all strings come from `Android254Strings` with the typographic apostrophe. Checked in review.
- **NF3. Real device:** the PR has light and dark screenshots from a real phone for Upcoming and Live.
