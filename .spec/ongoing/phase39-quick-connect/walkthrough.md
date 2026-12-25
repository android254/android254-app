# Phase 39: Walkthrough

## Summary

- The API contract now describes looking a member up by their QR code (`GET /v1/members/by-code`) before connecting, and says a block hides a member from that lookup too.
- The database can look a member up by their code without connecting: unknown, reset and blocked codes all read as "not found", and your own code is refused.
- The members API answers `GET /members/by-code` with the member and your connection state with them, without connecting.
- The shared camera permission can now tell "ask again" from "open settings", opens the app's settings page on Android, and refreshes when you come back.
- The app can look up a scanned code (`ConnectionRepository.lookUpCode`) and gets the member, with their topics and chapters filled from the offline cache, plus the connection state; nothing is stored. The demo fake answers the demo member's code (`kke254:member:kevin-kipkemboi`, see `core/testing/README.md`).

## Needs your decision

1. The contract's `MemberFound` example shortens the member (no `bio`, `links`, …), as the other examples do, so it doesn't decode as a full `Member`; the app's contract test uses a complete fixture instead.
   Suggested: leave it shortened, in line with the other examples.

## Deviations from spec

None

## Test it yourself

1. Open `docs/api/contract.md` → Community → Connections. The `GET /v1/members/by-code?qrPayload=` row is there, with a `MemberFound` example under the Connection examples and a 2026-12-25 changelog entry.
2. (Once Quick connect's scan view exists, task 10) On a phone where the camera isn't granted, tap Allow camera and deny it twice. Expected: the button becomes Open settings, and it opens the app's settings page.
3. Grant the camera there and return to the app. Expected: the scanner appears without reopening the screen.

## Evidence

Full check: `./gradlew :androidApp:assembleStagingDebug` plus the Android tests of every touched module (run in task 14).

| Area | Where | What it covers |
|---|---|---|
| Contract | `docs/api/contract.md` | `grep -n "by-code"` lists the row, example and changelog lines |
| Network | `core/network/src/commonTest/kotlin/community/ConnectionsApiContractTest.kt` | `MemberFound` decodes; `GET members/by-code?qrPayload=`; 404 → `NotFound`, 422 → `Validation` |
| Data | `core/data/src/commonTest/kotlin/community/OfflineFirstConnectionRepositoryTest.kt` | lookUpCode success, cached topics resolved, 404/422/network mapping, nothing stored |
| Fake | `core/testing/src/commonTest/kotlin/fakes/FakeConnectionRepositoryTest.kt` | guest, malformed, own, known (connected / requested / not), unknown code, conditions |
| Platform | `core/platform/src/androidHostTest/kotlin/permission/CameraPermissionTest.kt` | permanently-denied rule: refused + no rationale → true; never asked → false; rationale → false |
| Function | `backend/scripts/smoke.sh` | with `supabase functions serve`: by-code returns the member with `NOT_CONNECTED`; own, malformed, missing → 422; unknown → 404; no token or guest → 401; `GET /members/<uuid>` unchanged |
| Database | `backend/supabase/tests/connection_code_lookup_test.sql` | `supabase db reset && supabase test db`: valid, malformed, own, unknown, reset and blocked codes; guest can't execute; nothing written |

---

*Below this line is for agents.*

## Current state

- Done: tasks 1–6 (backend lookup end to end; `lookUpCode` through network, data and the fake; camera `openSettings()` + `permanentlyDenied`).
- Next: task 7 (`ScannerViewfinder` in core/ui).
- Known issues: this worktree needs a git-ignored `local.properties` with `sdk.dir=~/Library/Android/sdk` (added; `ANDROID_HOME` is unset); iOS builds and tests deferred (Xcode uninstalled); `supabase test db` prints a WARNING from notifications_test.sql (intentional `always_fails` constraint), not a failure; `deno` isn't installed, so the smoke run is the only type check for functions.

## Changes by task

### Task 1: Contract: code lookup
- `docs/api/contract.md`: by-code row under Connections, shortened `MemberFound` example, two-ways and Blocking notes extended, changelog entry dated 2026-12-25.
- Reviewer NOTE: the changelog's "a blocked pair gets `NOT_FOUND`" sentence repeats the one before it; could be trimmed.

### Task 2: Database: code lookup
- New migration `20261225120000_connection_code_lookup.sql` (`look_up_member_code`, security definer, execute for `authenticated` only) and a 13-case pgTAP file; `backend/README.md` entry.
- Follows the current `connect_by_code` (after the member_blocks and connection_requests migrations), including the block check; a block in either direction raises `P0002`.
- Reviewer NOTE: the block check runs before the own-code check; harmless, since a member can't block themselves.

### Task 3: Function: by-code route
- `members/index.ts`: `GET /members/by-code` before `/members/:memberId`; missing `qrPayload` → `VALIDATION_FAILED`, other errors via `failOnConnection`.
- `loadConnectionState` (and `loadConnectionRequest`) moved from `me/index.ts` to `_shared/connections.ts`, used by both routes. `smoke.sh`: 8 new by-code cases.
- Reviewer NOTE: `connections.ts` ↔ `people.ts` now import each other; safe (both used only inside function bodies). To remove the cycle later, move `isMemberId` to a leaf module such as `http.ts`.

### Task 4: Domain and network: lookUpCode
- `MemberFoundDomain`, `ConnectionRepository.lookUpCode` (with KDoc), `MemberFoundDto` and `ConnectionsApi.lookUpCode` (`GET members/by-code`), contract tests, `core/network/README.md`.
- Contract test decodes a full `MEMBER_FOUND_JSON` fixture (`CommunityFixtures.kt`), since the contract's shortened example doesn't decode into `MemberDto`.
- Stubs returning `Failure(DomainError.Unknown(null))` in `OfflineFirstConnectionRepository` and `FakeConnectionRepository` (the only two implementations).
- First run blocked: no SDK location in this worktree; added `local.properties` and re-ran with a fresh implementer, which also repaired two misplaced KDoc blocks.

### Task 5: Data and fakes: lookUpCode
- `OfflineFirstConnectionRepository.lookUpCode` + `MemberFoundDto.toDomain(chapters, topics)`; the repository now takes `ChapterTopicDao` to fill the member's topics and chapters from the cache (no Koin change needed). Writes nothing.
- `FakeConnectionsApi` settable result; 6 data tests; `FakeConnectionRepository.lookUpCode` with 8 tests (Validation errors pulled into `malformedCode()`/`ownCode()` for detekt). READMEs for data and testing (demo code `kke254:member:kevin-kipkemboi`).
- Review round 1 found the looked-up member had no topic items (shared topics would always be empty) and new KDoc in existing files; fixed in one round (Sonnet, as planned for this heavy task).
- A member whose topics aren't cached still gets the right count but no items.

### Task 6: core/platform: camera openSettings
- `CameraPermissionState.openSettings()` (Android: app details settings, `FLAG_ACTIVITY_NEW_TASK` outside an Activity; iOS no-op), status re-read on `ON_RESUME`.
- `NotGranted(permanentlyDenied)` from the pure `cameraPermanentlyDenied(refusedBefore, shouldShowRationale)`, 3 new tests; README Camera permission section updated.
- The refusal flag is `rememberSaveable`: survives rotation, not process death (after which the first tap asks, Android answers at once, and the button turns to Open settings).
- Reviewer NOTE: after rotation the status is recomputed on `ON_RESUME`, which fires on recreation; fine in practice.
