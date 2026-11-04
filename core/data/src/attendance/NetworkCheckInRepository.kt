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
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * The network-backed [CheckInRepository]. Summaries are kept in memory per event. A successful check-in or undo
 * refetches the summary and invalidates the open recent check-ins list, so both observers see the new counts.
 */
class NetworkCheckInRepository(
    private val checkInApi: CheckInApi,
) : CheckInRepository {
    private val summaries = MutableStateFlow<Map<EventId, CheckInSummary>>(emptyMap())
    private val recentSources = MutableStateFlow<Map<EventId, PagingSource<String, CheckInResult>>>(emptyMap())

    /** Sends the check-in under the Persistent rules, with one idempotency key for every attempt. */
    @OptIn(ExperimentalUuidApi::class)
    override suspend fun checkIn(
        eventId: EventId,
        qrPayloadOrCode: String,
    ): DomainResult<CheckInResult> {
        val idempotencyKey = Uuid.random().toString()
        return write(
            strategy = WriteStrategy.Persistent,
            remotePush = {
                checkInApi.checkIn(
                    eventId = eventId.value,
                    code = qrPayloadOrCode.toCheckInCodeDto(),
                    idempotencyKey = idempotencyKey,
                )
            },
            onSynced = { refreshAfterWrite(eventId) },
            onNeedsAttention = {},
        ).toDomainResult().map { it.toDomain() }
    }

    /** Sends the undo under the Persistent rules, with one idempotency key for every attempt. */
    @OptIn(ExperimentalUuidApi::class)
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
        refreshSummary(eventId)
        recentSources.value[eventId]?.invalidate()
    }

    /** Fetches the summary and stores it. A failed fetch leaves the cache as it is. */
    private suspend fun refreshSummary(eventId: EventId) {
        val result = checkInApi.getSummary(eventId.value)
        if (result is NetworkResult.Success) {
            summaries.update { it + (eventId to result.value.toDomain()) }
        }
    }

    private companion object {
        const val RECENT_PAGE_SIZE = 20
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
