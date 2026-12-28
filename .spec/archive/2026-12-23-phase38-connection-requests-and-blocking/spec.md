# Phase 38: Specification

## Requirements

### R1. Contract
- Community → Connections gains the connection request endpoints: send (`POST /v1/me/connection-requests/{memberId}`, body `{ "note": string | null }`, with an `Idempotency-Key`), withdraw (`DELETE …/{memberId}`), accept (`POST …/{memberId}/accept`), ignore (`POST …/{memberId}/ignore`), undo ignore (`POST …/{memberId}/restore`) and list (`GET /v1/me/connection-requests`), each with its reply, errors and repository function.
- `ConnectionRequest`: `{ "member": Member, "note": string | null, "sentAt", "sharedTopics": [topic name] }`. The list reply is `{ "received": [ConnectionRequest], "sentCount" }`, received newest first, pending only.
- `ConnectionState` gains `{ "type": "REQUEST_SENT", "sentAt" }` and `{ "type": "REQUEST_RECEIVED", "request": ConnectionRequest }`; the app treats an unknown type as `NOT_CONNECTED`.
- `POST /v1/me/connections/{memberId}` is removed. A note states the two ways to connect: profile = request, scan = instant.
- People gains block (`POST /v1/me/blocks/{memberId}`), unblock (`DELETE /v1/me/blocks/{memberId}`), the blocked list (`GET /v1/me/blocks`, `MemberSummary` newest first) and report (`POST /v1/members/{memberId}/reports`, body `{ "reason": "SPAM" | "HARASSMENT" | "OTHER" }`), plus the hiding rule.
- Notifications gain the `CONNECTION_REQUEST` type with a `MEMBER` target. A changelog entry dated 2026-12-23 or later.
- **Check:** read `docs/api/contract.md`; every endpoint above has a row with Token, reply, errors and repository function; `grep -n "connections/{memberId}\` |" docs/api/contract.md` shows no `POST` row.

### R2. Send a connection request
- A member sends a request to another member with an optional note of at most 200 characters (a blank note is stored as null). The sender's state becomes `REQUEST_SENT` and the recipient's `REQUEST_RECEIVED`.
- Errors: own ID or a note over 200 → `VALIDATION_FAILED`; no such member, or a blocked member either way → `NOT_FOUND`; already connected or already requested → `CONFLICT`; guest → `UNAUTHORIZED`.
- If the recipient already has a pending or ignored request to the sender, sending connects the two instead and returns `CONNECTED`.
- The recipient gets one `CONNECTION_REQUEST` notification ("<name> wants to connect", the note or a default body) whose target is the sender's profile.
- **Check:** `backend/supabase/tests/connection_requests_test.sql` and the request checks in `backend/scripts/smoke.sh`.

### R3. Withdraw, accept, ignore and undo
- The sender withdraws a pending or ignored request; it's deleted with the recipient's unread request notification, and both states return to `NOT_CONNECTED`.
- The recipient accepts a pending or ignored request: the two are connected (reply `201` with `Connection`) and the request is gone.
- The recipient ignores a pending request: it leaves their list and their state shows `NOT_CONNECTED`, while the sender still sees `REQUEST_SENT`. Undo (`restore`) puts it back to pending.
- Each action on a request that doesn't exist (or a blocked member) → `NOT_FOUND`; guest → `UNAUTHORIZED`.
- **Check:** `connection_requests_test.sql` and `smoke.sh`.

### R4. Request list
- `GET /v1/me/connection-requests` returns the viewer's pending received requests, newest first, each with the requester as `Member`, the note, `sentAt` and the names of topics both share, plus `sentCount` (the viewer's pending and ignored sent requests).
- **Check:** `connection_requests_test.sql` (order, ignored excluded, shared topics) and a `smoke.sh` check.

### R5. Scan stays instant
- `connect_by_code` still connects at once, and deletes any request between the two members either way. The connect-by-ID function is no longer callable by `authenticated`.
- **Check:** `connection_requests_test.sql` (scan with a pending request → connected, no request left) and `connections_test.sql` still passing.

### R6. Block and unblock
- A member blocks another: any connection and request between them is deleted, and from then on neither sees the other in the directory, suggestions, search, profile (`NOT_FOUND`), talks, network, connections, requests, or a code scan (`NOT_FOUND`), and neither can send the other a request.
- Unblock removes the block; nothing is restored. The blocked list returns the members the viewer blocked, newest first. Blocking yourself → `VALIDATION_FAILED`; blocking twice → `CONFLICT`; unblocking someone not blocked → `NOT_FOUND`.
- **Check:** `backend/supabase/tests/blocks_test.sql` walks every member endpoint's function for both members; `smoke.sh` block checks.

### R7. Report
- A member reports another with a reason (`SPAM`, `HARASSMENT`, `OTHER`). The report stores reporter, reported member, reason, the note of any request between them, and the time. No API role can read reports.
- Reporting yourself or an unknown reason → `VALIDATION_FAILED`; no such member → `NOT_FOUND`.
- **Check:** `blocks_test.sql` (report rows, no select grant) and `smoke.sh`.

### R8. App data layer
- Domain: `ConnectionRequestRepository` (send, withdraw, accept, ignore, restore, observe requests), `BlockRepository` (block) and `ReportRepository` (report), every action returning `DomainResult<Boolean>` (accept returns the `Connection`); `ConnectionState` gains `RequestSent` and `RequestReceived`; `NotificationType.ConnectionRequest` in the Community category.
- Network calls for each endpoint, decoded against the contract's examples. Data implementations map errors to `DomainError` and, after accept or block, update the cached connection.
- Fakes in `core/testing` for the three repositories.
- **Check:** `./gradlew :core:network:testAndroidHostTest :core:data:testAndroidHostTest :core:testing:testAndroidHostTest`.

### R9. Member profile
- Connect opens the "Connect with <name>" sheet (Figma `2634:11630`, `2634:11695`): shared-topic line, note field with the 200 counter, Cancel and Send request. Sending shows "Request sent to <first name>" with Undo (withdraws), and the button becomes Requested.
- Send failed (`2634:12059`) keeps the sheet open with the note, an error note and Try again.
- Tapping Requested (`2634:11901`) asks "Withdraw request?" (`2634:11971`) with Keep request and Withdraw.
- A received request (`2634:11277`) shows the request card ("<first name> wants to connect · 2h", note, Ignore, Accept) in place of Connect.
- A guest tapping Connect still gets "Sign in to connect".
- **Check:** `MemberProfileViewModelTest` asserts the emitted states and effects; previews of the sheet, Requested, withdraw dialog and received card.

### R10. Connection requests screen
- Lists received requests as cards (Figma `2635:11039`): avatar, name, age, headline, "N topics in common · …", the quoted note, Ignore and Accept, and a menu. A header line counts them ("2 people want to connect. Ignoring is private: they won't be told.").
- Accept removes the card and shows "You and <first name> are now connected" with View (opens the profile) (`2635:11191`). Ignore removes it and shows "Request from <first name> ignored" with Undo (`2636:12949`).
- Empty (`2635:11246`): "No requests right now" with the Quick connect hint. Loading and error with Retry.
- A "Sent requests" row shows "<n> pending" and isn't tappable until the sent list is designed (#271).
- **Check:** `ConnectionRequestsViewModelTest`; `ConnectionRequestsContent` previews for default, empty and error.

### R11. Report and block from the card menu
- The card's menu (Figma `2636:12969`) has Report and Block <first name>.
- Report opens a sheet with the three reasons and Send report; sending shows a confirmation toast.
- Block asks for confirmation (destructive); blocking removes the card and shows "<first name> blocked".
- **Check:** `ConnectionRequestsViewModelTest` (report sent, block removes the request); previews of the menu, report sheet and block dialog.

### R12. Developer network
- When requests are waiting, the People tab shows the banner (Figma `2635:10939`): "<n> connection requests", "<first requester> and <n-1> other(s) want to connect", the first requester's avatar; tapping it opens Connection requests. No banner with zero or on failure.
- Connect on a suggestion card opens the note sheet; after sending, the card shows Requested and is disabled.
- **Check:** `DeveloperNetworkViewModelTest`; `DeveloperNetworkContent` preview with the banner; `MemberCard` previews with Requested.

### R13. Notification lands on the request
- Tapping a `CONNECTION_REQUEST` notification opens the requester's profile, which shows the received-request card.
- **Check:** `NotificationMappers` test for the type; device check step.

## Non-Functional Requirements

- **NF1. Previews:** every new or changed composable has previews in light, dark and 200% font through the project's grouped annotations; screens use `Android254ScreenPreviews`.
- **NF2. Grants:** every new table and function has explicit grants (`backend/README.md` → "Making a change"), and pgTAP checks `anon` can't call them.
- **NF3. Copy:** copy not in Figma (block dialog, report sheet, toasts for report and block) is listed under "Needs your decision" in the walkthrough until approved.
- **NF4. Device evidence:** the PR has real-device screenshots or a recording in light and dark.
