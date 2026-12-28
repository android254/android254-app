# Phase 38: Design

### Profile Connect sends a request; a scan connects at once
**Decision:** Connect on a profile or a suggestion card sends a request with an optional note. A Quick connect scan (`POST /v1/me/connections` with a code) still connects instantly and clears any request between the two members.
**Why:** a profile tap shouldn't attach you to a stranger without consent; at a scan both people are present (decided 2026-12-23).
**Tradeoff:** two ways to connect with different rules; the contract states both side by side.

### The instant connect-by-ID endpoint is removed
**Decision:** `POST /v1/me/connections/{memberId}` is removed from the contract and the backend, and `ConnectionRepository.connect` and `ConnectionsApi.connectToMember` are deleted once nothing calls them.
**Why:** it was the only way to connect without consent, and the app no longer needs it.
**Tradeoff:** an older installed build gets `NOT_FOUND` from Connect and shows "Couldn't connect". Acceptable before the MVP release.

### Suggestion cards open the same note sheet
**Decision:** Connect on a "People you should meet" card opens the "Connect with <name>" sheet, and the card then shows Requested.
**Why:** every request from the app can carry a note (maintainer, 2026-12-23).
**Tradeoff:** one more tap than a one-tap request.

### Sending to someone who already asked you accepts their request
**Decision:** when the recipient of a pending or ignored request sends a request back, the server connects the two and returns `CONNECTED`.
**Why:** both have asked, so there is consent on both sides; it avoids two crossing requests.
**Tradeoff:** an ignored request can still turn into a connection if the recipient later changes their mind, which is intended.

### Ignoring is private and undoable
**Decision:** ignore keeps the request with status `IGNORED`: the recipient no longer sees it, and the requester still sees Requested. Undo restores it to pending. Withdraw deletes it (and its unread notification), so the requester can send again later.
**Why:** the design says "Ignoring is private: they won't be told", and the Ignored state has Undo.
**Tradeoff:** a persistent requester can withdraw and resend; Block is the answer to that.

### Requests are read live, not cached
**Decision:** the received requests and sent count come from one `GET /v1/me/connection-requests` call, fetched fresh, with no Room table. Request states arrive through the existing connection state, which keeps caching only `CONNECTED`.
**Why:** the list is short and changes on the other member's actions, so a cache would mostly be stale.
**Tradeoff:** the Connection requests screen needs a connection; offline it shows the error state with Retry.

### Report takes a reason from a sheet
**Decision:** Report opens a bottom sheet with Spam, Harassment or abuse, and Something else; the server copies the pending request's note into the report itself.
**Why:** organisers need a reason to triage (maintainer, 2026-12-23); copying the note server-side means a client can't forge it.
**Tradeoff:** the sheet and its copy aren't designed in Figma; they're built from existing components and flagged for approval.

### Block hides through the members table
**Decision:** a block is one `member_blocks` row; a restrictive RLS policy on `members` hides blocked members (both ways) from every invoker query, and the security-definer functions (`my_network`, `connect_by_code`, requests, reports) check `is_blocked_between` themselves.
**Why:** one rule covers the directory, suggestions, search, profile and talks without editing each function.
**Tradeoff:** definer functions must remember the check; the pgTAP test walks every member endpoint to catch a missed one.

### Unblock and the sent list wait for designs
**Decision:** this phase ships the backend for unblock and the blocked list, and only the count for sent requests. Designer issues: #271 (Sent requests list) and #272 (Blocked members screen).
**Why:** neither has a Figma frame yet (maintainer, 2026-12-23).
**Tradeoff:** a member can't unblock from the app until that screen ships.
