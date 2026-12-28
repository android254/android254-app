package ke.kotlinke.android254.core.domain.ids

import kotlin.jvm.JvmInline

/** Identifies a [Member]. Wraps the backend's string ID so it can't be mixed up with other IDs. */
@JvmInline
value class MemberId(
    val value: String,
)

/** Identifies a [Chapter]. */
@JvmInline
value class ChapterId(
    val value: String,
)

/** Identifies a [Topic]. */
@JvmInline
value class TopicId(
    val value: String,
)

/** Identifies an [Event]. */
@JvmInline
value class EventId(
    val value: String,
)

/** Identifies a session within an event. */
@JvmInline
value class SessionId(
    val value: String,
)

/** Identifies a [Speaker]. */
@JvmInline
value class SpeakerId(
    val value: String,
)

/** Identifies a [Venue]. */
@JvmInline
value class VenueId(
    val value: String,
)

/** Identifies a sponsor. */
@JvmInline
value class SponsorId(
    val value: String,
)

/** Identifies a [Ticket]. */
@JvmInline
value class TicketId(
    val value: String,
)

/** Identifies a job posting. */
@JvmInline
value class JobId(
    val value: String,
)

/** Identifies a talk or panel submission. */
@JvmInline
value class TalkSubmissionId(
    val value: String,
)

/** Identifies a notification. */
@JvmInline
value class NotificationId(
    val value: String,
)

/** Identifies a [MemberTag]. */
@JvmInline
value class TagId(
    val value: String,
)

@JvmInline
value class BadgeId(
    val value: String,
)
