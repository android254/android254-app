# Phase 33: Tasks

```
1. TicketCard: fill width, one detail line      (independent)
2. Member.isOrganiser without a default          (independent)
3. Contract and backend handover                 (independent)
4. Section gap: screenshots vs Figma, decision   (done: 16dp)
   └─> 5. Apply the section gap
       └─> 6. Offline note always in view
1, 5, 6 └─> 7. Device check
```

Tasks 1 to 3 can go in one PR, tasks 4 to 7 in a second.

---

### Task 1: TicketCard fills the width and shows one detail line
**Serves:** R1, R2, NF1
**Files:** `core/ui/src/components/TicketCard.kt`, `core/platform/src/qr/QrCode.kt`, `feature/events/events-impl/src/ticket/TicketPresentation.kt`, `feature/events/events-impl/src/ticket/TicketContent.kt`, `feature/events/events-impl/test/ticket/TicketPresentationTest.kt`, `core/ui/README.md`

- [x] In `TicketCard`, change the inner `Column`'s modifier to `Modifier.fillMaxWidth().padding(spacing.space8)` so it fills the card and centres its children.
- [x] Replace `TicketCard`'s `eventLine` and `dateLine` parameters with one `detail: String`, shown as a single `bodyMedium` `Text` in `onSurfaceVariant`, centred. Update the KDoc so it names `detail` instead of the two lines.
- [x] In `TicketPresentation.kt`, add `internal fun ticketDetailLine(title: String, startsAt: Instant): String` returning `"$title · ${ticketDateLine(startsAt)}"`, next to `ticketDateLine`.
- [x] Update callers: `TicketContent.kt:154` passes `detail = ticketDetailLine(state.event.title, startsAt)`; the `QrCode.kt` preview and the `TicketCard` previews pass "January Android254 & Kotlin Meetup · Sun 24 Jan, 9:30 AM". Add a `TicketCard` preview case with a short footer that stays on one line, so the centring is visible.
- [x] Test: in `TicketPresentationTest`, assert `ticketDetailLine("January Android254 & Kotlin Meetup", meetupStart)` equals "January Android254 & Kotlin Meetup · Sat 23 Jan, 9:00 AM".
- [x] Update `core/ui/README.md` "TicketCard and TicketCardCompact": the new signature and "the detail line (`bodyMedium`)" instead of the event and date lines.
- [x] Check: `./kotlin test -m events-impl -p android`, `./kotlin build -m androidApp -p android` (output to a scratchpad log, grep for `e:`/`FAILED`); look at the `TicketCard` previews in light, dark and 200%.
- [x] Commit: `fix(ui): centre the ticket card and put event and date on one line`

### Task 2: `Member.isOrganiser` without a default
**Serves:** R3
**Files:** `core/domain/src/people/Member.kt`, every `Member(` call site (fakes in `core/testing`, demo data, mappers, tests; about 16 files)

- [ ] Remove `= false` from `val isOrganiser: Boolean` in `Member`. Leave `MemberDto.isOrganiser`'s default as it is.
- [ ] Fix each compile error by passing `isOrganiser` explicitly: `false` everywhere, except where the code or test is about an organiser (keep `true` there). Use `grep -rn "Member(" --include=*.kt` to find them; don't change any other argument.
- [ ] No new tests: existing tests must still pass unchanged in what they assert.
- [ ] Check: `./kotlin test -p android` (log to scratchpad, grep for `FAILED`/`e:`); `scripts/lint.sh --format` then `scripts/lint.sh`.
- [ ] Commit: `refactor(domain): make Member.isOrganiser explicit`

### Task 3: Contract and backend handover for the organiser role
**Serves:** R4
**Files:** `docs/api/contract.md`, `.spec/ongoing/phase33-checkin-review-follow-ups/backend-issue.md` (new)

- [ ] In the People section, rewrite the `isOrganiser` line (around line 263): whether the member can check people in at any event; set by the team in a separate organiser record, not part of the member profile; `false` when omitted; `PUT /v1/me` ignores it.
- [ ] Under `PUT /v1/me`, add one line: an `isOrganiser` field in the body is ignored.
- [ ] In Attendance, under the check-in table, add one line: all four check-in endpoints return `FORBIDDEN` when the caller isn't an organiser.
- [ ] Add a changelog entry dated 2026-12-17 summarising the three points.
- [ ] Write `backend-issue.md`: title "Organiser role: isOrganiser on /v1/me", then the work for the backend developer: (1) a migration adding a team-managed organisers table keyed by member id, with RLS on, `select` granted only as `/me` needs it, and no insert/update/delete grant to `anon` or `authenticated`; (2) `GET /v1/me` returns `isOrganiser` from it; (3) `PUT /v1/me` ignores `isOrganiser`; (4) a SQL helper the check-in endpoints can call to return `FORBIDDEN` when they're built; (5) pgTAP tests in `backend/supabase/tests/` proving a member can't make themselves an organiser, plus `scripts/smoke.sh` coverage of `/me`; (6) follow `backend/README.md` "Making a change" (local first, staging after merge, production with the team's OK). Link the review comment https://github.com/android254/android254-app/pull/221#pullrequestreview-6388651021. No code.
- [ ] Check: read the changed contract sections and the issue text; every point in R4 is there.
- [ ] Commit: `docs(contract): organiser role is team-managed and checked on check-in`

### Task 4: Section gap: screenshots against Figma (main session)
**Serves:** R5, NF1
**Files:** `design.md` (this phase)
**Skill:** device-screenshots

Run in the main session, not by the implementer. Ask the maintainer before any adb or `./kotlin run` use.

- [x] Get Figma screenshots of event-day Home `199:6970` (light), `199:21833` (dark) and `199:21854` (offline) from file `DsYW3jrxkn1IyYGIQKwstT`.
- [x] Get device screenshots of demo event-day Home (`adb shell am start -S -n ke.kotlinke.android254/.MainActivity --ez demo true --ez eventDay true`): light and dark, online and offline, at font 1.0 and 2.0. Either the maintainer takes them on their phone, or, with their OK, the main session takes them with the device-screenshots skill and restores the phone's text size and theme afterwards.
- [x] Put each device shot beside its Figma frame, note the gaps between sections, and show the maintainer.
- [x] Record the maintainer's choice in `design.md` "Event-day section gap" (decision, why, which screenshots), replacing "Pending".
- [x] Commit: `docs: decide the event-day Home section gap`

### Task 5: Apply the section gap
**Serves:** R5
**Files:** `feature/home/home-impl/src/home/HomeEventDayBody.kt`, `feature/home/home-impl/src/home/HomeContent.kt`

- [ ] In `HomeEventDayBody`, replace `spacing.sectionGap` with `spacing.space16` in all four `Arrangement.spacedBy` calls: both outer columns and the two expanded-layout columns. Leave the expanded `Row`'s `space24` and normal Home untouched.
- [ ] `HomeContent`'s scrolling `Column` uses `spacedBy(spacing.sectionGap)` and holds only the event-day body on event day. Confirm it adds no gap there; if it does, keep `sectionGap` for normal Home only.
- [ ] No new tests: spacing is checked in the previews.
- [ ] Check: `./kotlin build -m home-impl -p android` and `./kotlin test -m home-impl -p android` (expect home-impl's 70 tests); look at the `HomeEventDayBody` / event-day Home previews in light, dark, 200% and the offline state.
- [ ] Commit: `fix(home): match Figma's gap between event-day sections`

### Task 6: The offline note is always in view
**Serves:** R6
**Files:** `feature/home/home-impl/src/home/HomeContent.kt`, `feature/home/home-impl/src/home/HomeEventDayBody.kt`, and whatever the diagnosis points to
**Skill:** superpowers:systematic-debugging

Seen on 2026-12-17 on the Pixel Fold's outer screen. Demo event-day Home was launched in airplane mode with Wi-Fi off (light, font 1.0), and the note opened scrolled up under the top bar, with only "…of date." showing. Three other launches showed it normally. Home's body is a `Column` with `verticalScroll(rememberScrollState())` in `HomeContent.kt`, and `EventDayOfflineNote` is its first child, shown only when `offline` is true.

- [ ] Find the cause before changing code. Candidates: the scroll position is above 0 when the note is inserted (a `ScrollState` keeps its pixel offset, so content added above pushes everything down), something brings a lower item into view, or the loading → content swap. Report the cause in the walkthrough.
- [ ] Fix it so that when the note appears while the member is at (or near) the top, Home shows it in full. A member who has scrolled down the page isn't jumped back up.
- [ ] Test: if the fix includes logic outside Compose (e.g. deciding when to scroll to the top), unit-test that function's result in `feature/home/home-impl/test/`. Compose UI tests aren't available under Amper, so the visible result is checked on the device in task 7.
- [ ] Check: `./kotlin test -m home-impl -p android` (home-impl's 70 tests plus any new ones), `./kotlin build -m androidApp -p android`; look at the offline previews.
- [ ] Commit: `fix(home): keep the offline note in view when Home opens offline`

### Task 7: Device check
**Serves:** R1, R2, R5, R6, NF1
**Files:** `walkthrough.md` (this phase)

Run in the main session. The maintainer takes the shots on their devices, as in phase 29.

- [ ] Ask the maintainer for screenshots of the Ticket screen (demo event day, Events → the meetup → "Show my ticket") on the Fold's outer screen and on a phone where the footer wraps, in light and dark, at font 1.0 and 2.0; and of event-day Home after tasks 5 and 6. Launch event-day Home offline (airplane mode and Wi-Fi off, over USB, not wireless adb) five times in light and dark at font 1.0 and 2.0; the note must show in full every time.
- [ ] Compare with Figma `199:21901` (ticket) and the task 4 decision. Record what was checked in the walkthrough's "How to verify".
- [ ] Commit: `docs: record the phase 33 device check`
