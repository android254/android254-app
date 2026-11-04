package ke.kotlinke.android254.core.data.attendance

import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.attendance.MyAttendanceDao
import ke.kotlinke.android254.core.network.attendance.RsvpApi
import ke.kotlinke.android254.core.network.attendance.RsvpStatusDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * The offline-first [RsvpRepository]: RSVP and ticket reads come from the local cache first, then from [RsvpApi].
 * Writes store the reply, so the observe functions emit the new state.
 */
class OfflineFirstRsvpRepository(
    private val rsvpApi: RsvpApi,
    private val attendanceDao: MyAttendanceDao,
) : RsvpRepository {
    /**
     * Emits the cached RSVP, or `NotResponded` while none is cached, then the fetched one. A failed fetch leaves the
     * cache as it is and never fails the flow.
     */
    override fun observeRsvp(eventId: EventId): Flow<Rsvp> =
        channelFlow {
            launch {
                attendanceDao
                    .observeRsvp(eventId.value)
                    .map { it?.toDomain() ?: Rsvp(eventId, RsvpStatus.NotResponded, NO_RSVP_UPDATED_AT) }
                    .collect { send(it) }
            }
            launch {
                val result = rsvpApi.getRsvp(eventId.value)
                if (result is NetworkResult.Success) {
                    attendanceDao.upsertRsvp(result.value.toEntity())
                }
            }
        }.distinctUntilChanged()

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun rsvp(eventId: EventId): DomainResult<Rsvp> =
        when (val result = rsvpApi.rsvp(eventId.value, Uuid.random().toString())) {
            is NetworkResult.Success -> {
                val entity = result.value.toEntity()
                attendanceDao.upsertRsvp(entity)
                if (result.value.status == RsvpStatusDto.Going) {
                    storeTicket(eventId.value)
                }
                DomainResult.Success(entity.toDomain())
            }

            is NetworkResult.Failure -> {
                DomainResult.Failure(result.error.toDomainError())
            }
        }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun cancelRsvp(eventId: EventId): DomainResult<Rsvp> =
        when (val result = rsvpApi.cancelRsvp(eventId.value, Uuid.random().toString())) {
            is NetworkResult.Success -> {
                val entity = result.value.toEntity()
                attendanceDao.upsertRsvp(entity)
                attendanceDao.deleteTicket(eventId.value)
                DomainResult.Success(entity.toDomain())
            }

            is NetworkResult.Failure -> {
                DomainResult.Failure(result.error.toDomainError())
            }
        }

    /**
     * Emits the cached ticket, then the fetched one. A 404 deletes the cached ticket and emits `NotFound`; a 401 emits
     * `Unauthorized`. Any other failure emits only when nothing is cached.
     */
    override fun observeTicket(eventId: EventId): Flow<DomainResult<Ticket>> =
        channelFlow {
            launch {
                attendanceDao
                    .observeTicket(eventId.value)
                    .filterNotNull()
                    .collect { send(DomainResult.Success(it.toDomain())) }
            }
            launch {
                val hadCache = attendanceDao.observeTicket(eventId.value).first() != null
                when (val result = rsvpApi.getTicket(eventId.value)) {
                    is NetworkResult.Success -> {
                        attendanceDao.upsertTicket(result.value.toEntity())
                    }

                    is NetworkResult.Failure -> {
                        when (val error = result.error) {
                            NetworkError.NotFound -> {
                                attendanceDao.deleteTicket(eventId.value)
                                send(DomainResult.Failure(DomainError.NotFound))
                            }

                            NetworkError.Unauthorized -> {
                                send(DomainResult.Failure(DomainError.Unauthorized))
                            }

                            else -> {
                                if (!hadCache) {
                                    send(DomainResult.Failure(error.toDomainError()))
                                }
                            }
                        }
                    }
                }
            }
        }.distinctUntilChanged()

    /** Fetches and stores the ticket for [eventId]. A failure leaves the cache as it is and is not reported. */
    private suspend fun storeTicket(eventId: String) {
        val result = rsvpApi.getTicket(eventId)
        if (result is NetworkResult.Success) {
            attendanceDao.upsertTicket(result.value.toEntity())
        }
    }

    private companion object {
        /**
         * The `updatedAt` of an RSVP the device has not fetched yet. Nothing on the device knows when the event's RSVP
         * window opened, so the epoch stands in until the server's `NotResponded` reply arrives.
         */
        val NO_RSVP_UPDATED_AT: Instant = Instant.fromEpochMilliseconds(0)
    }
}
