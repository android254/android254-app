# Phase 36: Walkthrough

## Current state

- Task 1 (contract) done and committed.
- Tasks 2–7 are blocked: this machine has no Docker and no Supabase CLI (`docker` and `supabase` are not on PATH,
  and neither Docker Desktop nor OrbStack is installed). Every backend task's Check needs the local stack.
- Task 8 depends on 3, 5 and 7, so it waits too.
- Next: install Docker (or OrbStack) and the Supabase CLI, then resume at Task 2.
- Open: task 6 must report the panel rule as `VALIDATION_FAILED` with `field` `panelists`, as the contract now says.
- Open: when tasks 2–5 land, flip the Home "Jobs shortcut meta" row and the connect and network rows to Live.

## How to verify

- Task 1: `grep -nE "Open|Pending" docs/api/contract.md` shows nothing in the Community or Talk submissions sections
  apart from sponsor booth sharing. Historical Changelog entries and the notifications **Open:** note still match;
  they are outside this phase.

## Changes by task

### Task 1: Contract: settle Track 3
- `docs/api/contract.md`: jobs **Open** notes replaced with the rules (`employmentType`, `totalCount`, full `Job`,
  featured needs `salaryRange` and a sponsor); connections **Pending**/**Open** dropped and the code format set to
  `kke254:member:<code>`; talks `PUT` rules, edit-until-close-date rule, and "Call for Speakers rules" heading;
  Changelog entry dated 2026-12-21.
- The `TalkSubmissionStatus` ACCEPTED/DECLINED **Open** note (not named in the task) is now a plain rule, following
  design.md: the organisers' side sets them, and they arrive only in `GET` replies and notifications.
- The panel-rule error is written as `VALIDATION_FAILED` with `field` `panelists`, an inference: design.md only says
  the rule is checked on submit and on invite.
- NOTE: Connect and network rows are not yet marked Live on staging; that follows tasks 4–5. The Home "Jobs shortcut
  meta" row is still Pending for the same reason.

## Deviations from spec

- R1: the connect and network rows lose **Pending** but are not yet marked Live; that waits for tasks 4–5 on staging.
