# Phase 39: Walkthrough

## Summary

- The API contract now describes looking a member up by their QR code (`GET /v1/members/by-code`) before connecting, and says a block hides a member from that lookup too.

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

---

*Below this line is for agents.*

## Current state

- Done: task 1 (contract).
- Next: task 2 (database: `look_up_member_code`).
- Known issues: iOS builds and tests deferred (Xcode uninstalled).

## Changes by task

### Task 1: Contract: code lookup
- `docs/api/contract.md`: by-code row under Connections, shortened `MemberFound` example, two-ways and Blocking notes extended, changelog entry dated 2026-12-25.
- Reviewer NOTE: the changelog's "a blocked pair gets `NOT_FOUND`" sentence repeats the one before it; could be trimmed.
