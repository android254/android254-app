# Phase 23: Walkthrough

## Current state

- Task 1 (domain and contract) done.
- Next: Task 2 (fakes and fixtures), then Tasks 3 and 4.
- Open: `tags` and `acceptsMentees` have no defaults, so modules outside `domain` don't compile until Tasks 2 to 4 land. Run module-scoped checks only until then.
- Known issues: the domain module is named `domain` (not `core/domain`); use `./kotlin show modules` for exact names.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`

## Changes by task

### Task 1: People domain and contract
- Added `TagId`, `MemberTag`, `MemberTalk`, `Network`/`NetworkMember`/`NetworkLink` and `sharedTopics()`, with `SharedTopicsTest`; `tags` on `Member` and `MemberSummary`, `acceptsMentees` on `Member`.
- `MemberRepository`: `observeDirectory`, `observeSuggestions`, `observeTalks`, `requestMentorship`. `ConnectionRepository`: `connect`, `observeNetwork`.
- `docs/api/contract.md`: tags, `acceptsMentees`, `MemberTalk`, six **Pending** endpoints and a 2026-11-20 changelog entry. `core/domain/README.md` updated.
- Fixed three existing domain tests that construct members.
- Guests get an empty list from `observeSuggestions` (R2) and `observeTalks` (R5 sets no guest rule).
- NOTE (reviewer): `observeNetwork` KDoc also documents `Failure(Network)`, matching the other repositories.

## Deviations from spec

None
