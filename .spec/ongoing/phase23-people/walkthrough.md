# Phase 23: Walkthrough

## Current state

- Tasks 1 (domain and contract) and 2 (fakes and fixtures) done.
- Next: Task 3 (network), then Task 4 (local and data); Tasks 5 and 6 are independent.
- Open: `tags` and `acceptsMentees` have no defaults, so modules outside `domain` and `testing` don't compile until Tasks 3 and 4 land. Run module-scoped checks only until then.
- `FakeMemberRepository` takes `connectedIds: () -> Set<MemberId>`; wire it to `FakeConnectionRepository` where suggestions must follow `connect` (Task 9 tests).
- Known issues: module names differ from paths (`domain`, `testing`); get exact names from `./kotlin show modules`.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`
- Task 2: `./kotlin test -p android --include-module=testing`

## Changes by task

### Task 1: People domain and contract
- Added `TagId`, `MemberTag`, `MemberTalk`, `Network`/`NetworkMember`/`NetworkLink` and `sharedTopics()`, with `SharedTopicsTest`; `tags` on `Member` and `MemberSummary`, `acceptsMentees` on `Member`.
- `MemberRepository`: `observeDirectory`, `observeSuggestions`, `observeTalks`, `requestMentorship`. `ConnectionRepository`: `connect`, `observeNetwork`.
- `docs/api/contract.md`: tags, `acceptsMentees`, `MemberTalk`, six **Pending** endpoints and a 2026-11-20 changelog entry. `core/domain/README.md` updated.
- Fixed three existing domain tests that construct members.
- Guests get an empty list from `observeSuggestions` (R2) and `observeTalks` (R5 sets no guest rule).
- NOTE (reviewer): `observeNetwork` KDoc also documents `Failure(Network)`, matching the other repositories.

### Task 2: People fakes and fixtures
- Fixtures: tags (gde, mentor, speaker, kmp-specialist, writer); Figma-named members amani, wanjiku, mercy, achieng, kevinMutua added beside the existing brian, faith, kevin, zawadi (kept so other modules' tests hold). Mentors: amani, faith, achieng (`acceptsMentees`); speakers: brian, faith, kevinMutua; open to work: brian, kevin; untagged: zawadi, me. Connections now include amani; network links added.
- Amani's talks: upcoming reuses the January meetup's opening talk; past points at a new `octoberEvent` (24 Oct 2026) and `octoberTalk` session (kept out of `meetupSessions`).
- `FakeMemberRepository`: directory, suggestions, talks, mentorship; new trailing params `talks` and `connectedIds`. `FakeConnectionRepository`: `connect`, `observeNetwork`, trailing `links`.
- Changed one existing search test ("achieng" now matches two members, so it searches "faith ach").
- NOTE (reviewer): the task's "Njeri Wambui Speaker" has no fixture; `me` (Njeri Mwangi) is the untagged member.
- NOTE (reviewer): no tests outside `testing` depend on the count or order of `Fixtures.events`.

## Deviations from spec

None
