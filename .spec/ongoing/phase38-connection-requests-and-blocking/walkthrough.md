# Phase 38: Walkthrough

## Summary

- The API contract now describes connection requests (send with a note, withdraw, accept, ignore and undo), the two new connection states, block, unblock, report, and the connection request notification. The instant connect-by-ID endpoint is gone from the contract.

## Needs your decision

1. Sending a request replies `201` with the new connection state (a request is created). Suggested: keep `201`.
2. The request notification's body is the note, or a default line when there's no note. Suggested: default "Tap to see their profile and answer."

## Deviations from spec

None.

## Test it yourself

Nothing visible yet; the contract is documentation.

## Evidence

Full check (backend): from `backend/`, `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`.

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | Request, block, unblock and report rows; `grep -n "connections/{memberId}\` |"` shows no `POST` row |

---

*Below this line is for agents.*

## Current state

- Task 1 (contract) done. Next: Task 2 (database: connection requests, Sonnet).
- Known issues: this worktree has no `local.properties`; run Gradle with `ANDROID_HOME=$HOME/Library/Android/sdk`. `psql` isn't on PATH; run SQL through the Supabase db Docker container. iOS builds and tests deferred (Xcode uninstalled). Never boot an emulator or use adb without asking.

## Changes by task

### Task 1: Contract: connection requests, block and report
- `docs/api/contract.md`: six request rows under Connections (replacing the removed `POST /v1/me/connections/{memberId}`), `Idempotency-Key` entry for send, a "two ways to connect" note, `ConnectionRequest` and list examples, `REQUEST_SENT`/`REQUEST_RECEIVED` with the unknown-type rule; People block, unblock, blocked list and report rows (report → `201 {}`) and a Blocking paragraph; `CONNECTION_REQUEST` type; changelog 2026-12-23.
- Send replies `201` with `ConnectionState` (implementer's choice; Task 5 must match).
- Unblock and the blocked list name no repository function ("None yet; no app caller in phase 38").
