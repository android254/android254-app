package ke.kotlinke.android254.core.domain.notifications

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import kotlin.time.Instant

/**
 * A message for the signed-in member, shown in the notification list.
 *
 * @property id the notification's identifier.
 * @property type what kind of notification this is.
 * @property title the short heading.
 * @property body the message text.
 * @property createdAt when the notification was created.
 * @property isRead whether the member has opened or dismissed it.
 * @property target the screen the notification leads to when tapped.
 */
data class Notification(
    val id: NotificationId,
    val type: NotificationType,
    val title: String,
    val body: String,
    val createdAt: Instant,
    val isRead: Boolean,
    val target: NotificationTarget,
)

/** The kind of a [Notification]. */
enum class NotificationType {
    /** A submitted talk was accepted. */
    TalkAccepted,

    /** An upcoming meetup the member is attending. */
    MeetupReminder,

    /** A mentor was assigned to the member. */
    MentorAssigned,

    /** A recording of a session is available. */
    RecordingAvailable,

    /** A topic the member follows is trending. */
    TrendingTopic,

    /** The member moved off a waiting list and onto the guest list. */
    WaitlistPromoted,

    EventCancelled,

    EventAnnounced,

    EventUpdate,

    RsvpReceived,

    RateMeetup,

    TimeAlert,

    SavedSession,

    ConnectionRequest,

    /** Anything else. */
    General,
}

/** Where tapping a [Notification] leads. */
sealed interface NotificationTarget {
    /**
     * An event.
     *
     * @property id the event.
     */
    data class Event(
        val id: EventId,
    ) : NotificationTarget

    /**
     * A session within an event.
     *
     * @property eventId the event the session belongs to.
     * @property sessionId the session.
     */
    data class Session(
        val eventId: EventId,
        val sessionId: SessionId,
    ) : NotificationTarget

    /**
     * A talk or panel submission.
     *
     * @property id the submission.
     */
    data class TalkSubmission(
        val id: TalkSubmissionId,
    ) : NotificationTarget

    /**
     * A job posting.
     *
     * @property id the job.
     */
    data class Job(
        val id: JobId,
    ) : NotificationTarget

    /**
     * A member's profile.
     *
     * @property id the member.
     */
    data class Member(
        val id: MemberId,
    ) : NotificationTarget

    /**
     * A topic.
     *
     * @property id the topic.
     */
    data class Topic(
        val id: TopicId,
    ) : NotificationTarget

    data class Rating(
        val eventId: EventId,
    ) : NotificationTarget

    data class RunDay(
        val eventId: EventId,
    ) : NotificationTarget

    /** The notification leads nowhere. */
    data object None : NotificationTarget
}
