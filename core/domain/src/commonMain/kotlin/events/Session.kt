package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.events.models.SessionResourceDomain
import ke.kotlinke.android254.core.domain.events.models.SessionTakeawayDomain
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.rules.Phase
import kotlin.time.Instant

/**
 * One item in an [Event]'s schedule, such as a talk, a panel or a break.
 *
 * @property id the session's identifier.
 * @property eventId the event the session belongs to.
 * @property title the session's title.
 * @property description what the session covers.
 * @property format the kind of session, which sets how it is presented.
 * @property startsAt when the session starts.
 * @property endsAt when the session ends. Never before [startsAt].
 * @property speakers the people presenting the session, in order.
 * @property room the room the session is in, or null when it has no room yet.
 * @property poll the live poll running during the session, or null when there is none.
 * @property topics the topics the session covers, in server order.
 * @property takeaways what attendees will learn, in server order.
 * @property resources the slides, demo repo and recording, in server order.
 * @property pickedPhase where the session stands because an organiser picked what's on now, or null when the planned
 * times apply. Read it through `sessionPhase`, which ignores a pick from another day.
 * @throws IllegalArgumentException when [endsAt] is before [startsAt].
 */
data class Session(
    val id: SessionId,
    val eventId: EventId,
    val title: String,
    val description: String,
    val format: SessionFormat,
    val startsAt: Instant,
    val endsAt: Instant,
    val speakers: List<Speaker>,
    val room: String?,
    val poll: LivePoll?,
    val topics: List<Topic> = emptyList(),
    val takeaways: List<SessionTakeawayDomain> = emptyList(),
    val resources: List<SessionResourceDomain> = emptyList(),
    val pickedPhase: Phase? = null,
) {
    init {
        require(endsAt >= startsAt) { "A session cannot end before it starts" }
    }
}

/** The kind of a [Session]. */
enum class SessionFormat {
    /** A single speaker presenting. */
    Talk,

    /** Several speakers discussing a subject. */
    Panel,

    /** A hands-on session where attendees practise. */
    Workshop,

    /** A very short talk. */
    Lightning,

    /** A pause in the schedule, with no talk. */
    Break,
}

/**
 * A live poll run during a [Session], possibly paid for by a sponsor.
 *
 * @property sponsor the sponsor of the poll, or null when the poll is not sponsored.
 * @property isOpen whether members can currently vote.
 */
data class LivePoll(
    val sponsor: Sponsor?,
    val isOpen: Boolean,
)
