# Phase 32: Specification

### R1: Profile screen
- Follows Figma `128:7783`: avatar (initials without one), name, "role, location", a status badge (organiser or new member), link chips and "Edit profile".
- "Your community journey" shows the season, meetups attended, sessions attended and topics explored.
- "Top topics" shows the member's topics, highest count first. A topic with no count shows no number. With none, "Pick your topics" opens the sheet.
- "Your talks" lists the member's submissions with their status, or the "No talks yet" note. "Submit a talk" opens the form.
- Rows: Your mentorships and Settings. Both open a "coming soon" screen until they are built.
- Sign out returns to the welcome screen. "Signed in as" shows the account's email, or the GitHub handle when there is none.
- States: default, new member, loading, error with retry, offline from cache, dark and 200% font.
- A guest sees a prompt to sign in with GitHub instead of a profile.
- When the journey can't load and nothing is cached, its sections say so and offer a retry. The app never shows a made-up zero or another person's data.
- Debug builds keep the debug menu and panel invite entries.

### R2: Choosing topics
- "Edit topics" opens the "Update your topics" sheet: search, number selected, Reset, topics grouped by category, and "Save topics".
- Nothing is saved until "Save topics". A failed save keeps the sheet open with the selection and says what to do.
- The limit stays at 50 topics per member.

### R3: Creating a topic
- When a search has no exact match, the sheet offers "Add “<text>”". Adding selects it under a "Your topics" group.
- A name is 2 to 30 characters after trimming, contains a letter or digit, and stays on one line. Links are rejected.
- Names match without regard to case or repeated spaces. Typing a name that already exists picks that topic, so two members who type "Ktor plugins" share one topic.
- A member can have up to 10 topics that aren't in our list.
- Guests can't create topics.

### R4: Where a member's own topics appear
- On that member's profile, for signed-in members, and in shared-topic matching.
- Not in onboarding, the public topic list, job or talk filters, or trending topics.
- A created topic that no member has any more is deleted.

### R5: Badges
- The backend decides which badges exist, their text, and whether the member has earned each, with the date.
- Once earned, a badge is never taken away.
- Profile shows "<n> of <total> unlocked" and a grid of three per row, two at large font sizes.
- A locked badge reads as locked to TalkBack, not only by colour or icon.
- A newly earned badge plays Figma's unlock motion once per member on a device. Badges already earned the first time a device loads them don't. With reduce motion on, nothing moves.

### R6: Edit profile
- Edits name (required), role, location, LinkedIn, X and the three Visibility choices. GitHub and the photo are read-only.
- Links are checked on save and again by the backend. An invalid one shows its error under the field, and nothing is sent.
- Leaving with unsaved changes asks first. Saving returns to Profile with "Profile updated".
- Saving keeps the fields this screen doesn't show (`bio`, `openToWork`, other links), because `PUT /v1/me` replaces the whole profile.
- A member who turns off "Show me in the developer network" doesn't appear in member search.
- "Open to collaborate" and "Mentor first-time speakers" add a tag to the member's profile and search results.

### NF1: Security
- Every new table has row-level security and explicit grants. Members can't insert into `topics` or the badge tables directly; only the database functions do.
- The limits in R3 are enforced by the database function, not only by the app.
- Created topic names are shown as plain text and never as links.

### NF2: Old app versions
- New response fields are additive. `PUT /v1/me/topics` with only `topicIds` behaves as it does today.
- `PUT /v1/me` leaves location and the Visibility choices unchanged when they are absent.
