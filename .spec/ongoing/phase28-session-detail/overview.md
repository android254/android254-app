# Phase 28: Session detail

## Goal

Let members open any session on a meetup's agenda and see who is speaking, what they'll learn and the resources,
whether the session is upcoming or live. This is issue #96, the last screen in the Events epic (#90).

## What This Phase Delivers

- A Session screen with the Upcoming and Live states, plus Loading, Error, dark theme and 200% font.
- Topics, takeaways, resources and a speaker tag on sessions, from the API contract and Supabase through to the screen.
- Saving a session on the device with the bookmark, and sharing it.
- Opening the screen from event detail's agenda and from a member's talks on their profile.
- Opening a speaker's member profile from the session, when the speaker is a member.

## Out of Scope

- **Live poll**, sponsored or not. The epic leaves the sponsor poll out, and poll votes are a Planned area in the contract with no payload.
- **"You're checked in · Seat A-14"**. Check-in is its own MVP feature (Track 2), no repository gives the viewer's check-in state, and tickets have no seat.
- **"Notifying you · Turn off"** for the recording. It needs push, which comes with Notifications (Track 1).
- **Panel session variants**, and tablet and foldable layouts (post-MVP). A panel still opens, with its speakers listed.
- A list of saved sessions, syncing saved sessions to an account, and the bookmark and Share icons on event detail and its agenda cards.
- Deep links to a session, and opening it from Home's Opening session.
- Pushing the migration and functions to production. That happens after the PR merges, with the team's OK.

## Success Criteria

- From event detail, tapping a talk opens its session, and Back returns to the event.
- Every Figma state listed in issue #96 has a preview in light, dark and 200% font.
- A session with no topics, takeaways or resources shows no empty sections.
- A saved session is still saved after the app restarts.
- `supabase test db` and `scripts/smoke.sh` pass on the local stack with the new session fields.
- `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.

## Related Docs

- Issue #96 (closed by the code PR, not the plan PR). Parent epic: #90.
- `docs/architecture.md` → Key patterns, `docs/requirements.md` → Domain, Local storage, and the Events sections.
- `docs/api/contract.md` → Meetups, and Planned areas. `backend/README.md` → Making a change.
- Figma (file `DsYW3jrxkn1IyYGIQKwstT`): Live `130:2728`, Live full scroll `130:2969`, Upcoming `130:8769`, Live 412 `130:8933`, Dark `130:8974`, Loading `130:9015`, Error `130:9095`, 200% font `188:6105`.
