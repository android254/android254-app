package ke.kotlinke.android254.core.network.attendance

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * A member's RSVP to an event, from `docs/api/contract.md` → Attendance → Models. Returned by
 * `GET /v1/events/{eventId}/rsvp` and `POST` and `DELETE /v1/events/{eventId}/rsvp`.
 *
 * @property eventId the event the RSVP is for.
 * @property status where the RSVP stands.
 * @property updatedAt when the RSVP last changed. For [RsvpStatusDto.NotResponded] it is the event's creation time.
 */
@Serializable
data class RsvpDto(
    val eventId: String,
    val status: RsvpStatusDto,
    val updatedAt: Instant,
)

/**
 * Where an RSVP stands. The `type` discriminator picks the case: `NOT_RESPONDED`, `GOING`, `WAITLISTED` (with a
 * [Waitlisted.position]) or `CANCELLED`.
 */
@Serializable
sealed interface RsvpStatusDto {
    /** The member has not RSVP'd to the event. */
    @Serializable
    @SerialName("NOT_RESPONDED")
    data object NotResponded : RsvpStatusDto

    /** The member is going to the event. */
    @Serializable
    @SerialName("GOING")
    data object Going : RsvpStatusDto

    /**
     * The member is on the waitlist.
     *
     * @property position the member's place on the waitlist.
     */
    @Serializable
    @SerialName("WAITLISTED")
    data class Waitlisted(
        val position: Int,
    ) : RsvpStatusDto

    /** The member cancelled their RSVP. */
    @Serializable
    @SerialName("CANCELLED")
    data object Cancelled : RsvpStatusDto
}

/**
 * A member's ticket to an event, from `docs/api/contract.md` → Attendance → Models. Returned by
 * `GET /v1/events/{eventId}/ticket`.
 *
 * @property id the ticket's ID, for example `tkt_9981`.
 * @property eventId the event the ticket is for.
 * @property attendeeName the name printed on the ticket.
 * @property entryType the kind of entry the ticket gives.
 * @property hall the hall the attendee is sent to, or null when the venue has no hall.
 * @property floor the floor the hall is on, or null when the venue has no floor.
 * @property qrPayload the payload encoded in the ticket's QR code.
 * @property shortCode the six-character code a door can type instead of scanning the QR code.
 * @property checkedInAt when the attendee was checked in, or null when they haven't been. An older backend leaves it out.
 */
@Serializable
data class TicketDto(
    val id: String,
    val eventId: String,
    val attendeeName: String,
    val entryType: EntryType,
    val hall: String?,
    val floor: String?,
    val qrPayload: String,
    val shortCode: String,
    val checkedInAt: Instant? = null,
)

/** The kind of entry a [TicketDto] gives. The names are the contract's values. */
@Serializable
enum class EntryType {
    GENERAL,
    SPEAKER,
    ORGANISER,
    SPONSOR,
    VOLUNTEER,
}
