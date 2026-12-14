# Phase 28: Design

### Missing session data is added end to end
**Decision:** Sessions gain topics, takeaways and resources, and speakers gain a nullable tag ("Google Developer Expert"), in the contract, Supabase, network, local, data and domain layers.
**Why:** Figma's Live frame shows them, and the user chose real data over hiding the sections or keeping them on fakes.
**Tradeoff:** The migration and functions need the team's OK before production. Until then every new field reads as empty or null, and the screen hides those sections.

### The MVP docs decide the interactive parts
**Decision:** The bookmark and Share are built now. The live poll, the checked-in note and recording notifications are left out.
**Why:** The user asked for these to follow the documented MVP scope. The bookmark needs no backend, the roadmap already expects local session bookmarks, and `ShareService` exists. The poll is a Planned area with no payload, check-in is a later Track 2 feature, and push arrives with Notifications.
**Tradeoff:** The Live screen has fewer parts than Figma's full-scroll frame. Each gap is listed in the overview.

### Session topics, takeaways and resources are embedded and stored as JSON columns
**Decision:** The contract embeds them in `Session`, as it already embeds speakers and the poll. `core/local` stores each list as a JSON text column on `sessions`, like `MemberSummaryTagsConverter`.
**Why:** They are small, ordered, read only with their session and never queried. Embedding topics means the chips don't depend on the topic list being cached.
**Tradeoff:** A renamed topic shows its old name on a session until the session refreshes.

### Saved sessions live in DataStore, not Room
**Decision:** `SavedSessionRepository` keeps a set of session IDs in `AppPreferences`. Signing out clears it. Guests can save too.
**Why:** Room uses destructive migrations because it is a cache, so the next schema change would erase bookmarks. There is no endpoint for them.
**Tradeoff:** Saves stay on one device, and nothing lists them yet.

### The badge follows the clock while the screen is open
**Decision:** The ViewModel works out the phase with `sessionPhase`, then waits until the next boundary (start or end) and works it out again.
**Why:** Someone opening a session just before it starts should see it go live without reopening the screen.
**Tradeoff:** None worth noting; the wait is one suspended delay.

### States Figma doesn't show
**Decision:** An ended session shows a neutral "Ended · Hall A" badge. A session of a cancelled event shows the Error badge "Event cancelled". A resource that isn't ready has no chevron and can't be tapped: a recording says "Ready about 48 hours after the meetup", anything else says "Not ready yet".
**Why:** All of these can happen with real data, and "Live now" on a cancelled meetup would be wrong.
**Tradeoff:** The wording "Ended" and "Not ready yet" needs the designer's eye.

### Share sends text without a link
**Decision:** Share sends the title, date, time and room as plain text.
**Why:** There is no public web page for a session, and an `android254://` link does nothing for someone without the app.
**Tradeoff:** The person receiving it can't tap through. A link can be added when the web companion has session pages.

### Breaks don't open
**Decision:** Agenda cards for a Break aren't tappable and lose their "Talk details" row. Breaks don't count in "SESSION 1".
**Why:** A tea break has no speaker, takeaways or resources.
**Tradeoff:** The session number can differ from the card's position in the agenda.
