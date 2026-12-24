# Phase 33: Settings and account deletion

**Issues:** #82, #84 (developer network only) and #85, from epic #78.

## Goal

A member changes the app's theme, who can find them and their chapter from one screen, and can delete their account for good.

## Scope decisions (maintainer, 2026-12-16)

1. A row whose feature doesn't exist is hidden until it does: Public profile, Shared with sponsors, Open to work, Language and Download my data.
2. Notification settings (#83) move to the Notifications phase, week of Dec 28. Nothing sends notifications yet, so a switch would promise reminders that never arrive.
3. Account deletion is built now. Its link to the web page is added when the page exists (#6).

## In scope

- The Settings screen, replacing the "Coming soon" one.
- The theme sheet, and making the whole app follow the choice.
- Developer network: whether the member appears in search.
- Changing the home chapter.
- The GitHub account and app version, as information only.
- Delete account: confirmation, backend, and clearing the device.

## Out of scope

- The five hidden rows and notification settings, as above.
- The sponsor half of #84: what you share, "Nothing shared" and "Stop sharing". It waits for sponsor sharing.
- Sign out. Profile already has it, where Figma puts it.
- Settings for guests. They see the sign-in prompt on Profile, as today.

## Delivery

Two PRs:

1. **Settings** (tasks 1 to 4): app only.
2. **Account deletion** (tasks 5 to 7): backend and app. Merging it deploys the backend to staging. Production follows with the team's OK, before an app version that needs it is released.
