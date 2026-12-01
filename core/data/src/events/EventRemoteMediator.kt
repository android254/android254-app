package ke.kotlinke.android254.core.data.events

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.EventWithDetails
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventsApi
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Pages one chapter's events from [EventsApi] into the cache that `EventDao.pagingSource` reads.
 *
 * [initialize] skips the initial REFRESH when the chapter's list has been synced before (its remote key has a
 * `lastSyncedAt`), and launches it otherwise.
 *
 * A REFRESH loads the first page and replaces the chapter's list. An APPEND loads the page after the stored cursor and
 * adds its events after the last position, skipping events the list already holds. A PREPEND has nothing to load, so it
 * ends at once. A failed load writes nothing and returns [RemoteMediator.MediatorResult.Error].
 *
 * After a REFRESH commits, [onRefreshStored] runs so the list's paging source can be invalidated (see
 * [ke.kotlinke.android254.core.data.paging.RefreshInvalidatedSources]).
 */
@OptIn(ExperimentalPagingApi::class)
internal class EventRemoteMediator(
    private val chapterId: ChapterId,
    private val eventsApi: EventsApi,
    private val eventDao: EventDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val clock: Clock = Clock.System,
    private val onRefreshStored: () -> Unit = {},
) : RemoteMediator<Int, EventWithDetails>() {
    override suspend fun initialize(): InitializeAction =
        if (eventDao.remoteKey(chapterId.value)?.lastSyncedAt != null) {
            InitializeAction.SKIP_INITIAL_REFRESH
        } else {
            InitializeAction.LAUNCH_INITIAL_REFRESH
        }

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, EventWithDetails>,
    ): MediatorResult =
        when (loadType) {
            LoadType.REFRESH -> refreshFirstPage(state.config.pageSize)
            LoadType.APPEND -> appendNextPage(state.config.pageSize)
            LoadType.PREPEND -> MediatorResult.Success(endOfPaginationReached = true)
        }

    private suspend fun refreshFirstPage(pageSize: Int): MediatorResult =
        when (val result = eventsApi.getChapterEvents(chapterId.value, cursor = null, limit = pageSize)) {
            is NetworkResult.Success -> {
                storeFirstPage(transactionRunner, eventDao, chapterId.value, result.value, clock.now())
                onRefreshStored()
                MediatorResult.Success(endOfPaginationReached = result.value.nextCursor == null)
            }

            is NetworkResult.Failure -> {
                failure(result.error)
            }
        }

    private suspend fun appendNextPage(pageSize: Int): MediatorResult {
        val cursor =
            eventDao.remoteKey(chapterId.value)?.nextCursor
                ?: return MediatorResult.Success(endOfPaginationReached = true)
        return when (val result = eventsApi.getChapterEvents(chapterId.value, cursor = cursor, limit = pageSize)) {
            is NetworkResult.Success -> {
                val page = result.value
                transactionRunner.inTransaction {
                    eventDao.upsertEvents(page.items.map { it.toGraph() })
                    val listed = eventDao.chapterEventIds(chapterId.value).toSet()
                    val added =
                        page.items
                            .map { it.id }
                            .filterNot { it in listed }
                            .distinct()
                    eventDao.appendToChapterList(chapterId.value, added, page.nextCursor)
                }
                MediatorResult.Success(endOfPaginationReached = page.nextCursor == null)
            }

            is NetworkResult.Failure -> {
                failure(result.error)
            }
        }
    }

    private fun failure(error: NetworkError): MediatorResult = MediatorResult.Error(DomainException(error.toDomainError()))
}

/**
 * Stores [page] as the first page of [chapterId]'s event list: its events, then the list replaced with their IDs and the
 * page's cursor, all in one transaction so the paging source invalidates once. Shared by the mediator's REFRESH and by
 * the repository's `refresh`.
 */
internal suspend fun storeFirstPage(
    transactionRunner: DatabaseTransactionRunner,
    eventDao: EventDao,
    chapterId: String,
    page: PageDto<EventDto>,
    syncedAt: Instant,
) {
    transactionRunner.inTransaction {
        eventDao.upsertEvents(page.items.map { it.toGraph() })
        eventDao.replaceChapterList(chapterId, page.items.map { it.id }, page.nextCursor, syncedAt)
    }
}
