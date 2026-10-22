# core/domain

`core/domain` holds the Android254 domain: the models, the typed IDs, the rules and the repository interfaces that the features and the data layer share. It's pure Kotlin, so it compiles for Android, iosArm64 and iosSimulatorArm64.

Packages, all under `ke.kotlinke.android254.core.domain`: `ids` and `time`. More packages (`result`, `people`, `events`, `attendance`, `community`, `talks`, `notifications`, `rules`, `repository`) are added in later tasks of phase 5.

## Dependency rule

`core/domain` depends only on `kotlinx-datetime` and `kotlinx-coroutines-core` (declared in `module.yaml`). No Compose, Ktor, Room or serialization, and no network or storage code. Features and the data layer depend on it, never the other way round.

## Adding a model

- Use sealed types instead of nullable states, so each state is a case with its own data (e.g. `RsvpStatus.Waitlisted(position)`).
- Every public type and function gets KDoc.
- Add one line for it to this README, under its package.
- Put behaviour in the package's own file and cover it with a test in `test/`.

## IDs (`ids`)

Each ID is a `@JvmInline value class` wrapping a `String`, so an `EventId` can't be passed where a `MemberId` is expected.

- `MemberId`, `ChapterId`, `TopicId`, `EventId`, `SessionId`, `SpeakerId`, `VenueId`, `SponsorId`, `TicketId`, `JobId`, `TalkSubmissionId`, `NotificationId`.

## Time (`time`)

- `Eat`: the `Africa/Nairobi` `TimeZone`.
- `Instant.toEatDate()`: the calendar date in EAT.
- `Instant.toEatDateTime()`: the date and wall-clock time in EAT.

Dates and times are grouped in EAT whatever the device's zone is, so an event at 21:00 UTC belongs to the next day.
