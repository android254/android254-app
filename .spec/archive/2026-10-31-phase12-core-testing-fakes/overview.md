# Phase 12: core/testing and fake repositories

## Goal

Give every feature a working data layer before the real API exists. This phase adds a `core/testing` module with fixture data and an in-memory fake for each of the 11 `core/domain` repositories, and binds them in `shared` so the app runs on fakes by default. It finishes Track C item 6 of the roadmap (issue #39) and so closes the platform track that features build on from 23 Nov.

## What This Phase Delivers

- A `core/testing` KMP module (android, iosArm64, iosSimulatorArm64) that depends only on `core/domain`, coroutines and paging, so tests, previews and the app can all use it.
- Hand-written fixtures in the README's voice: chapters, topics, members, venues, speakers, sponsors, events, sessions, tickets, jobs, connections, talk submissions and notifications. They cover the states screens need, such as few seats left, full, online, cancelled, past, featured job, closed job, draft talk, and read and unread notifications.
- A `FakeSession` holding the current `AuthState`, shared by every fake so guest and signed-out rules behave as the repository KDoc says.
- In-memory fakes for `AuthRepository`, `MemberRepository`, `ChapterRepository`, `TopicRepository`, `EventRepository`, `RsvpRepository`, `CheckInRepository`, `JobRepository`, `ConnectionRepository`, `TalkSubmissionRepository` and `NotificationRepository`. Writes update state and the read flows emit again. Each fake has tests.
- `shared/src/di/RepositoryModule.kt` with one Koin binding per repository, all fakes. Moving a repository to its real implementation means changing that one line.
- `core/testing/README.md` and updated `docs/architecture.md`.

## Out of Scope

- Configurable latency and failure injection, plus cross-repository realism (e.g. an RSVP changing an event's going count or moving to the waitlist). The roadmap gives these to the Phase 2 data-layer sprint (Track C, "Fakes in `core/testing` are completed").
- Real repositories, `core/data`, `core/network`, `core/local`.
- Exact Figma copy in the fixtures. Feature phases match it where a screen needs it.
- Moving `RecordingAnalytics` out of `shared/test` (phase 10 decision: move it when the first feature phase needs it).
- Any UI. No screen consumes the fakes yet.
- iOS builds and tests (Xcode uninstalled; deferred and logged).

## Success Criteria

- `./kotlin test -m testing -p android` passes, covering fixtures and every fake.
- `./kotlin test -m shared -p android` passes, including a test that resolves all 11 repositories from `appModule` and gets the fake for each one.
- `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.
- `core/testing` has no Koin, Compose or test-framework dependency in `dependencies:`.

## Related Docs

- Roadmap: `docs/roadmap.md` → Track C item 6, Phase 2 Track C (what's left for later), Module layout (dependency rules).
- Repository contracts: `docs/requirements.md` → Domain → Repositories, and the KDoc in `core/domain/src/repository/`.
- DI: `docs/architecture.md` → Dependency injection.
- Testing rules: `docs/preferences.md` → Testing.
