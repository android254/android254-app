# Phase 37: Specification

## Requirements

### R1. Contract settled for members
- The People section of `docs/api/contract.md` states, for each endpoint below, its parameters, order, errors and
  that it is Live: `GET /v1/members/directory`, `GET /v1/me/suggested-members`, `GET /v1/members/{id}/talks` and
  `POST /v1/members/{id}/mentorship-requests`.
- The `speaker` tag, the tag order and the `showInNetwork` rule are written down.
- Phase 36's connect, network and Home "Jobs shortcut meta" rows are marked Live.
- A changelog entry dated 2026-12-23 records the changes.
- **Check:** read the Changelog, People, Connections and Home sections. No "Pending" is left on a members, connections
  or jobs endpoint.

### R2. Sample members are seeded
- `seed.sql` adds about 6 members with auth users, display names, headlines and topics. One is linked to a seeded
  speaker, one accepts mentees, one is open to work, and one has `showInNetwork` off.
- The seed stays safe to run again (`on conflict do nothing`).
- `people_test` and `profile_test` pass with the seed loaded.
- **Check:** `supabase db reset && supabase test db` passes, and running `seed.sql` a second time changes nothing.

### R3. Member tags and IDs
- A member linked to a session speaker carries `{ "id": "speaker", "label": "Speaker" }`. Tags are in the order
  Speaker, Mentor, Open to collaborate, everywhere a `Member` or `MemberSummary` is returned.
- `GET /v1/members/{id}` with an ID that isn't a valid member ID returns `404 NOT_FOUND`, not `500`.
- `/members/directory` is routed to the directory, never to `/members/{id}`.
- **Check:** pgTAP covers the speaker rule; `scripts/smoke.sh` checks the speaker tag on the seeded speaker member and
  `GET /members/not-a-uuid` → 404.

### R4. Directory
- `GET /v1/members/directory` needs a member's token (`UNAUTHORIZED` otherwise). It is paged with `cursor` and `limit`
  (default 20, max 100).
- It leaves out the viewer and members with `showInNetwork` off.
- `q` matches display name, GitHub handle, headline or a topic name, case-insensitively. `tag` is `speaker`, `mentor`
  or `collaborate`; an unknown tag returns an empty page. `openToWork=true` keeps only members open to work.
- Order: most topics shared with the viewer first, then `displayName`, then ID.
- **Check:** pgTAP for the filters, order and exclusions; `scripts/smoke.sh` for the endpoint.

### R5. Suggested members
- `GET /v1/me/suggested-members` needs a member's token and returns `{ "items": [Member] }` with at most 10 members.
- It leaves out the viewer, members already connected to the viewer, and members with `showInNetwork` off.
- Order: most shared topics first, then `displayName`, then ID.
- **Check:** pgTAP and `scripts/smoke.sh`.

### R6. A member's talks
- `GET /v1/members/{id}/talks` needs a member's token and returns `{ "items": [MemberTalk] }`: each session where the
  member is a speaker, newest `startsAt` first, with `sessionId`, `eventId`, `title`, `eventTitle`, `startsAt` and
  `minutes`.
- An unknown or invalid member ID returns `NOT_FOUND`. A member with no talks returns an empty list.
- **Check:** pgTAP and `scripts/smoke.sh` (the seeded speaker member has talks).

### R7. Mentorship requests
- `POST /v1/members/{id}/mentorship-requests` needs a member's token and returns `201`.
- It returns `VALIDATION_FAILED` when the member doesn't accept mentees or is the viewer, `CONFLICT` when the viewer
  already asked, and `NOT_FOUND` for an unknown or invalid ID.
- A `mentorship_requests` table stores the mentee, mentor and time, one row per pair. A member reads only the rows they
  are part of.
- **Check:** pgTAP and `scripts/smoke.sh`.

### R8. New member data follows the backend rules
- `mentorship_requests` has RLS policies and explicit grants, and references `members` with `on delete cascade` on
  both sides, so `delete_my_account` removes it.
- `backend/README.md` lists each new endpoint and table.
- **Check:** the pgTAP test asserts the grants and that a deleted member's rows are gone; the README function table has
  a row per new endpoint.

### R9. People works on staging
- With demo mode off on a staging debug build, People lists the sample members, the Mentors and Speakers chips filter,
  People you should meet shows suggestions, a profile shows talks, Request mentorship succeeds, and Connect connects.
- **Check:** the manual device check, after the user's OK and the staging deploy.

## Non-Functional Requirements

- **NF1. Local first:** every backend change is a migration, tested with `supabase db reset`, `supabase test db` and
  `scripts/smoke.sh` on the local stack. Nothing is applied to staging or production by hand.
- **NF2. Grants match production:** no endpoint depends on the local stack's automatic grants. The staging deploy after
  merge is the check.
