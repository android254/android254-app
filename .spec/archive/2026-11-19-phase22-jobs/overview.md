# Phase 22: Jobs

## Goal

Members can browse jobs from community sponsors on the Community tab, see the roles that match their topics, filter by employment type and work mode, open a role, save it and apply. This is the first Community feature (roadmap Track 3, week of Dec 14), so it also builds the Community tab container (Jobs · People) that People and Quick connect will plug into. GitHub epic #114 (#115–#118).

## What This Phase Delivers

- `Job` gains employment type, seniority, responsibilities and a company "about". The search gains an employment-type filter and a total count. These go through the contract, network, local, data and fakes.
- `core/ui`: a `TabRow`, and a Featured label and Verified check on `JobCard`.
- `feature/community` (`api` + `impl`): the Community root, with the app logo and "Community" in the top bar and a Jobs · People tab row. Features contribute tabs through `CommunityTab`, and People is a placeholder.
- `feature/jobs` (`api` + `impl`):
  - The job board: search, chips, "For your topics", and the full list with "<n> open roles", up to two labelled Featured roles and a Community hiring promo card. States: Default, Loading, No results, Error, Offline, Dark and 200% font.
  - Job detail: the header, tags, About the role, What you'll do, Stack, About the company, the sponsor row, Save and Apply, plus Applications closed with Browse similar roles, Loading and Error.
- Analytics for opening, saving, applying and Post a role.
- A Maestro screenshot flow for Jobs.
- Jobs stays on `FakeJobRepository`, and the walkthrough lists the endpoints and contract changes as pending.

## Out of Scope

- Switching to `OfflineFirstJobRepository` (after #115, in hardening #130).
- The Content tab (#142), and the drawer and hamburger (#147). (List-detail at Expanded was pulled into this phase on 2026-11-19. See design.md.)
- The People tab's content and the Quick connect FAB (their phases).
- A location filter (e.g. Nairobi), job alerts, a filter sheet, Share on job detail, a Saved jobs list, and role insights for posters.
- Kiswahili strings (#139) and iOS checks (no Xcode).

## Design source

- `~/Desktop/Figma exports/Jobs/Job board/` (10 frames), `~/Desktop/Figma exports/Jobs/Job detail/` (7 frames), and `~/Desktop/Figma exports/Community/Content tab/` (top bar and tab row only). The originals are in `~/Desktop/Figma exports/Jobs/_containers/`.
- Where the plan departs from Figma, `design.md` records the maintainer's choice.

## Before Task 6

- The maintainer supplies the Post a role URL.

## Success Criteria

- Community shows Jobs · People, with the job board under Jobs.
- On fakes: searching, the chips, For your topics, saving, opening, applying and Browse similar roles all work.
- Every state listed above has a preview in light, dark and 200% font.
- `./kotlin test -p android` and `scripts/lint.sh` pass.
- The walkthrough lists the pending Jobs endpoints and contract changes.

## Related Docs

- `docs/roadmap.md` → Features (Track 3 and the definition of done).
- README → Navigation, and Features → 7. Community → Jobs tab.
- `docs/api/contract.md` → Community → Jobs.
- `docs/architecture.md` (search reads from the network, featured jobs embed their sponsor, time-based state is computed).
- `docs/requirements.md` (`JobRepository`, `jobStatus`, `JobCard`).
- `core/ui/README.md`, `core/platform/README.md`, `.claude/rules/android-ui.md`.
