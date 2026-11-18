# Phase 20: Call for Speakers

## Goal

Members can propose a talk end to end in the app: a 4-step form with drafts, validation and a Submitted screen, panel talks with speaker invites, and the invitee's side of a panel invite. This is the first `feature/<x>` module and Track 3's beta-ready feature (about 11 Dec 2026; the CFP closes 10 Feb 2027).

## What This Phase Delivers

- The API contract's talk section updated for the new formats, panel roles, invite expiry, and the invitee's endpoints, ready to confirm with the backend team.
- Domain changes: four talk formats (Lightning, Full session, Workshop, Panel), panel roles (Moderator, Panelist), invite expiry, the panel rule "a moderator and 2 to 4 panelists", a way to start or resume a submission (returning speaker included), and reading and answering a panel invitation. Fakes, network, Room and real repository follow.
- New `core/ui` components: a top bar with back, a step progress header, a two-button bottom action bar, a selectable (radio) card, and a confirm dialog.
- `feature/talks/api` and `feature/talks/impl`: the Submit a talk flow (The pitch, Content, Experience, Materials, Submitted), the Panel speakers step with the Invite a speaker sheet, and the Panel invite screen (Pending, Accepted, Declined, Expired, Leave confirm, Error).
- Phone, Medium (600dp), Expanded (840dp) and Foldable (673dp book-portrait) layouts, and Dark and 200% font previews for every screen.
- Two links on the fake Home: "Call for Speakers" and a demo "Panel invite".

## Out of Scope

- A "My talks" list (GitHub #174, for the designer and maintainer). Home opens the form directly, resuming the open draft if there is one.
- Kiswahili strings (frame 209:25847): there is no `sw` locale yet.
- `SpeakerHistoryCard` (organiser-facing) and the Session detail panel frames (Events feature).
- Switching the app's binding to the real `TalkSubmissionRepository`. It stays on the fake, and the walkthrough lists the endpoints as pending.
- Screenshot tests (not set up yet).
- A closed-CFP state after 10 Feb (no Figma frame).
- iOS checks (deferred: no Xcode).

## Success Criteria

- From the fake Home, a member completes all four steps and sees Submitted. A Panel submission can't be submitted until it has a moderator and 2 to 4 active panelists.
- Save draft, leaving, and reopening from Home resumes the same draft at step 1 with every field kept.
- An invite that the server rejects shows as failed on the Panel speakers step and can be retried.
- The demo Panel invite can be accepted, declined and left (with confirm), and an expired one can't be answered.
- Every Figma state in the phase's frames has a preview, at phone and adaptive widths, in light and dark and at 200% font.
- `./kotlin test -p android` passes for domain, testing, network, local, data, ui, talks impl and shared, and `scripts/lint.sh` is clean.

## Related Docs

- Requirements: `docs/requirements.md` (Talks models; `TalkSubmissionRepository` writes; outbox).
- Architecture: `docs/architecture.md` (feature modules, scene roles, outbox).
- Preferences: `docs/preferences.md`; UI rules in `.claude/rules/android-ui.md`.
- Contract: `docs/api/contract.md` (Talks and notifications).
- Figma: page "Call for Speakers" (50:242), sections Submit a talk (112:688) and Panel discussions (435:4441, 443:9933).
