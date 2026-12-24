package ke.kotlinke.android254.core.domain.attendance

import ke.kotlinke.android254.core.domain.ids.EventId
import kotlin.time.Instant

/** The outcome of scanning or typing a ticket at the door. */
sealed interface CheckInResult {
    /**
     * The attendee was checked in just now.
     *
     * @property attendeeName the name on the ticket.
     * @property entryType the kind of entry the ticket grants.
     * @property at when the attendee was checked in.
     * @property attendeeAvatarUrl the attendee's picture, or null when they have none.
     */
    data class CheckedIn(
        val attendeeName: String,
        val entryType: EntryType,
        val at: Instant,
        val attendeeAvatarUrl: String? = null,
    ) : CheckInResult

    /**
     * The ticket was already checked in earlier.
     *
     * @property attendeeName the name on the ticket.
     * @property firstCheckedInAt when the ticket was first checked in.
     * @property attendeeAvatarUrl the attendee's picture, or null when they have none.
     */
    data class AlreadyCheckedIn(
        val attendeeName: String,
        val firstCheckedInAt: Instant,
        val attendeeAvatarUrl: String? = null,
    ) : CheckInResult

    /**
     * The scanned code does not match any ticket for the event.
     *
     * @property scannedCode the code that was scanned or typed.
     */
    data class NotOnList(
        val scannedCode: String,
    ) : CheckInResult
}

/**
 * How many attendees have arrived at an event so far.
 *
 * @property eventId the event being counted.
 * @property checkedIn the number of attendees checked in.
 * @property capacity the number of seats at the venue, or null when the event has no limit.
 */
data class CheckInSummary(
    val eventId: EventId,
    val checkedIn: Int,
    val capacity: Int?,
) {
    /**
     * How many seats are still expected to be filled, never below 0. Null when [capacity] is null, because an event
     * with no limit has no seats left to count.
     */
    val stillToArrive: Int? = capacity?.let { (it - checkedIn).coerceAtLeast(0) }
}
