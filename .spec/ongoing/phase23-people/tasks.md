# Phase 23: Tasks

Design source: `~/Desktop/Figma exports/People/Community · People tab (Developer network).png` is one wide image with every Developer network frame. Crop it with `sips` into your scratchpad to read the copy. Left to right, the frames are: Default, Full scroll, 412, Dark, Loading, No results, Error, New member, Map expanded, and 840 list-detail with the profile Connected. `~/Desktop/Figma exports/People/Member profile/Member profile.png` is one wide image with every Member profile frame. Left to right: Not connected, Full scroll (with the mentorship callout), Connected, Remove connection, Dark, Loading, Error. If a frame a task needs is missing, report BLOCKED. Don't guess the layout. Read `design.md` before any UI task: it records the maintainer's choices where the plan departs from Figma.

Module names end in `-api` / `-impl` (e.g. `feature/jobs/jobs-impl`). Get each module's exact name from `./kotlin show modules` before using `--include-module`. Xcode is uninstalled, so use `-p android`.

```
1. Domain + contract ──> 2. Fakes + fixtures ──┬─> 3. Network ──> 4. Local + data
                                               │
5. core/platform share ────────────────────────┤
6. core/ui MemberCard ─────────────────────────┤
                                               └─> 7. feature/people skeleton
                                                      └─> 8. Presentation mapping + map layout
                                                             ├─> 9. Network ViewModel ──> 10. Network screen ──> 11. Network card + map
                                                             └─> 12. Profile ViewModel ──> 13. Profile screen
4, 13 ──> 14. Pending API in walkthrough
11, 13 ──> 15. Maestro People flow
```

---

### Task 1: People domain and contract
**Serves:** R1, R2, R3, R4, R5, R6
**Files:** `core/domain/src/people/MemberTag.kt` (new), `core/domain/src/ids/Ids.kt` (edit, add `TagId`), `core/domain/src/people/Member.kt` (edit), `core/domain/src/people/MemberSummary.kt` (edit), `core/domain/src/people/MemberTalk.kt` (new), `core/domain/src/people/SharedTopics.kt` (new), `core/domain/src/community/Network.kt` (new), `core/domain/src/repository/MemberRepository.kt` (edit), `core/domain/src/repository/ConnectionRepository.kt` (edit), `core/domain/README.md` (edit), `docs/api/contract.md` (edit), `core/domain/test/people/SharedTopicsTest.kt` (new)
**Pattern:** `core/domain/src/community/Connection.kt`

Heavy task: dispatch the implementer on Sonnet.

- [x] Add `TagId` (a `@JvmInline value class` over `String`, like the other IDs) and `data class MemberTag(id: TagId, label: String)`, with KDoc saying tags are an open, server-defined set (no enum, and no behaviour keyed on a tag). Add `tags: List<MemberTag>` on `Member` and `MemberSummary`, and `acceptsMentees: Boolean` on `Member`. `Member.summary()` carries the tags. Fix the callers the compiler flags in `core/domain` only. Tasks 2 to 4 fix the other modules.
- [x] Add `MemberTalk(sessionId: SessionId, eventId: EventId, title: String, eventTitle: String, startsAt: Instant, minutes: Int)`, plus `Network(connectionCount: Int, sharedTopicCount: Int, members: List<NetworkMember>, links: List<NetworkLink>)`, `NetworkMember(member: MemberSummary, sharedTopics: Int)` and `NetworkLink(a: MemberId, b: MemberId)`, each with KDoc.
- [x] Add `fun sharedTopics(member: Member, myTopics: List<Topic>): List<Topic>`, which returns the member's topics whose ID is in `myTopics`, in the member's order.
- [x] `MemberRepository`: add `observeDirectory(query: String, tag: TagId?, openToWork: Boolean): Flow<PagingData<Member>>`, `observeSuggestions(): Flow<List<Member>>`, `observeTalks(id: MemberId): Flow<List<MemberTalk>>` and `suspend requestMentorship(id: MemberId): DomainResult<Unit>`. `ConnectionRepository`: add `suspend connect(memberId: MemberId): DomainResult<Connection>` and `observeNetwork(): Flow<DomainResult<Network>>`. Write the KDoc in the style of the existing functions, covering what each emits or returns, its errors, its order and guest access, as spec R2 to R6 state.
- [x] `docs/api/contract.md`: add `tags` (`{ id, label }`, server-defined, in display order) to the `Member` and `MemberSummary` payloads and `acceptsMentees` to `Member` (the Mentor tag follows it), and add the endpoints from R2 to R6 to People and topics and to Community → Connections, each marked **Pending** with its repository method. Add one changelog entry dated 2026-11-20.
- [x] `core/domain/README.md`: one line for each new declaration.
- [x] Test `sharedTopics`: some shared (asserts the member's order), none shared, and empty `myTopics`.
- [x] Check: `./kotlin test -p android --include-module=<core domain module>`
- [x] Commit: `feat(domain): member tags, directory, network, talks and mentorship`

### Task 2: People fakes and fixtures
**Serves:** R1, R2, R3, R4, R5, R6
**Files:** `core/testing/src/fixtures/PeopleFixtures.kt` (edit), `core/testing/src/fixtures/CommunityFixtures.kt` (edit), `core/testing/src/fakes/FakeMemberRepository.kt` (edit), `core/testing/src/fakes/FakeConnectionRepository.kt` (edit), `core/testing/README.md` (edit), `core/testing/test/fakes/FakeMemberRepositoryTest.kt` (edit or new), `core/testing/test/fakes/FakeConnectionRepositoryTest.kt` (edit)
**Pattern:** `core/testing/src/fakes/FakeConnectionRepository.kt`

Heavy task: dispatch the implementer on Sonnet.

- [x] Fixtures: add tags (`gde` GDE, `mentor` Mentor, `speaker` Speaker, `kmp-specialist` KMP specialist, `writer` Writer) so at least two members are tagged `mentor` (both with `acceptsMentees = true`), two `speaker` and one is `openToWork`, and one member has no tags. Use the Figma names where they fit (Amani Kimani GDE · Mentor, Wanjiku Njeri KMP specialist, Faith Jepchirchir Speaker · Mentor, Brian Kiptoo open to work · Speaker, Njeri Wambui Speaker, Mercy Chelangat Writer, Achieng Odhiambo Mentor, Kevin Mutua Speaker), with headlines and topics. Add `MemberTalk`s for Amani (one upcoming at the 23 Jan 2027 meetup, one past in Oct 2026), and network links between some of `me`'s connections. All IDs must still resolve.
- [x] `FakeMemberRepository`: `observeDirectory` excludes the viewer, filters by query (name, handle or topic name, case-insensitive), tag ID and open to work, and sorts by `sharedTopics` count, then `displayName`. `observeSuggestions` returns up to 10 members who aren't connected (it reads the connection state the same way the other fakes share session state; if they don't share it, take an injected `connectedIds: () -> Set<MemberId>`, defaulting to the fixture connections). `observeTalks` and `requestMentorship` follow R5 and R6, remembering requests. Guest behaviour follows the KDoc.
- [x] `FakeConnectionRepository`: `connect(memberId)` with every R4 result, updating `observeConnectionState` and `observeConnections`. `observeNetwork` derives its counts and `members` from current connections and their shared topics with `me`, and keeps only links whose ends are both connected.
- [x] Tests (assert emitted values): directory order, query, tag, open to work and guest; suggestions exclude connections; talks order; each mentorship result; each connect result; the network counts after connect and remove; link pruning.
- [x] `core/testing/README.md`: list the new functions and fixtures.
- [x] Check: `./kotlin test -p android --include-module=<core testing module>`
- [x] Commit: `feat(testing): people directory, network and connect fakes`

### Task 3: People network layer
**Serves:** R1, R2, R3, R4, R5, R6
**Files:** `core/network/src/people/PeopleDtos.kt` (edit), `core/network/src/people/MembersApi.kt` (edit), `core/network/src/community/ConnectionDtos.kt` (edit), `core/network/src/community/ConnectionsApi.kt` (edit), and their tests under `core/network/test/`
**Pattern:** `core/network/src/community/ConnectionsApi.kt`

- [x] DTOs: `tags` (`TagDto(id, label)`) on the member DTOs and `acceptsMentees` on `MemberDto`, both defaulting when absent, plus `MemberTalkDto`, `NetworkDto`, `NetworkMemberDto` and `NetworkLinkDto` matching the contract from Task 1.
- [x] `MembersApi`: `getDirectory(q, tag, openToWork, cursor, limit)`, `getSuggestions()`, `getTalks(id)` and `requestMentorship(id)`. `ConnectionsApi`: `connect(memberId)` (with the idempotency header, as `POST /v1/me/connections` has) and `getNetwork()`. Use the paths in the contract.
- [x] Tests with the existing mock-engine setup: each call's method, path and query, the decoding of a sample payload, and a payload without `tags` or `acceptsMentees` decoding to the defaults.
- [x] Check: `./kotlin test -p android --include-module=<core network module>`
- [x] Commit: `feat(network): people directory, network, talks and connect endpoints`

### Task 4: People local and data
**Serves:** R1, R2, R3, R4, R5, R6
**Files:** `core/local/src/people/MemberEntity.kt` (edit), `core/local/src/people/MemberDao.kt` (edit), `core/local/src/people/MemberTalkEntity.kt` (new), `core/local/src/database/Android254Database.kt` (edit), `core/data/src/people/PeopleMappers.kt` (edit), `core/data/src/people/OfflineFirstMemberRepository.kt` (edit), `core/data/src/community/OfflineFirstConnectionRepository.kt` (edit), `core/data/src/community/ConnectionMappers.kt` (edit), and their tests
**Pattern:** `core/data/src/community/OfflineFirstConnectionRepository.kt`

Heavy task: dispatch the implementer on Sonnet.

- [x] Room: a `member_tags` table (member ID, tag ID, label, position), following `MemberLinkEntity`'s ordered-list pattern, an `acceptsMentees` column on the member entity, and a `member_talks` table keyed by member and session. The database stays at version 1, since it's unreleased; edit it in place as earlier phases did.
- [x] Mappers: tags (in order) and `acceptsMentees` in both directions; talks; network.
- [x] `OfflineFirstMemberRepository`: `observeDirectory` reads from the network through a `PagingSource`, as `searchMembers` does, and stores the members it reads. `observeSuggestions` returns network results, falling back to an empty list. `observeTalks` reads from Room and refreshes from the network. `requestMentorship` is online-only.
- [x] `OfflineFirstConnectionRepository`: `connect` stores the returned connection and member, as `connectByCode` does. `observeNetwork` reads from the network (no cache this phase), mapping errors to `DomainError`.
- [x] Tests on the existing fake APIs and in-memory database: tags round-trip in order; talks are cached and read back; `connect` success stores the connection, and a conflict returns `Conflict`; network error mapping.
- [x] Check: `./kotlin test -p android --include-module=<core local module>` and `--include-module=<core data module>`
- [x] Commit: `feat(data): people directory, network, talks and connect`

### Task 5: Share service
**Serves:** R7
**Files:** `core/platform/src/share/ShareService.kt` (new), its `android`/`ios` actuals next to the other platform services, the platform Koin module, `core/testing` or `core/platform` fake (`FakeShareService`, wherever the other platform fakes live), `core/platform/README.md` (edit)
**Pattern:** the QR or camera-permission service in `core/platform/src` (see `core/platform/README.md` → QR)

- [x] `interface ShareService { fun shareText(text: String) }`. On Android, start an `ACTION_SEND` chooser with `text/plain` from the application context (`FLAG_ACTIVITY_NEW_TASK`). On iOS, present a `UIActivityViewController` from the key window's root view controller.
- [x] Bind it in the platform Koin module, using the constructor-reference style.
- [x] A `FakeShareService` records `shared: List<String>`.
- [x] `core/platform/README.md`: a "Share" section with usage.
- [x] Check: `./kotlin build -p android`
- [x] Commit: `feat(platform): share plain text`

### Task 6: MemberCard
**Serves:** R8, NF1, NF2
**Files:** `core/ui/src/components/MemberCard.kt` (new), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/README.md` (edit)
**Pattern:** `core/ui/src/components/JobCard.kt`

- [ ] Crop the Default frame's "People you should meet" row and the New member frame's (initials) row at full resolution.
- [ ] `MemberCard(name: String, overline: String?, sharedTopics: String, connected: Boolean, onConnect: () -> Unit, modifier: Modifier = Modifier, avatarUrl: String? = null)`. It has an `Avatar` (MD), the overline in the brand colour Mono label style, the name in Title style wrapping to 2 lines, the shared-topics line, and a full-width Tonal `Button` "Connect", or "Connected" with the check icon, disabled. It's a fixed width from a size token, and the outline and shape match the frame. Use theme roles and tokens only.
- [ ] Previews at the bottom, using the component annotation and wrapper: with a photo (a flat painter, as Avatar's previews do), initials, connected, and a long name.
- [ ] `core/ui/README.md`: a MemberCard entry (use when, don't use when, parameters, previews).
- [ ] Check: `./kotlin build -p android`; compare the previews with the crops.
- [ ] Commit: `feat(ui): MemberCard`

### Task 7: feature/people skeleton
**Serves:** R9, NF3
**Files:** `feature/people/people-api/module.yaml` (new), `feature/people/people-api/src/PeopleKeys.kt` (new), `feature/people/people-impl/module.yaml` (new), `feature/people/people-impl/src/PeopleModule.kt` (new), `feature/people/people-impl/src/PeopleCommunityTab.kt` (new), `feature/community/community-impl/src/PeoplePlaceholderTab.kt` (delete), `feature/community/community-impl/src/CommunityModule.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `project.yaml` (edit), `shared/module.yaml` (edit), `shared/src/di/AppModule.kt` (edit), the navigation registration where `jobsKeyRegistration` is used
**Pattern:** `feature/jobs/jobs-api/src/JobsKeys.kt`, `feature/jobs/jobs-impl/src/JobsCommunityTab.kt`, `feature/jobs/jobs-impl/module.yaml`

- [ ] `MemberProfileKey(memberId: String) : NavKey, DetailPaneKey` and `peopleKeyRegistration`, as Jobs has them.
- [ ] `PeopleCommunityTab` (order 20): `label()` "People", `Content()` a temporary `StateMessage` until Task 10, and `DetailPlaceholder()` "Pick a member" with a body in the style of the Jobs placeholder's. Bind it in `peopleModule` with `singleOf(::PeopleCommunityTab) { bind<CommunityTab>() }`, and contribute the key registration as `jobsModule` does.
- [ ] Delete `PeoplePlaceholderTab`, its binding and its now-unused strings (`CommunityPeopleSoon*`, `CommunityPeopleDetailPlaceholder*`). Keep `CommunityPeopleLabel` only if still used; otherwise move the label to a People string.
- [ ] Add both modules to `project.yaml`, add `people-impl` to `shared`, and include `peopleModule` in `AppModule`. Add an entry provider for `MemberProfileKey` that shows a temporary placeholder until Task 13, registered where Jobs registers `JobDetailKey`'s.
- [ ] Check: `./kotlin build -p android` and `./kotlin test -p android --include-module=<community impl module>` (the tab-order test).
- [ ] Commit: `feat(people): feature module and People tab`

### Task 8: People presentation mapping and map layout
**Serves:** R11, R13, R17
**Files:** `feature/people/people-impl/src/PeopleText.kt` (new), `feature/people/people-impl/src/network/NetworkMapLayout.kt` (new), `feature/people/people-impl/test/PeopleTextTest.kt` (new), `feature/people/people-impl/test/network/NetworkMapLayoutTest.kt` (new), `core/ui/composeResources/values/strings.xml` (edit)
**Pattern:** `feature/jobs/jobs-impl/src/board/JobCardModel.kt`

- [ ] `memberOverline(tags: List<MemberTag>, openToWork: Boolean, sharedCount: Int): String?` gives "OPEN TO WORK", then each tag's label upper-cased, in order, then "<n> SHARED" when n > 0, joined with " · ", or null when empty. `cardOverline(tags)` gives the first tag's label upper-cased, or null. `sharedTopicsLine(topics: List<Topic>)` gives "<n> shared topics · A, B" (the first two names; "1 shared topic" in the singular). `tagBadge(tags)` gives the labels as sent, joined with " · " ("GDE · Mentor"), or null. Tag labels come from the server and are never looked up in strings; only fixed text ("OPEN TO WORK", "<n> SHARED") comes from strings, as `JobCardModel` does.
- [ ] `talkOverline(talk: MemberTalk, now: Instant): String` gives "UPCOMING · 24 JAN" when `startsAt >= now`, else "PAST · OCT 2026", in EAT. `talkMeta(talk)` gives "<eventTitle> · <n> min".
- [ ] `layoutNetworkMap(members: List<NetworkMember>, links: List<NetworkLink>, max: Int = 8): NetworkMapLayout` places the centre at (0.5, 0.5) and up to `max` nodes evenly on a circle (radius 0.38, starting at the top, clockwise, most shared first). It gives each spoke a weight from 1 to 6, capped at 6, and keeps only the links whose ends are both placed. All output is pure, in unit coordinates.
- [ ] Tests (fixed instants): each overline branch, singular and plural shared lines, the tag badge (including an unknown tag the app has never seen), an upcoming and a past talk, including the EAT date edge (21:00 UTC is the next day); the map places at most 8 nodes, the first at the top, caps weights at 6 and drops links to unplaced nodes.
- [ ] Check: `./kotlin test -p android --include-module=<people impl module>`
- [ ] Commit: `feat(people): member text and network map layout`

### Task 9: Developer network ViewModel
**Serves:** R10, R11, R12, R13, R14, R19
**Files:** `feature/people/people-impl/src/network/DeveloperNetworkViewModel.kt` (new), `feature/people/people-impl/src/network/DeveloperNetworkUiState.kt` (new), `feature/people/people-impl/test/network/DeveloperNetworkViewModelTest.kt` (new), `feature/people/people-impl/src/PeopleModule.kt` (edit)
**Pattern:** `feature/jobs/jobs-impl/src/board/JobBoardViewModel.kt`

Heavy task (many tests): dispatch the implementer on Sonnet.

- [ ] Follow `core/ui/README.md` → "Screen ViewModels" and "Showing toasts from a screen".
- [ ] State: `query`, `filter: PeopleFilter` (a sealed type: `Everyone`, `OpenToWork`, `Tag(id: TagId, label)`; the chip list is `Everyone`, `Tag(mentor, Mentors)`, `Tag(speaker, Speakers)`, `OpenToWork`), `showDefaultSections` (empty query and Everyone), `network: NetworkSection` (`Hidden`, `Loading`, `NewMember`, `Card(connectionCount, sharedTopicCount, avatars: up to 6, map: NetworkMapLayout plus first names and avatars, expanded: Boolean)`), `suggestions: List<SuggestionModel>` (id, name, avatarUrl, overline, sharedTopicsLine, connected, connecting), `isNewMember`, `selectedMemberId: String?`. Separate flow `members: Flow<PagingData<MemberRowModel>>` (id, name, avatarUrl, overline, headline), mapped with Task 8's functions and the viewer's topics from `TopicRepository.observeMyTopics()`.
- [ ] Intents: `QueryChanged` (300ms debounce), `FilterSelected` (logs `people_filter_selected`), `ClearSearch` (query "" and Everyone), `ToggleMap`, `Connect(memberId)` (R12 toasts; logs `member_connected` with `source` `suggestion`), `OpenMember(memberId)` (an effect that navigates to `MemberProfileKey` and sets `selectedMemberId`), and `Retry`.
- [ ] Add a pure `networkMessage(refresh: LoadState, itemCount: Int, query: String, filter, offline: Boolean, guest: Boolean): NetworkMessage?` returning `Loading`, `NoResults(query)` / `NoResultsForFilter`, `Error`, `Offline`, `Guest` or null.
- [ ] Tests on the fakes (`FakeMemberRepository`, `FakeConnectionRepository`, the topic fake, `FakeSession`, the fake `Analytics`), asserting state, effects and recorded events: the query and filter reach the directory (assert the paged rows); the default sections hide with a query or a filter; network card counts; new member; map toggle; connect success marks the card connected; guest and failure toasts; open member effect; every `networkMessage` branch.
- [ ] Register with `viewModelOf(::DeveloperNetworkViewModel)`.
- [ ] Check: `./kotlin test -p android --include-module=<people impl module>`
- [ ] Commit: `feat(people): developer network ViewModel`

### Task 10: Developer network screen and states
**Serves:** R10, R12, R13, R14, R18, NF1, NF3
**Files:** `feature/people/people-impl/src/network/DeveloperNetworkRoute.kt` (new), `feature/people/people-impl/src/network/DeveloperNetworkContent.kt` (new), `feature/people/people-impl/src/network/DeveloperNetworkSections.kt` (new), `feature/people/people-impl/src/PeopleCommunityTab.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit)
**Pattern:** `feature/jobs/jobs-impl/src/board/JobBoardContent.kt`

- [ ] Crop and read every Developer network frame except Map expanded.
- [ ] `DeveloperNetworkRoute`: the ViewModel, its state, `collectAsLazyPagingItems()`, and `CollectEffects` (navigate to `MemberProfileKey`).
- [ ] `DeveloperNetworkContent`: one `LazyColumn` with no scaffold of its own. It holds the `SearchField` "Search by skill or name" (with no scan button, per design.md), the chip row, a slot for the network section (a placeholder `Box` until Task 11), People you should meet (overline, `SectionHeader`, a `LazyRow` of `MemberCard`s), "SORTED BY SHARED TOPICS" / "Members", member `ListItem`s (with the selected style when `selectedMemberId` matches, per the 840 frame) and the paging append footer. Loading uses `Skeleton` as in the Loading frame. No results, Error, Offline and Guest use `StateMessage` with the R14 and design.md copy.
- [ ] Section composables take only the fields they need. Replace `PeopleCommunityTab.Content()` with `DeveloperNetworkRoute()`.
- [ ] Previews at the bottom: the screen annotation with a `@PreviewParameter` provider for Default, New member, a selected row, Loading, No results (query), No results (filter), Error, Offline and Guest. Build `LazyPagingItems` from `flowOf(PagingData.from(...))`.
- [ ] Check: `./kotlin build -p android`; compare the previews with the crops.
- [ ] Commit: `feat(people): developer network screen`

### Task 11: Your network card and map
**Serves:** R11, NF1
**Files:** `feature/people/people-impl/src/network/NetworkCard.kt` (new), `feature/people/people-impl/src/network/NetworkMap.kt` (new), `feature/people/people-impl/src/network/DeveloperNetworkContent.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit)
**Pattern:** `core/ui/src/components/Card.kt` (`Android254Card`)

- [ ] Crop the Default, Map expanded and New member frames' network area.
- [ ] `NetworkCard(connectionCount, sharedTopicCount, avatars, map, expanded, onToggle)`: an `Android254Card` with "Your network", "<n> connections · <m> shared topics", overlapping `Avatar`s (SM) and a text toggle "Show map" ⌄ / "Hide map" ⌃ (a 48dp target, announced as a button with expanded or collapsed state). Expanding uses `AnimatedVisibility` with the motion tokens, and snaps under reduce motion.
- [ ] `NetworkMap(layout, ...)`: a fixed-aspect `Box`. A `Canvas` draws the spokes, with stroke width scaled by weight from token values, and the dashed links (`PathEffect.dashPathEffect`). `Avatar`s and first names sit at the layout's positions. The centre is "You", with the brand gradient ring. Below it is the legend (solid thin "1 shared topic", solid thick "6 shared topics", dashed "Know each other"). Colours come from theme roles. The whole map is one semantics node: "Network map: <n> connections".
- [ ] New member: `InlineNote` with the hub icon and the R11 copy.
- [ ] Put both into Task 10's network slot.
- [ ] Previews at the bottom (component annotation): collapsed, expanded with 6 connections and 2 links, expanded with 8+, and new member.
- [ ] Check: `./kotlin build -p android`; compare the previews with the crops.
- [ ] Commit: `feat(people): your network card and map`

### Task 12: Member profile ViewModel
**Serves:** R15, R16, R17, R19, R7
**Files:** `feature/people/people-impl/src/profile/MemberProfileViewModel.kt` (new), `feature/people/people-impl/src/profile/MemberProfileUiState.kt` (new), `feature/people/people-impl/test/profile/MemberProfileViewModelTest.kt` (new), `feature/people/people-impl/src/PeopleModule.kt` (edit)
**Pattern:** `feature/jobs/jobs-impl/src/detail/JobDetailViewModel.kt`

Heavy task (many tests): dispatch the implementer on Sonnet.

- [ ] Takes the `memberId` from the key, as `JobDetailViewModel` takes the job ID. State: `Loading`, `Error`, or `Loaded(name, avatarUrl, headline, tagBadge, links: List<LinkModel(type, label, url)>, isMe, connection: Connected | NotConnected | Busy, confirmingRemove: Boolean, inCommon: List<String>, talks: List<TalkModel(overline, title, meta)>, mentorshipVisible, requestingMentorship)`. It combines `observeMember`, `observeConnectionState`, `observeTalks` and `observeMyTopics`, using Task 8's functions and a `Clock` for talk phases.
- [ ] Intents: `Connect` (logs `member_connected` with `source` `profile`), `ConnectedTapped` (sets `confirmingRemove`), `ConfirmRemove` (calls `removeConnection`, logs `connection_removed`), `CancelRemove`, `RequestMentorship` (logs `mentorship_requested` with `result` `sent`, `already` or `failed`; toasts per design.md), `Share` (calls `ShareService.shareText` with "<name> on Android254: <PROFILE_BASE_URL>/<id>" and logs `member_profile_shared`), `OpenLink(url)` (an effect) and `Retry`. Log `member_profile_opened` once, on first load. `PROFILE_BASE_URL` is a constant in `people-impl`, holding the value the maintainer supplied.
- [ ] Tests on the fakes, the fake `ShareService` and the fake `Analytics`: Loaded for a fixture member (badge, links, in common, talks with upcoming and past); `NotFound` → Error, then Retry; connect success, guest and failure; tapping Connected → confirm → removed; cancel keeps Connected; remove failure; mentorship visible only when `acceptsMentees` is true and not for `me`; each mentorship result; the share text; each analytics event, with `member_profile_opened` once.
- [ ] Register with `viewModelOf(::MemberProfileViewModel)` (or the keyed form Jobs uses for its detail).
- [ ] Check: `./kotlin test -p android --include-module=<people impl module>`
- [ ] Commit: `feat(people): member profile ViewModel`

### Task 13: Member profile screen
**Serves:** R15, R16, R17, R18, NF1, NF3
**Files:** `feature/people/people-impl/src/profile/MemberProfileRoute.kt` (new), `feature/people/people-impl/src/profile/MemberProfileContent.kt` (new), `feature/people/people-impl/src/profile/MemberProfileSections.kt` (new), `feature/people/people-impl/src/PeopleModule.kt` or the entry provider from Task 7 (edit), `core/ui/composeResources/values/strings.xml` (edit)
**Pattern:** `feature/jobs/jobs-impl/src/detail/JobDetailContent.kt`

- [ ] Crop and read every Member profile frame and the 840 frame's right pane. Figma draws a chevron on talk rows; leave it out (design.md: rows don't navigate yet).
- [ ] `MemberProfileRoute`: the ViewModel, `CollectEffects` (open the link with `LocalUriHandler`), and Back. Replace Task 7's temporary entry content with it.
- [ ] `MemberProfileContent` in `Android254Scaffold`: a top bar "Member" with Back and a Share `IconButton`. Then the header (`Avatar` LG, name, headline, a `StatusBadge`-style tag badge with the bolt icon, link `Chip`s of type Assist with the GitHub brand or open-in-new icon), and Connect (Filled) or Connected (Outlined, with the check) as in the frames. Then In common (overline "<n> TOPICS", `SectionHeader`, Topic chips in a `FlowRow`), Talks (`ListItem` rows with a mic `ListItemIcon`, no chevron), and the mentorship `InlineNote` with the school icon and a Tonal "Request mentorship". Hide empty sections. Remove connection is a destructive `ConfirmDialog` with the R16 copy. Loading and Error follow their frames.
- [ ] Section composables take only the fields they need.
- [ ] Previews at the bottom: the screen annotation with a `@PreviewParameter` provider for Not connected, Connected, Full scroll (talks and mentorship), Remove connection dialog, Loading and Error.
- [ ] Check: `./kotlin build -p android`; compare the previews with the exports; on a device, open a profile folded (single pane) and unfolded (beside the list, with the row highlighted).
- [ ] Commit: `feat(people): member profile screen`

### Task 14: Pending real API
**Serves:** R20
**Files:** `.spec/ongoing/phase23-people/walkthrough.md` (edit)

- [ ] Confirm `shared/src/di/RepositoryModule.kt` still binds `FakeMemberRepository` and `FakeConnectionRepository`.
- [ ] Add a "Pending real API" section listing each endpoint (method and path) from Task 1's contract changes, the `tags` and `acceptsMentees` payload changes, and the repository method each one serves, all for the backend team on #120.
- [ ] Check: read the section against `docs/api/contract.md`.
- [ ] Commit: `docs: list pending People endpoints`

### Task 15: Maestro People flow
**Serves:** R21
**Files:** `.maestro/flows/people.yaml` (new), `.maestro/subflows/open-people.yaml` (new), `scripts/screenshots.sh` (edit), `docs/screenshots.md` (edit)
**Pattern:** `.maestro/flows/jobs.yaml`
**Skill:** device-screenshots

- [ ] `open-people`: Community, then the People tab.
- [ ] `people`: `01-network` (assert "Your network"), `02-map` (Show map, assert "Know each other"), `03-no-results` (type "Flutter", assert "No members with"), `04-profile` (clear, open a not-connected member, assert "Connect"), `05-remove-confirm` (connect, tap Connected, assert the dialog title), `06-connected` (cancel, assert "Connected"). Like `jobs`, scroll on the left of the screen in list-detail.
- [ ] Add `people` to the script's default flows and to `docs/screenshots.md`.
- [ ] Check: `maestro check-syntax .maestro/flows/people.yaml`. A device run happens only with the maintainer's OK.
- [ ] Commit: `test(maestro): screenshot flow for People`
