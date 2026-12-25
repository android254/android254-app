# Phase 39: Walkthrough

## Summary

- The API contract now describes looking a member up by their QR code (`GET /v1/members/by-code`) before connecting, and says a block hides a member from that lookup too.
- The database can look a member up by their code without connecting: unknown, reset and blocked codes all read as "not found", and your own code is refused.

## Needs your decision

Nothing open.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Community → Connections. The `GET /v1/members/by-code?qrPayload=` row is there, with a `MemberFound` example under the Connection examples and a 2026-12-25 changelog entry.

## Evidence

Full check: `./gradlew :androidApp:assembleStagingDebug` plus the Android tests of every touched module (run in task 14).

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | `grep -n "by-code"` lists the row, example and changelog lines |
| Database | `backend/supabase/tests/connection_code_lookup_test.sql` | `supabase db reset && supabase test db`: valid, malformed, own, unknown, reset and blocked codes; guest can't execute; nothing written |

---

*Below this line is for agents.*

## Current state

- Done: tasks 1–2 (contract, `look_up_member_code`).
- Next: task 3 (members function: `GET /members/by-code`).
- Known issues: iOS builds and tests deferred (Xcode uninstalled); `supabase test db` prints a WARNING from notifications_test.sql (intentional `always_fails` constraint), not a failure.

## Changes by task

### Task 1: Contract: code lookup
- `docs/api/contract.md`: by-code row under Connections, shortened `MemberFound` example, two-ways and Blocking notes extended, changelog entry dated 2026-12-25.
- Reviewer NOTE: the changelog's "a blocked pair gets `NOT_FOUND`" sentence repeats the one before it; could be trimmed.

### Task 2: Database: code lookup
- New migration `20261225120000_connection_code_lookup.sql` (`look_up_member_code`, security definer, execute for `authenticated` only) and a 13-case pgTAP file; `backend/README.md` entry.
- Follows the current `connect_by_code` (after the member_blocks and connection_requests migrations), including the block check; a block in either direction raises `P0002`.
- Reviewer NOTE: the block check runs before the own-code check; harmless, since a member can't block themselves.
