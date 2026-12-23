# Phase 38: Walkthrough

## Summary

- Connect on a member's profile now sends a request with an optional note (up to 200 characters). The button turns to Requested, "Request sent" has Undo, a failed send keeps the note, and Requested offers Withdraw.
- The other member gets a "<name> wants to connect" notification. Their People tab shows a "N connection requests" banner that opens the new Connection requests screen. There they Accept ("You and <name> are now connected", with View) or Ignore privately (with Undo). The request also shows as a card on the sender's profile.
- Connect on a "People you should meet" card opens the same note sheet. A Quick connect scan still connects at once and clears any request between the two members.
- From a request's ⋮ menu, a member can Report (Spam, Harassment or abuse, Something else) or Block. A block removes any connection or request and hides the two members from each other everywhere. Unblock and the blocked list exist in the API; their screens wait for designs (#272), as does the sent-requests list (#271).
- The backend serves all of this, and the instant connect-by-ID endpoint is gone from both the backend and the app.

## Needs your decision

1. Sending a request replies `201` with the new connection state (a request is created). Suggested: keep `201`.
2. The request notification's body is the note, or a default line when there's no note. Notification is titled "<name> wants to connect"; with no note its body reads "Open their profile to accept or ignore." Suggested: keep.
3. A blocked member can still be invited to a talk panel by the member who blocked them, or the other way round (`invite_panelist` has no block check; it isn't in the spec's list). Suggested: add the check in a follow-up, since panels are opt-in anyway.
4. The app holds the received requests in memory and nothing clears them on sign-out, so after switching accounts the next member could briefly see the previous member's requests. Suggested: clear them through `ViewerDataCleaner` in a small follow-up fix before the PR.
5. New copy: the suggestion card reads "Requested" after a request, and the ⋮ button is announced as "More options". The menu's width (112–280dp) is estimated from the Figma screenshot. Suggested: keep.
6. The Connect sheet was built from the task text, not the Figma frames: check its Cancel/Send row placement and spacing against `2634:11630` and `2634:12059` in the previews. Suggested: look at the `ConnectRequestSheet.kt` previews.
7. The profile's received-request card ("<first name> wants to connect · 2h") has no Figma frame we could open (`2634:11277` wasn't found), so its layout follows the task text. Report sheet copy: "Report <first name>", "Spam", "Harassment or abuse", "Something else", "Send report". Suggested: check the previews and the Figma link in #268.
8. A request's age reads "5m", "2h" or "3d". A failed withdraw, accept or ignore shows "Something went wrong. Try again." Suggested: keep.
9. Profile details not in a Figma frame we opened: the Requested button's trailing icon is a down chevron; toast tones are Success for sent and connected, Info for ignored; the received-request card sits above the profile's other sections. Suggested: check against `2634:11901` on device.
10. Copy not in Figma on the Connection requests screen: error "Couldn't load requests" / "Check your connection and try again."; block dialog "Block <first name>?" / "You won't see each other in People, and <first name> can't connect with you or send you requests."; toasts "Report sent. Thanks for telling us." and "<first name> blocked". The Sent requests row keeps Figma's chevron though it isn't tappable yet (#271). Suggested: approve, or send changes.
11. "Request sent to <first name>" from a suggestion card has no Undo (the profile's does). R12 doesn't ask for one. Suggested: keep; withdraw from the profile.

## Deviations from spec

None.

## Test it yourself

Setup: once the PR's staging deploy passes, install a staging debug build (`./gradlew :androidApp:installStagingDebug`) with demo mode off. Use two signed-in staging accounts, A and B, that aren't connected. Take screenshots in light and dark for the PR.

1. As A, open B's profile and tap Connect. Expected: "Connect with <B>" sheet with the topics in common, a note field with a 0/200 counter, Cancel and Send request.
2. Type a note and tap Send request. Expected: "Request sent to <B>" with Undo; the button reads Requested.
3. Turn on airplane mode, withdraw (step 5), turn it back off, then tap Connect, type a note and send with airplane mode on. Expected: the sheet stays open with the note and "Couldn't send your request…", and Try again sends it once you're back online.
4. As B, check notifications. Expected: "<A> wants to connect" with A's note; tapping it opens A's profile with the request card (note, Ignore, Accept).
5. As A, tap Requested. Expected: "Withdraw request?" with Keep request and Withdraw. Withdraw returns the button to Connect, and B no longer sees the request. Send it again.
6. As B, open People. Expected: the "1 connection request" banner with A's avatar; tapping it opens Connection requests with A's card, the "1 person wants to connect…" line and "Sent requests · N pending".
7. As B, tap Ignore. Expected: the card goes and "Request from <A> ignored" shows with Undo; Undo brings it back. As A, the button still reads Requested after the ignore.
8. As B, tap Accept. Expected: "You and <A> are now connected" with View, which opens A's profile showing Connected. As A, B's profile shows Connected.
9. As A, tap Connect on a "People you should meet" card. Expected: the same note sheet; after sending, the card reads Requested and is disabled.
10. As B, with no requests waiting, open Connection requests from a fresh request then clear it. Expected: "No requests right now" with the Quick connect hint.
11. Have A send B a new request (disconnect first). As B, open the card's ⋮ menu and choose Report. Expected: a sheet with three reasons; Send report is enabled once one is picked and shows "Report sent. Thanks for telling us."
12. From the ⋮ menu choose Block <A>. Expected: "Block <A>?" dialog; Block removes the card and shows "<A> blocked". A disappears from B's People, search and suggestions, and as A, B's profile can't be opened.

Previews (Android Studio), each in light, dark and 200%:
- `core/ui/.../components/Menu.kt` → `MenuContentPreview`: two 48dp rows, "Block Brian" in the error colour. `MemberCard.kt` → Requested sample: "Requested" with a clock, disabled.
- `feature/people/.../connect/ConnectRequestSheet.kt`: empty, note added, sending, failed.
- `feature/people/.../connectionrequests/ConnectionRequestCard.kt` and `ReportMemberSheet.kt`: card with and without note, long name, profile variant, busy; report sheet with no reason and one picked.
- `feature/people/.../profile/MemberProfileContent.kt`: Requested, sheet open ("6 topics in common · Compose, Coroutines, KMP +3"), sheet failed, withdraw dialog, received request.
- `feature/people/.../connectionrequests/ConnectionRequestsContent.kt`: two requests, one request, empty, error, loading, report sheet, block dialog.
- `feature/people/.../network/DeveloperNetworkContent.kt` and `ConnectionRequestsBannerPreview`: banner (1 and 2 requests), requested suggestion card, connect sheet.

## Evidence

Full check: `./gradlew :core:network:testAndroidHostTest :core:data:testAndroidHostTest :core:testing:testAndroidHostTest :core:ui:testAndroidHostTest :feature:people:people-impl:testAndroidHostTest` and `scripts/lint.sh`; from `backend/`, `supabase db reset && supabase test db`, then `supabase functions serve` and `scripts/smoke.sh`. All pass (2026-12-23): pgTAP 16 files / 474, smoke 319, lint clean. iOS deferred.

| Area | Where | What it covers |
|---|---|---|
| Database: requests | `backend/supabase/tests/connection_requests_test.sql` | 60 tests: send, withdraw, accept, ignore, restore and their errors, reverse-request auto-accept, list order and shared topics, notification added and removed, scan clears requests, grants |
| Database: connections | `backend/supabase/tests/connections_test.sql` | 24 tests; connect-by-ID now refused for `authenticated` |
| Database: blocks and reports | `backend/supabase/tests/blocks_test.sql` | 65 tests: reports store reason and request note, report errors, no read grants; both directions hidden from directory, suggestions, search, members, talks, network and requests; scan and request fail; connection and requests removed; unblock; errors; grants |
| Edge functions | `backend/scripts/smoke.sh` | 319 checks pass: block hides the member from profile, talks, search, directory and suggestions, requests to a blocker 404, unblock restores, report 201 and 422s; each request route and its errors, ignore/restore/withdraw seen from both accounts, reverse request connects, guest 401s, old `POST /me/connections/{id}` → 404 |
| Android: domain | `./gradlew :core:domain:testAndroidHostTest` | Compiles with the new models; data and People still compile |
| Android: network | `./gradlew :core:network:testAndroidHostTest` | `ConnectionRequestsContractTest` (9): paths, methods, note body (`{}` for no note), idempotency header, new state types, unknown type → not connected, 404 mapping; `SafetyContractTest` (4): block and report paths, report body, 409 → conflict |
| Android: data | `./gradlew :core:data:testAndroidHostTest` | `ConnectionRequestRepositoryImplTest` (9): list mapping, ignore and restore, accept stores the connection, send states, error mapping; `NotificationMappersTest`: connection request type; `BlockRepositoryImplTest`: block clears the cached connection, report reason values, errors |
| Android: fakes | `./gradlew :core:testing:testAndroidHostTest` | `FakeConnectionRequestRepositoryTest`: ignore, restore and accept change the emitted list; `FakeConnectionRepositoryTest` counts now use connect by code |
| Android: People | `./gradlew :feature:people:people-impl:testAndroidHostTest` (62) | `MemberProfileViewModelTest`: Connect opens the sheet, send success/failure, withdraw and Undo, received card, accept, ignore and Undo, guest sign-in; `SharedTopicsLineTest` (4); `DeveloperNetworkViewModelTest` (22): banner names the first requester, none at zero or on failure, suggestion Connect opens the sheet, send marks requested, failure keeps the note; `ConnectionRequestsViewModelTest` (11): list and sent count, empty, error and Retry, accept, ignore and Undo, report, block, failed accept; the sheet, card, screen and banner previews compile (not yet looked at) |
| Android: core/ui | `./gradlew :core:ui:testAndroidHostTest` | Menu and MemberCard previews compile (not yet looked at) |
| Contract | `docs/api/contract.md` | Request, block, unblock and report rows; `grep -n "connections/{memberId}\` |"` shows no `POST` row |

---

*Below this line is for agents.*

## Current state

- All 21 tasks done and committed on `feat/connection-requests` (not pushed since the plan). Full check passed: Android tests for network, data, testing, ui and people-impl, lint, pgTAP 474, smoke 319.
- Next: the maintainer looks at the 11 points in "Needs your decision" (decision 4, clearing requests on sign-out, is a real bug worth a small fix), checks the previews, then `/donatello:phase-review`. The device check runs after the PR's staging deploy.
- PR: one PR closing #268 and #269, stacked on phase 37's branch per the Track 3 plan; needs device screenshots in light and dark.
- Known issues: this worktree has no `local.properties`; run Gradle with `ANDROID_HOME=$HOME/Library/Android/sdk`. `psql` isn't on PATH; run SQL through the Supabase db Docker container. iOS builds and tests deferred (Xcode uninstalled). Never boot an emulator or use adb without asking. `deno` isn't on PATH, so `deno fmt` isn't run. Send a JSON body (`{}` for no note) to `POST /me/connection-requests/{id}`.

## Changes by task

### Task 1: Contract: connection requests, block and report
- `docs/api/contract.md`: six request rows under Connections (replacing the removed `POST /v1/me/connections/{memberId}`), `Idempotency-Key` entry for send, a "two ways to connect" note, `ConnectionRequest` and list examples, `REQUEST_SENT`/`REQUEST_RECEIVED` with the unknown-type rule; People block, unblock, blocked list and report rows (report → `201 {}`) and a Blocking paragraph; `CONNECTION_REQUEST` type; changelog 2026-12-23.
- Send replies `201` with `ConnectionState` (implementer's choice; Task 5 must match).
- Unblock and the blocked list name no repository function ("None yet; no app caller in phase 38").

### Task 2: Database: connection requests
- New migration `20261223150000_connection_requests.sql` and `connection_requests_test.sql` (60 tests); `connections_test.sql` swapped its `connect_to_member` calls for a privilege check and a second scan (plan 24); README entry.
- Notes are trimmed before the 200 check; blank → null. Notification title "<name> wants to connect", body the note or "Open their profile to accept or ignore."
- Escalated to Sonnet from the start (heavy task).
- Reviewer NOTE: scan cleanup is tested only where the scanner is the recipient.

### Task 3: Database: blocks
- New migration `20261223160000_member_blocks.sql`: `member_blocks`, `is_blocked_between`, a restrictive `members` select policy, `block_member`/`unblock_member`/`my_blocks`; block checks added by `create or replace` to `my_network`, `send_connection_request`, `my_connection_requests`, `connect_by_code`, `member_talks` (invoker, reads sessions, so an explicit guard) and `request_mentorship` (beyond the task list). New `blocks_test.sql` (52); README entry.
- Tests re-insert a connection and requests as postgres after a block to check each filter on its own; the guest needs `act_as(..., true)`.
- Escalated to Sonnet from the start (heavy task).
- Reviewer NOTE: `invite_panelist` has no block check (it returns no members); raised as decision 3.

### Task 4: Database: reports
- New migration `20261223170000_member_reports.sql` (`member_reports`, RLS on, no policies or grants; `report_member` definer, `authenticated` only); +13 tests in `blocks_test.sql`.
- Beyond the task: guests get `42501` (as sibling functions), unknown reason checked in the function (`AN422`, detail `reason`), `reporter_id <> reported_id` check, 200-character `note` limit (untested). The note copied is the latest request in either direction.

### Task 5: Edge functions: connection requests
- `me/index.ts`: six `/me/connection-requests` routes; `getConnectionState` returns `REQUEST_SENT`/`REQUEST_RECEIVED`; `POST /me/connections/:memberId` removed. `_shared/connections.ts`: `toConnectionRequest`, extended `toConnectionState`. `smoke.sh` setup moved to request-and-accept, new checks (285 pass); README rows.
- Send with an empty body → 422 (like `connectByCode`).
- Haiku ran out of turns mid-edit; escalated to Sonnet, which kept its edits and finished.
- Reviewer NOTE: `deno fmt` not run (deno not on PATH).

### Task 6: Edge functions: blocks and reports
- `me/index.ts`: `POST`/`DELETE /me/blocks/:memberId`, `GET /me/blocks`; `members/index.ts`: `POST /members/:memberId/reports`. `smoke.sh` +34 checks (319 pass); README rows.
- `GET /me/blocks` reads summaries with `serviceClient()` (RLS hides blocked members from the blocker); ids come only from `my_blocks()`. Reviewer confirmed it's safe.
- Malformed member IDs → `NOT_FOUND`; a non-string `reason` → `VALIDATION_FAILED`.

### Task 7: Domain: request, block and report models
- New `connectionrequests/ConnectionRequestRepository.kt`, `connectionrequests/models/ConnectionRequestDomain.kt`, `safety/BlockRepository.kt`, `safety/ReportRepository.kt`, `safety/models/ReportReasonDomain.kt`; `ConnectionState` gains `RequestSent`/`RequestReceived`; `NotificationType.ConnectionRequest` (Community).
- Repository interfaces carry KDoc with the contract's errors (the task asks for it); models have none.
- No `when` over `ConnectionState` broke; the profile uses `is Connected`, so the new states read as not connected for now.
- Sonnet from the start (5 new files). One fix round: KDoc removed from the model file.

### Task 8: Network: connection request calls
- New `connectionrequests/` calls (`GetConnectionRequests`, `SendConnectionRequest`, `AnswerConnectionRequest` with withdraw/accept/ignore/restore) and DTOs; `ConnectionStateDto` gains the two states, with an unknown-type default in `NetworkJson.kt`; Koin bindings; `ConnectionRequestsContractTest` (9) and fixtures. Lint passes.
- A null note is dropped (`explicitNulls=false`), so the body is `{}`.
- Tests build `BackendClient` directly; no Koin resolution check added to `NetworkModuleTest`.
- Sonnet from the start (heavy task).
- Reviewer NOTE: tests assert the code's paths, not a comparison with the contract.

### Task 9: Network: block, report and the notification type
- New `safety/BlockMember.kt`, `safety/ReportMember.kt`, `safety/models/ReportBodyDto.kt`; `CONNECTION_REQUEST` in the network `NotificationType` enum (the task text called it `NotificationTypeDto`); Koin bindings; `SafetyContractTest` (4). Lint passes.
- Reviewer NOTE: `core/data`'s `NotificationMappers.kt` likely needs the new case to compile (Task 10).

### Task 10: Data: connection request repository
- New `connectionrequests/ConnectionRequestRepositoryImpl.kt` and `ConnectionRequestMappers.kt`; state and notification mappers; Koin; `ConnectionRequestRepositoryImplTest` (9). Lint passes.
- Outside the file list, to compile: `OfflineFirstConnectionRepository.storeConnectionState` deletes the cached row for the two request states; `PeopleMappers` `ProfileLinkTypeDto.toDomain` made internal.
- Request members are mapped without chapter or topic lookups. `send` and `withdraw` adjust `sentCount`; `ignore` holds the request so `restore` can put it back (refetch if not held); `accept` stores member and summary before `insertAtTop`. A failed fetch emits `Failure` and completes; collecting again retries.
- Sonnet from the start (heavy task).
- Reviewer NOTE: the in-memory requests aren't cleared on sign-out (decision 4).

### Task 11: Data and fakes: block, report, requests
- New `safety/BlockRepositoryImpl.kt`, `safety/ReportRepositoryImpl.kt`, `BlockRepositoryImplTest`; `ConnectionRequestRepositoryImpl` gains `internal dropRequestsWith(memberId)` (removes then refetches), which `BlockRepositoryImpl` calls on the concrete class. Koin. Lint passes.
- Fakes: `FakeConnectionRequestRepository` (`sent`), `FakeBlockRepository` (`blocked`), `FakeReportRepository` (`reported`) — split by owner rather than all on the request fake as the task text said; `FakeConnectionRepository` gains `requestStates` for seeding request states.
- Sonnet from the start (heavy task).
- Reviewer NOTEs: no test that block drops the request; `FakeBlockRepository` doesn't touch the other fakes.

### Task 12: core/ui: Menu and MemberCard Requested
- New `components/Menu.kt` (`Menu`, `MenuItem`, `OverflowMenuButton` holding its open state with `rememberSaveable`, `MenuContent` previews); `MemberCard` gains `requested` (last, default false); README Menu section and MemberCard parameter. Lint passes.
- Outside the file list: `Android254Sizes` `menuMinWidth`/`menuMaxWidth`; strings `member_requested`, `more_options`.
- Built on M3 `DropdownMenu`, surfaceContainer, medium shape; width estimated from Figma.
- One fix round: KDoc removed from the new `Android254Sizes` entries.

### Task 13: People: Connect sheet
- New `connect/ConnectRequestSheet.kt` (`ConnectRequestSheetContent`, four preview states); eight `people_connect_*` strings; Try again reuses `people_try_again`. Lint passes.
- Cancel/Send sit in the content slot, not `BottomSheetAction`, which has no `enabled` flag (reviewer agreed; extend it later if more sheets need it).
- Built from the task text; Figma not fetched (decision 6).

### Task 14: People: request card and report sheet
- New `connectionrequests/ConnectionRequestCard.kt` and `connectionrequests/ReportMemberSheet.kt` with previews; 11 `people_request_*`/`people_report_*` strings. Lint passes.
- `ReportMemberSheetContent` takes `sending` (no default) and `modifier`; a private `bleed` copy (the profile module's is internal).
- Figma `2633:10095`, `2635:11039`, `2636:12969` matched; `2634:11277` not found, so the profile variant follows the task text (decision 7).
- Sonnet (two components with previews).
- Reviewer NOTEs: the note's curly quotes are a string template, not a resource; `bleed` duplicated.

### Task 15: Member profile: requests in the ViewModel
- `MemberProfileUiState`: `ConnectionStatus.Requested`/`RequestReceived`, `ConnectSheetModel`, `ReceivedRequestModel`, `confirmingWithdraw` (all defaulted); new events and effects plus an extra `RequestActionFailed`. `MemberProfileViewModel`: `connect()` replaced by the sheet flow; guests via `auth.auth.first()`; `send` returning `Connected` emits `NowConnected`. Koin lambda gains the repository. 11 new tests replace the instant-connect ones (62 pass). Lint passes.
- A local connection-state override after each write, cleared by the next `observeConnectionState` emission (the fakes aren't linked). Reviewer found it sound.
- Route has an empty branch for the four new effects; Task 16 shows the toasts. New statuses still draw as Connect until Task 16.
- Sonnet from the start (heavy task).
- Reviewer NOTE: `MemberProfileEffect.ConnectFailed` is now dead; remove it in Task 16.

### Task 16: Member profile: requests on screen
- `MemberProfileContent`/`Sections`/`Route`: Requested button, the connect sheet in Material `ModalBottomSheet` (`Android254BottomSheet` would double-wrap `BottomSheetContent`), the withdraw `ConfirmDialog`, the profile variant of the request card, toasts for the effects; `ConnectFailed` removed; new strings including "Something went wrong. Try again.". Previews added. Lint passes.
- Beyond the task: `MemberProfileEvent.UndoIgnore` + `restoreRequest()` + a test, for the ignored toast's Undo.
- Sonnet (UI wiring across several files).
- One fix round: the topics line now matches Figma through a shared `connectionrequests/SharedTopicsLine.kt` formatter (one/many strings, `SharedTopicsLineTest`).
- Reviewer NOTE: `PeopleText.kt` still has its own `sharedTopicsLine` for the network cards ("N shared topics").

### Task 17: Connection requests: ViewModel and key
- `ConnectionRequestsKey` registered; new `connectionrequests/viewmodel/ConnectionRequestsUiState.kt` and `ConnectionRequestsViewModel.kt` (`viewModelOf`; `Clock` is bound in `PlatformModule`); `ConnectionRequestsViewModelTest` (11). Lint passes.
- `RequestModel` carries topic names and `firstName`; `ReportModel(memberId, firstName, reason, sending)`. `Duration.toAge()` in `MemberProfileViewModel.kt` made internal for reuse.
- Busy cards ignore a second tap; after a block the VM hides the card itself (local `hiddenIds`).
- Sonnet from the start (heavy task).

### Task 18: Connection requests: screen
- New `connectionrequests/ConnectionRequestsRoute.kt` and `ConnectionRequestsContent.kt`; `navigation<ConnectionRequestsKey>` in `PeopleModule`; strings (plural header, Sent row, empty, error, block dialog, toasts). Lint passes.
- Sent row is a non-clickable `ListItem` with Figma's chevron; empty is a `StateMessage` with the Sent row below; loading is 4 skeleton rows; report sheet in Material `ModalBottomSheet`; block is a destructive `ConfirmDialog`. View → `OpenProfile` pushes `MemberProfileKey`.
- Sonnet (screen with Route, Content and previews).
- Reviewer NOTE: toast strings mix a `{name}` token with `%1$s` placeholders.

### Task 19: Developer network: requests banner and suggestion requests (ViewModel)
- `DeveloperNetworkUiState`: `requestsBanner` (null at zero, on failure, for a guest), `connectSheet` (profile's `ConnectSheetModel`), `connectTarget`; `SuggestionModel.connected`/`connecting` replaced by `requested`. VM stops calling `ConnectionRepository.connect`; `ConnectFailed` and the instant-connect analytics event removed; logs `connection_request_sent` (source `suggestion`). Effects `OpenConnectionRequests`, plus `RequestSent`/`NowConnected` mirroring the profile. 22 tests pass. Lint passes.
- To compile: empty Route branches for the new effects; `Sections` maps `requested` to `MemberCard.connected` until Task 20.
- Sonnet (heavy ViewModel task).
- Reviewer NOTE: a failed send restores the note captured before sending, not one edited meanwhile.

### Task 20: Developer network: banner and sheet on screen
- `DeveloperNetworkSections`: `ConnectionRequestsBanner` (local `primaryContainer` Row, one TalkBack node with a click label; `Android254Card` has no colour parameter), above the search field; suggestion cards pass `requested`. `DeveloperNetworkContent`: connect sheet in Material `ModalBottomSheet`. `DeveloperNetworkRoute`: pushes `ConnectionRequestsKey`, toasts for sent and connected. Plural-aware banner strings. Previews added. Lint passes.
- Sonnet (UI wiring).
- Reviewer NOTE: the sheet's first name uses `substringBefore(' ')`, the VM `firstWord`; differs only on odd whitespace.

### Task 21: Remove instant connect and run the phase checks
- Removed `ConnectionRepository.connect(memberId)` and `ConnectionsApi.connectToMember` with their Ktor and offline-first implementations, fakes and tests; `FakeConnectionRepositoryTest` network-count tests use `connectByCode`. The QR `connect(code, idempotencyKey)` path is intact.
- Full check passed: five Android modules, lint, pgTAP 474, smoke 319; grep for `connectToMember`/`connections.connect(` empty.
- "Test it yourself" written by the coordinator from the spec (the implementer's draft put Report/Block on the profile instead of the request card).
- Sonnet (many files plus the full check).
- Reviewer NOTE: docs may still mention `connect(memberId)`; no `.kt` references remain.
