# Phase 33: Specification

### R1: Settings screen
- Follows Figma `191:16067`, without the hidden rows and the Notifications section.
- **Privacy:** Developer network.
- **App:** Theme and Chapter, each showing the current choice.
- **Account:** "Signed in with GitHub" with the handle, and Delete account.
- "Android254 · v<version>" at the bottom shows the installed version.
- The GitHub row has no chevron, because it opens nothing.
- Opens from cached data when offline. When the profile can't load and nothing is cached, Theme still works and the rest offers a retry.

### R2: Theme
- The sheet (Figma `192:17522`) offers Light, Dark and System. System is the default.
- A choice applies at once to the whole app, including the Android system bars, and survives a restart.
- The app doesn't flash the other theme when it starts.
- The choice belongs to the device, so signing out or deleting the account keeps it.

### R3: Developer network
- Shows whether the member appears in member search, and changes it. It's the same setting as "Show me in the developer network" in Edit profile, so a change in either shows in both.
- Saving keeps every other profile field.
- A failed save puts the old value back and says what to do.

### R4: Chapter
- A sheet lists the city chapters with the current one selected. Online chapters aren't offered.
- Home and Profile show the new chapter without a restart.
- A failed save puts the old value back and says what to do.

### R5: Delete account, in the app
- The confirmation uses Figma `192:17625`'s title and buttons. Its body mentions only data we actually delete.
- While deleting, the action can't be tapped twice.
- On success, the member lands on the welcome screen. Their tokens, cached data, home chapter, onboarding record, saved sessions and seen badges are gone from the device.
- On failure, the member stays signed in, nothing is cleared, and a message says the account wasn't deleted and what to do.
- It needs a connection. It's never queued for later.

### R6: Delete account, in the backend
- `DELETE /v1/me` deletes the caller's sign-in account and everything linked to it: profile, followed chapters, topics, RSVPs, badges and stored request keys.
- For each upcoming event the member was going to, their spot goes to the first person on the waitlist, as when an RSVP is cancelled. Past events don't change.
- A speaker entry linked to the member stays on its event page without the link.
- A topic the member created is deleted if nobody else uses it.
- It all happens or none of it does.
- Signing in again with the same GitHub account starts a new, empty member.

### NF1: Security
- A member can delete only their own account. The endpoint takes no member ID.
- Guests and signed-out callers get `UNAUTHORIZED`, and can't call the database function directly.
- The service role key isn't used.

### NF2: Quality
- Every state has previews in light, dark and 200% font.
- ViewModel tests assert state and results, not calls.
