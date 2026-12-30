package ke.kotlinke.android254.core.data.attendance

import ke.kotlinke.android254.core.data.support.FakeRsvpApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.awaitUntil
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.network.attendance.RsvpDto
import ke.kotlinke.android254.core.network.attendance.RsvpStatusDto
import ke.kotlinke.android254.core.network.attendance.TicketDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import ke.kotlinke.android254.core.network.attendance.EntryType as EntryTypeDto

class OfflineFirstRsvpRepositoryTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val attendanceDao = database.myAttendanceDao()
    private val api = FakeRsvpApi()
    private val repository = OfflineFirstRsvpRepository(api, attendanceDao)
    private val eventId = EventId("evt_2701")
    private val updatedAt = Instant.parse("2027-01-10T09:12:00Z")

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeRsvpEmitsNotRespondedThenTheFetchedStatus() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            api.getRsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Going)), gate)

            val seen = collect(repository.observeRsvp(eventId))
            awaitUntil { rsvpLabels(seen) == listOf("NotResponded") }
            assertEquals(listOf("NotResponded"), rsvpLabels(seen))

            gate.complete(Unit)
            awaitUntil { rsvpLabels(seen) == listOf("NotResponded", "Going") }
            assertEquals(listOf("NotResponded", "Going"), rsvpLabels(seen))
        }

    @Test
    fun observeRsvpEmitsTheWaitlistedStatusAfterRsvpReturnsIt() =
        runTest {
            api.getRsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            val seen = collect(repository.observeRsvp(eventId))
            awaitUntil { rsvpLabels(seen) == listOf("NotResponded") }
            api.rsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Waitlisted(position = 3))))

            val result = repository.rsvp(eventId)
            awaitUntil { rsvpLabels(seen) == listOf("NotResponded", "Waitlisted(3)") }

            assertEquals(DomainResult.Success(Rsvp(eventId, RsvpStatus.Waitlisted(3), updatedAt)), result)
            assertEquals(listOf("NotResponded", "Waitlisted(3)"), rsvpLabels(seen))
        }

    @Test
    fun refreshRsvpStoresAndReturnsTheFreshGoingStatus() =
        runTest {
            api.getRsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Going)))

            val result = repository.refreshRsvp(eventId)

            assertEquals(DomainResult.Success(Rsvp(eventId, RsvpStatus.Going, updatedAt)), result)
            assertEquals(
                RsvpStatus.Going,
                attendanceDao
                    .observeRsvp(eventId.value)
                    .first()
                    ?.toDomain()
                    ?.status,
            )
        }

    @Test
    fun refreshRsvpFailurePreservesCachedGoingStatus() =
        runTest {
            attendanceDao.upsertRsvp(rsvpDto(RsvpStatusDto.Going).toEntity())
            api.getRsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refreshRsvp(eventId)

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(
                RsvpStatus.Going,
                attendanceDao
                    .observeRsvp(eventId.value)
                    .first()
                    ?.toDomain()
                    ?.status,
            )
        }

    @Test
    fun refreshRsvpFailureWithNoCacheDoesNotStoreNotResponded() =
        runTest {
            api.getRsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refreshRsvp(eventId)

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(null, attendanceDao.observeRsvp(eventId.value).first())
        }

    @Test
    fun refreshRsvpReturnsAndCachesEachContractStatus() =
        runTest {
            val statuses =
                listOf(
                    RsvpStatusDto.Going to RsvpStatus.Going,
                    RsvpStatusDto.Waitlisted(position = 4) to RsvpStatus.Waitlisted(position = 4),
                    RsvpStatusDto.NotResponded to RsvpStatus.NotResponded,
                    RsvpStatusDto.Cancelled to RsvpStatus.Cancelled,
                )

            statuses.forEach { (dtoStatus, domainStatus) ->
                api.getRsvpReplies.enqueue(NetworkResult.Success(rsvpDto(dtoStatus)))
                assertEquals(DomainResult.Success(Rsvp(eventId, domainStatus, updatedAt)), repository.refreshRsvp(eventId))
                assertEquals(
                    domainStatus,
                    attendanceDao
                        .observeRsvp(eventId.value)
                        .first()
                        ?.toDomain()
                        ?.status,
                )
            }
        }

    @Test
    fun refreshRsvpServerFailurePreservesCachedWaitlistPosition() =
        runTest {
            attendanceDao.upsertRsvp(rsvpDto(RsvpStatusDto.Waitlisted(position = 4)).toEntity())
            api.getRsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.refreshRsvp(eventId))
            assertEquals(
                RsvpStatus.Waitlisted(4),
                attendanceDao
                    .observeRsvp(eventId.value)
                    .first()
                    ?.toDomain()
                    ?.status,
            )
        }

    @Test
    fun rsvpReturnsConflictWhenAlreadyRsvpd() =
        runTest {
            api.rsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(message = "Already RSVP'd")))

            val result = repository.rsvp(eventId)

            assertEquals(DomainResult.Failure(DomainError.Conflict("Already RSVP'd")), result)
        }

    @Test
    fun rsvpAndCancelSendAFreshIdempotencyKeyPerCall() =
        runTest {
            api.rsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.NotResponded)))
            api.rsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.NotResponded)))
            api.cancelRsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Cancelled)))

            repository.rsvp(eventId)
            repository.rsvp(eventId)
            repository.cancelRsvp(eventId)

            assertEquals(3, api.idempotencyKeys.toSet().size)
        }

    @Test
    fun rsvpGoingFetchesAndStoresTheTicket() =
        runTest {
            api.rsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Going)))
            api.ticketReplies.enqueue(NetworkResult.Success(ticketDto()))
            api.ticketReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            repository.rsvp(eventId)
            val seen = collect(repository.observeTicket(eventId))
            awaitUntil { ticketLabels(seen) == listOf("Success(Hall A)") }

            assertEquals(listOf("Success(Hall A)"), ticketLabels(seen))
        }

    @Test
    fun rsvpGoingReturnsSuccessEvenWhenTheTicketFetchFails() =
        runTest {
            api.rsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Going)))
            api.ticketReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.rsvp(eventId)

            assertEquals(DomainResult.Success(Rsvp(eventId, RsvpStatus.Going, updatedAt)), result)
        }

    @Test
    fun cancelRsvpReturnsCancelledAndTheTicketThenNotFound() =
        runTest {
            attendanceDao.upsertTicket(ticketDto().toEntity())
            api.cancelRsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Cancelled)))
            api.ticketReplies.enqueue(NetworkResult.Failure(NetworkError.NotFound))

            val result = repository.cancelRsvp(eventId)
            val seen = collect(repository.observeTicket(eventId))
            awaitUntil { ticketLabels(seen) == listOf("Failure(NotFound)") }

            assertEquals(DomainResult.Success(Rsvp(eventId, RsvpStatus.Cancelled, updatedAt)), result)
            assertEquals(listOf("Failure(NotFound)"), ticketLabels(seen))
        }

    @Test
    fun observeTicketEmitsTheCachedTicketThenTheFreshOne() =
        runTest {
            attendanceDao.upsertTicket(ticketDto(hall = "Hall A").toEntity())
            val gate = CompletableDeferred<Unit>()
            api.ticketReplies.enqueue(NetworkResult.Success(ticketDto(hall = "Main hall")), gate)

            val seen = collect(repository.observeTicket(eventId))
            awaitUntil { ticketLabels(seen) == listOf("Success(Hall A)") }
            assertEquals(listOf("Success(Hall A)"), ticketLabels(seen))

            gate.complete(Unit)
            awaitUntil { ticketLabels(seen) == listOf("Success(Hall A)", "Success(Main hall)") }
            assertEquals(listOf("Success(Hall A)", "Success(Main hall)"), ticketLabels(seen))
        }

    @Test
    fun guestGetsUnauthorizedForTheTicketAndNotRespondedForTheRsvp() =
        runTest {
            api.getRsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))
            api.ticketReplies.enqueue(NetworkResult.Failure(NetworkError.Unauthorized))

            val rsvps = collect(repository.observeRsvp(eventId))
            val tickets = collect(repository.observeTicket(eventId))
            awaitUntil {
                rsvpLabels(rsvps) == listOf("NotResponded") && ticketLabels(tickets) == listOf("Failure(Unauthorized)")
            }

            assertEquals(listOf("NotResponded"), rsvpLabels(rsvps))
            assertEquals(listOf("Failure(Unauthorized)"), ticketLabels(tickets))
        }

    @Test
    fun observeTicketWithoutCacheEmitsNetworkWhenUnreachable() =
        runTest {
            api.ticketReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val seen = collect(repository.observeTicket(eventId))
            awaitUntil { ticketLabels(seen) == listOf("Failure(Network)") }

            assertEquals(listOf("Failure(Network)"), ticketLabels(seen))
        }

    @Test
    fun rsvpRetriesAnUnreachableAttemptWithTheSameKeyAndStoresTheReply() =
        runTest {
            api.rsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            api.rsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Waitlisted(position = 3))))

            val result = repository.rsvp(eventId)

            assertEquals(DomainResult.Success(Rsvp(eventId, RsvpStatus.Waitlisted(3), updatedAt)), result)
            assertEquals(Rsvp(eventId, RsvpStatus.Waitlisted(3), updatedAt), attendanceDao.observeRsvp(eventId.value).first()?.toDomain())
            assertEquals(2, api.idempotencyKeys.size)
            assertEquals(1, api.idempotencyKeys.toSet().size)
        }

    @Test
    fun rsvpReturnsNetworkAfterThreeUnreachableAttemptsAndStoresNothing() =
        runTest {
            repeat(3) { api.rsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable)) }

            val result = repository.rsvp(eventId)

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(null, attendanceDao.observeRsvp(eventId.value).first())
            assertEquals(3, api.idempotencyKeys.size)
        }

    @Test
    fun rsvpConflictIsNotRetried() =
        runTest {
            api.rsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Conflict(message = "Already RSVP'd")))

            val result = repository.rsvp(eventId)

            assertEquals(DomainResult.Failure(DomainError.Conflict("Already RSVP'd")), result)
            assertEquals(1, api.idempotencyKeys.size)
        }

    @Test
    fun cancelRsvpRetriesAServerErrorThenDeletesTheTicket() =
        runTest {
            attendanceDao.upsertTicket(ticketDto().toEntity())
            api.cancelRsvpReplies.enqueue(NetworkResult.Failure(NetworkError.Server(status = 503, message = null)))
            api.cancelRsvpReplies.enqueue(NetworkResult.Success(rsvpDto(RsvpStatusDto.Cancelled)))

            val result = repository.cancelRsvp(eventId)

            assertEquals(DomainResult.Success(Rsvp(eventId, RsvpStatus.Cancelled, updatedAt)), result)
            assertEquals(null, attendanceDao.observeTicket(eventId.value).first())
            assertEquals(2, api.idempotencyKeys.size)
            assertEquals(1, api.idempotencyKeys.toSet().size)
        }

    private fun rsvpDto(status: RsvpStatusDto) = RsvpDto(eventId = eventId.value, status = status, updatedAt = updatedAt)

    @Test
    fun refreshTicketShowsTheCheckInOnTheObservedTicket() =
        runTest {
            val checkedInAt = Instant.parse("2027-01-23T06:41:00Z")
            api.ticketReplies.enqueue(NetworkResult.Success(ticketDto()))
            val seen = collect(repository.observeTicket(eventId))
            awaitUntil { seen.size == 1 }
            api.ticketReplies.enqueue(NetworkResult.Success(ticketDto().copy(checkedInAt = checkedInAt)))

            repository.refreshTicket(eventId)
            awaitUntil { seen.size == 2 }

            assertEquals(listOf(null, checkedInAt), seen.map { (it as DomainResult.Success).value.checkedInAt })
        }

    @Test
    fun aFailedRefreshTicketKeepsTheCachedTicket() =
        runTest {
            attendanceDao.upsertTicket(ticketDto().toEntity())
            api.ticketReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = repository.refreshTicket(eventId)

            assertEquals(DomainResult.Failure(DomainError.Network), result)
            assertEquals(ticketDto().toEntity(), attendanceDao.observeTicket(eventId.value).first())
        }

    private fun ticketDto(hall: String? = "Hall A") =
        TicketDto(
            id = "tkt_9981",
            eventId = eventId.value,
            attendeeName = "Zawadi Otieno",
            entryType = EntryTypeDto.GENERAL,
            hall = hall,
            floor = "2",
            qrPayload = "A254:tkt_9981:sig_3f9a",
            shortCode = "AB12CD",
        )

    private fun <T> TestScope.collect(flow: Flow<T>): MutableList<T> {
        val seen = mutableListOf<T>()
        backgroundScope.launch { flow.collect { seen += it } }
        return seen
    }

    private fun rsvpLabels(results: List<Rsvp>): List<String> =
        results.map {
            when (val status = it.status) {
                RsvpStatus.NotResponded -> "NotResponded"
                RsvpStatus.Going -> "Going"
                is RsvpStatus.Waitlisted -> "Waitlisted(${status.position})"
                RsvpStatus.Cancelled -> "Cancelled"
            }
        }

    private fun ticketLabels(results: List<DomainResult<Ticket>>): List<String> =
        results.map {
            when (it) {
                is DomainResult.Success -> "Success(${it.value.hall})"
                is DomainResult.Failure -> "Failure(${it.error})"
            }
        }
}
