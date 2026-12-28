package ke.kotlinke.android254.core.network.attendance

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The outcome of a door check-in, from `docs/api/contract.md` → Attendance → Models. Returned by
 * `POST /v1/events/{eventId}/check-ins`, its `undo` call and the recent check-in list. The `type` discriminator picks
 * the case: `CHECKED_IN`, `ALREADY_CHECKED_IN` or `NOT_ON_LIST`.
 */
@Serializable
sealed interface CheckInResultDto {
    /**
     * The attendee was checked in now.
     *
     * @property attendeeName the name on the ticket.
     * @property entryType the kind of entry the ticket gives.
     * @property at when the check-in happened.
     * @property attendeeAvatarUrl the attendee's picture, or null when the member has none or the field is omitted.
     */
    @Serializable
    @SerialName("CHECKED_IN")
    data class CheckedIn(
        val attendeeName: String,
        val entryType: EntryType,
        val at: Instant,
        val attendeeAvatarUrl: String? = null,
    ) : CheckInResultDto

    /**
     * The attendee was already checked in, so nothing changed.
     *
     * @property attendeeName the name on the ticket.
     * @property firstCheckedInAt when the attendee was first checked in.
     * @property attendeeAvatarUrl the attendee's picture, or null when the member has none or the field is omitted.
     */
    @Serializable
    @SerialName("ALREADY_CHECKED_IN")
    data class AlreadyCheckedIn(
        val attendeeName: String,
        val firstCheckedInAt: Instant,
        val attendeeAvatarUrl: String? = null,
    ) : CheckInResultDto

    /**
     * The scanned code matches no ticket for the event.
     *
     * @property scannedCode the code that was scanned or typed.
     */
    @Serializable
    @SerialName("NOT_ON_LIST")
    data class NotOnList(
        val scannedCode: String,
    ) : CheckInResultDto
}

/**
 * The code a door scans or types to check an attendee in, from `docs/api/contract.md` → Attendance → Models. It is the
 * request body of `POST /v1/events/{eventId}/check-ins`. The `type` discriminator picks the case: `QR_PAYLOAD` or
 * `SHORT_CODE`.
 */
@Serializable
sealed interface CheckInCodeDto {
    /**
     * The payload read from a ticket's QR code.
     *
     * @property value the QR payload, as printed on the ticket's `qrPayload`.
     */
    @Serializable
    @SerialName("QR_PAYLOAD")
    data class QrPayload(
        val value: String,
    ) : CheckInCodeDto

    /**
     * The six-character code typed at the door.
     *
     * @property value the short code, as printed on the ticket's `shortCode`.
     */
    @Serializable
    @SerialName("SHORT_CODE")
    data class ShortCode(
        val value: String,
    ) : CheckInCodeDto
}

/**
 * How many attendees have checked in to an event, from `docs/api/contract.md` → Attendance → Models. Returned by
 * `GET /v1/events/{eventId}/check-in-summary`. The app computes "still to arrive" itself.
 *
 * @property eventId the event the summary is for.
 * @property checkedIn how many attendees have checked in.
 * @property capacity the event's capacity, or null when the event has no limit. The contract doesn't say, but
 *   `Event.capacity` is null for unlimited events, so the summary follows it.
 */
@Serializable
data class CheckInSummaryDto(
    val eventId: String,
    val checkedIn: Int,
    val capacity: Int?,
)
