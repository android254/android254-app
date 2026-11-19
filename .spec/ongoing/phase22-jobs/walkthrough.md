# Phase 22: Walkthrough

## Current state

- Tasks 1–2 done: the new Job fields go through domain, contract, network, local and data. `observeJobCount` emits the first page's `totalCount`, or null.
- Open: `observeJobCount` emits once and doesn't refresh until it's collected again. The board ViewModel (Task 8) may need to re-collect it on Retry or a query change.
- Task 3 done: `TabRow` is in core/ui. Its previews haven't been rendered or compared with Figma yet.
- Open: the imports in `JobMappers.kt` and `TabRow.kt` may be out of order. Run `scripts/lint.sh --format` before the phase review. From Task 4 on, implementers run lint themselves.
- Known environment issue: Xcode is uninstalled, so the module-scoped `-m` checks fail. Use `-p android --include-module=...`.
- Next: Task 4 (Featured label and Verified check on JobCard).

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain` and `--include-module=testing`; `./kotlin build -p android`.
- Task 2: `./kotlin test -p android --include-module=network`, `--include-module=local`, `--include-module=data`.
- Task 3: `./kotlin build -p android -m ui`. Check the TabRow previews (2 and 3 tabs, interactive, reduce motion) against `Community/Content tab/Default.png` and `Dark.png`.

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

## Deviations from spec

None.
