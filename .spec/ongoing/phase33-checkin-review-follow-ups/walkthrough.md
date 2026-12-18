# Phase 33: Walkthrough

## Current state

- Done: tasks 1, 2, 3 (PR 1, ready to open; `backend-issue.md` still needs filing), tasks 4, 5 (event-day Home uses 16dp between sections) and task 6 (temporary `OfflineNoteScroll` logging, `println` to logcat `System.out`).
- Next: task 8, which **needs the maintainer**: the Pixel Fold over USB, folded, unlocked and plugged in, and a "go" approving `./kotlin run -m androidApp -p android -d <serial>` and the adb launches. Then task 9 (fix, and remove the logging) and task 7 (device check, which also covers the TicketCard previews no one has looked at yet).
- The logging prints on every build until task 9 removes it; don't open PR 2 before then.
- Branch `fix/checkin-review-follow-ups`, not pushed.
- Known environment: the Fold has two displays, so `adb exec-out screencap` needs `-d 4619827677550801153` (the outer screen). Airplane mode drops wireless adb, so offline runs need USB. Airplane mode leaves Wi-Fi on, so also run `svc wifi disable` (and enable it after). iOS can't be built here. `kotlin.bat test` can hang after its summary: run it with a timeout.

## How to verify

- Task 4: `design.md` "Event-day section gap" and "The offline note must not open out of sight" give the measured gaps and the hidden-note finding.

- Task 1: `./kotlin test -m events-impl -p android` (140 tests) and `./kotlin build -m androidApp -p android`; look at the `TicketCard` previews in light, dark and 200%, including the short-footer one.
- Task 5: `./kotlin build -m home-impl -p android`, `./kotlin test -m home-impl -p android` (70 tests); look at the event-day Home previews in light, dark, 200% and offline.
- Task 3: read `docs/api/contract.md` (People `isOrganiser`, `PUT /v1/me`, Attendance check-in `FORBIDDEN`, 2026-12-17 changelog) and `backend-issue.md`.
- Task 6: `./kotlin build -m androidApp -p android`, `./kotlin test -m home-impl -p android` (70 tests), `scripts/lint.sh`; on a device, `adb logcat | grep OfflineNoteScroll` shows the scroll offset, content start and the note's position.
- Task 2: `./kotlin test -p android` (373 tests); `grep -rn "Member(" --include=*.kt` shows `isOrganiser` passed at every call site.

## Changes by task

### Task 1: TicketCard fills the width and shows one detail line
- `core/ui/src/components/TicketCard.kt`: the inner Column is `fillMaxWidth().padding(space8)`, and `detail: String` replaces `eventLine`/`dateLine`, shown as one centred `bodyMedium` line. A new `TicketCardShortFooterPreview` ("FREE ENTRY") shows the centring.
- `TicketPresentation.kt`: `ticketDetailLine(title, startsAt)` is used by `TicketContent` and tested in `TicketPresentationTest`. The `QrCode.kt` preview and the `core/ui/README.md` entry were updated.
- Follow-up fix round: detekt flagged `StringLiteralDuplication` in the previews (task 1's Check didn't run lint). The repeated overline and name are now the private constants `PREVIEW_OVERLINE` and `PREVIEW_NAME`. The formatter re-wrapped `ticketDetailLine`. `scripts/lint.sh` passes.
- NOTE (review): no one has looked at the previews yet, including the long detail line wrapping at 200%. Task 7 checks them on the device.

### Task 4: Section gap: screenshots against Figma
- Figma frames `199:6970`, `199:21833` and `199:21854` were fetched through the REST API. Layout data: the content column has 16dp item spacing, 8dp top padding and 24dp bottom padding.
- Device shots of demo event-day Home on the current install, in light and dark, at font 1.0 and 2.0, online and offline. Visible gaps in the app are about twice Figma's (table in `design.md`). At 200% nothing clips.
- One of the four offline launches had the note scrolled up under the top bar. This was added as R6 and task 6.
- The phone was restored and checked over adb: dark mode, font 1.0, airplane mode off, Wi-Fi on.

### Task 2: `Member.isOrganiser` without a default
- `core/domain/src/people/Member.kt`: `isOrganiser` has no default. `MemberDto`'s default is unchanged.
- 12 call sites now pass it explicitly, all `false` except the `njeri` fixture, which already had `true`. Files: `core/testing/src/fixtures/PeopleFixtures.kt`, `core/data/test/people/PeopleMappersTest.kt`, `core/domain/test/people/MemberFirstNameTest.kt` and `SharedTopicsTest.kt`. `PeopleMappers.kt` and the `me` fixture already passed it.
- Escalated to Sonnet from the start, because the task touches many files.
- `scripts/lint.sh` found the task 1 detekt issues above. They were fixed in a separate follow-up commit.

### Task 3: Contract and backend handover for the organiser role
- `docs/api/contract.md`: the People `isOrganiser` line now says the flag comes from a team-managed organiser record, is `false` when omitted, and is ignored by `PUT /v1/me`. `PUT /v1/me` gets a line saying it ignores the field. Attendance says all four check-in endpoints return `FORBIDDEN` for non-organisers. A changelog entry dated 2026-12-17 was added.
- New `backend-issue.md` in this phase directory has the six work items, the review link and an Acceptance list.
- Fix round from review notes: item 1 now asks for an own-row `select` policy, `select` granted to `authenticated` only, and an explicit `revoke insert, update, delete` from `anon` and `authenticated`.
- NOTE (review): it could also ask to scope the policy `to authenticated` with `(select auth.uid())`, and to revoke `anon`'s `select`, so local grants match production. Both are optional.

### Task 5: Apply the section gap
- `feature/home/home-impl/src/home/HomeEventDayBody.kt`: all four `Arrangement.spacedBy` calls use `space16` instead of `sectionGap`: both outer columns and the two expanded-layout columns. The expanded Row keeps `space24`.
- `HomeContent.kt` is unchanged. On event day its scrolling Column has one child, `HomeEventDayBody`, so `sectionGap` (32dp) adds nothing there and still applies to normal Home. Offline, the note sits inside `HomeEventDayBody`, so it also gets 16dp.
- Lint passes. No one has looked at the previews yet; task 7 covers them.
- NOTE (review): task 6's text says the offline note is the first child of `HomeContent`'s Column. It is actually the first child of `HomeEventDayBody`'s Column.

### Task 6: Log what scrolls event-day Home (temporary)
- `HomeContent.kt`: the event-day `ScrollState` is a local created just before the content `Column`, below the loading/error early returns, so it keeps its original lifecycle (new, at 0, each time content replaces loading). A `LaunchedEffect` logs once when content shows and collects `snapshotFlow { value to maxValue }`, logging timestamp, `value`, `maxValue`, `isScrollInProgress` and `offline`.
- `HomeEventDayBody.kt`: `EventDayOfflineNote` logs when it first composes and, via `onGloballyPositioned`, its top and bottom in the root.
- No logger exists in the codebase, so it uses `println` with the `OfflineNoteScroll` prefix. No tests (temporary; task 9 removes it).
- Review round 1: the first version hoisted `rememberScrollState()` above the early returns, which would have kept one ScrollState across content → loading → content and could mask the bug. Moved back below them.
- NOTE (reviewer): the `println` logging prints on production builds until task 9.

## Deviations from spec

- R6 was added after planning, at the maintainer's request (2026-12-17).
