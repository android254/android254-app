# Phase 33: Design

### Settings lives in the profile feature
**Decision:** `settings/` in `profile-impl`, behind the existing `SettingsKey`.
**Why:** The key, the row that opens it and the profile data are already there.

### A theme repository in the domain layer
**Decision:** `core/domain` gets a theme model and `ThemeRepository`. `core/data` implements it over `AppPreferences`, which already stores the choice.
**Why:** Features can't depend on `core/local`, where `ThemePreference` lives.

### The app root applies the theme
**Decision:** A small ViewModel at the app root reads the choice, and `App` passes the result to `Android254Theme`. Nothing is drawn until the first value is read.
**Why:** The stored value arrives just after launch. Drawing sooner would flash the wrong theme.
**Note:** Android's system bar icons follow the system theme today, so a dark app on a light phone would have unreadable icons. They must follow the app's choice.

### Developer network reuses the profile update
**Decision:** It saves through `PUT /v1/me`, like Edit profile. The code that carries over the untouched fields is shared, not copied.
**Why:** The request replaces the whole profile, so a missed field would be erased.

### One database function deletes the account
**Decision:** `delete_my_account()` is `security definer`. It calls `cancel_rsvp` for each upcoming event the member is going to, in event ID order, then deletes their row in `auth.users`. Existing cascades remove the rest.
**Why:** One transaction, so a failure can't leave half an account. The cascade alone would remove the RSVP but never fill the spot.
**Alternative:** Supabase's admin API. It needs the service role key and can't share a transaction with the RSVP changes.
**Risk:** Hosted projects may treat `auth.users` differently from the local stack. Check on staging with a throwaway account before production.

### Deletion has its own repository
**Decision:** `AccountRepository.deleteAccount()` returns `DomainResult<Boolean>`. `AuthRepository` is unchanged.
**Why:** One job per interface. Both share the code that clears the device.
**Note:** Signing out keeps the home chapter and onboarding record. Deletion also removes those and the member's seen badges, but not the theme.

### An old access token
**Tradeoff:** A token issued before deletion stays valid until it expires. Our endpoints reject it, because they look the user up. A direct database read would still see what any member sees until then. It can't change or restore the account.

## Open questions

1. **Theme sheet and Privacy designs.** Figma's call limit stopped us before we saw `192:17522`, `192:17543`, `192:3789` and `192:4165`. PNG exports are needed. Tasks 2 and 3 wait for them.
2. **What the Developer network row opens.** Figma shows "Everyone" with a chevron, but the backend knows only shown or hidden. If the Privacy design doesn't settle it, use a sheet with "Everyone" and "No one".
3. **The deletion text.** Figma's body also lists connections and talk submissions, which have no backend yet. Until they do: "This removes your profile, topics, badges and RSVPs. Talks you already gave stay on their event page without a link to you. You can't undo this."
4. **The web page link.** Added when #6 is live. The Play Store needs the page by Jan 8.
