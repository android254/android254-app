package ke.kotlinke.android254.core.data.events

import ke.kotlinke.android254.core.data.support.DirectTransactionRunner
import ke.kotlinke.android254.core.data.support.FakeEventsApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.TestSynchronizer
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.EventStatus
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.events.SessionFormat
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class EventRepositorySyncTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val eventDao = database.eventDao()
    private val sessionDao = database.sessionDao()
    private val api = FakeEventsApi()
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "event-sync-${Random.nextLong()}.preferences_pb"
    private val preferences: AppPreferences = createAppPreferences(preferencesPath)
    private val repository = OfflineFirstEventRepository(api, eventDao, sessionDao, DirectTransactionRunner, preferences)
    private val synchronizer = TestSynchronizer(DirectTransactionRunner)

    @AfterTest
    fun tearDown() {
        database.close()
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun twoPagesStoreEveryEventInServerOrderWithNoCursorAndASyncTime() =
        runTest {
            setHomeChapter()
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2"), nextCursor = "page_2"))
            api.chapterEvents.enqueue(page(listOf("evt_3"), nextCursor = null))
            repeat(3) { api.sessions.enqueue(noSessions()) }

            assertTrue(syncHome())

            assertEquals(listOf("evt_1", "evt_2", "evt_3"), eventDao.chapterEventIds(CHAPTER))
            assertNotNull(eventDao.observeEvent("evt_3").first())
            val key = eventDao.remoteKey(CHAPTER)
            assertNull(key?.nextCursor)
            assertNotNull(key?.lastSyncedAt)
        }

    @Test
    fun failedSecondPageLeavesTheCachedListAndReturnsFalse() =
        runTest {
            setHomeChapter()
            eventDao.upsertEvent(eventDto("evt_1", title = "Cached").toGraph())
            eventDao.replaceChapterList(CHAPTER, listOf("evt_1"), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            api.chapterEvents.enqueue(page(listOf("evt_2"), nextCursor = "page_2"))
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertFalse(syncHome())

            assertEquals(listOf("evt_1"), eventDao.chapterEventIds(CHAPTER))
            assertNull(eventDao.observeEvent("evt_2").first())
            assertEquals(
                "Cached",
                eventDao
                    .observeEvent("evt_1")
                    .first()
                    ?.event
                    ?.title,
            )
        }

    @Test
    fun eventGoneFromTheListIsDeletedWithItsSessions() =
        runTest {
            setHomeChapter()
            eventDao.upsertEvents(listOf(eventDto("evt_1").toGraph(), eventDto("evt_2").toGraph()))
            eventDao.replaceChapterList(CHAPTER, listOf("evt_1", "evt_2"), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            sessionDao.upsertSessions("evt_2", listOf(sessionDto("ses_1", eventId = "evt_2").toEntities()))
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))
            api.sessions.enqueue(noSessions())

            assertTrue(syncHome())

            assertEquals(listOf("evt_1"), eventDao.chapterEventIds(CHAPTER))
            assertNull(eventDao.observeEvent("evt_2").first())
            assertTrue(sessionDao.observeSessions("evt_2").first().isEmpty())
        }

    @Test
    fun goneEventListedByAnotherChapterStaysAndLeavesOnlyThisList() =
        runTest {
            setHomeChapter()
            eventDao.upsertEvents(listOf(eventDto("evt_1").toGraph(), eventDto("evt_2").toGraph()))
            eventDao.replaceChapterList(CHAPTER, listOf("evt_1", "evt_2"), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            eventDao.replaceChapterList(OTHER_CHAPTER, listOf("evt_2"), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))
            api.chapterEvents.enqueue(page(listOf("evt_2"), nextCursor = null))
            api.sessions.enqueue(noSessions())
            api.sessions.enqueue(noSessions())

            assertTrue(syncHome())

            assertEquals(listOf("evt_1"), eventDao.chapterEventIds(CHAPTER))
            assertEquals(listOf("evt_2"), eventDao.chapterEventIds(OTHER_CHAPTER))
            assertNotNull(eventDao.observeEvent("evt_2").first())
        }

    @Test
    fun emptyRemoteListKeepsEverythingAndSucceeds() =
        runTest {
            setHomeChapter()
            eventDao.upsertEvent(eventDto("evt_1").toGraph())
            eventDao.replaceChapterList(CHAPTER, listOf("evt_1"), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            api.chapterEvents.enqueue(page(emptyList(), nextCursor = null))

            assertTrue(syncHome())

            assertEquals(listOf("evt_1"), eventDao.chapterEventIds(CHAPTER))
            assertNotNull(eventDao.observeEvent("evt_1").first())
        }

    @Test
    fun upcomingEventSessionsAreStored() =
        runTest {
            setHomeChapter()
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))
            api.sessions.enqueue(sessionsPage(sessionDto("ses_1", eventId = "evt_1")))

            assertTrue(syncHome())

            assertEquals(listOf("ses_1"), sessionDao.observeSessions("evt_1").first().map { it.session.id })
        }

    @Test
    fun endedEventSessionsAreNotRequested() =
        runTest {
            setHomeChapter()
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null, endsAt = ENDED))

            // No sessions reply is queued, so a request would fail the sync. Success shows none was made.
            assertTrue(syncHome())

            assertTrue(sessionDao.observeSessions("evt_1").first().isEmpty())
        }

    @Test
    fun failedSessionFetchReturnsFalseKeepsTheListAndStoresTheNextEvent() =
        runTest {
            setHomeChapter()
            api.chapterEvents.enqueue(page(listOf("evt_1", "evt_2"), nextCursor = null))
            api.sessions.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            api.sessions.enqueue(sessionsPage(sessionDto("ses_2", eventId = "evt_2")))

            assertFalse(syncHome())

            assertEquals(listOf("evt_1", "evt_2"), eventDao.chapterEventIds(CHAPTER))
            assertTrue(sessionDao.observeSessions("evt_1").first().isEmpty())
            assertEquals(listOf("ses_2"), sessionDao.observeSessions("evt_2").first().map { it.session.id })
        }

    @Test
    fun homeAndCachedChapterBothSync() =
        runTest {
            setHomeChapter()
            eventDao.replaceChapterList(OTHER_CHAPTER, emptyList(), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))
            api.chapterEvents.enqueue(page(listOf("evt_2"), nextCursor = null))
            api.sessions.enqueue(noSessions())
            api.sessions.enqueue(noSessions())

            assertTrue(syncHome())

            assertEquals(listOf("evt_1"), eventDao.chapterEventIds(CHAPTER))
            assertEquals(listOf("evt_2"), eventDao.chapterEventIds(OTHER_CHAPTER))
        }

    @Test
    fun homeChapterThatIsAlsoCachedSyncsOnce() =
        runTest {
            setHomeChapter()
            eventDao.replaceChapterList(CHAPTER, emptyList(), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            // Only one page is queued. A second sync of the same chapter would find no reply and fail.
            api.chapterEvents.enqueue(page(listOf("evt_1"), nextCursor = null))
            api.sessions.enqueue(noSessions())

            assertTrue(syncHome())

            assertEquals(listOf("evt_1"), eventDao.chapterEventIds(CHAPTER))
        }

    @Test
    fun noHomeAndNoCachedChapterReturnsTrueWithoutRequests() =
        runTest {
            // Nothing is queued, so any request would fail the sync.
            assertTrue(syncHome())
        }

    @Test
    fun oneChapterFailingStillSyncsTheOtherAndReturnsFalse() =
        runTest {
            setHomeChapter()
            eventDao.replaceChapterList(OTHER_CHAPTER, emptyList(), nextCursor = null, syncedAt = Instant.parse(OLD_SYNC))
            api.chapterEvents.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            api.chapterEvents.enqueue(page(listOf("evt_2"), nextCursor = null))
            api.sessions.enqueue(noSessions())

            assertFalse(syncHome())

            assertEquals(listOf("evt_2"), eventDao.chapterEventIds(OTHER_CHAPTER))
        }

    private suspend fun setHomeChapter() {
        preferences.setHomeChapterId(CHAPTER)
    }

    private suspend fun syncHome(): Boolean = repository.syncWith(synchronizer)

    private fun page(
        ids: List<String>,
        nextCursor: String?,
        endsAt: String = UPCOMING,
    ): NetworkResult<PageDto<EventDto>> = NetworkResult.Success(PageDto(items = ids.map { eventDto(it, endsAt = Instant.parse(endsAt)) }, nextCursor = nextCursor))

    private fun noSessions(): NetworkResult<ItemsDto<SessionDto>> = NetworkResult.Success(ItemsDto(items = emptyList()))

    private fun sessionsPage(vararg sessions: SessionDto): NetworkResult<ItemsDto<SessionDto>> = NetworkResult.Success(ItemsDto(items = sessions.toList()))

    private fun eventDto(
        id: String,
        title: String = "Kotlin Night",
        endsAt: Instant = Instant.parse(UPCOMING),
    ) = EventDto(
        id = id,
        chapterId = CHAPTER,
        title = title,
        description = "Talks and pizza",
        startsAt = Instant.parse("2099-01-22T17:00:00Z"),
        endsAt = endsAt,
        doorsOpenAt = Instant.parse("2099-01-22T16:30:00Z"),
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
        startsAt = Instant.parse("2099-01-22T17:30:00Z"),
        endsAt = Instant.parse("2099-01-22T18:00:00Z"),
        speakers = emptyList(),
        room = null,
        poll = null,
    )

    private companion object {
        const val CHAPTER = "chp_nairobi"
        const val OTHER_CHAPTER = "chp_mombasa"
        const val OLD_SYNC = "2026-01-01T00:00:00Z"
        const val UPCOMING = "2099-01-22T19:30:00Z"
        const val ENDED = "2000-01-22T19:30:00Z"
    }
}
