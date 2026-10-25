package ke.kotlinke.android254.core.domain.attendance

import ke.kotlinke.android254.core.domain.ids.EventId
import kotlin.time.Instant

/**
 * A member's RSVP to an event.
 *
 * @property eventId the event the RSVP is for.
 * @property status where the member stands on the event's list.
 * @property updatedAt when the RSVP last changed.
 */
data class Rsvp(
    val eventId: EventId,
    val status: RsvpStatus,
    val updatedAt: Instant,
)

/** Where a member stands on an event's list. */
sealed interface RsvpStatus {
    /** The member has not responded to the event. */
    data object NotResponded : RsvpStatus

    /** The member is going to the event. */
    data object Going : RsvpStatus

    /**
     * The event is full, and the member is on the waiting list.
     *
     * @property position the member's place on the waiting list, starting at 1.
     */
    data class Waitlisted(
        val position: Int,
    ) : RsvpStatus

    /** The member has cancelled their RSVP. */
    data object Cancelled : RsvpStatus
}
