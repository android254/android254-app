package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Reads meetups and their sessions. Reads come from the local cache first, then refresh from the backend. */
interface EventRepository {
    /**
     * The events of a chapter, in the order the backend sends them.
     *
     * Emits: the cached list first when there is one, then the fresh list after [refresh] succeeds. Never fails; a
     * failed refresh keeps the cached list.
     *
     * @param chapterId the chapter whose events to list.
     */
    fun observeEvents(chapterId: ChapterId): Flow<List<Event>>

    /**
     * One event.
     *
     * Emits: the cached event first when there is one, then the fresh event. Emits `Failure(NotFound)` when no event
     * has the given [id], and `Failure(Network)` when the backend cannot be reached and nothing is cached.
     *
     * @param id the event to read.
     */
    fun observeEvent(id: EventId): Flow<DomainResult<Event>>

    /**
     * The sessions of an event, in schedule order.
     *
     * Emits: the cached list first when there is one, then the fresh list. Never fails; a failed read keeps the cached
     * list.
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
     * @param chapterId the chapter to refresh.
     */
    suspend fun refresh(chapterId: ChapterId): DomainResult<Unit>
}
