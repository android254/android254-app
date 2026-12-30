package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Reads and changes the viewer's RSVP to an event, and reads their ticket for it. */
interface RsvpRepository {
    /**
     * The viewer's RSVP to an event.
     *
     * Emits: the cached RSVP first when there is one, then the fresh one. Emits an [Rsvp] with
     * `RsvpStatus.NotResponded` when the viewer has not RSVP'd, so it never emits a missing value. Never fails.
     *
     * Guest: emits `RsvpStatus.NotResponded`.
     *
     * @param eventId the event the RSVP is for.
     */
    fun observeRsvp(eventId: EventId): Flow<Rsvp>

    suspend fun refreshRsvp(eventId: EventId): DomainResult<Rsvp>

    /**
     * RSVPs to an event. The backend puts the viewer on the list as going, or on the waiting list when the event is
     * full.
     *
     * Returns: `Success` with the new RSVP. `Failure` with `NotFound` (the event), `Conflict` (already RSVP'd),
     * `Validation` (the event is cancelled), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param eventId the event to RSVP to.
     */
    suspend fun rsvp(eventId: EventId): DomainResult<Rsvp>

    /**
     * Cancels the viewer's RSVP to an event.
     *
     * Returns: `Success` with the RSVP, now `RsvpStatus.Cancelled`. `Failure` with `NotFound`, `Unauthorized` or
     * `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param eventId the event to cancel the RSVP for.
     */
    suspend fun cancelRsvp(eventId: EventId): DomainResult<Rsvp>

    /**
     * The viewer's ticket for an event. A ticket exists once the viewer is on the list.
     *
     * Emits: the cached ticket first when there is one, then the fresh one. Emits `Failure(NotFound)` when there is no
     * ticket yet, and `Failure(Unauthorized)` when nobody is signed in. An `Online` event has no ticket, so it always
     * emits `Failure(NotFound)`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param eventId the event the ticket is for.
     */
    fun observeTicket(eventId: EventId): Flow<DomainResult<Ticket>>

    suspend fun refreshTicket(eventId: EventId): DomainResult<Ticket>
}
