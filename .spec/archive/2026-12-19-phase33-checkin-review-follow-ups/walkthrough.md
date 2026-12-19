# Phase 33: Walkthrough

## Current state

- Shipped: `TicketCard` fills its width and shows one centred "<event> · <date>" detail line (R1, R2); `Member.isOrganiser` has no default (R3); the contract makes the organiser role team-managed, with `FORBIDDEN` on check-in for non-organisers (R4); event-day Home sections are 16dp apart (R5). All were checked on the Pixel Fold on 2026-12-19.
- Not fixed: R6 (offline note opening out of sight). It didn't reproduce in 60 offline launches and was closed as not reproducible. If it's seen again, capture how the launch happened (touch, tool, posture) before planning a fix.
- Backend: the organisers table and `isOrganiser` on `/me` shipped in #247 (merged 2026-12-17, before this phase's issue #253 was filed). `FORBIDDEN` on the check-in endpoints waits for those endpoints.
- Open: PR 1 (tasks 1–3) and PR 2 (tasks 4–9) aren't opened. Branch `fix/checkin-review-follow-ups`.
- Not checked: a second phone (the Fold at font 2.0 covered the wrapping footer); iOS is deferred (no Xcode).
- Carried over: none.
- Review: approved (round 1, 2026-12-19).

## How to verify

- Whole phase: run `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh`, all expected to pass; then repeat task 7's device check (Ticket screen and event-day Home, online and offline, light/dark × font 1.0/2.0).
- Task 4: `design.md` "Event-day section gap" and "The offline note must not open out of sight" give the measured gaps and the hidden-note finding.

- Task 1: `./kotlin test -m events-impl -p android` (140 tests) and `./kotlin build -m androidApp -p android`; look at the `TicketCard` previews in light, dark and 200%, including the short-footer one.
- Task 5: `./kotlin build -m home-impl -p android`, `./kotlin test -m home-impl -p android` (70 tests); look at the event-day Home previews in light, dark, 200% and offline.
- Task 3: read `docs/api/contract.md` (People `isOrganiser`, `PUT /v1/me`, Attendance check-in `FORBIDDEN`, 2026-12-17 changelog) and `backend-issue.md`.
- Task 6: `./kotlin build -m androidApp -p android`, `./kotlin test -m home-impl -p android` (70 tests), `scripts/lint.sh`; the logging it added was removed in task 9, so this only applies to commit `00e5ae2`.
- Task 8: `design.md` "The offline note must not open out of sight" gives both reproduction rounds and the outcome.
- Task 9: `git diff ae7a39a -- feature/home` is empty and `grep -rn OfflineNoteScroll --include=*.kt .` finds nothing; `./kotlin test -m home-impl -p android` (70 tests).
- Task 7 (Pixel Fold, folded, 2026-12-19, build from the task 9 commit): open demo event-day Home (`am start -S … --ez demo true --ez eventDay true`) and tap the ticket card to reach the Ticket screen; light/dark × font 1.0/2.0.
  - Ticket: the card fills the width and is centred. At 1.0 the detail line "Nairobi meetup: January 2027 · Sat 23 Jan, 9:00 AM" fits on one line. At 2.0 the detail and the footer wrap, centred. Matches Figma `199:21901`.
  - Event-day Home online: 16dp gaps between sections, as decided in task 4.
  - Offline (airplane mode and Wi-Fi off, USB): 20 launches, five per theme and font. In every `uiautomator dump`, the note's top (338 px) is below the top bar's bottom (233 px at 1.0, 252 px at 2.0), so the note was in full every time.
  - The phone was restored and checked: night mode yes, font 1.0, airplane off, Wi-Fi on, DND off, stay-awake 7.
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

### Task 8: Reproduce the hidden offline note on the Fold
- Round 1: 20 launches already offline (light/dark × font 1.0/2.0 × 5), folded, over USB. The note was in full every time, with the scroll at 0 and the note's top at 311 px.
- Round 2: 20 launches going offline 0, 0.5, 1, 2 and 4 s after launch. This caught the note being inserted above online content, and the offline flag flickering in the 2 s launches. The scroll still stayed 0 and the note stayed in full.
- The phone was restored after each round and checked over adb (night mode yes, font 1.0, airplane off, Wi-Fi on, DND off, stay-awake 7).
- The maintainer closed it as not reproducible. Commit message changed from "record why the offline note opens out of sight" to match, since no cause was found.

### Task 9: Fix the offline note's cause (reduced: remove the logging)
- Reduced by the maintainer's decision: no cause was found (task 8), so there's no fix and no new test.
- `HomeContent.kt` and `HomeEventDayBody.kt` restored to their pre-task-6 content; no `OfflineNoteScroll` left. Home-impl tests (70), androidApp build and lint pass.
- Commit message changed from "fix(home): keep the offline note in view…" to match what the change does.

### Task 7: Device check
- Done in the main session over adb on the Fold, with the maintainer's OK, rather than with the maintainer's own shots. The results are under "How to verify".
- The Ticket screen was reached from the Home ticket card, not Events → meetup → "Show my ticket"; it's the same screen.
- No second phone. The Fold at font 2.0 covers the wrapping footer.

## Deviations from spec

- R6 (offline note kept in view): not fixed. The hidden note didn't reproduce in 40 launches on the Fold (task 8), and the maintainer closed it as not reproducible on 2026-12-19. Task 9 only removes the temporary logging.

- R6 was added after planning, at the maintainer's request (2026-12-17).
