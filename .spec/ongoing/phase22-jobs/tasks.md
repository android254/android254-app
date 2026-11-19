# Phase 22: Tasks

Design source: the PNGs in `~/Desktop/Figma exports/Jobs/Job board/`, `~/Desktop/Figma exports/Jobs/Job detail/` and `~/Desktop/Figma exports/Community/Content tab/` (only the top bar and tab row from the last). Frames are 360dp wide at 1x unless named otherwise. If a frame a task needs is missing, report BLOCKED. Don't guess the layout. Read `design.md` before any UI task: it records the maintainer's choices where the plan departs from Figma.

Module names: `feature/talks/impl`, `feature/jobs/impl` and `feature/community/impl` all end in `impl`. Get each module's exact name from `./kotlin show modules` before using `--include-module`.

```
1. Job model + contract + fake ──> 2. Job network, local, data
3. core/ui TabRow ────────────┐
4. core/ui JobCard Featured ──┼─> 5. feature/community + shared wiring
                              │      └─> 6. feature/jobs skeleton
1 ────────────────────────────┴────────> 7. Card mapping + featured cap + promo slot
                                            └─> 8. Board ViewModel
                                                   └─> 9. Board screen + states
6, 7 ──> 10. Detail ViewModel ──> 11. Detail screen
2, 11 ──> 12. Pending API in walkthrough
9, 11 ──> 13. Maestro Jobs flow
```

---

### Task 1: Job model, contract and fake
**Serves:** R4
**Files:** `core/domain/src/community/Job.kt`, `core/domain/src/repository/JobRepository.kt`, `docs/api/contract.md` (Community → Jobs, Changelog), `core/testing/src/` (`Fixtures`, `FakeJobRepository`), and their tests

Heavy task (crosses modules and adds 6+ tests): dispatch the implementer on Sonnet.

- [x] In `Job.kt`, add `enum class EmploymentType { FullTime, PartTime, Contract, Internship }`, `enum class Seniority { Junior, Mid, Senior, Lead }`, `data class JobResponsibility(val title: String, val detail: String?)`, and to `Job` add `employmentType: EmploymentType`, `seniority: Seniority?`, `responsibilities: List<JobResponsibility>` and `companyAbout: String?`, each with KDoc.
- [x] Add `employmentTypes: Set<EmploymentType> = emptySet()` to `JobFilters`, and `fun observeJobCount(query: String, filters: JobFilters): Flow<Int?>` to `JobRepository`. Its KDoc says: it emits the total number of jobs matching the search, null while unknown or when it can't be read, never fails, and is public for a guest. While editing this interface, change `observeJobs`' KDoc "pages come from the local cache" to say pages come from the network and each loaded job is stored (see architecture.md, "Search reads from the network").
- [x] In `docs/api/contract.md` → Jobs, add `employmentType` (repeatable; `FULL_TIME`, `PART_TIME`, `CONTRACT`, `INTERNSHIP`) to `GET /v1/jobs`, add `totalCount` to its reply, add the four fields to the `Job` JSON example and the enum lists, and add an `**Open:**` line that the backend must accept these. Add a dated changelog entry.
- [x] Update `Fixtures` jobs so every enum value appears at least once, two jobs have responsibilities and `companyAbout`, and the existing invariants hold (two featured with salaries, one closed). Update `FakeJobRepository` to filter by `employmentTypes` and to implement `observeJobCount` as the number of matches.
- [x] Tests (`kotlin.test`, results only): `FakeJobRepository` filters by employment type, combined with work mode; `observeJobCount` equals the matched count for a query and for filters; the fixture invariants test still passes. Fix any compile breaks in `core/network`, `core/local` or `core/data` with the smallest change (default values or `TODO`-free mapping), because Task 2 does the full mapping.
- [x] Check: `./kotlin test -p android --include-module=domain` and `--include-module=testing`; `./kotlin build -p android`.
- [x] Commit: `feat(core/domain): job employment type, seniority, responsibilities and count`

### Task 2: Job network, local and data
**Serves:** R4
**Files:** `core/network/src/` (Jobs DTOs, `JobsApi`, fixtures), `core/local/src/community/` (job entity, DAO), `core/data/src/` (`OfflineFirstJobRepository`, mappers), and their tests

Heavy task: dispatch the implementer on Sonnet.

- [x] Network: add the four fields and their enums to the Job DTO, the `employmentType` query parameter to `JobsApi`'s list call, and `totalCount` to its paged reply. Update the JSON fixtures to match the contract example.
- [x] Local: add the columns to the job entity. `responsibilities` is stored as a JSON string or a child table, following how `core/local` already stores lists. Room stays at version 1 (the app is unreleased), so update the exported schema in place if one is checked in.
- [x] Data: map the fields both ways, pass `employmentTypes` through to the network, and implement `observeJobCount` from the first page's `totalCount` for the same query and filters (null before it loads or on failure).
- [x] Tests: the DTO decodes the contract example; the mapper round-trips the new fields; `observeJobCount` emits the fixture's `totalCount` and null on a network failure; the list request carries `employmentType` when it's set.
- [x] Check: `./kotlin test -p android --include-module=network`, `--include-module=local`, `--include-module=data`.
- [x] Commit: `feat(core/data): job fields and count through network and local`

### Task 3: TabRow component
**Serves:** R1, NF1, NF2
**Files:** `core/ui/src/components/` (new `TabRow.kt`), `core/ui/README.md`

- [x] Read `core/ui/README.md` (Components, Motion, Previews) and the tab row in `Community/Content tab/Default.png` and `Dark.png`.
- [x] Add `TabRow(tabs: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)`: equal-width tabs at least 48dp tall, labels that wrap, an indicator under the selected label, and a divider under the row. Colours come from theme roles. Each tab has `Role.Tab` and `selected` semantics.
- [x] Animate the indicator's offset and width with `Android254Theme.motion.spatial()`.
- [x] Add previews at the bottom: the component annotation with 2 and 3 tabs, `TabRowInteractivePreview` and `TabRowReduceMotionPreview`.
- [x] Add a `### TabRow` README section: signature, use and don't use (use `SegmentedButton` for views inside a screen), animation, previews.
- [x] Check: `./kotlin build -p android -m ui`; previews.
- [x] Commit: `feat(core/ui): TabRow`

### Task 4: Featured label and Verified check on JobCard
**Serves:** R2, NF2
**Files:** `core/ui/src/components/` (`JobCard.kt`), `core/ui/README.md`

- [x] Read `Jobs/Job board/Default · Full scroll.png` (the Kasha Health card).
- [x] Add `featuredLabel: String? = null` (shown above the header with an outlined star icon, in primary Mono overline style) and `verified: Boolean = false` (a check-badge icon after the company line, with the content description "Verified company").
- [x] Add previews with both set, next to the existing ones.
- [x] Update the JobCard README section: document both and remove them from "Not built from Figma yet".
- [x] Check: `./kotlin build -p android -m ui`; `./kotlin test -p android --include-module=ui`.
- [x] Commit: `feat(core/ui): Featured label and Verified check on JobCard`

### Task 5: feature/community and the Community root
**Serves:** R3, NF3
**Files:** new `feature/community/api/` and `feature/community/impl/`, `shared/src/navigation/PlaceholderNavigation.kt`, `shared/src/di/AppModule.kt`, `shared` module.yaml, `project.yaml`, `core/ui` strings

- [x] Create `feature/community/api` and `feature/community/impl` modelled on `feature/talks/{api,impl}/module.yaml`, and add them to `project.yaml`.
- [x] In `api`: `interface CommunityTab { val order: Int; @Composable fun label(): String; @Composable fun Content() }`, with KDoc on contributing one (`singleOf(::X) { bind<CommunityTab>() }`).
- [x] In `impl`: the pure `orderedTabs(tabs: List<CommunityTab>): List<CommunityTab>` (stable sort by `order`); `PeoplePlaceholderTab` (order 20, "People", a `StateMessage` saying People is coming soon); `CommunityRoute` (`getAll<CommunityTab>()`, selected index in `rememberSaveable`); and the stateless `CommunityContent(tabLabels, selectedIndex, onSelect, content: @Composable () -> Unit)`: `Android254Scaffold` with a `TopBar` showing `AppLogo` and "Community" (no navigation icon), then the `TabRow`. Add `communityModule`.
- [x] In `shared`, register `navigation<CommunityRoot> { CommunityRoute() }` in place of the placeholder, and include `communityModule`.
- [x] Test: `orderedTabs` sorts by `order` and keeps the input order for ties.
- [x] Add `CommunityContent` previews with the screen annotation and two fake tabs.
- [x] Check: `./kotlin test -p android --include-module=<community impl module>`; `./kotlin build -p android`.
- [x] Commit: `feat(community): Community root with contributed tabs`

### Task 6: feature/jobs skeleton
**Serves:** R3, R11
**Files:** new `feature/jobs/api/` and `feature/jobs/impl/` (`module.yaml`, `JobsKeys.kt`, `JobsModule.kt`, `JobsCommunityTab.kt`, `JobBoardFilterRequests.kt`), `project.yaml`, `shared/src/di/AppModule.kt`

- [x] Create `feature/jobs/api` and `feature/jobs/impl` like `feature/talks`. `impl` also depends on `//feature/community/api`. Add both to `project.yaml`.
- [x] In `api`: `@Serializable data class JobDetailKey(val jobId: String) : NavKey` (no scene marker) and `jobsKeyRegistration`.
- [x] In `impl`: `JobsCommunityTab` (order 10, "Jobs", placeholder content until Task 9); `class JobBoardFilterRequests { val pending = MutableStateFlow<JobFilters?>(null) }`; and `jobsModule` with `singleOf(::JobsCommunityTab) { bind<CommunityTab>() }`, `singleOf(::JobBoardFilterRequests)`, a placeholder `navigation<JobDetailKey>`, and `navKeys("jobs", jobsKeyRegistration)`. Add the Post a role URL as `const val POST_A_ROLE_URL` with a `// TODO(maintainer): confirm URL` comment.
- [x] Include `jobsModule` in `appModule`.
- [x] Check: `./kotlin build -p android`.
- [x] Commit: `feat(jobs): jobs module and Jobs tab`

### Task 7: Card mapping, the featured cap and the promo slot
**Serves:** R5, R8
**Files:** `feature/jobs/impl/src/board/JobCardModel.kt`, `BoardItems.kt` (new), their tests, `core/ui` strings

- [ ] Read `Job board/Default · Full scroll.png` and `design.md` → Card copy fallbacks.
- [ ] `data class JobCardModel(id, title, companyLine, tags, highlightedTag, salary, postedAge, logoUrl, logoInitials, featured, verified, closed)` and `fun Job.toCardModel(now: Instant, featured: Boolean, labels: JobLabels): JobCardModel`, where `JobLabels` carries the resolved strings (work mode, employment type, "Remote OK", "COMPETITIVE"), so mapping stays pure. Use `jobStatus(job, now)` for `closed`.
- [ ] `fun featuredJobIds(jobs: List<Job>, max: Int = 2): Set<JobId>`, and `const val PROMO_AFTER_INDEX = 2`, with a pure `fun shouldShowPromoAfter(index: Int): Boolean`.
- [ ] Add the strings (Featured label, work mode and employment type labels, "Remote OK", "COMPETITIVE", seniority labels) to `strings.xml` and `Android254Strings`.
- [ ] Tests: company line; tags for Remote, Hybrid and On-site jobs; salary text and "COMPETITIVE"; posted age at 3 hours, the same day, 3 days and 2 weeks; initials; `closed` past `closesAt`; `verified` only for featured; exactly the first two of three featured jobs are in `featuredJobIds`; the promo shows after index 2 only.
- [ ] Check: `./kotlin test -p android --include-module=<jobs impl module>`
- [ ] Commit: `feat(jobs): job card mapping, featured cap and promo slot`

### Task 8: Job board ViewModel
**Serves:** R6, R7, R8, R9, R10, R13
**Files:** `feature/jobs/impl/src/board/JobBoardViewModel.kt`, `JobBoardUiState.kt` (new), the test, `JobsModule.kt`

Heavy task (many tests): dispatch the implementer on Sonnet.

- [ ] Follow `core/ui/README.md` → "Screen ViewModels" and "Showing toasts from a screen", and copy the pattern of `feature/talks/impl/src/submit/SubmitTalkViewModel.kt`.
- [ ] State: `query`, `filters`, `filterCount`, `savedIds`, `myTopics: List<Topic>` (from `TopicRepository.observeMyTopics()`, empty for a guest), `forYou: ForYouState` (`Hidden`, `Loading`, `Jobs(List<JobCardModel>)` with up to 2, `NoMatches`), `openRolesCount: Int?`. Separate flows: `jobs: Flow<PagingData<JobCardModel>>` for the full list, mapped with Task 7's functions and the featured cap.
- [ ] Intents: `QueryChanged` (300ms debounce), `ToggleEmploymentType`, `ToggleWorkMode`, `ClearSearchAndFilters`, `SeeAllForYou` (adds `myTopics` to filters), `UpdateTopics` (an effect that selects the Profile tab), `ToggleSave(jobId)`, `OpenJob(jobId)`, `PostRole` (an effect that opens `POST_A_ROLE_URL` and logs `job_post_role_tapped`), and `Retry`. On start and on each emission, apply and clear `JobBoardFilterRequests.pending`.
- [ ] Add a pure `boardMessage(refresh: LoadState, itemCount: Int, query: String, filters: JobFilters, offline: Boolean): BoardMessage?` returning `Loading`, `NoResults(title)`, `Error`, `Offline` or null.
- [ ] Saving: as R10, logging `job_saved` and `job_unsaved` with `job_id` and `featured`.
- [ ] Tests on `FakeJobRepository`, the fake topic repository, `FakeSession` and the fake `Analytics` (state and effects only): the query narrows the results; employment type and work mode chips narrow them and set `filterCount`; clear resets them; For you shows up to 2 matches for a member, `NoMatches` when there are none, and `Hidden` for a guest; See all adds the topics to the filters; a pending filter request is applied, then cleared; a member save, a guest save and a failed save; every `boardMessage` branch, including each No results title.
- [ ] Register with `viewModelOf(::JobBoardViewModel)`.
- [ ] Check: `./kotlin test -p android --include-module=<jobs impl module>`
- [ ] Commit: `feat(jobs): job board ViewModel`

### Task 9: Job board screen and states
**Serves:** R5, R6, R7, R8, R9, NF1, NF3
**Files:** `feature/jobs/impl/src/board/JobBoardRoute.kt`, `JobBoardContent.kt` and section composables (new), `JobsCommunityTab.kt`, `core/ui` strings

- [ ] Read every frame in `Jobs/Job board/` except `Expanded 840 · list-detail.png`.
- [ ] `JobBoardRoute`: the ViewModel, its state, `collectAsLazyPagingItems()`, `CollectEffects` (navigate to `JobDetailKey`, select the Profile tab, open the URL via `LocalUriHandler`).
- [ ] `JobBoardContent`, one `LazyColumn` with no scaffold of its own (it sits in the Community scaffold): `SearchField` and the chip row; the For you section (overline, `SectionHeader` "For your topics" with See all, up to 2 `JobCard`s, or `InlineNote` "No matches this week" and Update topics); the full-list header (overline "KENYA & REMOTE", "<n> open roles"); the job cards with the promo `PromoCard` after index 2; and the paging append footer. Loading shows `Skeleton` cards. No results, Error and Offline use `StateMessage` with Figma's copy (minus the alerts sentence).
- [ ] Section composables take only the fields they need.
- [ ] Replace `JobsCommunityTab`'s placeholder with `JobBoardRoute()`.
- [ ] Previews at the bottom: the screen annotation with a `@PreviewParameter` provider for Default (featured, standard, one saved), For you no matches, Loading, No results, Error and Offline. Build `LazyPagingItems` from `flowOf(PagingData.from(...))`.
- [ ] Check: `./kotlin build -p android`; compare the previews with the exports.
- [ ] Commit: `feat(jobs): job board screen`

### Task 10: Job detail ViewModel
**Serves:** R10, R11, R12, R13
**Files:** `feature/jobs/impl/src/detail/JobDetailViewModel.kt`, `JobDetailUiState.kt` (new), the test, `JobsModule.kt`

- [ ] `JobDetailUiState` is sealed: `Loading`, `Error`, and `Loaded(card: JobCardModel, seniority, description, responsibilities, topics, companyAbout, sponsor: SponsorRow?, closedOn: LocalDate?, closed, saved, applyUrl)`. It's built from `observeJob(id)` combined with `observeSavedJobIds()`, with the clock injected the way Talks does.
- [ ] Intents: `ToggleSave`, `Apply` (when not closed: log `job_apply_tapped` and emit `OpenUrl`), `BrowseSimilar` (set `JobBoardFilterRequests.pending` to `JobFilters(topics = job's topic IDs)` and emit `GoBack`), and `Retry`. Log `job_opened` once, when the job first loads.
- [ ] Tests: Loaded from a fixture; Error for an unknown ID; `closed` for the closed fixture and past `closesAt`, with `closedOn` set; Apply emits `OpenUrl` and logs the event when open, and emits nothing when closed; BrowseSimilar sets the pending filters and emits `GoBack`; save, and guest save; `job_opened` is logged exactly once.
- [ ] Register with a lambda and a one-line comment explaining why (`jobId` arrives with `parametersOf`), as in `TalksModule`.
- [ ] Check: `./kotlin test -p android --include-module=<jobs impl module>`
- [ ] Commit: `feat(jobs): job detail ViewModel`

### Task 11: Job detail screen
**Serves:** R11, R12, NF1, NF3
**Files:** `feature/jobs/impl/src/detail/JobDetailRoute.kt`, `JobDetailContent.kt` and section composables (new), `JobsModule.kt`, `core/ui` strings

- [ ] Read every frame in `Jobs/Job detail/`. There's no Share action (design.md).
- [ ] `JobDetailRoute(jobId)`: the ViewModel with `parametersOf`, and effects (`OpenUrl` via `LocalUriHandler` with a toast if it throws, `GoBack` via `LocalNavigator`).
- [ ] `JobDetailContent(state, onBack, onToggleSave, onApply, onBrowseSimilar, onRetry)`: `Android254Scaffold`, `TopBar` "Job details" with back, a scrolling body (header, tags, Mono meta line, closed `InlineNote` and Browse similar roles, About the role, What you'll do, Stack, About <company>, sponsor row), and a `BottomActionBar` (Save/Saved, then Apply on company site or a disabled "Applications closed"). Loading uses `Skeleton`, and Error uses `StateMessage` with Try again.
- [ ] Wire `navigation<JobDetailKey> { key -> JobDetailRoute(JobId(key.jobId)) }`.
- [ ] Previews: the screen annotation with a `@PreviewParameter` provider for Default, Saved, Featured with sponsor, Applications closed, Loading and Error.
- [ ] Check: `./kotlin build -p android`; compare with the exports.
- [ ] Commit: `feat(jobs): job detail screen`

### Task 12: Pending real API
**Serves:** R14
**Files:** `.spec/ongoing/phase22-jobs/walkthrough.md`

- [ ] Confirm `shared/src/di/RepositoryModule.kt` still binds `FakeJobRepository`.
- [ ] Add "Pending real API" to the walkthrough: the five Jobs endpoints, and the contract changes from Task 1 (the new fields, the `employmentType` parameter, `totalCount`) for the backend team to accept under #115, plus the open Featured-salary rule.
- [ ] Check: read the section.
- [ ] Commit: `docs(jobs): list pending Jobs endpoints and contract changes`

### Task 13: Maestro Jobs flow
**Serves:** R15
**Files:** `.maestro/flows/jobs.yaml` (new), `.maestro/subflows/` (open Community if needed), `scripts/screenshots.sh`, `docs/screenshots.md`
**Skill:** device-screenshots

- [ ] Follow the device-screenshots skill and the existing flows.
- [ ] `jobs.yaml`: launch, Community → Jobs, then shots of the board, the Full-time chip on, a search with no results, a saved card, a job detail, and the closed fixture job's detail.
- [ ] Register it in `scripts/screenshots.sh` and `docs/screenshots.md`.
- [ ] Check: `maestro check-syntax .maestro/flows/jobs.yaml` and the script's `--dry-run`. Don't run it on a device or emulator without the maintainer's OK.
- [ ] Commit: `test(maestro): screenshot flow for Jobs`
