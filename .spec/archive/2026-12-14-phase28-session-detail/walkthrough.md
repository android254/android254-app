# Phase 28: Walkthrough

## Summary

- Sessions can now carry topics, takeaways and resources, and speakers a tag, in the API contract and all through the app's data layers, so a session that was loaded once still has them offline.
- Tapping a session on a meetup's agenda opens its own screen, with its time, room, topics, speakers, takeaways and resources. Breaks don't open.
- Tapping a talk on a member's profile opens its session.
- Members and guests can save a session on the device and share it as text. Signing out clears them.

## Needs your decision

1. The demo session's slides and demo repo links (`slides.example.com/compose-previews.pdf`, `github.com/android254/compose-previews`) are placeholders, so opening them in demo mode leads nowhere useful.
   Suggested: keep them, since they're demo data only.
2. Nobody has compared the session screen with Figma. Its spacing, the sizes of the loading placeholders and how far a speaker's bio is indented (it starts at the screen margin, not under the name) are guesses.
   Suggested: compare the previews with the frames listed under "Test it yourself". This is still open after the merge.
3. The Supabase task (5) isn't done, because Docker and the Supabase CLI aren't on this machine. Until it's merged and deployed, real sessions show no topics, takeaways, resources or speaker tag; the screen leaves those parts out.
   Carried over: do it on a machine with Docker, under its own issue, since #96 closes with the PR.

## Deviations from spec

None

## Test it yourself

Steps 1 to 3 are previews in the IDE. The rest need a phone with a debug build in demo mode.

1. Open the previews in `SessionDetailContent.kt` and compare them with Figma: Live `130:2728`, Upcoming `130:8769`, dark `130:8974`, Loading `130:9015` and Error `130:9095`. Expected: they match, with Share and the bookmark missing from Loading and Error.
2. Open the previews in `SessionDetailHeader.kt` and compare the 200% font one with `188:6105`. Expected: the meta line and topic chips wrap and nothing is cut off.
3. In `SessionDetailContent.kt`, compare the full Live preview with `130:2969`. Expected: speakers, about, takeaways and resources in that order. The checked-in note, the "Notifying you" button and the live poll are left out on purpose.
4. Open the January meetup and tap a session on its agenda, then try Share, the bookmark, a ready resource and back. Expected: the session opens, the bookmark stays filled after leaving and returning, and the tea break can't be tapped. With TalkBack on, the tea break isn't read as a button.
5. Open a member's profile that lists talks and tap one. Expected: its session opens, and back returns to the profile.
6. Run `scripts/screenshots.sh -d <serial> --flow session-detail`, then the same with `--flow event-detail`. `session-detail` at font 1.0 has already passed, so add `--font 2.0` to fill only its gaps. This clears the app's data on the phone. Expected: both pass, with the shots `01-session-top` and `02-session-resources`.
7. Set the phone's date to 23 Jan 2027, 9:20 AM EAT, and open the opening talk. Expected: the badge reads "Live now · Hall A". Set the date back afterwards.
8. Open a speaker's profile from a session, on a phone and at 600dp or wider. Expected: the profile opens and back returns to the session. The wide layout is the one to watch, because the profile is a detail pane opened outside the People list.

## Evidence

Full check: `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh`, all passing at task 13.

| Area | Where | What it covers |
|---|---|---|
| API replies | `core/network` `EventsApiContractTest` | Sessions decode topics, takeaways, resources and the speaker tag, and read as empty when the server doesn't send them |
| On-device storage | `core/local` `SessionContentConverterTest`, `SessionDaoTest` | The lists and speaker tag are stored and read back in order; malformed text reads as empty |
| Repository | `core/data` `EventMappersTest`, `OfflineFirstEventRepositoryTest` | Every new field maps from the API to storage to the model; a cached session keeps them when the API fails |
| Saved sessions | `core/local` `AppPreferencesTest`, `core/data` `SavedSessionRepositoryImplTest` and `ViewerDataCleanerImplTest`, `core/testing` `FakeSavedSessionRepositoryTest` | Saving and removing, surviving a restart, and clearing on sign-out while the theme stays. The path where the device can't write isn't tested |
| Session rules | `events-impl` `SessionDetailPresentationTest`, `shared` `AppKeysTest` | The badge, time range (also across noon), session number (skipping breaks), ready resources and share text; the screen's key is registered and named |
| Screen behaviour | `events-impl` `SessionDetailViewModelTest` | Loading, error and retry, the badge changing as time passes, cancelled events, saving and a failed save, sharing, and opening speakers and resources. Not tested: the badge timer restarting when a session's times change, and a session that disappears after it was shown |
| Navigation | `shared` `AppModuleTest` | The session screen's key resolves to its own entry. Breaks not being tappable has no test |
| Member profile | `people-impl` `MemberProfileViewModelTest` | Tapping a talk opens the session with the same ID |
| Demo data | `core/testing` `FakeEventRepositoryTest` | The opening talk has 2 topics, 3 takeaways and 2 ready resources |

On a real phone (CPH2363, demo mode, 2026-12-14):

- The `session-detail` flow passed at font 1.0 in light and dark. It opened the session from the January meetup's agenda, reached its resources, saved it and went back. Both runs used the old 20-second scroll limits.
- `session-detail` at font 2.0 in light, and `event-detail` at font 1.0 in light, ran out of time while scrolling on this slow phone. The scroll limits in both flows are now 90 seconds, but no run has finished with them. `event-detail` has no pass on this branch.
- The maintainer took the event agenda at normal size, and the session screen at the phone's largest text size, by hand in light and dark. Text wraps and nothing is cut off.
- Not tried: Share, the resource links, the Live badge, the talks on a profile, TalkBack and the wide layout.

---

*Below this line is for agents.*

## Current state

- Shipped: 12 of 13 tasks, merged in PR #212 (`Closes #96`). Archived without a recorded review.
- Carried over:
  - Task 5: Supabase tables, functions, seed and tests for session topics, takeaways, resources and the speaker tag. It needs Docker and the Supabase CLI. Until it's deployed, real sessions show none of them.
  - Run `session-detail` at font 2.0 and all of `event-detail` on a real phone, with the 90-second scroll limits.
  - On a phone, try Share, the resource links, the Live badge, a profile's talks, TalkBack and the wide layout. Build and test on iOS.
- Deferred: the live poll, the checked-in note, recording notifications, panel session variants, a list of saved sessions and syncing them, deep links to a session, and working bookmark and Share icons on event detail and its agenda cards.
- Open: the screen hasn't been compared with Figma, and the demo resource links are placeholders.
- Known issues: none in the code. A slow phone can time out the Maestro flows.

## Changes by task

### Task 1: Contract, domain model and fixtures
- `docs/api/contract.md`: `Session` gains `topics`, `takeaways` and `resources`, and its speakers a nullable `tag`, with a changelog entry.
- `core/domain`: `SessionContentDomain.kt` holds the takeaway, resource and resource kind types. `Session` and `Speaker` take the new fields last, with defaults.
- `core/testing`: the opening talk and Amina carry the new data.

### Task 2: Network DTOs
- `core/network` `EventDtos.kt`: `SessionTakeawayDto`, `SessionResourceDto` and its kind enum. `SessionDto` gains the three lists and `SpeakerDto` the `tag`, all with defaults.
- The contract fixture without a poll leaves the new fields out, so it covers a server that doesn't send them yet.

### Task 3: Local storage
- `core/local`: `SessionContentEntries.kt` and `SessionContentConverter.kt` store the three lists as JSON text on `SessionEntity`. `SpeakerEntity` gains `tag`.
- Database version 3 to 4 with no migration, since destructive migration is on. The README's stale version is corrected.
- Implemented on Sonnet from the start (heavy task).

### Task 4: Mapping in core/data
- `core/data` `EventMappers.kt`: maps the three lists and the speaker's tag from DTO to entity to domain, keeping order. The resource kind is stored as the domain enum's name.
- The first implementer hit its turn limit. Escalated to Sonnet, which checked the work and kept it unchanged.

### Task 6: Saved sessions repository
- `SavedSessionRepository` in `core/domain`, with its implementation over `AppPreferences` in `core/data` and a fake in `core/testing`. `ViewerDataCleanerImpl` clears the saved sessions after its transaction.
- `core/data/module.yaml` (not in the task's files): `okio` moves from test to main dependencies, because DataStore's write errors are `okio.IOException`. The reviewer agreed.
- The preference key `saved_session_ids` is now stored on devices, so renaming it later would lose saved sessions.
- Implemented on Sonnet from the start (heavy task).

### Task 7: Key and presentation logic
- `SessionDetailKey` in `events-api`, registered and mapped to the screen name "SessionDetail". It has no screen until task 11.
- `events-impl` `session/SessionDetailPresentation.kt`: the rules for the badge, number, time range, ready count and share text. It suppresses detekt's `MatchingDeclarationName`, as `EventsKeys.kt` does, because detekt flagged the file name.
- Implemented on Sonnet from the start (six or more tests).

### Task 8: ViewModel
- `events-impl` `session/viewmodel/`: `SessionDetailUiState.kt` and `SessionDetailViewModel.kt`. One `publish()` rebuilds `Content` from separate flows for the session, its event's sessions, the cancelled flag and the saved state.
- Reviewer note: the event's sessions and cancelled flag aren't reset if the session moves to another event. It's harmless while the session ID is fixed per ViewModel.
- Reviewer note: no test for the timer restarting on a changed session, repeated retries leaving one collector, or NotFound after content. The reviewer read the code for these and found it right.
- Implemented on Sonnet from the start (heavy task).

### Task 9: Screen: header, Loading and Error
- `events-impl` `session/`: `SessionDetailContent.kt` (scaffold, top bar, Loading, Error) and `SessionDetailHeader.kt`, with previews. `core/ui` gains 13 `session_detail_` strings and no new component.
- One fix round: the Error message wasn't centred, so it now sits in a centred `Box`.
- Reviewer note: the Error message doesn't pass a `Warning` icon, which Home's error does. Not blocking.
- Implemented on Sonnet from the start.

### Task 10: Screen: content sections
- `events-impl` `session/SessionDetailSections.kt`: speakers, about, takeaways and resources, with previews. `core/ui` gains 13 more `session_detail_` strings and no component.
- The horizontal margin moved from the column in `SessionDetailContent.kt` onto the header and sections, so list rows run the full width.
- Implemented on Sonnet from the start.

### Task 11: Route, DI and opening from the agenda
- `events-impl`: `session/SessionDetailRoute.kt`, its entry and ViewModel in `EventsModule.kt`, and a dependency on `people-api` for opening a speaker's profile. `EventAgendaCard` is one button that pushes `SessionDetailKey`.
- `core/ui` gains two toast strings, for a link that won't open and a failed save.
- One fix round: a Break was still announced as a disabled button, so the clip and click now apply only to other sessions.
- Implemented on Sonnet from the start.

### Task 12: Opening from a member's talks
- `people-impl`: `TalkModel` carries the session ID, and a talk row goes through `TalkClicked` and `OpenSession` to push `SessionDetailKey`. Depends on `events-api`, with no cycle.
- Implemented on Sonnet from the start.

### Task 13: Maestro flow and full checks
- `.maestro/flows/session-detail.yaml` and its entry in `docs/screenshots.md`. The reviewer checked its selectors against the app's strings.
- `event-detail.yaml` and `people.yaml` were read and shouldn't be affected.
- Reviewer note: at 200% font, "About this session" might start below the fold, so that wait may need to become a scroll.
