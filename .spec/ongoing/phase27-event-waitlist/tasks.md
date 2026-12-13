# Phase 27: Tasks

Module names differ from paths: the events module is `events-impl`, `core/ui` is `ui` and `core/testing` is `testing`. Use `-p android --include-module=<name>`, not `-m`. Don't boot an emulator, run `./kotlin run` or use adb. Don't add comments or KDoc (see `.claude/rules/code-structure.md`). Copy uses the typographic apostrophe (’).

```
1. Seat status, badge and tile tone logic              (independent)
   └─> 2. Few seats left and Full on the screen
          └─> 3. RSVP'd and waitlisted actions
4. "Waitlist promoted" demo scenario                   (independent)
   └─> 5. Detect a promotion in the ViewModel
          └─> 6. Promotion toast                       (after 3 and 5)
                 └─> 7. Maestro flow and full checks   (after 2 to 6)
```

---

### Task 1: Seat status, badge and tile tone logic
**Serves:** R1, R2
**Files:** `feature/events/events-impl/src/detail/viewmodel/EventDetailUiState.kt` (edit), `feature/events/events-impl/src/detail/EventDetailPresentation.kt` (edit), `feature/events/events-impl/test/detail/EventDetailPresentationTest.kt` (edit), `feature/events/events-impl/test/detail/viewmodel/EventDetailViewModelTest.kt` (edit)
**Pattern:** `feature/events/events-impl/src/detail/EventDetailPresentation.kt`

- [x] In `EventDetailUiState.Content`, add `val seatStatus: SeatStatus get() = seatStatus(event)` in the class body, using `ke.kotlinke.android254.core.domain.rules.seatStatus`. Don't add a constructor parameter.
- [x] In `EventDetailPresentation.kt`, add `internal enum class EventDetailBadge { Cancelled, Going, Waitlisted, Full, FewSeats, Open }` and `internal fun eventBadge(status: EventStatus, rsvp: RsvpStatus, seats: SeatStatus): EventDetailBadge`, which returns the first match in that order. `SeatStatus.Available` and `SeatStatus.Unlimited` give `Open`.
- [x] In the same file, add `internal fun seatsLeftTone(seats: SeatStatus): StatTileTone`: `FewLeft` gives `Warning`, `Full` gives `Error`, and `Available` and `Unlimited` give `Neutral`.
- [x] Tests in `EventDetailPresentationTest` (assert returned values): each of the six badges; a going viewer at a full event gives `Going`; a cancelled event gives `Cancelled` even when the viewer is going; `seatsLeftTone` for all four seat statuses.
- [x] Tests in `EventDetailViewModelTest` (assert emitted state): `Fixtures.meetup` (90 of 100) gives `seatStatus == SeatStatus.FewLeft(10)`; `Fixtures.fullEvent` gives `SeatStatus.Full`; `RsvpClicked` on `Fixtures.fullEvent`, with a `FakeRsvpRepository` that has no RSVPs and the default scenario, gives `RsvpStatus.Waitlisted(1)`, `confirmationSheet == false` and no effects.
- [x] Check: `./kotlin test -p android --include-module=events-impl`
- [x] Commit: `feat(events): work out seat states for event detail`

### Task 2: Few seats left and Full on the screen
**Serves:** R1, R2, NF2, NF3
**Files:** `feature/events/events-impl/src/detail/EventDetailContent.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** the existing badge `when` in `EventDetailBody` and the RSVP button in `EventRsvpActions`, both in `EventDetailContent.kt`

- [ ] Add strings next to the other `event_detail_` ones, each with its accessor in `Android254Strings`: `event_detail_status_few_seats` "Few seats left · Free entry", `event_detail_status_full` "Full · Waitlist open", `event_detail_join_waitlist` "Join the waitlist".
- [ ] In `EventDetailBody`, choose the badge with `when (eventBadge(event.status, state.rsvp, state.seatStatus))`. Tones: `Full` is Error, `FewSeats` is Warning, and the existing four keep theirs. All keep `showIcon = true`.
- [ ] Pass `seatsLeftTone(state.seatStatus)` as the tone of the seats-left `StatTile`. Leave the other two tiles alone.
- [ ] In `EventRsvpActions`, for `NotResponded` and `Cancelled`: when `state.seatStatus == SeatStatus.Full`, the `RsvpActionButton` text is `EventDetailJoinWaitlist` and its style is `ButtonStyle.Tonal`. Otherwise it stays "RSVP for free" and `Filled`. The pending text, `enabled` and click event don't change.
- [ ] Previews: change `sampleEvent` to `capacity = 180` with `CappedList(emptyList(), 140)`, so the default is neither few nor full. Add to `EventDetailPreviewProvider`: few seats (168 going), full (180 going), and full with `pendingAction = PendingAction.Rsvp`. Compare with Figma `187:15359` and `187:15574`, as described in spec R1 and R2.
- [ ] Check: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`
- [ ] Commit: `feat(events): show few seats left and the waitlist on event detail`

### Task 3: RSVP'd and waitlisted actions
**Serves:** R4, NF3
**Files:** `feature/events/events-impl/src/detail/EventDetailContent.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** `EventRsvpActions` and the `ConfirmDialog` call in `EventDetailContent.kt`

- [ ] In `EventRsvpActions`, make "Show my ticket" `ButtonStyle.Filled` with `leadingIcon = Android254Icons.ConfirmationNumber` and `glow = true`. Its `onClick` stays empty.
- [ ] Give "Add to calendar" `leadingIcon = Android254Icons.CalendarMonth`. It stays `Tonal`, for both going and waitlisted.
- [ ] Add the string `event_detail_cancel_waitlist_body` "You’ll lose your place on the waitlist." with its accessor. In the cancel `ConfirmDialog`, use it as the body when `state.rsvp is RsvpStatus.Waitlisted`, and keep `EventDetailCancelBody` otherwise.
- [ ] Previews: add to `EventDetailPreviewProvider` a full event with `rsvp = RsvpStatus.Waitlisted(2)` and `cancelDialog = true`. The going and waitlisted states are already there.
- [ ] Check: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`
- [ ] Commit: `feat(events): match the RSVP'd actions to Figma`

### Task 4: "Waitlist promoted" demo scenario
**Serves:** R5
**Files:** `core/testing/src/conditions/FakeConditions.kt` (edit), `core/testing/src/fakes/FakeRsvpRepository.kt` (edit), `core/testing/test/fakes/FakeRsvpRepositoryTest.kt` (edit), `core/testing/README.md` (edit), `shared/src/debug/DebugMenuScreen.kt` (edit), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** how `RsvpScenario.Waitlisted` is handled in each of these files

- [ ] Add `WaitlistPromoted` to `RsvpScenario`, right after `Waitlisted`.
- [ ] In `FakeRsvpRepository.rsvp`, handle `WaitlistPromoted` exactly as `Waitlisted`: `rsvpAs(eventId, RsvpStatus.Waitlisted(position = 1))`.
- [ ] In `FakeRsvpRepository.refreshRsvp`, under `WaitlistPromoted`, when the signed-in viewer's current RSVP for the event is `Waitlisted`: issue the ticket with `issueTicket(event, memberId)`, record `RsvpStatus.Going` and return it. Any other current status behaves as it does now, so a second refresh stays going. `offline` and `readFailure` still fail first.
- [ ] Add the string `debug_menu_rsvp_waitlist_promoted` "Waitlist promoted" with its accessor, and the case in `RsvpScenario.label()` in `DebugMenuScreen.kt`. The menu lists every scenario already.
- [ ] Tests in `FakeRsvpRepositoryTest`, with `FakeConditionsState(rsvpScenario = RsvpScenario.WaitlistPromoted)` on `Fixtures.fullEvent`: `rsvp` returns `Waitlisted(1)`; the next `refreshRsvp` returns `Going`, and `observeRsvp` and `observeTicket` then emit going and a ticket; a second refresh still returns `Going`; a refresh while offline fails with `Network` and leaves it waitlisted.
- [ ] In `core/testing/README.md`, add a `FakeRsvpRepository.refreshRsvp(eventId)` line beside the other `FakeRsvpRepository` lines, covering the new scenario.
- [ ] Check: `./kotlin test -p android --include-module=testing --include-module=shared`
- [ ] Commit: `test: add a waitlist promoted RSVP scenario`

### Task 5: Detect a promotion in the ViewModel
**Serves:** R3
**Files:** `feature/events/events-impl/src/detail/viewmodel/EventDetailUiState.kt` (edit), `feature/events/events-impl/src/detail/viewmodel/EventDetailViewModel.kt` (edit), `feature/events/events-impl/test/detail/viewmodel/EventDetailViewModelTest.kt` (edit)
**Pattern:** `applyRsvp` and the test `confirmed going celebrates once and refresh does not replay it`

Heavy task: dispatch the implementer on Sonnet.

- [ ] Add `data object WaitlistPromoted : EventDetailEffect`.
- [ ] In `EventDetailViewModel`, add one private function that takes the new `Rsvp` and sends `WaitlistPromoted` when `visibleRsvp.value?.status` is `Waitlisted`, the new status is `Going`, and the current content (if any) has no `pendingAction` and isn't `checkingStatus`. Call it just before `visibleRsvp.value` is overwritten in the `observeRsvp` collector and in `refreshNow`'s success branch, inside their existing guards. Because `visibleRsvp` is updated right after, whichever runs second sends nothing. Don't call it from `applyRsvp`.
- [ ] Leave `confirmationSheet` and `PlayCelebration` alone: a promotion must not open the sheet.
- [ ] In the test's `viewModel(...)` helper, widen the `rsvps` parameter to `RsvpRepository`, so tests can override `observeRsvp` with `object : RsvpRepository by FakeRsvpRepository(...)`.
- [ ] Tests (collect `viewModel.effects.flow` and assert the list, plus the state):
  - `WaitlistPromoted` scenario on `Fixtures.fullEvent`: `RsvpClicked`, then `RefreshPulled`, gives exactly one `WaitlistPromoted`, `rsvp == Going` and `confirmationSheet == false`; a second `RefreshPulled` adds nothing.
  - An `observeRsvp` that emits `Waitlisted(1)` and then `Going` gives exactly one `WaitlistPromoted` with no event sent by the user.
  - An `observeRsvp` that emits only `Going` gives no effects.
  - A normal RSVP on `Fixtures.openEvent` gives only `PlayCelebration(1L)`.
  - `EventChanged` from a waitlisted event to one the viewer is going to gives no `WaitlistPromoted`.
  - `Going` emitted by `observeRsvp` while a cancel from the waitlist is pending gives no `WaitlistPromoted`.
- [ ] Check: `./kotlin test -p android --include-module=events-impl`
- [ ] Commit: `feat(events): detect a waitlist promotion on event detail`

### Task 6: Promotion toast
**Serves:** R3, NF2, NF3
**Files:** `feature/events/events-impl/src/detail/EventDetailRoute.kt` (edit), `feature/events/events-impl/src/detail/EventDetailContent.kt` (edit, previews only), `core/ui/composeResources/values/strings.xml` (edit), `core/ui/src/resources/Android254Strings.kt` (edit)
**Pattern:** the `RefreshFailed` toast in `EventDetailRoute.kt`

- [ ] Add strings with accessors: `event_detail_waitlist_promoted` "A seat opened up. You’re in!" and `event_detail_view_ticket` "View ticket".
- [ ] In `EventDetailRoute`, turn the `if`/`else if` chain in `CollectEffects` into an exhaustive `when (effect)`, with the existing three cases unchanged. For `WaitlistPromoted`, call `toasts.show(ToastMessage(message, tone = ToastTone.Celebrate, actionLabel = viewTicketLabel, onAction = {}))`. `onAction` can't be null, because the action only shows when it's set.
- [ ] Preview: at the bottom of `EventDetailContent.kt`, add `EventDetailWaitlistPromotedPreview` with `@Android254ScreenPreviews` and `ScreenPreviewWrapper`. It's a `Box` with `EventDetailContent` (going, 141 of 180 seats taken) and, over it at the top centre, the typed `Toast` from `core/ui` with the same message, tone and action, padded with `Android254Theme.spacing.space8`.
- [ ] No new test: the effect is covered by Task 5, and the Route only maps it to the toast.
- [ ] Check: `./kotlin test -p android --include-module=events-impl --include-module=ui`; `./kotlin build -p android`
- [ ] Commit: `feat(events): celebrate a waitlist promotion with a toast`

### Task 7: Maestro flow and full checks
**Serves:** R5, NF1
**Files:** `.maestro/flows/event-waitlist.yaml` (new), `docs/screenshots.md` (edit)
**Pattern:** `.maestro/flows/event-rsvp.yaml` (debug menu, calendar and pull-to-refresh steps) and `.maestro/flows/chapter-switcher.yaml` (changing the home chapter)
**Skill:** device-screenshots (its Maestro quirks only; don't touch a device)

- [ ] Start with `launch-home`, open Profile → Debug menu, choose "Waitlist promoted" and close it.
- [ ] Few seats: Events → Month → January 2027 → `"2027-01-23, 1 event.*"` → Week → "Nairobi meetup: January 2027". Wait for "Few seats left · Free entry" and take `01-few-seats`. Go back.
- [ ] Full: on Home, change the home chapter to Mombasa, then Events → Month → March 2027 → `"2027-03-13, 1 event.*"` → Week → "Mombasa meetup: March 2027". Wait for "Full · Waitlist open" and take `02-full`.
- [ ] Join: scroll to "Join the waitlist" and tap it, scroll up to "You’re on the waitlist", assert "RSVP confirmed" and "Show my ticket" aren't visible, and take `03-waitlisted`.
- [ ] Promoted: from the top of the screen, pull to refresh with the same `swipe` as `event-rsvp.yaml`, wait for "A seat opened up. You’re in!", and take `04-promoted` straight away, because the toast lasts about 4 seconds. Then scroll to "Show my ticket".
- [ ] In `docs/screenshots.md`, add `event-waitlist` to the list of `--flow` names.
- [ ] Check: `cd .maestro && maestro check-syntax flows/event-waitlist.yaml`; `scripts/screenshots.sh --dry-run -d test --flow event-waitlist` lists 4 runs; `./kotlin test -p android --include-module=events-impl --include-module=ui --include-module=testing --include-module=shared`; `./kotlin build -p android`; `scripts/lint.sh --format`, then `scripts/lint.sh` passes; `git diff --stat origin/main -- backend docs/api core/domain core/data core/network` prints nothing.
- [ ] Commit: `test(maestro): screenshot the waitlist states`
