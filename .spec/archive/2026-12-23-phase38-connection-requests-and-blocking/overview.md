# Phase 38: Connection requests, report and block

## Goal

Connecting from a profile becomes a request the other member accepts or ignores, so nobody is attached to a stranger without consent (#268). The request card's menu adds Report and Block, so a member can stop someone who keeps asking (#269). A Quick connect scan still connects at once, since both people are there in person. Stacked on phase 37 (members endpoints); phase 39 (Quick connect) stacks on this one.

## What This Phase Delivers

- Backend: send (with an optional note of up to 200 characters), withdraw, accept, ignore and undo-ignore a connection request, extending phase 36's `connections` tables and functions. A `CONNECTION_REQUEST` notification for the recipient.
- Backend: block, unblock and a blocked-members list. A block hides both members from each other on every member endpoint and removes any connection or request between them. A report endpoint stores who reported whom, the reason and the request note, for organisers to read with SQL.
- Contract: the new endpoints, the new connection states, the hiding rule, and how the two ways to connect differ (profile = request, scan = instant). The instant `POST /v1/me/connections/{memberId}` is removed.
- App, member profile: Connect opens the "Connect with <name>" sheet with a note; Send failed keeps the note; Requested with Withdraw request; "Request sent" toast with Undo; the received-request card with Accept and Ignore.
- App, Connection requests screen: Default, Accepted (toast with View), Ignored (toast with Undo), Empty, and the Sent requests row with the pending count. The card menu has Report (reason sheet) and Block <name> (confirm dialog).
- App, Developer network: the "connection requests waiting" banner, and Connect on a suggestion card opens the same note sheet.
- Tapping a connection request notification opens the requester's profile with the request card.

## Out of Scope

- The list of sent requests that the Sent requests row would open: no design yet. The row shows the count only, and withdrawing happens from each profile. Designer issue #271.
- A Blocked members screen with Unblock in the app: backend only this phase. Designer issue #272.
- A notification to the requester when a request is accepted.
- Organiser tools for reading reports; they're read with SQL.
- Quick connect scanning and sponsor booth sharing (phase 39, #127 after the MVP).
- iOS builds and tests (deferred: Xcode uninstalled).

## Success Criteria

- `supabase test db` and `backend/scripts/smoke.sh` pass on the local stack, including tests that a block hides both members on every member endpoint.
- `./gradlew :core:network:testAndroidHostTest :core:data:testAndroidHostTest :core:testing:testAndroidHostTest :feature:people:people-impl:testAndroidHostTest` and `scripts/lint.sh` pass.
- Every Figma state in #268 and the card menu in #269 has a preview in light, dark and 200% font.
- On a staging build, a request sent from one account shows on the other's Connection requests screen and profile, and accepting connects both; blocking removes the member from People.

## Related Docs

- `docs/api/contract.md` → Community → Connections, People and topics.
- `backend/README.md` → "Making a change" (explicit grants).
- `docs/preferences.md` (testing, Koin style), `.claude/rules/code-structure.md`, `.claude/rules/android-ui.md`.
- `core/ui/README.md` (BottomSheet, TextField, Toast, ConfirmDialog, RadioListItem, MemberCard).
- Figma section `2634:11629` and the card menu `2636:12969` (file `DsYW3jrxkn1IyYGIQKwstT`).
