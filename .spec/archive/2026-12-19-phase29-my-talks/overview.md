# Phase 29: My talks

## Goal

Give members one place to see every talk they've pitched and where it stands, and let them keep editing a submitted
talk until the call for speakers closes on 10 Feb. This is GitHub #174, a Track 3 (Community) follow-up to Call for
Speakers (phase 20, epic #107). It runs side by side with phase 28 (session detail, Track 2).

Designs: Figma "Call for Speakers" page, section "My talks (new)" (`2455:8351`).

## What This Phase Delivers

- A My talks screen: Drafts, Submitted and Decided sections, a call-for-speakers note (open, closed or offline),
  Start a new talk, and the Empty, Error, Loading, Dark and 200% states.
- Talk details redesigned as "Your talk": a status badge and note for each state, Abstract, Topics, a "Where your
  talk is" progress timeline and Outline, with the action each state needs (Edit talk, Fix and resend or Discard
  change, Share the news, View session, Reuse as a new draft).
- Editing a submitted talk in the Submit form ("Edit talk") until the call closes, with Save changes and a Discard
  changes dialog.
- Starting a new talk and resuming a chosen draft from the list, and reusing a talk that wasn't selected as a new draft.
- Accepted talks that carry their scheduled slot (event, date, venue), shown on the list and on Your talk.
- The contract, domain, fakes and `core/data` changes behind all of this. The app keeps binding the fake
  `TalkSubmissionRepository`, so the real endpoints stay Pending.
- Entry points: Home's Submit a talk shortcut, a My talks row in the Profile placeholder, and Back from Your talk.

## Out of Scope

- **Profile's "Your talks" card** (three rows and See all). Profile is Track 1 (#80). This phase gives it `MyTalksKey`
  and adds only a row to today's Profile placeholder.
- **The session page link.** View session opens the event until phase 28's session screen merges. Switching to it is a
  follow-up.
- **"141 people saved it"** on the scheduled session card. Saved sessions are device-only in phase 28, so there's no
  count.
- **The Live poll question field** on Edit talk step 4. Polls aren't part of a talk submission.
- Switching talks to the real API, a Supabase backend for talks, and #171 (whether PUT replaces panelists).
- Tablet and foldable layouts for the new screens (post-MVP), and a closed-call scenario in the debug menu.

## Success Criteria

- Home's Submit a talk opens My talks. Tapping a draft resumes that draft, and Start a new talk starts a blank one.
- A submitted talk can be edited and saved before 10 Feb, and Edit talk is gone after it.
- Every frame in the "My talks (new)" section has a preview in light, dark and 200% font, apart from the out-of-scope
  parts above.
- `./kotlin test` passes for the modules touched, and `./kotlin build -p android` and `scripts/lint.sh` pass.

## Related Docs

- `docs/requirements.md`: the Call for Speakers section and the Talks part of the data layer.
- `docs/architecture.md`: the decision "A submit lands on read-only Talk details" (now replaced by My talks).
- `docs/api/contract.md`: Talks and notifications → Talk submissions.
- `.spec/archive/2026-11-18-phase20-call-for-speakers/`: the Submit flow this phase extends.
