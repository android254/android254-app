# Phase 37: Members endpoints

## Goal

Make People work on the real API. The app's People tab already calls four member endpoints that the Supabase backend
doesn't serve: the directory, suggested members, a member's talks and mentorship requests. On staging, People shows
"Couldn't load the network" and nobody can reach a profile to connect. This phase builds those endpoints, seeds
sample members so staging has people to show, and finishes the connect device check deferred from phase 36. It is
the first of three stacked phases: 37 members endpoints, 38 connection requests, 39 Quick connect.

## What This Phase Delivers

- `GET /v1/members/directory` and `GET /v1/me/suggested-members`, ordered by topics shared with the viewer, hiding
  members who turned off `showInNetwork`.
- `GET /v1/members/{id}/talks`, a member's sessions as a speaker.
- `POST /v1/members/{id}/mentorship-requests`, with a new `mentorship_requests` table.
- A `speaker` tag on members linked to a session speaker, so People's Speakers chip works.
- `GET /v1/members/{id}` returns `NOT_FOUND`, not a server error, for an ID that isn't a member ID.
- Sample members in `seed.sql` (local and staging only), with topics, one linked to a seeded speaker and one who
  accepts mentees.
- The contract's Members section settled and its endpoints marked Live, along with phase 36's connect, network and
  Home "Jobs shortcut meta" rows.

## Out of Scope

- **Connection requests** (phase 38, #268 and #269): Connect on a profile sends a request with a note, the Connection requests
  screen, Requested and withdraw, the network banner, the received-request card, and Report and Block. Until then,
  Connect stays instant.
- **Quick connect** (phase 39, #123): scan, member found, connected, first connection, not a member code, camera
  permission, my code and reset (#125, #126). A scan connects instantly.
- **Sponsor booth sharing** (#127): after the MVP.
- The mentor's side of mentorship: the incoming request screen in Figma and any notification for it.
- People's chips in Figma ("Open to collaborate" in place of "Open to work"). The app keeps its chips.
- Pushing to production, which needs the team's OK after the staging deploy.
- iOS builds and tests (deferred while Xcode is uninstalled).

## Success Criteria

- `supabase test db` and `backend/scripts/smoke.sh` pass on the local stack, including the new member tests.
- On staging with demo mode off, People lists the sample members, the Mentors and Speakers chips filter them, People
  you should meet shows suggestions, a profile shows its talks, Request mentorship works, and Connect connects.
- `./gradlew :core:network:testAndroidHostTest` and `scripts/lint.sh` pass.
- #120 can be closed by the phase PR.

## Related Docs

- `docs/api/contract.md`: People (members table), the `Member` and `MemberTalk` shapes, Connections.
- `backend/README.md`: "Making a change" (grants), the account-deletion rule for new tables, the function table.
- `docs/requirements.md`: API contract, People (`feature/people`).
- `.spec/archive/2026-12-23-phase36-track3-real-endpoints/walkthrough.md`: Current state (connect check deferred).
