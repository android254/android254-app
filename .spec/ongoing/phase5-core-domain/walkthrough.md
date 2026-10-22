# Phase 5: Walkthrough

## Current state

- Task 1 done: `docs/api/contract.md` v0.1 (draft) is written, ready to share with the backend team by 23 Oct.
- Next: Task 2, the `core/domain` module with typed IDs and EAT time.
- Open for the backend (marked **Open:** in the contract): 403 has no `DomainError` case and maps to `Unknown`; the payload for a member's own QR code is proposed, not modelled; `saveDraft` assumes the app generates the TalkSubmission ID.
- Later model tasks must update the contract in the same commit if a shape changes.

## How to verify

- Task 1: open `docs/api/contract.md`; check that it covers auth, conventions and error mapping, a section for each of the 11 repositories in R11, the R6–R9 models, and a line for each planned area in R13. `README.md` and `docs/roadmap.md` (Track B) link to it.

## Changes by task

### Task 1: Draft API contract
- Added `docs/api/contract.md`: conventions, error body and HTTP-to-`DomainError` mapping, GitHub OAuth flow, endpoints and JSON for every repository area, a Planned areas table, and a v0.1 changelog dated 2026-10-22.
- Linked it from `docs/roadmap.md` (Track B) and from `README.md` as a new Docs line under Project structure, since the README has no docs list.
- Choices to check: lists use a `{ "items": [...] }` envelope with cursor pagination (`nextCursor`); `Member` sends topics and followed chapters as ID lists.
- NOTE (reviewer): R6 gives `Member.topics`, but the contract sends `topicIds`; the contract flags it as **Open:**.

## Deviations from spec

- R13 / R6: the contract's `Member` payload carries `topicIds` instead of full `topics`. This is the wire shape only, flagged **Open:** in the contract; the domain model still follows R6.
