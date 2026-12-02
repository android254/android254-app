# Phase 25: Events fixes

## Goal

Fix the Events bugs and leftovers found in the audit after phase 24: give the event detail key its real name, make event deep links open a real event, fix two empty-day bugs on the calendar list, make the detail screen's refresh fast and its failure toast show once, and delete the paged event code nothing uses any more.

## What This Phase Delivers

- `EventPlaceholderKey` renamed to `EventDetailKey`, in `EventsKeys.kt` like the other features' keys; the unused `EventPlaceholderRoute` wrapper deleted.
- `android254://events/<eventId>` opens that event's detail above the Events calendar. The old `events/item/<n>` link and the placeholder item and list screens are gone.
- On an empty day, the action goes to the next date with a matching event ("Go to Sat 24 Jan") instead of a "Show all upcoming" button that did nothing under Upcoming. Offline empty days show the empty message too.
- Pull-to-refresh on event detail refreshes only that event and its sessions (new `EventRepository.refreshEvent(id)`), not the whole chapter. A failed refresh shows its toast once.
- The paged `observeEvents(chapterId)`, `EventRemoteMediator`, `EventDao.pagingSource` and `appendToChapterList`, and events-impl's unused paging dependencies are deleted. `scripts/lint.sh` passes again.

## Out of Scope

- The other audit items: result-wrapper and `Unit` → `Boolean` changes to existing repository functions; moving the Events tab key (`EventsRoot`) into `events-api`; the Clock binding and `EventDetailViewModel`'s Koin lambda; the hand-built detail top bar and pull-to-refresh; hard-coded "AM"/"PM", " EAT", "MIN"; cancelled events in Upcoming; test-only helpers and `EventChanged`; duplicated time formatting; day accessibility labels.
- Known from phase 24: Retry doing nothing when the home chapter failed to load; `now` going stale after midnight.
- Renaming `core/navigation/src/LocalAppMenu.kt`.
- Deep links for other tabs (`<tab>/detail/<depth>` placeholders stay).

## Success Criteria

- `grep -rn "EventPlaceholder\|PlaceholderItem\|PlaceholderList" shared core feature` prints nothing.
- `parseDeepLink("android254://events/evt_2701")` returns the Events tab with `[EventsRoot, EventDetailKey("evt_2701")]` (test in `shared`).
- Empty-day action and offline empty day covered by `EventsViewModelTest` and the Events previews.
- Detail refresh calls `refreshEvent`, not `refresh(chapterId)`; a failed refresh produces one `RefreshFailed` effect (tests).
- No paged event read remains: `grep -rn "EventRemoteMediator\|PagingData<Event>" core feature` prints nothing.
- `./kotlin build -p android` and `scripts/lint.sh` pass.

## Related Docs

- Phase 24 walkthrough, "Current state" (`.spec/archive/2026-12-02-phase24-events-calendar-fixes/walkthrough.md`).
- `docs/architecture.md` Decisions: the Events calendar date window, unbounded lists as `PagingData`, `refresh(chapterId)` full list.
- `docs/requirements.md`: Navigation (deep links), Data (`core/data`) events entries, Local storage, Events (`feature/events`).
- Rules: `.claude/rules/code-structure.md`, `.claude/rules/android-ui.md`; `docs/preferences.md`.
