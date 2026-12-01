# Phase 23: Walkthrough

## Current state

- All 15 tasks done. `./kotlin build -p android` passes. Next: `/donatello:phase-review`, then `/donatello:phase-archive`.
- Maintainer checks still open: render previews against Figma (Tasks 6, 10, 11, 13); device check of the profile folded/unfolded (Task 13); first device run of the `people` Maestro flow (confirm the `below:` selectors at 600dp+).
- Open for the maintainer: Task 13's device check (open a profile folded and unfolded, with the row highlighted).
- Task 13: replace the `MemberProfileKey` entry (currently the "Pick a member" `DetailPlaceholder`). If it needs a selected-row style, move `MemberRow`'s ad hoc style into core/ui `ListItem` as `selected` (with README).
- Open: `core/testing` ↔ `core/platform` test-scoped cycle (Task 5); MemberCard and Developer network previews not yet rendered against the crops (Tasks 6, 10, 11, 13; map stroke widths are estimates); `PROFILE_BASE_URL` is the placeholder `https://android254.dev/members` (maintainer's call; no public profile page or deep links yet); `tagChipLabel` maps any non-mentor tag ID to Speakers.
- Known issues: module names differ from paths (`domain`, `testing`, `network`, `local`, `data`, `people-impl`, `community-impl`); get exact names from `./kotlin show modules`. Implementers hit the 25-turn limit on heavy tasks; tell them to run builds in the foreground with quiet logs.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`
- Task 2: `./kotlin test -p android --include-module=testing`
- Task 3: `./kotlin test -p android --include-module=network`
- Task 4: `./kotlin test -p android --include-module=local --include-module=data`; `./kotlin build -p android`
- Task 5: `./kotlin build -p android`; iOS actual unbuilt (no Xcode)
- Task 7: `./kotlin build -p android`; `./kotlin test -p android --include-module=community-impl`
- Task 8: `./kotlin test -p android --include-module=people-impl`
- Task 9: `./kotlin test -p android --include-module=people-impl`
- Task 13: `./kotlin build -p android`; render the `MemberProfileContent` previews against the Member profile frames; on a device, open a profile folded (single pane) and unfolded (beside the list, row highlighted).
- Task 15: `maestro check-syntax .maestro/flows/people.yaml` and `.maestro/subflows/open-people.yaml`; device run via `scripts/screenshots.sh --flow people` with the maintainer's OK.
- Task 14: read "Pending real API" below against `docs/api/contract.md`.
- Task 12: `./kotlin test -p android --include-module=people-impl`
- Task 11: `./kotlin build -p android`; render the `NetworkCard`/`NetworkMap` previews and compare with the Default, Map expanded and New member frames (stroke widths, colours, label style).
- Task 10: `./kotlin build -p android`; render the `DeveloperNetworkContent` previews (Default, New member, selected row, Loading, No results ×2, Error, Offline, Guest) and compare with the Developer network frames.
- Task 6: `./kotlin build -p android`; render the `MemberCard` previews and compare with the Default and New member frames' "People you should meet" rows.

## Changes by task

### Task 1: People domain and contract
- Added `TagId`, `MemberTag`, `MemberTalk`, `Network`/`NetworkMember`/`NetworkLink` and `sharedTopics()`, with `SharedTopicsTest`; `tags` on `Member` and `MemberSummary`, `acceptsMentees` on `Member`.
- `MemberRepository`: `observeDirectory`, `observeSuggestions`, `observeTalks`, `requestMentorship`. `ConnectionRepository`: `connect`, `observeNetwork`.
- `docs/api/contract.md`: tags, `acceptsMentees`, `MemberTalk`, six **Pending** endpoints and a 2026-11-20 changelog entry. `core/domain/README.md` updated.
- Fixed three existing domain tests that construct members.
- Guests get an empty list from `observeSuggestions` (R2) and `observeTalks` (R5 sets no guest rule).
- NOTE (reviewer): `observeNetwork` KDoc also documents `Failure(Network)`, matching the other repositories.

### Task 2: People fakes and fixtures
- Fixtures: tags (gde, mentor, speaker, kmp-specialist, writer); Figma-named members amani, wanjiku, mercy, achieng, kevinMutua added beside the existing brian, faith, kevin, zawadi (kept so other modules' tests hold). Mentors: amani, faith, achieng (`acceptsMentees`); speakers: brian, faith, kevinMutua; open to work: brian, kevin; untagged: zawadi, me. Connections now include amani; network links added.
- Amani's talks: upcoming reuses the January meetup's opening talk; past points at a new `octoberEvent` (24 Oct 2026) and `octoberTalk` session (kept out of `meetupSessions`).
- `FakeMemberRepository`: directory, suggestions, talks, mentorship; new trailing params `talks` and `connectedIds`. `FakeConnectionRepository`: `connect`, `observeNetwork`, trailing `links`.
- Changed one existing search test ("achieng" now matches two members, so it searches "faith ach").
- NOTE (reviewer): the task's "Njeri Wambui Speaker" has no fixture; `me` (Njeri Mwangi) is the untagged member.
- NOTE (reviewer): no tests outside `testing` depend on the count or order of `Fixtures.events`.

### Task 3: People network layer
- DTOs: `TagDto` and `tags` on `MemberDto`/`MemberSummaryDto` (default empty), `acceptsMentees` on `MemberDto` only (default false), `MemberTalkDto`, `NetworkDto`/`NetworkMemberDto`/`NetworkLinkDto` (shape from the contract's endpoint row).
- `MembersApi`: `getDirectory` (always sends `q`; `tag` and `openToWork=true` only when set), `getSuggestions`, `getTalks` (both `ItemsDto`), `requestMentorship` (201, no body). `ConnectionsApi`: `connectToMember(memberId, idempotencyKey)` (named so because `connect(code, key)` exists) and `getNetwork`.
- Contract tests for each call's method, path and query, sample decoding, and absent-field defaults.
- NOTE (reviewer): `core/network/README.md` doesn't list member or connection endpoints, so it wasn't updated.

### Task 4: People local and data
- Room: `MemberTagEntity` (`member_tags`, ordered), `MemberTalkEntity` (`member_talks`), `acceptsMentees` column; database stays at version 1. DAO, relations and `core/local/README.md` updated.
- Mappers for tags (in order), `acceptsMentees`, talks and network. `OfflineFirstMemberRepository`: directory (paged from network, stored), suggestions (empty on failure), talks (Room + refresh), mentorship (online-only). `OfflineFirstConnectionRepository`: `connect` via `ConnectionsApi.connectToMember`, `observeNetwork` from network.
- Fixed remaining `tags` compile breaks in `core/data` (EventMappers, TalkMappers) and talks-impl previews (TalkDetailsContent, InviteSpeakerSheet, PanelInviteContent, PanelSpeakersStep).
- Lint fixes, including Task 3's `ConnectionsApi` (`CONNECTIONS_PATH` const) and `MembersApi` (braces).
- First implementer hit its turn limit; a fresh one finished, plus one fix round. Escalated to Sonnet (heavy task from the start).
- NOTE (reviewer): event attendees and speakers came from `member_summaries`, which had no tags column, so they mapped with empty tags (fixed after Task 15).

### Task 5: Share service
- `ShareService` in `core/platform/src/share`; `AndroidShareService` (ACTION_SEND chooser, application context, `FLAG_ACTIVITY_NEW_TASK`) and `IosShareService` (key window's root view controller; anchors the iPad popover to the root view to avoid a crash).
- Bound via expect/actual `shareModule()` (`singleOf(::X) { bind<ShareService>() }`), included from `platformModule()`. README Share section.
- `FakeShareService` in `core/testing`, which now depends on `core/platform`.
- NOTE (reviewer): that makes a test-scoped cycle (`core/platform` test-depends on `core/testing`). `FakePushTokenRegistrar` avoids it by keeping its interface in `core/domain`; moving `ShareService` there would too. Not blocking.

### Task 6: MemberCard
- `core/ui/src/components/MemberCard.kt`: MD `Avatar`, brand Mono overline, 2-line Title name, shared-topics line, full-width Tonal Connect / disabled Connected with check. Width from new `Android254Sizes.memberCardWidth` (152dp, from Figma).
- Strings via `Android254Strings`; `core/ui/README.md` entry; four previews (photo via flat painter, initials, connected, long name).
- First implementer (Haiku) hit its turn limit with the work done; escalated to Sonnet to finish (lint braces only).
- NOTE (reviewer): compared with Figma by structure only; pixel checks (overline size, spacing, outline radius) need a render.

### Task 7: feature/people skeleton
- New `people-api` (`MemberProfileKey`, `peopleKeyRegistration`) and `people-impl` (`PeopleModule`, `PeopleCommunityTab` order 20, temporary `PeopleTemporaryMessage` body and `MemberProfileKey` entry registered in `peopleModule`, as Jobs does).
- Deleted `PeoplePlaceholderTab` and its binding; strings moved to a People namespace (`people_label`, `people_detail_placeholder_*` "Pick a member", `people_temporary_*`), `community_people_*` removed.
- Wired into `project.yaml`, `shared/module.yaml` and `AppModule`. Escalated to Sonnet (heavy); one fix round (strings).
- NOTE (reviewer): "People is coming soon" ships under `people_temporary_*` until Task 10.

### Task 8: People presentation mapping and map layout
- `PeopleText.kt`: `memberOverline`, `cardOverline`, `sharedTopicsLine`, `tagBadge`, `talkOverline` (EAT as fixed UTC+3; month from `Month.name.take(3)`, English-only), `talkMeta`; pure, with a trailing `PeopleLabels` like `JobLabels`. Fixed copy added as `people_*` strings.
- `network/NetworkMapLayout.kt`: centre (0.5, 0.5), up to 8 nodes on a 0.38 circle from the top clockwise, weight clamped 1..6, links to unplaced nodes dropped. Keeps input order (R11: `Network.members` arrives most shared first).
- Tests: `PeopleTextTest`, `NetworkMapLayoutTest` (17 tests). Escalated to Sonnet (heavy).
- NOTE (reviewer): `people_*` strings have no `Android254Strings` accessors yet; add them with `rememberPeopleLabels()` in Task 9/10.

### Task 9: Developer network ViewModel
- `DeveloperNetworkUiState.kt` (state, `PeopleFilter`, `NetworkSection`, row and suggestion models, pure `networkMessage`) and `DeveloperNetworkViewModel.kt` (intents incl. `LabelsResolved`, 300ms query debounce, connect toasts, analytics), registered with `viewModelOf`.
- 15 ViewModel tests on the fakes (suggestions wired to `connect`). `people-impl` gained paging deps; 7 People accessors in `Android254Strings`.
- First implementer hit its turn limit (with a long background build) after doing the work; a fresh Sonnet one verified it. Escalated to Sonnet (heavy).
- NOTE (reviewer): chip labels "Mentors"/"Speakers" are hard-coded per the task text; `Retry` and `ClearSearch` have no dedicated tests (not required).

### Task 10: Developer network screen and states
- `DeveloperNetworkRoute` (sends `LabelsResolved`, collects paging, navigates to `MemberProfileKey`), `DeveloperNetworkContent` (one `LazyColumn`: search, chips, network slot `Box`, suggestions `LazyRow` of `MemberCard`s, Members list, append footer, skeleton loading, `StateMessage` states) and `DeveloperNetworkSections`. `PeopleCommunityTab.Content()` now shows the route.
- Chip labels moved to strings (`PeopleFilter.Tag` lost `label`; the screen maps tag IDs). `people_temporary_*` and `PeopleTemporaryMessage` deleted; the `MemberProfileKey` entry shows the "Pick a member" placeholder until Task 13.
- Selected row: `MemberRow` adds a primaryContainer background and 2dp primary border (core/ui `ListItem` has no selected state). No scan button (design.md); no "See all" (no destination, not in spec).
- Previews built, not rendered. Escalated to Sonnet (heavy).
- NOTE (reviewer): `tagChipLabel` maps every non-mentor tag ID to Speakers; safe while `chips` is fixed.

### Task 11: Your network card and map
- `NetworkCard` (`Android254Card`, counts, overlapping SM avatars, "Show map"/"Hide map" toggle with button role, state descriptions and 48dp target; `AnimatedVisibility` with motion tokens) and `NetworkMap` (Canvas spokes weighted by tokens, dashed links, avatars and first names at layout points, "You" centre with brand ring, legend; one semantics node). New-member `InlineNote` with hub icon. Wired into `DeveloperNetworkContent`.
- core/ui: 6 `Android254Sizes` map tokens (spoke 1.5dp–4dp, link, dash, centre ring, legend line; estimated from the crop) and an optional `icon` on `InlineNote`; README updated. 15 `people_network_*` strings.
- Previews: map, card (collapsed, expanded 6 + 2 links, 8+ nodes, new member), two new screen samples. Not rendered. Escalated to Sonnet (heavy).
- NOTE (reviewer): R11's viewer avatar could come from `memberRepository.observeMember(viewerId)` via a `viewerAvatarUrl` on `NetworkMapModel` (ViewModel change).

### Task 12: Member profile ViewModel
- `MemberProfileUiState` (Loading / Error / Loaded with badge, links, connection, confirmingRemove, inCommon, talks, mentorship) and `MemberProfileViewModel` (combines member, connection state, talks and my topics; intents for connect, remove confirm/cancel, mentorship, share, open link, retry, `LabelsResolved`; analytics with `member_profile_opened` once). 16 tests on the fakes, `FakeShareService` and fake `Analytics`.
- Koin: `viewModel { params -> ... }` with a comment (member-ID param and defaulted `Clock`), as `JobDetailViewModel`. `people-impl` now depends on `core/platform` for `ShareService`.
- `PROFILE_BASE_URL` is a placeholder (`https://android254.dev/members`), per the maintainer. `LinkModel.label` is the URL without scheme; a failed connection-state read counts as NotConnected; any member failure shows Error. Escalated to Sonnet (heavy).
- NOTE (reviewer): `requestMentorship()` doesn't guard `mentorshipVisible`/`isMe`; the UI hides the button then.

### Task 13: Member profile screen
- `MemberProfileRoute` (keyed `koinViewModel` with `parametersOf`, sends `LabelsResolved`, effects to toasts, links via `LocalUriHandler`), `MemberProfileContent` (`Android254Scaffold`, "Member" top bar with Back and Share) and `MemberProfileSections` (header, badge, link chips, Connect/Connected, In common, Talks without chevron, mentorship note, destructive remove `ConfirmDialog`, loading and error). Replaces the temporary `MemberProfileKey` entry. 23 strings.
- core/ui `TopBar` gained an `actions` slot (README and a Share-action preview) for the Share button; fix round after review also dropped `heading()` from the loading skeleton.
- Moved the placeholder KDoc onto `PROFILE_BASE_URL`. Previews built, not rendered; 840 right-pane crop unused. Device check left for the maintainer. Escalated to Sonnet (heavy).
- NOTE (reviewer): `MentorshipAlready` fills a `{name}` token with `replace` in the Route because effects aren't resolved in the ViewModel.

### Task 14: Pending real API
- Added "Pending real API" below: six Pending endpoints with their repository methods, and the `tags`/`acceptsMentees` payload changes. `RepositoryModule` still binds the fakes.
- Flags an open question: the contract's planned-areas row lists `POST /v1/mentorship/requests` vs the Pending `POST /v1/members/{id}/mentorship-requests`.
- NOTE (reviewer): `POST /v1/me/connections/{memberId}` also takes an `Idempotency-Key` header (not listed).

### Task 15: Maestro People flow
- `.maestro/subflows/open-people.yaml` and `.maestro/flows/people.yaml` (01-network to 06-connected; opens Zawadi Hassan; left-side swipes in list-detail as `jobs.yaml`). `scripts/screenshots.sh` already globs flows, so no edit; `docs/screenshots.md` and the device-screenshots skill (5 flows, 20 runs) updated.
- Fix round after review: profile Connect/Connected scoped with `below: "Designer who codes Compose"` so list cards can't match at 600dp+. Syntax-checked only; no device run.

### Follow-up: tags on cached member summaries
- `member_summaries` gained a `tags` column (`List<MemberSummaryTag>`, JSON via `MemberSummaryTagsConverter`; unreadable values read as empty). `member_tags` couldn't be reused (FK to `members`; attendees have no members row). DB stays at version 1; core/local now uses kotlinx.serialization (1.12.0, as core/data).
- Summary tags and full-member tags are independent; neither write touches the other. Mappers carry tags both ways, including the connection repo's profile-to-summary copy.
- Tests: DAO order round-trip and independence, `EventDao` attendees with tags, DTO → Room → domain, converter edge cases (separators, quotes, commas, malformed and legacy values). Sonnet; one fix round (separator encoding → JSON).
- NOTE (reviewer): the converter uses the default `Json`; add `ignoreUnknownKeys` if `MemberSummaryTag` gains fields.

### Fix: People tab crash
- The app crashed on Community → People: the suggestions `LazyRow` had `height(IntrinsicSize.Max)`, and lazy layouts can't answer intrinsics. Now a plain `Row` with `horizontalScroll` and `IntrinsicSize.Max` (suggestions are capped at 10).
- `MemberCard` gained `fillHeight: Boolean = false` (fills the row and keeps Connect at the bottom with `SpaceBetween`); it wraps content otherwise. KDoc, README and a fixed-height preview warn against intrinsics on lazy rows. One fix round after review.
- Verified on the Pixel Fold: People tab and a profile open with no crash; cards are level.
- NOTE (reviewer): `MemberCardFixedHeightPreview` hard-codes `8.dp`.

### Change: staggered map, viewer avatar, Figma portraits
- `NetworkMap`: centre, then nodes one by one, then links, then the legend fade in, keyed on reveal and reduce motion; replays on re-expand.
- Map centre shows the viewer's avatar from `memberRepository.observeMe()` (initials for a guest or on error), resolving the R11 deviation; ViewModel test added.
- Fixtures use the 17 fictional portraits from the maintainer's Figma "Placeholder media" sheet, bundled in core/testing `composeResources/files/avatars/` via `avatarUrl(name)` (`Res.getUri`, with a `runCatching` fallback for JVM tests). Mapping: Amani→amani, Wanjiku→wanjiru, Achieng→achieng, Zawadi→zawadi, Mercy→mercy, Brian→brian, me→wambui, Faith (member and speaker)→fatuma, Kevin Kipkemboi→kiprop, Kevin Mutua→otieno, Amina Yusuf→kendi, Joseph Mutua→abdi. Crops are 122px upscaled to 256; replace with 384px exports when available.
- First implementer hit its turn limit; a fresh one did the portraits. Verified on the Pixel Fold: portraits load on the map, cards and centre; no crash. With 3 connections the reveal finishes too fast to catch in a screenshot.

### Change: placeholder logos for sponsors and companies
- 12 logos (square + long for Kasha Health, Twiga Cloud Services, Pesa, Tambua Labs, Nyati Bank, Pwani Studio) cropped from the maintainer's Figma "Placeholder media" sheet into core/testing `composeResources/files/logos/`, via `logoUrl(name)`. Fixture organisations renamed to the Figma brands (ids unchanged); Pesa unused.
- core/ui `JobCard` gained `logoUrl: String? = null`, loaded through Coil (`SubcomposeAsyncImage`) with initials while loading, on error or when null; the job board passes it. README updated. No bundled-file handling in UI code: images stay on the Coil URL path for real data.
- Verified on the Pixel Fold: job card logos load; no crash.
- Open: Nyati Bank's dark mark is low-contrast on the dark plate (Figma's plate check wants a light or Mono plate; no plate logic yet). The job detail sponsor row (no logo field) and event sponsors (`Sponsor.logoUrl` unrendered) still show initials.
- NOTE (reviewer): `JobCard` has no preview with a `logoUrl` (Coil doesn't load in previews).

### Fix: topic plural and map label spacing
- Profile "In common" overline reads "1 TOPIC" / "<n> TOPICS"; network-map labels (and "You") sit below their avatars. people-impl tests and lint pass.
- Committed at the maintainer's request without the device check or a review pass; check the map labels and Achieng's "1 TOPIC" on a device.

## Deviations from spec

- Network map nodes reveal one by one, then the dashed links, then the legend (maintainer's request; R11 only asked for an animated expand). Reduce motion collapses the stagger.

## Pending real API

For the backend team (#120). Source: `docs/api/contract.md`, changelog v0.1 (2026-11-20). Every endpoint below is marked **Pending** in the contract. `RepositoryModule` still binds `FakeMemberRepository` and `FakeConnectionRepository`, so none of these is called yet.

| Method and path | Repository method it serves |
|---|---|
| `GET /v1/members/directory?q=&tag=&openToWork=&cursor=&limit=` | `MemberRepository.observeDirectory(query, tag, openToWork)` |
| `GET /v1/me/suggested-members` | `MemberRepository.observeSuggestions()` |
| `GET /v1/members/{id}/talks` | `MemberRepository.observeTalks(id)` |
| `POST /v1/members/{id}/mentorship-requests` | `MemberRepository.requestMentorship(id)` |
| `GET /v1/me/network` | `ConnectionRepository.observeNetwork()` |
| `POST /v1/me/connections/{memberId}` | `ConnectionRepository.connect(memberId)` |

Payload changes (not endpoints):
- `Member` and `MemberSummary` gain `tags`: `[ { "id", "label" } ]`, server-defined and in display order. The app shows `label` and never switches on `id`.
- `Member` gains `acceptsMentees` (boolean; `false` when absent). The Mentor tag follows it.

Open for the backend: the mentorship request path. The Pending endpoint above is `POST /v1/members/{id}/mentorship-requests`, but the planned-areas table in `docs/api/contract.md` lists `POST /v1/mentorship/requests`. Confirm which one ships.
