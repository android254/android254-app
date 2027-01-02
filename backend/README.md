# Backend (Supabase)

The app's Supabase project: auth, and later database tables and policies, as a [Supabase CLI](https://supabase.com/docs/guides/local-development) project in `supabase/`.

**Rule: local first.** Every change is written here as a migration, run and tested on the local stack in Docker, then deployed to staging when its PR merges, and only then pushed to production, with the team's OK. Nobody edits the staging or production schema in the dashboard.

## What's here

```
backend/supabase/
  config.toml       local stack config; auth mirrors production (GitHub + anonymous, email off)
  migrations/       schema, functions and RLS policies, as timestamped SQL files
  functions/        the /v1 API as Edge Functions (see "The /v1 API" below)
  tests/            database tests (pgTAP), run with `supabase test db`
  seed.sql          sample data for the local stack and staging (never runs in production)
  staging/          SQL that keeps staging's sample events upcoming, and its test
  .env.example      template for the local GitHub OAuth secrets; copy to .env (gitignored)
```

## Production project

| | |
|---|---|
| Organization | Android254 App (Free plan) |
| Project | Android254 App, ref `tzrxirfqqifvoglskouh`, region Europe |
| URL | `https://tzrxirfqqifvoglskouh.supabase.co` |
| Auth | GitHub (OAuth app owned by the `android254` GitHub org), anonymous sign-ins, manual linking. Email off. |
| Redirect URLs | `android254://auth/callback` (also the Site URL). See "Where sign-in can return to" below. |
| RLS | Enabled automatically on new `public` tables (`migrations/20261120140000_rls_auto_enable.sql`) |

Release builds read the URL and publishable key from `androidApp/assets/supabase.properties` (gitignored), which the release workflow writes from the `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` secrets. The `service_role` key, the database password, access tokens and the GitHub client secret never go in the repo or the app.

## Staging project

| | |
|---|---|
| Account | A separate Supabase account and organization, so no staging credential reaches production |
| Project | ref `rwboreklayxvslsliztx`, region Paris |
| URL | `https://rwboreklayxvslsliztx.supabase.co` |
| Auth | Same as production, with its own GitHub OAuth app, `Android254 (staging)`. Changed by hand in the dashboard. |
| Redirect URLs | `android254://auth/callback` (also the Site URL), and the website's two. See "Where sign-in can return to" below. |
| Data | The sample events from `seed.sql`, and test accounts. No real members. |

Debug builds use staging once its values are loaded: see "Which backend the app uses" in the [README](../README.md).

**Deploys are automatic.** `.github/workflows/backend-staging.yml` runs when a change to `backend/supabase/` merges to `main`, or by hand from the Actions tab (on `main` only). It applies migrations, loads `seed.sql` again (every insert is `on conflict do nothing`, so this only adds rows that are missing; `db push --include-seed` alone runs it just once), moves the sample events forward when the next one is less than 7 days away, deploys every function, and checks the Public endpoints. If nobody merges a backend change for a few weeks, run it by hand to bring the events back into the future.

- It logs in with the `STAGING_SUPABASE_ACCESS_TOKEN` secret, a token limited to the staging project. If the run fails with "Unauthorized" or `401`, the token has expired: create a new one in the staging account, limited to that project, and replace the secret.
- `STAGING_SUPABASE_URL` and `STAGING_SUPABASE_PUBLISHABLE_KEY` are also stored as secrets. The release workflow uses the URL to make sure a release never points at staging.

**Deploying to staging by hand.** Work in a copy, so the repo stays linked to production. From the repo root, with the staging token in `SUPABASE_ACCESS_TOKEN`:

```sh
copy="$(mktemp -d)" && cp -R backend/supabase "$copy/" && rm -rf "$copy/supabase/.temp"
supabase link --project-ref rwboreklayxvslsliztx --workdir "$copy"
supabase db push --include-seed --dry-run --workdir "$copy"   # check what will run
supabase db push --include-seed --workdir "$copy"
supabase db query --linked --workdir "$copy" -f backend/supabase/staging/refresh_sample_events.sql
supabase functions deploy --project-ref rwboreklayxvslsliztx --use-api --workdir "$copy"
backend/scripts/smoke.sh --public-only https://rwboreklayxvslsliztx.supabase.co
```

If `db push` fails with "no route to host", add `--dns-resolver https`.

## Where sign-in can return to

After GitHub sign-in, Supabase only sends people back to an address on its list. The app and the [website](https://github.com/android254/android254-web) share the same accounts, so both are listed:

| Address | Used by | Local | Staging | Production |
|---|---|---|---|---|
| `android254://auth/callback` | The app (also the Site URL) | Yes | Yes | Yes |
| `http://localhost:5173/auth/callback` | The website on a developer's computer | Yes | Yes | Never |
| `https://www.android254.workers.dev/auth/callback` | The deployed website, which uses staging | No | Yes | Not until the website uses production data |

- **Exact addresses only.** No `*`: a wildcard could send someone's sign-in to a site that isn't ours.
- An address that isn't listed, or has anything added to it such as `?next=/talks`, goes to the Site URL instead, which opens the app. The website has to remember the page to go back to itself, not put it in the address.
- **Local** addresses are in `supabase/config.toml`. Restart the stack after changing them.
- **Staging and production** addresses are changed by hand in the dashboard, under Authentication → URL Configuration → Redirect URLs. A deploy doesn't change them. Leave the Site URL as it is.

## Prerequisites

- Docker Desktop, running.
- Supabase CLI **2.84.2**, the version `.github/workflows/backend-staging.yml` deploys with. CLI 3.x rejects
  `config.toml`'s `[inbucket]` section, and 2.x rejects the 3.x name `[local_smtp]`, so local and CI must match.
  Homebrew installs the latest, so download the release instead:
  `curl -sSfL https://github.com/supabase/cli/releases/download/v2.84.2/supabase_darwin_arm64.tar.gz | tar xz -C ~/.local/bin supabase`
  (use `supabase_darwin_amd64` on an Intel Mac). Move to 3.x in its own change, workflow and `config.toml` together.
- The local stack runs about 10 containers. On an 8 GB machine, close the Android emulator and Android Studio while it runs, and keep 15 GB or more of disk free.

## Local GitHub sign-in (one-time)

Production's OAuth app calls back to the hosted project, so local sign-in needs its own **dev** OAuth app:

1. GitHub → the `android254` org → Settings → Developer settings → OAuth Apps → New OAuth App.
2. Name `Android254 (local dev)`, Homepage `https://github.com/android254/android254-app`, Authorization callback URL `http://127.0.0.1:54321/auth/v1/callback`.
3. Generate a client secret. Copy `supabase/.env.example` to `supabase/.env` and fill in the client ID and secret.

Anonymous sign-in works locally without this.

## Daily use

Run these from `backend/`:

```sh
supabase start          # start the stack (first run downloads several GB of images)
supabase status         # URLs and local keys
supabase stop           # stop it; data is kept
supabase db reset       # rebuild the local DB from migrations/ and seed.sql
supabase migration new <name>   # new empty migration in migrations/
```

Local endpoints:

| | URL |
|---|---|
| API (from the Mac) | `http://127.0.0.1:54321` |
| API (from the Android emulator) | `http://10.0.2.2:54321` |
| Studio | `http://127.0.0.1:54323` |
| Email testing (Inbucket) | `http://127.0.0.1:54324` |

## The `/v1` API (Edge Functions)

The app's API (`docs/api/contract.md`) is served by Edge Functions in `supabase/functions/`. The app's base URL is `https://<project>.supabase.co/functions`, so a request to `/v1/me/topics` reaches the function **`me`**, which routes `/me/topics` to its handler. A function's folder name is the first segment of its URL, so renaming a folder changes the API. The handler names say what each endpoint does.

| Function | Endpoint | Handler | What it does |
|---|---|---|---|
| `me` | `GET /v1/me` | `getMyProfile` | The signed-in member's profile, created from their GitHub profile on first sign-in |
| `me` | `PUT /v1/me` | `updateMyProfile` | Replaces the name, headline, bio, links and open-to-work flag, and sets the location and visibility choices when they're sent |
| `me` | `DELETE /v1/me` | `deleteMyAccount` | Deletes the member's account and data |
| `me` | `PUT /v1/me/home-chapter` | `setMyHomeChapter` | Sets the home chapter (city chapters only) |
| `me` | `PUT /v1/me/chapters/{id}/follow` | `followChapter` | Follows a chapter |
| `me` | `DELETE /v1/me/chapters/{id}/follow` | `unfollowChapter` | Unfollows a chapter |
| `me` | `GET /v1/me/topics` | `listMyTopics` | The topics the member picked |
| `me` | `PUT /v1/me/topics` | `replaceMyTopics` | Replaces the member's topics in one go, and creates the ones in `newTopics` (onboarding saves here) |
| `me` | `GET /v1/me/activity` | `getMyActivity` | The season, attendance numbers, mentorship summary and badges. The numbers are still 0: they don't read check-ins yet |
| `me` | `GET /v1/me/notifications` | `listMyNotifications` | The member's notifications, newest first, paged |
| `me` | `POST /v1/me/notifications/{id}/read` | `markNotificationRead` | Marks one as read |
| `me` | `POST /v1/me/notifications/read-all` | `markAllNotificationsRead` | Marks all as read |
| `me` | `GET /v1/me/notification-settings` | `getMyNotificationSettings` | Which kinds of notification are pushed; all on until the member changes them |
| `me` | `PUT /v1/me/notification-settings` | `updateMyNotificationSettings` | Saves them |
| `devices` | `POST /v1/devices` | `registerDevice` | Registers a phone for pushes; a token another member had moves to the caller |
| `devices` | `DELETE /v1/devices/{id}` | `removeDevice` | Stops pushes to a phone |
| `push` | `POST /push/send` | `sendWaitingPushes` | Not part of the app's API. The `send-pushes` job calls it to send the waiting pushes |
| `me` | `PUT /v1/me/onboarding` | `markOnboardingComplete` | Records when the member finished onboarding (keeps the first time) |
| `members` | `GET /v1/members/{id}` | `getMemberProfile` | Another member's profile |
| `members` | `GET /v1/members?q=` | `searchMembers` | Searches members by name or GitHub handle, paged |
| `members` | `GET /v1/members/directory` | `listDirectory` | The People directory: `q`, `tag`, `openToWork`, paged; leaves out the caller and hidden members; most shared topics first |
| `members` | `GET /v1/members/{id}/talks` | `listMemberTalks` | The sessions where the member is a speaker, newest first |
| `members` | `POST /v1/members/{id}/mentorship-requests` | `requestMentorship` | Asks a member who accepts mentees to mentor the caller; `201`, empty body |
| `members` | `POST /v1/members/{id}/reports` | `reportMember` | Files a report with `{reason}` (`SPAM`, `HARASSMENT` or `OTHER`) and replies `201` with `{}`; yourself or an unknown reason is `VALIDATION_FAILED`, an unknown member `NOT_FOUND` |
| `chapters` | `GET /v1/chapters` | `listChaptersWithMemberCounts` | Every chapter, with how many members call it home |
| `chapters` | `GET /v1/chapters/{id}/trending-topics` | `listTrendingTopicsInChapter` | The topics most picked by a chapter's members |
| `topics` | `GET /v1/topics` | `listTopics` | Every topic, optionally one category |
| `chapters` | `GET /v1/chapters/{id}/events` | `listChapterEvents` | A chapter's events, earliest first, paged |
| `events` | `GET /v1/events/{id}` | `getEvent` | One event, with its venue or join link, sponsors, going count and session count |
| `events` | `GET /v1/events/{id}/sessions` | `listEventSessions` | An event's sessions, earliest first, with speakers and poll |
| `events` | `GET /v1/events/{id}/rsvp` | `getMyRsvp` | The member's RSVP (`NOT_RESPONDED` when there's none; a waitlist position when waitlisted) |
| `events` | `POST /v1/events/{id}/rsvp` | `rsvpToEvent` | RSVPs as going, or waitlisted when the event is full |
| `events` | `DELETE /v1/events/{id}/rsvp` | `cancelMyRsvp` | Cancels the RSVP; a freed seat goes to the first waitlisted member |
| `events` | `GET /v1/events/{id}/ticket` | `getMyTicket` | The member's ticket for an in-person event they're going to or organising, made the first time it's opened |
| `events` | `GET /v1/events/{id}/updates` | `listUpdates` | The updates its organisers sent, newest first; empty for anyone who isn't going or organising it |
| `organiser` | `GET /v1/organiser/events/{id}/updates` | `listSentUpdates` | The same updates, with how many people the next one goes to |
| `organiser` | `POST /v1/organiser/events/{id}/updates` | `sendUpdate` | Tells everyone going (`201`); the meetup's own organisers only; needs `Idempotency-Key` |
| `organiser` | `GET /v1/organiser/events/{id}/sessions` | `listProgramme` | The meetup's whole agenda, for a draft too |
| `organiser` | `POST /v1/organiser/events/{id}/sessions` | `addSession` | Adds a session (`201`); the meetup's own organisers only; needs `Idempotency-Key` |
| `organiser` | `PUT`, `DELETE /v1/organiser/events/{id}/sessions/{sessionId}` | `updateSession`, `removeSession` | Changes or removes one |
| `organiser` | `POST /v1/organiser/events/{id}/sessions/{sessionId}/place` | `placeSession` | Swaps it with the one before or after it |
| `organiser` | `POST /v1/organiser/events/{id}/breaks` | `addBreak` | Adds a break and moves what comes later (`201`); needs `Idempotency-Key` |
| `organiser` | `PUT`, `DELETE /v1/organiser/events/{id}/breaks/{breakId}` | `updateBreak`, `removeBreak` | Changes or removes one, and moves what comes later |
| `organiser` | `PUT /v1/organiser/events/{id}/sessions/{sessionId}/times` | `changeTimes` | Changes when one item starts or ends and moves what comes after it, or previews that |
| `organiser` | `PUT`, `DELETE /v1/organiser/events/{id}/on-now` | `startSession`, `followPlannedTimes` | Picks what's on now, or goes back to the planned times |
| `organiser` | `POST /v1/organiser/events/{id}/on-now/alert` | `answerTimeAlert` | Answers "5 minutes left" or "Time's up": more time, or start the next one |
| `events` | `POST /v1/events/{id}/check-ins` | `checkInAttendee` | Checks someone in from their QR code or typed code; organisers only |
| `events` | `POST /v1/events/{id}/check-ins/undo` | `undoCheckIn` | Takes back the latest check-in; organisers only |
| `events` | `GET /v1/events/{id}/check-ins/recent` | `listRecentCheckIns` | Who arrived, newest first, paged; organisers only |
| `events` | `GET /v1/events/{id}/check-in-summary` | `getCheckInSummary` | How many people are in, and the capacity; organisers only |
| `events` | `GET`, `PUT /v1/events/{id}/rating` | `getMyRatings`, `rateEvent` | The member's own ratings for a meetup and its talks, read and saved together |
| `me` | `GET /v1/me/meetup-to-rate` | `getMeetupToRate` | The latest meetup the member came to and hasn't rated |
| `events` | `GET /v1/events/{id}/feedback` | `getEventFeedback` | The meetup's ratings and comments without names; its organisers only |
| `sessions` | `GET /v1/sessions/{id}` | `getSession` | One session |
| `sessions` | `GET /v1/sessions/{id}/saves` | `getSessionSaves` | How many members saved a session, without names; its speakers only |
| `sessions` | `GET /v1/sessions/{id}/feedback` | `getSessionFeedback` | A talk's ratings and comments without names; its speakers and the meetup's organisers |
| `sessions` | `PUT /v1/sessions/{id}/feedback/comments/{commentId}` | `screenSessionComment` | Approves or hides a comment before the speaker sees it; the meetup's organisers only |
| `jobs` | `GET /v1/jobs` | `searchJobs` | Searches jobs by `q`, repeated `workMode`, `employmentType` and `topic`, and `featuredOnly`; featured first, then newest, paged, with `totalCount` |
| `jobs` | `GET /v1/jobs/{id}` | `getJob` | One job, with its sponsor, responsibilities and topics |
| `me` | `GET /v1/me/saved-jobs` | `listMySavedJobs` | The IDs of the member's saved jobs |
| `me` | `GET /v1/me/saved-sessions` | `listMySavedSessions` | The IDs of the sessions the member saved |
| `me` | `PUT` and `DELETE /v1/me/saved-sessions/{id}` | `saveSession`, `unsaveSession` | Saves or unsaves a session (`204`; saving twice is fine; an unknown session is `NOT_FOUND`) |
| `me` | `PUT` and `DELETE /v1/me/saved-jobs/{id}` | `saveJob`, `unsaveJob` | Saves or unsaves a job (`204`; saving twice is fine; an unknown job is `NOT_FOUND`) |
| `me` | `GET /v1/me/connections` | `listMyConnections` | The member's connections, newest first, paged; each nests the full `Member` |
| `me` | `GET /v1/me/connections/{memberId}` | `getConnectionState` | `NOT_CONNECTED`, `CONNECTED` with `since`, `REQUEST_SENT` with `sentAt`, or `REQUEST_RECEIVED` with the `request`; an unknown or blocked member is `NOT_FOUND` |
| `me` | `POST /v1/me/connections` | `connectByCode` | Connects by `{qrPayload}` (`201`); a malformed or own code is `VALIDATION_FAILED`, an unknown one `NOT_FOUND`, a repeat `CONFLICT`; honours `Idempotency-Key` |
| `me` | `GET /v1/me/connection-requests` | `listMyConnectionRequests` | Pending requests to the member as `ConnectionRequest` (newest first, each nesting the full `Member`), and `sentCount` |
| `me` | `POST /v1/me/connection-requests/{memberId}` | `sendConnectionRequest` | Sends a request with an optional `{note}` (`201` with a `ConnectionState`: `REQUEST_SENT`, or `CONNECTED` if they had already asked); own ID or a long note is `VALIDATION_FAILED`, a repeat `CONFLICT`; honours `Idempotency-Key` |
| `me` | `DELETE /v1/me/connection-requests/{memberId}` | `withdrawConnectionRequest` | Withdraws a request the member sent (`204`); none is `NOT_FOUND` |
| `me` | `POST /v1/me/connection-requests/{memberId}/accept` | `acceptConnectionRequest` | Connects with the requester (`201` with the `Connection`); none is `NOT_FOUND` |
| `me` | `POST /v1/me/connection-requests/{memberId}/ignore` | `ignoreConnectionRequest` | Ignores a pending request (`204`); none is `NOT_FOUND` |
| `me` | `POST /v1/me/connection-requests/{memberId}/restore` | `restoreConnectionRequest` | Undoes an ignore (`204`); none is `NOT_FOUND` |
| `me` | `DELETE /v1/me/connections/{memberId}` | `removeConnection` | Removes the connection from either side (`204`); not connected is `NOT_FOUND` |
| `me` | `GET /v1/me/blocks` | `listMyBlocks` | The members the caller blocked, as `MemberSummary`, newest block first (read with the service client, since RLS hides blocked members from their blocker) |
| `me` | `POST /v1/me/blocks/{memberId}` | `blockMember` | Blocks a member (`204`), deleting any connection or request between the two; yourself is `VALIDATION_FAILED`, a repeat `CONFLICT`, an unknown member `NOT_FOUND` |
| `me` | `DELETE /v1/me/blocks/{memberId}` | `unblockMember` | Removes a block (`204`); nothing comes back; not blocked is `NOT_FOUND` |
| `me` | `GET /v1/me/network` | `getMyNetwork` | Connection and shared topic counts, members by shared topics (most first) as `MemberSummary`, and the links between them |
| `me` | `GET /v1/me/suggested-members` | `listSuggestedMembers` | Up to 10 members to connect with, most shared topics first; leaves out connections and hidden members |
| `me` | `GET /v1/me/connection-code` | `getMyConnectionCode` | The member's `kke254:member:<code>` payload, made on first read |
| `me` | `POST /v1/me/connection-code/reset` | `resetMyConnectionCode` | Issues a new code; the old one returns `NOT_FOUND` |
| `me` | `GET /v1/me/talk-submissions` | `listMyTalkSubmissions` | The member's talks, most recently changed first (the later of `last_saved_at` and `edited_at`), paged; panelists nest the full `Member` |
| `me` | `GET /v1/me/talk-submissions/{id}` | `getTalkSubmission` | One of the member's talks; another member's talk is `NOT_FOUND` |
| `me` | `PUT /v1/me/talk-submissions/{id}` | `saveTalkSubmission` | Creates a draft under the app's ID, updates it, or edits a `SUBMITTED` talk (sets `editedAt`); ignores `panelists`; a submitted talk sent as `DRAFT`, or one that's been accepted or declined, is `CONFLICT` |
| `me` | `POST /v1/me/talk-submissions/{id}/submit` | `submitTalkSubmission` | Submits a draft; the first missing field is `VALIDATION_FAILED` (`field`), a repeat is `CONFLICT`; honours `Idempotency-Key` |
| `me` | `POST /v1/me/talk-submissions/{id}/panelists` | `invitePanelist` | Invites a member to a panel (`201`, `PanelInvite`); not a panel or no such member is `VALIDATION_FAILED`, already invited `CONFLICT`; honours `Idempotency-Key` |
| `me` | `DELETE /v1/me/talk-submissions/{id}/panelists/me` | `leavePanel` | The member leaves a panel they're on (`204`); not on it is `NOT_FOUND` |
| `me` | `GET /v1/me/panel-invites/{submissionId}` | `getPanelInvitation` | The viewer's panel invite, with the submitter first in `speakers`; not invited is `NOT_FOUND` |
| `me` | `POST /v1/me/panel-invites/{submissionId}/response` | `respondToPanelInvitation` | Accepts or declines with `{accept}`; an expired or answered invite is `CONFLICT` |

- `chapters`, `topics`, `sessions`, `jobs`, `calendar` and the event reads are **Public**. `organiser` needs an organiser's token (another member gets `403`). `me`, `members` and the RSVP endpoints need a GitHub member's token (a guest gets `401`).
- Each function sets `verify_jwt = false` in `config.toml` and checks the token itself, so Public endpoints work without one.
- `POST` and `DELETE …/rsvp`, and `POST /v1/me/connections` and `/v1/me/connection-requests/{memberId}`, honour the contract's `Idempotency-Key` header: a repeated key gets the first response back, stored in `idempotency_keys`.
- Shared code lives in `functions/_shared/`:
  - `router.ts` matches the method and path to a handler.
  - `http.ts` holds JSON replies and the contract's error body.
  - `supabase.ts` gives a client that acts as the caller, so row-level security applies.
  - `people.ts` holds the `Member` and `Topic` JSON shapes.
  - `events.ts` holds the `Event`, `Session` and `Rsvp` shapes.
  - `jobs.ts` holds the `Job` shape.
  - `images.ts` checks an uploaded picture. `photos.ts` and `posters.ts` store them.
  - `icalendar.ts` writes the calendar feed.
  - `descriptions.ts` puts names in the tags of a formatted description, and turns one into plain text. Use its `plainText` wherever formatting can't show.
  - `paging.ts` reads `cursor` and `limit`.
  - `idempotency.ts` replays repeated writes.

**Data:**
- `migrations/20261122120000_people.sql`: `members` (one per GitHub account, made by a trigger on `auth.users`), `chapters`, `topics`, `member_topics` and `member_followed_chapters`, each with RLS.
- The chapter and topic list is in `migrations/20261122120100_people_reference_data.sql`. Change it with a new migration. `migrations/20261229150000_nairobi_and_online_chapters.sql` leaves only Nairobi and Online. Deleting a chapter deletes its events, so move them first.
- `migrations/20261122150000_events.sql` adds `venues`, `sponsors`, `events`, `event_sponsors`, `speakers`, `sessions`, `session_speakers`, `rsvps` and `idempotency_keys`:
  - Everything but `rsvps` and `idempotency_keys` is publicly readable.
  - A member reads only their own RSVP.
  - RSVPs change only through `rsvp_to_event` and `cancel_rsvp`, which handle capacity and the waitlist.
- `migrations/20261215120000_custom_topics_and_profile_fields.sql` lets members create topics and adds the location and visibility columns:
  - A created topic has `is_custom` set. Only members see those, and they never trend.
  - Topics change only through `set_my_topics`, which checks the names and limits. Its validation errors use the code `AN422`.
  - To add a created topic to our list, write a migration that clears `is_custom` and sets a category.
- `migrations/20261215130000_badges.sql` adds `badges` (the list) and `member_badges` (who earned what). Nothing awards a badge yet: each rule comes with the table it reads.
- `migrations/20261216120000_account_deletion.sql` adds `delete_my_account`, which fills the member's spots at upcoming events from the waitlist, then deletes their `auth.users` row. Foreign keys remove the rest, so a new table that holds member data must reference `members` with `on delete cascade`, or `set null` when the row should outlive the member.
- `migrations/20261229000000_profile_photos.sql` adds the public `avatars` bucket for members' own photos. Only the `me` function writes to it, and it sets `members.avatar_url`. Files aren't rows with a foreign key, so `DELETE /me` removes them before it deletes the account.
- `migrations/20261229120000_organiser_events.sql` lets organisers manage meetups:
  - `events` gains the `DRAFT` status, `created_by`, `updated_at` and `announced_at`. Row-level security hides a draft, its topics, sponsors and sessions from everyone but its organisers.
  - `event_topics` and `event_organisers` are new. Nobody writes them or `events` directly; `save_event`, `publish_event`, `cancel_event`, `remove_event` and `announce_event` do, and each one checks that the caller organises the meetup.
  - An event with no organisers left on the team, such as one added by hand, can be managed by any organiser.
  - `remove_event` refuses while anyone is going or waitlisted.
  - The public `event-posters` bucket holds the posters. Only the `organiser` function writes to it.
- `migrations/20270102120000_description_format.sql` marks each meetup's description as `PLAIN` or `MARKDOWN`:
  - `save_event` refuses links that aren't `http` or `https`, and saves a tagged member's ID without the name.
  - `event_tagged_members` gives the names, and who gets a link to them. A deleted member has no row.
- `migrations/20261229180000_tickets_and_check_in.sql` adds `event_tickets` and the door check-in:
  - Nobody reads or writes the table directly. `my_ticket`, `check_in`, `undo_last_check_in`, `check_in_summary` and `recent_check_ins` do, and all but the first need an organiser.
  - A ticket is made when its owner first opens it, so existing RSVPs, waitlist promotions and organisers need no backfill. It stops working when they cancel, and is the same ticket if they RSVP again.
  - Check-in and undo save their reply under the `Idempotency-Key` in the same transaction, so a retry after a lost reply gets the first answer.
- `migrations/20261229200000_ratings.sql` adds `ratings`, one row per member for a meetup and for each talk:
  - A row says who wrote it, so nobody can read the table, organisers included. `feedback` returns the numbers and comments without names, and only once 5 people have rated.
  - `event_attendees` decides who came: the people checked in, or everyone going when nobody was.
- `migrations/20261216130000_guest_upgrade.sql` builds a member from the GitHub identity as well as the user, because linking GitHub to a guest leaves the name, handle and photo on `auth.identities`.
- `migrations/20261216140000_notifications.sql` adds `notifications` and what fills it:
  - Triggers on `rsvps` and `events` tell members about a waitlist spot or a cancelled event. If one fails, it logs a warning and the change still goes through.
  - A daily `pg_cron` job, `meetup-reminders`, runs `create_meetup_reminders(day)` at 9:00 in Nairobi. If that morning's run was missed, run it by hand the same day: `select public.create_meetup_reminders('2027-01-21');`. Running it twice is safe.
  - To add a type, extend the `type` check, then insert through a function members can't call. Give each row a `dedupe_key` that stays the same when the sender runs again.
- `migrations/20261217120000_push.sql` adds `devices`, `notification_settings` and each notification's `push_status`:
  - A `pg_cron` job, `send-pushes`, runs every minute. When a push is waiting, it calls the `push` function, which sends it through Firebase.
  - A push is skipped when the member turned that kind off, has no device, or it has waited for more than a day. A failed one is tried 5 times.
  - The job reads `push_sender_url` and `push_sender_secret` from the Vault. The function reads the same secret from `PUSH_SENDER_SECRET`, and the Firebase key from `FIREBASE_SERVICE_ACCOUNT`. A project without them sends nothing.
  - Never commit any of these.
- `migrations/20261217130000_event_reminders.sql` sends reminders 1 week, 3 days, 1 day and 1 hour before an event:
  - `create_meetup_reminders(day)` now covers the first three. A second job, `meetup-hour-reminders`, runs `create_hour_reminders()` every 5 minutes for events 50 to 60 minutes away.
  - Each reminder has a `push_expires_at`, so a late push never says "Meetup in 1 hour" after the event began. Day reminders expire at midnight in Nairobi, and the hour reminder expires when the event starts. After that, the reminder is only in the inbox.
- `migrations/20261230150000_rsvp_notifications.sql` tells organisers about RSVPs:
  - A trigger on `rsvps` keeps one notification per organiser, meetup and day, and updates its number. `event_team(event_id)` decides who is told.
  - `push_after` holds a push back until then, which is how several RSVPs become one push.
- `migrations/20261230160000_meetup_thank_you.sql` thanks people when a meetup ends. The `meetup-thank-yous` job runs `create_meetup_thank_yous()` every 5 minutes, for meetups that ended in the last day.
- `migrations/20261230180000_event_updates.sql` lets a meetup's organisers send updates:
  - Nobody reads or writes `event_updates` directly. `send_event_update` saves one and tells everyone going, and `my_event_updates` returns them to people who are going and to whoever can manage the meetup.
  - `running_event_for_update(event_id)` locks the meetup and refuses anyone who isn't listed as its organiser. Use it for anything only they can do on the day.
- `migrations/20261230190000_manage_sessions.sql` lets a meetup's organisers manage its sessions:
  - Nobody writes `sessions`, `speakers` or `session_speakers` directly. `save_session`, `remove_session` and `place_session` do, after `programme_event_for_update(event_id)` locks the meetup and checks that the caller is its own organiser.
  - A member who speaks has one `speakers` row, used by every session. A speaker added this way is removed when their last session goes.
  - `move_sessions_with_event` moves the sessions when a meetup's start changes.
- `migrations/20261230200000_meetup_breaks.sql` adds breaks with `add_break`, `update_break` and `remove_break`. `move_later_sessions(event_id, from, by)` moves everything from a time on, and lets the meetup end later when it no longer fits. Use it for anything that shifts the agenda.
- `migrations/20261230210000_session_on_now.sql` lets a meetup's organisers pick what's on now. `events.live_session_id` and `live_started_at` hold the pick, which counts only on the EAT day it was made. `stage(sessions)` turns it into each session's `stage`, read as a column of `sessions`. Neither column is granted, so `start_session` and `follow_planned_times` are the only way to change them.
- `migrations/20261230220000_live_times.sql` moves the times when a meetup runs late or early. `start_session` can move them (`p_move`), and `change_session_times` changes one item and, by default, what comes after it. Both work out a preview by doing the change and rolling it back (`AN200`), so the preview and the saved times can't differ. `events.live_undo` holds the times from before the last start, for undoing a wrong tap, and isn't granted.
- `migrations/20261230230000_time_alerts.sql` tells organisers when time is nearly up. The `time-alerts` job runs `run_time_alerts` every minute, only for meetups where an organiser picked what's on. `events.live_alert` is the alert waiting for an answer, and `answer_time_alert` settles it once.
- `migrations/20261230233000_programme_news.sql` tells everyone going when the first session starts, or a room or time changes a lot. The `programme-news` job runs `create_programme_news` every minute. `told_sessions` holds the time and room people last heard, and only that function reads it.
- `migrations/20261230235000_saved_session_alerts.sql` tells members about sessions they saved, 5 minutes before and at the start. The `saved-session-alerts` job runs `create_saved_session_alerts` every minute, and `notification_settings.saved_sessions` turns the pushes off.
- `migrations/20261230235500_session_save_count.sql` adds `session_save_count(session_id)`, which tells a session's speakers how many members saved it. Members can still only read their own rows in `saved_sessions`.
- `migrations/20261230235800_change_planned_start.sql` lets `change_session_times` move the start of something whose planned time has come but which no organiser has started. Only a start an organiser made stays put.
- `migrations/20261230235900_shortest_session.sql` makes `save_session` refuse a session shorter than 5 minutes, as `change_session_times` does.
- `migrations/20261217140000_organisers.sql` adds `organisers`, the members who can check people in. `isOrganiser` on a member comes from it:
  - It is separate from `members` because members can update their own profile. They can't change `organisers`, and since `migrations/20261219183703_organisers_own_row.sql` an organiser can read only their own row. So `isOrganiser` is always `false` on someone else's profile.
  - Nothing in the app adds one. Run this in the project's SQL editor, with the member's GitHub handle: `insert into public.organisers (member_id) select id from public.members where github_handle = '<handle>';`. The member must have signed in once. To remove one, delete their row.
- `migrations/20261221120000_jobs.sql` adds `jobs`, `job_responsibilities`, `job_topics` and `saved_jobs`:
  - Jobs, their responsibilities and their topics are publicly readable and change only through migrations or the SQL editor. A member reads, adds and removes only their own `saved_jobs` rows, which go when the member is deleted.
  - A `FEATURED` job needs both salary bounds and a `sponsor_id`, and the minimum can't exceed the maximum. Salaries are in KES cents.
  - To add a job, in the SQL editor (a data migration, reviewed in a PR, for production):
    ```sql
    insert into public.jobs (id, title, company, location, work_mode, employment_type, seniority, apply_url, description)
    values ('job_example', 'Android engineer', 'Example Ltd', 'Nairobi', 'HYBRID', 'FULL_TIME', 'MID', 'https://example.com/apply', 'What the role is.');
    insert into public.job_topics (job_id, topic_id) values ('job_example', 'top_compose');
    insert into public.job_responsibilities (job_id, position, title) values ('job_example', 0, 'Build screens in Compose');
    ```
    For a featured job also set `placement = 'FEATURED'`, `sponsor_id`, `salary_min_cents` and `salary_max_cents`. To close one: `update public.jobs set status = 'CLOSED' where id = 'job_example';`.
- `migrations/20261221130000_connections.sql` adds `connections` and `connection_codes`:
  - A connection is stored once per pair, with `member_a < member_b`, and both members read it. A member reads only their own code. Both tables go with the member (`on delete cascade`).
  - Nobody writes the tables directly. The functions `my_connection_code()`, `reset_my_connection_code()`, `connect_by_code(payload)`, `connect_to_member(member_id)`, `remove_connection(member_id)` and `my_network()` do, for `authenticated` members only.
  - The code is `kke254:member:<24 hex characters>`; a reset makes the old one `NOT_FOUND`. A malformed payload, your own code or your own ID is `VALIDATION_FAILED` (`AN422`, with `qrPayload` or `memberId` in `detail`), an unknown code or member is `NOT_FOUND` (`P0002`), and an existing connection is `CONFLICT` (`23505`).
  - `seed.sql` has no connections: it has no members, and a seeded member breaks the people tests. `scripts/smoke.sh` makes its own.
- `migrations/20261223150000_connection_requests.sql` adds `connection_requests` and the `CONNECTION_REQUEST` notification type:
  - A request is one row per `(requester_id, recipient_id)` with an optional note (200 characters at most) and a status, `PENDING` or `IGNORED`. Both members read it; the table goes with either member (`on delete cascade`).
  - Nobody writes the table directly. The functions `send_connection_request(member_id, note)`, `withdraw_connection_request(member_id)`, `accept_connection_request(member_id)`, `ignore_connection_request(member_id)`, `restore_connection_request(member_id)` and `my_connection_requests()` do, for `authenticated` members only. A guest is `UNAUTHORIZED` (`42501`), yourself or a note over 200 characters is `VALIDATION_FAILED` (`AN422`), an unknown member or a request that isn't there is `NOT_FOUND` (`P0002`), and an existing connection or request is `CONFLICT` (`23505`).
  - Sending to a member who already asked you (pending or ignored) connects the two and returns `CONNECTED`. Sending creates a `CONNECTION_REQUEST` notification for the recipient; withdrawing deletes it while it is unread.
  - `connect_by_code` also deletes any request between the two members. `connect_to_member(member_id)` is no longer callable by `authenticated`; `connect_by_code` still uses it.
- `migrations/20261223160000_member_blocks.sql` adds `member_blocks` and blocking:
  - A block is one row `(blocker_id, blocked_id)`; only the blocker reads it. `is_blocked_between(a, b)` is true for a block in either direction.
  - A restrictive select policy on `members` hides a blocked pair from each other, never your own row, so the directory, suggestions, search, profile and `member_talks` skip them. The definer functions `my_network`, `my_connection_requests`, `connect_by_code`, `send_connection_request` and `request_mentorship` check `is_blocked_between` themselves: a blocked member is `NOT_FOUND` (`P0002`).
  - `block_member(member_id)` deletes the connection and requests both ways, then inserts the block; `unblock_member(member_id)` removes it; `my_blocks()` lists `(member_id, blocked_at)` newest first. Yourself is `VALIDATION_FAILED` (`AN422`), an unknown member or no block is `NOT_FOUND` (`P0002`), a second block is `CONFLICT` (`23505`). `authenticated` members only.
- `migrations/20261223140000_member_talks_and_mentorship.sql` adds `member_talks(member_id)` and `mentorship_requests`:
  - `member_talks` lists the sessions where a speaker linked to the member speaks, newest `starts_at` first, with `minutes` from `starts_at` to `ends_at`. For `authenticated` members only.
  - A member reads the mentorship requests they sent or received. Nobody writes the table directly; `request_mentorship(mentor_id)` does, for `authenticated` members only. An unknown member is `NOT_FOUND` (`P0002`), yourself or a member who doesn't accept mentees is `VALIDATION_FAILED` (`AN422`, `memberId` in `detail`), and a repeat is `CONFLICT` (`23505`). The table goes with the member (`on delete cascade`).
- `migrations/20261221140000_talk_submissions.sql` adds `talk_submissions`, `talk_submission_topics`, `panel_invites` and `call_for_speakers`:
  - A member reads their own talks, the talks they're invited to, and the invites on their own talks or addressed to them. Nobody writes the tables directly; the functions `save_talk_submission(json)`, `submit_talk_submission(id)`, `invite_panelist(id, member_id, role)`, `leave_panel(id)` and `respond_to_panel_invite(id, accept)` do, for `authenticated` members only. All four tables go with the member (`on delete cascade`).
  - The call for speakers never closes. `closed_talk_months` has the months without talks, as numbers from 1 to 12 (November and December). `open_talk_months()` returns the next 12 months without them, and a talk's `preferred_month` must be one of those, or null for any month. To close or open a month, add a migration that inserts or deletes its row.
  - The panel rule: exactly one moderator (the submitter's `own_role`, or one `MODERATOR` invite) and 2 to 4 active invites (`PENDING` and not expired, or `ACCEPTED`). `submit_talk_submission` checks all of it; `invite_panelist` checks the upper bounds (4 panelists, one moderator). A broken rule is `VALIDATION_FAILED` (`AN422`) with `panelists` in `detail`. A missing submit field has its name in `detail`, in the order `title`, `abstract`, `outline`, `level`, `topicIds`, `panelists`.
  - An invite expires 7 days after `sent_at`. Answering an expired or already-answered invite is `CONFLICT`; another member's talk, or a talk you aren't invited to, is `NOT_FOUND` (`P0002`). Leaving a panel sets the invite to `DECLINED`.
  - `seed.sql` has no talks: they need a member (see connections above). The tests and `scripts/smoke.sh` make their own.
  - To accept a talk with a slot, or decline it, in the SQL editor (a data migration, reviewed in a PR, for production):
    ```sql
    update public.talk_submissions set status = 'ACCEPTED', slot_session_id = 'ses_example' where id = 'tsb_example';
    update public.talk_submissions set status = 'DECLINED' where id = 'tsb_other';
    ```
    The talk's `GET` then shows the new status. Only a `SUBMITTED` talk should be changed; `slot_session_id` is allowed only on an `ACCEPTED` talk, and the session must exist.
- `migrations/20261221150000_talk_panel_invites.sql` adds `talk_panel_invites(id)`:
  - It is a `security definer` function that returns every invite on a panel to the talk's submitter or to an invited member. It is granted to `authenticated` only. Read a panel's full invite list through it, because the RLS on `panel_invites` shows an invitee only their own row.
- `migrations/20261223180000_panel_invite_blocks.sql` makes `invite_panelist` refuse a blocked pair, in either direction. It raises `VALIDATION_FAILED` (`AN422`) with `memberId` in `detail` and the message "No member with that ID.", the same error as an unknown member, so a blocked member looks like no member. It also changes `block_member`: it deletes the pending panel invites between the pair, in both directions, and keeps accepted ones. Its grants are restated, as before.
- Production has no events yet. Organisers add real meetups in the app or on the website. `seed.sql` holds sample events for the local stack and staging.

**Files:** Supabase Storage holds profile photos (`avatars`) and meetup posters (`event-posters`), with only their URLs in the database.

**Testing locally:**

```sh
supabase start -x studio,imgproxy,realtime,logflare,vector,supavisor,mailpit,postgres-meta
supabase test db             # database tests in supabase/tests/
scripts/test-staging-refresh.sh   # the staging refresh, which `supabase test db` can't load
supabase functions serve     # in a second terminal
scripts/smoke.sh             # calls every endpoint as a guest and as a member
```

**Deploying to production** (with the team's OK, after staging's run passes): `supabase db push`, then `supabase functions deploy me members chapters topics events sessions jobs devices push organiser calendar`. Afterwards, `scripts/smoke.sh --public-only https://tzrxirfqqifvoglskouh.supabase.co` checks the Public endpoints.

## Making a change

1. `supabase migration new <what>` and write the SQL, including RLS policies for any new table (RLS is on by default, so a table with no policies blocks all API access).
   - **RLS:** the `ensure_rls` event trigger turns it on for every new `public` table, whether it's made with `CREATE TABLE`, `CREATE TABLE AS` or `SELECT INTO`, locally and in production. `supabase/tests/rls_auto_enable_test.sql` checks this.
   - **Grants:** the local stack grants `anon` and `authenticated` access to new tables automatically, but production doesn't. Grant what each role needs explicitly (`grant select on public.x to anon, authenticated;`), and `revoke` what it mustn't have. Without the grant, production returns 500 (`42501`) while every local test passes.
   - **`events` and `venues` are granted column by column**, to keep the Wi-Fi private. Grant a new column there too, or reading it fails.
2. `supabase db reset`, then test it: in Studio, and from the app pointed at the local API.
3. Open a PR with the migration. Another developer reviews it.
4. The merge deploys it to staging. Check that the "Backend (staging)" run passes, and try the change from a debug build. Staging has production's strict grants, so it catches a missing one. If a migration fails there, fix it with a new migration.
5. Once staging is good, and with the team's OK, push to production:
   ```sh
   supabase link --project-ref tzrxirfqqifvoglskouh
   supabase db push --dry-run   # check what will run
   supabase db push
   ```

Before the very first push, mark the auto-RLS migration as applied in production (it was run there by hand): `supabase migration repair --status applied 20261120140000`.

## Before release

- Add a CAPTCHA to anonymous sign-ins (Authentication → Attack Protection), so scripted guests can't inflate monthly active users.
