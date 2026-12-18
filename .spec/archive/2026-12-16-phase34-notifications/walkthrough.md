# Phase 34: Walkthrough

## Current state

PR 1 (tasks 1 to 4) is #235. This folder was archived with it on 2026-12-16, before PR 2, so that nothing ongoing reaches `main`. PR 2 (tasks 5 to 8) picks up from here.

- Left in task 4: the staging check after the merge, and production.
- Not tested yet: the app against the real endpoints, and the daily reminder job firing by itself.
- Known failure, not from this phase: `./kotlin test -m <module>` without `-p android` exits with 1 for `network`, `testing`, `local` and `data`, because older iOS test code doesn't compile (commas in test names, and `Dispatchers.IO`). Use `-p android`.
- Branch: `feat/notifications`.
- The inbox design was checked against a PNG export. The settings designs haven't been seen, because Figma's call limit was reached.
- PR 2 is blocked on #5.

## How to verify

Backend, from `backend/` with the local stack running:

- `supabase migration up --local`, then `supabase test db`.
- `supabase functions serve` in a second terminal, then `scripts/smoke.sh`.

App:

- `scripts/lint.sh`, `./kotlin test -p android` and `./kotlin build -m androidApp -p android`.
- `./kotlin build -m shared -p iosSimulatorArm64`.
- `maestro test .maestro/flows/notifications.yaml` on Android. It clears the app's data. On an iPhone simulator, use a copy with the iPhone app ID and the launch argument `"-demo": "YES"`.

## Changes by task

### Task 1: Backend
- `20261216140000_notifications.sql`: the table, the waitlist and cancellation triggers, `create_meetup_reminders` and its daily `pg_cron` job.
- Three routes in the `me` function.
- `notifications_test.sql` with 31 checks, and 11 new smoke checks. The whole suite passes: 133 database tests and 77 smoke checks.
- The contract and `backend/README.md`.

### Task 2: App data
- `NotificationTypeSerializer` and a default in `NetworkJson` keep the list working when a type or target is unknown.
- `NotificationCategoryDomain` says which category each type belongs to. The DAO, repository and fake filter by it.
- `CursorRemoteMediator` keeps fetching within one load until a page has an item the filter shows, or the list ends. Before this, Paging could drop the request for the next page and leave a filter empty. CI caught it on #235.
- `EventCancelled`, and `DomainResult<Boolean>` from `NotificationRepository` and `PushTokenRegistrar`.
- `shared` uses the real repository, and the fake only in demo mode.

### Task 3: Inbox screen
- `NotificationItem` in `core/ui`. `ListItemIcon` takes colours, for the grey tile of a read item.
- `feature/notifications`: the key and `NotificationDestinations` in `-api`, and the screen and ViewModel in `-impl`. The placeholder is gone.
- `NotificationDestinationsImpl` in `shared` maps a target to its screen.
- 20 tests in `notifications-impl`.

### Task 4: Unread dot and docs
- `NotificationsButton` in `core/ui`, on Home, Events and Profile.
- `UnreadNotificationsViewModel` in `shared` drives the dot and refreshes when the app comes to the foreground.
- The `notifications` Maestro flow. It passes on a Samsung SM-E236B in light and dark at 100% and 200% text, and on an iPhone simulator, both in demo mode. Guest, offline and error were also checked on the simulator.
- `docs/requirements.md`, `docs/architecture.md` and `docs/track-1-member-journey.md`.

## Deviations from spec

- A guest's button in the inbox goes to Profile instead of starting the GitHub sign-in itself. Profile already handles the sign-in and its errors, so the inbox doesn't repeat that code.
