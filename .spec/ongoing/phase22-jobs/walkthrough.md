# Phase 22: Walkthrough

## Current state

- Task 1 done: Job has employmentType, seniority, responsibilities and companyAbout; JobFilters has employmentTypes; JobRepository has observeJobCount. Contract and fakes are updated.
- `core/data` has placeholder mappings and `observeJobCount = flowOf(null)`, marked for Task 2.
- The `observeJobs` KDoc now says pages come from the network, but `OfflineFirstJobRepository` still reads from the local cache. Task 2 should align it.
- Known environment issue: Xcode is uninstalled, so the module-scoped `-m` checks fail. Use `-p android --include-module=...`.
- Next: Task 2 (job network, local and data).

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain` and `--include-module=testing`; `./kotlin build -p android`.

## Changes by task

### Task 1: Job model, contract and fake
- `core/domain`: the new enums (`EmploymentType`, `Seniority`), `JobResponsibility`, the four `Job` fields, `JobFilters.employmentTypes`, and `JobRepository.observeJobCount`, all with KDoc. The `observeJobs` KDoc now says pages come from the network.
- `docs/api/contract.md`: the `employmentType` query parameter, `totalCount`, the new fields and enums, an Open line, and a 2026-11-19 changelog entry.
- `core/testing`: fixtures in `CommunityFixtures.kt` cover every enum value (savanna and pwani have responsibilities and `companyAbout`). `FakeJobRepository` filters by employment type and counts matches. 6 new tests in `FakeJobRepositoryTest`.
- `core/data`: placeholder mapping (FullTime, null seniority, empty responsibilities, null `companyAbout`) and `observeJobCount = flowOf(null)`, both commented as Task 2 work.
- NOTE: the `observeJobs` KDoc says network, but `OfflineFirstJobRepository` still reads the local cache. Task 2 should align it.
- Escalated to Sonnet (planned: heavy task).

## Deviations from spec

None.
