# Phase 34: Design

## PR 1: Inbox

### The database creates notifications
**Decision:** A `notifications` table filled by two triggers (`rsvps` for the waitlist, `events` for cancellations) and one scheduled function for reminders.
**Why:** A trigger catches every way a change can happen, including account deletion and an organiser's SQL. The API would miss those.
**Note:** Each trigger catches and logs its own errors, so a bad notification can't undo an RSVP (NF2).

### Reminders run on pg_cron
**Decision:** A daily job at 06:00 UTC, which is 9:00 in Nairobi, calls `create_meetup_reminders(day)`.
**Why:** It's part of Supabase, so there's nothing else to host.
**Note:** Taking the day as a parameter lets tests pick any date. Staging needs that too, because its sample events are moved on before they come within 3 days.
**Risk:** A day when the job doesn't run is a missed reminder. The function can be run by hand for that day, and R1's duplicate rule makes that safe.

### A key prevents duplicates
**Decision:** Each row has a `dedupe_key`, unique per member. A reminder's key holds the event and its start date. A waitlist key holds the event and the time of the move, so a second real move still notifies.

### The text is stored, not built in the app
**Decision:** The backend writes `title` and `body`.
**Why:** The contract already says so, and the push needs the same text.
**Tradeoff:** Kiswahili later needs a language on the member.

### The filter runs on the device
**Decision:** The DAO filters by type. The endpoint has no filter.
**Why:** It works offline and keeps one cached list.
**Tradeoff:** A filter with few matches may load several pages. A member has few notifications, so that's fine.

### Unknown types become general
**Decision:** The network layer decodes an unknown type as `GENERAL` and an unknown target as `NONE`.
**Why:** Today one unknown value fails the whole page. An old app would lose its inbox the day we add a type.

### One mapping from target to screen
**Decision:** `shared` maps a `NotificationTarget` to a navigation key. The inbox and pushes both use it.
**Why:** Features can't depend on each other, and a tap must open the same screen from both places.

### The unread count comes from the cache
**Decision:** Keep `observeUnreadCount()` as it is, and refresh the first page when the app comes to the foreground.
**Tradeoff:** With more than 20 unread, the number is low until the member scrolls. The dot is still right.

### Existing code to bring in line
- `NotificationRepository` and `PushTokenRegistrar` return `DomainResult<Boolean>`, as the code rules say.
- `shared` binds the real repository instead of the fake.
- The new module is `feature/notifications` (`-api` and `-impl`). `NotificationsKey` moves to `-api`, and the placeholder goes.

## PR 2: Push and settings

Check this part again when #5 is done.

### Firebase sends to both platforms
**Decision:** Android and iPhone both register a Firebase token, and the backend talks only to Firebase.
**Why:** One sender and one token format. #5 already plans to upload the Apple key to Firebase.
**Alternative:** Talk to Apple directly. It avoids the Firebase SDK on iPhone but needs a second sender.
**Risk:** The iPhone project is built by the Kotlin Toolchain and has no Firebase SDK yet. Task 6 starts by proving that it builds.

### Sending is separate from creating
**Decision:** Each row records whether its push is waiting, sent, skipped or failed. Every minute a job calls an Edge Function that sends the waiting ones.
**Why:** Firebase being down can't block an RSVP, and a failed push is tried again.
**Tradeoff:** A push can arrive a minute late.
**Note:** The function accepts only the job's own secret, not a member's token. A push waiting for more than a day is skipped.

### Settings apply when sending
**Decision:** The sender reads the member's settings just before it sends.
**Why:** The inbox stays complete, and a change counts at once.

## Open questions

1. **Who owns #5?** It's unassigned and due on 21 December. PR 2 can't be tested without it. Pushes to an iPhone also need a paid Apple Developer account.
2. **The settings designs.** Figma's call limit stopped us again. We need PNG exports of `192:17255` and `192:17374` before task 7.
3. **Does #87 need a review from anyone else?** The issue asks for the backend team's agreement on the contract.
4. **Analytics.** #86 asks for events "where the design specifies them". The export shows none, so none are planned.
