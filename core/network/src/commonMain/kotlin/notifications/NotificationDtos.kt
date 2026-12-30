package ke.kotlinke.android254.core.network.notifications

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * A notification for the signed-in member, from `docs/api/contract.md` → Talks and notifications → Models. Returned in
 * the page from `GET /v1/me/notifications`.
 *
 * @property id the notification's ID, for example `not_01`.
 * @property type what the notification is about.
 * @property title the short headline.
 * @property body the message text.
 * @property createdAt when the notification was created.
 * @property isRead whether the member has read it.
 * @property target the screen or item the notification opens.
 */
@Serializable
data class NotificationDto(
    val id: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val createdAt: Instant,
    val isRead: Boolean,
    val target: NotificationTargetDto,
)

/** The kind of a [NotificationDto]. The names are the contract's values, and any other value decodes as [GENERAL]. */
@Serializable(with = NotificationTypeSerializer::class)
enum class NotificationType {
    TALK_ACCEPTED,
    MEETUP_REMINDER,
    MENTOR_ASSIGNED,
    RECORDING_AVAILABLE,
    TRENDING_TOPIC,
    WAITLIST_PROMOTED,
    EVENT_CANCELLED,
    EVENT_ANNOUNCED,
    EVENT_UPDATE,
    RSVP_RECEIVED,
    RATE_MEETUP,
    TIME_ALERT,
    SAVED_SESSION,
    CONNECTION_REQUEST,
    GENERAL,
}

/**
 * What a [NotificationDto] opens. The `type` discriminator picks the case: [Event], [Session], [TalkSubmission], [Job],
 * [Member], [Topic], [Rating], [RunDay] or [None]. Any other `type` decodes as [None].
 */
@Serializable
sealed interface NotificationTargetDto {
    /**
     * An event.
     *
     * @property id the event's ID, for example `evt_2701`.
     */
    @Serializable
    @SerialName("EVENT")
    data class Event(
        val id: String,
    ) : NotificationTargetDto

    /**
     * A session within an event.
     *
     * @property eventId the event the session belongs to.
     * @property sessionId the session's ID, for example `ses_01`.
     */
    @Serializable
    @SerialName("SESSION")
    data class Session(
        val eventId: String,
        val sessionId: String,
    ) : NotificationTargetDto

    /**
     * A talk or panel submission.
     *
     * @property id the submission's ID, for example `tsb_01`.
     */
    @Serializable
    @SerialName("TALK_SUBMISSION")
    data class TalkSubmission(
        val id: String,
    ) : NotificationTargetDto

    /**
     * A job listing.
     *
     * @property id the job's ID, for example `job_12`.
     */
    @Serializable
    @SerialName("JOB")
    data class Job(
        val id: String,
    ) : NotificationTargetDto

    /**
     * A member's profile.
     *
     * @property id the member's ID, for example `mem_07`.
     */
    @Serializable
    @SerialName("MEMBER")
    data class Member(
        val id: String,
    ) : NotificationTargetDto

    /**
     * A topic.
     *
     * @property id the topic's ID, for example `top_compose`.
     */
    @Serializable
    @SerialName("TOPIC")
    data class Topic(
        val id: String,
    ) : NotificationTargetDto

    @Serializable
    @SerialName("RATING")
    data class Rating(
        val id: String,
    ) : NotificationTargetDto

    @Serializable
    @SerialName("RUN_DAY")
    data class RunDay(
        val id: String,
    ) : NotificationTargetDto

    /** The notification opens nothing. */
    @Serializable
    @SerialName("NONE")
    data object None : NotificationTargetDto
}
