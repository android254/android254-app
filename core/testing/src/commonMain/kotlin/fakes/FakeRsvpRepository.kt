package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TicketId
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.rules.SeatStatus
import ke.kotlinke.android254.core.domain.rules.seatStatus
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.RsvpScenario
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlin.time.Instant

/**
 * An in-memory [RsvpRepository] for the signed-in viewer. Reading the RSVP is open to everyone, but a guest or
 * signed-out viewer sees `NotResponded`, cannot change an RSVP and has no ticket.
 *
 * Going to an in-person event issues the viewer a ticket, unless the event already has one in [tickets]. An RSVP to a
 * full event joins the waiting list at position 1 instead, and issues no ticket.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param events the events the RSVPs and tickets refer to. Defaults to [Fixtures.events].
 * @param rsvps the viewer's RSVPs by event. Defaults to going to [Fixtures.meetup].
 * @param tickets the viewer's tickets by event. Defaults to [Fixtures.meetup]'s ticket.
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 * @param checkInTimes when each ticket was checked in. Share it with [FakeCheckInRepository] so a check-in shows on the ticket.
 */
class FakeRsvpRepository(
    private val session: FakeSession,
    private val events: List<Event> = Fixtures.events,
    rsvps: Map<EventId, Rsvp> =
        mapOf(
            Fixtures.meetup.id to
                Rsvp(
                    eventId = Fixtures.meetup.id,
                    status = RsvpStatus.Going,
                    updatedAt = CHANGED_AT,
                ),
        ),
    tickets: Map<EventId, Ticket> = mapOf(Fixtures.meetup.id to Fixtures.meTicket),
    private val conditions: FakeConditions = FakeConditions(),
    private val checkInTimes: FakeCheckInTimes = FakeCheckInTimes(),
) : RsvpRepository {
    private val rsvpMap = MutableStateFlow(rsvps)
    private val ticketMap = MutableStateFlow(tickets)
    private val serverRsvpMap = rsvps.toMutableMap()
    private val changedDuringScenario = mutableSetOf<EventId>()

    override fun observeRsvp(eventId: EventId): Flow<Rsvp> =
        conditions.read(
            whenFailed = { notResponded(eventId) },
            source =
                combine(session.state, rsvpMap, conditions.state) { state, all, conditionsState ->
                    val rsvp = all[eventId]
                    if (state is AuthDomain.SignedIn && rsvp != null &&
                        (conditionsState.rsvpScenario == null || eventId in changedDuringScenario)
                    ) {
                        rsvp
                    } else {
                        notResponded(eventId)
                    }
                },
        )

    override suspend fun refreshRsvp(eventId: EventId): DomainResult<Rsvp> {
        val currentConditions = conditions.state.value
        delay(currentConditions.latency)
        val latestConditions = conditions.state.value
        if (latestConditions.offline) {
            return DomainResult.Failure(DomainError.Network)
        }
        if (latestConditions.readFailure != null) {
            return DomainResult.Failure(latestConditions.readFailure)
        }
        if (latestConditions.rsvpScenario == RsvpScenario.UnresolvedStatus) {
            return DomainResult.Failure(DomainError.Network)
        }
        val current =
            when (latestConditions.rsvpScenario) {
                RsvpScenario.TimeoutWithSuccess -> {
                    serverRsvpMap[eventId]
                }

                RsvpScenario.TimeoutWithoutSuccess -> {
                    null
                }

                RsvpScenario.WaitlistPromoted -> {
                    promoteWaitlisted(eventId) ?: rsvpMap.value[eventId].takeIf { eventId in changedDuringScenario }
                }

                else -> {
                    rsvpMap.value[eventId].takeIf {
                        latestConditions.rsvpScenario == null || eventId in changedDuringScenario
                    }
                }
            }
        return if (session.signedInMemberId == null) {
            DomainResult.Failure(DomainError.Unauthorized)
        } else {
            val fresh = current ?: notResponded(eventId)
            publish(fresh)
            DomainResult.Success(fresh)
        }
    }

    override suspend fun rsvp(eventId: EventId): DomainResult<Rsvp> {
        val current = conditions.state.value
        if (current.offline) {
            return DomainResult.Failure(DomainError.Network)
        }
        if (current.writeFailure != null) {
            return DomainResult.Failure(current.writeFailure)
        }
        val scenario = current.rsvpScenario
        return when (scenario) {
            RsvpScenario.Failure -> {
                DomainResult.Failure(DomainError.Network)
            }

            RsvpScenario.TimeoutWithSuccess -> {
                val result = rsvpAs(eventId, RsvpStatus.Going, publishImmediately = false)
                delay(11_000)
                result
            }

            RsvpScenario.TimeoutWithoutSuccess, RsvpScenario.UnresolvedStatus -> {
                delay(11_000)
                DomainResult.Failure(DomainError.Network)
            }

            RsvpScenario.CancelledEventRace -> {
                conditions.set(current.copy(eventCancelledDuringWrite = eventId))
                delay(500)
                cancelledFailure()
            }

            RsvpScenario.Waitlisted, RsvpScenario.WaitlistPromoted -> {
                rsvpAs(eventId, RsvpStatus.Waitlisted(position = 1))
            }

            RsvpScenario.Going, null -> {
                conditions.call { rsvpIfAllowed(eventId) }
            }
        }
    }

    override suspend fun cancelRsvp(eventId: EventId): DomainResult<Rsvp> {
        if (conditions.state.value.rsvpScenario == RsvpScenario.Failure) {
            return DomainResult.Failure(DomainError.Network)
        }
        return conditions.call { cancelIfAllowed(eventId) }
    }

    override fun observeTicket(eventId: EventId): Flow<DomainResult<Ticket>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, rsvpMap, ticketMap, checkInTimes.state) { state, all, ticketsById, times ->
                    val event = events.firstOrNull { it.id == eventId }
                    when {
                        state !is AuthDomain.SignedIn -> {
                            DomainResult.Failure(DomainError.Unauthorized)
                        }

                        event == null || event.location is EventLocation.Online -> {
                            DomainResult.Failure(DomainError.NotFound)
                        }

                        all[eventId]?.status != RsvpStatus.Going -> {
                            DomainResult.Failure(DomainError.NotFound)
                        }

                        else -> {
                            ticketsById[eventId]
                                ?.let { DomainResult.Success(it.copy(checkedInAt = times[it.id])) }
                                ?: DomainResult.Failure(DomainError.NotFound)
                        }
                    }
                },
        )

    override suspend fun refreshTicket(eventId: EventId): DomainResult<Ticket> = observeTicket(eventId).first()

    private fun rsvpIfAllowed(eventId: EventId): DomainResult<Rsvp> {
        val memberId = session.signedInMemberId ?: return DomainResult.Failure(DomainError.Unauthorized)
        val event = events.firstOrNull { it.id == eventId } ?: return DomainResult.Failure(DomainError.NotFound)
        if (event.status == EventStatus.Cancelled) {
            return cancelledFailure()
        }
        val existing =
            rsvpMap.value[eventId]?.status.takeIf {
                conditions.state.value.rsvpScenario == null || eventId in changedDuringScenario
            }
        if (existing != null && existing != RsvpStatus.NotResponded && existing != RsvpStatus.Cancelled) {
            return DomainResult.Failure(DomainError.Conflict(reason = "The viewer has already RSVP'd"))
        }
        if (seatStatus(event) == SeatStatus.Full) {
            return DomainResult.Success(record(eventId, RsvpStatus.Waitlisted(position = 1)))
        }
        issueTicket(event, memberId)
        return DomainResult.Success(record(eventId, RsvpStatus.Going))
    }

    private fun rsvpAs(
        eventId: EventId,
        status: RsvpStatus,
        publishImmediately: Boolean = true,
    ): DomainResult<Rsvp> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        val event = events.firstOrNull { it.id == eventId } ?: return DomainResult.Failure(DomainError.NotFound)
        if (event.status == EventStatus.Cancelled) {
            return cancelledFailure()
        }
        return DomainResult.Success(record(eventId, status, publishImmediately))
    }

    private fun promoteWaitlisted(eventId: EventId): Rsvp? {
        val memberId = session.signedInMemberId ?: return null
        val event = events.firstOrNull { it.id == eventId } ?: return null
        if (rsvpMap.value[eventId]?.status !is RsvpStatus.Waitlisted) {
            return null
        }
        issueTicket(event, memberId)
        return record(eventId, RsvpStatus.Going)
    }

    private fun cancelIfAllowed(eventId: EventId): DomainResult<Rsvp> {
        if (session.signedInMemberId == null) {
            return DomainResult.Failure(DomainError.Unauthorized)
        }
        if (events.none { it.id == eventId }) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        return DomainResult.Success(record(eventId, RsvpStatus.Cancelled))
    }

    private fun record(
        eventId: EventId,
        status: RsvpStatus,
        publishImmediately: Boolean = true,
    ): Rsvp {
        val updated = Rsvp(eventId = eventId, status = status, updatedAt = CHANGED_AT)
        serverRsvpMap[eventId] = updated
        if (publishImmediately) {
            publish(updated)
        }
        return updated
    }

    private fun publish(rsvp: Rsvp) {
        changedDuringScenario += rsvp.eventId
        rsvpMap.update { it + (rsvp.eventId to rsvp) }
    }

    /** Gives the viewer a ticket for an in-person event they are going to, keeping any ticket already seeded. */
    private fun issueTicket(
        event: Event,
        memberId: MemberId,
    ) {
        if (event.location !is EventLocation.InPerson) {
            return
        }
        if (ticketMap.value.containsKey(event.id)) {
            return
        }
        val shortCode = shortCodeFor(event.id, memberId)
        val ticket =
            Ticket(
                id = TicketId("ticket-${memberId.value}-${event.id.value}"),
                eventId = event.id,
                attendeeName = Fixtures.members.firstOrNull { it.id == memberId }?.displayName ?: memberId.value,
                entryType = EntryType.General,
                hall = "Main hall",
                floor = "Ground floor",
                qrPayload = "kke254:ticket:${event.id.value}-$shortCode",
                shortCode = shortCode,
            )
        ticketMap.update { it + (event.id to ticket) }
    }

    private fun notResponded(eventId: EventId): Rsvp = Rsvp(eventId = eventId, status = RsvpStatus.NotResponded, updatedAt = CHANGED_AT)

    private fun cancelledFailure(): DomainResult.Failure = DomainResult.Failure(DomainError.Validation(field = null, reason = "The event is cancelled"))

    private companion object {
        /** The fake's clock: every RSVP change is stamped with this instant, so results are deterministic. */
        val CHANGED_AT: Instant = Instant.parse("2027-01-01T00:00:00Z")

        const val SHORT_CODE_LENGTH = 6
        const val SHORT_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        const val SEED_MODULUS = 1_000_000_007L

        /**
         * A six-character code derived from the event and member IDs, so the same pair always gets the same code. It
         * uses only uppercase letters and digits, as [Ticket.shortCode] requires.
         */
        fun shortCodeFor(
            eventId: EventId,
            memberId: MemberId,
        ): String {
            var seed = (eventId.value + memberId.value).fold(0L) { hash, char -> (hash * 31 + char.code) % SEED_MODULUS }
            return buildString {
                repeat(SHORT_CODE_LENGTH) {
                    append(SHORT_CODE_CHARS[(seed % SHORT_CODE_CHARS.length).toInt()])
                    seed /= SHORT_CODE_CHARS.length
                }
            }
        }
    }
}
