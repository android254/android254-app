# core/network

`core/network` is the Android254 HTTP client. It talks to the backend over Ktor, decodes the contract's JSON
conventions, and maps every outcome to a `NetworkResult`, so the data layer above it never sees a thrown HTTP error.
It's a Kotlin Multiplatform library for android, iosArm64 and iosSimulatorArm64: OkHttp on Android, Darwin on iOS.

It depends on Ktor, kotlinx-serialization, kotlinx-coroutines and kotlinx-datetime only. It has no dependency on other
`core/...` modules and no Koin, so the data layer wires it up.

## Public API

- `NetworkError` (sealed): the failure cases of a network call, one per contract error row.
- `NetworkError.Unreachable`: no response, timeout or DNS failure.
- `NetworkError.Unauthorized`: 401.
- `NetworkError.Forbidden`: 403.
- `NetworkError.NotFound`: 404.
- `NetworkError.Validation(field, message)`: 400 or 422, with the field and message from the error body.
- `NetworkError.Conflict(message)`: 409.
- `NetworkError.Server(status, message)`: 5xx.
- `NetworkError.Unknown(status, message)`: any other status, or an unparseable body.
- `NetworkResult<T>` (sealed): the outcome of a service call, `Success` or `Failure`.
- `NetworkResult.Success(value)`: the call succeeded with a decoded value (`Unit` for 204).
- `NetworkResult.Failure(error)`: the call failed with a `NetworkError`.
- `ItemsDto<T>`: list reply envelope, `{ "items": [...] }`.
- `PageDto<T>`: paged reply envelope, `{ "items": [...], "nextCursor": ... }`.
- `NetworkConfig(baseUrl)`: the backend origin, without `/v1`.
- `createHttpClient(config, tokenStore, engine)`: builds the Ktor client; every path is under `/v1/`, with a bearer header from the token store.
- `AuthTokensDto(accessToken, refreshToken, expiresAt, memberId)`: the token pair the backend issues.
- `RefreshRequestDto(refreshToken)`: the body of `POST auth/refresh`.
- `GitHubTokenRequestDto(code, redirectUri)`: the body of `POST auth/github/token`.
- `SignOutRequestDto(refreshToken)`: the body of `POST auth/sign-out`.
- `AuthApi` (interface): the auth-flow endpoints, with no bearer token.
- `AuthApi.gitHubAuthorizeUrl(redirectUri, state)`: builds the GitHub sign-in URL, with no request.
- `AuthApi.exchangeGitHubCode(code, redirectUri)`: `POST auth/github/token`, giving `AuthTokensDto`.
- `AuthApi.signOut(refreshToken)`: `POST auth/sign-out`, giving `Unit`.
- `TokenStore`: the signed-in tokens (`tokens`, `save`, `clear`).
- `InMemoryTokenStore(initial)`: a `TokenStore` that keeps tokens in memory only.
- `MemberDto(...)`: a member's profile, from the contract's `Member` model.
- `MemberSummaryDto(id, displayName, githubHandle, avatarUrl)`: a short member reference.
- `ProfileLinkDto(type, url)`: one link on a profile.
- `ProfileLinkType` (enum): `GITHUB`, `LINKEDIN`, `X`, `WEBSITE`, `OTHER`.
- `ProfileUpdateDto(displayName, headline, bio, links, openToWork)`: the body of `PUT me`.
- `MembersApi` (interface): the member endpoints, all with a bearer token.
- `MembersApi.getMe()`: `GET me`, giving `MemberDto`.
- `MembersApi.getMember(id)`: `GET members/{id}`, giving `MemberDto`.
- `MembersApi.searchMembers(query, cursor, limit)`: `GET members`, giving `PageDto<MemberDto>`.
- `MembersApi.updateMe(body)`: `PUT me`, giving `MemberDto`.
- `ChapterDto(id, name, city, kind, memberCount)`: a chapter, from the contract's `Chapter` model.
- `ChapterKind` (enum): `CITY`, `ONLINE`.
- `TopicDto(id, name)`: a topic.
- `TrendingTopicDto(topic, count)`: a topic with its count in a chapter.
- `SetHomeChapterRequestDto(chapterId)`: the body of `PUT me/home-chapter`.
- `SetMyTopicsRequestDto(topicIds)`: the body of `PUT me/topics`.
- `ChaptersApi` (interface): the chapter endpoints.
- `ChaptersApi.getChapters()`: `GET chapters`, giving `ItemsDto<ChapterDto>`.
- `ChaptersApi.setHomeChapter(chapterId)`: `PUT me/home-chapter`, giving `MemberDto`.
- `ChaptersApi.followChapter(chapterId)`: `PUT me/chapters/{chapterId}/follow`, giving `MemberDto`.
- `ChaptersApi.unfollowChapter(chapterId)`: `DELETE me/chapters/{chapterId}/follow`, giving `MemberDto`.
- `TopicsApi` (interface): the topic endpoints.
- `TopicsApi.getTopics()`: `GET topics`, giving `ItemsDto<TopicDto>`.
- `TopicsApi.getTrendingTopics(chapterId)`: `GET chapters/{chapterId}/trending-topics`, giving `ItemsDto<TrendingTopicDto>`.
- `TopicsApi.getMyTopics()`: `GET me/topics`, giving `ItemsDto<TopicDto>`.
- `TopicsApi.setMyTopics(topicIds)`: `PUT me/topics`, giving `MemberDto`.
- `EventDto(...)`: an event, from the contract's `Event` model.
- `EventLocationDto` (sealed): `InPerson(venue)` for `IN_PERSON`, `Online(joinUrl)` for `ONLINE`.
- `EventStatus` (enum): `SCHEDULED`, `CANCELLED`.
- `VenueDto(...)`: a venue, with optional Wi-Fi details.
- `WifiInfoDto(network, password)`: a venue's Wi-Fi details.
- `SponsorDto(...)`: a sponsor.
- `EventSponsorDto(sponsor, role)`: a sponsor's part in an event.
- `SponsorRole` (enum): `HOST`, `SUPPORT`.
- `SessionDto(...)`: a session within an event.
- `SessionFormat` (enum): `TALK`, `PANEL`, `WORKSHOP`, `LIGHTNING`, `BREAK`.
- `SpeakerDto(...)`: a speaker on a session.
- `LivePollDto(sponsor, isOpen)`: a session's live poll.
- `EventsApi` (interface): the event and session endpoints.
- `EventsApi.getChapterEvents(chapterId, cursor, limit)`: `GET chapters/{chapterId}/events`, giving `PageDto<EventDto>`.
- `EventsApi.getEvent(id)`: `GET events/{id}`, giving `EventDto`.
- `EventsApi.getAttendees(eventId, cursor, limit)`: `GET events/{eventId}/attendees`, giving `PageDto<MemberSummaryDto>`.
- `EventsApi.getSessions(eventId)`: `GET events/{eventId}/sessions`, giving `ItemsDto<SessionDto>`.
- `EventsApi.getSession(id)`: `GET sessions/{id}`, giving `SessionDto`.
- `RsvpDto(eventId, status, updatedAt)`: a member's RSVP, from the contract's `Rsvp` model.
- `RsvpStatusDto` (sealed): `NotResponded`, `Going`, `Waitlisted(position)`, `Cancelled`, by the `type` discriminator.
- `TicketDto(...)`: a member's ticket to an event.
- `EntryType` (enum): `GENERAL`, `SPEAKER`, `ORGANISER`, `SPONSOR`, `VOLUNTEER`.
- `RsvpApi` (interface): the RSVP and ticket endpoints, all with a bearer token.
- `RsvpApi.getRsvp(eventId)`: `GET events/{eventId}/rsvp`, giving `RsvpDto`.
- `RsvpApi.rsvp(eventId, idempotencyKey)`: `POST events/{eventId}/rsvp`, giving `RsvpDto`.
- `RsvpApi.cancelRsvp(eventId, idempotencyKey)`: `DELETE events/{eventId}/rsvp`, giving `RsvpDto`.
- `RsvpApi.getTicket(eventId)`: `GET events/{eventId}/ticket`, giving `TicketDto`.
- `CheckInResultDto` (sealed): `CheckedIn(attendeeName, entryType, at)`, `AlreadyCheckedIn(attendeeName, firstCheckedInAt)`, `NotOnList(scannedCode)`, by the `type` discriminator.
- `CheckInCodeDto` (sealed): `QrPayload(value)` and `ShortCode(value)`, the code a door scans or types, by the `type` discriminator.
- `CheckInSummaryDto(eventId, checkedIn, capacity)`: a check-in summary; `capacity` is null when the event has no limit.
- `CheckInApi` (interface): the check-in endpoints, all with a bearer token.
- `CheckInApi.checkIn(eventId, code, idempotencyKey)`: `POST events/{eventId}/check-ins`, sending the code as the body, giving `CheckInResultDto`.
- `CheckInApi.undoLastCheckIn(eventId, idempotencyKey)`: `POST events/{eventId}/check-ins/undo`, giving `CheckInResultDto`.
- `CheckInApi.getSummary(eventId)`: `GET events/{eventId}/check-in-summary`, giving `CheckInSummaryDto`.
- `CheckInApi.getRecentCheckIns(eventId, cursor, limit)`: `GET events/{eventId}/check-ins/recent`, giving `PageDto<CheckInResultDto>`.
- `JobDto(...)`: a job listing, from the contract's `Job` model.
- `WorkMode` (enum): `ONSITE`, `REMOTE`, `HYBRID`.
- `JobStatus` (enum): `OPEN`, `CLOSED`.
- `JobPlacementDto` (sealed): `Standard` for `STANDARD`, `Featured(sponsorId)` for `FEATURED`, by the `type` discriminator.
- `SalaryRangeDto(min, max)`: a job's salary band.
- `MoneyDto(amountCents, currency)`: an amount in minor units.
- `JobsApi` (interface): the job endpoints. Search and get are public; saved jobs need a bearer token.
- `JobsApi.searchJobs(query, workMode, topic, featuredOnly, cursor, limit)`: `GET jobs`, giving `PageDto<JobDto>`.
- `JobsApi.getJob(id)`: `GET jobs/{id}`, giving `JobDto`.
- `JobsApi.getSavedJobs()`: `GET me/saved-jobs`, giving `ItemsDto<String>` of job IDs.
- `JobsApi.saveJob(id)`: `PUT me/saved-jobs/{id}`, giving `Unit`.
- `JobsApi.unsaveJob(id)`: `DELETE me/saved-jobs/{id}`, giving `Unit`.
