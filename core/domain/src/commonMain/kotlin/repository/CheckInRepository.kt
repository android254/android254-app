package ke.kotlinke.android254.core.domain.repository

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Door check-in for organisers: scanning or typing a ticket, undoing the last check-in, and live counts. */
interface CheckInRepository {
    /**
     * Checks in the attendee whose ticket matches [qrPayloadOrCode]. The backend accepts either the QR payload or the
     * six-character short code.
     *
     * Returns: `Success` with the outcome. A ticket already checked in, or not on the list, is a `Success` carrying
     * `CheckInResult.AlreadyCheckedIn` or `CheckInResult.NotOnList`, not a failure. `Failure` with `NotFound` (the
     * event), `Forbidden` (the viewer is not an organiser), `Validation` (malformed code), `Conflict` (the event is
     * `Online`, so it has no door check-in), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param eventId the event being checked into.
     * @param qrPayloadOrCode the scanned QR payload, or a short code typed at the door.
     */
    suspend fun checkIn(
        eventId: EventId,
        qrPayloadOrCode: String,
    ): DomainResult<CheckInResult>

    /**
     * Undoes the most recent check-in for an event.
     *
     * Returns: `Success` with the check-in that was undone. `Failure` with `Conflict` (nothing to undo), `Forbidden`
     * (the viewer is not an organiser), `NotFound` (the event), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param eventId the event whose last check-in to undo.
     */
    suspend fun undoLastCheckIn(eventId: EventId): DomainResult<CheckInResult>

    /**
     * Live check-in counts for an event.
     *
     * Emits: the cached summary first when there is one, then the fresh one. Emits `Failure(NotFound)` when the event
     * does not exist, and `Failure(Forbidden)` when the viewer is not an organiser.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param eventId the event to count.
     */
    fun observeSummary(eventId: EventId): Flow<DomainResult<CheckInSummary>>

    /**
     * The latest check-ins for an event, newest first, one page at a time.
     *
     * Emits: pages come from the local cache, and more load from the network as the list is read. Failures arrive as
     * `LoadState.Error` holding a `DomainException`, with `Forbidden` when the viewer is not an organiser. Organisers
     * only. Newest first.
     *
     * Guest: the first load fails with `LoadState.Error` holding `Unauthorized`.
     *
     * @param eventId the event whose check-ins to list.
     */
    fun observeRecentCheckIns(eventId: EventId): Flow<PagingData<CheckInResult>>
}
