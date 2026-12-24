package ke.kotlinke.android254.core.local.events

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class EventDaoDeleteTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.eventDao()
    private val sessionDao = database.sessionDao()

    private val startsAt = Instant.fromEpochMilliseconds(1_774_000_000_000L)
    private val member = MemberSummaryEntity("m1", "Bob", "bob", null)
    private val speaker = SpeakerEntity("s1", "Ada", null, null, null, bio = null, memberId = null)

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

    private fun session(
        id: String,
        eventId: String,
    ) = SessionEntity(
        id = id,
        eventId = eventId,
        title = "Talk $id",
        description = "",
        format = "Talk",
        startsAt = startsAt,
        endsAt = startsAt,
        room = null,
        pollOpen = null,
        pollSponsorId = null,
    )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun deleteEventsByIdsRemovesTheNamedEventsAndTheirSessionsAndMemberships() =
        runTest {
            dao.upsertEvents(listOf(graph("a"), graph("b"), graph("c")))
            dao.replaceChapterList("nairobi", listOf("a", "b", "c"), nextCursor = null, syncedAt = startsAt)
            sessionDao.upsertSession(session("talk-a", "a"), listOf(speaker))
            sessionDao.upsertSession(session("talk-b", "b"), listOf(speaker))

            dao.deleteEventsByIds(listOf("a", "b"))

            assertNull(dao.observeEvent("a").first())
            assertNull(dao.observeEvent("b").first())
            assertEquals(listOf("c"), dao.chapterEventIds("nairobi"))
            assertEquals(emptyList(), sessionDao.observeSessions("a").first())
            assertEquals(emptyList(), sessionDao.observeSessions("b").first())
            assertNull(sessionDao.observeSession("talk-a").first())
            assertNull(sessionDao.observeSession("talk-b").first())
        }

    @Test
    fun deleteEventsByIdsIgnoresUnknownIds() =
        runTest {
            dao.upsertEvent(graph("a"))
            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = null, syncedAt = startsAt)

            dao.deleteEventsByIds(listOf("missing", "a", "also-missing"))

            assertNull(dao.observeEvent("a").first())
            assertEquals(emptyList(), dao.chapterEventIds("nairobi"))
        }

    @Test
    fun deleteEventsByIdsWithNoIdsLeavesEverythingCached() =
        runTest {
            dao.upsertEvent(graph("a"))

            dao.deleteEventsByIds(emptyList())

            assertEquals(
                "a",
                dao
                    .observeEvent("a")
                    .first()
                    ?.event
                    ?.id,
            )
        }

    @Test
    fun chapterEventIdsReturnsIdsInPositionOrder() =
        runTest {
            dao.upsertEvents(listOf(graph("late"), graph("early"), graph("middle")))
            dao.replaceChapterList("nairobi", listOf("early", "middle", "late"), nextCursor = null, syncedAt = startsAt)

            assertEquals(listOf("early", "middle", "late"), dao.chapterEventIds("nairobi"))
        }

    @Test
    fun chapterEventIdsIsEmptyForAnUnknownChapter() =
        runTest {
            dao.upsertEvent(graph("a"))
            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = null, syncedAt = startsAt)

            assertEquals(emptyList(), dao.chapterEventIds("mombasa"))
        }

    @Test
    fun cachedChapterIdsIsEmptyOnANewDatabase() =
        runTest {
            assertEquals(emptyList(), dao.cachedChapterIds())
        }

    @Test
    fun cachedChapterIdsReturnsEachChapterOnceAfterTwoReplaces() =
        runTest {
            dao.upsertEvents(listOf(graph("a"), graph("b", chapterId = "mombasa")))
            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = null, syncedAt = startsAt)
            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = null, syncedAt = startsAt)
            dao.replaceChapterList("mombasa", listOf("b"), nextCursor = null, syncedAt = startsAt)

            assertEquals(listOf("mombasa", "nairobi"), dao.cachedChapterIds())
        }

    @Test
    fun listedEventIdsReturnsAnEventHeldByAnotherChapter() =
        runTest {
            dao.upsertEvent(graph("a", chapterId = "mombasa"))
            dao.replaceChapterList("mombasa", listOf("a"), nextCursor = null, syncedAt = startsAt)

            assertEquals(listOf("a"), dao.listedEventIds(listOf("a")))
        }

    @Test
    fun listedEventIdsLeavesOutAnEventInNoList() =
        runTest {
            dao.upsertEvents(listOf(graph("a"), graph("loose")))
            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = null, syncedAt = startsAt)

            assertEquals(listOf("a"), dao.listedEventIds(listOf("a", "loose")))
        }

    @Test
    fun listedEventIdsIsEmptyForEmptyIds() =
        runTest {
            dao.upsertEvent(graph("a"))
            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = null, syncedAt = startsAt)

            assertEquals(emptyList(), dao.listedEventIds(emptyList()))
        }

    @Test
    fun deleteEventEmitsNullAndLeavesOtherEventsLinked() =
        runTest {
            val sponsor = SponsorEntity("acme", "Acme", "https://img.example.com/acme.png", null, null)
            dao.upsertEvent(EventGraph(event("doomed"), null, listOf(sponsor to "Host"), listOf(member)))
            dao.upsertEvent(EventGraph(event("kept"), null, listOf(sponsor to "Support"), listOf(member)))

            dao.deleteEvent("doomed")

            assertNull(dao.observeEvent("doomed").first())
            assertEquals(
                listOf(SponsoredBy(sponsor, "Support")),
                dao.observeEvent("kept").first()?.sponsors,
            )
        }

    @Test
    fun sponsorOfDeletedEventCanBeLinkedToAnotherEvent() =
        runTest {
            val sponsor = SponsorEntity("acme", "Acme", "https://img.example.com/acme.png", null, null)
            dao.upsertEvent(EventGraph(event("doomed"), null, listOf(sponsor to "Host"), listOf(member)))
            dao.deleteEvent("doomed")

            dao.upsertEvent(EventGraph(event("fresh"), null, listOf(sponsor to "Host"), listOf(member)))

            assertEquals(
                listOf(SponsoredBy(sponsor, "Host")),
                dao.observeEvent("fresh").first()?.sponsors,
            )
        }
}
