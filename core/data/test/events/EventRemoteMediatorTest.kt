package ke.kotlinke.android254.core.data.events

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeEventsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.events.EventWithDetails
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.EventStatus
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.events.SessionFormat
import ke.kotlinke.android254.core.network.events.SpeakerDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalPagingApi::class)
class EventRemoteMediatorTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val eventDao = database.eventDao()
    private val sessionDao = database.sessionDao()
    private val api = FakeEventsApi()
    private val chapter = ChapterId("chp_nairobi")
    private val listedWhenRefreshStored = mutableListOf<List<String>>()
    private val mediator =
        EventRemoteMediator(
            chapterId = chapter,
            eventsApi = api,
            eventDao = eventDao,
            transactionRunner = DirectTransactionRunner,
            clock = Clock.System,
            // The callback is not suspend, so it bridges to the DAO with runBlocking. It records what the list holds
            // at the moment it fires, so a callback that runs before the store would record an empty list.
            onRefreshStored = { listedWhenRefreshStored += runBlocking { listed() } },
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun initializeLaunchesTheInitialRefreshBeforeAnySync() =
        runTest {
            assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, mediator.initialize())
        }

    @Test
    fun initializeSkipsTheInitialRefreshAfterASync() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))
            mediator.load(LoadType.REFRESH, emptyState())

            assertEquals(RemoteMediator.InitializeAction.SKIP_INITIAL_REFRESH, mediator.initialize())
        }

    @Test
    fun refreshStoresThePageInServerOrderAndItsCursor() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2", "evt_3"), nextCursor = "c2"))

            val result = mediator.load(LoadType.REFRESH, emptyState())

            assertEquals(false, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(listOf("evt_1", "evt_2", "evt_3"), listed())
            assertEquals("c2", eventDao.remoteKey(chapter.value)?.nextCursor)
        }

    @Test
    fun appendAddsTheNextPageAfterTheFirst() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2"), nextCursor = "c2"))
            mediator.load(LoadType.REFRESH, emptyState())
            api.chapterEvents.enqueue(page(listOf("evt_3", "evt_4"), nextCursor = null))

            val result = mediator.load(LoadType.APPEND, emptyState())

            assertEquals(true, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(listOf("evt_1", "evt_2", "evt_3", "evt_4"), listed())
        }

    @Test
    fun appendWithNullCursorReportsTheEndWithoutCallingTheApi() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))
            mediator.load(LoadType.REFRESH, emptyState())

            val result = mediator.load(LoadType.APPEND, emptyState())

            assertEquals(true, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(listOf("evt_1"), listed())
        }

    @Test
    fun appendKeepsARepeatedEventAtItsEarlierPositionAndUpdatesItsRow() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2"), nextCursor = "c2"))
            mediator.load(LoadType.REFRESH, emptyState())
            api.chapterEvents.enqueue(page(listOf("evt_2", "evt_3"), nextCursor = "c3", title = "Renamed"))

            val result = mediator.load(LoadType.APPEND, emptyState())

            assertEquals(false, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(listOf("evt_1", "evt_2", "evt_3"), listed())
            assertEquals("c3", eventDao.remoteKey(chapter.value)?.nextCursor)
            assertEquals("Renamed", listedEvents().first { it.event.id == "evt_2" }.event.title)
        }

    @Test
    fun appendOfOnlyRepeatsStillStoresTheNewCursor() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = "c2"))
            mediator.load(LoadType.REFRESH, emptyState())
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = "c3"))

            val result = mediator.load(LoadType.APPEND, emptyState())

            assertEquals(false, assertIs<RemoteMediator.MediatorResult.Success>(result).endOfPaginationReached)
            assertEquals(listOf("evt_1"), listed())
            assertEquals("c3", eventDao.remoteKey(chapter.value)?.nextCursor)
        }

    @Test
    fun successfulRefreshCallsOnRefreshStoredOnceAndTheStoredEventsAreListed() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2"), nextCursor = "c2"))

            mediator.load(LoadType.REFRESH, emptyState())

            assertEquals(listOf(listOf("evt_1", "evt_2")), listedWhenRefreshStored)
            assertEquals(listOf("evt_1", "evt_2"), listed())
        }

    @Test
    fun successfulAppendDoesNotCallOnRefreshStored() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = "c2"))
            mediator.load(LoadType.REFRESH, emptyState())
            api.chapterEvents.enqueue(page(listOf("evt_2"), nextCursor = null))

            mediator.load(LoadType.APPEND, emptyState())

            // Only the earlier REFRESH counted.
            assertEquals(listOf(listOf("evt_1")), listedWhenRefreshStored)
            assertEquals(listOf("evt_1", "evt_2"), listed())
        }

    @Test
    fun failedRefreshDoesNotCallOnRefreshStored() =
        runTest {
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            mediator.load(LoadType.REFRESH, emptyState())

            assertEquals(emptyList(), listedWhenRefreshStored)
        }

    @Test
    fun refreshFailureWithCachedRowsReturnsNetworkAndLeavesThemUnchanged() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2"), nextCursor = "c2"))
            mediator.load(LoadType.REFRESH, emptyState())
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            val result = mediator.load(LoadType.REFRESH, emptyState())

            val error = assertIs<RemoteMediator.MediatorResult.Error>(result)
            assertEquals(DomainError.Network, assertIs<DomainException>(error.throwable).error)
            assertEquals(listOf("evt_1", "evt_2"), listed())
            assertEquals("c2", eventDao.remoteKey(chapter.value)?.nextCursor)
        }

    @Test
    fun secondRefreshReplacesMembershipButKeepsDroppedEventSessions() =
        runTest {
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2"), nextCursor = null))
            mediator.load(LoadType.REFRESH, emptyState())
            sessionDao.upsertSessions("evt_2", listOf(sessionDto("ses_1", eventId = "evt_2").toEntities()))
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))

            mediator.load(LoadType.REFRESH, emptyState())

            assertEquals(listOf("evt_1"), listed())
            assertEquals(listOf("ses_1"), sessionDao.observeSessions("evt_2").first().map { it.session.id })
        }

    private fun emptyState() =
        PagingState<Int, EventWithDetails>(
            pages = emptyList(),
            anchorPosition = null,
            config = PagingConfig(pageSize = 20),
            leadingPlaceholderCount = 0,
        )

    private suspend fun listedEvents(): List<EventWithDetails> {
        val source = eventDao.pagingSource(chapter.value)
        val loaded = source.load(PagingSource.LoadParams.Refresh(key = null, loadSize = 100, placeholdersEnabled = false))
        return assertIs<PagingSource.LoadResult.Page<Int, EventWithDetails>>(loaded).data
    }

    private suspend fun listed(): List<String> = listedEvents().map { it.event.id }

    private fun page(
        ids: List<String>,
        nextCursor: String?,
        title: String = "Kotlin Night",
    ): NetworkResult<PageDto<EventDto>> = NetworkResult.Success(PageDto(items = ids.map { eventDto(it, title) }, nextCursor = nextCursor))

    private fun eventDto(
        id: String,
        title: String = "Kotlin Night",
    ) = EventDto(
        id = id,
        chapterId = chapter.value,
        title = title,
        description = "Talks and pizza",
        startsAt = Instant.parse("2027-01-22T17:00:00Z"),
        endsAt = Instant.parse("2027-01-22T19:30:00Z"),
        doorsOpenAt = Instant.parse("2027-01-22T16:30:00Z"),
        location = EventLocationDto.Online(joinUrl = "https://meet.example.com/$id"),
        capacity = null,
        goingCount = 0,
        sessionCount = 0,
        status = EventStatus.SCHEDULED,
        sponsors = emptyList(),
        coverImageUrl = null,
    )

    private fun sessionDto(
        id: String,
        eventId: String,
    ) = SessionDto(
        id = id,
        eventId = eventId,
        title = "Session $id",
        description = "About $id",
        format = SessionFormat.TALK,
        startsAt = Instant.parse("2027-01-22T17:30:00Z"),
        endsAt = Instant.parse("2027-01-22T18:00:00Z"),
        speakers =
            listOf(
                SpeakerDto(
                    id = "spk_ada",
                    name = "Ada Lovelace",
                    headline = null,
                    company = null,
                    avatarUrl = null,
                    bio = null,
                    memberId = null,
                ),
            ),
        room = "Hall A",
        poll = null,
    )
}
