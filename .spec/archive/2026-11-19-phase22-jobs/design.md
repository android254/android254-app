# Phase 22: Design

### Community container in its own feature module
**Decision:** `feature/community` owns the Community root: a top bar with the app logo and "Community" (no hamburger), then the tab row. `feature/community/api` defines `CommunityTab` (a label, an order and a composable `Content()`). Each feature's `impl` contributes one through Koin, and `CommunityRoute` shows them sorted by order. The MVP has two tabs, Jobs then People. Content is added as a `CommunityTab` in its own phase. `shared` keeps the `CommunityRoot` key and registers `navigation<CommunityRoot> { CommunityRoute() }` in place of the placeholder.
**Why:** The maintainer chose a dedicated module. The drawer and Content are post-MVP (#147, #142). Features never depend on each other.
**Tradeoff:** One more module, and feature impls depend on `feature/community/api`. The Community-only placeholder supporting pane becomes unreachable. It stays registered.

### Job detail is a list-detail scene
**Decision (revised 2026-11-19, maintainer):** The board and `JobDetailKey(jobId)` form a list-detail scene. At Expanded, the board stays in the list pane and the detail opens beside it, as in `Expanded 840 · list-detail.png`. At Compact, detail opens as a single pane, and the logo and title move across with a shared-element transition.
**Why:** The maintainer pulled list-detail forward from M2 (#147), because the Expanded 840 frame already exists.
**Was:** No scene marker, full screen at every width, list-detail deferred to M2.

### Stay on fakes
**Decision:** Jobs stays bound to `FakeJobRepository`. The walkthrough lists the Jobs endpoints as pending.
**Why:** The backend hasn't confirmed the Jobs contract (#115), and this phase changes that contract.
**Tradeoff:** The real API is switched on in hardening (#130).

### Two board sections: "For your topics" and the full list
**Decision:** The board shows "For your topics" (the first two jobs from `observeJobs(query, filters + the member's topics)`, with See all) above the full list, "Kenya & remote · <n> open roles". See all adds the member's topics to the filters. When no job matches, the section shows "No matches this week" with Update topics, which selects the Profile tab until Profile has a topics screen. A guest, or a member with no topics, sees only the full list.
**Why:** It matches Figma (126:808, 206:23999). The repository already filters by topics.
**Tradeoff:** Two paged queries on one screen. The topics section reads only its first page.

### Employment type, seniority, responsibilities and company about on `Job`
**Decision:** `Job` gains `employmentType` (FullTime, PartTime, Contract, Internship), `seniority: Seniority?` (Junior, Mid, Senior, Lead), `responsibilities: List<JobResponsibility(title, detail)>` and `companyAbout: String?`. `JobFilters` gains `employmentTypes: Set<EmploymentType>`. The contract, network DTOs, Room entity, mappers, fixtures and fake change to match. The filter chips are the employment types plus the work modes. There is no location filter.
**Why:** Figma's chips (Full-time, Contract), card tags (Senior) and detail sections (What you'll do, About the company) have no source in the model. The maintainer chose these fields and no location filter.
**Tradeoff:** It's a contract change the backend team must accept (#115). Room stays at version 1 because the app is unreleased, so the entity changes in place.

### A total count for the job search
**Decision:** `GET /v1/jobs` adds `totalCount` to its paginated reply. `JobRepository.observeJobCount(query, filters): Flow<Int?>` emits it, or null when it's unknown (offline, or not loaded yet). The header shows "<n> open roles", or "Open roles" when the count is null.
**Why:** Figma shows "48 open roles", and cursor pages carry no total.
**Tradeoff:** One more contract field, and one more repository function for the fake and the real implementation.

### At most two Featured labels per list
**Decision:** The first two featured jobs in the full list show "Featured · Community sponsor". A later featured job shows as a standard card.
**Why:** README: "at most 2 per list, always labelled".
**Tradeoff:** The cap is applied by the UI on top of the paged list. It's a pure function and is tested.

### Card copy fallbacks
**Decision:** A job with no salary range shows "COMPETITIVE". No results reads "No <type> roles match “<query>”" (the type only when exactly one employment type is selected), "No roles match “<query>”", or "No roles match these filters". Its body drops Figma's job-alerts sentence. Clear search and filters resets both.
**Why:** There's no salary note in the model, and no job alerts feature.
**Tradeoff:** The copy is a little less specific than Figma's.

### Community hiring promo card
**Decision:** The full list shows a `PromoCard` ("Community hiring · Free", "Hiring Android talent?", Post a role) after its third job. Post a role opens a fixed URL from one constant in `feature/jobs/impl`.
**Why:** It's in Figma. Posting roles isn't in the MVP, so it links out.
**Tradeoff:** The URL is a constant. The maintainer supplies it before Task 9.

### Browse similar roles
**Decision:** On a closed job, Browse similar roles sets the board's filters to that job's topics and goes back. A `JobBoardFilterRequests` single in `feature/jobs/impl` (a `MutableStateFlow<JobFilters?>`) carries the request, and the board ViewModel consumes it and then clears it.
**Why:** Navigation 3 has no result passing between entries in this project. A shared holder is the smallest working mechanism.
**Tradeoff:** It's a process-scoped holder, so a request is lost on process death, which is harmless.

### No Share on job detail
**Decision:** Job detail has no Share action.
**Why:** `core/platform` has no share sheet and there's no job deep link.
**Tradeoff:** It's a gap from Figma. It returns when both exist.

### Apply opens the link through Compose's `LocalUriHandler`
**Decision:** The Route opens `Job.applyUrl`, and the promo URL, with `LocalUriHandler`. `core/platform` doesn't change.
**Why:** `LocalUriHandler` is multiplatform.
**Tradeoff:** If no app can open the link, the user sees a toast.
