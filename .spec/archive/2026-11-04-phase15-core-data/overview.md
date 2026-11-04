# Phase 15: core/data, offline core

## Goal

Stand up `core/data` and make the event-day data work for real: events, sessions, venue, my RSVP, my ticket and check-in, read from Room first and refreshed from `core/network`, with errors mapped to `DomainError`. This is the first slice of epic #55 (Sprint 2, Track C). It goes first because the offline event day depends on it, and it fixes the token handling that would otherwise sign people out on a poor venue network.

## What This Phase Delivers

- **Tokens:** a refresh that fails on a timeout, a dropped connection or a 5xx keeps the user signed in. Tokens are stored in `SecureStorage` and loaded before the first request goes out.
- **`core/data` module:** a KMP library that depends on `core/domain`, `core/network` and `core/local`, with a README listing its public API.
- **Error mapping (#58):** every `NetworkError` maps to a `DomainError`.
- **Connectivity monitor (#59):** an online/offline `Flow` on Android and iOS, plus a fake in `core/testing`.
- **`core/local` paged-sync changes:** a remote-keys table, a chapter membership table that the events paging source joins through, a batch upsert, a chapter-scoped clear, and stable session rows. Planned with the user on 2026-11-01.
- **Repositories (#56):** real `EventRepository` (with a `RemoteMediator` for paged events), `RsvpRepository` (RSVP and ticket) and `CheckInRepository`, with their mappers.
- **Write strategies (Review 1):** one `write` call overloaded on strategy. Persistent retries with exponential backoff and is used by RSVP and check-in. OfflineFirst saves locally and pushes when it can, using a `synced` flag on each feature's row, ready for drafts.
- **DI:** `shared` loads the network, local and data modules. The app still runs on fakes, and switching any one of these repositories to real is a one-line change in `repositoryModule`.
- **Integration test (#64):** the ticket and venue still emit from the cache after the network is cut.

## Out of Scope

- **#57:** members, chapters, topics, jobs, connections, talks and notifications repositories, and the real `AuthRepository` (sign-in, guest mode, sign-out clearing `MyAttendanceDao`). Next `core/data` phase.
- **WorkManager and the sync contract:** background prefetch and sync, and the Now in Android-style `Syncable` / `Synchronizer`. A separate phase, built on the KMP WorkManager abstraction already used in `../intellisoft_patient_registration` (`shared/src/data/sync/`, `shared/src@android/work/`). This phase only shapes the `core/local` schema for it (Tasks 6 and 17).
- **`core/platform` (#60–#62):** QR scanning and generation, push token registration, Coil 3. A later phase.
- **Completing the fakes (#63):** realistic state, latency and failures. A later phase. This phase adds only `FakeConnectivityMonitor`.
- **Offline check-in:** check-in stays online-only (a Planned area in the contract).
- **The optional sweep** of events no chapter list refers to.
- **iOS builds and tests:** Xcode is uninstalled. `src@ios` code is written but not compiled, and is logged as deferred.
- **Rambles:** both closed rambles (celebration animations, Koin shared snackbar scope) closed before phase 14 was archived and have no bearing on this phase.

## Success Criteria

- `./kotlin test -m network`, `./kotlin test -m local`, `./kotlin test -m data` and `./kotlin test -m testing` pass on Android.
- `./kotlin test -p android` and `scripts/lint.sh` pass, matching CI.
- The airplane-mode integration test passes on Android in CI.
- `shared/src/di/RepositoryModule.kt` still binds every repository to its fake, and a test shows that changing the `EventRepository`, `RsvpRepository` or `CheckInRepository` line to the real class resolves.
- `core/data/README.md` lists every public declaration.

## Related Docs

- Module layout, dependency rules and data flow: `docs/roadmap.md` → Module layout and Sprint 2 Track C.
- Network and local storage summaries: `docs/architecture.md` → Network, Modules; `docs/requirements.md` → Network, Local storage.
- Testing and DI rules: `docs/preferences.md` → Testing, Dependency injection.
- Repository contracts: the KDoc in `core/domain/src/repository/` (the KDoc wins over task text).
- Wire shapes: `docs/api/contract.md`.
