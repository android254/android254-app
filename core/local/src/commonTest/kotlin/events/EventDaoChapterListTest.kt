package ke.kotlinke.android254.core.local.events

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class EventDaoChapterListTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.eventDao()
    private val sessionDao = database.sessionDao()

    private val startsAt = Instant.fromEpochMilliseconds(1_774_000_000_000L)
    private val syncedAt = Instant.fromEpochMilliseconds(1_773_000_000_000L)
    private val resyncedAt = Instant.fromEpochMilliseconds(1_773_900_000_000L)

    private val member = MemberSummaryEntity("m1", "Bob", "bob", null)

    private fun event(
        id: String,
        chapterId: String = "nairobi",
    ) = EventEntity(
        id = id,
        chapterId = chapterId,
        title = "Event $id",
        description = "",
        startsAt = startsAt,
        endsAt = startsAt,
        doorsOpenAt = startsAt,
        venueId = null,
        joinUrl = "https://meet.example.com/$id",
        capacity = null,
        attendeeCount = 0,
        sessionCount = 0,
        status = "Scheduled",
        coverImageUrl = null,
    )

    private fun graph(
        id: String,
        chapterId: String = "nairobi",
    ) = EventGraph(event(id, chapterId), venue = null, sponsors = emptyList(), attendees = listOf(member))

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun clearChapterListEmptiesTheListButKeepsEventAndSessions() =
        runTest {
            dao.upsertEvent(graph("one"))
            sessionDao.upsertSessions(
                "one",
                listOf(
                    SessionEntity(
                        id = "talk",
                        eventId = "one",
                        title = "Talk",
                        description = "",
                        format = "Talk",
                        startsAt = startsAt,
                        endsAt = startsAt,
                        room = null,
                        pollOpen = null,
                        pollSponsorId = null,
                    ) to emptyList(),
                ),
            )
            dao.replaceChapterList("nairobi", listOf("one"), nextCursor = null, syncedAt = syncedAt)

            dao.clearChapterList("nairobi")

            assertEquals(emptyList(), dao.chapterEventIds("nairobi"))
            assertNotNull(dao.observeEvent("one").first())
            assertEquals(listOf("talk"), sessionDao.observeSessions("one").first().map { it.session.id })
        }

    @Test
    fun anotherChaptersListIsUntouchedByAClear() =
        runTest {
            dao.upsertEvents(listOf(graph("n1"), graph("m1-event", chapterId = "mombasa")))
            dao.replaceChapterList("nairobi", listOf("n1"), nextCursor = null, syncedAt = syncedAt)
            dao.replaceChapterList("mombasa", listOf("m1-event"), nextCursor = "next", syncedAt = syncedAt)

            dao.clearChapterList("nairobi")

            assertEquals(emptyList(), dao.chapterEventIds("nairobi"))
            assertEquals(listOf("m1-event"), dao.chapterEventIds("mombasa"))
            assertEquals(
                EventRemoteKeyEntity("mombasa", nextCursor = "next", lastSyncedAt = syncedAt),
                dao.remoteKey("mombasa"),
            )
        }

    @Test
    fun deletingAnEventRemovesItsMembershipFromTheList() =
        runTest {
            dao.upsertEvents(listOf(graph("a"), graph("b")))
            dao.replaceChapterList("nairobi", listOf("a", "b"), nextCursor = null, syncedAt = syncedAt)

            dao.deleteEvent("a")

            assertEquals(listOf("b"), dao.chapterEventIds("nairobi"))
        }

    @Test
    fun remoteKeyReadsBackCursorAndLastSyncedAt() =
        runTest {
            dao.upsertEvent(graph("a"))

            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = "cursor-1", syncedAt = syncedAt)
            assertEquals(
                EventRemoteKeyEntity("nairobi", nextCursor = "cursor-1", lastSyncedAt = syncedAt),
                dao.remoteKey("nairobi"),
            )

            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = null, syncedAt = resyncedAt)
            assertEquals(
                EventRemoteKeyEntity("nairobi", nextCursor = null, lastSyncedAt = resyncedAt),
                dao.remoteKey("nairobi"),
            )
        }

    @Test
    fun remoteKeyIsNullForAnUnknownChapter() =
        runTest {
            assertNull(dao.remoteKey("nowhere"))
        }
}
