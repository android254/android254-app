package ke.kotlinke.android254.core.data.events

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.EventWithDetails
import ke.kotlinke.android254.core.local.events.SessionDao
import ke.kotlinke.android254.core.network.events.EventsApi
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** Events per page. Shared by the paging config and by [OfflineFirstEventRepository.refresh], so both store the same first page. */
private const val EVENT_PAGE_SIZE = 20

/**
 * The offline-first [EventRepository]: reads come from the local cache first, then from [EventsApi], and fresh replies are
 * written to the cache that the observe functions read.
 */
class OfflineFirstEventRepository(
    private val eventsApi: EventsApi,
    private val eventDao: EventDao,
    private val sessionDao: SessionDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : EventRepository {
    @OptIn(ExperimentalPagingApi::class)
    override fun observeEvents(chapterId: ChapterId): Flow<PagingData<Event>> =
        Pager(
            config = PagingConfig(pageSize = EVENT_PAGE_SIZE),
            remoteMediator =
                EventRemoteMediator(
                    chapterId = chapterId,
                    eventsApi = eventsApi,
                    eventDao = eventDao,
                    transactionRunner = transactionRunner,
                ),
            pagingSourceFactory = { eventDao.pagingSource(chapterId.value) },
        ).flow.map { pages -> pages.map(EventWithDetails::toDomain) }

    override fun observeEvent(id: EventId): Flow<DomainResult<Event>> =
        channelFlow {
            launch {
                eventDao
                    .observeEvent(id.value)
                    .filterNotNull()
                    .collect { send(DomainResult.Success(it.toDomain())) }
            }
            launch {
                val hadCache = eventDao.observeEvent(id.value).first() != null
                when (val result = eventsApi.getEvent(id.value)) {
                    is NetworkResult.Success -> {
                        eventDao.upsertEvent(result.value.toGraph())
                    }

                    is NetworkResult.Failure -> {
                        when (val error = result.error) {
                            NetworkError.NotFound -> {
                                eventDao.deleteEvent(id.value)
                                send(DomainResult.Failure(DomainError.NotFound))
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

    /**
     * Cached sessions are emitted once there are some, and always after the fetch. A failed fetch with nothing cached
     * emits an empty list; it never emits a failure.
     */
    override fun observeSessions(eventId: EventId): Flow<List<Session>> =
        channelFlow {
            val fetched = CompletableDeferred<Unit>()
            launch {
                sessionDao
                    .observeSessions(eventId.value)
                    .map { rows -> rows.map { it.toDomain() } }
                    .filter { it.isNotEmpty() || fetched.isCompleted }
                    .collect { send(it) }
            }
            launch {
                storeSessions(eventId.value)
                fetched.complete(Unit)
                send(sessionDao.observeSessions(eventId.value).first().map { it.toDomain() })
            }
        }.distinctUntilChanged()

    override fun observeSession(id: SessionId): Flow<DomainResult<Session>> =
        channelFlow {
            launch {
                sessionDao
                    .observeSession(id.value)
                    .filterNotNull()
                    .collect { send(DomainResult.Success(it.toDomain())) }
            }
            launch {
                val hadCache = sessionDao.observeSession(id.value).first() != null
                when (val result = eventsApi.getSession(id.value)) {
                    is NetworkResult.Success -> {
                        val dto = result.value
                        val parentError = ensureEventCached(dto.eventId)
                        if (parentError == null) {
                            val (session, speakers) = dto.toEntities()
                            sessionDao.upsertSession(session, speakers)
                        } else if (!hadCache) {
                            send(DomainResult.Failure(parentError.toDomainError()))
                        }
                    }

                    is NetworkResult.Failure -> {
                        when (val error = result.error) {
                            NetworkError.NotFound -> {
                                sessionDao.deleteSession(id.value)
                                send(DomainResult.Failure(DomainError.NotFound))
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

    /**
     * Fetches the first page of [chapterId]'s events and stores it the way the paged list's REFRESH does, then fetches and
     * stores each event's sessions. Returns the first failure, mapped. A page that was fetched stays cached either way.
     */
    override suspend fun refresh(chapterId: ChapterId): DomainResult<Unit> {
        val page =
            when (val result = eventsApi.getChapterEvents(chapterId.value, cursor = null, limit = EVENT_PAGE_SIZE)) {
                is NetworkResult.Failure -> return DomainResult.Failure(result.error.toDomainError())
                is NetworkResult.Success -> result.value
            }
        storeFirstPage(transactionRunner, eventDao, chapterId.value, page, Clock.System.now())

        var firstError: NetworkError? = null
        for (event in page.items) {
            when (val result = eventsApi.getSessions(event.id)) {
                is NetworkResult.Success -> sessionDao.upsertSessions(event.id, result.value.items.map { it.toEntities() })
                is NetworkResult.Failure -> firstError = firstError ?: result.error
            }
        }
        return firstError?.let { DomainResult.Failure(it.toDomainError()) } ?: DomainResult.Success(Unit)
    }

    /**
     * Fetches [eventId]'s sessions and stores them after the event. The event is fetched first when it isn't cached.
     * Stores nothing when either fetch fails.
     */
    private suspend fun storeSessions(eventId: String) {
        if (ensureEventCached(eventId) != null) {
            return
        }
        val result = eventsApi.getSessions(eventId)
        if (result is NetworkResult.Success) {
            sessionDao.upsertSessions(eventId, result.value.items.map { it.toEntities() })
        }
    }

    /**
     * Makes sure [eventId] is cached, fetching and storing it when it isn't. Makes no request when it is. Returns the
     * fetch error when the event is missing and can't be fetched, and stores nothing in that case.
     */
    private suspend fun ensureEventCached(eventId: String): NetworkError? {
        if (eventDao.observeEvent(eventId).first() != null) {
            return null
        }
        return when (val result = eventsApi.getEvent(eventId)) {
            is NetworkResult.Success -> {
                eventDao.upsertEvent(result.value.toGraph())
                null
            }

            is NetworkResult.Failure -> {
                result.error
            }
        }
    }
}
