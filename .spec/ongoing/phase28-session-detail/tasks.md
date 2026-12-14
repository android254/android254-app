# Phase 28: Tasks

Module names differ from paths: `core/ui` is `ui`, `core/testing` is `testing`, the events module is `events-impl`. Use `-p android --include-module=<name>`, not `-m`. On Windows the wrapper is `kotlin.bat`. Don't boot an emulator, run `./kotlin run` or use adb. Don't add comments or KDoc (see `.claude/rules/code-structure.md`), except `@property` lines for properties added to a class that already documents them. Copy uses the typographic apostrophe (’).

```
1. Contract, domain model and fixtures
   ├─> 2. Network DTOs ──┐
   ├─> 3. Local storage ─┴─> 4. Mapping in core/data
   ├─> 5. Supabase migration and functions          (needs Docker; independent of 2 to 13)
   └─> 7. Key and presentation logic
6. Saved sessions repository                         (independent)
7 + 6 ─> 8. ViewModel
            └─> 9. Screen: header, Loading, Error
                   └─> 10. Screen: content sections
                          └─> 11. Route, DI and opening from the agenda
                                 └─> 12. Opening from a member's talks
                                        └─> 13. Maestro flow and full checks   (after 4 too)
```

---

### Task 1: Contract, domain model and fixtures
**Serves:** R2, R7
**Files:** `docs/api/contract.md` (edit), `core/domain/src/events/models/SessionContentDomain.kt` (new), `core/domain/src/events/Session.kt` (edit), `core/domain/src/events/Speaker.kt` (edit), `core/domain/README.md` (edit), `core/testing/src/fixtures/EventFixtures.kt` (edit), `core/testing/test/fakes/FakeEventRepositoryTest.kt` (edit)
**Pattern:** `core/domain/src/people/Topic.kt`

- [x] In the contract's `Session` model, add `"topics": [ Topic ]`, `"takeaways": [ { "title", "description" } ]` and `"resources": [ { "kind", "url", "detail" } ]`, and `"tag": "Google Developer Expert"` to its speaker. State that each list may be empty and keeps server order; `description`, `url`, `detail` and `tag` are nullable; `kind` is `SLIDES`, `DEMO_REPO` or `RECORDING`; a `null` `url` means not ready; URLs are `https`. Update the "`Session` embeds" sentence and add a changelog entry dated with the day of the work.
- [x] In `SessionContentDomain.kt` (package `ke.kotlinke.android254.core.domain.events.models`), add `data class SessionTakeawayDomain(val title: String, val description: String?)`, `enum class SessionResourceKindDomain { Slides, DemoRepo, Recording }` and `data class SessionResourceDomain(val kind: SessionResourceKindDomain, val url: String?, val detail: String?)`. If detekt's `MatchingDeclarationName` complains, suppress it as `EventsKeys.kt` does.
- [x] Add to `Session`, as the last parameters: `topics: List<Topic> = emptyList()`, `takeaways: List<SessionTakeawayDomain> = emptyList()`, `resources: List<SessionResourceDomain> = emptyList()`. Add `tag: String? = null` as the last parameter of `Speaker`.
- [x] Update the `Session` and `Speaker` lines in `core/domain/README.md` and add a line per new type.
- [x] Fixtures: give `openingTalk` the topics compose and architecture, three takeaways (one without a description) and three resources (Slides ready with "PDF · 14 MB", DemoRepo ready with "android254/compose-previews", Recording with a null URL). Give `amina` the tag "Google Developer Expert". Change nothing else, since other tests compare these fixtures.
- [x] Test in `FakeEventRepositoryTest`: `observeSession(Fixtures.openingTalk.id)` emits a session with 2 topics, 3 takeaways and 2 resources whose `url` isn't null.
- [x] Check: `./kotlin test -p android --include-module=domain --include-module=testing --include-module=events-impl`
- [x] Commit: `feat(domain): add topics, takeaways and resources to sessions`

### Task 2: Network DTOs
**Serves:** R7
**Files:** `core/network/src/events/EventDtos.kt` (edit), `core/network/test/fixtures/EventFixtures.kt` (edit), `core/network/test/events/EventsApiContractTest.kt` (edit), `core/network/README.md` (edit)
**Pattern:** `SessionDto` and `SessionFormat` in `EventDtos.kt`

- [x] Add `@Serializable` `SessionTakeawayDto(title: String, description: String? = null)`, `enum class SessionResourceKindDto { SLIDES, DEMO_REPO, RECORDING }` and `SessionResourceDto(kind: SessionResourceKindDto, url: String? = null, detail: String? = null)`.
- [x] Add to `SessionDto`, last: `topics: List<TopicDto> = emptyList()`, `takeaways: List<SessionTakeawayDto> = emptyList()`, `resources: List<SessionResourceDto> = emptyList()`. `TopicDto` is in `core/network/src/people/ChapterTopicDtos.kt`. Add `tag: String? = null` last in `SpeakerDto`.
- [x] In the fixtures, add all the new fields to `SESSION_WITH_POLL_JSON` and `tag` to `SPEAKER_JSON`. Leave `SESSION_WITHOUT_POLL_JSON` without them, so it covers a server that doesn't send them yet.
- [x] Contract tests: the first session decodes every new field, including a resource with a null `url`; the second decodes to empty lists.
- [x] Update the README's event DTO lines.
- [x] Check: `./kotlin test -p android --include-module=network`
- [x] Commit: `feat(network): decode session topics, takeaways and resources`

### Task 3: Local storage
**Serves:** R7
**Files:** `core/local/src/events/SessionContentEntries.kt` (new), `core/local/src/events/SessionContentConverter.kt` (new), `core/local/src/events/SessionEntity.kt` (edit), `core/local/src/events/SpeakerEntity.kt` (edit), `core/local/src/database/Android254Database.kt` (edit), `core/local/test/events/SessionContentConverterTest.kt` (new), `core/local/test/events/SessionDaoTest.kt` (edit), `core/local/README.md` (edit)
**Pattern:** `core/local/src/events/MemberSummaryTagsConverter.kt`, `core/local/src/events/MemberSummaryTag.kt` and their test `core/local/test/events/MemberSummaryTagsConverterTest.kt`

Heavy task: dispatch the implementer on Sonnet.

- [x] In `SessionContentEntries.kt`, add `@Serializable` data classes `SessionTopicEntry(topicId, name, category: String?, description: String?)`, `SessionTakeawayEntry(title, description: String?)` and `SessionResourceEntry(kind: String, url: String?, detail: String?)`.
- [x] `SessionContentConverter` has a pair of `@TypeConverter` functions per list, encoding to JSON text. Text that can't be decoded reads as an empty list.
- [x] Add to `SessionEntity`, last: `topics`, `takeaways` and `resources` lists of those entries, each defaulting to `emptyList()`. Add `tag: String? = null` last in `SpeakerEntity`.
- [x] In `Android254Database`, register `SessionContentConverter` in `@TypeConverters` and raise `version` from 3 to 4. Destructive migration is already on, so write no migration.
- [x] Tests: each list round-trips in order, including quotes and a null field; malformed text gives an empty list; `SessionDao.upsertSession` then `observeSession` returns the same lists and the speaker's tag.
- [x] Update the README's `SessionEntity` and `SpeakerEntity` lines, add the new types, and correct the stale "version 1" on the `Android254Database` line to 4.
- [x] Check: `./kotlin test -p android --include-module=local`
- [x] Commit: `feat(local): store session topics, takeaways and resources`

### Task 4: Mapping in core/data
**Serves:** R7, R3
**Files:** `core/data/src/events/EventMappers.kt` (edit), `core/data/test/events/EventMappersTest.kt` (edit), `core/data/test/events/OfflineFirstEventRepositoryTest.kt` (edit)
**Pattern:** `SessionDto.toEntities()` and `SessionWithSpeakers.toDomain()` in `EventMappers.kt`

- [x] Map the three lists and the speaker's `tag` from DTO to entity and from entity to domain, keeping order. Store the resource kind as the domain enum's `name`, as `format` does. A topic's category goes through the existing `toTopicCategoryDomain()` in `PeopleMappers.kt`.
- [x] Tests in `EventMappersTest`: a `SessionDto` with every new field maps through the entity to the expected `Session`; one without them gives empty lists and a null tag.
- [x] Test in `OfflineFirstEventRepositoryTest`: after a successful `observeSession`, a second read with the API failing emits the cached session with its topics, takeaways and resources, and no failure.
- [x] Check: `./kotlin test -p android --include-module=data`
- [x] Commit: `feat(data): map session topics, takeaways and resources`

### Task 5: Supabase migration and functions
**Serves:** R7
**Files:** `backend/supabase/migrations/<timestamp>_session_content.sql` (new, made with `supabase migration new session_content`), `backend/supabase/functions/_shared/events.ts` (edit), `backend/supabase/seed.sql` (edit), `backend/supabase/tests/events_test.sql` (edit), `backend/scripts/smoke.sh` (edit), `backend/README.md` (edit)
**Pattern:** `session_speakers` in `backend/supabase/migrations/20261122150000_events.sql`, with its policy, revoke and grant

Needs Docker and the Supabase CLI. Read `backend/README.md` → "Making a change" first. If the local stack can't run, report BLOCKED and change nothing. Don't push to production.

- [ ] Migration: add `speakers.tag text`. Create `session_topics (session_id, topic_id, position)` with primary key (`session_id`, `topic_id`); `session_takeaways (session_id, position, title, description)` with primary key (`session_id`, `position`); `session_resources (session_id, kind, url, detail, position)` with primary key (`session_id`, `kind`), `kind` in (`SLIDES`, `DEMO_REPO`, `RECORDING`) and `url` null or starting with `https://`. Every `session_id` and `topic_id` cascades on delete.
- [ ] For each new table: enable RLS, add a "… are public" select policy for `anon` and `authenticated`, revoke all from both roles, then grant only `select`.
- [ ] In `events.ts`, add the three relations and the speaker's `tag` to `sessionColumns` and `SessionRow`, and return `topics` (`id`, `name`, `category`, `description`), `takeaways`, `resources` and `tag` from `sessionJson`. Sort by `position`. Both session endpoints share this function.
- [ ] Seed `ses_next_opening` with 2 topics, 3 takeaways and 3 resources (the recording with a null `url`), and give `spk_wanjiru` a tag. Use topic IDs that exist in `20261122120100_people_reference_data.sql`.
- [ ] pgTAP tests, raising `plan(...)` to match: `anon` can read each new table; `anon` and a member can't insert into them; an `http://` resource URL is rejected.
- [ ] Smoke: `GET /sessions/ses_next_opening` returns 2 topics, 3 takeaways and 3 resources in order, with a null `url` on the recording; `ses_next_break` returns three empty lists.
- [ ] Add the tables and what the session endpoints return to `backend/README.md`.
- [ ] Check, from `backend/`: `supabase db reset`, `supabase test db`, then `scripts/smoke.sh` with `supabase functions serve` running
- [ ] Commit: `feat(backend): serve session topics, takeaways and resources`

### Task 6: Saved sessions repository
**Serves:** R4
**Files:** `core/domain/src/events/SavedSessionRepository.kt` (new), `core/local/src/preferences/AppPreferences.kt` (edit), `core/local/test/preferences/AppPreferencesTest.kt` (edit), `core/data/src/events/SavedSessionRepositoryImpl.kt` (new), `core/data/src/di/DataModule.kt` (edit), `core/data/src/auth/ViewerDataCleaner.kt` (edit), `core/data/test/events/SavedSessionRepositoryImplTest.kt` (new), `core/data/test/auth/ViewerDataCleanerImplTest.kt` (edit), `core/testing/src/fakes/FakeSavedSessionRepository.kt` (new), `core/testing/test/fakes/FakeSavedSessionRepositoryTest.kt` (new), `core/domain/README.md`, `core/local/README.md`, `core/data/README.md`, `core/testing/README.md` (edit)
**Pattern:** `core/domain/src/onboarding/OnboardingRepository.kt`, `core/data/src/onboarding/OnboardingRepositoryImpl.kt` and `core/testing/src/fakes/FakeOnboardingRepository.kt`

Heavy task: dispatch the implementer on Sonnet.

- [x] `interface SavedSessionRepository { val savedSessionIds: Flow<Set<SessionId>>; suspend fun setSaved(id: SessionId, saved: Boolean): DomainResult<Boolean> }`. `setSaved` returns `Success(true)` when stored.
- [x] `AppPreferences`: add `savedSessionIds: Flow<Set<String>>` (empty by default) on a `stringSetPreferencesKey`, `setSessionSaved(id: String, saved: Boolean)`, which changes the set inside one `edit`, and `clearSavedSessions()`.
- [x] `internal class SavedSessionRepositoryImpl(appPreferences)`: a DataStore `IOException` from the write returns `Failure(DomainError.Unknown(...))`; `CancellationException` isn't caught. Bind it in `dataModule` with `singleOf(::SavedSessionRepositoryImpl) { bind<SavedSessionRepository>() }`. It has no network, so demo mode uses it too and `shared` needs no binding.
- [x] `ViewerDataCleanerImpl` takes `AppPreferences` and calls `clearSavedSessions()` after the transaction. Update its constructor call in the test.
- [x] `FakeSavedSessionRepository(saved: Set<SessionId> = emptySet(), conditions: FakeConditions = FakeConditions())` keeps the set in a `MutableStateFlow`, and `setSaved` runs inside `conditions.call`.
- [x] Tests: saving then removing changes what `savedSessionIds` emits, in preferences, the real repository and the fake; a new `AppPreferences` over the same store still reads the saved ID; `clear()` on the cleaner empties the set but keeps the theme; the fake's `writeFailure` returns the failure and leaves the set alone.
- [x] Add a line per new declaration to the four READMEs.
- [x] Check: `./kotlin test -p android --include-module=domain --include-module=local --include-module=data --include-module=testing --include-module=shared`
- [x] Commit: `feat(events): save sessions on the device`

### Task 7: Key and presentation logic
**Serves:** R1, R2, R5, R6
**Files:** `feature/events/events-api/src/EventsKeys.kt` (edit), `shared/src/navigation/AppKeys.kt` (edit), `shared/test/navigation/AppKeysTest.kt` (edit), `feature/events/events-impl/src/session/SessionDetailPresentation.kt` (new), `feature/events/events-impl/test/session/SessionDetailPresentationTest.kt` (new)
**Pattern:** `EventDetailKey` in `EventsKeys.kt`; `feature/events/events-impl/src/detail/EventDetailPresentation.kt` and its test

- [x] Add `@Serializable data class SessionDetailKey(val sessionId: String) : NavKey` and register it in `eventsKeyRegistration`. In `screenName`, map it to `"SessionDetail"`. Add it to both the round-trip and the name cases in `AppKeysTest`.
- [x] `internal enum class SessionBadge { Cancelled, Upcoming, Live, Ended }` and `internal fun sessionBadge(phase: Phase, eventCancelled: Boolean): SessionBadge`. Cancelled wins; `Phase.Cancelled` also gives `Cancelled`.
- [x] `internal fun sessionNumber(id: SessionId, sessions: List<Session>): Int?`: the 1-based place by `startsAt`, then ID, among sessions whose format isn't `Break`; null when it's a break or isn't in the list.
- [x] `internal fun sessionTimeRange(startsAt: Instant, endsAt: Instant): String`: "9:45 – 10:30 AM EAT" when both share AM or PM, otherwise "11:45 AM – 12:30 PM EAT". Build on `formatEatTime` in `EventDates.kt`.
- [x] `internal fun readyCount(resources: List<SessionResourceDomain>): Int`: how many have a non-blank `url`.
- [x] `internal fun sessionShareText(session: Session): String`: "<title> · Sat, 23 Jan 2027, 9:15 AM EAT · Hall A · Android254", without the room part when it's null or blank.
- [x] Tests for each function (assert returned values), including a break between two talks, a range across noon, and no room.
- [x] Check: `./kotlin test -p android --include-module=events-impl --include-module=shared`
- [x] Commit: `feat(events): add the session detail key and presentation rules`

### Task 8: ViewModel
**Serves:** R1, R2, R3, R4, R5
**Files:** `feature/events/events-impl/src/session/viewmodel/SessionDetailUiState.kt` (new), `feature/events/events-impl/src/session/viewmodel/SessionDetailViewModel.kt` (new), `feature/events/events-impl/test/session/viewmodel/SessionDetailViewModelTest.kt` (new)
**Pattern:** `feature/events/events-impl/src/detail/viewmodel/EventDetailUiState.kt`, `EventDetailViewModel.kt` and `feature/events/events-impl/test/detail/viewmodel/EventDetailViewModelTest.kt`

Heavy task: dispatch the implementer on Sonnet.

- [ ] `sealed interface SessionDetailUiState`: `Loading`, `Error` and `Content(session: Session, phase: Phase, number: Int? = null, eventCancelled: Boolean = false, saved: Boolean = false)`.
- [ ] `SessionDetailEvent`: `Retry`, `SaveToggled`, `ShareClicked`, `SpeakerClicked(memberId: MemberId)`, `ResourceClicked(url: String)`. `SessionDetailEffect`: `OpenMember(memberId: MemberId)`, `OpenLink(url: String)`, `SaveFailed`.
- [ ] `SessionDetailViewModel(eventRepository, savedSessionRepository, shareService, clock: Clock, sessionId: SessionId)` extends `Android254ViewModel`. It collects `observeSession`, and once the event ID is known, `observeSessions` for `number` and `observeEvent` for `eventCancelled`. A failure of those two changes nothing.
- [ ] `Failure(NotFound)` always gives `Error`. Any other failure gives `Error` only when there is no content. `Retry` shows `Loading` when there is no content and reads the session again.
- [ ] `phase` comes from `sessionPhase(session, clock.now())`. While `Upcoming`, wait until `startsAt`; while `Live`, until `endsAt`; then work it out again. Restart the wait when the session changes.
- [ ] `SaveToggled` calls `setSaved` with the opposite of the current state, and a failure sends `SaveFailed`. `saved` follows `savedSessionIds`. `ShareClicked` passes `sessionShareText` to `ShareService.shareText`. The two click events send their effects.
- [ ] Tests on fakes, with a `Clock` that reads `testScheduler.currentTime` plus a start instant (assert state and effects): content for `Fixtures.openingTalk` with number 1; number 2 for `Fixtures.testingPanel`; Upcoming turns Live, then Ended, as time advances; an unknown ID gives `Error`; a read failure gives `Error`, and `Retry` after it clears gives `Content`; a session of a cancelled event has `eventCancelled`; saving toggles `saved` both ways; a failed save keeps `saved` and sends `SaveFailed`; the shared text; both click effects.
- [ ] Check: `./kotlin test -p android --include-module=events-impl`
- [ ] Commit: `feat(events): add the session detail ViewModel`

### Task 9: Screen: header, Loading and Error
**Serves:** R1, R3, R4, NF1, NF2
**Files:** `feature/events/events-impl/src/session/SessionDetailContent.kt` (new), `feature/events/events-impl/src/session/SessionDetailHeader.kt` (new), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/people/people-impl/src/profile/MemberProfileContent.kt` for the scaffold, top bar actions and states; `TalkDetailsLoaded` in `feature/talks/talks-impl/src/details/TalkDetailsContent.kt` for the header and topic chips

Read `core/ui/README.md` first and use its components. Figma: Live `130:2728`, Upcoming `130:8769`, Dark `130:8974`, Loading `130:9015`, Error `130:9095`, 200% `188:6105`.

- [ ] Add `session_detail_` strings with their `SessionDetail…` accessors: title "Session", share "Share session", save "Save session", saved "Remove saved session", badge texts "Starts %1$s", "Live now" and "Ended", number "Session %1$d", minutes "%1$d min", error title "Couldn’t load this session", error body "Check your connection and try again.", "Try again", and "Loading session" for TalkBack. Reuse `EventDetailEventCancelled`.
- [ ] `SessionDetailContent(state, onEvent, onBack, modifier)`: `Android254Scaffold` with `TopBar`. Share and the bookmark show only for `Content`. The bookmark is a Standard `IconButton` with `selected = saved` and the `Bookmark` or `BookmarkFilled` icon.
- [ ] `SessionDetailHeader(session, phase, number, eventCancelled)`: a `StatusBadge` with `showIcon = true` in the tones of R1, with " · <room>" appended when there is one; the meta line in `monoTypography.meta`, uppercase, in `primary`, wrapping at large fonts; the title in `headlineSmall` as a heading; then topics as Neutral `StatusBadge`s in a `FlowRow`, left out when empty.
- [ ] `Loading`: `Skeleton`s in one bordered card (three lines, three circles, a pill) and then three `SkeletonListItem`s, with the loading label for TalkBack. `Error`: a `StateMessage(StateMessageType.Error)` centred in the space, whose action sends `Retry`.
- [ ] Previews at the bottom of each file with `@PreviewParameter`: `ScreenPreviewWrapper` with `@Android254ScreenPreviews` for Upcoming, Live, Ended, cancelled, saved, Loading and Error; `ComponentPreviewWrapper` with `@Android254ComponentPreviews` for the header, including one with no room, number or topics.
- [ ] Check: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`; compare the previews with the Figma frames
- [ ] Commit: `feat(events): build the session detail header and states`

### Task 10: Screen: content sections
**Serves:** R2, NF1, NF2
**Files:** `feature/events/events-impl/src/session/SessionDetailSections.kt` (new), `feature/events/events-impl/src/session/SessionDetailContent.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** the Resources block in `TalkDetailsLoaded`, `feature/talks/talks-impl/src/details/TalkDetailsContent.kt`

Figma: Live full scroll `130:2969`. Leave out its checked-in note, the "Notifying you" button and the live poll.

- [ ] Add strings with accessors: "Speaker", "Speakers", "About this session", "You’ll learn", "1 takeaway", "%1$d takeaways", "Resources", "%1$d of %2$d ready", "Slides", "Demo repo", "Recording", "Ready about 48 hours after the meetup", "Not ready yet".
- [ ] `SpeakersSection(speakers, onSpeakerClick: (MemberId) -> Unit)`: a `SectionHeader`, then per speaker a `ListItem` with an `Avatar`, `tag` uppercased as the overline, the name, and `speakerSubtitle(speaker)`, then the bio in `bodyMedium`. With a `memberId`, the row has a `ChevronRight` and an `onClick`; otherwise neither.
- [ ] `AboutSection(description)`, `TakeawaysSection(takeaways)` (rows with `ListItemIcon(Android254Icons.Check)`) and `ResourcesSection(resources, onResourceClick: (String) -> Unit)`. Overlines are uppercase. Icons are `Article` for slides, `Code` for the demo repo and `PlayCircle` for the recording. A resource with no `url` has no chevron or `onClick` and shows its not-ready text; a ready one shows `detail` when there is one.
- [ ] Add the sections to `SessionDetailContent` in that order, `sectionGap` apart, in one vertical scroll with the header. Skip a section whose list is empty or whose description is blank. Speaker and resource taps send `SpeakerClicked` and `ResourceClicked`.
- [ ] Previews for each section (two speakers, one of them a member; a single takeaway; no resource ready), and screen previews for the full Live session and for a session with only a title and description.
- [ ] Check: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`; compare the previews with `130:2969`
- [ ] Commit: `feat(events): show speakers, takeaways and resources on session detail`

### Task 11: Route, DI and opening from the agenda
**Serves:** R2, R4, R6
**Files:** `feature/events/events-impl/src/session/SessionDetailRoute.kt` (new), `feature/events/events-impl/src/EventsModule.kt` (edit), `feature/events/events-impl/module.yaml` (edit), `feature/events/events-impl/src/detail/EventDetailContent.kt` (edit), `feature/events/events-impl/src/detail/EventDetailRoute.kt` (edit), `shared/test/AppModuleTest.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `feature/people/people-impl/src/profile/MemberProfileRoute.kt`

- [ ] `SessionDetailRoute(sessionId: String)`: get the ViewModel with `koinViewModel(key = sessionId) { parametersOf(SessionId(sessionId)) }`. Handle effects in `CollectEffects`: `OpenMember` pushes `MemberProfileKey(memberId.value)`; `OpenLink` opens the URL with `LocalUriHandler`, showing an Error toast "Couldn’t open the link." if it throws, as `MemberProfileRoute` does; `SaveFailed` shows an Error toast "Couldn’t save this session. Try again.".
- [ ] In `eventsModule`, add `navigation<SessionDetailKey> { key -> SessionDetailRoute(key.sessionId) }` and the ViewModel in the same `viewModel { params -> … }` form as `EventDetailViewModel`. Add `//feature/people/people-api` to the dependencies.
- [ ] `EventDetailContent` takes `onSessionClick: (SessionId) -> Unit` and passes it to `EventAgendaCard`. The whole card is one button, clipped to the card shape, except for a `Break`, which isn't clickable and has no "Talk details" row. `EventDetailRoute` pushes `SessionDetailKey(id.value)`.
- [ ] In `AppModuleTest`, raise the expected `EntryInstaller` count from 15 to 16. Beside the existing provider assertions, test that the entry provider resolves `SessionDetailKey("session-1")` with a `contentKey` different from `EventDetailKey("session-1")`.
- [ ] Check: `./kotlin test -p android --include-module=events-impl --include-module=shared`; `./kotlin build -m androidApp -p android`
- [ ] Commit: `feat(events): open session detail from the agenda`

### Task 12: Opening from a member's talks
**Serves:** R6
**Files:** `feature/people/people-impl/module.yaml` (edit), `feature/people/people-impl/src/profile/MemberProfileUiState.kt` (edit), `feature/people/people-impl/src/profile/MemberProfileViewModel.kt` (edit), `feature/people/people-impl/src/profile/MemberProfileSections.kt` (edit), `feature/people/people-impl/src/profile/MemberProfileContent.kt` (edit), `feature/people/people-impl/src/profile/MemberProfileRoute.kt` (edit), `feature/people/people-impl/test/profile/MemberProfileViewModelTest.kt` (edit)
**Pattern:** how `MemberProfileEffect.OpenUrl` goes from event to Route

- [ ] Add `sessionId: SessionId` to `TalkModel` as its first parameter, filled from `MemberTalk.sessionId`. Update the previews and tests that build one.
- [ ] Add `MemberProfileEvent.TalkClicked(sessionId: SessionId)` and `MemberProfileEffect.OpenSession(sessionId: SessionId)`. The ViewModel turns one into the other, and the Route pushes `SessionDetailKey(sessionId.value)`. Add `//feature/events/events-api` to the dependencies.
- [ ] `TalksSection` takes `onTalkClick: (SessionId) -> Unit`, and its rows get an `onClick` and a `ChevronRight`. Correct its KDoc, which says rows don't navigate.
- [ ] Test: `TalkClicked` sends `OpenSession` with the same ID.
- [ ] Check: `./kotlin test -p android --include-module=people-impl`; `./kotlin build -m androidApp -p android`
- [ ] Commit: `feat(people): open a session from a member's talks`

### Task 13: Maestro flow and full checks
**Serves:** R6, NF1, NF3
**Files:** `.maestro/flows/session-detail.yaml` (new), `docs/screenshots.md` (edit)
**Pattern:** `.maestro/flows/event-detail.yaml`
**Skill:** `device-screenshots` (for the flow's conventions; a person runs it on a phone)

- [ ] The flow opens the seeded January meetup as `event-detail.yaml` does, scrolls to "Compose previews that earn their place", opens it and asserts "Session" and "About this session". It takes `01-session-top`, scrolls to "Resources" for `02-session-resources`, taps "Save session" and asserts "Remove saved session", then goes back and asserts "Event details".
- [ ] Add `session-detail` to the flow list in `docs/screenshots.md`.
- [ ] List these for a person in the walkthrough's "How to verify": run `session-detail` and `event-detail` on a real phone in light and dark; capture Live by setting the phone's date to 23 Jan 2027, 9:20 AM EAT; open a speaker's profile from a session at phone width and at 600dp or wider, because `MemberProfileKey` is a detail pane opened here outside the People list.
- [ ] Check: `./kotlin test -p android`; `./kotlin build -m androidApp -p android`; `scripts/lint.sh --format`, then `scripts/lint.sh`
- [ ] Commit: `test(events): add the session detail screenshot flow`
