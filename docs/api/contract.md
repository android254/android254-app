# Android254 API contract

**Version:** v0.1, draft
**Status:** Draft for the backend team. Derived from the `core/domain` models and repository interfaces (phase 5). Not yet agreed.
**Source of truth for shapes:** `core/domain/src/` (models) and `core/domain/src/repository/` (operations).

Items marked **Open:** are assumptions the app makes that the backend must confirm or change.

---

## Changelog

- **v0.1, draft (2027-01-02):** A meetup's description can be formatted. `Event` gains `descriptionFormat`, and `EventForm` takes it. See [Formatted descriptions](#formatted-descriptions).
- **v0.1, draft (2026-12-30):** Speakers see how many people saved their session. Added `GET /v1/sessions/{id}/saves`.
- **v0.1, draft (2026-12-30):** Members are told about their saved sessions. `Notification.type` gains `SAVED_SESSION`, and `NotificationSettings` gains `savedSessions`.
- **v0.1, draft (2026-12-30):** Members who are going are also sent an `EVENT_UPDATE` when the first session starts, and when a session's room or time changes a lot. No shapes changed.
- **v0.1, draft (2026-12-30):** Organisers are told when time is nearly up. Added `POST /v1/organiser/events/{id}/on-now/alert`; `Notification.type` gains `TIME_ALERT`, and `NotificationTarget` gains `RUN_DAY`.
- **v0.1, draft (2026-12-30):** Times move live. `PUT /v1/organiser/events/{id}/on-now` takes `moveTimes` and `preview`, and `PUT /v1/organiser/events/{id}/sessions/{sessionId}/times` was added.
- **v0.1, draft (2026-12-30):** Organisers pick what's on now. Added `PUT` and `DELETE /v1/organiser/events/{id}/on-now`, and `Session` gains `stage`.
- **v0.1, draft (2026-12-30):** Organisers add breaks to their meetup's agenda. Added the three `/v1/organiser/events/{id}/breaks` endpoints and `BreakForm`.
- **v0.1, draft (2026-12-30):** Organisers manage their meetup's sessions. Added the five `/v1/organiser/events/{id}/sessions` endpoints and `SessionForm`.
- **v0.1, draft (2026-12-30):** Organisers can send updates about their meetup. Added `GET /v1/events/{id}/updates` and `GET` and `POST /v1/organiser/events/{id}/updates`. `Notification.type` gains `EVENT_UPDATE`, and `ManagedEvent` gains `canRun`.
- **v0.1, draft (2026-12-30):** Saved sessions are kept on the server. Added the three `/v1/me/saved-sessions` endpoints.
- **v0.1, draft (2026-12-30):** `Notification.type` gains `RATE_MEETUP`, sent when a meetup ends, and `NotificationTarget` gains `RATING`.
- **v0.1, draft (2026-12-30):** `Notification.type` gains `RSVP_RECEIVED`, sent to a meetup's organisers, and `NotificationSettings` gains `rsvps`.
- **v0.1, draft (2026-12-30):** `Venue.wifi` inside an event is `null` unless the caller is going or is an organiser. No shapes changed.
- **v0.1, draft (2026-12-30):** A meetup can have its own Wi-Fi. `EventForm` gains an optional `wifi`, and `Venue.wifi` inside an event is the meetup's own when it has one. No response shapes changed.
- **v0.1, draft (2026-12-30):** `Ticket` gains `checkedInAt`, when its holder was checked in at the door, or `null`. The app shows it on the ticket, and on the day of the event asks for the ticket every 3 seconds while it's open and not yet checked in.
- **v0.1, draft (2026-12-29):** Members rate a meetup and its talks, and organisers and speakers read the feedback without names. Added the endpoints in "Ratings and feedback", which leaves Planned areas (#138).
- **v0.1, draft (2026-12-29):** The ticket endpoint and the four check-in endpoints are Live, and the app uses them outside demo mode. No shapes changed. `qrPayload` now ends with `-` and the ticket's `shortCode`, so scanning a ticket and typing its code count as the same check-in when the app retries. An organiser gets a ticket without an RSVP. Organisers being `GOING` without a `POST`, and not taking up seats, is still Pending.
- **v0.1, draft (2026-12-29):** Organisers manage meetups. Added the `/v1/organiser` endpoints (see "Managing meetups") and `GET /v1/calendar/meetups.ics`, a calendar feed of every published meetup. `Event` gains `topics` and `organisers`. `Event.status` gains `DRAFT`, which only the organiser endpoints return. `Notification.type` gains `EVENT_ANNOUNCED`.
- **v0.1, draft (2026-12-29):** Members can use their own profile photo. Added `PUT /v1/me/photo` and `DELETE /v1/me/photo`. `avatarUrl` can now be an address in our own storage as well as GitHub's. The website and the app use them. The app also lists and unblocks blocked members now (`GET /v1/me/blocks`, `DELETE /v1/me/blocks/{memberId}`).
- **v0.1, draft (2026-12-28):** The call for speakers is open all year, and a talk can have a `preferredMonth`. Added `GET /v1/me/talk-months`, the months a talk can be for. The backend no longer refuses a talk after 10 Feb 2027. The app has no close date either, and offers the months in its form (#291).
- **v0.1, draft (2026-12-28):** Added `DELETE /v1/me/talk-submissions/{id}`, which deletes one of the member's own talks with its topics and panel invites. An `ACCEPTED` talk can't be deleted. The website and the app use it.
- **v0.1, draft (2026-12-24):** Organisers are always `GOING`. `GET /v1/events/{eventId}/rsvp` returns `GOING` for an organiser who never RSVP'd, an in-person event gives them a ticket, and they don't count in `goingCount` or against `capacity`. An `ONLINE` event's `capacity` is `null`. The organiser role stays profile-wide, a known issue once there is more than one chapter. No shapes changed; the backend part is Pending.
- **v0.1, draft (2026-12-23):** Connection requests, blocking and reporting (phase 38). Connect on a member's profile sends a request with an optional note (`POST /v1/me/connection-requests/{memberId}`); if the recipient had already asked the sender, the two connect at once. Withdraw, accept, ignore, undo and the request list are under Community → Connections. `POST /v1/me/connections/{memberId}` is removed; a Quick connect scan (`POST /v1/me/connections`) still connects at once and clears any request between the two. `ConnectionState` gains `REQUEST_SENT` and `REQUEST_RECEIVED`. People gains block, unblock, the blocked list and report, with the hiding rule. Notifications gain `CONNECTION_REQUEST`.
- **v0.1, draft (2026-12-23):** Members are settled for the real backend. `GET /v1/members/directory`, `GET /v1/me/suggested-members`, `GET /v1/members/{id}/talks` and `POST /v1/members/{id}/mentorship-requests` are Live, with their parameters, order, errors and the `showInNetwork` rule written down. `Member.tags` gains `speaker` ("Speaker", a member linked to a session speaker), and the tags are listed in order: Speaker, Mentor, Open to collaborate. `GET /v1/members/{id}` returns `NOT_FOUND` for an ID that isn't a member ID. The Home "Jobs shortcut meta" row is Live (`GET /v1/jobs?limit=1`). The connect and network rows were settled on 2026-12-21. The Planned areas Mentorship row drops `POST /v1/mentorship/requests`, replaced by the Live People endpoint.
- **v0.1, draft (2026-12-21):** Jobs, connections and talks are settled for the real backend, and their endpoints are served by the Supabase backend (`backend/supabase/functions/`). Jobs: `GET /v1/jobs` accepts `employmentType`, returns `totalCount`, and every `Job` carries `employmentType`, `seniority`, `responsibilities` and `companyAbout`; a `FEATURED` job without `salaryRange` or a sponsor is rejected. Connections: `POST /v1/me/connections/{memberId}` and `GET /v1/me/network` are no longer Pending, the `GET /v1/me/connections/{memberId}` note is closed, and the connection code is `kke254:member:<code>` (see `GET /v1/me/connection-code`). Talks: the app issues the submission ID, `PUT /v1/me/talk-submissions/{id}` ignores `panelists` (#171), a `SUBMITTED` talk can be edited until the call for speakers closes, and the Call for Speakers open questions are now rules.
- **v0.1, draft (2026-12-19):** `isOrganiser` is only accurate on the signed-in member's own profile. It is always `false` on another member's. No shapes changed.
- **v0.1, draft (2026-12-19):** `CheckInResult` `CHECKED_IN` and `ALREADY_CHECKED_IN` gain an optional `attendeeAvatarUrl` (`null` when the member has no picture); `NOT_ON_LIST` does not. The backend fills it from `members.avatar_url` (the GitHub picture copied at sign-in), so the result sheet needs no extra request. The check-in endpoints stay Pending.
- **v0.1, draft (2026-12-17):** The backend sends `isOrganiser` on `Member`. It is read-only: it comes from a separate, team-managed organisers record, not the member's profile, and `PUT /v1/me` ignores an `isOrganiser` field. All four check-in endpoints return `FORBIDDEN` to a member who isn't an organiser (not built yet).
- **v0.1, draft (2026-12-17):** `MEETUP_REMINDER` is sent 1 week, 3 days, 1 day and 1 hour before an event, instead of only 3 days before. No shapes changed.
- **v0.1, draft (2026-12-17):** The two device endpoints and the two notification settings endpoints are Live on staging, and pushes are sent there.
- **v0.1, draft (2026-12-17):** Defined push devices, the push payload and notification settings, and moved them out of Planned areas. They are Pending.
- **v0.1, draft (2026-12-16):** The three notification endpoints are Live. `Notification.type` gains `EVENT_CANCELLED`, and the section says which types are sent today. The app shows an unknown `type` as `GENERAL` and an unknown `target` as `NONE`.
- **v0.1, draft (2026-12-16):** Added `DELETE /v1/me`, which deletes the signed-in member's account and data, and removed account deletion from Planned areas.
- **v0.1, draft (2026-12-15):** Talk submissions carry more status detail, and an open call takes edits to a submitted talk (**Pending**, backend to confirm):
  - `PUT /v1/me/talk-submissions/{id}` also accepts a `SUBMITTED` talk while the call is open. The talk stays `SUBMITTED` with `editedAt` set, every submit field is checked, and the reply is `CONFLICT` after the call closes.
  - `SUBMITTED` gains `editedAt`, `ACCEPTED` carries `submittedAt` and an optional `slot`, and `DECLINED` carries `submittedAt`.
- **v0.1, draft (2026-12-15):** Members can create topics: `PUT /v1/me/topics` takes an optional `newTopics`, `Topic` gains `isCustom`, and `Member` gains `customTopics`. `GET /v1/topics` and trending topics leave created topics out. `Member` and `ProfileUpdate` gain `location`, `showInNetwork` and `openToCollaborate`, and `ProfileUpdate` gains `acceptsMentees`. Added `GET /v1/me/activity`, with the journey numbers and badges. A member who turns off `showInNetwork` isn't in `GET /v1/members` results for others.
- **v0.1, draft (2026-12-15):** The four check-in endpoints (`check-ins`, `check-ins/undo`, `check-in-summary` and `check-ins/recent`) are confirmed Pending. The app serves them from fakes until the backend adds them, and their shapes are checked against the DTOs with no change. `Member` gains `isOrganiser` (boolean, `false` when omitted), which lets a member check people in at events.
- **v0.1, draft (2026-12-14):** Attendance and Home mark each endpoint Live or Pending. The three `/rsvp` endpoints are Live; the ticket and check-in endpoints are Pending, as `backend/supabase/functions/events/` serves only the RSVP and session routes. Home lists the event-day mode reads: the ticket card (Pending), now and next from sessions (Live), and venue, Wi-Fi and host from the event (Live). Payload shapes don't change.
- **v0.1, draft (2026-12-14):** `Session` gains `topics` (`Topic` list), `takeaways` (`{ title, description? }` list) and `resources` (`{ kind, url?, detail? }` list, `kind` `SLIDES`, `DEMO_REPO` or `RECORDING`), each possibly empty and in server order. `Speaker` gains a nullable `tag`. The new data is public, like the rest of `Session`.
- **v0.1, draft (2026-11-23):** Meetups and RSVPs have Edge Functions in `backend/`:
  - `GET /v1/chapters/{chapterId}/events`, `GET /v1/events/{id}`, `GET /v1/events/{eventId}/sessions`, `GET /v1/sessions/{id}`;
  - `GET`, `POST` and `DELETE /v1/events/{eventId}/rsvp`, where `POST` and `DELETE` honour `Idempotency-Key`.

  The app reads them through `OfflineFirstEventRepository` and `OfflineFirstRsvpRepository`. On Home, this changes next meetup, RSVP badge, going count and sessions, and opening session from Pending to Live.
  - An RSVP to a cancelled event returns `VALIDATION_FAILED` (`422`), the first option in the **Open:** under Attendance.
  - Cancelling a `GOING` RSVP gives the seat to the first waitlisted member.
  - Tickets, check-ins and `…/attendees` are still not served.
- **v0.1, draft (2026-11-22):** Added a Home section. It maps each part of Home to the endpoint and repository it reads, and marks each as live (greeting, chapters, trending topics), pending (next meetup, RSVP, opening session, job and member counts, the challenge card) or app-defined (the Call for Speakers close date). Home's promo slot is the sponsored challenge card, hidden until `GET /v1/challenges/current` lands. **Open:** the source of the member count on the People shortcut.
- **v0.1, draft (2026-11-22):** People and topics are live, served by the Supabase project's Edge Functions: the API origin is `https://<project>.supabase.co/functions`, so `GET /v1/me` is `https://<project>.supabase.co/functions/v1/me`. `Member` gains a nullable `onboardingCompletedAt`, and `PUT /v1/me/onboarding` sets it. `Chapter.city` is `null` for Online chapters (the **Open:** is closed). Validation errors use status `422`.
- **v0.1, draft (2026-11-22):** `Topic` gains a nullable `description`, a one-line summary the onboarding steps show under each topic's name.
- **v0.1, draft (2026-11-21):** Sign-in moves to Supabase Auth (GitHub with PKCE, and anonymous sign-in for guests). The `/v1/auth/*` endpoints are removed. The API accepts the Supabase access token as the bearer, verified with the project's JWT keys, and `memberId` is the Supabase `user.id`. `Topic` gains a nullable `category` (`STACK`, `ARCHITECTURE`, `EMERGING`), and `GET /v1/topics` takes an optional `?category=` filter.
- **v0.1, draft (2026-11-20):** `Member` and `MemberSummary` gain `tags` (`{ id, label }`, server-defined, in display order), and `Member` gains `acceptsMentees` (the Mentor tag follows it). Added **Pending** endpoints: `GET /v1/members/directory`, `GET /v1/me/suggested-members`, `GET /v1/members/{id}/talks`, `POST /v1/members/{id}/mentorship-requests`, `GET /v1/me/network` and `POST /v1/me/connections/{memberId}`.
- **v0.1, draft (2026-11-19):** `Job` gains `employmentType` (`FULL_TIME`, `PART_TIME`, `CONTRACT`, `INTERNSHIP`), `seniority` (nullable; `JUNIOR`, `MID`, `SENIOR`, `LEAD`), `responsibilities` and `companyAbout` (nullable). `GET /v1/jobs` accepts a repeatable `employmentType` and replies with `totalCount`, the number of jobs matching the search and filters.
- **v0.1, draft (2026-11-17):** Talk formats are `LIGHTNING`, `FULL_SESSION`, `WORKSHOP` and `PANEL`, replacing `TALK`. `TalkSubmission.ownRole` and `PanelInvite.role` are `MODERATOR` or `PANELIST`, and `PanelInvite.expiresAt` is added. `POST …/panelists` takes `role`. Added `GET /v1/me/panel-invites/{submissionId}` and `POST /v1/me/panel-invites/{submissionId}/response`, and an open-questions list for the call for speakers.
- **v0.1, draft (2026-11-12):** `Job.placement` FEATURED embeds the full `sponsor` instead of `sponsorId`, so the app can show a sponsor that no cached event lists.
- **v0.1, draft (2026-11-01):** `PUT /v1/me` replaces the profile, so an omitted or `null` `headline` or `bio` clears it. `CheckInSummary.capacity` is nullable: `null` means no limit, and the app doesn't compute `stillToArrive` then.
- **v0.1, draft (2026-11-01):** `Ticket.hall` and `Ticket.floor` are nullable. They are `null` when the venue has no hall or floor.
- **v0.1, draft (2026-10-23):** Every list endpoint states its order: events and sessions by `startsAt`, earliest first; chapters and topics by name; trending topics by `count`, highest first; member search by `displayName`; check-ins, connections and notifications newest first; jobs Featured first, then newest `postedAt` first; submissions most recently changed first; saved jobs and my topics unordered. Each endpoint is marked **Public** or **Token**. Public reads (events, sessions, chapters, topics, trending and jobs) are open to a guest, and the chapter, topic and event list endpoints no longer list `UNAUTHORIZED`. Writes and reads of the viewer's own data fail with `UNAUTHORIZED` for a guest.
- **v0.1, draft (2026-10-22):** First draft. Auth, conventions, and endpoints for people, topics, meetups, attendance, community, talks and notifications, derived from the domain models. Planned areas listed without payloads.
- **v0.1, draft (2026-10-22):** `GET /v1/chapters/{chapterId}/events` and `GET /v1/events/{eventId}/check-ins/recent` now use the cursor pagination convention (`cursor`, `limit`, `nextCursor`) instead of returning `{ "items" }` in full.
- **v0.1, draft (2026-10-22):** `GET /v1/me/talk-submissions` now uses the cursor pagination convention (`cursor`, `limit`, `nextCursor`) instead of returning `{ "items" }` in full.
- **v0.1, draft (2026-10-22):** `Rsvp.updatedAt` is non-null. For `NOT_RESPONDED` the backend sends the event's creation time (replaces the earlier open question about `null`).
- **v0.1, draft (2026-10-22):** Added `GET /v1/me/topics`, which returns the signed-in member's topics in full (`TopicRepository.observeMyTopics()`).
- **v0.1, draft (2026-10-22):** `PUT /v1/me` takes the `ProfileUpdate` fields (`displayName`, `headline`, `bio`, `links`, `openToWork`); the repository method is now `updateProfile(update)`.
- **v0.1, draft (2026-10-22):** Payloads keep IDs for related resources, and the app joins them from its local database. The open question about `Member`'s `topicIds` against `topics` is closed.
- **v0.1, draft (2026-10-22):** `TalkSubmission.level` is nullable. A draft has `null` until the author picks a level, so drafts can be saved incomplete.
- **v0.1, draft (2026-10-22):** `Connection.member` and `PanelInvite.member` are `MemberSummary` (`id`, `displayName`, `githubHandle`, `avatarUrl`) instead of the full `Member`. The payload examples are updated to match.
- **v0.1, draft (2026-10-22):** Added `GET /v1/events/{eventId}/attendees`, cursor-paginated `MemberSummary`, marked **Open:** (`Event.attendees` needs a source). `Event.goingCount` stays in the payload.
- **v0.1, draft (2026-10-22):** `Connection` and `PanelInvite` replies (the connections list, connect by code, invite panelist, and panelists in talk submission replies) nest the full `Member`, not `MemberSummary`. `core/data` stores the member so that their profile reads from Room offline. Requests stay ID-only. This supersedes the `MemberSummary` payload shape for `Connection.member` and `PanelInvite.member` in the earlier entry above. The domain models are unchanged (`Connection.member` and `PanelInvite.member` stay `MemberSummary`).
- **v0.1, draft (2026-10-22):** Errors: `403` maps to `Forbidden` and `409` maps to `Conflict` (both `DomainError` cases are added), replacing the `Unknown` mapping and its **Open:** markers. Undo with nothing to undo is `CONFLICT`, not `NOT_FOUND`. Added the `Idempotency-Key` convention for check-in, undo, RSVP, cancel RSVP, connect by code, submit and invite panelist, and `PUT` talk submissions returns `CONFLICT` for a submitted talk.
- **v0.1, draft (2026-10-23):** `Event.venue` is replaced by `location`, a sealed `EventLocation` with a `type` discriminator: `IN_PERSON` (with `venue`) or `ONLINE` (with `joinUrl`). `Event.capacity` is nullable: `null` means no limit. An `ONLINE` event has no ticket (`GET /v1/events/{eventId}/ticket` returns `NOT_FOUND`) and no door check-in (`POST /v1/events/{eventId}/check-ins` returns `CONFLICT`). Added the offline check-in planned area.

---

## Conventions

| Topic | Rule |
| --- | --- |
| Base path | `/v1`, for example `GET /v1/me`. |
| Auth | `Authorization: Bearer <accessToken>` on every **Token** endpoint, where the token is a Supabase access token (see Auth). **Public** endpoints do not need it. A guest can call **Public** endpoints only; every other endpoint fails with `UNAUTHORIZED` for a guest. |
| Content type | `application/json; charset=utf-8`. |
| Instants | ISO-8601 UTC strings with a `Z` suffix, for example `"2027-01-22T18:00:00Z"`. The app converts to EAT for display. |
| Dates | ISO-8601 calendar dates, `"YYYY-MM-DD"`, for date-only fields such as `joinedOn`. |
| Money | Integer minor units with a currency field: `{ "amountCents": 150000, "currency": "KES" }` is KES 1,500. `currency` is always `"KES"`. |
| IDs | Opaque strings. The app never parses them. |
| Enums | `SCREAMING_SNAKE_CASE`, for example `"CITY"`, `"HYBRID"`, `"TALK_ACCEPTED"`. |
| Sealed types | A JSON object with a `type` discriminator in `SCREAMING_SNAKE_CASE`, plus the fields of that case. Example: `{ "type": "WAITLISTED", "position": 3 }`. |
| Nulls | `null` means "not provided" (for example `avatarUrl`). Any other state is a sealed type or enum, never `null`. |
| Lists | Wrapped as `{ "items": [ ... ] }`. Each list endpoint states its order in the Response column. |
| Pagination | Cursor based. Request: `?cursor=<cursor>&limit=<n>`, default `limit` 20, maximum 100. Response: `{ "items": [ ... ], "nextCursor": "<cursor>" }`, where `nextCursor` is `null` on the last page. |
| Unknown fields | The app ignores fields it does not know. The backend may add fields without a version bump. |
| Writes | Successful writes return the updated resource, or `204 No Content` when there is nothing to return. |
| Related objects | Payloads reference related resources by ID; the app joins them from its local database. |

### Errors

Every non-2xx response has this body:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Title is required.",
  "field": "title"
}
```

- `code`: one of the error codes below, `SCREAMING_SNAKE_CASE`.
- `message`: human-readable, English. The app shows its own localised copy for each `DomainError`, so `message` is for logs and debugging.
- `field`: the JSON property name (camelCase) of the request field at fault, or `null` when the error is not about one field.

**Error codes:** `UNAUTHORIZED`, `FORBIDDEN`, `NOT_FOUND`, `VALIDATION_FAILED`, `CONFLICT`, `INTERNAL`.

### Mapping to `DomainError`

| HTTP status | `code` | `DomainError` |
| --- | --- | --- |
| No response, timeout or DNS failure | (none, client side) | `Network` |
| 401 | `UNAUTHORIZED` | `Unauthorized` |
| 404 | `NOT_FOUND` | `NotFound` |
| 400 or 422 | `VALIDATION_FAILED` | `Validation(field, reason = message)` |
| 403 | `FORBIDDEN` | `Forbidden` |
| 409 | `CONFLICT` | `Conflict(reason = message)` |
| 5xx | `INTERNAL` | `Unknown(message)` |
| Any other status, or a body the app cannot parse | (any) | `Unknown(message)`, with `message` null if the body is unreadable |

A `401` on an authenticated call triggers one Supabase refresh (`POST /auth/v1/token?grant_type=refresh_token`, see Auth), then one retry. If the refresh also fails, the app signs out and the call fails with `Unauthorized`.

### Idempotency

Writes that change state on the server send an `Idempotency-Key` header: an app-generated UUID, created once per user action and reused on every retry of that action. The backend returns the first response for a repeated key without applying the write again, so a retry over a bad venue network never checks someone in twice or RSVPs twice.

Endpoints that take the header: `POST /v1/events/{eventId}/check-ins`, `POST /v1/events/{eventId}/check-ins/undo`, `POST /v1/events/{eventId}/rsvp`, `DELETE /v1/events/{eventId}/rsvp`, `POST /v1/me/connections`, `POST /v1/me/connection-requests/{memberId}`, `POST /v1/me/talk-submissions/{id}/submit` and `POST /v1/me/talk-submissions/{id}/panelists`.

**Open:** how long the backend keeps an idempotency key, and what it returns for a key reused after that.

---

## Auth

Sign-in uses Supabase Auth, not the API. The providers are GitHub and anonymous ("Explore as a guest"); email sign-in is off. The app calls Supabase Auth's REST endpoints directly, under `<supabaseUrl>/auth/v1/`, and every call sends the project's publishable key as an `apikey` header. The app never holds a GitHub secret. Project setup is in `backend/README.md`.

### Flow

1. The app makes a PKCE pair: a random `code_verifier`, and its SHA-256 `code_challenge`. It keeps the verifier for a short time.
2. The app opens `GET /auth/v1/authorize?provider=github&redirect_to=android254://auth/callback&code_challenge=<challenge>&code_challenge_method=s256` in a browser (Custom Tab or `ASWebAuthenticationSession`).
3. Supabase sends the user through GitHub and redirects to `android254://auth/callback?code=<code>`, or with `?error=…` if sign-in failed.
4. The app calls `POST /auth/v1/token?grant_type=pkce` with the code and the verifier. The verifier replaces a `state` check.
5. Supabase returns a session. The app stores the tokens and treats the user as signed in.

**Open:** Whether `android254://auth/callback` is on the Supabase project's redirect allowlist.

### Endpoints

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `GET /auth/v1/authorize` | Query: `provider=github`, `redirect_to`, `code_challenge`, `code_challenge_method=s256` | A redirect to GitHub (opened in a browser, not called by the app's HTTP client) | Redirect with `?error=` | `AuthRepository.githubSignInUrl()` (builds the URL, no request) |
| `GET /auth/v1/user/identities/authorize` | `Authorization: Bearer <accessToken>` of a guest. Query: as `authorize`, plus `skip_http_redirect=true` | `{ "url": "..." }`, opened in a browser. The callback and code exchange are the same as sign-in, and the session keeps the guest's `user.id` with `is_anonymous: false` | `403` (access token expired): the app refreshes once and retries. Redirect with `error_code=identity_already_exists` when the GitHub account is already a member: the app falls back to `authorize` | `AuthRepository.githubLinkUrl()` |
| `POST /auth/v1/token?grant_type=pkce` | `{ "auth_code": "...", "code_verifier": "..." }` | `Session` | `400` (code expired, already used, or verifier mismatch) | `AuthRepository.completeGithubSignIn(code)` |
| `POST /auth/v1/signup` | `{}` (anonymous sign-in) | `Session`, with `user.is_anonymous: true` | `4xx` (anonymous sign-in disabled or rate limited) | `AuthRepository.continueAsGuest()` |
| `POST /auth/v1/token?grant_type=refresh_token` | `{ "refresh_token": "..." }` | `Session` | `400` or `401` (refresh token revoked or expired): the app clears its tokens | Used by the HTTP layer, not a repository function |
| `POST /auth/v1/logout` | `Authorization: Bearer <accessToken>` | `204` | Any error: the app clears local tokens either way | `AuthRepository.signOut()` |

`Session` (the fields the app reads):

```json
{
  "access_token": "eyJhbGciOi...",
  "refresh_token": "v1.8f2c...",
  "expires_in": 3600,
  "expires_at": 1795291516,
  "user": { "id": "2b7c1e4a-...", "is_anonymous": false }
}
```

A session from anonymous sign-in is a real session, but the app reports `AuthState.Guest`, and guests may call only **Public** endpoints.

### Calling the API

- The API accepts the Supabase access token as `Authorization: Bearer <accessToken>`, and verifies it with the Supabase project's JWT signing keys.
- `memberId` is the Supabase `user.id`.
- A token from an anonymous user (`is_anonymous: true` in the JWT) is a guest: **Token** endpoints fail with `UNAUTHORIZED` for it.

**Open:** Whether Supabase rotates the refresh token on every refresh. The app assumes it does, and stores the new `refresh_token` each time.

---

## People and topics

Covers `MemberRepository`, `ChapterRepository` and `TopicRepository` (R6). Models: `Member`, `ProfileLink`, `Chapter`, `Topic`, `TrendingTopic`.

### Endpoints

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `GET /v1/me` | **Token.** none | `Member` | `UNAUTHORIZED` | `MemberRepository.observeMe()`, `refresh()` |
| `GET /v1/members/{id}` | **Token.** none | `Member` | `NOT_FOUND` (also an ID that isn't a member ID), `UNAUTHORIZED` | `MemberRepository.observeMember(id)` |
| `GET /v1/members?q=<query>&cursor=&limit=` | **Token.** none | Paginated `Member`; ordered by `displayName`, A to Z | `VALIDATION_FAILED` (query too short) | `MemberRepository.searchMembers(query)` (a paged `Flow`) |
| `GET /v1/members/directory?q=&tag=&openToWork=&cursor=&limit=` | **Token.** Query: `q` matches display name, GitHub handle, headline or a topic name, case-insensitively; `tag` is `speaker`, `mentor` or `collaborate`; `openToWork=true` keeps only members open to work; `limit` defaults to 20 | Paginated `Member`, not the viewer and not members with `showInNetwork` off; an unknown `tag` returns an empty page. Ordered by shared topics with the viewer (most first), then `displayName`, then ID | `UNAUTHORIZED`, `VALIDATION_FAILED` (`limit` outside 1 to 100) | `MemberRepository.observeDirectory(query, tag, openToWork)` (a paged `Flow`). **Live.** |
| `GET /v1/me/suggested-members` | **Token.** none | `{ "items": [ Member ] }`, at most 10 members, leaving out the viewer, members the viewer is connected to and members with `showInNetwork` off; ordered like the directory | `UNAUTHORIZED` | `MemberRepository.observeSuggestions()`. **Live.** |
| `GET /v1/members/{id}/talks` | **Token.** none | `{ "items": [ MemberTalk ] }`; each session where the member is a speaker, newest `startsAt` first | `NOT_FOUND`, `UNAUTHORIZED` | `MemberRepository.observeTalks(id)`. **Live.** |
| `POST /v1/members/{id}/mentorship-requests` | **Token.** none | `201` | `NOT_FOUND`, `VALIDATION_FAILED` (member doesn't accept mentees, or is the viewer), `CONFLICT` (already requested), `UNAUTHORIZED` | `MemberRepository.requestMentorship(id)`. **Live.** |
| `POST /v1/me/blocks/{memberId}` | **Token.** none | `204`. Deletes any connection and request between the two members, in both directions. | `NOT_FOUND` (member), `VALIDATION_FAILED` (own ID), `CONFLICT` (already blocked), `UNAUTHORIZED` | `BlockRepository.block(memberId)`. **Live.** |
| `DELETE /v1/me/blocks/{memberId}` | **Token.** none | `204`. The block is removed; nothing that the block deleted comes back. | `NOT_FOUND` (not blocked, which the app treats as done), `UNAUTHORIZED` | `BlockRepository.unblock(memberId)`. **Live.** |
| `GET /v1/me/blocks` | **Token.** none | `{ "items": [ MemberSummary ] }`; newest block first | `UNAUTHORIZED` | `BlockRepository.blockedMembers()`. **Live.** |
| `POST /v1/members/{memberId}/reports` | **Token.** `{ "reason": "SPAM" \| "HARASSMENT" \| "OTHER" }` | `201` with `{}` | `NOT_FOUND` (member), `VALIDATION_FAILED` (own ID, or an unknown `reason`, `field` `reason`), `UNAUTHORIZED` | `ReportRepository.report(memberId, reason)`. **Live.** |
| `PUT /v1/me` | **Token.** `ProfileUpdate`: `displayName`, `headline`, `bio`, `links`, `openToWork`, `location`, `showInNetwork`, `openToCollaborate`, `acceptsMentees` | `Member` | `VALIDATION_FAILED` (for example a bad link URL, with `field` set to `links`) | `MemberRepository.updateProfile(update)` |
| `PUT /v1/me/photo` | **Token.** The picture itself, as the body: JPEG, PNG or WebP, up to 1 MB | `Member`, with the new `avatarUrl` | `VALIDATION_FAILED` (too big, or another kind of file, `field` `photo`), `UNAUTHORIZED` | `MemberRepository.setPhoto(jpeg)` |
| `DELETE /v1/me/photo` | **Token.** none | `Member`, with the photo from GitHub, or `null` when there isn't one | `UNAUTHORIZED` | `MemberRepository.removePhoto()` |
| `DELETE /v1/me` | **Token.** none | `204`. Deletes the sign-in account, profile, topics, followed chapters, RSVPs and badges, in one step. The member's spot at each upcoming event goes to the first waitlisted member. Speaker entries stay on their event page, without the link to the member. | `UNAUTHORIZED` | `AccountRepository.deleteAccount()` |
| `PUT /v1/me/home-chapter` | **Token.** `{ "chapterId": "chp_nairobi" }` | `Member` | `NOT_FOUND` (chapter), `VALIDATION_FAILED` (chapter cannot be a home chapter) | `ChapterRepository.setHomeChapter(id)` |
| `PUT /v1/me/chapters/{chapterId}/follow` | **Token.** none | `Member` | `NOT_FOUND` | `ChapterRepository.followChapter(id)` |
| `DELETE /v1/me/chapters/{chapterId}/follow` | **Token.** none | `Member` | `NOT_FOUND` | `ChapterRepository.unfollowChapter(id)` |
| `GET /v1/chapters` | **Public.** none | `{ "items": [ Chapter ] }`; ordered by `name`, A to Z | none | `ChapterRepository.observeChapters()`, `refresh()` |
| `GET /v1/topics` | **Public.** Query: optional `category` (`STACK`, `ARCHITECTURE` or `EMERGING`) to return only that category's topics | `{ "items": [ Topic ] }`; ordered by `name`, A to Z | `VALIDATION_FAILED` (unknown `category`, `field` `category`) | `TopicRepository.observeTopics()` (reads every topic and groups them by category) |
| `GET /v1/chapters/{chapterId}/trending-topics` | **Public.** none | `{ "items": [ TrendingTopic ] }`; ordered by `count`, highest first | `NOT_FOUND` | `TopicRepository.observeTrending(chapterId)` |
| `PUT /v1/me/onboarding` | **Token.** none | `Member`, with `onboardingCompletedAt` set. Calling it again keeps the first time. | `UNAUTHORIZED` | `OnboardingRepository.completeOnboarding()` |
| `GET /v1/me/topics` | **Token.** none | `{ "items": [ Topic ] }`; unordered | `UNAUTHORIZED` | `TopicRepository.observeMyTopics()` |
| `PUT /v1/me/topics` | **Token.** `{ "topicIds": [ "top_compose" ], "newTopics": [ "Ktor plugins" ] }`; `newTopics` is optional | `Member` | `VALIDATION_FAILED` (unknown topic ID or more than 50 topics, `field` `topicIds`; a bad name or more than 10 created topics, `field` `newTopics`) | `TopicRepository.setMyTopics(ids, newTopics)` |
| `GET /v1/me/activity` | **Token.** none | `MemberActivity` | `UNAUTHORIZED` | `MemberActivityRepository.observeActivity()` |

`PUT /v1/me` replaces the profile. An omitted or `null` optional field (`headline`, `bio`) clears it. `location`, `showInNetwork`, `openToCollaborate` and `acceptsMentees` are different: an omitted one is left unchanged, and an empty `location` clears it.

An `isOrganiser` field in the `PUT /v1/me` body is ignored.

`PUT /v1/me/photo`: a client crops the photo to a square and saves it again before sending it. That also removes details a phone adds, such as where it was taken, because anyone with the address can open the photo. The old photo is deleted, and deleting the account deletes it too.

`newTopics` are names the member typed. The backend trims them, and finds a topic by name without regard to case or repeated spaces before creating one, so members who type the same name share a topic. A name is 2 to 30 characters, has a letter or digit, and can't be a link. A member can have up to 10 created topics. One that no member has any more is deleted.

**Blocking.** A block is one row, and it hides the two members from each other in both directions. Neither sees the other in the directory, suggestions, search, `GET /v1/members/{id}` (`NOT_FOUND`), talks, network, connections, connection requests, or a connect-by-code scan (`NOT_FOUND`), and neither can send the other a request. Blocking also deletes any connection and request between them. Unblocking removes the block and restores nothing. Reports are kept for the organisers; no API role can read them.

`observeHomeChapter()` reads `homeChapterId` from `GET /v1/me`. It has no endpoint of its own.

`Chapter.city` is `null` for Online chapters. Only a `CITY` chapter can be a home chapter.

`OnboardingRepository.onboardingDone` reads `onboardingCompletedAt` from `GET /v1/me`, so onboarding follows the member across devices.

### Models

`Member`:

```json
{
  "id": "mem_01",
  "displayName": "Zawadi Otieno",
  "githubHandle": "zawadi",
  "avatarUrl": null,
  "headline": "Android engineer",
  "bio": null,
  "homeChapterId": "chp_nairobi",
  "followedChapterIds": ["chp_nairobi", "chp_online"],
  "topicIds": ["top_compose", "top_kmp", "top_7f3a"],
  "customTopics": [
    { "id": "top_7f3a", "name": "Ktor plugins", "category": null, "description": null, "isCustom": true }
  ],
  "links": [
    { "type": "GITHUB", "url": "https://github.com/zawadi" }
  ],
  "tags": [
    { "id": "mentor", "label": "Mentor" }
  ],
  "acceptsMentees": true,
  "openToWork": false,
  "location": "Nairobi",
  "showInNetwork": true,
  "openToCollaborate": false,
  "joinedOn": "2026-03-14",
  "onboardingCompletedAt": "2026-03-14T09:12:00Z",
  "isOrganiser": false
}
```

`customTopics`: the full `Topic` for each ID in `topicIds` that a member created, since `GET /v1/topics` doesn't list those. Empty when omitted.

`location`: free text of up to 80 characters, or `null`. `showInNetwork`: whether others can find the member in search, `true` when omitted. `openToCollaborate`: adds the "Open to collaborate" tag, `false` when omitted.

`MemberActivity`:

```json
{
  "season": 2027,
  "meetupsAttended": 8,
  "sessionsAttended": 21,
  "topicsExplored": 12,
  "topicCounts": [ { "topicId": "top_compose", "count": 12 } ],
  "mentorship": { "mentorCount": 1, "requestCount": 1 },
  "badges": [
    {
      "id": "first_talk",
      "name": "First talk",
      "description": "Give your first talk",
      "icon": "MIC",
      "earnedAt": null
    }
  ]
}
```

`topicCounts`: how many attended sessions covered each topic. `badges` is in display order, and `earnedAt` is `null` while a badge is locked. `description` says how to earn a locked badge, and what was done for an earned one. `icon`: `EVENT`, `BOLT`, `TRENDING_UP`, `MIC`, `SCHOOL`, `GROUPS`, `ROCKET`; the app shows a default for an unknown value. The numbers are 0 and the badges locked until check-ins, talks, connections and mentorship have tables.

`isOrganiser`: whether the member can check people in at any event. `false` when omitted. It is read-only: it comes from a separate organisers record that a maintainer manages, not the member profile, and `PUT /v1/me` ignores it. Only the signed-in member's own value is accurate: it is always `false` on another member's profile.

`tags` is in display order and its set is defined by the server, so the app shows `label` and never switches on `id`. `acceptsMentees` is `false` when absent. `MemberSummary` (`id`, `displayName`, `githubHandle`, `avatarUrl`) also carries `tags`.

The server's tags are, in this order: `speaker` ("Speaker", a member linked to a session speaker), `mentor` ("Mentor", follows `acceptsMentees`) and `collaborate` ("Open to collaborate", follows `openToCollaborate`). `GET /v1/members/{id}` returns `NOT_FOUND` for an ID that isn't a member ID.

`MemberTalk`:

```json
{
  "sessionId": "ses_01",
  "eventId": "evt_01",
  "title": "Compose in production",
  "eventTitle": "Nairobi meetup",
  "startsAt": "2027-01-23T10:00:00Z",
  "minutes": 30
}
```

`Member.onboardingCompletedAt`: when the member finished onboarding, or `null` while they haven't.

`ProfileLink.type`: `GITHUB`, `LINKEDIN`, `X`, `WEBSITE`, `OTHER`.

`Chapter`:

```json
{
  "id": "chp_nairobi",
  "name": "Nairobi",
  "city": "Nairobi",
  "kind": "CITY",
  "memberCount": 1240
}
```

`Chapter.kind`: `CITY`, `ONLINE`.

`Topic` and `TrendingTopic`:

```json
{ "id": "top_compose", "name": "Jetpack Compose", "category": "STACK", "description": "Declarative UI for Android" }
```

```json
{ "topic": { "id": "top_compose", "name": "Jetpack Compose", "category": "STACK" }, "count": 42 }
```

`Topic.category`: `STACK`, `ARCHITECTURE`, `EMERGING`, the onboarding step a topic is offered in. It can be `null` for a topic that isn't an onboarding option, and the app treats `null` or an unknown value as no category.

`Topic.description`: a one-line summary shown under the topic's name, such as "Declarative UI for Android". It can be `null`, and the app then shows the name alone.

`Topic.isCustom`: whether a member created the topic. `false` when omitted.

**Open:** Whether the backend stores `category` on topics. If it doesn't, the app groups topics itself behind the same field.

---

## Meetups

Covers `EventRepository` (R7, R11). Models: `Event`, `EventLocation`, `Session`, `Speaker`, `Venue`, `WifiInfo`, `Sponsor`, `EventSponsor`, `LivePoll`.

### Endpoints

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `GET /v1/chapters/{chapterId}/events?cursor=&limit=` | **Public.** none | Paginated `Event`; ordered by `startsAt`, earliest first | `NOT_FOUND` (chapter) | `EventRepository.observeEvents(chapterId)`, `refresh(chapterId)` |
| `GET /v1/events/{id}` | **Public.** none | `Event` | `NOT_FOUND` | `EventRepository.observeEvent(id)` |
| `GET /v1/events/{eventId}/attendees?cursor=&limit=` | **Token.** none | Paginated `MemberSummary`; order not set yet (open, see below) | `NOT_FOUND` (event), `UNAUTHORIZED` | None yet. **Open:** no repository method reads an event's attendees; the app only stores `goingCount` from the `Event` payload. |
| `GET /v1/events/{eventId}/sessions` | **Public.** none | `{ "items": [ Session ] }`; ordered by `startsAt`, earliest first | `NOT_FOUND` | `EventRepository.observeSessions(eventId)` |
| `GET /v1/events/{id}/updates` | **Token.** none | `{ "items": [ { "id": "upd_1", "text": "We moved to Hall B", "sentAt": "2027-01-23T06:14:00Z" } ] }`; newest first, and empty for anyone who isn't going or managing it | `UNAUTHORIZED` | `EventUpdateRepository.observeUpdates(eventId)` |
| `GET /v1/sessions/{id}` | **Public.** none | `Session` | `NOT_FOUND` | `EventRepository.observeSession(id)` |
| `GET /v1/me/saved-sessions` | **Token.** none | `{ "items": [ "ses_01" ] }` (session IDs); unordered | `UNAUTHORIZED` | `SavedSessionRepository.savedSessionIds` |
| `PUT /v1/me/saved-sessions/{id}` | **Token.** none | `204`, also when it's already saved | `NOT_FOUND` | `SavedSessionRepository.setSaved(id, true)` |
| `DELETE /v1/me/saved-sessions/{id}` | **Token.** none | `204` | `NOT_FOUND` | `SavedSessionRepository.setSaved(id, false)` |
| `GET /v1/sessions/{id}/saves` | **Token.** none | `{ "count": 12 }`; how many members saved it, without its speakers and never who | `FORBIDDEN` (not one of the session's speakers), `NOT_FOUND`, `UNAUTHORIZED` | `SavedSessionRepository.saveCount(id)` |

**Open:** Whether the app needs `GET /v1/events/{eventId}/attendees` at all. No payload gives the app an event's attendees to store, so the `Event.attendees` preview has no source yet. The endpoint is a proposal for the backend to confirm or drop.

**Open:** Whether the chapter events list needs a date window (for the calendar), for example `?from=&to=`. The contract returns all events for the chapter until the backend confirms.

`Session` and `Event` are returned embedded in the parent where the app needs them; the endpoints above return them standalone.

`Event` embeds `location` and `sponsors`. `Session` embeds `speakers`, `poll`, `topics`, `takeaways` and `resources`. Both use the models below.

### Models

`Event`:

```json
{
  "id": "evt_2701",
  "chapterId": "chp_nairobi",
  "title": "Android254 January meetup",
  "description": "Compose, coroutines and a lightning round.",
  "descriptionFormat": "PLAIN",
  "startsAt": "2027-01-22T15:00:00Z",
  "endsAt": "2027-01-22T18:00:00Z",
  "doorsOpenAt": "2027-01-22T14:00:00Z",
  "location": {
    "type": "IN_PERSON",
    "venue": {
      "id": "ven_01",
      "name": "Kasha Hub",
      "address": "Westlands, Nairobi",
      "directions": "Lifts on the left after security. Bring an ID.",
      "wifi": { "network": "Android254", "password": "compose2027" },
      "mapUrl": null
    }
  },
  "capacity": 120,
  "goingCount": 85,
  "sessionCount": 6,
  "status": "SCHEDULED",
  "sponsors": [
    {
      "sponsor": {
        "id": "spn_kasha",
        "name": "Kasha Health",
        "logoUrl": "https://cdn.example.com/kasha.png",
        "websiteUrl": null,
        "description": null
      },
      "role": "HOST"
    }
  ],
  "coverImageUrl": null,
  "topics": [
    { "id": "top_compose", "name": "Jetpack Compose", "category": "STACK", "description": "Declarative UI for Android", "isCustom": false }
  ],
  "organisers": [
    { "id": "mem_07", "displayName": "Wanjiru Kamau", "githubHandle": "wanjirukamau", "avatarUrl": null }
  ]
}
```

`Event.coverImageUrl`: the poster, 1200 × 675 (16:9). `null` when there is none.

`Event.topics` and `Event.organisers` may be empty. `organisers` starts with the member who created the meetup.

`Event.location`: a `type` discriminator. `IN_PERSON` carries `venue`; `ONLINE` carries `joinUrl` instead, for example `{ "type": "ONLINE", "joinUrl": "https://meet.example.com/android254" }`.

`Event.sessionCount` leaves out breaks.

`Session.stage` is `UPCOMING`, `LIVE` or `ENDED` once an organiser picks what's on now, and wins over the planned times. It's `null` when nobody picked anything today or the meetup is over, and then the planned times apply.

`Event.capacity` is `null` when the event has no limit. The app shows "Unlimited" and never computes seats left for it.

`Event.status`: `SCHEDULED`, `CANCELLED`, and `DRAFT` from the organiser endpoints only. Phase (upcoming, live, ended) is not sent. The app computes it from `startsAt`, `endsAt` and the current time (R10).

`Event.sponsors[].role`: `HOST`, `SUPPORT`.

`Session`:

```json
{
  "id": "ses_01",
  "eventId": "evt_2701",
  "title": "Compose state without tears",
  "description": "Where state lives and why.",
  "format": "TALK",
  "startsAt": "2027-01-22T15:20:00Z",
  "endsAt": "2027-01-22T15:45:00Z",
  "stage": null,
  "speakers": [
    {
      "id": "spk_01",
      "name": "Wanjiru Kamau",
      "headline": "Android lead",
      "company": "Safaricom",
      "avatarUrl": null,
      "bio": null,
      "memberId": "mem_07",
      "tag": "Google Developer Expert"
    }
  ],
  "room": "Hall A",
  "poll": {
    "sponsor": { "id": "spn_kasha", "name": "Kasha Health", "logoUrl": "https://cdn.example.com/kasha.png", "websiteUrl": null, "description": null },
    "isOpen": true
  },
  "topics": [
    { "id": "top_compose", "name": "Jetpack Compose", "category": "STACK", "description": "Declarative UI for Android" }
  ],
  "takeaways": [
    { "title": "Preview the states that break", "description": "Empty, loading and error states first." },
    { "title": "Keep previews cheap", "description": null }
  ],
  "resources": [
    { "kind": "SLIDES", "url": "https://cdn.example.com/slides/ses_01.pdf", "detail": "PDF · 14 MB" },
    { "kind": "RECORDING", "url": null, "detail": null }
  ]
}
```

`Session.format`: `TALK`, `PANEL`, `WORKSHOP`, `LIGHTNING`, `BREAK`.

`poll` is `null` when a session has no poll. The poll's `sponsor` is `null` when the poll is not sponsored.

`topics`, `takeaways` and `resources` are each a list that may be empty. Each keeps the server's order, and the app shows them in that order. `topics` are `Topic` objects.

- `takeaways[]`: `{ "title", "description" }`. `description` is `null` when there is none.
- `resources[]`: `{ "kind", "url", "detail" }`. `kind` is `SLIDES`, `DEMO_REPO` or `RECORDING`. `url` is `null` while the resource isn't ready, and otherwise an `https` URL. `detail` is `null` when there is none, such as `"PDF · 14 MB"`.

`speakers[].tag` is the speaker's label, such as `"Google Developer Expert"`, or `null`. `description`, `url`, `detail` and `tag` are all nullable. A session from a server that doesn't send these fields reads as empty lists and `null`.

**Open:** Vote counts for live polls are not in this contract. They belong to the planned area "live poll votes".

`Venue.wifi` is `null` when there are no Wi-Fi details to share, and for anyone who isn't going. The backend only sends it to members whose RSVP is `GOING`, and to organisers, so send the token with the two event endpoints when there is one. An expired token gets `UNAUTHORIZED` there, so the app refreshes it. Inside an event it is the meetup's own Wi-Fi when it has one, else the venue's, so the same venue can have different Wi-Fi in two events.

### Formatted descriptions

Live once `20270102120000_description_format.sql` is deployed. `Event.descriptionFormat` says how to show `description`:

- `PLAIN`: as typed. A `*` or `#` is only that character. Every description saved before formatting is `PLAIN`, and so is one from a server that doesn't send the field.
- `MARKDOWN`: headings, bold, italics, bulleted and numbered lists, and links. Show anything else as text, HTML included.

**Links:** open only `http` and `https` addresses, whatever the text says. Saving any other inline link is `VALIDATION_FAILED` (`description`).

**Tagged members:** a tag is a link to `member:<member ID>` whose text is `@` and the name, such as `[@Amina Yusuf](member:2b7c1e4a-...)`. It opens their profile. The backend saves only the ID, and looks up the name each time:

- A signed-out visitor or a guest gets `@Amina Yusuf` without a link, and so does a member when either has blocked the other.
- A deleted account becomes `Former member`.
- `GET /v1/organiser/events/{id}` keeps every link, so editing doesn't lose a tag.

Nobody is notified when they're tagged. Session descriptions are always plain text.

**Reading the `events` table directly:** `description` has tags without names, as `[@](member:<member ID>)`. Get the names, and whether to link each one, from the `event_tagged_members` function.

### Managing meetups

All of these are Live once `20261229120000_organiser_events.sql` is deployed. Every one needs an organiser's **Token**: a guest gets `UNAUTHORIZED` and any other member `FORBIDDEN`. An organiser manages the meetups they're picked for. Another organiser's meetup is `NOT_FOUND`. A meetup with no organisers left on the team can be managed by any organiser.

| Method and path | Request | Response | Errors |
| --- | --- | --- | --- |
| `GET /v1/organiser/team` | none | `{ "items": [ MemberSummary ] }`, the members who can be picked as organisers | |
| `GET /v1/organiser/venues` | none | `{ "items": [ Venue ] }` | |
| `GET /v1/organiser/events` | none | `{ "items": [ ManagedEvent ] }`, latest date first, drafts included, up to 200 | |
| `POST /v1/organiser/events` | `EventForm` | `201` with the new `ManagedEvent`, a `DRAFT` | `VALIDATION_FAILED` |
| `GET /v1/organiser/events/{id}` | none | `ManagedEvent` | `NOT_FOUND` |
| `PUT /v1/organiser/events/{id}` | `EventForm` | Updated `ManagedEvent` | `VALIDATION_FAILED`, `CONFLICT` (cancelled or ended) |
| `DELETE /v1/organiser/events/{id}` | none | `204` | `CONFLICT` (someone is going or waitlisted; cancel it instead) |
| `POST /v1/organiser/events/{id}/publish` | none | `ManagedEvent`, now `SCHEDULED` | `CONFLICT` (already published), `VALIDATION_FAILED` (`startsAt` has passed) |
| `POST /v1/organiser/events/{id}/cancel` | none | `ManagedEvent`, now `CANCELLED`. Members who are going or waitlisted are told. | `CONFLICT` (a draft, already cancelled, or ended) |
| `POST /v1/organiser/events/{id}/announce` | none | `{ "event": ManagedEvent, "notifiedCount": 42 }` | `CONFLICT` (not published, already started, or already announced) |
| `GET /v1/organiser/events/{id}/updates` | none | `{ "items": [ Update ], "audienceCount": 42 }`, newest first, with how many people the next one goes to | `NOT_FOUND` |
| `POST /v1/organiser/events/{id}/updates` | `{ "text": "We moved to Hall B" }`, up to 500 characters, with an `Idempotency-Key` header | `201` with `{ "update": Update, "notifiedCount": 42 }`. The same key again returns the same update and tells nobody twice. | `VALIDATION_FAILED` (`text`), `FORBIDDEN` (not one of the meetup's own organisers), `CONFLICT` (a draft, cancelled or ended) |
| `GET /v1/organiser/events/{id}/sessions` | none | `{ "items": [ Session ] }`, the whole agenda in order, for a draft too | `NOT_FOUND` |
| `POST /v1/organiser/events/{id}/sessions` | `SessionForm`, with an `Idempotency-Key` header | `201` with the whole agenda | `VALIDATION_FAILED`, `FORBIDDEN` (not one of the meetup's own organisers), `CONFLICT` (cancelled or ended) |
| `PUT /v1/organiser/events/{id}/sessions/{sessionId}` | `SessionForm` | The whole agenda | The same, and `NOT_FOUND` |
| `DELETE /v1/organiser/events/{id}/sessions/{sessionId}` | none | The whole agenda | `FORBIDDEN`, `CONFLICT`, `NOT_FOUND` |
| `POST /v1/organiser/events/{id}/sessions/{sessionId}/place` | `{ "before": "ses_1" }` or `{ "after": "ses_1" }`, naming the session next to it | The whole agenda, with the two swapped. Sending it again changes nothing. | `FORBIDDEN`, `CONFLICT` (not next to each other any more, or the earlier one has started), `NOT_FOUND` |
| `POST /v1/organiser/events/{id}/breaks` | `BreakForm`, with an `Idempotency-Key` header | `201` with the whole agenda | `VALIDATION_FAILED` (`title`, `minutes`), `FORBIDDEN`, `CONFLICT` (cancelled or ended, or what follows has started), `NOT_FOUND` |
| `PUT /v1/organiser/events/{id}/breaks/{breakId}` | `BreakForm`; `after` is ignored | The whole agenda | The same; `CONFLICT` also once the break is over |
| `DELETE /v1/organiser/events/{id}/breaks/{breakId}` | none | The whole agenda | `FORBIDDEN`, `CONFLICT`, `NOT_FOUND` |
| `PUT /v1/organiser/events/{id}/sessions/{sessionId}/times` | `{ "startsAt", "endsAt", "previousStartsAt", "previousEndsAt", "moveLater", "preview" }`, for a session or a break. The previous times are the ones the organiser was looking at. `moveLater` defaults to `true` and moves everything after it by as much as its end moves. The start of what an organiser started can't change; what is only on by its planned time can still start later | The whole agenda. With `"preview": true` nothing is saved, and it returns `{ "endsAt", "items": [{ "id", "startsAt", "endsAt" }] }` | `VALIDATION_FAILED` (`startsAt`, `endsAt`, `overlap`), `FORBIDDEN`, `CONFLICT` (the previous times are no longer the saved ones, it's over, or the meetup is), `NOT_FOUND` |
| `PUT /v1/organiser/events/{id}/on-now` | `{ "sessionId": "ses_01", "moveTimes": true, "preview": false }`, a session or a break. With `moveTimes` it starts now and everything after it moves along; both default to `false` | The whole agenda, with each item's `stage`. With `"preview": true`, the new times as above | `VALIDATION_FAILED` (`sessionId`), `FORBIDDEN`, `CONFLICT` (a draft, not the day yet, cancelled or ended), `NOT_FOUND` |
| `DELETE /v1/organiser/events/{id}/on-now` | none | The whole agenda, back on its planned times | The same |
| `POST /v1/organiser/events/{id}/on-now/alert` | `{ "alertId", "addMinutes" }`, answering a `TIME_ALERT` with its target's `alertId`. `addMinutes` is 5 or 10, counted from the planned end; leave it out to start the next one | The whole agenda | `VALIDATION_FAILED` (`alertId`, `addMinutes`), `FORBIDDEN`, `CONFLICT` (someone answered first, or the times changed since), `NOT_FOUND` |
| `PUT /v1/organiser/events/{id}/poster` | The image itself, JPEG, PNG or WebP, up to 2 MB | `ManagedEvent` with its new `coverImageUrl` | `VALIDATION_FAILED` (`poster`) |
| `DELETE /v1/organiser/events/{id}/poster` | none | `ManagedEvent` with no poster | |

`ManagedEvent` is an `Event` with three more fields: `createdByMe`, `announcedAt` (`null` until it's announced), and `canRun`. `canRun` is `true` when the caller is listed as one of the meetup's organisers, and only they can send updates or change the agenda. An organiser managing a meetup that lists none gets `false` until they save it, which adds them.

`EventForm`:

```json
{
  "title": "Compose night",
  "description": "An evening of **Compose**.",
  "descriptionFormat": "MARKDOWN",
  "chapterId": "chp_nairobi",
  "startsAt": "2027-02-20T06:00:00Z",
  "endsAt": "2027-02-20T10:00:00Z",
  "doorsOpenAt": null,
  "locationType": "IN_PERSON",
  "venueId": "ven_westlands",
  "newVenue": null,
  "joinUrl": null,
  "wifi": { "network": "Android254 Guest", "password": "compose2027" },
  "capacity": 120,
  "topicIds": ["top_compose"],
  "organiserIds": ["mem_07"],
  "copiedFromEventId": null
}
```

- **Description:** up to 5,000 characters, counting the formatting symbols. Without `descriptionFormat`, the meetup keeps the format it has, or that of the meetup it's copied from, and a new one is `PLAIN`. See [Formatted descriptions](#formatted-descriptions).
- **Place:** an `IN_PERSON` meetup has a `venueId`, or a `newVenue` (`{ "name", "address", "directions", "mapUrl" }`, the last two optional). An `ONLINE` one has an `https` `joinUrl`.
- **Wi-Fi:** `wifi` is for this meetup only and never changes the venue. `network` is up to 32 characters and `password` up to 63, and one can't be sent without the other. Two empty strings go back to the venue's own Wi-Fi. Without `wifi`, the meetup keeps what it has while it stays at the same venue. An `ONLINE` meetup has none.
- **Times:** `startsAt` can't be in the past, and `endsAt` comes after it. `doorsOpenAt` is `startsAt` when `null`.
- **Capacity:** `null` means no limit. It can't go below the number of people going, and raising it fills the new seats from the waitlist.
- **Topics:** up to 10, from `GET /v1/topics`.
- **Organisers:** members of the team. The creator and the member saving are always kept.
- **Copying:** the app fills the form from another meetup and sends `copiedFromEventId`. The backend copies that meetup's poster. RSVPs and sessions aren't copied.
- `field` in `VALIDATION_FAILED` names the bad field. For a new venue it is `venueName`, `venueAddress` or `venueMapUrl`. For the Wi-Fi it is `wifiNetwork` or `wifiPassword`.
- **Moving a meetup:** when `startsAt` changes, its sessions move by the same amount.

`SessionForm`:

```json
{
  "title": "Testing shared Kotlin code",
  "description": "What breaks, and how to catch it.",
  "format": "PANEL",
  "startsAt": "2027-02-20T07:00:00Z",
  "endsAt": "2027-02-20T07:45:00Z",
  "room": "Hall A",
  "speakers": [{ "speakerId": "spk_1" }, { "memberId": "mem_07" }, { "name": "Jane Doe" }]
}
```

- `format` is `TALK`, `PANEL`, `WORKSHOP` or `LIGHTNING`. `description` may be empty and `room` may be `null`.
- **Times:** a session starts once doors are open and ends by the meetup's `endsAt`. Two can't be on at once: that is `VALIDATION_FAILED` with the field `overlap`, and the message names the other one.
- **Speakers:** up to 10, in order. Each is a speaker already listed (`speakerId`), a member (`memberId`), or anyone else by `name`, up to 80 characters, with an optional `headline`.

`BreakForm` is `{ "title": "Tea break", "minutes": 15, "after": "ses_1" }`. A break is a `Session` whose `format` is `BREAK`, and `sessionCount` leaves it out.

- `minutes` is 5 to 180. `after` is what the break follows. Without it, the break comes first.
- **What comes later:** adding or lengthening a break uses up the gap after it, then moves everything later by the rest. Shortening or removing one moves everything later forward, never to before now. When the last item no longer fits, the meetup's `endsAt` moves to its end.
- A break is moved with the same `place` endpoint as a session.

### Calendar feed

`GET /v1/calendar/meetups.ics` is **Public**. It is an iCalendar file with every published meetup, including new and changed ones. A cancelled meetup stays in it, marked as cancelled. Drafts aren't in it. An organiser adds its address to their calendar app once, and the calendar app decides how often it reads it again. Formatted descriptions are sent as plain text, without the symbols.

---

## Attendance

Covers `RsvpRepository` and `CheckInRepository` (R8, R11). Models: `Rsvp`, `RsvpStatus`, `Ticket`, `EntryType`, `CheckInResult`, `CheckInSummary`.

### Endpoints

| Method and path | Request | Response | Errors | Repository | Status |
| --- | --- | --- | --- | --- | --- |
| `GET /v1/events/{eventId}/rsvp` | **Token.** none | `Rsvp` (`status` `NOT_RESPONDED` when the member has not RSVP'd) | `NOT_FOUND` (event), `UNAUTHORIZED` | `RsvpRepository.observeRsvp(eventId)` | Live |
| `POST /v1/events/{eventId}/rsvp` | **Token.** none | `Rsvp` (`GOING` or `WAITLISTED`) | `NOT_FOUND`, `CONFLICT` (already RSVP'd), `VALIDATION_FAILED` (event cancelled) **Open:** whether a cancelled event uses `VALIDATION_FAILED` or its own code. | `RsvpRepository.rsvp(eventId)` | Live |
| `DELETE /v1/events/{eventId}/rsvp` | **Token.** none | `Rsvp` (`status` `CANCELLED`) | `NOT_FOUND` | `RsvpRepository.cancelRsvp(eventId)` | Live |
| `GET /v1/events/{eventId}/ticket` | **Token.** none | `Ticket` | `NOT_FOUND` (no ticket yet, or an `ONLINE` event), `UNAUTHORIZED` | `RsvpRepository.observeTicket(eventId)` | Live |
| `POST /v1/events/{eventId}/check-ins` | **Token.** `{ "type": "QR_PAYLOAD", "value": "..." }` or `{ "type": "SHORT_CODE", "value": "AB12CD" }` | `CheckInResult` | `NOT_FOUND` (event), `FORBIDDEN` (not an organiser), `VALIDATION_FAILED` (malformed code), `CONFLICT` (an `ONLINE` event has no door check-in) | `CheckInRepository.checkIn(eventId, qrPayloadOrCode)` | Live |
| `POST /v1/events/{eventId}/check-ins/undo` | **Token.** none | `CheckInResult` (the check-in that was undone) | `CONFLICT` (nothing to undo), `FORBIDDEN`, `NOT_FOUND` (event) | `CheckInRepository.undoLastCheckIn(eventId)` | Live |
| `GET /v1/events/{eventId}/check-in-summary` | **Token.** none | `CheckInSummary` | `NOT_FOUND`, `FORBIDDEN` | `CheckInRepository.observeSummary(eventId)` | Live |
| `GET /v1/events/{eventId}/check-ins/recent?cursor=&limit=` | **Token.** none | Paginated `CheckInResult`; ordered by newest first | `NOT_FOUND`, `FORBIDDEN` | `CheckInRepository.observeRecentCheckIns(eventId)` | Live |

All four check-in endpoints return `FORBIDDEN` when the caller isn't an organiser.

A check-in that is not on the list, or is already checked in, returns `200` with the matching `CheckInResult` case. It is not an error.

**Decided:** `FORBIDDEN` (`403`, not an organiser) maps to `DomainError.Forbidden`. Undo with nothing to undo is `CONFLICT` (`409`), which maps to `DomainError.Conflict`.

**Decided:** `check-ins/recent` returns `CHECKED_IN` items only.

**Decided (2026-12-20):** organisers are always `GOING`, on every event, in person or online. Status: Pending. The backend gives organisers a ticket for an in-person event, but not the rest yet.
- `GET /v1/events/{eventId}/rsvp` returns `GOING` for an organiser without a `POST`, and an in-person event gives them a `Ticket`. The app shows organisers "You're organising" with no RSVP or cancel buttons, and shows their ticket on Home only.
- Organisers don't take up seats: `goingCount` and the seats left against `capacity` count attendees only. A 50-seat event holds 50 attendees plus the organisers.
- An `ONLINE` event has no attendee limit (`capacity` is `null`), no ticket and no door check-in. RSVP adds it to the member's calendar, as for an in-person event.

**Open:** what `DELETE /v1/events/{eventId}/rsvp` does for an organiser. The app doesn't offer it to organisers.

**Known issue:** the organiser role is profile-wide (one `organisers` table), so an organiser is `GOING` and can check people in at every chapter's events. That is fine while there is one chapter; revisit it before a second chapter is added.

**Decided:** `Rsvp.updatedAt` is always non-null. For `NOT_RESPONDED` (no RSVP yet), the backend sends the event's creation time. The app models no state as `null`.

### Models

`Rsvp`:

```json
{
  "eventId": "evt_2701",
  "status": { "type": "WAITLISTED", "position": 3 },
  "updatedAt": "2027-01-10T09:12:00Z"
}
```

`RsvpStatus` cases: `{ "type": "NOT_RESPONDED" }`, `{ "type": "GOING" }`, `{ "type": "WAITLISTED", "position": 3 }`, `{ "type": "CANCELLED" }`.

`Ticket`:

```json
{
  "id": "tkt_9981",
  "eventId": "evt_2701",
  "attendeeName": "Zawadi Otieno",
  "entryType": "GENERAL",
  "hall": "Hall A",
  "floor": "2",
  "qrPayload": "A254:tkt_9981-AB12CD",
  "shortCode": "AB12CD",
  "checkedInAt": "2027-01-23T06:41:00Z"
}
```

`hall` and `floor` are `null` when the venue has no hall or floor. `checkedInAt` is `null` until the holder is checked in, and again after an undo.

The app caches the ticket so it stays visible offline. The ticket shows `shortCode` printed on it. `NOT_FOUND` means "no ticket yet", not an error.

`shortCode` is exactly six uppercase letters or digits (`[A-Z0-9]{6}`). The app rejects anything else.

`EntryType`: `GENERAL`, `SPEAKER`, `ORGANISER`, `SPONSOR`, `VOLUNTEER`.

`CheckInResult` cases:

```json
{ "type": "CHECKED_IN", "attendeeName": "Zawadi Otieno", "attendeeAvatarUrl": "https://avatars.githubusercontent.com/u/1234567", "entryType": "GENERAL", "at": "2027-01-22T14:30:00Z" }
```

```json
{ "type": "ALREADY_CHECKED_IN", "attendeeName": "Zawadi Otieno", "attendeeAvatarUrl": null, "firstCheckedInAt": "2027-01-22T14:30:00Z" }
```

```json
{ "type": "NOT_ON_LIST", "scannedCode": "AB12CD" }
```

`attendeeAvatarUrl` is on `CHECKED_IN` and `ALREADY_CHECKED_IN` only, and is `null` when the member has no picture. The result sheet shows the picture, or the initials when it is `null`.

`CheckInSummary`:

```json
{
  "eventId": "evt_2701",
  "checkedIn": 62,
  "capacity": 100
}
```

`capacity` is nullable: `null` means no limit, as for `Event.capacity`.

`stillToArrive` is not sent. The app computes it as `capacity - checkedIn`, never below 0. When `capacity` is `null`, the app doesn't compute it.

### Ratings and feedback

Every endpoint needs a member's **Token**. These are Live once `20261229200000_ratings.sql` is deployed.

| Method and path | Request | Response | Errors |
| --- | --- | --- | --- |
| `GET /v1/me/meetup-to-rate` | none | `{ "meetup": MyRatings }`, or `{ "meetup": null }` | `UNAUTHORIZED` |
| `GET /v1/events/{eventId}/rating` | none | `MyRatings` | `NOT_FOUND`, `UNAUTHORIZED` |
| `PUT /v1/events/{eventId}/rating` | `SaveRatings` | `MyRatings` | `VALIDATION_FAILED` (`stars`, `comment`, `firstMeetup` or `sessions`), `CONFLICT` (not ended, closed or cancelled), `FORBIDDEN` (didn't come, organises it, or rated their own talk), `NOT_FOUND` |
| `GET /v1/events/{eventId}/feedback` | none | `Feedback` | `FORBIDDEN` (not one of the meetup's organisers), `NOT_FOUND` |
| `GET /v1/sessions/{sessionId}/feedback` | none | `Feedback` | `FORBIDDEN` (not the talk's speaker or the meetup's organiser), `NOT_FOUND` |
| `PUT /v1/sessions/{sessionId}/feedback/comments/{commentId}` | `{ "status": "APPROVED" }` or `{ "status": "HIDDEN" }` | `Feedback` | `VALIDATION_FAILED` (`status`), `NOT_FOUND` (also for anyone but the meetup's organisers) |

- **Who can rate:** members who were checked in. When nobody was, members who RSVP'd as going, which is always the case online.
- **When:** from the meetup's `endsAt` until the end of Friday in Nairobi, or of the next Friday when that one is under three days away. Ratings can be changed in that time.
- **Saving:** `PUT` saves the whole form and replaces what was there, so anything left out is taken back. If any part is refused, nothing is saved.
- **Comments:** up to 600 characters, trimmed. A blank one is stored as `null`. A talk's comment needs stars. The meetup's doesn't.
- **What to rate:** `meetup-to-rate` is the latest meetup the member can rate and hasn't sent anything for.
- **No names:** nothing in `Feedback` says who rated. `ready` is `false`, and everything else is `null` or empty, until 5 people have given stars.
- **Screening:** a speaker sees only the talk comments an organiser approved. A changed comment gets a new ID and is screened again. Comments on the meetup itself go to its organisers only, so they aren't screened.

`SaveRatings` (every field is optional):

```json
{
  "stars": 4,
  "comment": "More chairs",
  "firstMeetup": false,
  "sessions": [
    { "sessionId": "ses_01", "stars": 5, "comment": null }
  ]
}
```

`MyRatings` (`sessions` leaves out breaks and the member's own talks; `rating.stars` can be `null` for the meetup):

```json
{
  "eventId": "evt_2701",
  "eventTitle": "January Android254 & Kotlin Meetup",
  "eventStartsAt": "2027-01-24T06:30:00Z",
  "canRate": true,
  "closesAt": "2027-01-29T21:00:00Z",
  "rating": { "stars": 4, "comment": "More chairs", "firstMeetup": false },
  "sessions": [
    {
      "sessionId": "ses_01",
      "title": "Compose previews that earn their place",
      "startsAt": "2027-01-24T06:45:00Z",
      "speakerNames": ["Njeri Wambui"],
      "rating": null
    }
  ]
}
```

`Feedback` (`firstMeetupCount` is `null` for a talk; `distribution` always has all five, highest first; a comment's `status` is `PENDING`, `APPROVED` or `HIDDEN` for an organiser reading a talk's feedback, and `null` otherwise):

```json
{
  "ready": true,
  "average": 4.6,
  "ratingCount": 58,
  "attendedCount": 131,
  "firstMeetupCount": null,
  "distribution": [
    { "stars": 5, "count": 40 },
    { "stars": 4, "count": 13 },
    { "stars": 3, "count": 4 },
    { "stars": 2, "count": 1 },
    { "stars": 1, "count": 0 }
  ],
  "comments": [
    { "id": "0b0f7c1e-5a0e-4b53-9a55-0f6a2c1d9e11", "text": "The foldable demo made it click.", "status": null }
  ]
}
```

---

## Community

Covers `JobRepository`, `ConnectionRepository` and `ConnectionRequestRepository` (R9, R11). Models: `Job`, `JobResponsibility`, `JobPlacement`, `SalaryRange`, `Connection`, `ConnectionState`, `ConnectionRequest`, `JobFilters`.

Replies that return a `Connection` nest the full `Member` (the shape in People and topics → Models), so the app can store the member for offline profile reads. Requests stay ID-only.

### Jobs

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `GET /v1/jobs?q=&workMode=&employmentType=&topic=&featuredOnly=&cursor=&limit=` | **Public.** Query. `workMode`, `employmentType` and `topic` may repeat. | Paginated `Job`, plus `totalCount` (the number of jobs matching the search and filters, across all pages); ordered by Featured first, then newest `postedAt` first | `VALIDATION_FAILED` (`field` `workMode`, `employmentType` or `topic`) | `JobRepository.observeJobs(query, filters)`, `observeJobCount(query, filters)`, `refresh()` |
| `GET /v1/jobs/{id}` | **Public.** none | `Job` | `NOT_FOUND` | `JobRepository.observeJob(id)` |
| `GET /v1/me/saved-jobs` | **Token.** none | `{ "items": [ "job_12" ] }` (job IDs); unordered | `UNAUTHORIZED` | `JobRepository.observeSavedJobIds()` |
| `PUT /v1/me/saved-jobs/{id}` | **Token.** none | `204` | `NOT_FOUND` | `JobRepository.setSaved(id, true)` |
| `DELETE /v1/me/saved-jobs/{id}` | **Token.** none | `204` | `NOT_FOUND` | `JobRepository.setSaved(id, false)` |

`JobFilters` in the query: `workMode` takes `ONSITE`, `REMOTE` or `HYBRID`. `employmentType` takes `FULL_TIME`, `PART_TIME`, `CONTRACT` or `INTERNSHIP`. `featuredOnly=true` returns only featured jobs.

The backend accepts the `employmentType` query parameter, returns `totalCount` on `GET /v1/jobs`, and returns every `Job` field, including `employmentType`, `seniority`, `responsibilities` and `companyAbout`.

A `Job` with `placement` `FEATURED` requires `salaryRange` and a sponsor. The backend rejects a featured job without either, as `VALIDATION_FAILED`, and the app rejects it too.

### Connections

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `GET /v1/me/connections?cursor=&limit=` | **Token.** none | Paginated `Connection`; ordered by newest `connectedAt` first | `UNAUTHORIZED` | `ConnectionRepository.observeConnections()` |
| `GET /v1/me/connections/{memberId}` | **Token.** none | `ConnectionState` | `NOT_FOUND` (member) | `ConnectionRepository.observeConnectionState(memberId)` |
| `POST /v1/me/connections` | **Token.** `{ "qrPayload": "..." }` | `201` with `Connection` | `NOT_FOUND` (not a member code), `VALIDATION_FAILED` (malformed payload or own code), `CONFLICT` (already connected) | `ConnectionRepository.connectByCode(qrPayload)` |
| `GET /v1/me/connection-requests` | **Token.** none | `{ "received": [ ConnectionRequest ], "sentCount" }`. `received` is pending requests only, newest `sentAt` first. `sentCount` counts the viewer's pending and ignored sent requests. | `UNAUTHORIZED` | `ConnectionRequestRepository.observeRequests()`, `refresh()` |
| `POST /v1/me/connection-requests/{memberId}` | **Token.** `{ "note": "..." }`, or `{ "note": null }`; `note` is at most 200 characters, and a blank one is stored as `null`. Sent with an `Idempotency-Key`. | `201` with `ConnectionState`: `REQUEST_SENT`, or `CONNECTED` when the recipient already had a pending or ignored request to the viewer (the two connect and the request is gone) | `NOT_FOUND` (member, or blocked either way), `VALIDATION_FAILED` (own ID, or a note over 200 characters), `CONFLICT` (already connected or already requested), `UNAUTHORIZED` | `ConnectionRequestRepository.send(memberId, note)` |
| `DELETE /v1/me/connection-requests/{memberId}` | **Token.** none | `204`. Withdraws a pending or ignored request sent by the viewer, and deletes its unread `CONNECTION_REQUEST` notification. | `NOT_FOUND` (no such request), `UNAUTHORIZED` | `ConnectionRequestRepository.withdraw(memberId)` |
| `POST /v1/me/connection-requests/{memberId}/accept` | **Token.** none | `201` with `Connection`. Connects the viewer and the requester, and removes the request. Works on a pending or ignored request. | `NOT_FOUND` (no such request), `UNAUTHORIZED` | `ConnectionRequestRepository.accept(memberId)` |
| `POST /v1/me/connection-requests/{memberId}/ignore` | **Token.** none | `204`. Moves a pending request to `IGNORED`: it leaves the viewer's list, and the requester still sees `REQUEST_SENT`. | `NOT_FOUND` (no pending request), `UNAUTHORIZED` | `ConnectionRequestRepository.ignore(memberId)` |
| `POST /v1/me/connection-requests/{memberId}/restore` | **Token.** none | `204`. Undoes an ignore: the request is pending again. | `NOT_FOUND` (no ignored request), `UNAUTHORIZED` | `ConnectionRequestRepository.restore(memberId)` |
| `GET /v1/me/network` | **Token.** none | `Network`: `{ "connectionCount", "sharedTopicCount", "members": [ { "member": MemberSummary, "sharedTopics" } ], "links": [ { "a", "b" } ] }`; `members` ordered by `sharedTopics`, most first | `UNAUTHORIZED` | `ConnectionRepository.observeNetwork()` |
| `DELETE /v1/me/connections/{memberId}` | **Token.** none | `204` | `NOT_FOUND` | `ConnectionRepository.removeConnection(memberId)` |
| `GET /v1/me/connection-code` | **Token.** none | `{ "qrPayload": "..." }` | `UNAUTHORIZED` | `ConnectionRepository.observeMyCode()`. The `qrPayload` is `kke254:member:<code>`, where `<code>` is a random token the server issues; `reset` replaces it. |
| `POST /v1/me/connection-code/reset` | **Token.** none | `{ "qrPayload": "..." }` (new code; the old one stops working) | `UNAUTHORIZED` | `ConnectionRepository.resetMyCode()` |

**Open:** `connectByCode` with a sponsor booth code is not part of this endpoint. Sponsor booth sharing is a planned area.

There are two ways to connect. On a member's profile, Connect sends a connection request, which the recipient accepts, ignores or lets stand; if the recipient already asked the viewer, it connects at once. A Quick connect scan (`POST /v1/me/connections`) connects at once and deletes any request between the two members. A request's note is shown only to its recipient.

### Models

`Job`:

```json
{
  "id": "job_12",
  "title": "Android engineer",
  "company": "Kasha Health",
  "companyLogoUrl": null,
  "location": "Nairobi",
  "workMode": "HYBRID",
  "placement": { "type": "FEATURED", "sponsor": { "id": "spn_kasha", "name": "Kasha Health", "logoUrl": "https://cdn.example.com/kasha.png", "websiteUrl": null, "description": null } },
  "salaryRange": {
    "min": { "amountCents": 15000000, "currency": "KES" },
    "max": { "amountCents": 25000000, "currency": "KES" }
  },
  "status": "OPEN",
  "postedAt": "2027-01-05T08:00:00Z",
  "closesAt": null,
  "applyUrl": "https://kasha.example.com/careers/android",
  "description": "Build the Kasha patient app in Compose.",
  "topicIds": ["top_compose"],
  "employmentType": "FULL_TIME",
  "seniority": "SENIOR",
  "responsibilities": [
    { "title": "Own the Android app", "detail": "Ship the patient app in Compose." },
    { "title": "Review pull requests", "detail": null }
  ],
  "companyAbout": "Kasha Health builds software for clinics."
}
```

`Job.workMode`: `ONSITE`, `REMOTE`, `HYBRID`. `Job.status`: `OPEN`, `CLOSED`. `Job.employmentType`: `FULL_TIME`, `PART_TIME`, `CONTRACT`, `INTERNSHIP`. `Job.seniority`: `JUNIOR`, `MID`, `SENIOR`, `LEAD`, or `null`. `responsibilities` is an empty list when none were given; `detail` and `companyAbout` are `null` when not provided.

`JobPlacement` cases: `{ "type": "STANDARD" }`, `{ "type": "FEATURED", "sponsor": Sponsor }`. `sponsor` uses the `Sponsor` model from Meetups.

`salaryRange` is `null` when not provided. A featured job always has one. `min` is less than or equal to `max`.

`Connection` and `ConnectionState`:

```json
{
  "member": {
    "id": "mem_07",
    "displayName": "Wanjiru Kamau",
    "githubHandle": "wanjiru",
    "avatarUrl": null,
    "headline": "Android engineer",
    "bio": null,
    "homeChapterId": "chp_nairobi",
    "followedChapterIds": ["chp_nairobi"],
    "topicIds": ["top_compose"],
    "links": [],
    "openToWork": false,
    "joinedOn": "2026-05-02"
  },
  "connectedAt": "2027-01-22T16:05:00Z"
}
```

`ConnectionRequest` and the list reply:

```json
{
  "received": [
    {
      "member": {
        "id": "mem_11",
        "displayName": "Amina Otieno",
        "githubHandle": "amina",
        "avatarUrl": null,
        "headline": "Kotlin developer",
        "bio": null,
        "homeChapterId": "chp_nairobi",
        "followedChapterIds": ["chp_nairobi"],
        "topicIds": ["top_compose", "top_ktor"],
        "links": [],
        "openToWork": true,
        "joinedOn": "2026-08-14"
      },
      "note": "Saw your Ktor talk. Would love to compare notes.",
      "sentAt": "2027-01-20T09:30:00Z",
      "sharedTopics": ["Compose", "Ktor"]
    }
  ],
  "sentCount": 2
}
```

`ConnectionRequest.note` is `null` when none was given. `sharedTopics` holds the names of the topics both members follow, in name order.

`ConnectionState` cases: `{ "type": "NOT_CONNECTED" }`, `{ "type": "CONNECTED", "since": "2027-01-22T16:05:00Z" }`, `{ "type": "REQUEST_SENT", "sentAt": "2027-01-20T09:30:00Z" }` (the viewer asked the member, and the request is pending or ignored), `{ "type": "REQUEST_RECEIVED", "request": ConnectionRequest }` (the member asked the viewer, and the request is pending). The app treats a `type` it doesn't know as `NOT_CONNECTED`, so the backend can add states without breaking older versions.

---

## Talks and notifications

Covers `TalkSubmissionRepository` and `NotificationRepository` (R9, R11). Models: `TalkSubmission`, `TalkSubmissionStatus`, `PanelInvite`, `PanelInvitation`, `Notification`, `NotificationTarget`.

Every `PanelInvite` (in `panelists` of a `TalkSubmission` reply, and in the invite panelist reply) nests the full `Member`, as in Community → Connections. `PanelInvitation` nests `MemberSummary` (`id`, `displayName`, `githubHandle`, `avatarUrl`) for `invitedBy` and each speaker. Requests stay ID-only.

### Talk submissions

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `GET /v1/me/talk-months` | **Token.** none | `{ "items": ["2027-01", "2027-02"] }`; the next 12 months in Nairobi without the closed ones, earliest first | `UNAUTHORIZED` | `TalkSubmissionRepository.openMonths()` |
| `GET /v1/me/talk-submissions?cursor=&limit=` | **Token.** none | Paginated `TalkSubmission`; ordered by most recently changed first | `UNAUTHORIZED` | `TalkSubmissionRepository.observeMySubmissions()` |
| `GET /v1/me/talk-submissions/{id}` | **Token.** none | `TalkSubmission` | `NOT_FOUND` | `TalkSubmissionRepository.observeSubmission(id)` |
| `PUT /v1/me/talk-submissions/{id}` | **Token.** `TalkSubmission` (status `DRAFT`, or `SUBMITTED` to edit a submitted talk) | `TalkSubmission` | `VALIDATION_FAILED` (`field` names the bad field; for a `SUBMITTED` talk every submit field is checked), `CONFLICT` (already submitted, so not a draft, or already decided), `NOT_FOUND` | `TalkSubmissionRepository.saveDraft(submission)`. The app issues the ID. The backend stores the ID the app sends on the first `PUT`, and returns `NOT_FOUND` when it belongs to another member. `PUT` ignores `panelists` (#171): panelists change only through `POST …/panelists` and `DELETE …/panelists/me`. |
| `DELETE /v1/me/talk-submissions/{id}` | **Token.** none | `204`. Its topics and panel invites go with it | `NOT_FOUND`, `CONFLICT` (the talk is `ACCEPTED`) | `TalkSubmissionRepository.delete(id)`. `NOT_FOUND` counts as deleted, for a draft that was never sent |
| `POST /v1/me/talk-submissions/{id}/submit` | **Token.** none | `TalkSubmission` (status `SUBMITTED`) | `VALIDATION_FAILED` (`field` is the first missing field), `NOT_FOUND`, `CONFLICT` (already submitted) | `TalkSubmissionRepository.submit(id)` |
| `POST /v1/me/talk-submissions/{id}/panelists` | **Token.** `{ "memberId": "mem_07", "role": "PANELIST" }`; `role` is `MODERATOR` or `PANELIST` | `201` with `PanelInvite` | `VALIDATION_FAILED` (not a panel, or member not found), `NOT_FOUND`, `CONFLICT` (already invited) | `TalkSubmissionRepository.invitePanelist(id, memberId, role)` |
| `DELETE /v1/me/talk-submissions/{id}/panelists/me` | **Token.** none | `204` | `NOT_FOUND` | `TalkSubmissionRepository.leavePanel(id)` |
| `GET /v1/me/panel-invites/{submissionId}` | **Token.** none | `PanelInvitation` for the viewer's own invite (see Models) | `NOT_FOUND` (viewer is not invited) | `TalkSubmissionRepository.observeInvitation(submissionId)` |
| `POST /v1/me/panel-invites/{submissionId}/response` | **Token.** `{ "accept": true }` | Updated `PanelInvitation`, with `myStatus` `ACCEPTED` or `DECLINED` | `NOT_FOUND` (viewer is not invited), `CONFLICT` (invite expired or already answered) | `TalkSubmissionRepository.respondToInvite(submissionId, accept)` |

On `submit`, `field` uses the same JSON names as the model: `title`, `abstract`, `outline`, `level`, `topicIds`, `panelists`. The app checks these before calling, so a `VALIDATION_FAILED` here is a backend check of the same rules.

`TalkSubmissionStatus.ACCEPTED` and `DECLINED` are set by the organisers' side. They arrive only in `GET` responses and in notifications; no app endpoint sets them.

### Notifications

All three are Live.

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `GET /v1/me/notifications?cursor=&limit=` | **Token.** none; `limit` is at most 50 | Paginated `Notification`; ordered by newest first | `UNAUTHORIZED`, `VALIDATION_FAILED` (`limit` or `cursor`) | `NotificationRepository.observeNotifications()`, `refresh()` |
| `POST /v1/me/notifications/{id}/read` | **Token.** none | `204`, also when it's already read | `NOT_FOUND`, also for another member's notification | `NotificationRepository.markRead(id)` |
| `POST /v1/me/notifications/read-all` | **Token.** none | `204` | `UNAUTHORIZED` | `NotificationRepository.markAllRead()` |

`observeUnreadCount()` is computed from the cached list. It has no endpoint.

These types are sent today. They have an `EVENT` target unless the table says otherwise. Each other type starts with the feature it belongs to.

| Type | Sent | To |
| --- | --- | --- |
| `MEETUP_REMINDER` | At 9:00 in Nairobi, 1 week, 3 days and 1 day before the event, then 1 hour before it starts. If the event moves to another day, they are sent again for the new date. | Members who are going |
| `WAITLIST_PROMOTED` | When a spot opens at an upcoming event | The member who got the spot |
| `EVENT_CANCELLED` | When an upcoming event is cancelled | Members who are going or waitlisted |
| `EVENT_ANNOUNCED` | When an organiser announces a published meetup, once per meetup | Members whose home chapter is the meetup's, or who follow it, except the organiser announcing it |
| `RSVP_RECEIVED` | When someone gets a spot by RSVPing. One a day per meetup, whose number grows and which becomes unread again. The first push waits 5 minutes and later ones an hour, to group them. Cancelling or joining the waitlist sends nothing. | The meetup's organisers, or every organiser when it lists none, except whoever RSVP'd |
| `EVENT_UPDATE` | When an organiser sends an update about their meetup. The body is the update. | Members who are going, except the organiser sending it |
| `EVENT_UPDATE` | When the first session starts: when an organiser starts it, or at its planned time. Breaks don't count. | Members who are going |
| `EVENT_UPDATE` | From a day before the meetup until it ends, when a coming session gets another room, or starts 15 minutes or more from the time people last heard. Changes are sent together after 2 quiet minutes. | Members who are going |
| `RATE_MEETUP` | Within 5 minutes of a meetup ending, once. Its target is `RATING`, which opens the rating form. | Members who were checked in and haven't rated it, except its organisers |
| `TIME_ALERT` | While an organiser's pick is on: 5 minutes before it ends, and when it ends. At the end it gets 5 more minutes, then the next one starts, though never before its own time. One per meetup, which each alert replaces and marks unread. Its target is `RUN_DAY`, which opens the agenda. The push carries no `notification`, only `data` with `title` and `body`, because the app adds the buttons. | The meetup's listed organisers |
| `SAVED_SESSION` | 5 minutes before a saved session starts, again if it moves, and when it starts, on the live times. One per member and session, which "On now" replaces. Its target is `SESSION`. | Members who saved it. For the first session's start, those who are going get the `EVENT_UPDATE` instead, unless they turned `events` off |
| `CONNECTION_REQUEST` | When a member sends a connection request. The body is the note, or a default line. Withdrawing the request deletes the notification while it is unread. | The member who received the request. Its target is the requester's profile (`MEMBER`). |

### Push and notification settings

All four are Live on staging. Production has its own Firebase project, but sends nothing until these endpoints are deployed there and its secrets are set. The Android app registers its phone (#89), and iPhone pushes come later.

| Method and path | Request | Response | Errors | Repository |
| --- | --- | --- | --- | --- |
| `POST /v1/devices` | **Token.** `{ "token": "<Firebase token>", "platform": "ANDROID" }`; `platform` is `ANDROID` or `IOS` | `200` with `{ "id": "dev_01" }` | `VALIDATION_FAILED` (`token` or `platform`) | `PushTokenRegistrar.register(token)` |
| `DELETE /v1/devices/{id}` | **Token.** none | `204` | `NOT_FOUND`, also for another member's device | `PushTokenRegistrar.unregister()` |
| `GET /v1/me/notification-settings` | **Token.** none | `NotificationSettings` | `UNAUTHORIZED` | `NotificationSettingsRepository.observeSettings()` |
| `PUT /v1/me/notification-settings` | **Token.** `NotificationSettings`, with every field | Updated `NotificationSettings` | `VALIDATION_FAILED` (`field` names the bad field) | `NotificationSettingsRepository.updateSettings(settings)` |

- **Registering:** sending the same token again returns the same `id`. A token that belonged to another member moves to the caller, so a shared phone only gets the pushes of whoever is signed in.
- **Removing:** the app calls `DELETE` before it signs out, while it still has a session. Deleting the account removes its devices. The backend deletes a token that Firebase reports as gone.
- **Settings:** they belong to the member, not the device. They only decide what is pushed, so the inbox always has everything.

Every notification in the table above is also sent as a push, unless the member turned that kind off. Both platforms go through Firebase. `title` and `body` are the inbox item's own text, and `data` holds what the app needs to open it:

```json
{
  "notification": { "title": "You're off the waitlist", "body": "<the inbox item's body>" },
  "data": {
    "notificationId": "not_01",
    "type": "WAITLIST_PROMOTED",
    "target": "{\"type\":\"EVENT\",\"id\":\"evt_2701\"}"
  }
}
```

Firebase only allows text values in `data`, so `target` is a `NotificationTarget` written as a JSON string. Tapping the push opens the target and marks `notificationId` as read. An unknown `type` or `target` is handled as in the inbox.

`NotificationSettings` follows Figma's "Settings / Notifications" screen, with only the switches whose notifications are sent today. `talks`, `mentors`, `content` and `jobs` join when their features send something. In Figma, `content` and `jobs` start off.

A reminder's push expires when its title stops being true: at midnight in Nairobi for the day reminders, and when the event starts for the 1 hour one. After that, it is only in the inbox.

**Open:** whether members can choose their reminders. Figma's settings have a "Remind me" choice of "1 day + 1 hour". Today everyone gets all four, and `meetupReminders` turns their pushes off together.

### Models

`TalkSubmission`:

```json
{
  "id": "tsb_01",
  "title": "Compose state without tears",
  "format": "FULL_SESSION",
  "abstract": "A practical tour of state hoisting.",
  "outline": "Problem, three patterns, a demo.",
  "level": "INTERMEDIATE",
  "topicIds": ["top_compose"],
  "priorSpeaking": "Two meetup talks in 2026.",
  "isFirstTimeSpeaker": false,
  "materialLinks": ["https://speakerdeck.com/example/compose-state"],
  "panelists": [],
  "ownRole": "PANELIST",
  "preferredMonth": "2027-03",
  "status": { "type": "DRAFT", "lastSavedAt": "2027-01-10T09:00:00Z" }
}
```

`TalkSubmission.format`: `LIGHTNING`, `FULL_SESSION`, `WORKSHOP`, `PANEL`. `TalkSubmission.ownRole`: `MODERATOR`, `PANELIST`, the submitter's role on a panel; `PANELIST` by default. `level`: `BEGINNER`, `INTERMEDIATE`, `ADVANCED`. `level` is `null` until the author picks one.

`TalkSubmissionStatus` cases: `{ "type": "DRAFT", "lastSavedAt": "..." }`, `{ "type": "SUBMITTED", "at": "...", "editedAt": "..." }`, `{ "type": "ACCEPTED", "submittedAt": "...", "slot": { ... } }`, `{ "type": "DECLINED", "submittedAt": "..." }`.

`editedAt` is null until a submitted talk is edited. `slot` is null until the organisers place the talk in a meetup, then `{ "eventId": "evt_05", "sessionId": "ses_12", "eventTitle": "...", "startsAt": "...", "venueName": "..." }`.

`preferredMonth` is the month the speaker would like, or `null` for any month. A new value must be one of `GET /v1/me/talk-months`, or the reply is `VALIDATION_FAILED` with `field` `preferredMonth`. `PUT` without it keeps the saved month. `submit` checks it again, because the month may have passed since.

Editing a `SUBMITTED` talk through `PUT` is allowed until it is accepted or declined. After that, the reply is `CONFLICT`.

`PanelInvite`:

```json
{
  "member": {
    "id": "mem_07",
    "displayName": "Wanjiru Kamau",
    "githubHandle": "wanjiru",
    "avatarUrl": null,
    "headline": "Android engineer",
    "bio": null,
    "homeChapterId": "chp_nairobi",
    "followedChapterIds": ["chp_nairobi"],
    "topicIds": ["top_compose"],
    "links": [],
    "openToWork": false,
    "joinedOn": "2026-05-02"
  },
  "role": "PANELIST",
  "expiresAt": "2027-01-17T09:00:00Z",
  "status": "PENDING"
}
```

`PanelInvite.status`: `PENDING`, `ACCEPTED`, `DECLINED`, `EXPIRED`. `PanelInvite.role`: `MODERATOR`, `PANELIST`. `PanelInvite.expiresAt` is an instant, set by the server when the invite is sent (7 days; see Call for Speakers rules).

`PanelInvitation` is the viewer's view of a panel they are invited to. It is the reply to `GET /v1/me/panel-invites/{submissionId}` and to `POST …/response`. `speakers` lists the submitter first, then the invitees; the submitter's entry has status `ACCEPTED`. `myStatus` and `myRole` are the viewer's own invite. `myStatus`: `PENDING`, `ACCEPTED`, `DECLINED`, `EXPIRED`. `myRole` and `speakers[].role`: `MODERATOR`, `PANELIST`.

```json
{
  "submissionId": "tsb_02",
  "title": "Panels that don't run over",
  "format": "PANEL",
  "topicIds": ["top_compose"],
  "invitedBy": {
    "id": "mem_01",
    "displayName": "Amara Otieno",
    "githubHandle": "amara",
    "avatarUrl": null
  },
  "expiresAt": "2027-01-17T09:00:00Z",
  "myStatus": "PENDING",
  "myRole": "PANELIST",
  "speakers": [
    {
      "member": { "id": "mem_01", "displayName": "Amara Otieno", "githubHandle": "amara", "avatarUrl": null },
      "role": "MODERATOR",
      "status": "ACCEPTED"
    },
    {
      "member": { "id": "mem_07", "displayName": "Wanjiru Kamau", "githubHandle": "wanjiru", "avatarUrl": null },
      "role": "PANELIST",
      "status": "PENDING"
    }
  ]
}
```

`POST /v1/me/panel-invites/tsb_02/response` takes the body below and returns the same shape with `myStatus` set to `ACCEPTED`:

```json
{ "accept": true }
```

A `409` reply (invite expired or already answered) uses the error body:

```json
{ "code": "CONFLICT", "message": "The invite has expired.", "field": null }
```

`Notification`:

```json
{
  "id": "not_01",
  "type": "TALK_ACCEPTED",
  "title": "Your talk was accepted",
  "body": "Compose state without tears is on the 22 January agenda.",
  "createdAt": "2027-01-10T10:00:00Z",
  "isRead": false,
  "target": { "type": "TALK_SUBMISSION", "id": "tsb_01" }
}
```

`Notification.type`: `TALK_ACCEPTED`, `MEETUP_REMINDER`, `MENTOR_ASSIGNED`, `RECORDING_AVAILABLE`, `TRENDING_TOPIC`, `WAITLIST_PROMOTED`, `EVENT_CANCELLED`, `EVENT_ANNOUNCED`, `EVENT_UPDATE`, `RSVP_RECEIVED`, `RATE_MEETUP`, `TIME_ALERT`, `SAVED_SESSION`, `CONNECTION_REQUEST`, `GENERAL`. The app shows a type it doesn't know as `GENERAL`, and a target it doesn't know as `NONE`, so the backend can add either without breaking older versions.

`NotificationTarget` cases: `{ "type": "EVENT", "id": "evt_2701" }`, `{ "type": "SESSION", "eventId": "evt_2701", "sessionId": "ses_01" }`, `{ "type": "TALK_SUBMISSION", "id": "tsb_01" }`, `{ "type": "JOB", "id": "job_12" }`, `{ "type": "MEMBER", "id": "mem_07" }`, `{ "type": "TOPIC", "id": "top_compose" }`, `{ "type": "RATING", "id": "evt_2701" }` (the event to rate), `{ "type": "RUN_DAY", "id": "evt_2701", "alertId": "left:1798700000:ses_01", "canStartNext": true }` (the event whose agenda opens), `{ "type": "NONE" }`.

`NotificationSettings`, all `true` until the member changes them:

```json
{
  "meetupReminders": true,
  "events": true,
  "rsvps": true,
  "savedSessions": true
}
```

`meetupReminders` controls the push for `MEETUP_REMINDER`. `events` controls `WAITLIST_PROMOTED`, `EVENT_CANCELLED`, `EVENT_ANNOUNCED`, `EVENT_UPDATE` and `RATE_MEETUP`. `rsvps` controls `RSVP_RECEIVED`, and the app only shows it to organisers. `savedSessions` controls `SAVED_SESSION`. Nothing turns off `TIME_ALERT`. A `PUT` can leave `rsvps` or `savedSessions` out, which keeps what was saved.

### Call for Speakers rules

- **Panel rule:** a panel has exactly one moderator and 2 to 4 panelists. Panelists are the active invites (`PENDING` or `ACCEPTED`), not counting the submitter. The moderator is the submitter (`ownRole`) or one invitee with role `MODERATOR`. The app checks this before `submit`; the backend checks it on `submit` and on `panelists`, and a broken rule returns `VALIDATION_FAILED` with `field` `panelists`.
- **Invite expiry:** a `PanelInvite` expires 7 days after it is sent. The server sets `expiresAt`, and the app never computes it.
- **Always open:** the call for speakers has no close date. A submitted talk can be edited until it is accepted or declined.
- **Months:** a talk can be for one of the next 12 months, starting next month. November and December are closed every year. The backend keeps the closed months in one table, so changing them needs no new version of the app or the website.
- **Takeaways:** a submission's takeaways are stored in `outline`, one per line. The app joins them with newlines, and the backend stores the string as it is.
- **Submission ID:** the app issues the ID for a new draft (see the `PUT` row above).

---

## Home

Home has no endpoints of its own. It reads the endpoints below through the domain repositories, for the member's home chapter (or the chapter picked in the switcher). **Live** means served by the Supabase Edge Functions today. **Pending** means the app reads fakes until the endpoint lands.

| Home section | Endpoint | Repository | Status |
| --- | --- | --- | --- |
| Greeting | `GET /v1/me` (`displayName`) | `MemberRepository.observeMe()` | Live |
| Chapter switcher | `GET /v1/chapters`, `GET /v1/me` (`homeChapterId`) | `ChapterRepository.observeChapters()`, `observeHomeChapter()` | Live |
| Your next meetup | `GET /v1/chapters/{chapterId}/events` (the first `SCHEDULED` event that hasn't ended) | `EventRepository.observeEvents(chapterId)` | Live |
| RSVP badge on the meetup | `GET /v1/events/{eventId}/rsvp` | `RsvpRepository.observeRsvp(eventId)` | Live |
| Going count and sessions | `Event.goingCount`, `Event.sessionCount` | (from the event) | Live, with the event |
| Opening session (Expanded width only) | `GET /v1/events/{eventId}/sessions` (the first by `startsAt`) | `EventRepository.observeSessions(eventId)` | Live |
| Trending topics | `GET /v1/chapters/{chapterId}/trending-topics` | `TopicRepository.observeTrending(chapterId)` | Live |
| Jobs shortcut meta ("48 open roles") | `GET /v1/jobs?limit=1` (`totalCount`) | `JobRepository.observeJobCount(query, filters)` | Live |
| People shortcut meta ("184 members") | none yet (see **Open:** below) | none | Pending |
| Submit a talk shortcut meta ("Open all year") | none: fixed text in the app (see Call for Speakers rules) | none | App-defined |
| Challenge card (the promo slot) | `GET /v1/challenges/current` (see Planned areas) | none yet | Pending; hidden until it lands |
| Event-day ticket card | `GET /v1/events/{eventId}/ticket` | `RsvpRepository.observeTicket(eventId)` | Live |
| Event-day now and next (sessions) | `GET /v1/events/{eventId}/sessions` | `EventRepository.observeSessions(eventId)` | Live |
| Event-day venue, Wi-Fi and host | `Event.location.venue` (including `wifi`) and `Event.sponsors` with role `HOST`, from the next meetup | (from the event) | Live, with the event |

- **Next meetup:** the app picks the first event in `startsAt` order whose `status` is `SCHEDULED` and whose `endsAt` is still ahead. A chapter with none shows the Home empty state.
- **Attendee avatars** on the featured event card have no source yet (see **Open:** on `GET /v1/events/{eventId}/attendees` under Meetups). Until that's settled, the card shows the going count without avatars.
- **Challenge card:** Figma's promo slot is a sponsored challenge: a "CHALLENGE" overline, a deadline badge ("12 days left"), a title, a body, "Presented by <sponsor>" and a "See challenge" action. It's the Home part of the planned Sponsored challenges area. Home shows nothing in that slot until `GET /v1/challenges/current` exists, and shows it only when a challenge is current.

**Open:** where "184 members" on the People shortcut comes from: either `totalCount` on `GET /v1/members` (as `GET /v1/jobs` has) or a community stats endpoint. The shortcut shows no meta line until it's settled.

---

## Planned areas

These needs come from `README.md` → Features. Each has no domain model yet, so there are no payloads. Each one's payloads are defined in its feature's first sub-issue, and this section gets a version bump when they are.

| Area | Rough endpoints | Feature (README) | Open |
| --- | --- | --- | --- |
| Live poll votes | `POST /v1/sessions/{id}/poll/votes`, `GET /v1/sessions/{id}/poll` | Event day mode (4), Events (5) | Payloads defined in that feature's first sub-issue. |
| Community content | `GET /v1/community/posts`, `POST /v1/community/posts` | Community (7) | Payloads defined in that feature's first sub-issue. |
| Sponsors directory and booth sharing | `GET /v1/sponsors`, `POST /v1/sponsor-booths/shares` | Community (7) | Payloads defined in that feature's first sub-issue. |
| Sponsored challenges | `GET /v1/challenges/current`, `POST /v1/challenges/{id}/submissions` | Home (2), Profile & settings (8) | Payloads defined in that feature's first sub-issue. |
| Mentorship | `GET /v1/me/mentorships`, `PUT /v1/me/mentoring-settings` | Profile & settings (8) | Payloads defined in that feature's first sub-issue. Sending a request is Live as `POST /v1/members/{id}/mentorship-requests` (People). |
| Privacy settings | `GET /v1/me/privacy`, `PUT /v1/me/privacy` | Profile & settings (8) | Payloads defined in that feature's first sub-issue. |
| Open to work and public profile | `PUT /v1/me/open-to-work`, `GET /v1/public/members/{id}` | Profile & settings (8) | Payloads defined in that feature's first sub-issue. |
| Job role insights | `GET /v1/jobs/{id}/insights` | Community (7) | Payloads defined in that feature's first sub-issue. |
| Sponsor impact reports | `GET /v1/events/{id}/sponsor-report` | Events (5) | Payloads defined in that feature's first sub-issue. |
| Offline check-in | `GET /v1/events/{id}/guest-list`, `POST /v1/events/{id}/check-ins/sync` | Event day mode (4) | **Open:** payloads defined in that feature's first sub-issue. Whether the guest list carries the ticket QR payloads, and how the app resolves duplicate scans made offline. |
