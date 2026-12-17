# Phase 33: Check-in review follow-ups

## Goal

Close the fixes on our side from the 17 December review of the merged check-in and event-day PRs (#216, #217, #218, #221), so the ticket matches Figma, the organiser role has a safe home on the backend, and event-day Home's spacing is settled from screenshots. Source: the local note `notes/check-in-review-follow-ups.md` (not committed).

## What This Phase Delivers

- **Ticket card (#155, seen in #216):** the full `TicketCard` stays centred at any width, including the Pixel Fold's outer screen, and shows the event and date on one line, as in Figma `199:21901`: "January Android254 & Kotlin Meetup · Sun 24 Jan, 9:30 AM".
- **Organiser role (#221):** `Member.isOrganiser` loses its default in the domain. The contract says where the flag comes from: a team-managed organiser record that isn't part of the member profile, so `PUT /v1/me` can't set it. A ready-to-post issue for the backend developer describes the work.
- **Event-day Home spacing (#217, #218):** device screenshots compared with Figma `199:6970` and `199:21854` (done 2026-12-17, including the 200% shots #218 never had). The maintainer chose Figma's 16dp, and the app follows.
- **Offline note always visible (#218):** found in the same run. The note sometimes opens scrolled under the top bar. It's fixed so the note always shows at the top.

## Out of Scope

- **Backend code.** The backend developer builds the organiser record, `isOrganiser` on `GET /v1/me`, and `FORBIDDEN` on the check-in endpoints when those endpoints are built. This phase only documents it and hands it over.
- **Victor's open PRs** (#224 scanner and result sheets, #226 manual code, #227 reliability). Their review comments are posted. They stay in phase 30.
- **The tabletop scanner layout** (January scope, Figma `380:3646` and others). It's planned into phase 30.
- **Messages to Victor and the designer** (organiser entry point, result-sheet scope). They happen outside the repo.
- **The Room 4 → 5 version bump without a migration.** Accepted as it is: the destructive fallback clears the cache once.

## Success Criteria

- The Ticket screen's card is centred on a Fold's outer screen and on a phone where the footer wraps, with the event and date on one line.
- `Member(...)` without `isOrganiser` doesn't compile.
- `docs/api/contract.md` says `isOrganiser` is team-managed and that `PUT /v1/me` ignores it, and the backend issue text is ready to post.
- Event-day Home has 16dp between sections, as in Figma.
- The offline note shows in full on every offline launch of event-day Home.

## Related Docs

- Preferences: `docs/preferences.md`. Rules: `.claude/rules/android-ui.md`, `.claude/rules/code-structure.md`.
- Components: `core/ui/README.md` (TicketCard), `core/platform/README.md`.
- Backend: `backend/README.md` "Making a change", for the handover text.
- Contract: `docs/api/contract.md` (People `Member`, Attendance check-ins).
- Previous phase: `.spec/archive/2026-12-15-phase29-event-day-and-ticket/`.
