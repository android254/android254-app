# Phase 37: Walkthrough

## Summary

- The API contract now describes the members endpoints as live: the People directory with search, tag and open-to-work filters, suggested members, a member's talks, and mentorship requests.
- The local and staging databases now have six sample members (Nairobi chapter) with different topics: one speaker linked to a session, one mentor, one open to work, one open to collaborate and one hidden from the network.
- A member linked to a session speaker now carries a Speaker tag first on their profile (then Mentor, then Open to collaborate), and a malformed member ID returns "not found" instead of an error.
- The database can list the member directory (search by name, handle, headline or topic; Speaker, Mentor or Open to collaborate tags; open to work), ranked by shared topics, and suggest up to 10 members you aren't connected to.
- The contract names the server's member tags (Speaker, Mentor, Open to collaborate) and their order, and says a bad member ID gets "not found".

## Needs your decision

1. The contract marks the members endpoints Live before the backend serves them; the rest of this phase builds them, so they land in the same PR.
   Suggested: keep it, since the contract and backend ship together.
2. The Planned areas "Mentorship" row still lists `POST /v1/mentorship/requests`, which differs from the live `POST /v1/members/{id}/mentorship-requests`.
   Suggested: remove or update that row in a follow-up edit.

## Deviations from spec

None.

## Test it yourself

Nothing visible yet; device steps come with task 8.

## Evidence

Full check (backend): from `backend/`, `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`.

| Area | Where | What it covers |
|---|---|---|
| Database | `backend/supabase/tests/` (`supabase test db`) | all files pass with the seed loaded (306 tests after task 2; `member_is_speaker` cases added in task 3); seed rerun leaves counts unchanged |
| Directory (database) | `backend/supabase/tests/member_directory_test.sql` | 25 tests: exclusions, each filter, order, paging, suggestions, grants |
| Edge functions | `backend/scripts/smoke.sh` | 223 checks pass, incl. speaker tag first and `/members/not-a-uuid` → 404 |
| Contract | `docs/api/contract.md` | `grep -n "Pending"` shows no members, connections or jobs endpoint outside the Changelog |

---

*Below this line is for agents.*

## Current state

- Tasks 1–4 done. Next: task 5, directory and suggestions endpoints (Sonnet implementer).
- Task 5 must register `/members/directory` before `/members/:memberId` in `members/index.ts` (task 3 left routing alone; no handler yet).
- Seeded member UUIDs: `a0000000-0000-4000-8000-00000000000N`; N=1 speaker (Wanjiru Kamau, linked to `spk_wanjiru`), N=2 mentor (Amani Juma), N=3 open to work, N=4 open to collaborate, N=5 hidden (`show_in_network` false), N=6 plain.
- Known issues: `psql` isn't on PATH; run SQL files through the Supabase db Docker container. `supabase test db` prints `Result: PASS` without a count.

## Changes by task

### Task 1: Contract: settle members
- `docs/api/contract.md`: four People rows Live with rules; tag note (speaker, mentor, collaborate order) and non-member-ID `NOT_FOUND` under `Member`; Home "Jobs shortcut meta" Live; changelog entry 2026-12-23.
- People shortcut meta row left Pending (no endpoint, tied to the "184 members" question).
- Reviewer NOTE: directory `limit` max is stated through the `VALIDATION_FAILED` 1–100 range rather than "max 100".

### Task 2: Seed sample members
- `seed.sql`: 6 `auth.users` rows with fixed UUIDs; the `on_auth_user_change` trigger creates the members, so profiles are filled by an update guarded by `headline is null` (rerun is a no-op); topics, flags and the `spk_wanjiru` link.
- `people_test.sql`, `profile_test.sql`: counts and `search_members('wanj')` scoped to each test's own IDs; the `chp_nairobi` trending check became "no custom topic trends", since seeded topics now trend there.
- Reviewer NOTE: the reworked trending check no longer asserts `top_compose` trends (covered elsewhere).

### Task 3: Speaker tag, member ID guard and routing
- New migration `20261223120000_member_speaker_tag.sql`: `member_is_speaker(uuid)` and computed column `is_speaker(members)`, granted to `authenticated` and `anon`; `memberColumns` selects it.
- `_shared/people.ts`: tags ordered speaker, mentor, collaborate; `loadMember` throws `NOT_FOUND` for a non-UUID using `isMemberId` from `connections.ts`. `loadMemberSummaries` builds no tags, so unchanged.
- `members/index.ts` not changed: the directory route ordering moves to task 5. pgTAP (plan 22→25) and two smoke checks added.
- Reviewer NOTE: `people.ts` now imports from `connections.ts`; watch for a circular import.

### Task 4: Directory and suggestions: database
- New migration `20261223130000_member_directory.sql`: `member_directory(...)` and `suggested_members(p_limit default 10)`, both returning `(member_id, shared_topics)`, security invoker, `authenticated` only.
- Order uses `lower(display_name)` like `search_members`; `q` escapes `\`, `%`, `_` so they match literally; suggestions cap the limit at 10 and exclude connections on either side.
- New `member_directory_test.sql` (25 tests).
- Reviewer NOTE: the speaker-tag test relies on seeded member N=1 instead of its own speaker; it breaks if the seed changes.
