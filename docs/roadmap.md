# Roadmap

How we get from the Compose template to an MVP in members' hands at the **Saturday 23 January 2027 meetup**, and what comes after.

- Product scope and designs: [README.md](../README.md) and Figma.
- Technical patterns and commands: [architecture.md](architecture.md).
- **Sprints are not Donatello phases.** [Donatello](https://github.com/donald-okara/donatello) is the spec-driven workflow plugin we plan and build with. Read its README before starting your first phase.
  - "Phase 1: Foundations", "Phase 2: Data layer", "Features" and "Hardening and release" below are **sprint titles**.
  - A Donatello phase (`/donatello:phase-new`, in `.spec/`) is **one track item that one developer works on**: for example the `core/ui` design system, `core/domain` with the API contract, the build spike, or a single feature.
  - So one sprint produces several Donatello phases running in parallel, one per developer and track item.
  - Donatello numbers its phases in the order they start (`phase<N>-<slug>`), so those numbers won't match sprint numbers. Name the slug after the track item, e.g. `phase1-core-ui`, not `phase1-foundations`.

Agreed on 2026-10-18.

## Principles

1. **Foundations → data layer → features.** Shared work comes first, because three developers depend on it.
2. **Contract-first with fakes.**
   - The backend is being built in parallel and isn't documented yet.
   - We write down the data shapes we expect, code against them, and run every feature on fakes.
   - Each repository switches to the real API as its endpoints land, one DI change at a time.
3. **Each feature is its own module and its own phase.**
   - Features never depend on each other.
   - The app module wires cross-feature navigation.
4. **Ship to testers early.** The beta starts in mid-December, so hardening is not the first time anyone outside the team uses the app.

## Context and constraints

- **Target:** a public MVP on Play and the App Store by about 17 January 2027, one week before the meetup.
- **Team:** 2–3 app developers, plus a separate backend team working in parallel.
- **Backend:** an API built by the backend team, not yet documented. We assume data shapes and adjust as it lands.
- **MVP is phone-first and English-only.**
  - The app shell already switches to a NavigationRail at 600dp and wider.
  - Strings are externalised from day one so Kiswahili can follow.

## Timeline

```
Oct 19 ─ Nov 8   Phase 1  Foundations          3 weeks · 3 parallel tracks
Nov 9  ─ Nov 22  Phase 2  Data layer           2 weeks · 3 parallel tracks
Nov 23 ─ Jan 3   Features                      6 weeks · 3 parallel tracks, one phase per feature
                   ~Dec 11  Call for Speakers ready for beta
                   ~Dec 14  Beta starts (Play internal testing + TestFlight)
                   ~Dec 15  Crash and analytics vendors decided
Jan 4  ─ Jan 17  Hardening and release         2 weeks
                   ~Jan 8   Submitted to both stores
                   ~Jan 17  Public release
Sat Jan 23       Meetup
```

## Module layout

```
core/domain    pure Kotlin: models, repository interfaces, domain errors, domain rules
core/ui        design system: theme, tokens, components, preview tooling
core/testing   fakes and Figma-based fixture data (tests, previews, fake mode)
core/network   Ktor client, API services, DTOs, auth header and refresh, NetworkError
core/local     Room (KMP) entities and DAOs, DataStore preferences, secure token storage
core/data      repositories implementing core/domain, all mappers, error mapping
core/platform  QR scan and generate, push token registration, image loading setup
feature/<x>    one module per feature
shared         app assembly only: Metro graph, Navigation 3 shell, App(), fake/real switch
```

**Dependency rules**

| Module | May depend on | Notes |
|---|---|---|
| `feature/*` | `core/domain`, `core/ui`, `core/platform` | Tests use `core/testing`. Never another feature, and never `core/data`, `core/network` or `core/local`. |
| `core/data` | `core/network`, `core/local`, `core/domain` | The only module that sees all three. |
| `core/network`, `core/local` | Nothing above | They don't know about each other or the domain. |
| `shared` | Everything | Chooses fake or real repositories per repository. |

**How data moves** (offline-first; the local database is the single source of truth):

```
read     Room entity ──(core/data: Entity → Domain)──▶ Flow<Domain> to features
refresh  DTO ──(core/data: DTO → Entity)──▶ Room ──▶ the read Flow emits again
write    Domain ──(core/data: Domain → DTO)──▶ network, then DTO → Entity into Room
outbox   Domain ──▶ Room (pending) + queued write ──(worker, when online)──▶ network ──▶ Room (confirmed)
errors   NetworkError ──(core/data)──▶ DomainError ──(ViewModel)──▶ UiState error ──▶ StateMessage / InlineNote
```

When a refresh fails, cached data stays on screen. Error copy follows the voice guide in README: say what failed, then what to do next.

## Phase 1: Foundations (Oct 19 – Nov 8)

This replaces the earlier phase 1 plan (foundation and app shell), whose tasks become part of tracks A and C.

### Track A: design system (`core/ui`)
- Theme and tokens:
  - Colour: 47 roles, light and dark, with success and warning as extended colours.
  - Type: Space Grotesk, Inter, JetBrains Mono.
  - Shape and spacing.
- Preview wrappers and grouped multipreview annotations.
- The reusable components that MVP screens use:

  | Group | Components |
  |---|---|
  | Controls | Button, IconButton, Chip, SegmentedButton, TextField, SearchField, Switch |
  | Lists | SectionHeader, ListItem, SettingsRow |
  | Cards | EventCard, PromoCard, TicketCard, JobCard, SponsorRow, StatTile, ShortcutTile |
  | Identity | Avatar, StatusBadge |
  | States | StateMessage, Skeleton, InlineNote, Toast |

- Components that only post-MVP screens use wait until those screens are built.

### Track B: domain (`core/domain`) and API contract
- **Entities:**
  - People and topics: Member, Chapter, Topic.
  - Meetups: Event, Session, Speaker, Venue, Sponsor.
  - Attendance: Rsvp (going / waitlisted / cancelled), Ticket, CheckInResult (checked in / already checked in / not on the list).
  - Community: Job, Connection.
  - Other: TalkSubmission (with draft), Notification.
- **Value types:**
  - Typed IDs.
  - `Money` in KES.
  - Dates and times with kotlinx-datetime, in EAT.
- **DomainError:** Network, Unauthorized, NotFound, Validation, Unknown.
- **Repository interfaces** for each area.
- **Domain rules**, for example:
  - Seats left becomes a warning below 15% of capacity, and the event goes to waitlist at 0.
  - Whether today is event day.
- **Draft API contract** in [`docs/api/contract.md`](api/contract.md), derived from the models. It goes to the backend team at the end of week 1.

### Track C: app platform (`shared` and tooling)
1. **Build spike, week 1, 1–2 days, throwaway. This is a gate.** Both of these must pass on `android` and `iosSimulatorArm64`:
   - A Metro graph resolves a binding.
   - A Room database with one entity and one DAO builds, and an in-memory read/write test passes.

   Any failure goes back to the main session as a decision before phase 2 (see Risks).
2. Metro DI graph.
3. Navigation 3 shell with one back stack per tab: Home · Events · Community · Profile.
   - **Open decision: where `Android254ToastHost` lives.** We may need to choose how to place it in the top-level navigator. Starting point: a singleton `SnackbarHostState` in the DI graph, injected into any ViewModel that shows toasts and into the one `Android254ToastHost` in the shell. Refine from there.
4. Adaptive bar or rail, with placeholder tabs.
5. MVI conventions for UiState, intents and effects.
6. Fake/real environment switch. Fakes are the default until the API exists.
7. An analytics interface, with no SDK yet.
8. String resources for English, with a slot for `sw`.
9. GitHub Actions CI that builds and tests every PR. Done early: `Tests (Android)` runs `./gradlew testAndroidHostTest`, and `Build (Android)` runs `./gradlew :androidApp:assembleStagingDebug`. Both are required checks on `main`.
10. Static analysis: **detekt** and **ktlint**. Rules are added later in this sprint, and once added they also become required CI checks.

**Done when:** a developer can create a feature module, render a screen from fake data using shared components, preview it, test it, and open a PR that CI checks.

## Phase 2: Data layer (Nov 9 – Nov 22)

### Track A: `core/network`
- Ktor client (OkHttp engine on Android, Darwin on iOS) with kotlinx.serialization.
- DTOs and an API service interface for each area.
- Auth:
  - GitHub OAuth through the backend: sign in via the browser, and the app receives the backend's token.
  - Token attached to requests and refreshed.
  - Guest mode and sign-out.
- A typed `NetworkError`.
- **Contract tests:** Ktor `MockEngine` with JSON fixtures that follow the draft contract.
  - When the backend publishes real responses, we swap in the real fixtures.
  - The tests that fail show exactly what changed.

### Track B: `core/local`
- Room (KMP) with the bundled SQLite driver. KSP runs through Gradle.
- Entities for everything a screen needs offline on event day: events, sessions, venue, my RSVPs and my ticket.
- DataStore preferences: theme, home chapter, onboarding done, notification settings.
- Secure token storage via `expect`/`actual`: Android Keystore, iOS Keychain.
- Tests run against an in-memory database and assert query results.

### Track C: `core/data`, `core/platform`, fakes
- **`core/data`:**
  - **Remaining repositories (#57, done 2026-11-12):** members, chapters, topics, jobs, connections, notifications and talk submissions are real and bound in `dataModule`. `shared` still binds their fakes, and none of the seven is `Syncable` yet.
  - Repositories, all mappers and error mapping, plus a connectivity monitor.
  - Tests cover the cache-then-refresh order of emissions and error mapping.
  - Paged event sync (`RemoteMediator`) first needs these `core/local` changes:
    - a remote-keys table holding each chapter's next cursor
    - a list membership table, `chapter_event_list(chapterId, eventId, position)`, that the paging source joins through. `REFRESH` clears only that chapter's membership and cursor, never event rows, because deleting an event cascades to its sessions and would wipe the offline schedule.
    - a batch `upsertEvents(graphs)` in one transaction, so a page invalidates the paging source once
    - a chapter-scoped clear in place of the global `clearEvents()`, plus an optional sweep for events no list refers to
    - optionally, `upsertSessions` deletes only the sessions missing from the payload, so session rows stay stable once local session data (bookmarks, ratings) exists

    The schema is still at version 1, so none of this needs a migration.
- **`core/platform`:**
  - QR scanning (CameraX with ML Kit on Android, AVFoundation on iOS) and QR generation.
  - Push token registration (FCM and APNs plumbing only).
  - Coil 3 image loading.
- **Fakes in `core/testing` are completed (phase 17, done):**
  - They keep realistic state, for example an RSVP moving to the waitlist, and check-in returning all three results. A full event gives a waiting list.
  - Latency and failures are configurable through `FakeConditions`, which all 11 fakes honour, so every Loading, Error and Offline state in Figma can be reproduced.
  - The debug menu opens from Profile in debug builds, and it drives `FakeConditions`. Its UI tests are paused (see Hardening).
- **Sync and outbox (its own `core/data` phase, after the offline core):**
  - **WorkManager:** built on the KMP WorkManager abstraction in `../intellisoft_patient_registration` (`shared/src/data/sync/`, `shared/src@android/work/`), wired with Koin.
  - **Sync, following Now in Android:** `Syncable` / `Synchronizer`, adapted to KMP. The contract pages by cursor and has no change-list endpoints, so each chapter's list syncs as a snapshot: fetch it, diff it against `chapterEventIds`, and remove what's gone with `deleteEventsByIds`, all inside `DatabaseTransactionRunner.inTransaction` (droidcon's `Synchronizer.inTransaction`). `lastSyncedAt` records each chapter's sync. Sync runs on app start and periodically, when the network is available. Now in Android's `ChangeListVersions` is added only if the contract gains change-list endpoints.
  - **Status:** `Synchronizer.inTransaction` runs `snapshotSync` inside `DatabaseTransactionRunner.inTransaction`. The sync is Android only, and background work stays off (`BackendConfig.BACKGROUND_WORK_ENABLED = false`) until `EventRepository` is real. Flipping the switch also needs a real `BackendConfig.BASE_URL`.
  - **Outbox for writes that don't need fresh server data:**
    - Covered: Call for Speakers (save draft, submit, invite panelist).
    - Not covered: RSVP and cancel RSVP stay online-only, because the server decides going or waitlisted from live seat counts. Check-in also stays online-only, since offline check-in is a Planned area. Connect by code isn't queued yet either: its "member found" screen needs the returned member, and Quick connect decides what that screen shows before the queue lands.
    - A queued write is stored in Room with its `Idempotency-Key`, which is created once per user action and reused on every retry. The pending state is a `synced` flag on each feature's own entity, so no queue table is needed. The worker re-sends each unsynced row through `resendWrite` when the device is online.
    - A transient failure (`Network` or a 5xx) is retried. A permanent one (`Validation`, `Conflict`, `Forbidden`, `NotFound`) stops retrying and is shown to the user.
    - Room shows the write right away, and the write is shown as pending until the server confirms it.
    - Writes that depend on order, such as save then submit, need handling per feature.
    - **Open:** how a pending or failed write looks in each feature, and what the Quick connect "member found" screen shows before the queued connect returns the member.
    - **Open:** how long the backend keeps an idempotency key (contract → Idempotency), which caps how long a write can sit in the queue.
  - Call for Speakers (Track 3, from Nov 23) needs the outbox, so this phase has to land before that feature switches to its real repository.

**Done when:**
- The app runs end to end in fake mode.
- Each real repository passes its contract tests.
- The ticket and venue survive airplane mode in an integration test.
- Switching any one repository from fake to real is a single DI change.

**Note (phase 17 coverage, measured 2026-11-11):** `scripts/coverage.sh` reports 83% line coverage over the library modules, above the 82% target. `AesGcmCipher` (`core/local`) and `SafeRequest` (`core/network`, 95%) and `BottomSheetSceneStrategy` (`core/navigation`, 77%) now meet their targets. `AppNavigation`, `AppShell` and `AppSheet` (`shared`) and `RememberNavigationState` (`core/navigation`, 22%) are still below target. Their missed lines are Compose-bound, and their UI tests are paused (see Hardening).

## Features (Nov 23 – Jan 3)

Each feature is a Donatello phase and a `feature/<x>` module. Each developer owns one track.

- **Track 1 · Member journey:** detailed plan in [track-1-member-journey.md](track-1-member-journey.md). Sign-in uses Supabase Auth (GitHub and anonymous); the Supabase project lives in [`backend/`](../backend/README.md).

```mermaid
gantt
    title Features, Nov 23 – Jan 3
    dateFormat YYYY-MM-DD
    axisFormat %b %d
    tickInterval 1week

    section Track 1 · Member journey
    Onboarding + sign-in   :t1a, 2026-11-23, 14d
    Home                   :t1b, after t1a, 7d
    Profile + Settings     :t1c, after t1b, 14d
    Notifications          :t1d, after t1c, 7d

    section Track 2 · The meetup
    Events + detail + RSVP :t2a, 2026-11-23, 21d
    Event day + ticket     :t2b, after t2a, 7d
    Check-in               :t2c, after t2b, 7d
    Buffer                 :t2d, after t2c, 7d

    section Track 3 · Community
    Speaker CFP            :t3a, 2026-11-23, 21d
    Jobs                   :t3b, after t3a, 7d
    People                 :t3c, after t3b, 7d
    Quick connect          :t3d, after t3c, 7d

    section Milestones
    CFP beta-ready         :milestone, 2026-12-11, 0d
    Beta starts            :milestone, 2026-12-14, 0d
```

| Week of | Track 1 · Member journey | Track 2 · The meetup | Track 3 · Community |
|---|---|---|---|
| Nov 23 | Onboarding + sign-in | Events + detail + RSVP | Call for Speakers |
| Nov 30 | Onboarding + sign-in | Events + detail + RSVP | Call for Speakers |
| Dec 7 | Home | Events + detail + RSVP | Call for Speakers (beta-ready ~Dec 11) |
| Dec 14 | Profile + Settings | Event day + ticket | Jobs |
| Dec 21 | Profile + Settings | Check-in | People |
| Dec 28 | Notifications | Buffer for check-in | Quick connect |

| Track | Feature | Scope (README → Features) |
|---|---|---|
| 1 · Member journey | Onboarding + sign-in | Welcome, GitHub sign-in, chapter, stack, how you build, what's next, complete. **Variant B only**; the A/B test comes after the MVP. |
| | Home | Chapter switcher, greeting, next meetup, shortcuts, promo slot, trending topics, all states. |
| | Profile + Settings | Profile with own topics and badges, edit profile, theme sheet, privacy settings, sign out, **account deletion**. Must keep a debug menu entry in debug builds (see Hardening). |
| | Notifications | Inbox (Today / Earlier, filters), notification settings, push handling, deep links to events. Depends on the backend sending pushes. |
| 2 · The meetup | Events | Calendar and list, event detail, RSVP, cancel, waitlist, few seats left, session detail. |
| | Event day + ticket | Event-day mode on Home, ticket QR, venue info and Wi-Fi copy, offline. |
| | Check-in | Organiser scanner with the three result sheets and a manual code. Week 6 is spare capacity for this, the riskiest flow. |
| 3 · Community | Call for Speakers | 4 steps, drafts, title validation, returning speaker, submitted. **Beta-ready by about Dec 11** (the call is open all year). |
| | Jobs | Job board with featured roles (max 2, labelled), filters, job detail, save, applications closed. |
| | People | Developer network search, member profile, connect and remove connection. |
| | Quick connect | Scan, member found, connected, my code and reset, camera permission, sponsor booth sharing. |

**Every feature:**
- Its first task confirms or updates its section of the API contract with the backend team.
- **Definition of done:**
  - Every Figma state is built where it applies: Default, Loading, Empty, Error, Offline, Dark and 200% font, each with previews.
  - ViewModel tests run on fakes.
  - Analytics events are logged where the design specifies them.
  - The real API is switched on, **or** listed as pending in the walkthrough with its endpoint.

## Hardening and release (Jan 4 – Jan 17)

**Week 1 (Jan 4–8)**
- Switch the remaining repositories to the real API. Any screen still on fakes is hidden for launch; the app never ships fake data.
- QA on real devices: a low-end Android phone and an iPhone, plus a flaky-Wi-Fi run of the event-day flow.
- Accessibility: TalkBack and VoiceOver, 200% font, contrast, 48dp touch targets.
- Crash reporting and an analytics SDK go in behind the phase 1 interfaces.
- **Submit to both stores around Jan 8.**

**Week 2 (Jan 11–17)**
- Fix reviewer feedback.
- Staged rollout on Play.
- **Public release around Jan 17**, with an in-app PromoCard for the 23 Jan meetup.

**Test tooling and debug-build QA (from phase 17)**
- **QA:** `AesGcmCipher`'s AndroidKeyStore path on a real device. Robolectric can't run it.
- **Removal:** when fakes leave the app, remove `DebugConnectivityMonitor` and the debug menu. Until then, Profile keeps its debug menu entry in debug builds only.
- **Toolchain gap (before the Gradle move):** the Kotlin Toolchain didn't put library R classes on any module's unit-test classpath, so Compose UI tests couldn't run under Robolectric. The Gradle move (phase 35) removed the gap.
- **Paused UI tests (phase 17 R12 to R14):** `AppShellUiTest` and `AppNavigationUiTest` (tabs, the bar and rail layouts, sheets, restored state), and the debug menu entry test. They resume when the toolchain can run them. Start from the `ComponentActivity` registration helper in the walkthrough.
- **Manual check on the Pixel Fold:** Tasks 15 and 16's scenarios, by hand. Check the Bar and Rail layouts, tab switching, sheets, state restore after process death, and the debug menu entry in debug builds.
- **Decision point, right after the MVP ships:** Gradle migration, or a JVM desktop target for Compose UI tests. The desktop target was surveyed on 2026-11-11 and is feasible but medium. All 8 modules in `shared`'s closure need the jvm platform, about 12 jvm actuals are needed, and Room's bundled SQLite driver failed to load on the host JVM before. R12 and R13 would need a spec amendment. Compose Preview Screenshot Testing (planned in `docs/preferences.md`) is a Gradle plugin, so the same choice blocks it.

## Start now: admin with long lead times

These run in parallel with phase 1.

| Item | Owner | Needed by |
|---|---|---|
| Apple Developer account and Google Play Console under the org; signing keys; bundle and application IDs | App team | Beta, about Dec 14 |
| GitHub OAuth app | Backend team | Sign-in, Nov 23 |
| Firebase project (FCM) and APNs key | Backend and app teams | Notifications, Dec 21 |
| Privacy policy and account-deletion web pages (drafts online: [privacy policy](https://www.android254.workers.dev/privacy), [account deletion](https://www.android254.workers.dev/delete-account)) | App team | Store submission, Jan 8 |
| App logo decision: Kotlin-gradient K on `#2F3037`, decided 2026-10-19 (see `docs/decisions.md`) | Organisers | Done |
| Crash and analytics vendor (e.g. Firebase Crashlytics and Analytics) | App team | About Dec 15 |

## Working agreements

- **Backend sync weekly.**
  - `docs/api/contract.md` is versioned.
  - Every change to it is a PR that the backend team reviews.
- **Claim Donatello phase numbers on `main` first.**
  - `/donatello:phase-new` picks the next number from whatever `.spec/` is on your branch.
  - If two developers create phases on separate branches at the same time, they can both get the same number.
  - So: pull `main`, run `/donatello:phase-new`, and merge that phase's plan (`docs: plan phase <N> (<slug>)`) to `main` straight away, before writing any code for it.
- **Trunk-based development.**
  - Roadmap work is tracked as **GitHub issues**. Every PR links its issue (`Closes #<n>`) rather than a Donatello task number.
  - CI is required, and another developer reviews.
  - Changes to `core/*` need a second reviewer, because everyone depends on them.
- **Testing by layer:**

  | Layer | What's tested |
  |---|---|
  | `core/domain` | Domain rules, as unit tests |
  | `core/network` | Contract tests against JSON fixtures |
  | `core/local` | In-memory Room tests |
  | `core/data` | Cache-then-refresh and error mapping |
  | Features | ViewModel tests on fakes, plus previews of every state |
  | Hardening | A few end-to-end smoke tests |

## Risks

| Risk | Mitigation |
|---|---|
| **Room on iOS under the Kotlin Toolchain (historical; the build is Gradle now).** The Toolchain docs noted KSP "gaps in support, such as issues with native targets", and generated code can't be reached from the common fragment. | Week-1 spike gate. If it fails, the options are: move the build to Gradle; use DataStore with JSON for the small MVP offline set; or wait for a Toolchain fix. The choice goes back to the main session. |
| **Metro's compiler compatibility with the Toolchain's Kotlin version.** | Week-1 spike gate. If it fails, pin versions or fall back to manual DI, which is cheap while the graph is small. |
| **Backend API is late or different from the contract.** | Fakes keep features moving. Contract tests show exactly what changed. Screens still on fakes at hardening are hidden for launch. |
| **Scope is tight: 11 features in 6 weeks.** | Week 6 of Track 2 is spare capacity. The beta from Dec 14 catches problems early. If something must slip, it's Quick connect sponsor sharing, then Notifications, then People, in that order. |
| **Store review delays before a fixed date.** | Submit around Jan 8, with a week of buffer before release and two weeks before the meetup. |

## After the MVP

In rough order:
1. Rate the meetup and speaker feedback, to close the loop after 23 Jan.
2. Kiswahili (`sw-KE`).
3. Tablet and foldable layouts, including the tabletop check-in mode.
4. Onboarding A/B test (interests first vs sign in first).
5. Content tab.
6. Mentorship.
7. Panel discussions.
8. Sponsored challenges and the sponsor impact report.
9. Meetup posters.
10. Drawer and list-detail layouts (M2).
11. Web companion, as its own project.
