# Phase 34: Notifications

**Issues:** #83, #87, #88 and #89, from epic #86. Push depends on #5.

## Goal

A member hears about the events they're going to: first in an inbox in the app, then as a push on their phone, with control over which pushes they get.

## Scope decisions (maintainer, 2026-12-16)

1. **Only events send notifications now:** a reminder 3 days before, moving off the waitlist, and a cancelled event. Accepted talks, mentors, recordings and trending topics have no backend to send them yet.
2. **A cancelled event is a new type.** It isn't in the design or the issues, but it's the one a member most needs.
3. **All four filter chips are shown, as designed.** Talks and Mentors have their own empty message until those features exist.
4. **Home gets the bell from its design, with the red unread dot.** Events and Profile show the same dot.
5. **Settings ship with push, not before.** A switch decides what is pushed. The inbox always keeps everything.

## In scope

- Notification storage, the three inbox endpoints and the three senders, in the backend.
- The inbox, replacing the placeholder, and the unread dot.
- Push on Android and iPhone, opening the right screen when tapped.
- Notification settings, including the state where the system has them turned off.

## Out of scope

- Notifications for talks, mentors, recordings and topics. Each comes with its own feature.
- Messages written by organisers.
- Email, and quiet hours.
- Deleting a notification.

## Delivery

Two PRs:

1. **Inbox** (tasks 1 to 4): backend and app. Nothing blocks it.
2. **Push and settings** (tasks 5 to 8): blocked until #5 provides the Firebase project and Apple key. Task 7 also needs PNG exports of the settings designs.

Merging either one deploys its backend to staging. Production follows with the team's OK, before an app version that needs it is released.
