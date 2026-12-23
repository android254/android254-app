# Phase 38: Walkthrough

## Summary

- The API contract now describes connection requests (send with a note, withdraw, accept, ignore and undo), the two new connection states, block, unblock, report, and the connection request notification. The instant connect-by-ID endpoint is gone from the contract.
- The database stores connection requests with an optional note: send, withdraw, accept, ignore and undo, a "wants to connect" notification for the recipient, and the received list with shared topics. A Quick connect scan still connects at once and clears any request between the two.
- Blocking is in the database: a block removes any connection and request between the two, and from then on they don't see each other in the directory, suggestions, search, profiles, talks, network or requests, and can't connect, request or ask for mentorship.
- Reports are stored in the database with the reason and the note of the latest request between the two; no app role can read them (organisers use SQL).

## Needs your decision

1. Sending a request replies `201` with the new connection state (a request is created). Suggested: keep `201`.
2. The request notification's body is the note, or a default line when there's no note. Notification is titled "<name> wants to connect"; with no note its body reads "Open their profile to accept or ignore." Suggested: keep.
3. A blocked member can still be invited to a talk panel by the member who blocked them, or the other way round (`invite_panelist` has no block check; it isn't in the spec's list). Suggested: add the check in a follow-up, since panels are opt-in anyway.

## Deviations from spec

None.

## Test it yourself

Nothing visible yet; the contract is documentation.

## Evidence

Full check (backend): from `backend/`, `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`.

| Area | Where | What it covers |
|---|---|---|
| Database: requests | `backend/supabase/tests/connection_requests_test.sql` | 60 tests: send, withdraw, accept, ignore, restore and their errors, reverse-request auto-accept, list order and shared topics, notification added and removed, scan clears requests, grants |
| Database: connections | `backend/supabase/tests/connections_test.sql` | 24 tests; connect-by-ID now refused for `authenticated` |
| Database: blocks and reports | `backend/supabase/tests/blocks_test.sql` | 65 tests: reports store reason and request note, report errors, no read grants; both directions hidden from directory, suggestions, search, members, talks, network and requests; scan and request fail; connection and requests removed; unblock; errors; grants |
| Contract | `docs/api/contract.md` | Request, block, unblock and report rows; `grep -n "connections/{memberId}\` |"` shows no `POST` row |

---

*Below this line is for agents.*

## Current state

- Tasks 1–4 done (contract and database; pgTAP 16 files / 474 pass). Next: Task 5 (edge functions: connection requests).
- `me/index.ts` still calls `connect_to_member`, now revoked from `authenticated`; Task 5 removes that route.
- Known issues: this worktree has no `local.properties`; run Gradle with `ANDROID_HOME=$HOME/Library/Android/sdk`. `psql` isn't on PATH; run SQL through the Supabase db Docker container. iOS builds and tests deferred (Xcode uninstalled). Never boot an emulator or use adb without asking.

## Changes by task

### Task 1: Contract: connection requests, block and report
- `docs/api/contract.md`: six request rows under Connections (replacing the removed `POST /v1/me/connections/{memberId}`), `Idempotency-Key` entry for send, a "two ways to connect" note, `ConnectionRequest` and list examples, `REQUEST_SENT`/`REQUEST_RECEIVED` with the unknown-type rule; People block, unblock, blocked list and report rows (report → `201 {}`) and a Blocking paragraph; `CONNECTION_REQUEST` type; changelog 2026-12-23.
- Send replies `201` with `ConnectionState` (implementer's choice; Task 5 must match).
- Unblock and the blocked list name no repository function ("None yet; no app caller in phase 38").

### Task 2: Database: connection requests
- New migration `20261223150000_connection_requests.sql` and `connection_requests_test.sql` (60 tests); `connections_test.sql` swapped its `connect_to_member` calls for a privilege check and a second scan (plan 24); README entry.
- Notes are trimmed before the 200 check; blank → null. Notification title "<name> wants to connect", body the note or "Open their profile to accept or ignore."
- Escalated to Sonnet from the start (heavy task).
- Reviewer NOTE: scan cleanup is tested only where the scanner is the recipient.

### Task 3: Database: blocks
- New migration `20261223160000_member_blocks.sql`: `member_blocks`, `is_blocked_between`, a restrictive `members` select policy, `block_member`/`unblock_member`/`my_blocks`; block checks added by `create or replace` to `my_network`, `send_connection_request`, `my_connection_requests`, `connect_by_code`, `member_talks` (invoker, reads sessions, so an explicit guard) and `request_mentorship` (beyond the task list). New `blocks_test.sql` (52); README entry.
- Tests re-insert a connection and requests as postgres after a block to check each filter on its own; the guest needs `act_as(..., true)`.
- Escalated to Sonnet from the start (heavy task).
- Reviewer NOTE: `invite_panelist` has no block check (it returns no members); raised as decision 3.

### Task 4: Database: reports
- New migration `20261223170000_member_reports.sql` (`member_reports`, RLS on, no policies or grants; `report_member` definer, `authenticated` only); +13 tests in `blocks_test.sql`.
- Beyond the task: guests get `42501` (as sibling functions), unknown reason checked in the function (`AN422`, detail `reason`), `reporter_id <> reported_id` check, 200-character `note` limit (untested). The note copied is the latest request in either direction.
