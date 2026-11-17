# Phase 20: Walkthrough

## Current state

- Tasks 1–6 done. Next: Task 7 (real repository).
- Task 7 also: map DTO `ownRole`/`role` into entities (`toEntities` stores placeholder "Panelist"), map the read side, and decide what a null `PanelistEntity.expiresAt` (unsent local invite) becomes in the non-null domain `PanelInvite.expiresAt`; log that choice under Deviations.
- Task 7 must re-enable two `@Ignore("Task 7: needs stored roles")` tests in `core/data/test/talks/OfflineFirstTalkSubmissionWritesTest.kt`, and drop the `PLACEHOLDER_EXPIRY` / Panelist-role placeholders in `TalkMappers` and the tests, and replace the hardcoded `PanelRoleDto.PANELIST` on re-sent queued invites in `OfflineFirstTalkSubmissionRepository` with the stored role.
- Open for Task 7: the contract returns 409 `CONFLICT` for an expired or already-answered invite response; R4/Task 7 map that 409 to `Validation` in the repository. Follow the task text and log it.
- Fake clock: `Fixtures.fixedNow` = 2026-11-02T09:00Z; Task 16 tests use it ("5 days" left on `panelInvitationForMe`).
- Known issues: Amper prints build errors as `ERROR:` blocks, not `e: ` lines; grep logs with `grep -n -A4 "ERROR"`. Unscoped `./kotlin test -m <module>` exits 1 on iOS/Xcode (and `core/local` iOS) errors; use `-p android`.

## How to verify

- Task 1: read `docs/api/contract.md` "Talks and notifications"; every R1 item is present with a JSON example.
- Task 3: `./kotlin build -p android` compiles; `scripts/lint.sh` exits 0.
- Task 2: `./kotlin test -p android --include-module=domain` passes; `./kotlin build -p android` compiles; `--include-module=data` passes with 2 skipped (see Deviations).
- Task 4: `./kotlin test -p android --include-module=testing` passes (174 tests).
- Task 5: `./kotlin test -p android --include-module=network` passes (126 tests); `--include-module=data` passes; `scripts/lint.sh` exits 0.
- Task 6: `./kotlin test -p android --include-module=local` passes (125 tests, incl. `panelRolesAndInviteExpiryReadBackEqual`); `--include-module=data` passes.

## Changes by task

### Task 1: Update the talks contract
- `docs/api/contract.md`: talk formats `LIGHTNING`/`FULL_SESSION`/`WORKSHOP`/`PANEL`, `ownRole`, PanelInvite `role` + `expiresAt`, `role` on `POST …/panelists`, `GET /v1/me/panel-invites/{submissionId}` and `POST …/response` with examples, open questions list, changelog entry dated 2026-11-17.
- `PanelInvitation` uses `topicIds` (not `topics`), matching the existing `TalkSubmission` field; nests `MemberSummary`.
- The submitter's own speaker entry is documented as status `ACCEPTED`.
- Added a fifth open question: the JSON field name `submit` reports for a missing moderator.
- Response endpoint: 409 for expired or already answered (R1 says expired only).
- NOTE: 409 documented as `CONFLICT`; Task 7 maps it to `Validation` in the repository. Settle when Task 7 runs.

### Task 2: Domain formats, panel roles and rules
- `core/domain`: `TalkFormat` is now Lightning(15) / FullSession(35) / Workshop(60) / Panel(45); `PanelRole`; `PanelInvite.role` + `expiresAt`; `TalkSubmission.ownRole`; `TalkField.Moderator`; `missingFields()` applies the panel rule (2–4 active invites, exactly one moderator). New `CallForSpeakers.closesAt`. `Member.summary()` moved next to `Member`; duplicates in `PeopleFixtures` and `FakeConnectionRepository` removed.
- `core/data` placeholders until Tasks 5–7: stored invites map to role Panelist and `expiresAt` epoch 0; DTO `TALK` ↔ `FullSession`, Lightning/Workshop → `TALK`. Missing moderator reported to the API as `"moderator"` (contract question open).
- `core/testing`: fake invite expiry fixed at 2026-11-07T09:00Z; submitted-panel fixture made complete under the rule.
- Lint: `@Suppress("LargeClass")` (with reason) on the writes test class.
- Fix round: formatting and the two ignored tests below.
- NOTE: the class was already ~734 lines at HEAD; unclear whether HEAD already needed the suppression.

### Task 3: Repository additions and PanelInvitation
- `core/domain`: new `SubmissionStart`, `PanelInvitation` + `PanelSpeaker`; `TalkSubmissionRepository` gains `startSubmission`, `observeInvitation`, `respondToInvite` (KDoc per R3) and `role` on `invitePanelist`.
- Fake and real repository stub the new functions with `TODO(PENDING_TASK)` (`"Task 4"` in the fake, `"Task 7"` in the real one); `role` accepted but not stored yet. Fake also extracts `ALREADY_SUBMITTED` (detekt StringLiteralDuplication).
- Data test `invitePanelist` call sites pass `PanelRole.Panelist`.
- NOTE: KDoc states `Guest: Failure(Unauthorized)` on `observeInvitation` and `respondToInvite` too (R3 states it only for `startSubmission`); kept to match the other methods.
- Escalated to Sonnet (lint round); final string fix applied at the maintainer's request after a third review.

### Task 4: Fake repository and fixtures
- `core/testing`: `FakeTalkSubmissionRepository` implements `startSubmission` (newest Draft, else a new prefilled draft; guest `Unauthorized`), `invitePanelist` stores `role`, `observeInvitation` (NotFound when not invited), `respondToInvite` (Validation when Expired or already answered).
- Fixtures: `Fixtures.fixedNow` (2026-11-02T09:00Z); `panelInvitationForMe` (Kevin's panel, Brian Accepted Moderator, me Pending Panelist, expires fixedNow + 5d) and `expiredInvitationForMe` (Zawadi's, me Expired). Kept in a separate `invitations` store in the fake, so existing paging assertions are unchanged.
- New invites expire at fixedNow + 5 days (replaces `INVITE_EXPIRES_AT`). `respondToInvite` checks status only, not `expiresAt` against the clock.
- `startSubmission` doesn't store the new prefilled draft; the newest non-draft is the last in store order (Accepted has no timestamp).
- NOTE: new `fixedNow`; not checked whether another fixed clock in `core/testing` should be reused.

### Task 5: Network DTOs and API
- `core/network`: DTO formats `LIGHTNING`/`FULL_SESSION`/`WORKSHOP`/`PANEL`, `PanelRoleDto`, `ownRole`, invite `role` + `expiresAt`, invite request `role`, `PanelInvitationDto` / `PanelSpeakerDto`. `TalkSubmissionsApi` gains `getPanelInvitation` and `respondToPanelInvite` (no idempotency key; the contract lists none); `invitePanelist` takes `role` before `idempotencyKey`.
- `TalkFixtures` holds each Task 1 JSON example; contract tests decode them and assert path, method and body for both new calls, plus 404 and 409.
- `PanelInvitationDto` uses `topicIds` (per the contract); Task 7 maps it to topics.
- `core/data` kept compiling: all four formats mapped both ways, `ownRole` sent, `invitePanelist` passes role; queued-invite re-send hardcodes `PANELIST` until Task 7.
- Fix round: three lint findings (detekt braces, ktlint import order and function signature).

### Task 6: Room columns
- `core/local`: `TalkSubmissionEntity.ownRole: String`; `PanelistEntity.role: String` and `expiresAt: Instant?` (nullable: a local invite not yet sent has no server expiry). Database version stays 1.
- DAO test `panelRolesAndInviteExpiryReadBackEqual`: ownRole Moderator, panelist roles and expiresAt read back equal.
- `core/data` kept compiling: `toEntities` stores placeholder role/ownRole "Panelist" and passes the DTO's invite `expiresAt`; `toLocalDraftRow` passes the domain ownRole; local `invitePanelist` writes `role.name` and `expiresAt = null`. Read-side placeholder unchanged for Task 7.
- NOTE: nullable entity `expiresAt` vs non-null domain `PanelInvite.expiresAt`; Task 7's mapper decides the null case and logs it.

## Deviations from spec

- Task 2: two `core/data` tests are `@Ignore("Task 7: needs stored roles")`: `aTalkWhoseOwnSubmitWasRejectedStillSendsItsQueuedInviteOnResend` and `queuedDraftSaveSubmitAndInviteAreSentOnceOnlineWithTheirStoredKeys`. The new moderator rule blocks a panel submit, and Room can't store roles until Task 6. Re-enable in Task 7.
