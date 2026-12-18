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
     */
    data class CheckedIn(
        val attendeeName: String,
        val entryType: EntryType,
        val at: Instant,
    ) : CheckInResult

    /**
     * The ticket was already checked in earlier.
     *
     * @property attendeeName the name on the ticket.
     * @property firstCheckedInAt when the ticket was first checked in.
     */
    data class AlreadyCheckedIn(
        val attendeeName: String,
        val firstCheckedInAt: Instant,
    ) : CheckInResult

    /**
     * The scanned code does not match any ticket for the event.
     *
     * @property scannedCode the code that was scanned or typed.
     */
    data class NotOnList(
        val scannedCode: String,
    ) : CheckInResult {
        val displayCode: String? =
            when {
                TICKET_CODE.matches(scannedCode) -> scannedCode
                scannedCode.startsWith(TICKET_PAYLOAD_PREFIX) -> scannedCode.substringAfterLast('-').takeIf { TICKET_CODE.matches(it) }
                else -> null
            }

        private companion object {
            const val TICKET_PAYLOAD_PREFIX = "kke254:ticket:"
            val TICKET_CODE = Regex("[A-Z0-9]{6}")
        }
    }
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
