package ke.kotlinke.android254.core.testing.fakes

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.sync.Synchronizer
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * An in-memory [EventRepository]. Every read is public, so a guest sees the same events as a member.
 *
 * @param events the events to start with. Defaults to [Fixtures.events].
 * @param sessions the sessions to start with, across all events. Defaults to [Fixtures.meetupSessions].
 * @param chapters the chapters that [refresh] accepts. Defaults to [Fixtures.chapters].
 */
class FakeEventRepository(
    private val events: List<Event> = Fixtures.events,
    private val sessions: List<Session> = Fixtures.meetupSessions,
    private val chapters: List<Chapter> = Fixtures.chapters,
) : EventRepository {
    override fun observeEvents(chapterId: ChapterId): Flow<PagingData<Event>> {
        val chapterEvents =
            events
                .filter { it.chapterId == chapterId }
                .sortedBy { it.startsAt }
        return Pager(
            config = PagingConfig(pageSize = PAGE_SIZE),
            pagingSourceFactory = { EventPagingSource(chapterEvents) },
        ).flow
    }

    override fun observeEvent(id: EventId): Flow<DomainResult<Event>> =
        flowOf(
            events
                .firstOrNull { it.id == id }
                ?.let { DomainResult.Success(it) }
                ?: DomainResult.Failure(DomainError.NotFound),
        )

    override fun observeSessions(eventId: EventId): Flow<List<Session>> =
        flowOf(
            sessions
                .filter { it.eventId == eventId }
                .sortedBy { it.startsAt },
        )

    override fun observeSession(id: SessionId): Flow<DomainResult<Session>> =
        flowOf(
            sessions
                .firstOrNull { it.id == id }
                ?.let { DomainResult.Success(it) }
                ?: DomainResult.Failure(DomainError.NotFound),
        )

    override suspend fun refresh(chapterId: ChapterId): DomainResult<Unit> =
        if (chapters.any { it.id == chapterId }) {
            DomainResult.Success(Unit)
        } else {
            DomainResult.Failure(DomainError.NotFound)
        }

    override suspend fun syncWith(synchronizer: Synchronizer): Boolean = true

    private companion object {
        const val PAGE_SIZE = 50
    }
}

/** Serves a chapter's events in a single page, so the list never loads more as it is read. */
private class EventPagingSource(
    private val chapterEvents: List<Event>,
) : PagingSource<Int, Event>() {
    override fun getRefreshKey(state: PagingState<Int, Event>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Event> = LoadResult.Page(data = chapterEvents, prevKey = null, nextKey = null)
}
