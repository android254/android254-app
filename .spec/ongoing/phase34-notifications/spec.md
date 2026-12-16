# Phase 34: Specification

## PR 1: Inbox

### R1: What creates a notification
- **Reminder:** at 9:00 Nairobi time, 3 calendar days before a scheduled event, for every member who is going. Each member gets one per event and start date, so a moved event reminds them again.
- **Waitlist:** when a member moves from the waitlist to going, whether someone cancelled or deleted their account. Not for an event that has started or is cancelled.
- **Cancelled:** when a future event becomes cancelled, for every member who is going or waitlisted.
- Dates and times in the text are Nairobi time.
- Running a sender twice never creates a duplicate.

### R2: Endpoints
- `GET /v1/me/notifications`, `POST /v1/me/notifications/{id}/read` and `POST /v1/me/notifications/read-all` work as the contract describes.
- Marking a read notification as read again succeeds. Another member's notification is `NOT_FOUND`.
- The contract gains the type `EVENT_CANCELLED`, and says which types are sent today.

### R3: Inbox screen
- Follows Figma `129:958`: filter chips, groups, read and unread items.
- Groups are Today, Earlier this week (the 6 days before today) and Earlier. An empty group isn't shown.
- "<n> new" and Mark all read show under All, while anything is unread. They sit on the first group.
- An item shows its category, age, title and up to two lines of body.
- More items load while scrolling, and pulling down refreshes.

### R4: Filters
- All, Events, Talks and Mentors. Events covers reminders, waitlist moves and cancellations.
- A filter with no items has its own empty message, not "You're all caught up".

### R5: Opening an item
- It's marked as read and opens its event. Back returns to the inbox.
- Offline, it still opens. It stays unread, with no error.
- An item that leads nowhere is only marked as read.

### R6: Mark all read
- Every item becomes read, and the dot goes away.
- On failure nothing changes, and a message says what to do.

### R7: Unread dot
- The bell on Home, Events and Profile shows a red dot while anything is unread. TalkBack says there are new notifications.
- It updates when the app opens or returns to the foreground.

### R8: Other states
- Loading, error and "You're all caught up" follow Figma.
- Offline with cached items, the cached items show.
- A guest sees a sign-in prompt, like the one on Profile, and never a dot.
- Signing out or deleting the account clears the notifications from the device.

### R9: Newer types
- A type or target this app version doesn't know shows as a general item that opens nothing. It never breaks the list.

## PR 2: Push and settings

### R10: Permission
- The app asks for permission after a member's first RSVP, when the reason is clear, and never at launch.
- A refusal isn't asked again. Settings links to the system's own page.

### R11: Devices
- A signed-in member's device is registered, and registered again when its token changes.
- Signing out or deleting the account removes it, so the next person on the phone doesn't get the last one's pushes.
- A token that Firebase reports as gone is deleted.

### R12: Receiving and opening a push
- Every notification in R1 is also pushed, unless the member's settings say no.
- It shows with the app closed, in the background or open.
- Tapping it opens the same screen as the inbox item, and marks it as read.

### R13: Settings
- Follows Figma `192:17255` and `192:17374`. Settings shows the Notifications row again.
- Only kinds we really send have a switch. All are on by default.
- Choices belong to the member, so they follow them to another device.
- With notifications off in the system, the screen says so and links to the system's page.
- A failed save puts the old value back and says what to do.

## All PRs

### NF1: Security
- A member can read and mark only their own notifications, and manage only their own devices and settings.
- Members and guests can't create notifications or run the senders.
- Push credentials live in the backend's secrets, never in the repo or the app.

### NF2: Safety
- A sender that fails never blocks the RSVP, cancellation or account deletion that triggered it.

### NF3: Quality
- Every state has previews in light, dark and 200% font.
- ViewModel tests assert state and results, not calls.
