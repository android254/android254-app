package ke.kotlinke.android254.core.data.attendance

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.network.attendance.CheckInApi
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlin.uuid.Uuid

/**
 * The network-backed [CheckInRepository]. Summaries are kept in memory per event. A successful check-in or undo
 * refetches the summary and invalidates the open recent check-ins list, so both observers see the new counts.
 */
class NetworkCheckInRepository(
    private val checkInApi: CheckInApi,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : CheckInRepository {
    private val unansweredCheckIns = mutableMapOf<Pair<EventId, String>, SentCheckIn>()
    private val summaries = MutableStateFlow<Map<EventId, CheckInSummary>>(emptyMap())
    private val recentSources = MutableStateFlow<Map<EventId, PagingSource<String, CheckInResult>>>(emptyMap())

    /**
     * Sends the check-in under the Persistent rules, with one idempotency key for every attempt, and gives up with
     * `Network` after [CHECK_IN_TIMEOUT]. When the server never gave a clear answer, sending the same ticket again, scanned or typed, within
     * [RETRY_WINDOW] reuses the key, so the backend can tell a retry from a second check-in.
     */
    override suspend fun checkIn(
        eventId: EventId,
        qrPayloadOrCode: String,
    ): DomainResult<CheckInResult> {
        val attempt = eventId to qrPayloadOrCode.toTicketCode()
        val sent =
            unansweredCheckIns[attempt]?.takeIf { it.firstSentAt.elapsedNow() < RETRY_WINDOW }
                ?: SentCheckIn(idempotencyKey = Uuid.random().toString(), firstSentAt = timeSource.markNow())
        unansweredCheckIns[attempt] = sent
        val result =
            withTimeoutOrNull(CHECK_IN_TIMEOUT) {
                write(
                    strategy = WriteStrategy.Persistent,
                    remotePush = {
                        checkInApi.checkIn(
                            eventId = eventId.value,
                            code = qrPayloadOrCode.toCheckInCodeDto(),
                            idempotencyKey = sent.idempotencyKey,
                        )
                    },
                    onSynced = {},
                    onNeedsAttention = {},
                ).toDomainResult().map { it.toDomain() }
            } ?: DomainResult.Failure(DomainError.Network)
        if (result.isAnswered()) {
            unansweredCheckIns.remove(attempt)
        }
        if (result is DomainResult.Success) {
            withTimeoutOrNull(REFRESH_TIMEOUT) { refreshAfterWrite(eventId) }
        }
        return result
    }

    /** Sends the undo under the Persistent rules, with one idempotency key for every attempt. */
    override suspend fun undoLastCheckIn(eventId: EventId): DomainResult<CheckInResult> {
        val idempotencyKey = Uuid.random().toString()
        return write(
            strategy = WriteStrategy.Persistent,
            remotePush = {
                checkInApi.undoLastCheckIn(
                    eventId = eventId.value,
                    idempotencyKey = idempotencyKey,
                )
            },
            onSynced = { refreshAfterWrite(eventId) },
            onNeedsAttention = {},
        ).toDomainResult().map { it.toDomain() }
    }

    /**
     * Emits the cached summary when there is one, then each later cache update. Fetches on start; a failed fetch is
     * emitted only when nothing is cached.
     */
    override fun observeSummary(eventId: EventId): Flow<DomainResult<CheckInSummary>> =
        channelFlow {
            launch {
                summaries
                    .map { it[eventId] }
                    .filterNotNull()
                    .collect { send(DomainResult.Success(it)) }
            }
            launch {
                when (val result = checkInApi.getSummary(eventId.value)) {
                    is NetworkResult.Success -> {
                        summaries.update { it + (eventId to result.value.toDomain()) }
                    }

                    is NetworkResult.Failure -> {
                        if (summaries.value[eventId] == null) {
                            send(DomainResult.Failure(result.error.toDomainError()))
                        }
                    }
                }
            }
        }.distinctUntilChanged()

    /**
     * Pages of the event's check-ins, newest first, loaded from the network as the list is read. A failed page load
     * surfaces as a `LoadState.Error` holding its `DomainException`.
     */
    override fun observeRecentCheckIns(eventId: EventId): Flow<PagingData<CheckInResult>> =
        Pager(
            config = PagingConfig(pageSize = RECENT_PAGE_SIZE),
            pagingSourceFactory = {
                RecentCheckInsPagingSource(checkInApi, eventId).also { source ->
                    recentSources.update { it + (eventId to source) }
                }
            },
        ).flow

    /** Runs once a write is confirmed: refetches the summary and invalidates the recent list. */
    private suspend fun refreshAfterWrite(eventId: EventId) {
        recentSources.value[eventId]?.invalidate()
        refreshSummary(eventId)
    }

    /** Fetches the summary and stores it. A failed fetch leaves the cache as it is. */
    private suspend fun refreshSummary(eventId: EventId) {
        val result = checkInApi.getSummary(eventId.value)
        if (result is NetworkResult.Success) {
            summaries.update { it + (eventId to result.value.toDomain()) }
        }
    }

    private fun DomainResult<CheckInResult>.isAnswered(): Boolean =
        when (this) {
            is DomainResult.Success -> true
            is DomainResult.Failure -> error != DomainError.Network && error !is DomainError.Unknown
        }

    private class SentCheckIn(
        val idempotencyKey: String,
        val firstSentAt: TimeMark,
    )

    private companion object {
        const val RECENT_PAGE_SIZE = 20
        val CHECK_IN_TIMEOUT = 15.seconds
        val REFRESH_TIMEOUT = 2.seconds
        val RETRY_WINDOW = 2.minutes
    }
}

/** Loads one cursor page of an event's recent check-ins. The first load has no cursor. */
private class RecentCheckInsPagingSource(
    private val checkInApi: CheckInApi,
    private val eventId: EventId,
) : PagingSource<String, CheckInResult>() {
    override fun getRefreshKey(state: PagingState<String, CheckInResult>): String? = null

    override suspend fun load(params: LoadParams<String>): LoadResult<String, CheckInResult> =
        when (val result = checkInApi.getRecentCheckIns(eventId.value, params.key, params.loadSize)) {
            is NetworkResult.Success -> {
                LoadResult.Page(
                    data = result.value.items.map { it.toDomain() },
                    prevKey = null,
                    nextKey = result.value.nextCursor,
                )
            }

            is NetworkResult.Failure -> {
                LoadResult.Error(DomainException(result.error.toDomainError()))
            }
        }
}
