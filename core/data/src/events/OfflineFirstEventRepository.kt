package ke.kotlinke.android254.core.data.events

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.data.paging.RefreshInvalidatedSources
import ke.kotlinke.android254.core.data.sync.snapshotSync
import ke.kotlinke.android254.core.data.sync.suspendRunCatching
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.sync.Syncable
import ke.kotlinke.android254.core.domain.sync.Synchronizer
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.events.EventDao
import ke.kotlinke.android254.core.local.events.EventWithDetails
import ke.kotlinke.android254.core.local.events.SessionDao
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventsApi
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.time.Clock

/** Events per page. Shared by the paging config and by [OfflineFirstEventRepository.refresh], so both store the same first page. */
private const val EVENT_PAGE_SIZE = 20

/**
 * The offline-first [EventRepository]: reads come from the local cache first, then from [EventsApi], and fresh replies are
 * written to the cache that the observe functions read. It is also a [Syncable], which syncs the home chapter's event list.
 */
class OfflineFirstEventRepository(
    private val eventsApi: EventsApi,
    private val eventDao: EventDao,
    private val sessionDao: SessionDao,
    private val transactionRunner: DatabaseTransactionRunner,
    private val appPreferences: AppPreferences,
) : EventRepository {
    @OptIn(ExperimentalPagingApi::class)
    override fun observeEvents(chapterId: ChapterId): Flow<PagingData<Event>> {
        val sources = RefreshInvalidatedSources { eventDao.pagingSource(chapterId.value) }
        return Pager(
            config = PagingConfig(pageSize = EVENT_PAGE_SIZE),
            remoteMediator =
                EventRemoteMediator(
                    chapterId = chapterId,
                    eventsApi = eventsApi,
                    eventDao = eventDao,
                    transactionRunner = transactionRunner,
                    onRefreshStored = sources::invalidate,
                ),
            pagingSourceFactory = sources::newSource,
        ).flow.map { pages -> pages.map(EventWithDetails::toDomain) }
    }

    override fun observeEvents(
        chapterId: ChapterId,
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<Event>> =
        eventDao
            .observeChapterEventsBetween(
                chapterId = chapterId.value,
                fromInclusive = from.atStartOfDayIn(Eat),
                toExclusive = to.plus(DatePeriod(days = 1)).atStartOfDayIn(Eat),
            ).map { rows -> rows.map(EventWithDetails::toDomain) }

    override fun observeEvent(id: EventId): Flow<DomainResult<Event>> =
        channelFlow {
            // The fetch waits for the first cache read, so the cached value is emitted before any fetch result.
            val cacheRead = CompletableDeferred<Unit>()
            launch {
                eventDao.observeEvent(id.value).collect { row ->
                    if (row != null) {
                        send(DomainResult.Success(row.toDomain()))
                    }
                    cacheRead.complete(Unit)
                }
            }
            launch {
                cacheRead.await()
                val hadCache = eventDao.observeEvent(id.value).first() != null
                when (val error = fetchAndStoreEvent(id.value)) {
                    null -> Unit

                    NetworkError.NotFound -> send(DomainResult.Failure(DomainError.NotFound))

                    else -> {
                        if (!hadCache) {
                            send(DomainResult.Failure(error.toDomainError()))
                        }
                    }
                }
            }
        }.distinctUntilChanged()

    override fun observeNextEvent(chapterId: ChapterId): Flow<DomainResult<Event?>> =
        channelFlow {
            val now = Clock.System.now()
            val refreshSucceeded = MutableStateFlow(false)
            launch {
                eventDao.observeNextEvent(chapterId.value, now).collect { row ->
                    if (row != null || refreshSucceeded.value) {
                        send(DomainResult.Success(row?.toDomain()))
                    }
                }
            }
            launch {
                val result = refresh(chapterId)
                refreshSucceeded.value = result is DomainResult.Success
                val cached = eventDao.observeNextEvent(chapterId.value, now).first()
                if (result is DomainResult.Failure && cached == null) {
                    send(DomainResult.Failure(result.error))
                } else {
                    send(DomainResult.Success(cached?.toDomain()))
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
            // The fetch waits for the first cache read, so the cached value is emitted before any fetch result.
            val cacheRead = CompletableDeferred<Unit>()
            launch {
                sessionDao.observeSession(id.value).collect { row ->
                    if (row != null) {
                        send(DomainResult.Success(row.toDomain()))
                    }
                    cacheRead.complete(Unit)
                }
            }
            launch {
                cacheRead.await()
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
     * Fetches every page of [chapterId]'s events and stores them as the chapter's full list, the way the background sync
     * does, then fetches and stores each event's sessions. Returns the first failure, mapped. When a page fails nothing is
     * stored, so the previous list stays. The sessions fetched before a failure stay cached either way.
     */
    override suspend fun refresh(chapterId: ChapterId): DomainResult<Unit> {
        val events =
            try {
                fetchAllChapterEvents(chapterId.value)
            } catch (exception: DomainException) {
                return DomainResult.Failure(exception.error)
            }
        storeChapterList(chapterId.value, events)

        var firstError: NetworkError? = null
        for (event in events) {
            when (val result = eventsApi.getSessions(event.id)) {
                is NetworkResult.Success -> sessionDao.upsertSessions(event.id, result.value.items.map { it.toEntities() })
                is NetworkResult.Failure -> firstError = firstError ?: result.error
            }
        }
        return firstError?.let { DomainResult.Failure(it.toDomainError()) } ?: DomainResult.Success(Unit)
    }

    override suspend fun refreshEvent(id: EventId): DomainResult<Boolean> {
        fetchAndStoreEvent(id.value)?.let { return DomainResult.Failure(it.toDomainError()) }
        return when (val result = eventsApi.getSessions(id.value)) {
            is NetworkResult.Success -> {
                sessionDao.upsertSessions(id.value, result.value.items.map { it.toEntities() })
                DomainResult.Success(true)
            }

            is NetworkResult.Failure -> {
                DomainResult.Failure(result.error.toDomainError())
            }
        }
    }

    /**
     * Syncs the home chapter and every cached chapter, each once. Returns true only when all of them synced. Every
     * chapter is synced even when an earlier one fails. Returns true when there is nothing to sync.
     */
    override suspend fun syncWith(synchronizer: Synchronizer): Boolean {
        val chapterIds =
            buildSet {
                appPreferences.homeChapterId.first()?.let { add(it) }
                addAll(eventDao.cachedChapterIds())
            }
        return chapterIds.map { synchronizer.syncChapter(it) }.all { it }
    }

    /**
     * Makes [chapterId]'s local event list match the server as a snapshot, then syncs the sessions of its events that
     * haven't ended. Every page is fetched first, so a failed page writes nothing. The events and the list are stored in
     * one transaction, and events that no list holds any more are deleted. A failed session fetch returns false, but
     * the list stays synced and the other events' sessions are still fetched.
     */
    private suspend fun Synchronizer.syncChapter(chapterId: String): Boolean {
        var fetchedEvents: List<EventDto> = emptyList()
        val listSynced =
            snapshotSync(
                snapshotFetcher = { fetchAllChapterEvents(chapterId).also { fetchedEvents = it } },
                localIdReader = { eventDao.chapterEventIds(chapterId) },
                idSelector = { it.id },
                modelUpdater = { events -> storeChapterList(chapterId, events) },
                modelDeleter = { staleIds ->
                    val stillListed = eventDao.listedEventIds(staleIds).toSet()
                    val orphaned = staleIds.filterNot { it in stillListed }
                    if (orphaned.isNotEmpty()) {
                        eventDao.deleteEventsByIds(orphaned)
                    }
                },
            )
        if (!listSynced) {
            return false
        }
        return suspendRunCatching { syncUpcomingSessions(fetchedEvents) }.getOrDefault(false)
    }

    /** Stores [events] and makes them [chapterId]'s whole list, in one transaction. */
    private suspend fun storeChapterList(
        chapterId: String,
        events: List<EventDto>,
    ) {
        transactionRunner.inTransaction {
            eventDao.upsertEvents(events.map { it.toGraph() })
            eventDao.replaceChapterList(chapterId, events.map { it.id }.distinct(), null, Clock.System.now())
        }
    }

    /**
     * Fetches and stores the sessions of each event in [events] that ends after now. Ended events are skipped. Every
     * event is tried even after a failure. Returns false when any fetch failed.
     */
    private suspend fun syncUpcomingSessions(events: List<EventDto>): Boolean {
        val now = Clock.System.now()
        var allFetched = true
        for (event in events.filter { it.endsAt > now }) {
            when (val result = eventsApi.getSessions(event.id)) {
                is NetworkResult.Success -> sessionDao.upsertSessions(event.id, result.value.items.map { it.toEntities() })
                is NetworkResult.Failure -> allFetched = false
            }
        }
        return allFetched
    }

    /** Walks [chapterId]'s event list from the first page to the last. Throws [DomainException] when a page fails. */
    private suspend fun fetchAllChapterEvents(chapterId: String): List<EventDto> {
        val events = mutableListOf<EventDto>()
        var cursor: String? = null
        do {
            val page =
                when (val result = eventsApi.getChapterEvents(chapterId, cursor = cursor, limit = EVENT_PAGE_SIZE)) {
                    is NetworkResult.Success -> result.value
                    is NetworkResult.Failure -> throw DomainException(result.error.toDomainError())
                }
            events += page.items
            cursor = page.nextCursor
        } while (cursor != null)
        return events
    }

    /** Fetches [eventId] and stores it. A 404 deletes the cached event. Returns the fetch error, or null on success. */
    private suspend fun fetchAndStoreEvent(eventId: String): NetworkError? =
        when (val result = eventsApi.getEvent(eventId)) {
            is NetworkResult.Success -> {
                eventDao.upsertEvent(result.value.toGraph())
                null
            }

            is NetworkResult.Failure -> {
                if (result.error == NetworkError.NotFound) {
                    eventDao.deleteEvent(eventId)
                }
                result.error
            }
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
