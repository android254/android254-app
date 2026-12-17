# Phase 33: Specification

## Requirements

### R1. Ticket card stays centred
- The full `TicketCard` fills the width it's given, and its content is centred whatever the footer's length.
- Applies on the Fold's outer screen (footer on one line) and on a phone where the footer wraps.
- **Check:** `TicketCard` previews in `core/ui` and `core/platform` (`QrCode.kt`) show centred content; the maintainer's screenshots of the Ticket screen on both devices show the card centred.

### R2. Event and date on one line
- The ticket shows "<event title> · <day, time>", e.g. "January Android254 & Kotlin Meetup · Sun 24 Jan, 9:30 AM", as one block of text that wraps when it doesn't fit.
- `core/ui/README.md` describes the new `TicketCard` signature.
- **Check:** `TicketPresentationTest` asserts the joined line; the Ticket screen previews show one line; README matches the code.

### R3. No default for `isOrganiser` in the domain
- `Member.isOrganiser` has no default value. Every place that builds a `Member` says whether the member is an organiser.
- `MemberDto.isOrganiser` keeps its `false` default, since the contract says an omitted field means `false`.
- **Check:** `core/domain/src/people/Member.kt` has `val isOrganiser: Boolean` with no default; `./kotlin test -p android` passes.

### R4. The organiser role is documented and handed over
- `docs/api/contract.md` says that `isOrganiser` on `GET /v1/me` comes from a team-managed organiser record, not from the member's profile; that `PUT /v1/me` ignores an `isOrganiser` field; and that the check-in endpoints return `FORBIDDEN` to a non-organiser. A changelog entry records the change.
- An issue body for the backend developer lists the work, following `backend/README.md` "Making a change": migration first, explicit grants, no member-writable path, pgTAP tests, smoke test.
- **Check:** read the contract's People and Attendance sections and the changelog; read `backend-issue.md` in this phase's folder.

### R5. Event-day Home spacing follows the screenshot comparison
- The gap between event-day Home sections (offline note, header, ticket, now and next, venue, host) is the one the maintainer chose after comparing device screenshots with Figma. Normal Home is unchanged.
- **Check:** `design.md` "Event-day section gap" names the choice and the screenshots; `HomeEventDayBody` previews and a device screenshot show that gap.

## Non-Functional Requirements

- **NF1. Large text:** the ticket card and event-day Home work at 200% font: nothing clipped, everything scrolls. Checked in the 200% previews and the maintainer's 200% screenshots (the shots #218 never had).
