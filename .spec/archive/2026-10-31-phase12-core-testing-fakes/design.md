# Phase 12: Design

### Fakes for all 11 repositories now, simple in-memory state
**Decision:** Every repository gets an in-memory fake this phase. Each fake holds its data in a `MutableStateFlow`, takes its initial data as a constructor parameter (default: the fixtures), and follows its interface's KDoc for results, errors and guest access.
**Why:** The three feature tracks start on 23 Nov and each needs different repositories. Fakes for all of them mean no feature phase is blocked on another developer's fakes.
**Tradeoff:** No latency, failure injection or cross-repository effects. The Phase 2 data-layer sprint adds those, as the roadmap plans.

### The fake/real switch is one Koin line per repository
**Decision:** `shared/src/di/RepositoryModule.kt` declares `repositoryModule` with one `single<XRepository> { FakeXRepository(get()) }` per repository, and `appModule` includes it. There's no enum, flag or config object.
**Why:** The roadmap asks that "switching any one repository from fake to real is a single DI change", and no real implementation exists yet. An enum with nothing behind `Real` would be speculative.
**Tradeoff:** Switching means editing code, not toggling at runtime. A release-time check that no fake is bound waits for hardening (roadmap: "the app never ships fake data").

### Fixtures are hand-written in the README's voice
**Decision:** Fixtures use realistic Nairobi and Kenyan community content (chapters, venues, speakers, sponsors, jobs) written to match the README's voice. Instants are fixed and centred on the 23 Jan 2027 meetup, never `Clock.System.now()`.
**Why:** It's cheap and deterministic, and good enough for previews and tests now.
**Tradeoff:** The text won't match Figma exactly. Feature phases align the fixtures their screens show.

### One shared `FakeSession` decides who the viewer is
**Decision:** `FakeSession(initial: AuthState)` exposes `state: StateFlow<AuthState>`, and every fake that has guest rules takes it as a constructor parameter. `FakeAuthRepository` is the only fake that changes it. In the app, `FakeSession` defaults to `SignedIn(Fixtures.me.id)` so screens show member data. Tests and previews pass the state they need.
**Why:** Guest and signed-out behaviour (`Unauthorized`, or empty values where a flow can't carry an error) is part of every contract, and it has to stay consistent across repositories. Signing out through the auth fake must affect the others.
**Tradeoff:** The fakes share one dependency. Onboarding work will start signed out by passing `SignedOut` explicitly.

### `shared` depends on `core/testing` in main code
**Decision:** `//core/testing` goes under `dependencies:` in `shared/module.yaml`, not only `test-dependencies:`.
**Why:** The app binds fakes at runtime, and the roadmap lets `shared` depend on everything.
**Tradeoff:** Fixture data ships in builds until hardening. Features still never depend on `core/testing` outside `test-dependencies:`, except to construct fixtures for previews.

### Paged reads are built from lists and tested with `asSnapshot`
**Decision:** Paged fakes map their state flow to `PagingData.from(items)`. Tests read them with `androidx.paging:paging-testing`'s `asSnapshot()`, added to the catalog as `androidx-paging-testing` in `test-dependencies:` only.
**Why:** The real paging behaviour belongs to `core/data`. Fakes only need to emit the right items in the right order.
**Tradeoff:** Fakes never show multi-page loading or `LoadState.Error`. Phase 2 failure injection can add that.
