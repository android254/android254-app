# Phase 18: Remaining repositories

## Goal

Give the seven repositories that are still fake-only a real implementation in `core/data`: members, chapters, topics, jobs, connections, talk submissions and notifications (#57, the last open `core/data` sub-issue of epic #55). Feature work starts on 23 Nov, and every feature's definition of done asks for the real API to be switched on or listed as pending. Each switch must then be one line.

## What This Phase Delivers

- Two domain changes: `Member.homeChapter` becomes nullable, so a new member can be read before onboarding sets a chapter, and `TalkSubmission` gains a `sync` status (Synced, Pending, Failed).
- A contract change: a featured job's `placement` carries the full `sponsor` object, not only `sponsorId`.
- Room tables and DAOs in `core/local` for people, chapters and topics, jobs and saved jobs, connections and the viewer's code, notifications, and talk submissions, plus one shared remote-keys table for cursor-paged lists.
- Shared `core/data` helpers: cache-then-fetch for single reads, a network `PagingSource` for searches, and a cursor `RemoteMediator`.
- Seven real repositories, each bound by its concrete class in `dataModule`:
  - `OfflineFirstMemberRepository`
  - `OfflineFirstChapterRepository`
  - `OfflineFirstTopicRepository`
  - `OfflineFirstJobRepository`
  - `OfflineFirstConnectionRepository`
  - `OfflineFirstTalkSubmissionRepository`
  - `OfflineFirstNotificationRepository`
- Talk drafts, submit and panel invites work offline: they are stored at once, shown as pending, and re-sent by `ResendWorker`.
- Repository tests on emissions and writes for every repository (#57's acceptance criterion).

## Out of Scope

- **Switching `shared` to the real repositories.** `repositoryModule` keeps every fake. Each feature phase switches its own repositories once the backend serves the endpoint, together with a real `BackendConfig.BASE_URL`.
- **A real `AuthRepository`**, and clearing personal tables on sign-out. That belongs to the Onboarding + sign-in phase. This phase's DAOs expose the clear functions that phase will call.
- **Background sync (`Syncable`) for the new repositories.** They refresh when a read is collected. Adding them to `SyncWorker`'s list waits until they go real (see design).
- **An offline queue for connect by code.** It stays an online write. The Quick connect phase decides what "member found" shows before a queued connect returns the member.
- **Caching search results.** Job search and member search page straight from the network.
- **How pending and failed talk writes look on screen.** That's the Call for Speakers phase; this phase only exposes `sync`.
- **`core/platform`** (#60–#62), and iOS builds and tests (deferred, Xcode uninstalled).

## Success Criteria

- `./kotlin test -m domain`, `-m network`, `-m local`, `-m data`, `-m testing` and `-m shared` pass, and `scripts/lint.sh` is clean.
- Each of the seven repositories has a test class asserting its emission order (cache first, then fresh), its failures and its writes against an in-memory database and hand-written API fakes.
- A talk draft saved, submitted and given a panel invite while the API fake is offline returns `Success` with `sync = Pending`. After the fake comes back, `ResendRunner.resendAll()` leaves it `Synced` and submitted.
- `dataModule` resolves all seven new classes in a Koin test, and `repositoryModule` still binds every fake.
- `scripts/coverage.sh` stays at or above 82%.

## Related Docs

- Requirements: `docs/requirements.md`, `core/data` and `core/local` sections.
- Architecture: `docs/architecture.md`, Decisions (data layer, write strategies, sync).
- Contract: `docs/api/contract.md`, People and topics, Community, Talks and notifications.
- Preferences: `docs/preferences.md`, Testing and Dependency injection.
- Previous data phases: `.spec/archive/2026-11-04-phase15-core-data/`, `.spec/archive/2026-11-04-phase16-workmanager/`.
