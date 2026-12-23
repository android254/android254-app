# Phase 37: Walkthrough

## Summary

- The API contract now describes the members endpoints as live: the People directory with search, tag and open-to-work filters, suggested members, a member's talks, and mentorship requests.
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
| Contract | `docs/api/contract.md` | `grep -n "Pending"` shows no members, connections or jobs endpoint outside the Changelog |

---

*Below this line is for agents.*

## Current state

- Task 1 (contract) done. Next: task 2, seed sample members (Sonnet implementer).
- Known issues: none.

## Changes by task

### Task 1: Contract: settle members
- `docs/api/contract.md`: four People rows Live with rules; tag note (speaker, mentor, collaborate order) and non-member-ID `NOT_FOUND` under `Member`; Home "Jobs shortcut meta" Live; changelog entry 2026-12-23.
- People shortcut meta row left Pending (no endpoint, tied to the "184 members" question).
- Reviewer NOTE: directory `limit` max is stated through the `VALIDATION_FAILED` 1–100 range rather than "max 100".
