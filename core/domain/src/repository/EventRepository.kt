package ke.kotlinke.android254.core.domain.repository

import androidx.paging.PagingData
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.sync.Syncable
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Reads meetups and their sessions. Reads come from the local cache first, then refresh from the backend.
 *
 * Also a [Syncable], which brings the local event list up to date with the server.
 */
interface EventRepository : Syncable {
    /**
     * The events of a chapter, one page at a time.
     *
     * Emits: pages come from the local cache, and more load from the network as the list is read. Failures arrive as
     * `LoadState.Error` holding a `DomainException`. [refresh] updates the cache. Ordered by `startsAt`, earliest
     * first.
     *
     * Guest: allowed (public).
     *
     * @param chapterId the chapter whose events to list.
     */
    fun observeEvents(chapterId: ChapterId): Flow<PagingData<Event>>

    /**
     * The events of a chapter that start between two dates.
     *
     * Emits: the cached events whose start falls on an EAT date from [from] to [to], both included, and again when the
     * cache changes. Ordered by `startsAt`, earliest first, then by ID. Reads the cache only and never fails; emits an
     * empty list when nothing is cached for the window. [refresh] updates the cache.
     *
     * Guest: allowed (public).
     *
     * @param chapterId the chapter whose events to list.
     * @param from the first date of the window.
     * @param to the last date of the window.
     */
    fun observeEvents(
        chapterId: ChapterId,
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<Event>>

    /**
     * One event.
     *
     * Emits: the cached event first when there is one, then the fresh event. Emits `Failure(NotFound)` when no event
     * has the given [id], and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * Guest: allowed (public).
     *
     * @param id the event to read.
     */
    fun observeEvent(id: EventId): Flow<DomainResult<Event>>

    fun observeNextEvent(chapterId: ChapterId): Flow<DomainResult<Event?>>

    /**
     * The sessions of an event.
     *
     * Emits: the cached list first when there is one, then the fresh list. Never fails; a failed read keeps the cached
     * list. Not paged: a schedule is a small, bounded list for one event. Ordered by `startsAt`, earliest first.
     *
     * Guest: allowed (public).
     *
     * @param eventId the event whose sessions to list.
     */
    fun observeSessions(eventId: EventId): Flow<List<Session>>

    /**
     * One session.
     *
     * Emits: the cached session first when there is one, then the fresh session. Emits `Failure(NotFound)` when no
     * session has the given [id], and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * Guest: allowed (public).
     *
     * @param id the session to read.
     */
    fun observeSession(id: SessionId): Flow<DomainResult<Session>>

    /**
     * Fetches a chapter's events and their sessions from the backend and updates the caches that the observe functions
     * read.
     *
     * Returns: `Success(Unit)` when the caches are up to date. `Failure` with `NotFound` (the chapter), `Unauthorized`,
     * `Network` or `Unknown`.
     *
     * Guest: allowed (public).
     *
     * @param chapterId the chapter to refresh.
     */
    suspend fun refresh(chapterId: ChapterId): DomainResult<Unit>

    /**
     * Fetches one event and its sessions from the backend and stores both in the caches that the observe functions
     * read.
     *
     * Returns: `Success(true)` when both are stored. `Failure` with the first error mapped: `NotFound` (the event; the
     * cached event is deleted), `Unauthorized`, `Network` or `Unknown`. A failure keeps what is cached.
     *
     * Guest: allowed (public).
     *
     * @param id the event to refresh.
     */
    suspend fun refreshEvent(id: EventId): DomainResult<Boolean>
}
