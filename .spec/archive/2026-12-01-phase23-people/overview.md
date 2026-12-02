# Phase 23: People

## Goal

Members can find other developers on the Community tab's People tab: search by skill or name, filter by tag, see their own network (with a map), get suggestions of people to meet, open a member's profile, and connect or remove a connection. This is the third Community feature (roadmap Track 3, week of Dec 21). It replaces the People placeholder that phase 22 left in `feature/community`. GitHub epic #119 (#120–#122).

## What This Phase Delivers

- Domain, contract, network, local, data and fakes:
  - member tags, an open server-defined set (GDE, Mentor, Speaker, KMP specialist, Writer…), and whether a member accepts mentees
  - a member directory sorted by shared topics, with a tag filter
  - suggestions ("People you should meet")
  - the viewer's network graph
  - connect by member ID
  - a member's talks
  - a mentorship request
- `core/platform`: a share service for plain text.
- `core/ui`: a `MemberCard` for the suggestion row.
- `feature/people` (`people-api` + `people-impl`):
  - Developer network: search, filter chips, the Your network card with Show map, People you should meet, and Members. States: Default, New member, Loading, No results, Error, Offline, Dark and 200% font.
  - Member profile: header, tag badge, links, Connect / Connected, In common, Talks, the mentorship callout with Request mentorship, and Share. Remove connection asks for confirmation first. Loading and Error states.
  - From 600dp, the profile opens beside the list. Below 600dp it opens as a single pane.
- Analytics for opening a profile, connecting, removing a connection, requesting mentorship and sharing.
- A Maestro screenshot flow for People.
- People stays on the fake repositories, and the walkthrough lists the new endpoints and contract changes as pending.

## Out of Scope

- Switching to the real Member and Connection repositories (after #120, in hardening #130).
- Quick connect and its scan button next to the search field (the next Track 3 phase, #123). The button isn't shown until then.
- A full "People you should meet" list behind See all, and opening a talk's session (Session detail is Events #96, so talk rows don't navigate yet).
- The navigation drawer and hamburger (#147), and the Content tab (#142).
- Kiswahili strings (#139) and iOS checks (no Xcode).

## Design source

- `~/Desktop/Figma exports/People/Community · People tab (Developer network).png`: one image with every Developer network frame and the 840 list-detail frame, which shows Member profile in the Connected state.
- `~/Desktop/Figma exports/People/Member profile/Member profile.png`: one image with every Member profile frame (Not connected, Full scroll, Connected, Remove connection, Dark, Loading, Error).
- Where the plan departs from Figma or Figma has no frame, `design.md` records the choice.

## Before Task 12

- The maintainer supplies the public profile base URL used by Share.

## Success Criteria

- Community shows Jobs · People, with Developer network under People.
- On fakes, all of these work: search, filter chips, the network card and map, suggestions with Connect, opening a profile, connecting, removing a connection after confirming, requesting mentorship and Share.
- Every state listed above has a preview in light, dark and 200% font.
- `./kotlin test -p android` and `scripts/lint.sh` pass.
- The walkthrough lists the pending People endpoints and contract changes.

## Related Docs

- `docs/roadmap.md` → Features (Track 3 and the definition of done).
- README → Features → People tab (Developer network), and Copy voice.
- `docs/api/contract.md` → People and topics, and Community → Connections.
- `docs/architecture.md` (Community tabs through `CommunityTab`, list-detail).
- `docs/requirements.md` (`MemberRepository`, `ConnectionRepository`, Community, Jobs).
- `core/ui/README.md`, `core/platform/README.md`, `.claude/rules/android-ui.md`.
- Phase 22 (Jobs) in `.spec/archive/2026-11-19-phase22-jobs/` for the feature module pattern.
