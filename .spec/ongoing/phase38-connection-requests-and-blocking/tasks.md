# Phase 38: Tasks

Branch: `feat/connection-requests` (stacked on phase 37). One PR, `Closes #268` and `Closes #269`. Backend first (tasks 1–6), then the app data layer (7–11), shared UI (12), the People feature (13–20), and checks (21).

```
1. Contract
├─> 2. DB: connection requests ──> 3. DB: blocks ──> 4. DB: reports
│        └─> 5. Functions: requests ──> 6. Functions: blocks and reports
└─> 7. Domain models and interfaces
     ├─> 8. Network: requests ──> 10. Data: requests ─┐
     ├─> 9. Network: blocks, reports, types ──> 11. Data: blocks, reports, fakes
     └─> 12. core/ui: Menu and MemberCard Requested
              └─> 13. Connect sheet ──> 15. Profile VM ──> 16. Profile UI
              └─> 14. Request card, report sheet ──> 17. Requests VM ──> 18. Requests screen
                                                   └─> 19. Network VM ──> 20. Network UI
                                                        └─> 21. Remove instant connect, phase checks
```

---

### Task 1: Contract: connection requests, block and report
**Serves:** R1
**Files:** docs/api/contract.md (edit)

- [x] Under Community → Connections, add rows for the six request endpoints in R1 (send, withdraw, accept, ignore, restore, list), each with **Token**, body, reply, errors (as in R2–R4) and the `ConnectionRequestRepository` function (`send`, `withdraw`, `accept`, `ignore`, `restore`, `observeRequests`). Send takes the `Idempotency-Key`; add it to the header list at line ~121.
- [x] Add a `ConnectionRequest` example and the list reply example next to the `Connection` examples; add `REQUEST_SENT` and `REQUEST_RECEIVED` to the `ConnectionState` cases with the "unknown type reads as `NOT_CONNECTED`" rule.
- [x] Remove the `POST /v1/me/connections/{memberId}` row, and add a note: profile Connect sends a request (R2 auto-accept rule included), a scan connects at once and clears any request between the two.
- [x] Under People, add block, unblock, blocked list and report rows (R6, R7) with `BlockRepository.block` and `ReportRepository.report`, and a "Blocking" paragraph with the hiding rule.
- [x] Under Notifications, add `CONNECTION_REQUEST` (target `MEMBER`, the requester). Add a changelog entry at the top dated 2026-12-23.
- [x] Check: every R1 endpoint has a row; no `POST /v1/me/connections/{memberId}` row remains outside the Changelog.
- [x] Commit: `docs(contract): connection requests, block and report`

### Task 2: Database: connection requests
**Serves:** R2, R3, R4, R5, NF2
**Files:** backend/supabase/migrations/20261223150000_connection_requests.sql (new), backend/supabase/tests/connection_requests_test.sql (new), backend/README.md (edit)
**Pattern:** backend/supabase/migrations/20261223140000_member_talks_and_mentorship.sql

Heavy task: run the implementer on Sonnet. Read `backend/README.md` → "Making a change" first.

- [x] Table `connection_requests (requester_id, recipient_id, note text check (char_length(note) <= 200), status text check in ('PENDING','IGNORED'), created_at)`, primary key `(requester_id, recipient_id)`, cascades on both members, index on `recipient_id`, RLS select for requester or recipient.
- [x] Definer functions, each starting with the `is_member()` check and the error codes used in `20261221130000_connections.sql` (`AN422`, `P0002`, `23505`, `42501`): `send_connection_request(p_member_id uuid, p_note text)` returning `(state text, at timestamptz)` (`REQUEST_SENT`, or `CONNECTED` under R2's reverse-request rule; blank note → null), `withdraw_connection_request`, `accept_connection_request` returning `(member_id, connected_at)`, `ignore_connection_request`, `restore_connection_request` (each returns `true`), and `my_connection_requests()` returning jsonb `{ received: [{ memberId, note, sentAt, sharedTopics: [name] }], sentCount }`.
- [x] Send inserts a `CONNECTION_REQUEST` notification (add the type to the `notifications.type` check) with target `{"type":"MEMBER","id":<sender>}` and a dedupe key that includes the request time; withdraw deletes it while unread.
- [x] `connect_by_code` deletes any request between the pair after connecting; revoke `connect_to_member(uuid)` from `authenticated` (keep it for internal use).
- [x] Explicit grants to `authenticated` only. pgTAP: send/withdraw/accept/ignore/restore results and every error in R2–R3, reverse-request auto-accept, ignored hidden from the recipient's list but `REQUEST_SENT` kept, list order and shared topics, notification created and removed, scan clears requests, `anon` can't execute. Use the test's own members, not the seed.
- [x] Add the migration to `backend/README.md` beside connections.
- [x] Check: from `backend/`, `supabase db reset && supabase test db` (all files pass).
- [x] Commit: `feat(backend): connection requests`

### Task 3: Database: blocks
**Serves:** R6, NF2
**Files:** backend/supabase/migrations/20261223160000_member_blocks.sql (new), backend/supabase/tests/blocks_test.sql (new)
**Pattern:** backend/supabase/migrations/20261223130000_member_directory.sql

Heavy task: run the implementer on Sonnet.

- [x] Table `member_blocks (blocker_id, blocked_id, created_at)`, primary key on both, cascades, RLS select for the blocker. Stable definer function `is_blocked_between(a uuid, b uuid)`.
- [x] A restrictive select policy on `members` for `authenticated` hiding rows where `is_blocked_between(auth.uid(), id)` (never the viewer's own row).
- [x] In the same migration, `create or replace` the definer functions that bypass RLS so they skip blocked members: `my_network`, `connect_by_code` (`P0002`), `send_connection_request` (`P0002`), `my_connection_requests`, and any other definer function returning other members (check `member_talks`, `suggested_members`, `member_directory`, `search_members`).
- [x] `block_member(p_member_id)` deletes connection and requests both ways and inserts the block (`AN422` self, `P0002` unknown, `23505` twice); `unblock_member` (`P0002` if none); `my_blocks()` returning `(member_id, blocked_at)` newest first. Each returns as above; grants to `authenticated` only.
- [x] pgTAP: for both directions, the blocked member is absent from `member_directory`, `suggested_members`, `search_members`, a direct `members` select, `member_talks`, `my_network`, `my_connection_requests`; `connect_by_code` and `send_connection_request` fail with `P0002`; the connection and requests are gone; unblock restores visibility; errors; `anon` can't execute.
- [x] Check: `supabase db reset && supabase test db`.
- [x] Commit: `feat(backend): block members`

### Task 4: Database: reports
**Serves:** R7, NF2
**Files:** backend/supabase/migrations/20261223170000_member_reports.sql (new), backend/supabase/tests/blocks_test.sql (edit)
**Pattern:** backend/supabase/migrations/20261223140000_member_talks_and_mentorship.sql

- [x] Table `member_reports (id uuid, reporter_id, reported_id, reason text check in ('SPAM','HARASSMENT','OTHER'), note text, created_at)` with RLS on and no policies, and no grants to `anon` or `authenticated`.
- [x] `report_member(p_member_id uuid, p_reason text)` (definer): `AN422` for self or an unknown reason, `P0002` for an unknown member; copies the note of any request between the two into `note`; returns `true`. Grant execute to `authenticated` only.
- [x] pgTAP (append to `blocks_test.sql`): a report stores the reason and the request note, errors, `authenticated` can't select `member_reports`.
- [x] Check: `supabase db reset && supabase test db`.
- [x] Commit: `feat(backend): report members`

### Task 5: Edge functions: connection requests
**Serves:** R1, R2, R3, R4, R5
**Files:** backend/supabase/functions/me/index.ts (edit), backend/supabase/functions/_shared/connections.ts (edit), backend/scripts/smoke.sh (edit), backend/README.md (edit)
**Pattern:** backend/supabase/functions/me/index.ts (`connectToMember`, `getConnectionState`)

- [x] Routes in `me/index.ts`: `GET /me/connection-requests`, `POST /me/connection-requests/:memberId` (body `note`, idempotency like `connectByCode`), `DELETE /me/connection-requests/:memberId` (204), `POST /me/connection-requests/:memberId/accept` (201 `Connection`), `/ignore` and `/restore` (204). Non-UUID IDs → 404 via `isMemberId`. Errors through `failOnConnection`.
- [x] The list loads each requester as `Member` (`loadMembers` from `_shared/people.ts`) in the function's order.
- [x] `getConnectionState` returns `REQUEST_SENT` (`sentAt`) and `REQUEST_RECEIVED` (`request`) from `connection_requests`; extend `toConnectionState` in `_shared/connections.ts`. Remove the `POST /me/connections/:memberId` route and its handler.
- [x] Smoke checks: each route's success and its errors in R2–R3, state transitions seen through `GET /me/connections/:memberId` for both accounts, guest 401s, and `POST /me/connections/:memberId` → 404. Add rows to the `backend/README.md` function table.
- [x] Check: `supabase functions serve` then `backend/scripts/smoke.sh` (all pass).
- [x] Commit: `feat(backend): connection request endpoints`

### Task 6: Edge functions: blocks and reports
**Serves:** R1, R6, R7
**Files:** backend/supabase/functions/me/index.ts (edit), backend/supabase/functions/members/index.ts (edit), backend/scripts/smoke.sh (edit), backend/README.md (edit)
**Pattern:** backend/supabase/functions/members/index.ts (`POST /members/:memberId/mentorship-requests`)

- [x] `me/index.ts`: `POST /me/blocks/:memberId` (204), `DELETE /me/blocks/:memberId` (204), `GET /me/blocks` (`MemberSummary` list via `loadMemberSummaries`, newest first).
- [x] `members/index.ts`: `POST /members/:memberId/reports` (body `reason`, 201 `{}`), errors through `failOnConnection`.
- [x] Smoke checks: block, then the blocked member is 404 on `GET /members/:id`, absent from the directory and search, and a request to them is 404; unblock restores; report 201 and its 422s; guest 401s. README rows.
- [x] Check: `backend/scripts/smoke.sh` (all pass).
- [x] Commit: `feat(backend): block and report endpoints`

### Task 7: Domain: request, block and report models
**Serves:** R8
**Files:** core/domain/src/commonMain/kotlin/connectionrequests/ConnectionRequestRepository.kt (new), core/domain/src/commonMain/kotlin/connectionrequests/models/ConnectionRequestDomain.kt (new), core/domain/src/commonMain/kotlin/safety/BlockRepository.kt (new), core/domain/src/commonMain/kotlin/safety/ReportRepository.kt (new), core/domain/src/commonMain/kotlin/safety/models/ReportReasonDomain.kt (new), core/domain/src/commonMain/kotlin/community/Connection.kt (edit), core/domain/src/commonMain/kotlin/notifications/Notification.kt (edit), core/domain/src/commonMain/kotlin/notifications/models/NotificationCategoryDomain.kt (edit)
**Pattern:** core/domain/src/commonMain/kotlin/activity/MemberActivityRepository.kt

- [x] `ConnectionRequestDomain(member: Member, note: String?, sentAt: Instant, sharedTopics: List<String>)` and `ConnectionRequestsDomain(received: List<ConnectionRequestDomain>, sentCount: Int)`.
- [x] `ConnectionRequestRepository`: `observeRequests(): Flow<DomainResult<ConnectionRequestsDomain>>`, `refresh(): DomainResult<Boolean>`, `send(memberId, note: String?): DomainResult<ConnectionState>`, `withdraw(memberId)`, `ignore(memberId)`, `restore(memberId)` returning `DomainResult<Boolean>`, and `accept(memberId): DomainResult<Connection>`. KDoc each with errors as in the contract (existing `ConnectionRepository` style).
- [x] `BlockRepository.block(memberId): DomainResult<Boolean>`; `ReportRepository.report(memberId, reason: ReportReasonDomain): DomainResult<Boolean>`; `enum class ReportReasonDomain { Spam, Harassment, Other }`.
- [x] `ConnectionState` gains `RequestSent(sentAt: Instant)` and `RequestReceived(request: ConnectionRequestDomain)`; fix every `when` over it that stops compiling (map both to the current not-connected behaviour for now). `NotificationType.ConnectionRequest` in the Community category.
- [x] Check: `./gradlew :core:domain:testAndroidHostTest :core:data:compileAndroidMain :feature:people:people-impl:compileAndroidMain` (quiet, grep for `e:`).
- [x] Commit: `feat(domain): connection request, block and report models`

### Task 8: Network: connection request calls
**Serves:** R8
**Files:** core/network/src/commonMain/kotlin/connectionrequests/models/ConnectionRequestDtos.kt (new), core/network/src/commonMain/kotlin/connectionrequests/GetConnectionRequests.kt (new), core/network/src/commonMain/kotlin/connectionrequests/SendConnectionRequest.kt (new), core/network/src/commonMain/kotlin/connectionrequests/AnswerConnectionRequest.kt (new), core/network/src/commonMain/kotlin/community/ConnectionDtos.kt (edit), core/network/src/commonMain/kotlin/di/NetworkModule.kt (edit), core/network/src/commonTest/kotlin/connectionrequests/ConnectionRequestsContractTest.kt (new), core/network/src/commonTest/kotlin/fixtures/CommunityFixtures.kt (edit)
**Pattern:** core/network/src/commonMain/kotlin/activity/GetMyActivity.kt; tests follow core/network/src/commonTest/kotlin/community/ConnectionsApiContractTest.kt

Heavy task: run the implementer on Sonnet.

- [x] DTOs: `ConnectionRequestDto(member: MemberDto, note, sentAt, sharedTopics)`, `ConnectionRequestsDto(received, sentCount)`, `SendConnectionRequestBodyDto(note)`. `ConnectionStateDto` gains `RequestSent` (`REQUEST_SENT`) and `RequestReceived` (`REQUEST_RECEIVED`), and decodes an unknown type as `NotConnected` (a polymorphic default in `NetworkJson.kt`, like `NotificationTargetDto`).
- [x] `fun interface GetConnectionRequests`, `fun interface SendConnectionRequest(memberId, note, idempotencyKey): NetworkResult<ConnectionStateDto>`, and `interface AnswerConnectionRequest` with `withdraw`, `accept` (→ `ConnectionDto`), `ignore`, `restore` (→ `NetworkResult<Unit>`), each an `internal class …Impl` on `BackendClient`; register with `singleOf(::XImpl) { bind<X>() }`.
- [x] Contract tests with the contract's JSON examples as fixtures: each path and method, the note body, the idempotency header, the new state types and an unknown type decoding as `NotConnected`, and a 404 → `NetworkError` mapping.
- [x] Check: `./gradlew :core:network:testAndroidHostTest`.
- [x] Commit: `feat(network): connection request calls`

### Task 9: Network: block, report and the notification type
**Serves:** R8, R13
**Files:** core/network/src/commonMain/kotlin/safety/BlockMember.kt (new), core/network/src/commonMain/kotlin/safety/ReportMember.kt (new), core/network/src/commonMain/kotlin/safety/models/ReportBodyDto.kt (new), core/network/src/commonMain/kotlin/notifications/NotificationDtos.kt (edit), core/network/src/commonMain/kotlin/di/NetworkModule.kt (edit), core/network/src/commonTest/kotlin/safety/SafetyContractTest.kt (new)
**Pattern:** core/network/src/commonMain/kotlin/activity/GetMyActivity.kt

- [x] `fun interface BlockMember(memberId): NetworkResult<Unit>` (`POST me/blocks/{id}`); `fun interface ReportMember(memberId, reason: String): NetworkResult<Unit>` (`POST members/{id}/reports`, body `{ "reason" }`). Unblock and the blocked list have no app caller yet, so no calls for them.
- [x] `NotificationTypeDto.CONNECTION_REQUEST`.
- [x] Contract tests: paths, methods, the report body, and a 409 → conflict mapping.
- [x] Check: `./gradlew :core:network:testAndroidHostTest`.
- [x] Commit: `feat(network): block and report calls`

### Task 10: Data: connection request repository
**Serves:** R8
**Files:** core/data/src/commonMain/kotlin/connectionrequests/ConnectionRequestRepositoryImpl.kt (new), core/data/src/commonMain/kotlin/connectionrequests/ConnectionRequestMappers.kt (new), core/data/src/commonMain/kotlin/community/ConnectionMappers.kt (edit), core/data/src/commonMain/kotlin/notifications/NotificationMappers.kt (edit), core/data/src/commonMain/kotlin/di/DataModule.kt (edit), core/data/src/commonTest/kotlin/connectionrequests/ConnectionRequestRepositoryImplTest.kt (new), core/data/src/commonTest/kotlin/notifications/NotificationMappersTest.kt (edit)
**Pattern:** core/data/src/commonMain/kotlin/activity/MemberActivityRepositoryImpl.kt; test follows core/data/src/commonTest/kotlin/activity/MemberActivityRepositoryImplTest.kt

Heavy task: run the implementer on Sonnet.

- [ ] `internal class ConnectionRequestRepositoryImpl`: `observeRequests` emits the latest fetch held in a `MutableStateFlow` (fetching on first collect); `refresh` refetches. `withdraw`, `ignore`, `restore`, `accept` update that state on success (remove or restore the request, decrement nothing for received). `accept` also stores the connection with `ConnectionDao.insertAtTop` like `OfflineFirstConnectionRepository.connect`. `send` generates one idempotency key per call.
- [ ] Mappers: DTO → `ConnectionRequestDomain`, the two new `ConnectionStateDto` cases → `ConnectionState`, `CONNECTION_REQUEST` → `NotificationType.ConnectionRequest`.
- [ ] Koin: `singleOf(::ConnectionRequestRepositoryImpl) { bind<ConnectionRequestRepository>() }`.
- [ ] Tests with lambda fakes of the network calls: first emission maps the list; ignore removes the request and restore brings it back; accept removes it and the connection state reads `Connected`; each failure maps to its `DomainError`; send returns `RequestSent` and `Connected`. `NotificationMappersTest`: the new type.
- [ ] Check: `./gradlew :core:data:testAndroidHostTest`.
- [ ] Commit: `feat(data): connection request repository`

### Task 11: Data and fakes: block, report, requests
**Serves:** R8
**Files:** core/data/src/commonMain/kotlin/safety/BlockRepositoryImpl.kt (new), core/data/src/commonMain/kotlin/safety/ReportRepositoryImpl.kt (new), core/data/src/commonMain/kotlin/di/DataModule.kt (edit), core/data/src/commonTest/kotlin/safety/BlockRepositoryImplTest.kt (new), core/testing/src/commonMain/kotlin/fakes/FakeConnectionRequestRepository.kt (new), core/testing/src/commonMain/kotlin/fakes/FakeBlockRepository.kt (new), core/testing/src/commonMain/kotlin/fakes/FakeReportRepository.kt (new), core/testing/src/commonMain/kotlin/fakes/FakeConnectionRepository.kt (edit), core/testing/src/commonTest/kotlin/fakes/FakeConnectionRequestRepositoryTest.kt (new)
**Pattern:** core/testing/src/commonMain/kotlin/fakes/FakeConnectionRepository.kt

Heavy task: run the implementer on Sonnet.

- [ ] `BlockRepositoryImpl.block`: on success deletes the member's cached connection (`ConnectionDao.delete`) and asks `ConnectionRequestRepository` to drop their request; `ReportRepositoryImpl.report` maps the reason to `SPAM`/`HARASSMENT`/`OTHER`. Koin with `singleOf`.
- [ ] Fakes, using `conditions.call` like `FakeConnectionRepository`: `FakeConnectionRequestRepository` holds a `ConnectionRequestsDomain`, applies each action to it, and exposes `sent: List<Pair<MemberId, String?>>`, `blocked`, `reported` lists for assertions where the call is the result. `FakeConnectionRepository` can be seeded with `RequestSent`/`RequestReceived` states.
- [ ] Tests: block removes the cached connection (observe state → `NotConnected`); the fake's ignore/restore/accept change what `observeRequests` emits.
- [ ] Check: `./gradlew :core:data:testAndroidHostTest :core:testing:testAndroidHostTest`.
- [ ] Commit: `feat(data): block and report repositories, request fakes`

### Task 12: core/ui: Menu and MemberCard Requested
**Serves:** R11, R12, NF1
**Files:** core/ui/src/commonMain/kotlin/components/Menu.kt (new), core/ui/src/commonMain/kotlin/components/MemberCard.kt (edit), core/ui/README.md (edit)
**Pattern:** core/ui/src/commonMain/kotlin/components/ConfirmDialog.kt

Read `core/ui/README.md` first. Figma: the card menu in `2636:12969` (file `DsYW3jrxkn1IyYGIQKwstT`).

- [ ] `Menu(expanded, onDismiss, items: List<MenuItem>, modifier)` with `MenuItem(label, onClick, destructive = false)`: a dropdown on `surfaceContainer` with the theme's shape and `bodyLarge` items at 48dp, matching the Figma menu; plus an `OverflowMenuButton` (IconButton with the more-vert icon and a content description) that anchors it. Previews render the stateless `MenuContent` list.
- [ ] `MemberCard` gains `requested: Boolean = false`: the button reads "Requested", shows the clock icon and is disabled, as `connected` does with its check. Add a Requested sample to `MemberCardPreviewProvider`.
- [ ] README: a `### Menu` section (use when / don't, API, previews) and the `requested` parameter under MemberCard, in the same commit.
- [ ] Previews with `@Android254ComponentPreviews`.
- [ ] Check: `./gradlew :core:ui:testAndroidHostTest`; look at the Menu and MemberCard previews.
- [ ] Commit: `feat(ui): menu and requested member card`

### Task 13: People: Connect sheet
**Serves:** R9, R12, NF1
**Files:** feature/people/people-impl/src/commonMain/kotlin/connect/ConnectRequestSheet.kt (new), core/ui/src/commonMain/kotlin/resources/Android254Strings.kt (edit), core/ui/src/commonMain/composeResources/values/strings.xml (edit)
**Pattern:** feature/talks/talks-impl/src/commonMain/kotlin/invite/InviteSpeakerSheet.kt

Figma: `2634:11630` (empty), `2634:11695` (note added), `2634:12059` (send failed), component `2633:10094`.

- [ ] `ConnectRequestSheetContent(firstName, sharedTopicsLine: String?, note, onNoteChange, sending: Boolean, failed: Boolean, onSend, onCancel)` on `BottomSheetContent`: title "Connect with <first name>", the shared-topics line, `TextField` labelled "Add a note (optional)" with the placeholder "e.g. Loved your coroutines talk. I'd like to swap notes on KMP.", supporting "Say why you'd like to connect", `maxLength = 200`, `minLines` for the multiline box, then "<first name> gets a notification and can accept or ignore your request." Actions: Cancel and Send request (Try again when `failed`, disabled while `sending`).
- [ ] When `failed`, an `InlineNote` with the error tone: "Couldn't send your request. Check your connection and try again. Your note is saved."
- [ ] Strings through `Android254Strings` (check the strings file path with `grep -rn MemberConnected core/ui/src`).
- [ ] Previews with `@Android254ComponentPreviews` and a `PreviewParameterProvider` for empty, note added, sending and failed.
- [ ] Check: `./gradlew :feature:people:people-impl:compileAndroidMain`; look at the previews.
- [ ] Commit: `feat(people): connect request sheet`

### Task 14: People: request card and report sheet
**Serves:** R9, R10, R11, NF1
**Files:** feature/people/people-impl/src/commonMain/kotlin/connectionrequests/ConnectionRequestCard.kt (new), feature/people/people-impl/src/commonMain/kotlin/connectionrequests/ReportMemberSheet.kt (new), core/ui/src/commonMain/kotlin/resources/Android254Strings.kt (edit), core/ui/src/commonMain/composeResources/values/strings.xml (edit)
**Pattern:** feature/profile/profile-impl/src/commonMain/kotlin/settings/SettingsSheets.kt (RadioListItem in a sheet)

Figma: `ConnectionRequestCard` `2633:10095`, the cards in `2635:11039`, the profile variant in `2634:11277`, the menu in `2636:12969`.

- [ ] `ConnectionRequestCard(name, avatarUrl, age: String, headline: String?, sharedTopicsLine: String?, note: String?, onAccept, onIgnore, modifier, onReport: (() -> Unit)? = null, onBlock: (() -> Unit)? = null, title: String? = null, busy = false)`: on `Android254Card`, avatar, name with the age, headline, topics line, the note in a quoted `surfaceContainer` box, Ignore (Outlined) and Accept (Filled) side by side. With `onReport`/`onBlock` the `OverflowMenuButton` shows Report and "Block <first name>". With `title` (the profile variant) it shows "<first name> wants to connect · 2h" instead of the name row.
- [ ] `ReportMemberSheetContent(firstName, selected: ReportReasonDomain?, onSelect, onSend, onCancel, sending)`: title "Report <first name>", one `RadioListItem` per reason ("Spam", "Harassment or abuse", "Something else"), Send report enabled once a reason is picked.
- [ ] Previews with `@Android254ComponentPreviews` and providers: card with note, without note, long name, profile variant, busy; report sheet none selected and one selected.
- [ ] Check: `./gradlew :feature:people:people-impl:compileAndroidMain`; look at the previews.
- [ ] Commit: `feat(people): connection request card and report sheet`

### Task 15: Member profile: requests in the ViewModel
**Serves:** R9, R13
**Files:** feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileUiState.kt (edit), feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileViewModel.kt (edit), feature/people/people-impl/src/commonMain/kotlin/PeopleModule.kt (edit), feature/people/people-impl/src/commonTest/kotlin/profile/MemberProfileViewModelTest.kt (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileViewModel.kt (`connect`, `confirmingRemove`)

Heavy task: run the implementer on Sonnet.

- [ ] `ConnectionStatus` gains `Requested` and `RequestReceived`; `Loaded` gains `connectSheet: ConnectSheetModel?` (note, sending, failed), `confirmingWithdraw: Boolean`, and `receivedRequest: ReceivedRequestModel?` (note, age line).
- [ ] Events: `Connect` opens the sheet (guests still get `SignInToConnect`), `NoteChanged`, `SendRequest`, `CancelSheet`, `RequestedTapped`, `ConfirmWithdraw`, `KeepRequest`, `UndoRequest`, `AcceptRequest`, `IgnoreRequest`. `SendRequest` calls `ConnectionRequestRepository.send`; success closes the sheet and emits `RequestSent(firstName)` (toast with Undo → withdraw); failure keeps the sheet and note with `failed = true`. Accept and Ignore use the repository and emit `NowConnected(firstName)` and `RequestIgnored(firstName)`.
- [ ] Map `ConnectionState.RequestSent` → `Requested` and `RequestReceived` → `RequestReceived` with the card model. Add `ConnectionRequestRepository` to the constructor and its Koin lambda.
- [ ] Tests on fakes asserting emitted state and effects: Connect opens the sheet; send success → Requested + `RequestSent`; send failure → sheet still open with note and `failed`; Requested → withdraw dialog → Withdraw → NotConnected; Undo withdraws; a received request shows the card; Accept → Connected + `NowConnected`; Ignore → NotConnected + `RequestIgnored`; guest → `SignInToConnect`.
- [ ] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest`.
- [ ] Commit: `feat(people): connection requests on the member profile`

### Task 16: Member profile: requests on screen
**Serves:** R9, R13, NF1
**Files:** feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileContent.kt (edit), feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileSections.kt (edit), feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileRoute.kt (edit), core/ui/src/commonMain/kotlin/resources/Android254Strings.kt (edit), core/ui/src/commonMain/composeResources/values/strings.xml (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/profile/MemberProfileContent.kt (the remove-connection dialog)

Figma: `2634:11901` (Requested, toast), `2634:11971` (withdraw), `2634:11277` (received).

- [ ] `ConnectButton` draws Requested as an Outlined button with the clock icon and a chevron; tapping it sends `RequestedTapped`.
- [ ] `MemberProfileContent` shows `ConnectRequestSheetContent` in the modal sheet when `connectSheet` is set, the `ConfirmDialog` "Withdraw request?" / "Your request will be removed. <first name> may already have seen it." with Keep request and Withdraw, and the profile variant of `ConnectionRequestCard` in place of Connect when `receivedRequest` is set.
- [ ] The Route shows the toasts: "Request sent to <first name>" with Undo, "You and <first name> are now connected", "Request from <first name> ignored" with Undo.
- [ ] Add previews to the existing provider: Requested, sheet open, sheet failed, withdraw dialog, received request.
- [ ] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest`; look at the profile previews.
- [ ] Commit: `feat(people): connect sheet, requested and received request on the profile`

### Task 17: Connection requests: ViewModel and key
**Serves:** R10, R11
**Files:** feature/people/people-api/src/commonMain/kotlin/PeopleKeys.kt (edit), feature/people/people-impl/src/commonMain/kotlin/connectionrequests/viewmodel/ConnectionRequestsUiState.kt (new), feature/people/people-impl/src/commonMain/kotlin/connectionrequests/viewmodel/ConnectionRequestsViewModel.kt (new), feature/people/people-impl/src/commonMain/kotlin/PeopleModule.kt (edit), feature/people/people-impl/src/commonTest/kotlin/connectionrequests/viewmodel/ConnectionRequestsViewModelTest.kt (new)
**Pattern:** feature/talks/talks-impl/src/commonMain/kotlin/mytalks/viewmodel/MyTalksViewModel.kt

Heavy task: run the implementer on Sonnet.

- [ ] `@Serializable data object ConnectionRequestsKey : NavKey` registered in `peopleKeyRegistration`.
- [ ] `ConnectionRequestsUiState`: `Loading`, `Error`, `Loaded(requests: List<RequestModel>, sentCount: Int, reporting: ReportModel?, confirmingBlock: RequestModel?)`; `RequestModel` holds only what the card shows plus the member ID and `busy`. Events: `Accept`, `Ignore`, `UndoIgnore`, `Report`, `ReasonPicked`, `SendReport`, `CancelReport`, `Block`, `ConfirmBlock`, `CancelBlock`, `Retry`, `View`. Effects: `NowConnected(firstName, memberId)`, `Ignored(firstName, memberId)`, `ReportSent`, `Blocked(firstName)`, `ActionFailed`, `OpenProfile(memberId)`.
- [ ] `ConnectionRequestsViewModel : Android254ViewModel` reads `ConnectionRequestRepository.observeRequests()`, and uses `BlockRepository`, `ReportRepository`, handling results with `onSuccess`/`onFailure`. Koin: `viewModelOf(::ConnectionRequestsViewModel)`.
- [ ] Tests on fakes asserting emitted state and effects: list shown with sent count; empty list → `Loaded` with no requests; failure → `Error`, Retry → `Loaded`; Accept removes the card and emits `NowConnected`; Ignore removes it, Undo brings it back; Report → pick → Send emits `ReportSent` (the fake's `reported` holds the reason); Block → Confirm removes the card and emits `Blocked`; a failing accept emits `ActionFailed` and keeps the card.
- [ ] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest`.
- [ ] Commit: `feat(people): connection requests view model`

### Task 18: Connection requests: screen
**Serves:** R10, R11, NF1
**Files:** feature/people/people-impl/src/commonMain/kotlin/connectionrequests/ConnectionRequestsRoute.kt (new), feature/people/people-impl/src/commonMain/kotlin/connectionrequests/ConnectionRequestsContent.kt (new), feature/people/people-impl/src/commonMain/kotlin/PeopleModule.kt (edit), core/ui/src/commonMain/kotlin/resources/Android254Strings.kt (edit), core/ui/src/commonMain/composeResources/values/strings.xml (edit)
**Pattern:** feature/talks/talks-impl/src/commonMain/kotlin/mytalks/MyTalksRoute.kt and MyTalksContent.kt
**Skill:** koin-navigation

Figma: `2635:11039` (default), `2635:11191` (accepted), `2636:12949` (ignored), `2635:11246` (empty), `2636:12969` (menu).

- [ ] `ConnectionRequestsContent(state, onEvent)` on `Android254Scaffold` with a back `TopBar` "Connection requests": the header line ("<n> people want to connect. Ignoring is private: they won't be told.", singular for 1), a `ConnectionRequestCard` per request with the menu, the "Sent requests · <n> pending" row (not clickable), the `ReportMemberSheetContent` modal when `reporting`, and the block `ConfirmDialog` ("Block <first name>?", "You won't see each other in People, and <first name> can't connect with you or send you requests.", Block (destructive) / Cancel).
- [ ] Empty: `StateMessage` "No requests right now" / "When someone asks to connect, you'll see it here. You can also meet people at the next meetup with Quick connect.", with the Sent requests row below. Loading skeleton and Error with Retry.
- [ ] `ConnectionRequestsRoute`: `val viewModel: ConnectionRequestsViewModel = koinViewModel()`, toasts for each effect ("You and <first name> are now connected" with View, "Request from <first name> ignored" with Undo, "Report sent. Thanks for telling us.", "<first name> blocked", "Something went wrong. Try again."), and `navigation<ConnectionRequestsKey>` in `PeopleModule`. View opens `MemberProfileKey`.
- [ ] Previews with `@Android254ScreenPreviews` and a provider: two requests, one request, empty, error, report sheet open, block dialog.
- [ ] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest`; look at the previews.
- [ ] Commit: `feat(people): connection requests screen`

### Task 19: Developer network: requests banner and suggestion requests (ViewModel)
**Serves:** R12
**Files:** feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkUiState.kt (edit), feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkViewModel.kt (edit), feature/people/people-impl/src/commonTest/kotlin/network/DeveloperNetworkViewModelTest.kt (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkViewModel.kt

- [ ] State gains `requestsBanner: RequestsBannerModel?` (count, first requester name and avatar) from `ConnectionRequestRepository.observeRequests()`, null for zero or a failure; and per-suggestion `requested`, plus `connectSheet` for the suggestion being requested.
- [ ] Suggestion Connect opens the sheet instead of connecting; `SendRequest` calls `send` and marks the card requested; failure keeps the sheet with `failed`. `RequestsBannerTapped` emits `OpenConnectionRequests`.
- [ ] Tests on fakes asserting state: banner with 2 requests names the first requester; no banner at zero or on failure; Connect opens the sheet; send marks the suggestion requested; failure keeps the note.
- [ ] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest`.
- [ ] Commit: `feat(people): request banner and suggestion requests`

### Task 20: Developer network: banner and sheet on screen
**Serves:** R12, NF1
**Files:** feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkSections.kt (edit), feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkContent.kt (edit), feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkRoute.kt (edit), core/ui/src/commonMain/kotlin/resources/Android254Strings.kt (edit), core/ui/src/commonMain/composeResources/values/strings.xml (edit)
**Pattern:** feature/people/people-impl/src/commonMain/kotlin/network/DeveloperNetworkSections.kt

Figma: `2635:10939`.

- [ ] `ConnectionRequestsBanner(count, firstName, avatarUrl, onClick)`: a `primaryContainer` card at the top of the People tab with the avatar, "<n> connection requests" (plural-aware) and "<name> and <n-1> other(s) want to connect" (just "<name> wants to connect" for 1), and a chevron; one TalkBack node with a click label.
- [ ] Suggestion cards pass `requested`; the modal sheet shows `ConnectRequestSheetContent` when `connectSheet` is set; the Route navigates to `ConnectionRequestsKey` on `OpenConnectionRequests` and shows "Request sent to <first name>".
- [ ] Previews: the banner component (1 and 2 requests) with `@Android254ComponentPreviews`; add a banner state and a requested suggestion to the screen's preview provider.
- [ ] Check: `./gradlew :feature:people:people-impl:testAndroidHostTest`; look at the previews.
- [ ] Commit: `feat(people): connection requests banner on the developer network`

### Task 21: Remove instant connect and run the phase checks
**Serves:** R1, R5, R8, NF4
**Files:** core/domain/src/commonMain/kotlin/repository/ConnectionRepository.kt (edit), core/network/src/commonMain/kotlin/community/ConnectionsApi.kt (edit), core/data/src/commonMain/kotlin/community/OfflineFirstConnectionRepository.kt (edit), core/data/src/commonTest/kotlin/support/FakeConnectionsApi.kt (edit), core/data/src/commonTest/kotlin/community/OfflineFirstConnectionRepositoryTest.kt (edit), core/network/src/commonTest/kotlin/community/ConnectionsApiContractTest.kt (edit), core/testing/src/commonMain/kotlin/fakes/FakeConnectionRepository.kt (edit), core/testing/src/commonTest/kotlin/fakes/FakeConnectionRepositoryTest.kt (edit)

- [ ] Delete `ConnectionRepository.connect`, `ConnectionsApi.connectToMember`, their implementations, fakes and tests; nothing else calls them after tasks 15 and 19 (`grep -rn "connectToMember\|connections.connect(" --include=*.kt .` is empty).
- [ ] Run, quietly into a scratchpad log and grep for failures: `./gradlew :core:network:testAndroidHostTest :core:data:testAndroidHostTest :core:testing:testAndroidHostTest :core:ui:testAndroidHostTest :feature:people:people-impl:testAndroidHostTest`, `scripts/lint.sh --format` then `scripts/lint.sh`, and from `backend/` `supabase db reset && supabase test db` and `scripts/smoke.sh`. Fix only what this phase broke.
- [ ] Write the walkthrough's "Test it yourself" for the device check (two staging accounts: send with a note, see the notification and the card, accept, ignore and undo, withdraw, report, block and check People). Ask before installing on a device; the maintainer runs it after the staging deploy, with screenshots in light and dark.
- [ ] Check: all commands above pass; `grep` above is empty.
- [ ] Commit: `refactor(connections): remove instant connect by member ID`
