# Phase 32: Tasks

Read `core/ui/README.md` before UI work and `backend/README.md` before `backend/`. Commit and push only with the maintainer's OK.

### Task 1: Contract and scope (#79)
**Serves:** R2 to R6, NF2

- [x] `newTopics` and `customTopics`, the new `Member` and `ProfileUpdate` fields, and `GET /v1/me/activity`.
- [x] Changelog entry, and the roadmap's scope lines.

### Task 2: Topics and profile backend
**Serves:** R3, R4, R6, NF1, NF2

- [x] `topics.is_custom`, a unique normalised name, and a function that creates, replaces and cleans up.
- [x] `location`, `show_in_network`, `open_to_collaborate` and `accepts_mentees` on `members`.
- [x] `GET /v1/topics` and trending leave created topics out. Member replies include `customTopics` and tags.
- [x] Database tests and smoke checks.

### Task 3: Badges and activity backend
**Serves:** R1, R5, NF1

- [x] `badges` and `member_badges`, with Early adopter turned off.
- [x] `GET /v1/me/activity`.
- [x] Database tests and smoke checks.

### Task 4: App data
**Serves:** R1, R3 to R6

- [x] Topics: new names, `isCustom`, and created topics offline.
- [x] Profile fields, and the account's email on the session.
- [x] Activity: domain model, API, cache, seen badges, repository and fake.
- [x] Tests for each.

### Task 5: Profile screen (#80)
**Serves:** R1, R5

- [x] `AchievementBadge` in `core/ui`, with the unlock motion and its README entry.
- [x] `profile-api` and `profile-impl`, every state in R1, previews and ViewModel tests.
- [x] Replace the placeholder, and keep the debug entries and deep link.

### Task 6: Topics sheet
**Serves:** R2, R3

- [x] Figma `128:7783`'s sheet, plus the "Add" row and the "Your topics" group.
- [x] Tests: Add is offered only without an exact match, a failed save keeps the selection, and Reset.

### Task 7: Edit profile (#81)
**Serves:** R6

- [x] The form, link checks, discard confirm and saved message.
- [x] Tests: hidden fields are kept, an invalid link isn't sent, and leaving with changes asks.

### Task 8: Device test
**Serves:** R1 to R6

- [x] A Maestro test for Profile, and the existing flows still reach the debug menu and panel invite.
- [x] Lint, all Android tests, the Android build and the iOS compile of `shared`.

## Rolling it out

The backend goes to staging first, then to production with the team's OK, before an app version that needs it is released.
