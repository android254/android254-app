# Phase 22: Walkthrough

## Current state

- Tasks 1–12 done: the Job data path, `TabRow`, the `JobCard` additions, the Community root, the Jobs skeleton (`feature/jobs/jobs-{api,impl}`), the card mapping with the featured cap and promo slot, the board and detail ViewModels and screens, and the "Pending real API" section.
- Decision (maintainer, 2026-11-19): feature module dirs are prefixed (`<feature>-api`, `<feature>-impl`) because Amper module names must be unique. Talks gets renamed to `talks-api`/`talks-impl` in its own commit before Task 6, and Jobs uses `jobs-api`/`jobs-impl`.
- Open: the TabRow, JobCard, Community, job board and job detail previews haven't been rendered or compared with Figma.
- Open (maintainer): Community's top bar is a private `CommunityTopBar`, because `TopBar` can't show the logo with no nav icon. A shared `AppTopBar` may suit Home, Events and Profile later. The placeholder's supporting-pane demo is no longer reachable from the UI.
- Known environment issue: Xcode is uninstalled, so the module-scoped `-m` checks fail. Use `-p android --include-module=...` (`-p android -m ui` works).
- Talks is renamed to `talks-api`/`talks-impl`. tasks.md and design.md still use the old names (`feature/jobs/api`, `impl`, `<jobs impl module>`): read them as `jobs-api`/`jobs-impl`.
- Open (maintainer): confirm `POST_A_ROLE_URL` (currently a guess, `https://android254.com/jobs/post`, with a TODO).
- Open: the salary is KES only, and fractions truncate (8.5K shows as 8K), because `Money` has no currency.
- Open: board job cards show initials, not logos (the detail header loads `logoUrl` through `Avatar`). `JobCard` takes only a `Painter`, and jobs-impl has no Coil. Showing logos needs a URL overload on `JobCard` in core/ui.
- Open: no test resolves `JobBoardViewModel` or `JobDetailViewModel` through Koin, so a wiring break shows up only at runtime.
- Open (maintainer): the sponsor row's second line ("More roles, member offers and talks") is invented, because the model has no role count. Figma says "2 more roles…".
- Open (maintainer): the Featured-salary rule is only in contract.md (Open), requirements.md and `Job.kt`'s `init`, not in spec.md or design.md.
- Device testing (maintainer) turned up: empty filter chips, a duplicated work mode in the company line, and off-centre initials on detail. All three are fixed. Chips and company line are confirmed on the phone, and the initials still need a re-check. Two requests: list-detail at Expanded, pulled into this phase (design.md revised), and a shared logo+title transition from board to detail, with the shared setup in core.
- `Chip`, `Button` and `StatusBadge` are plain wrap-content rows with no weighted label (maintainer's direction, after the `LabelWidth` approach drew tiny circles with spilling labels on the phone). Waiting on a re-check on the phone. `SettingsRow` and `SponsorRow` still use a weighted label, but they're full-width, so the risk is low.
- List-detail is in: Community is the list pane and job detail the detail pane, from 600dp (rail). Detail has a back arrow at every width. The empty detail pane shows a centred placeholder whose copy follows the selected Community tab. Needs a check on the unfolded Fold.
- The shared logo and title transition is in (single pane only). Needs a check on the folded Fold, including Back.
- Next: Task 13 (Maestro Jobs flow) once the maintainer re-tests. Don't run it on a device without the maintainer's OK.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain` and `--include-module=testing`; `./kotlin build -p android`.
- Task 2: `./kotlin test -p android --include-module=network`, `--include-module=local`, `--include-module=data`.
- Task 12: read "Pending real API" below. `shared/src/di/RepositoryModule.kt:54` still binds `FakeJobRepository`.
- Task 11: `./kotlin build -p android`; `./kotlin test -p android --include-module=jobs-impl --include-module=ui`. Compare the `JobDetailContent` previews (Default, Saved, Featured with sponsor, Applications closed, Loading, Error) with `~/Desktop/Figma exports/Jobs/Job detail/`. On a device, tapping a job opens its detail.
- Task 10: `./kotlin test -p android --include-module=jobs-impl` (52 tests, 13 in `JobDetailViewModelTest`).
- Task 9: `./kotlin build -p android`. Compare the `JobBoardContent` previews (Default, For you no matches, Loading, No results, Error, Offline) with `~/Desktop/Figma exports/Jobs/Job board/`. On a device, Community → Jobs shows the board.
- Task 8: `./kotlin test -p android --include-module=jobs-impl` (39 tests, including `JobBoardViewModelTest` and `BoardMessageTest`).
- Task 7: `./kotlin test -p android --include-module=jobs-impl` (14 tests in `JobCardModelTest.kt`).
- Task 6: `./kotlin build -p android`. Community shows the Jobs and People tabs, and Jobs shows a "coming soon" placeholder.
- Task 5: `./kotlin test -p android --include-module=community-impl`; `./kotlin build -p android`. Check the `CommunityContent` previews (two tabs, one tab) against `Community/Content tab/Default.png`.
- Task 4: `./kotlin build -p android -m ui`; `./kotlin test -p android --include-module=ui`. Check `JobCardFeaturedVerifiedPreview` against the Kasha Health card in `Jobs/Job board/Default · Full scroll.png`.
- Task 3: `./kotlin build -p android -m ui`. Check the TabRow previews (2 and 3 tabs, interactive, reduce motion) against `Community/Content tab/Default.png` and `Dark.png`.

## Pending real API

The app still reads Jobs from `FakeJobRepository` (`RepositoryModule` binds it). The real API is switched on in hardening (#130). The backend team has to confirm the endpoints and contract changes below under #115. Source: `docs/api/contract.md` → Jobs.

Endpoints the real `JobRepository` needs:

- `GET /v1/jobs?q=&workMode=&employmentType=&topic=&featuredOnly=&cursor=&limit=` (Public). Paginated `Job` plus `totalCount`, ordered Featured first, then newest `postedAt` first.
- `GET /v1/jobs/{id}` (Public). Returns a `Job`. `NOT_FOUND` on a miss.
- `GET /v1/me/saved-jobs` (Token). Returns `{ "items": [ "job_12" ] }`, unordered.
- `PUT /v1/me/saved-jobs/{id}` (Token). Returns `204`. `NOT_FOUND` on a miss.
- `DELETE /v1/me/saved-jobs/{id}` (Token). Returns `204`. `NOT_FOUND` on a miss.

Contract changes from Task 1 (changelog 2026-11-19), which the backend must accept:

- `GET /v1/jobs` takes `employmentType` as a repeatable query parameter: `FULL_TIME`, `PART_TIME`, `CONTRACT` or `INTERNSHIP`.
- `GET /v1/jobs` replies with `totalCount`, the number of jobs matching the search and filters across all pages. `observeJobCount` reads it.
- Every `Job` carries `employmentType` (required), `seniority` (nullable: `JUNIOR`, `MID`, `SENIOR`, `LEAD`), `responsibilities` (a list of `{ title, detail? }`) and `companyAbout` (nullable).

Open rule (contract, Jobs): a `FEATURED` job must have a `salaryRange`, and the app rejects one without it (`Job` throws in its `init`). The backend must enforce the same rule. The open question is whether the backend does, and what it sends for a featured job with no salary. The spec and design docs don't record this rule, so the contract is the only source.

Not part of the API, but still open: `POST_A_ROLE_URL` is a guess and needs the maintainer's confirmation (a TODO in `jobs-impl`).

## Changes by task

### Task 1: Job model, contract and fake
- `core/domain`: the new enums (`EmploymentType`, `Seniority`), `JobResponsibility`, the four `Job` fields, `JobFilters.employmentTypes`, and `JobRepository.observeJobCount`, all with KDoc. The `observeJobs` KDoc now says pages come from the network.
- `docs/api/contract.md`: the `employmentType` query parameter, `totalCount`, the new fields and enums, an Open line, and a 2026-11-19 changelog entry.
- `core/testing`: fixtures in `CommunityFixtures.kt` cover every enum value (savanna and pwani have responsibilities and `companyAbout`). `FakeJobRepository` filters by employment type and counts matches. 6 new tests in `FakeJobRepositoryTest`.
- `core/data`: placeholder mapping (FullTime, null seniority, empty responsibilities, null `companyAbout`) and `observeJobCount = flowOf(null)`, both commented as Task 2 work.
- NOTE: the `observeJobs` KDoc says network, but `OfflineFirstJobRepository` still reads the local cache. Task 2 should align it.
- Escalated to Sonnet (planned: heavy task).

### Task 2: Job network, local and data
- `core/network`: `JobDto` has the four fields and their enums. `JobsApi` sends `employmentType` as a repeated parameter. `totalCount` is a defaulted `Int? = null` on the shared `PageDto`, not a separate jobs page type, so `NetworkPagingSource` is unchanged. Fixtures and the contract test are updated.
- `core/local`: `JobEntity` has the new columns, with responsibilities stored as one JSON array string. There's no exported schema (`exportSchema = false`), so the DB version is unchanged.
- `core/data`: the mappers carry the fields both ways, replacing Task 1's placeholders. `observeJobCount` fetches page 1 with `limit = 1` and emits `totalCount`, or null on failure. It stores nothing. The `OfflineFirstJobRepository` KDoc now says search reads from the network.
- NOTE: `observeJobCount` emits once and doesn't refresh until it's collected again.
- NOTE: the imports in `JobMappers.kt` may be out of order. `scripts/lint.sh` wasn't run.
- Escalated to Sonnet (planned: heavy task).

### Task 3: TabRow component
- `core/ui/src/components/TabRow.kt` (new): equal-width tabs, `Role.Tab` with selected semantics through `selectable`, and an indicator animated with `motion.spatial()`. Previews cover 2 and 3 tabs, interactive and reduce motion.
- The indicator is as wide as the selected label (measured with `positionInRoot`), not the whole tab. Focus ring and state layer sit on a padded pill around the label, as in `SegmentedButton`.
- `Android254Sizes.tabIndicatorHeight = 3.dp` added. `core/ui/README.md` has a new `### TabRow` section.
- NOTE: previews not rendered, and the layout wasn't compared with the Figma frames. Lint not run, so the import order may be off.

### Task 4: Featured label and Verified check on JobCard
- `JobCard` has `featuredLabel: String? = null` (a star and a primary Mono overline above the header) and `verified: Boolean = false` (a 16dp check after the company line, described by the new string `job_verified`, "Verified company"). The defaults leave the card unchanged.
- New `JobCardFeaturedVerifiedPreview`. The README documents both and no longer lists them under "Not built from Figma yet".
- Lint clean-up of earlier tasks: import order in `TabRow.kt`, `JobMappers.kt` and `JobsApiContractTest.kt`; the TabRow preview strings are now consts; an unused import was removed from `OfflineFirstJobRepositoryTest.kt`.
- NOTE: the task asks for a check-badge icon, but the code uses `Android254Icons.CheckCircle`, the closest icon the catalog has.
- Needed one fix round, for lint findings left from Tasks 2–3.

### Task 5: feature/community and the Community root
- New `feature/community/community-api` (`CommunityTab` with KDoc) and `community-impl` (`orderedTabs`, `PeoplePlaceholderTab`, `CommunityRoute`, `CommunityContent`, `communityModule`). Test: `CommunityTabsTest` (2 tests).
- `shared` registers `navigation<CommunityRoot> { CommunityRoute() }` and includes `communityModule`. There are three new People strings in core/ui.
- `CommunityContent` shows the TabRow only with 2 or more tabs (TabRow needs at least 2). Until Task 6, only People is registered.
- The top bar is a private `CommunityTopBar` (`AppLogo` plus a "Community" heading), because `TopBar` always reserves the nav-icon gap. It uses `screenMargin` padding where `TopBar` uses `space4`.
- NOTE: the old Community placeholder's supporting-pane demo is no longer reachable from the UI. `PlaceholderSupporting` is still registered and tested. The debug menu is unaffected (it's on Profile).
- NOTE: `CommunityRoute` would throw if no tabs were bound. People is always bound.

### Talks module rename (outside the plan, maintainer decision)
- `git mv` from `feature/talks/{api,impl}` to `feature/talks/talks-{api,impl}`. `project.yaml`, `shared/module.yaml`, and the moduleIds (`:feature:talks:talks-impl`, `:feature:community:community-impl`) are updated. `docs/architecture.md` documents the `<name>-api` and `<name>-impl` convention, and `docs/requirements.md` is updated.
- Build, the talks-impl tests (51) and lint pass. Reviewed: no stale references outside `.spec/` and `articles/`.

### Task 6: feature/jobs skeleton
- New `feature/jobs/jobs-api` (`JobDetailKey`, `jobsKeyRegistration` in `JobsKeys.kt`) and `jobs-impl` (`JobsCommunityTab` order 10, `JobBoardFilterRequests`, `jobsModule`, an internal `JobDetailPlaceholder` for the placeholder `navigation<JobDetailKey>`). `appModule` includes `jobsModule`, and `shared/module.yaml` lists both modules.
- New core/ui strings: `JobsLabel`, `JobsSoonTitle`, `JobsSoonBody`.
- `POST_A_ROLE_URL = "https://android254.com/jobs/post"` is a guess, marked with `// TODO(maintainer): confirm URL`.
- NOTE: `JobsKeys.kt` suppresses detekt `MatchingDeclarationName` because it holds only one key. Its comment says "like TalksKeys.kt", which is misleading. Renaming the file to `JobDetailKey.kt` would remove the suppression.

### Task 7: Card mapping, the featured cap and the promo slot
- `feature/jobs/jobs-impl/src/board/JobCardModel.kt`: `JobCardModel`, `JobLabels`, `Job.toCardModel(now, featured, labels)`. `BoardItems.kt`: `featuredJobIds(max = 2)`, `PROMO_AFTER_INDEX = 2`, `shouldShowPromoAfter`. 14 tests (`JobCardModelTest`, `BoardItemsTest`). jobs-impl now has a test dependency on `core/testing`.
- Posted age: under 1h shows TODAY, 1–23h nH AGO, under 7 days nD AGO, otherwise nW AGO. `JobLabels` carries the age templates with a `{count}` token. Initials are the first letters of the first two words.
- Salary is built in code as "KES <min>K – <max>K / MO" (cents / 100,000). New core/ui strings cover the featured label, work modes, Remote OK, employment types, seniority (for Task 11), COMPETITIVE and the age templates.
- NOTE (reviewer, compared with Figma): copy and tags match. Figma's company line has the work mode in lowercase ("Nairobi, hybrid"), but the mapping reuses the capitalised tag labels.
- NOTE: `Money` has no currency, so Figma's "USD 6K – 8.5K" can't be produced, and fractional thousands truncate.

### Task 8: Job board ViewModel
- New `board/JobBoardViewModel.kt`, `JobBoardUiState.kt`, `BoardMessage.kt`, and the tests `JobBoardViewModelTest` and `BoardMessageTest` (39 tests in jobs-impl). The module gained paging, Koin ViewModel, lifecycle and test dependencies.
- The card strings come from the Route through `JobBoardEvent.LabelsResolved(JobLabels)`, since the ViewModel can't resolve resources. Offline comes from `ConnectivityMonitor`. `NoResults` carries a `NoResultsTitle` (TypeAndQuery, Query, Filters).
- The count and For you re-collect on a debounced query change, a filter change and Retry, which closes Task 2's refresh gap. Retry also re-keys `jobs`. For you reads its first two jobs through `PagingDataPresenter`, uses the member's topics in place of the filter topics, and hides the section on a load error.
- The featured cap is a counter per `PagingData`. It stays stable across rotation (`cachedIn`) and refresh (a new counter), as long as there's no prepend.
- Registered with a lambda (comment: the defaulted `clock` has no binding), not `viewModelOf`, which would throw at runtime.
- One fix round, for the Koin registration. The optional Koin resolution test was skipped.

### Task 9: Job board screen and states
- New `board/JobBoardRoute.kt`, `JobBoardContent.kt` and `JobBoardSections.kt`. `JobsCommunityTab` now shows `JobBoardRoute()`. jobs-impl gained `paging.compose`, and core/ui gained 27 `jobs_*` strings.
- The Route sends `LabelsResolved` from a `LaunchedEffect`, calls `boardMessage`, and handles the effects: navigate to `JobDetailKey`, select the Profile tab, open a URL with `LocalUriHandler` (a toast if it throws), and the sign-in and save-failed toasts.
- Content is one `LazyColumn`: `SearchField` (Filters scrolls the chip row to the start), 7 chips, For you, the "KENYA & REMOTE" header with the count, the cards with the `PromoCard` (Warning badge, as in Figma) after index 2, an append footer, and skeletons or a `StateMessage`. The previews use one `@PreviewParameter` provider that covers every listed state.
- Figma's "Nairobi" city chip is left out, because it isn't in R6. Logos show as initials.
- One fix round: `forYouItems` now takes only `forYou`, `myTopics` and `savedIds`.

### Task 10: Job detail ViewModel
- New `detail/JobDetailUiState.kt` (sealed Loading, Error, Loaded, plus `SponsorRow(name, websiteUrl)`), `detail/JobDetailViewModel.kt`, and `JobDetailViewModelTest` (13 tests). jobs-impl gained kotlinx.datetime.
- Registered as `viewModel { params -> JobDetailViewModel(params.get(), get(), get(), get()) }`, with a comment (jobId comes from `parametersOf`, and the defaulted clock has no binding).
- Like the board, it takes `LabelsResolved(JobLabels)`. `featured` is `placement is Featured`, with no cap of two, which is a board-only rule. `closedOn` is the `closesAt` date in Nairobi time, so a 21:00Z close shows the next day.
- `job_opened` is logged once per ViewModel, on the first successful load, Retry included. A guest save emits `SignInToSave` and a failed save emits `SaveFailed`, and neither logs an event.
- NOTE: optional tests not written: Loading holds until `LabelsResolved`, and a failed load followed by Retry.

### Task 11: Job detail screen
- New `detail/JobDetailRoute.kt`, `JobDetailContent.kt` and `JobDetailSections.kt`. `navigation<JobDetailKey>` now opens `JobDetailRoute(JobId(key.jobId))`, and `JobDetailPlaceholder.kt` is deleted. `rememberJobLabels` in `JobBoardRoute.kt` is now internal and shared by both screens.
- core/ui `BottomActionBar` (two-action) gained the optional `secondaryIcon` and `primaryTrailingIcon` (the defaults are unchanged, and the README is updated), for a bookmark on Save and open-in-new on Apply. There are 17 new `jobs_detail_*` strings, and the unused `jobs_soon_*` strings are removed.
- There's no Share action, as design.md says. Header tags are the card's first two tags plus seniority, as in Figma. "CLOSED 28 JAN" uses the first three letters of the English month name. Content takes an extra `onOpenSponsor`, which opens the sponsor website.
- The sponsor label is "VERIFIED COMPANY · COMMUNITY SPONSOR" (R11). The second line's copy is invented. The header `Avatar` loads `logoUrl` and falls back to initials.
- One fix round: dead strings removed, the sponsor label set to R11's wording, and the logo URL passed through.
- NOTE: there's no `BottomActionBar` preview with the new params. The detail previews cover them indirectly.

### Task 12: Pending real API
- Added "Pending real API" to this walkthrough: the five Jobs endpoints, Task 1's contract changes (`employmentType`, `totalCount`, the four Job fields and enums) for the backend under #115, the open Featured-salary rule, and the `POST_A_ROLE_URL` guess (not part of the API).
- Confirmed `RepositoryModule` still binds `FakeJobRepository`.
- NOTE: the Featured-salary rule isn't recorded in spec.md or design.md. Its sources are contract.md (Open), requirements.md and the `require` in `Job.kt`.

### Fix: empty filter chips (device testing)
- Cause: the `Chip` label had `Modifier.weight(1f, fill = false)`. In a `LazyRow`, the parent width is unbounded, so the weighted label measured to zero width and the chips drew as empty pills.
- Fix in `core/ui/src/components/Chip.kt`: `BoxWithConstraints` applies the weight only when the width is bounded, so the bounded and ellipsis behaviour is unchanged. The README Chip section is updated. New `ChipScrollingRowPreview`.
- NOTE: `BoxWithConstraints` subcomposes each chip. A `Modifier.layout` check would be cheaper, if that ever matters.

### Fix: label collapse in Button, StatusBadge and Chip, without subcomposition
- The `BoxWithConstraints` from the first Chip fix (5383342) is gone. It's a `SubcomposeLayout`, so it would crash under `IntrinsicSize` (SelectableCard's StatusBadge inside PitchStep's `height(IntrinsicSize.Min)` Row).
- New internal `Modifier.naturalWidthWhenUnbounded()` (`core/ui/src/components/LabelWidth.kt`) turns a max width of 0 into Infinity. A Row hands a weighted child a max of 0 when the Row's own width is unbounded (checked in foundation-layout 1.10.2 `RowColumnMeasurePolicy`). Button and Chip use it on their weighted label. StatusBadge's label isn't weighted any more, because it's the last child.
- The structure and modifiers match the pre-fix code apart from the label. There are new scrolling-row and `IntrinsicSize` previews for all three, and the README is updated.
- NOTE: in a bounded Row where the icons use all the width, the label now spills at natural width instead of collapsing. That's rare.
- NOTE: core/ui has no compose UI-test setup, so the previews are compiled but not rendered.

### Fix: Chip and Button as plain wrap-content rows (device testing)
- On the phone, 4ff9f97 drew each chip as a tiny circle with its label spilling across the next. `naturalWidthWhenUnbounded` measured the label at natural width but reported a clamped size of 0.
- Maintainer's direction: `Chip` is a plain wrap-content `Row` (padding, shape, border, background) with `animateContentSize(motion.spatial())`, which snaps under reduce motion. The selected check fades and scales, and the content-size animation drives the width. Colours animate on selection.
- `Button`'s label isn't weighted any more. `StatusBadge` was already unweighted. `LabelWidth.kt` is deleted. `ChipSelectedPairPreview` is added, and the scrolling-row and IntrinsicSize previews are kept. The README is updated.
- NOTE: a long label in a narrow bounded parent can now push a trailing element (the Chip count) out instead of truncating. The README says so.

### Fix: company line duplicates the work mode (device testing)
- "Pwani Labs · Remote, Kenya, Remote" now reads "Pwani Labs · Remote, Kenya". The work mode is skipped when the location already names it (lowercase, non-alphanumerics stripped). Otherwise it's appended in Figma's lowercase ("Nairobi, hybrid", "on-site") from three new strings (`jobs_company_line_*`) carried in `JobLabels`.
- Detail uses the same company line. Tests in `JobCardModelTest`, and the previews are updated.
- NOTE: it's a plain substring match, so a location such as "Remoteville" would hide the mode. No real location does this today. A word-boundary match would be stricter.

### Fix: Avatar initials off-centre while an image loads or fails (device testing)
- Job detail's header Avatar drew "SC" clipped at the circle's top-left. Coil 3.6.3's `SubcomposeAsyncImage` puts its loading and error slots in a Box with `propagateMinConstraints = true`, so the bare initials `Text` filled the whole circle and drew at its top-left. The Savanna and Pwani fixtures have fake logo URLs, so the request fails and the error slot shows.
- Fix in `core/ui/src/components/Avatar.kt`: the slots wrap `AvatarFallback` in a private `AvatarFallbackSlot` (fillMaxSize, Center). The `model = null` path and the success path are unchanged. The Talks panel, invite and details screens use the same overload, so they get the fix too. There are new previews (`AvatarModelNullPreview`, `AvatarCoilSlotPreview`), and the README is updated.

### Scope addition: Jobs list-detail
- `CommunityRoot` changed from `MainPaneKey` to `ListPaneKey`, and `JobDetailKey` is now a `DetailPaneKey`. This reuses the list-detail strategy Events uses. The Community top bar and TabRow stay in the list pane, as in the 840 frame. Pushing a job replaces the open detail.
- (Superseded, see the next entries) A `LocalMultiPane` hid the back arrow beside the list. The maintainer asked for it back, and `LocalMultiPane` is removed.
- `shared/test/AppModuleTest.kt`: the entry-installer count goes from 12 to 13. It was already failing, because Task 6's jobs entry was never counted (the earlier task checks didn't run shared tests).
- Not built: a selected-card style (Figma has none) and Share (design.md says no). The empty-detail placeholder was added later, see below. The TopBar keeps its 48dp gap without a back arrow, so the title sits slightly right of Figma's.
- NOTE: `PlaceholderSupporting` can't sit beside Community any more, and was already unreachable from the UI.

### Scope addition: shared logo and title transition
- core/ui `motion/SharedElement.kt`: `Modifier.sharedMorph(key, kind)` plus `LocalSharedTransitionScope` and `LocalSharedVisibilityScope`. It's a no-op with no key, no scope (previews) or reduce motion, and it uses `motion.spatial()`. `shared/src/navigation/SharedElementHost.kt` wraps `NavDisplay` in a `SharedTransitionLayout`, with the scope null when `layout == Rail` (two panes). An entry decorator maps Nav3 1.2.0's `LocalNavAnimatedContentScope` and is added after the default decorators.
- Keys: `job-logo-<id>` and `job-title-<id>`. `JobBoardContent` remembers the tapped card (`openedCard`, "for-you-<id>" or "list-<id>"), and only that card carries the keys, so a job shown in both sections can't clash and Back lands on the right card. Deep links get no morph. Test: `JobSharedKeysTest`.
- The logo uses `sharedBounds` with a cross-fade (board rounded square to detail circle, with no custom shape clip). The title uses `sharedBounds` with `scaleToBounds`. `JobCard` gained `logoModifier` and `titleModifier`. The README covers JobCard and a new Motion "Shared elements" section.
- NOTE: the two-pane gate covers the whole app. If Talks or Events want multi-pane morphs later, the gate needs to move to each use. `openedCard` is never cleared, which is harmless. Predictive back wasn't tested.

### Fix: back arrow in the detail pane and an empty-pane placeholder (device testing)
- Maintainer: Job details keeps its back arrow at two-pane width (overriding the 840 frame). It closes the detail and leaves the board. `JobDetailContent.onBack` is non-null again, and `LocalMultiPane` and `JobDetailBesideBoardPreview` are removed.
- New `Module.navigation<K>(detailPlaceholder = …)` in core/navigation. For a `ListPaneKey` it maps to `ListDetailSceneStrategy.listPane(detailPlaceholder = …)`, so existing call sites are unchanged. It's wired for `CommunityRoot` only. Events can add one later.
- `shared/src/navigation/DetailPlaceholder.kt` is a `StateMessage` with generic copy ("Nothing selected" / "Choose an item from the list to see the details here."). It's generic because Community holds both the Jobs and People tabs. The copy is an assumption, since there's no Figma frame. It shows only at two-pane width with no detail open.
- NOTE: no test covers the `detailPlaceholder` metadata (`KoinNavigationTest` covers only plain registrations). Move `DetailPlaceholder` to core/ui once a second feature uses it.

### Fix: placeholder centred and tab-aware (device testing)
- The placeholder sat at the top of the pane under the status bar. It's now centred inside an `Android254Scaffold`. The maintainer found the generic copy too generic, so it now follows the tab: Jobs shows "Pick a role" / "Choose a job to see the role, its stack and how to apply.", and People shows "Pick a member" / "Choose someone to see their profile." The copy is an assumption, since there's no Figma frame.
- The shell moved to core/ui as `DetailPlaceholder(title, body, icon)`, with a preview and a README section. The shared version and its generic strings are deleted. `CommunityTab` gained an abstract `DetailPlaceholder()`, which both tabs implement.
- New `CommunitySelection`, an internal Koin `singleOf` holding the selected index as `mutableIntState`. `CommunityRoute` keeps its `rememberSaveable` index and writes it to the holder on change and on restore. `CommunityDetailPlaceholder` reads it. 4 tests in `CommunitySelectionTest`.
- NOTE: after process death, the first tab's copy can show for about a frame. The holder is process-wide, which is fine while there's one Community root.

### Fix: focus ring only for keyboard navigation (device testing)
- On the Fold, the Jobs SearchField showed its focus ring with no user action. Compose gives the first focusable text field focus when the window gains focus, and `Modifier.focusRing` drew the ring for any focus.
- Fix in `core/ui/src/theme/FocusRing.kt`: the ring draws only when `LocalInputModeManager.current.inputMode == InputMode.Keyboard`, or in `LocalInspectionMode`, so previews and screenshot tests that force focus still show it. That covers all 16 callers. It's Material's focus-visible behaviour, and TalkBack keeps its own highlight. The README Focus ring section has a new "Input mode" bullet.
- The search field's auto-focus caret has a best-guess fix (see the next entry), waiting on a check on the phone.

### Fix: board clears auto-focus on touch (best guess, device testing)
- The search field showed a caret with nothing tapped. No app code requests focus, so Compose assigns it to the first text field, probably when the scene lays out the board. The mechanism isn't confirmed on a device. The maintainer chose a best-guess fix.
- `JobBoardRoute`: `LaunchedEffect(Unit) { withFrameNanos {}; if (inputMode == Touch) focusManager.clearFocus() }`, once per route entry. Keyboard Tab and tap-to-focus are unaffected.
- NOTE: `clearFocus` covers the whole window. If the board re-enters composition while the user types in the detail pane (e.g. a width change at Expanded), it would drop that focus. The caret may also show for one frame.

## Deviations from spec

- Module directories (R3): `feature/community/community-api` and `community-impl`, not `api`/`impl`, because Amper module names must be unique and Talks already uses `api`/`impl`. The maintainer chose prefixed names for every feature, and Talks is renamed to match.
- Offline copy (R9): there's no Offline frame or spec copy, so the title and body ("You're offline / Reconnect to see the latest roles…") are the implementer's wording. Please confirm them.
- List-detail (R11, design.md): pulled forward from M2 (#147) by the maintainer on 2026-11-19. Job detail opens beside the board at Expanded and as a single pane with a shared-element transition at Compact.
- Shared-element transition from board to detail (maintainer request, 2026-11-19). It wasn't in the spec.
- Job detail has a back arrow at two-pane width, and the empty detail pane shows a placeholder (maintainer, 2026-11-19). Figma's 840 frame shows neither.
