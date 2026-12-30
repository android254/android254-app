package ke.kotlinke.android254.core.domain.attendance

import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.TicketId
import kotlin.time.Instant

/**
 * A member's entry ticket for an event, shown as a QR code at the door.
 *
 * @property id the ticket's identifier.
 * @property eventId the event the ticket is for.
 * @property attendeeName the name printed on the ticket.
 * @property entryType the kind of entry the ticket grants.
 * @property hall the hall the attendee should go to, or null when the venue has no hall.
 * @property floor the floor the hall is on, or null when the venue has no floor.
 * @property qrPayload the content of the ticket's QR code.
 * @property shortCode the six-character code organisers can type when a scan fails.
 * @property checkedInAt when the attendee was checked in at the door, or null when they haven't been.
 * @throws IllegalArgumentException when [shortCode] is not exactly six uppercase letters or digits.
 */
data class Ticket(
    val id: TicketId,
    val eventId: EventId,
    val attendeeName: String,
    val entryType: EntryType,
    val hall: String?,
    val floor: String?,
    val qrPayload: String,
    val shortCode: String,
    val checkedInAt: Instant? = null,
) {
    init {
        require(SHORT_CODE_PATTERN.matches(shortCode)) { "A short code is exactly six uppercase letters or digits" }
    }

    private companion object {
        val SHORT_CODE_PATTERN = Regex("[A-Z0-9]{6}")
    }
}

/** The kind of entry a [Ticket] grants. */
enum class EntryType {
    /** An attendee with no special role. */
    General,

    /** A speaker at the event. */
    Speaker,

    /** A member of the organising team. */
    Organiser,

    /** A sponsor's representative. */
    Sponsor,

    /** A volunteer helping at the event. */
    Volunteer,
}
