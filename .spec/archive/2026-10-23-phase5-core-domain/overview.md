# Phase 5: Core domain

## Goal

Build `core/domain`, the pure-Kotlin module every feature, `core/data` and `core/testing` will build on, and write the draft API contract that comes out of it. This resolves epic #23 (sub-issues #24–#32). Reuse is the main goal: small value types, one error model, one result type, documented repository interfaces, and a catalogue README so nobody has to redefine a model later.

## What This Phase Delivers

- `core/domain`, a KMP library (android, iosArm64, iosSimulatorArm64) with no Compose, network or storage dependencies (#24).
- Value types: typed IDs, `Money` in KES, and EAT date and time helpers (#24).
- `DomainError` and a `DomainResult` for writes (#25).
- Entities: Member, Chapter, Topic (#26); Event, Session, Speaker, Venue, Sponsor (#27); Rsvp, Ticket, CheckInResult (#28); Job, Connection, TalkSubmission, Notification (#29).
- Repository interfaces for every area, with KDoc on what each emits (#30).
- Domain rules: seat status (warning below 15%, waitlist at 0), event and session phase, and event day in EAT (#31).
- `core/domain/README.md`, a catalogue of every public type and rule.
- `docs/api/contract.md`, the versioned draft API contract for the backend team (#32), written first because it's due 23 Oct.
- One PR from `core-domain` that closes #23 and its sub-issues.

## Out of Scope

- Repository implementations, mappers, DTOs and Room entities (phase 2 of the roadmap: `core/network`, `core/local`, `core/data`).
- Fakes and fixture data in `core/testing` (roadmap phase 2, Track C).
- UI formatting beyond `Money`'s display string: dates, relative times and localised (`sw`) copy belong to the UI layer.
- Badges, mentorship, polls' questions, sponsor impact reports and posters. They get models when their features are planned.
- Sharing the contract with the backend team and the weekly sync; the phase only writes the doc.
- Payloads for backend areas without domain models (push, ratings, content, sponsors directory, mentorship and others). The contract lists them as planned areas; each feature phase defines them.
- Reads the contract implies but no repository exposes yet: an event's attendee list (`GET /v1/events/{id}/attendees`), upcoming/past event filters, and a saved jobs list. The core remote work (roadmap phase 2) adds them when it wires those endpoints.
- Offline check-in (a stored guest list and check-ins synced later). The core remote work designs it; the contract lists it as a planned area.
- Input limits (field lengths, URL formats) on talk submissions and profile updates. Each feature phase sets them from Figma and backend validation; until then the backend's `Validation` error covers them.

## Success Criteria

- `./kotlin build` and `./kotlin test -m domain` pass, and `scripts/lint.sh` is clean.
- `core/domain/module.yaml` lists only kotlinx-datetime, kotlinx-coroutines-core (for `Flow`) and androidx paging-common (for `PagingData`) as dependencies.
- Every requirement's Check in `spec.md` passes.
- `core/domain/README.md` lists every public type, rule and repository.
- `docs/api/contract.md` exists, has a version line and covers every repository area plus the auth flow.

## Related Docs

- Roadmap → Phase 1 → Track B (`docs/roadmap.md`) and the module rules in `docs/architecture.md`.
- Product fields come from `README.md` → Features, with Figma as the design source (links in each sub-issue of #23).
- Testing rules: `docs/preferences.md` → Testing.
