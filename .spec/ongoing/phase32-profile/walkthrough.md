# Phase 32: Walkthrough

## Current state

All 8 tasks are done and in PR #225, on `feat/profile-own-topics-badges`. Staging has both migrations and the new `me` and `topics` functions. Its `members`, `chapters`, `events` and `sessions` functions are still the earlier version, so other members' profiles there don't include the new fields or created topics yet. Production has none of this.

Checked on 2026-12-15: all Android tests, lint and the Android build pass. On an emulator in demo mode, `profile` and `panel-invite` pass in light and dark at font 1.0 and 2.0, and `event-rsvp` and `event-waitlist` pass in light at 1.0.

Known:

- The iOS compile of `shared` needs the two `core/platform` import fixes in PR #223. It passes with them, so merge #223 first.
- The flows run with animations off, so the badge unlock motion has only been checked by a ViewModel test and previews, not watched on a device.
- Not tested on a real phone, or with a real account.
- One run stayed on a blank screen at launch for 20 seconds, right after an install. It passed on the rerun, and three more fresh installs opened in 4 to 5 seconds. The cause is unknown.
- Coming back to a tab that was scrolled to its very end lands one tab bar higher. It comes from `AppShell`, which lays the screen out before the bar returns, so it isn't specific to Profile.

Until a backend has these changes, a real account on it can't load badges or stats, and the new profile fields don't save. Demo mode works without a backend.

## How to verify

- Backend: `supabase test db` and `scripts/smoke.sh` on the local stack (see `backend/README.md`).
- App: `./kotlin test -p android`, then `scripts/lint.sh`.
- Device: install a debug build, then `scripts/screenshots.sh -d <serial> --flow profile --flow panel-invite`. This clears the app's data.

## Changes by task

1. **Contract:** `newTopics`, `customTopics`, the profile fields and `GET /v1/me/activity` in `docs/api/contract.md`.
2. **Topics and profile backend:** `20261215120000_custom_topics_and_profile_fields.sql`, and the `me` and `topics` functions.
3. **Badges backend:** `20261215130000_badges.sql` and `GET /v1/me/activity`.
4. **App data:** topic creation, profile fields, the account's email, and the cached activity with seen badges.
5. **Profile screen:** `feature/profile`, and `AchievementBadge` in `core/ui`. `ProfileKey` replaces `ProfileRoot`, and the placeholder root is gone.
6. **Topics sheet:** `topics/` in `profile-impl`. It is shown by `ProfileRoute`, not a navigation key, so its title can sit beside the close button as in Figma.
7. **Edit profile:** `edit/` in `profile-impl`, with the LinkedIn and X checks in `ProfileLinkText.kt`.

## Deviations from spec

- A talk row shows its format and length ("Full session · 35 min"), not the meetup, because a submission doesn't say which meetup it is for.
- "Earned today" shows only on a badge whose earned date is today. A badge earned earlier plays the motion with its normal caption.
- A new badge waits, locked, until it is on screen, so the motion isn't missed below the fold.
- "Reset" returns to the saved topics. It is off when nothing has changed.
- Topics with no category (Android TV) are listed under "MORE TOPICS".
- The panel invite demo link now shows only in debug builds. The old placeholder showed it in every build.
- A website link isn't shown on the profile, because Figma has only GitHub, LinkedIn and X. It is kept on save.
