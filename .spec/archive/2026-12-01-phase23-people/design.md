# Phase 23: Design

### Connect by member ID
**Decision:** `ConnectionRepository.connect(memberId): DomainResult<Connection>`, backed by a new `POST /v1/me/connections/{memberId}`. It connects at once, with no request or accept step. `connectByCode` stays for Quick connect.
**Why:** Figma has only Not connected and Connected. The contract had no way to connect from a profile or a suggestion card. (Maintainer, 2026-11-20.)
**Tradeoff:** Anyone signed in can connect to anyone without consent. If the backend wants requests later, `ConnectionState` gains a Pending case.

### Tags, not roles
**Decision:** `Member` and `MemberSummary` gain `tags: List<MemberTag>`. `MemberTag(id: TagId, label: String)` is an open set the server defines and orders, such as GDE, Mentor, Speaker, KMP specialist and Writer. The app shows tags and filters by them, and never decides what one means: no enum, and no `when` over tag IDs outside the chip list. The directory takes an optional `tag: TagId?`. The chips are Everyone (none), Mentors (`mentor`), Speakers (`speaker`) and Open to work, as a `PeopleFilter` list of tag IDs in `people-impl`. "Open to work" stays the member's `openToWork` flag.
**Why:** The maintainer (2026-11-20): these aren't roles. Each tag is earned or set in its own way. Mentor comes from accepting to mentor, Writer from contributing to the Medium publication, and users may define tags later. An enum would be reductive and would need a release for every new tag.
**Tradeoff:** The app can't style or sort particular tags. The chip list is still fixed in the app; it can come from the server later (for example `GET /v1/members/filter-tags`) with no model change. It's a new field on every member payload and table, pending on #120.

### Mentorship comes from a flag, not a tag
**Decision:** `Member` gains `acceptsMentees: Boolean`, which the member sets when they accept to mentor others. The mentorship callout and Request mentorship show only when it's true. The server derives the Mentor tag from the same setting.
**Why:** Whether to offer the button is a capability, so it shouldn't depend on finding a tag ID or a label.
**Tradeoff:** The flag and the tag can disagree if the backend doesn't derive one from the other. The contract states that it does.

### Directory and suggestions are new reads
**Decision:** `MemberRepository.observeDirectory(query, tag, openToWork): Flow<PagingData<Member>>` (`GET /v1/members/directory`) allows an empty query and is sorted by shared topics with the viewer, most first, then by `displayName`. `observeSuggestions(): Flow<List<Member>>` (`GET /v1/me/suggested-members`) returns up to 10. `searchMembers` is unchanged and still serves the panel invite sheet.
**Why:** The default view lists everyone sorted by shared topics. `searchMembers` needs a query and sorts A to Z. (Maintainer, 2026-11-20.)
**Tradeoff:** Two endpoints pending on #120.

### Shared topics are computed in the app
**Decision:** A pure `sharedTopics(member, myTopics)` gives the topics in common, in the member's order. The "<n> SHARED" overline, "<n> shared topics · A, B" and Profile's "In common" all come from it.
**Why:** The member payload already carries topics, and the viewer's topics are local. No extra field is needed.
**Tradeoff:** `Member.topics` is capped, so a member with more topics than the cap may show a lower count than the server sorts by. That's acceptable for the MVP.

### Network card with the map
**Decision:** `ConnectionRepository.observeNetwork(): Flow<DomainResult<Network>>` (`GET /v1/me/network`) returns `connectionCount`, `sharedTopicCount`, the connections as `NetworkMember(member: MemberSummary, sharedTopics: Int)` (most shared first), and `links: List<NetworkLink>` (pairs of connected members who know each other). The card shows the counts and the first 6 avatars. Show map expands a graph drawn in `feature/people`: You at the centre with up to 8 connections around, line weight by shared topics (1 to 6+), dashed lines for Know each other, and the legend.
**Why:** The maintainer wants the map now (2026-11-20), although #121 listed it as out of scope.
**Tradeoff:** It's a custom layout and a new endpoint. The map is a picture for TalkBack, with one summary description, not a node-by-node tree.

### Default view only without a search or filter
**Decision:** The network card (or the new-member note) and People you should meet show only when the query is empty and the filter is Everyone. With a query or a filter, only the Members list shows.
**Why:** The No results frame shows only the message. Suggestions don't follow the search, so mixing them in would be confusing.
**Tradeoff:** None in Figma either way. The maintainer confirms it in review.

### New member is "no connections"
**Decision:** When `connectionCount` is 0, the network card becomes the "Your network map starts here" note, and the suggestions header reads "MATCHED TO YOUR ONBOARDING TOPICS" / "Start with these people".
**Why:** That's what the New member frame shows. The connection count is the only signal the app has.
**Tradeoff:** A long-time member with no connections sees the onboarding wording.

### Profile extras: Talks, mentorship, Share
**Decision:**
- **Talks:** `MemberRepository.observeTalks(id): Flow<List<MemberTalk>>` (`GET /v1/members/{id}/talks`) lists the member's accepted talks. A talk is Upcoming before `startsAt` and Past after. Rows don't navigate until Session detail exists, so they leave out the chevron Figma shows.
- **Mentorship:** the callout shows only when the member's `acceptsMentees` is true (see Mentorship comes from a flag). Request mentorship calls `requestMentorship(id)` (`POST /v1/members/{id}/mentorship-requests`). `Conflict` means it was already requested.
- **Share:** shares "<name> on Android254: <PROFILE_BASE_URL>/<id>" through a new `core/platform` share service.
**Why:** The maintainer wants all three in this phase (2026-11-20). Mentorship is otherwise post-MVP (#143).
**Tradeoff:** Three more pending endpoints. The public profile page doesn't exist yet, so Share sends a link that won't open until it does.

### Profile beside the list from 600dp
**Decision:** `MemberProfileKey(memberId)` is a `DetailPaneKey`, as `JobDetailKey` is. From 600dp it opens in Community's detail pane, and the open member's row is highlighted. The empty pane says "Pick a member". Below 600dp it opens as a single pane with Back.
**Why:** The Community container is already list-detail, and Jobs works this way. (Maintainer, 2026-11-20; it pulls People's part of M2 #147 forward.)
**Tradeoff:** None beyond Jobs'.

### Quick connect button hidden
**Decision:** The scan button next to the search field isn't shown in this phase.
**Why:** Quick connect is the next phase (#123), and the button would lead nowhere.
**Tradeoff:** The search field fills the width until then.

### Copy with no frame
**Decision:** These are the implementer's wording, listed in Deviations for the maintainer to confirm:
- Offline: "You're offline" / "Reconnect to see the latest members."
- Guest: "Sign in to see the network" / "Members, connections and suggestions show once you're signed in."
- Filter-only No results: "No members match this filter" / "Switch to Everyone to see all members."
- Toasts: "Sign in to connect", "Couldn't connect. Try again.", "Couldn't remove the connection. Try again.", "Mentorship requested", "You've already asked <first name>", "Couldn't send the request. Try again."
**Why:** The Figma frames don't cover these states, and the definition of done needs Offline.
**Tradeoff:** The copy may change after review.
