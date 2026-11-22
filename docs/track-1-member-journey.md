# Track 1 · Member journey

Detailed plan for roadmap Track 1. It has four features, built in this order:
1. **Onboarding + sign-in**, weeks of Nov 23–30, #65–#72.
2. **Home**, week of Dec 7, #73–#77.
3. **Profile + Settings**, Dec 14–21, #78–#85.
4. **Notifications**, week of Dec 28, #86–#89.

Each feature is its own `feature/<x>` module and Donatello phase. This doc covers Onboarding in detail; the other three are outlined, and each is planned when its phase starts.

📍 [Roadmap](roadmap.md) · [Architecture](architecture.md) · [API contract](api/contract.md) · [Backend](../backend/README.md)

## Decisions (2026-11-20)

- **Sign-in uses Supabase Auth.** The providers are **GitHub** and **anonymous**: "Explore as a guest" signs in anonymously.
  - Email sign-in is off. The redirect URL is `android254://auth/callback`.
  - This replaces the custom `/v1/auth/github/*` flow in the API contract.
  - Setup and the production project details are in [`backend/README.md`](../backend/README.md).
- **Supabase work is local first.** It lives in `backend/`, is tested on the local Docker stack, and is pushed to production only with the team's OK.
- **The UI is built on fakes, and the real Supabase auth is built alongside it.**
  - `FakeAuthRepository` stays bound in `shared` until the real one is checked on a device.
  - Switching to the real one is a single DI change.
- **Onboarding steps 2–4 are topic picks.** They are grouped by a new `TopicCategory` (`stack`, `architecture`, `emerging`) and saved with `TopicRepository.setMyTopics`. The completion sheet's "N topics" counts all of them.
- **Four numbered steps:** Chapter 1/4, Stack 2/4, Architecture 3/4, Emerging tech 4/4.

## Onboarding + sign-in (Variant B)

### Designs (Figma, [Variant B](https://www.figma.com/design/DsYW3jrxkn1IyYGIQKwstT/Kotlin-Kenya-app?node-id=130-9686))

**Welcome**
- Logo, the overline "ANDROID · KOTLIN · KENYA", the title "Karibu to Android254", an intro and three feature rows.
- Buttons: "Continue with GitHub", "Explore as a guest", and a legal line linking the Code of Conduct and Terms.
- **Sign-in failed:** an error toast reading "Couldn't connect to GitHub. Check your connection.", with Retry.
- A dark variant.

**Steps**
- Top bar "Set up your feed" with back, then `STEP n OF 4 · LABEL` and a progress bar.
- A personalised title, e.g. "Hi Zawadi, what's your stack?", an intro, and a count line, e.g. "3 selected · pick at least 1".
- Option cards with a title, subtitle and optional badge (Popular / Recommended / New): radio cards for the chapter, checkboxes for topics.
- Bottom bar: "Skip for now" and "Continue →". The last step's button says "Enter community".
- Stack has a **none selected** state, with Continue disabled.

**Complete**
- An "All set" bottom sheet with a celebration.
- It reads "Karibu, Zawadi!" and "Your feed is ready with N topics.", with a "Go to Home" button.

**Wide frames:** Medium 600, Expanded 840 and Foldable 673 are in M1 scope.

### Behaviour

**Gate.** `shared/src/navigation/AppNavigation.kt` gets a `RootGate`. A pure function, `rootDestination(authState, onboardingDone)`, decides what it shows:
- `SignedOut` → Welcome.
- `SignedIn`, onboarding not done → the steps, starting at Chapter.
- Otherwise → the tab shell.

Onboarding has its own nav state. "Go to Home" only writes `onboardingDone`, and the gate then swaps to the shell. While the state loads, the screen is blank, so Welcome never flashes for returning members.

**Guest**
- `continueAsGuest()` is a Supabase anonymous sign-in, so the guest has a real session. The app still reports `AuthState.Guest`.
- Guests go straight to Home with `onboardingDone` set. Their domain writes still return `Unauthorized`.
- If a guest later signs in with GitHub from Profile, the GitHub identity is **linked** to the anonymous user, so it stays the same user (manual linking is on). `onboardingDone` resets at that point, so the steps run.

**Deferred**
- **Location pre-select:** `core/platform` has no location support, so the chapter intro uses neutral copy instead of "We guessed Nairobi…".
- **Next meetup on chapter cards:** cards show the member count only, for now.

### Tasks

The order is 1 → 8; task 2 can run alongside task 1. Each task is one PR with `Closes #n`, on a branch named `<type>/<short-description>`.

**0. Phase setup**
- Pull `main`, run `/donatello:phase-new` (slug `onboarding`), and merge the plan PR before any code.
- Tell the team and the backend team about the Supabase decision.

**1. Contract and topic category (#66)**
- **`docs/api/contract.md`:**
  - Rewrite the auth section for Supabase: PKCE, anonymous sign-in, refresh and sign-out.
  - The backend accepts the Supabase access token as the bearer, verified with the project's JWT keys, and `memberId` is the Supabase `user.id`.
  - Add `Topic.category` and a `?category=` filter.
  - Add a changelog entry. The backend team reviews this PR.
- **Model:**
  - Add `TopicCategory` and `Topic.category` (`core/domain`), with matching changes to `TopicDto`, `TopicEntity` and the mappers.
  - Bump the Room version with a destructive fallback; the database is a cache.
- **Fixtures:** give each topic a category from the Figma options, add a Kampala chapter, and align the member counts.

**2. Supabase auth plumbing (sub-issue of #67)**
- **Approach:** call Supabase Auth's REST API with the existing Ktor client, `TokenStore` and refresh plumbing, so no new SDK is needed.
- **`core/network`:** a `SupabaseAuthApi` covering:
  - PKCE `authorize` URL and `token?grant_type=pkce`
  - `signup` (anonymous)
  - `token?grant_type=refresh_token`
  - `logout`

  The refresh in `HttpClientFactory.kt` moves to the Supabase grant. A 400 or 401 still clears the store.
- **`core/data`:**
  - **`SupabaseAuthRepository`:**
    - The PKCE verifier is persisted with a short TTL.
    - `authState` comes from `TokenStore`: no tokens → `SignedOut`, anonymous → `Guest`, otherwise `SignedIn`.
    - `signOut()` clears the tokens and the personal tables.
  - **`PreferencesOnboardingRepository`:** implements a new `OnboardingRepository` in `core/domain`, on top of `AppPreferences.onboardingDone`.
- **Config:**
  - `SupabaseConfig` is read from `androidApp/assets/supabase.properties` (gitignored); iOS uses Info.plist keys from an xcconfig.
  - A new `scripts/supabase-key.sh`, modelled on `scripts/posthog-key.sh`, writes that file in CI.
  - With no config, the app stays on fakes.
- **Deep link:** `DeepLink.AuthCallback(code, error)` for `android254://auth/callback`, routed to onboarding.
- **Browser:** `LocalUriHandler` for M1.
- **Testing:** develop against the local stack (`backend/`). Check on a device before switching DI.

**3. Module scaffold, Welcome and gate (#67)**
- **Modules:** `feature/onboarding/onboarding-api` (keys) and `onboarding-impl` (screens, VMs, Koin module). Register them in `project.yaml`, `shared/module.yaml`, `AppModule.kt` and `screenName()`.
- **Gate:** the `RootGate`, with tests for `rootDestination`.
- **Welcome:**
  - GitHub sign-in, the callback, the failure toast with Retry, and the guest path.
  - Strings go in `core/ui` resources.
  - Previews: default, loading, failed, dark and wide.

**4. Step shell and chapter step (#68)**
- **ViewModel:** one VM for all steps, following `SubmitTalkViewModel`.
- **Layout:** `Android254Scaffold`, `TopBar`, `StepProgressHeader`, `BottomActionBar` and `AnimatedContent`.
- **Cards:** `SelectableCard` for the radio cards; if it needs subtitle or badge slots, extend it in `core/ui` and update its README.

**5. Stack step (#69)**
- A reusable `TopicStep(category)` with checkbox cards, the count line, and Continue disabled when nothing is selected.

**6. Architecture and emerging-tech steps (#70)**
- Two more `TopicStep`s.
- "Enter community" calls `setMyTopics` once, with the union of all picks.

**7. Complete and hand-off (#71)**
- A `CompleteSheet` built from the `core/ui` celebration components.
- "Go to Home" sets `onboardingDone`.
- Add a Maestro flow, `.maestro/flows/onboarding.yaml`.

**8. Analytics (#72)**
- Events, all with `variant="B"`:
  - `onboarding_viewed{step}`
  - `interest_selected{topic}`
  - `onboarding_skipped{step}`
  - `sign_in_started`, `sign_in_succeeded` and `sign_in_failed{provider}`
  - `guest_continued`
  - `onboarding_completed{topics, signed_in}`
- Move `RecordingAnalytics` into `core/testing`.

### Verification

Every PR passes:
- `./kotlin test -p android`
- `./kotlin build -m androidApp -p android`
- `scripts/lint.sh`

Checks on a device:
- Signed out: Welcome → 4 steps → Complete → Home.
- A relaunch skips onboarding.
- The guest path lands on Home.
- Once the real auth is bound, the user appears in Supabase → Authentication → Users.

UI PRs attach light and dark screenshots from `scripts/screenshots.sh` run on a real phone.

### Open questions

- **Backend:** verifying Supabase JWTs, `user.id` as `memberId`, and `Topic.category`. If category is rejected, group topics on the client behind the same domain field.
- **Designer:**
  - Step numbering (Step 0 says "1 of 4", the others say "n of 3").
  - The location claim.
  - Member counts.
  - The next-meetup line.
  - The wide frames.

## Home (#73–#77)

- **Scope:** chapter switcher, greeting, next meetup, shortcuts, promo slot and trending topics, with all states.
- **Change:** replaces the Home placeholder root.
- **Data:** reads `EventRepository`, `ChapterRepository` and `TopicRepository`.

## Profile + Settings (#78–#85)

⚠️ **Contact Don before starting this phase.**

- **Scope:** profile, edit profile, theme sheet, notification and privacy settings, sign-out and account deletion (the Supabase user and member data).
- **Guest upgrade:** linking a guest to GitHub.
- **Debug menu:** keeps its entry in debug builds.

## Notifications (#86–#89)

- **Scope:** the inbox, and push deep links to events.
- **Depends on:** FCM/APNs (#5) and the backend sending pushes.

## Before release

- CAPTCHA on anonymous sign-ins.
