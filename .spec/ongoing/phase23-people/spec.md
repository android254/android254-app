# Phase 23: Specification

Design source: `~/Desktop/Figma exports/People/Community · People tab (Developer network).png` (all Developer network frames and the 840 list-detail frame) and `~/Desktop/Figma exports/People/Member profile/Member profile.png` (every Member profile frame).

## Requirements

### R1. Member tags and accepting mentees
- `MemberTag(id: TagId, label: String)`, with `TagId` a typed ID. `Member` and `MemberSummary` have `tags: List<MemberTag>`, in server order. Tags are an open set: the app has no enum of them and attaches no behaviour to any tag except as a filter value. `Member` has `acceptsMentees: Boolean`.
- `docs/api/contract.md` documents `tags` (`[{ "id": "mentor", "label": "Mentor" }]`) on the member payloads and `acceptsMentees` on `Member`, says tags are server-defined (earned, such as Mentor from accepting mentees or Writer from the Medium publication, or user-defined later), and that the Mentor tag follows `acceptsMentees`. There's a changelog entry. The network DTOs, Room entity, mappers and `Fixtures` all carry both.
- **Check:** `core/domain`, `core/network`, `core/local`, `core/data` and `core/testing` tests pass, including mapping tests for `tags` and `acceptsMentees`.

### R2. Directory and suggestions
- `MemberRepository.observeDirectory(query: String, tag: TagId?, openToWork: Boolean): Flow<PagingData<Member>>` lists members (not the viewer), sorted by shared topics with the viewer (most first), then by `displayName`. An empty query is allowed. `tag` keeps only members with that tag, and `openToWork = true` keeps only members open to work. A guest fails with `Unauthorized`.
- `observeSuggestions(): Flow<List<Member>>` emits up to 10 suggested members who aren't connected, or an empty list for a guest.
- Contract: `GET /v1/members/directory?q=&tag=&openToWork=&cursor=&limit=` and `GET /v1/me/suggested-members`, marked **Pending**.
- `sharedTopics(member: Member, myTopics: List<Topic>): List<Topic>` returns the topics in common, in the member's order.
- **Check:** `FakeMemberRepository` tests for the ordering, the tag and open-to-work filters, the query, and a guest; unit tests for `sharedTopics`.

### R3. Network
- `ConnectionRepository.observeNetwork(): Flow<DomainResult<Network>>`. `Network` has `connectionCount`, `sharedTopicCount`, `members: List<NetworkMember>` (`member: MemberSummary`, `sharedTopics: Int`), most shared first, and `links: List<NetworkLink>` (`a: MemberId`, `b: MemberId`) between connections who know each other. A guest gets `Failure(Unauthorized)`.
- Contract: `GET /v1/me/network`, marked **Pending**.
- **Check:** `FakeConnectionRepository` tests: the counts follow connect and remove, and links only join current connections.

### R4. Connect by member
- `ConnectionRepository.connect(memberId): DomainResult<Connection>`. It returns `Conflict` when already connected, `Validation` for the viewer's own ID, `NotFound` for an unknown member, and `Unauthorized` for a guest. After it succeeds, `observeConnectionState(memberId)` emits `Connected`.
- Contract: `POST /v1/me/connections/{memberId}` → `201 Connection`, marked **Pending**.
- **Check:** fake tests for each result; `OfflineFirstConnectionRepository` test for a success and a conflict.

### R5. Member talks
- `MemberTalk` has `sessionId`, `eventId`, `title`, `eventTitle`, `startsAt` and `minutes`. `MemberRepository.observeTalks(id): Flow<List<MemberTalk>>` emits the member's accepted talks, newest `startsAt` first, or an empty list.
- Contract: `GET /v1/members/{id}/talks`, marked **Pending**.
- **Check:** fake and data tests.

### R6. Mentorship request
- `MemberRepository.requestMentorship(id): DomainResult<Unit>`. It returns `Conflict` when already requested, `Validation` when the member doesn't accept mentees, and `Unauthorized` for a guest.
- Contract: `POST /v1/members/{id}/mentorship-requests` → `201`, marked **Pending**.
- **Check:** fake tests for each result.

### R7. Share service
- `core/platform` exposes a share service that opens the system share sheet with plain text (Android `ACTION_SEND` chooser, iOS `UIActivityViewController`). Koin provides it, and a fake records what was shared.
- `core/platform/README.md` documents it.
- **Check:** the README entry; a feature ViewModel test asserts the fake's shared text.

### R8. MemberCard component
- `core/ui` has `MemberCard` for the People you should meet row: avatar (photo or initials), a tag overline, the name (wraps to two lines), "<n> shared topics · A, B", and a Tonal Connect button. When connected, the button reads "Connected", has a check and is disabled. Fixed width, as in Figma.
- `core/ui/README.md` documents it.
- **Check:** `MemberCard` previews (component annotation) for with photo, initials, connected and a long name.

### R9. People tab
- `feature/people` has `people-api` (`MemberProfileKey(memberId)`, a `DetailPaneKey`) and `people-impl` (screens, ViewModels, `PeopleCommunityTab` at order 20, `peopleModule`). `feature/community` no longer has `PeoplePlaceholderTab` or its strings.
- The detail placeholder reads "Pick a member", with a body in the Jobs placeholder's style.
- **Check:** Community shows Jobs · People with the Developer network; the community tab-order test still passes.

### R10. Search and filter chips
- `SearchField` "Search by skill or name" with a 300ms debounce and a clear button, then single-select Filter chips: Everyone (default), Mentors (tag `mentor`), Speakers (tag `speaker`) and Open to work (`openToWork`). The chip list is one `PeopleFilter` list in `people-impl`, so adding a chip for another tag is one entry.
- **Check:** ViewModel tests assert the directory query, tag and open-to-work flag per input.

### R11. Your network card and map
- With an empty query, Everyone selected and at least one connection: a card titled "Your network" with "<n> connections · <m> shared topics", the first 6 avatars, and Show map ⌄ / Hide map ⌃.
- The map shows You (the viewer's avatar with the brand ring) at the centre and up to 8 connections around it, each with their first name. Each line's weight scales with shared topics, from 1 to 6 or more. Dashed lines join connections who know each other. A legend reads "1 shared topic", "6 shared topics" and "Know each other". Expanding and collapsing animates and snaps under reduce motion. TalkBack reads one summary: "Network map: <n> connections".
- With no connections, an `InlineNote` takes the card's place: "Your network map starts here" / "Connect with someone above or scan a member's code at the next meetup. Your map appears after your first connection."
- **Check:** a unit test of the pure map layout (node positions and line weights); previews collapsed, expanded and new member.

### R12. People you should meet
- An overline "BASED ON YOUR TOPICS", the header "People you should meet" (or "MATCHED TO YOUR ONBOARDING TOPICS" / "Start with these people" for a new member), then a horizontal row of `MemberCard`s from `observeSuggestions()`. The first tag's label, upper-cased, is the overline. See all isn't shown. The section is hidden when there are no suggestions.
- Connect on a card calls `connect`. On success the card shows Connected. A guest gets "Sign in to connect", and a failure gets "Couldn't connect. Try again."
- **Check:** ViewModel tests for a connect success, a guest and a failure.

### R13. Members list
- An overline "SORTED BY SHARED TOPICS", the header "Members", then one `ListItem` per directory member. Leading is the avatar. The overline lists the tag labels upper-cased, in server order, with "OPEN TO WORK" first when it applies, then "<n> SHARED", joined with " · ". The headline is the name, the supporting text is the headline, and trailing is a chevron. Tapping a row opens `MemberProfileKey`.
- **Check:** a unit test of the overline builder (tags, open to work, shared count, none); previews.

### R14. Developer network states
- Default, Full scroll, New member, Loading (skeleton row, skeleton cards, skeleton list), No results ("No members with “<query>” yet" / "Try a related skill like Compose or KMP, or switch to Everyone." with Clear search, or the filter-only copy in design.md), Error ("Couldn't load the network" / "Check your connection and try again." with Try again), Offline, guest, Dark and 200% font.
- Clear search resets the query and the filter to Everyone.
- **Check:** `DeveloperNetworkContent` previews through a `@PreviewParameter` provider covering every state; ViewModel tests for which state each `LoadState`, query and filter combination emits.

### R15. Member profile
- A top bar "Member" with Back (single pane and two-pane) and Share. Then: the avatar, the name, the headline, a badge with the bolt icon listing the tag labels ("GDE · Mentor"), hidden with no tags, link chips for each `ProfileLink` (GitHub with its brand icon; others with the open-in-new icon) that open in the browser, then Connect or Connected.
- "<n> TOPICS" / "In common" with topic chips from `sharedTopics`, hidden when there are none.
- Loading: a skeleton header card, then skeleton rows. Error: "Couldn't load this profile" / "Check your connection and try again." with Try again.
- **Check:** `MemberProfileContent` previews for Not connected, Connected, Full scroll, Loading and Error (light, dark, 200% font); ViewModel tests.

### R16. Connect and remove connection
- Not connected: "+ Connect" (Filled, with the add icon) calls `connect`. Connected: "✓ Connected" (Outlined). Tapping it opens a destructive `ConfirmDialog`: "Remove connection?" / "You and <first name> will no longer see each other in your connections. You can connect again any time.", with Cancel and Remove. Confirming calls `removeConnection`, and the button goes back to Connect.
- Guest and failure toasts as in design.md. A failure leaves the state unchanged.
- **Check:** ViewModel tests for connect, remove after confirm, cancel, guest and failures.

### R17. Talks and mentorship on the profile
- "Talks": one row per `MemberTalk` with the mic icon, an overline "UPCOMING · <d MMM>" or "PAST · <MMM yyyy>", the title, and "<event title> · <n> min". The section is hidden when empty, and rows don't navigate.
- For a member with `acceptsMentees`: an `InlineNote` "Mentors first-time speakers" / "Ask to be paired with <first name> when you submit a talk.", and a Tonal "Request mentorship" button with the school icon. It calls `requestMentorship`, then shows the toasts in design.md. The button is hidden for the viewer's own profile.
- **Check:** unit tests of the talk overline with fixed instants; ViewModel tests for the request results.

### R18. Layout
- Below 600dp, the profile opens as a single pane. From 600dp, it opens beside the list, and the open member's row is highlighted with the selected style from the 840 frame.
- **Check:** on a device, folded and unfolded; a preview of a selected row.

### R19. Analytics
- `member_profile_opened` (`member_id`, once per load), `member_connected` (`member_id`, `source` `profile` or `suggestion`), `connection_removed` (`member_id`), `mentorship_requested` (`member_id`, `result`), `member_profile_shared` (`member_id`) and `people_filter_selected` (`filter`: `everyone`, `open_to_work` or the tag ID).
- **Check:** ViewModel tests assert the fake `Analytics`' recorded events.

### R20. People on fakes, endpoints pending
- `RepositoryModule` still binds `FakeMemberRepository` and `FakeConnectionRepository`. The walkthrough's "Pending real API" lists each new endpoint and contract change from R1–R6.
- **Check:** read `shared/src/di/RepositoryModule.kt` and the walkthrough.

### R21. Screenshot flow
- `.maestro/` has a `people` flow: the default network, the map expanded, a search with no results, a profile not connected, the remove-connection dialog, and a profile connected. `scripts/screenshots.sh` and `docs/screenshots.md` list it.
- **Check:** `maestro check-syntax`. A device run happens only with the maintainer's OK.

## Non-Functional Requirements

- **NF1. Accessibility:** touch targets are at least 48dp, and labels wrap at 200% font. The chips, the Connect buttons and the map toggle have TalkBack labels and states. Each member row reads as one item.
- **NF2. Resources:** strings live in `core/ui/composeResources/values/strings.xml` and are read through `Android254Strings`. Only theme roles and spacing tokens are used. Checked by lint and review.
- **NF3. Structure:** screens use Route + Content with `Android254Scaffold` as the root (the Developer network sits in the Community scaffold, as the job board does), and components take only the fields they need. Checked by review.
