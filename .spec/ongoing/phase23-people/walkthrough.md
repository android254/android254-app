# Phase 23: Walkthrough

## Current state

- Tasks 1 (domain and contract), 2 (fakes and fixtures) and 3 (network) done.
- Next: Task 4 (local and data, heavy: Sonnet); Tasks 5 and 6 are independent.
- Open: `tags` and `acceptsMentees` have no defaults, so modules outside `domain`, `testing` and `network` don't compile until Task 4 lands. Run module-scoped checks only until then.
- Task 4: map `ConnectionsApi.connectToMember(memberId, key)` to `ConnectionRepository.connect(memberId)`.
- `FakeMemberRepository` takes `connectedIds: () -> Set<MemberId>`; wire it to `FakeConnectionRepository` where suggestions must follow `connect` (Task 9 tests).
- Known issues: module names differ from paths (`domain`, `testing`, `network`); get exact names from `./kotlin show modules`.

## How to verify

- Task 1: `./kotlin test -p android --include-module=domain`
- Task 2: `./kotlin test -p android --include-module=testing`
- Task 3: `./kotlin test -p android --include-module=network`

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

### Task 3: People network layer
- DTOs: `TagDto` and `tags` on `MemberDto`/`MemberSummaryDto` (default empty), `acceptsMentees` on `MemberDto` only (default false), `MemberTalkDto`, `NetworkDto`/`NetworkMemberDto`/`NetworkLinkDto` (shape from the contract's endpoint row).
- `MembersApi`: `getDirectory` (always sends `q`; `tag` and `openToWork=true` only when set), `getSuggestions`, `getTalks` (both `ItemsDto`), `requestMentorship` (201, no body). `ConnectionsApi`: `connectToMember(memberId, idempotencyKey)` (named so because `connect(code, key)` exists) and `getNetwork`.
- Contract tests for each call's method, path and query, sample decoding, and absent-field defaults.
- NOTE (reviewer): `core/network/README.md` doesn't list member or connection endpoints, so it wasn't updated.

## Deviations from spec

None
