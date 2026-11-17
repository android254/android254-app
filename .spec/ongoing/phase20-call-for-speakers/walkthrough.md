# Phase 20: Walkthrough

## Current state

- Task 1 (contract) done. Next: Task 2 (domain formats, panel roles and rules).
- Open for Task 7: the contract returns 409 `CONFLICT` for an expired or already-answered invite response; R4/Task 7 map that 409 to `Validation` in the repository (the contract's generic table maps 409 to `Conflict`). Follow the task text there and log it.
- Known issues: none.

## How to verify

- Task 1: read `docs/api/contract.md` "Talks and notifications"; every R1 item is present with a JSON example.

## Changes by task

### Task 1: Update the talks contract
- `docs/api/contract.md`: talk formats `LIGHTNING`/`FULL_SESSION`/`WORKSHOP`/`PANEL`, `ownRole`, PanelInvite `role` + `expiresAt`, `role` on `POST …/panelists`, `GET /v1/me/panel-invites/{submissionId}` and `POST …/response` with examples, open questions list, changelog entry dated 2026-11-17.
- `PanelInvitation` uses `topicIds` (not `topics`), matching the existing `TalkSubmission` field; nests `MemberSummary`.
- The submitter's own speaker entry is documented as status `ACCEPTED`.
- Added a fifth open question: the JSON field name `submit` reports for a missing moderator.
- Response endpoint: 409 for expired or already answered (R1 says expired only).
- NOTE: 409 documented as `CONFLICT`; Task 7 maps it to `Validation` in the repository. Settle when Task 7 runs.

## Deviations from spec

None.
