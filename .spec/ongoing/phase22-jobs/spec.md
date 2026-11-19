# Phase 22: Specification

Design source: `~/Desktop/Figma exports/Jobs/Job board/`, `~/Desktop/Figma exports/Jobs/Job detail/`, and the tab row and top bar in `~/Desktop/Figma exports/Community/Content tab/`.

## Requirements

### R1. TabRow component
- `core/ui` has a `TabRow` for two or more tabs that matches the tab row in the Community frames: equal-width tabs, a selected indicator under the label, and selected and unselected label colours from theme roles.
- Each tab is at least 48dp tall, labels wrap at 200% font, and TalkBack announces each as a tab with its selected state.
- The indicator moves on the spatial spring and snaps under reduce motion.
- `core/ui/README.md` documents it.
- **Check:** `TabRow` previews (component annotation, interactive, reduce motion); README entry.

### R2. JobCard Featured label and Verified check
- `JobCard` takes `featuredLabel: String? = null` and `verified: Boolean = false`. The label sits above the header with a star icon, as in Job board Default. The verified check sits after the company line. With the defaults, the card is unchanged.
- `core/ui/README.md` no longer lists either as not built.
- **Check:** `JobCard` previews with and without both; README updated.

### R3. Community root
- Tapping Community shows `CommunityRoute`: an `Android254Scaffold` with a top bar (the app logo and "Community"), the `TabRow`, and the selected tab's content.
- Tabs come from every `CommunityTab` in Koin, sorted by `order`: Jobs (10), then People (20). People is a placeholder owned by `feature/community`.
- The selected tab survives rotation and process death.
- **Check:** a unit test of the tab ordering; `CommunityContent` previews; on a device, Community shows Jobs · People.

### R4. Job model, contract and data
- `Job` has `employmentType`, `seniority?`, `responsibilities` and `companyAbout?`. `JobFilters` has `employmentTypes`. `JobRepository.observeJobCount(query, filters): Flow<Int?>` emits the total for a search, or null when it's unknown.
- `docs/api/contract.md` → Jobs documents the new fields, the `employmentType` query parameter and `totalCount`, with a changelog entry. The network DTOs, Room entity, mappers, `Fixtures`, `FakeJobRepository` and `OfflineFirstJobRepository` all carry them.
- **Check:** `core/domain`, `core/network`, `core/local`, `core/data` and `core/testing` tests pass, including new mapping and filter tests.

### R5. Job card presentation
- Company line `"<company> · <location>, <work mode>"`, as in Figma.
- Tags: the work mode ("Remote OK" when Remote, highlighted), the employment type, then the first topic.
- Salary `"<CUR> <min>K – <max>K / MO"`, or "COMPETITIVE" when there's no range.
- Posted age: "TODAY", "<n>D AGO" or "<n>W AGO", or "<n>H AGO" under a day.
- Logo initials from the company name. The Verified check shows for featured jobs.
- **Check:** unit tests of the mapping functions with fixed instants.

### R6. Search and filter chips
- A `SearchField` ("Search roles or skills") with its Filters toggle showing the applied count, then a scrolling row of Filter `Chip`s: Full-time, Part-time, Contract, Internship, Remote, Hybrid and On-site. Chips toggle `JobFilters.employmentTypes` and `workModes`.
- Typing updates results after a 300ms debounce. Chips update them at once. The Filters toggle has no sheet in this phase. It scrolls the chip row into view.
- **Check:** ViewModel tests on `FakeJobRepository` assert the query, the filters, the count and the matching jobs.

### R7. For your topics
- For a signed-in member with topics: an overline listing their topics (e.g. "COMPOSE · KMP · COROUTINES"), "For your topics" with See all, and the first two jobs matching the search, the chips and the member's topics.
- See all adds the member's topics to the filters.
- With no match, it shows the "No matches this week" `InlineNote` and Update topics, which selects the Profile tab.
- A guest, or a member with no topics, doesn't see the section.
- **Check:** ViewModel tests for a member with matches, a member without matches, and a guest.

### R8. Full list, Featured roles and the promo card
- The overline "KENYA & REMOTE", then "<n> open roles" from `observeJobCount`, or "Open roles" when it's null.
- The jobs follow in repository order. At most the first two featured jobs carry "Featured · Community sponsor".
- After the third job, a `PromoCard` (Community hiring · Free, "Hiring Android talent?", Post a role) opens the promo URL.
- **Check:** a unit test that exactly the first two of three featured jobs are labelled; a test of where the promo sits; previews.

### R9. Board states
- Default, Loading (skeleton cards), No results, Error ("Couldn't load roles", with the body and Try again from Figma), Offline, Dark and 200% font, matching the exports.
- No results copy follows design.md → Card copy fallbacks, with Clear search and filters.
- **Check:** `JobBoardContent` previews through a `@PreviewParameter` provider covering every state; ViewModel tests for which state each `LoadState`, query and filter combination emits.

### R10. Save a job
- The bookmark on a card and Save on detail call `setSaved`. The saved state comes from `observeSavedJobIds`.
- A guest gets "Sign in to save jobs". A failure gets "Couldn't save the job. Try again." Neither changes the saved state.
- **Check:** ViewModel tests for a member save, a guest save and a failed save.

### R11. Job detail
- `JobDetailKey(jobId)` shows Job detail Default and Full scroll: a top bar "Job details" with back (no Share), the logo, title, company line with the Verified check (featured), tags (work mode, employment type, seniority), and a Mono meta line ("<salary> · POSTED <age>").
- Sections follow, each hidden when empty: About the role (`description`), What you'll do (`responsibilities` as a check list), Stack (topics as chips), About <company> (`companyAbout`), and for featured jobs the sponsor row ("VERIFIED COMPANY · COMMUNITY SPONSOR", the sponsor name, the website when there is one).
- A bottom bar has Save or Saved, and Apply on company site, which opens `applyUrl`.
- Loading and Error ("Couldn't load this role", Try again) states.
- **Check:** `JobDetailContent` previews for Default, Saved, Featured, Applications closed, Loading and Error; ViewModel tests.

### R12. Applications closed
- When `jobStatus(job, now)` is `Closed`, the meta line reads "CLOSED <d MMM>" (or "CLOSED" with no `closesAt`). An `InlineNote` "Applications closed" says "<company> isn't taking applications for this role any more. Similar roles are on the job board.", with Browse similar roles under it. The Apply button is disabled and reads "Applications closed". Save still works.
- Browse similar roles goes back to the board with the job's topics as its filters.
- **Check:** ViewModel tests for a closed fixture job and a job past `closesAt`, and that Browse similar roles posts the topic filters; a preview.

### R13. Analytics
- Logs `job_opened`, `job_saved`, `job_unsaved`, `job_apply_tapped` and `job_post_role_tapped`, each with `job_id` and `featured` where a job applies.
- **Check:** ViewModel tests assert the fake `Analytics`' recorded events. Analytics is an external service, so this counts as a result.

### R14. Jobs on fakes, endpoints pending
- `RepositoryModule` still binds `FakeJobRepository`. The walkthrough's "Pending real API" lists the Jobs endpoints and the contract changes the backend team has to accept.
- **Check:** read `shared/src/di/RepositoryModule.kt` and the walkthrough.

### R15. Screenshot flows
- `.maestro/` has a Jobs flow: the board, a chip applied, a search with no results, a saved card, a detail and the closed detail. `scripts/screenshots.sh` and `docs/screenshots.md` list it.
- **Check:** `maestro check-syntax`. A device run happens only with the maintainer's OK.

## Non-Functional Requirements

- **NF1. Accessibility:** touch targets are at least 48dp, labels wrap at 200% font, and the bookmark, chips and tabs have TalkBack labels and states.
- **NF2. Resources:** strings live in `core/ui/composeResources/values/strings.xml` and are read through `Android254Strings`. Only theme roles and spacing tokens are used. Checked by lint and review.
- **NF3. Structure:** screens use Route + Content with `Android254Scaffold` as the root, and components take only the fields they need. Checked by review.
