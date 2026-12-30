package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.conditions.call
import ke.kotlinke.android254.core.testing.conditions.pager
import ke.kotlinke.android254.core.testing.conditions.read
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * An in-memory [CheckInRepository] for door check-in. Only an organiser can check people in; a guest gets
 * `Unauthorized` and any other signed-in member gets `Forbidden`.
 *
 * A ticket can be checked in once per event. A scan matches a ticket by its QR payload or its short code, and a
 * code that matches no ticket for the event gives `NotOnList`. Online events have no door check-in.
 *
 * @param session the viewer's session, which decides who is signed in.
 * @param events the events check-ins refer to. Defaults to [Fixtures.events].
 * @param tickets the tickets that can be checked in. Defaults to [Fixtures.tickets].
 * @param organiserIds the members allowed to check people in. Defaults to [Fixtures.me].
 * @param conditions the conditions the reads and writes honour. Defaults to a fast, healthy, online server.
 * @param clock the clock that stamps each check-in. Defaults to a fixed instant, so results are deterministic.
 * @param checkInTimes when each ticket was checked in. Share it with [FakeRsvpRepository] so a check-in shows on the ticket.
 */
class FakeCheckInRepository(
    private val session: FakeSession,
    private val events: List<Event> = Fixtures.events,
    private val tickets: List<Ticket> = Fixtures.tickets,
    private val organiserIds: Set<MemberId> = setOf(Fixtures.me.id),
    private val conditions: FakeConditions = FakeConditions(),
    private val clock: Clock =
        object : Clock {
            override fun now(): Instant = CHECKED_IN_AT
        },
    private val checkInTimes: FakeCheckInTimes = FakeCheckInTimes(),
) : CheckInRepository {
    private val checkIns = MutableStateFlow<Map<EventId, List<CheckIn>>>(emptyMap())

    override suspend fun checkIn(
        eventId: EventId,
        qrPayloadOrCode: String,
    ): DomainResult<CheckInResult> = conditions.call { checkInIfAllowed(eventId, qrPayloadOrCode) }

    override suspend fun undoLastCheckIn(eventId: EventId): DomainResult<CheckInResult> = conditions.call { undoIfAllowed(eventId) }

    override fun observeSummary(eventId: EventId): Flow<DomainResult<CheckInSummary>> =
        conditions.read(
            whenFailed = { DomainResult.Failure(it) },
            source =
                combine(session.state, checkIns, conditions.state) { state, all, current ->
                    val event = findEvent(eventId)
                    val viewerId = viewerId(state)
                    when {
                        viewerId == null -> {
                            DomainResult.Failure(DomainError.Unauthorized)
                        }

                        !isOrganiser(viewerId, current.viewerRole) -> {
                            DomainResult.Failure(DomainError.Forbidden)
                        }

                        event == null -> {
                            DomainResult.Failure(DomainError.NotFound)
                        }

                        else -> {
                            DomainResult.Success(
                                CheckInSummary(
                                    eventId = eventId,
                                    checkedIn = all[eventId].orEmpty().size,
                                    capacity = event.capacity,
                                ),
                            )
                        }
                    }
                },
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeRecentCheckIns(eventId: EventId): Flow<PagingData<CheckInResult>> =
        combine(session.state, checkIns) { state, all -> state to all[eventId].orEmpty() }
            .flatMapLatest { (state, records) ->
                val failure = accessFailure(state)
                conditions.pager(
                    gate = { failure },
                    items = {
                        records.reversed().map {
                            CheckInResult.CheckedIn(
                                attendeeName = it.ticket.attendeeName,
                                entryType = it.ticket.entryType,
                                at = it.at,
                                attendeeAvatarUrl = avatarUrlOf(it.ticket),
                            )
                        }
                    },
                )
            }

    private fun checkInIfAllowed(
        eventId: EventId,
        qrPayloadOrCode: String,
    ): DomainResult<CheckInResult> {
        val viewerId =
            viewerId(session.state.value)
                ?: return DomainResult.Failure(DomainError.Unauthorized)
        if (!isOrganiser(viewerId, conditions.state.value.viewerRole)) {
            return DomainResult.Failure(DomainError.Forbidden)
        }
        val event = findEvent(eventId) ?: return DomainResult.Failure(DomainError.NotFound)
        if (event.location is EventLocation.Online) {
            return DomainResult.Failure(DomainError.Conflict(reason = "Online events have no door check-in"))
        }
        if (!isWellFormed(qrPayloadOrCode)) {
            return DomainResult.Failure(
                DomainError.Validation(field = "qrPayloadOrCode", reason = "The code is not a ticket code"),
            )
        }
        val ticket =
            tickets.firstOrNull {
                it.eventId == eventId && (it.shortCode == qrPayloadOrCode || it.qrPayload == qrPayloadOrCode)
            } ?: return DomainResult.Success(CheckInResult.NotOnList(scannedCode = qrPayloadOrCode))

        val earlier = checkIns.value[eventId].orEmpty().firstOrNull { it.ticket.id == ticket.id }
        if (earlier != null) {
            return DomainResult.Success(
                CheckInResult.AlreadyCheckedIn(
                    attendeeName = ticket.attendeeName,
                    firstCheckedInAt = earlier.at,
                    attendeeAvatarUrl = avatarUrlOf(ticket),
                ),
            )
        }
        val record = CheckIn(ticket = ticket, at = clock.now())
        checkIns.update { all -> all + (eventId to all[eventId].orEmpty() + record) }
        checkInTimes.record(ticket.id, record.at)
        return DomainResult.Success(
            CheckInResult.CheckedIn(
                attendeeName = ticket.attendeeName,
                entryType = ticket.entryType,
                at = record.at,
                attendeeAvatarUrl = avatarUrlOf(ticket),
            ),
        )
    }

    private fun undoIfAllowed(eventId: EventId): DomainResult<CheckInResult> {
        val viewerId =
            viewerId(session.state.value)
                ?: return DomainResult.Failure(DomainError.Unauthorized)
        if (!isOrganiser(viewerId, conditions.state.value.viewerRole)) {
            return DomainResult.Failure(DomainError.Forbidden)
        }
        if (findEvent(eventId) == null) {
            return DomainResult.Failure(DomainError.NotFound)
        }
        val last =
            checkIns.value[eventId].orEmpty().lastOrNull()
                ?: return DomainResult.Failure(DomainError.Conflict(reason = "There is no check-in to undo"))
        checkIns.update { all -> all + (eventId to all[eventId].orEmpty().dropLast(1)) }
        checkInTimes.remove(last.ticket.id)
        return DomainResult.Success(
            CheckInResult.CheckedIn(
                attendeeName = last.ticket.attendeeName,
                entryType = last.ticket.entryType,
                at = last.at,
                attendeeAvatarUrl = avatarUrlOf(last.ticket),
            ),
        )
    }

    /** The failure a check-in list reports to this state, or null for an organiser. */
    private fun accessFailure(state: AuthDomain): DomainError? {
        val viewerId = viewerId(state)
        return when {
            viewerId == null -> DomainError.Unauthorized
            !isOrganiser(viewerId, conditions.state.value.viewerRole) -> DomainError.Forbidden
            else -> null
        }
    }

    private fun avatarUrlOf(ticket: Ticket): String? = Fixtures.members.firstOrNull { it.displayName == ticket.attendeeName }?.avatarUrl

    private fun isOrganiser(
        viewerId: MemberId,
        role: ViewerRole,
    ): Boolean = role == ViewerRole.Organiser && viewerId in organiserIds

    private fun viewerId(state: AuthDomain): MemberId? = (state as? AuthDomain.SignedIn)?.memberId

    private fun findEvent(eventId: EventId): Event? = events.firstOrNull { it.id == eventId }

    /** A scan is either a QR payload or a six-character code of uppercase letters and digits. */
    private fun isWellFormed(qrPayloadOrCode: String): Boolean = SHORT_CODE.matches(qrPayloadOrCode) || qrPayloadOrCode.startsWith(QR_PAYLOAD_PREFIX)

    /** One ticket checked in to an event, and when. */
    private data class CheckIn(
        val ticket: Ticket,
        val at: Instant,
    )

    private companion object {
        const val QR_PAYLOAD_PREFIX = "kke254:ticket:"
        val SHORT_CODE = Regex("[A-Z0-9]{6}")

        /** The instant every check-in is stamped with when no clock is given, so results are deterministic. */
        val CHECKED_IN_AT: Instant = Instant.parse("2027-01-23T06:15:00Z")
    }
}
