package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import kotlin.time.Instant

/**
 * An accepted talk a member gives, or gave, at an event.
 *
 * @property sessionId the session the talk is scheduled as.
 * @property eventId the event the session belongs to.
 * @property title the talk's title.
 * @property eventTitle the title of the event it is given at.
 * @property startsAt when the talk starts.
 * @property minutes how long the talk runs, in minutes.
 */
data class MemberTalk(
    val sessionId: SessionId,
    val eventId: EventId,
    val title: String,
    val eventTitle: String,
    val startsAt: Instant,
    val minutes: Int,
)
