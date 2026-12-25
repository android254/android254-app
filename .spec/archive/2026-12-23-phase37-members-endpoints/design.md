# Phase 37: Design

### Three stacked phases for the rest of Track 3
**Decision:** Phase 37 builds the member endpoints, phase 38 connection requests (with Report and Block), phase 39
Quick connect. Each phase is one PR, stacked on the one before.
**Why:** Connection requests arrived in Figma on 2026-12-23. With them, the remaining work is too big for one phase,
and People has to work on the real API before requests or Quick connect can be checked on a device.
**Tradeoff:** Stacked PRs must merge in order, and a change to an early one means rebasing the later ones.

### A profile Connect sends a request; a scan connects instantly
**Decision:** From phase 38, Connect on a member's profile sends a request that the other member accepts or ignores.
A Quick connect scan (phase 39) still connects at once. In this phase, Connect stays instant.
**Why:** It's what the Figma frames show. A scan happens in person with both people present; a profile tap doesn't.
**Tradeoff:** Two ways to connect with different rules, which the contract has to spell out.

### Sample members in the seed
**Decision:** `seed.sql` adds about 6 sample members with auth users and topics: one linked to a seeded speaker, one
who accepts mentees, one who has `showInNetwork` off. `people_test` and `profile_test` count only their own rows.
**Why:** Without them, staging's People tab is empty apart from real sign-ups, and the connect check has nobody to
connect to.
**Tradeoff:** Sample members can't sign in, so they can't accept anything. The seed never runs on production.

### Speaker tag
**Decision:** A member whose `speakers` row (`speakers.member_id`) is on at least one session gets the tag
`{ "id": "speaker", "label": "Speaker" }`. Tags come in the order Speaker, Mentor, Open to collaborate.
**Why:** People's Speakers chip filters by `speaker`, and the backend sent only `mentor` and `collaborate`. Speaking at
a meetup is what makes someone a speaker, and it follows from accepted talks once organisers add them to a session.
**Tradeoff:** A member with an accepted talk that has no slot yet isn't tagged until the session exists.

### The directory and suggestions respect showInNetwork
**Decision:** The directory and suggestions leave out the viewer and any member with `showInNetwork` off. Opening such
a member by ID still works.
**Why:** The contract says `showInNetwork` decides whether others can find a member, and `search_members` already
works this way.
**Tradeoff:** None beyond the existing search rule.
