package ke.kotlinke.android254.core.local.events

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.testing.asSnapshot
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

class EventDaoPagingTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.eventDao()
    private val sessionDao = database.sessionDao()

    private val startsAt = Instant.fromEpochMilliseconds(1_774_000_000_000L)
    private val later = Instant.fromEpochMilliseconds(1_774_500_000_000L)
    private val syncedAt = Instant.fromEpochMilliseconds(1_773_000_000_000L)
    private val resyncedAt = Instant.fromEpochMilliseconds(1_773_900_000_000L)

    private val sponsor = SponsorEntity("acme", "Acme", "https://img.example.com/acme.png", null, null)
    private val member = MemberSummaryEntity("m1", "Bob", "bob", null)

    private fun event(
        id: String,
        chapterId: String = "nairobi",
        startsAt: Instant = this.startsAt,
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
        event: EventEntity,
        sponsors: List<Pair<SponsorEntity, String>> = emptyList(),
    ) = EventGraph(event, venue = null, sponsors = sponsors, attendees = listOf(member))

    private suspend fun pagedIds(chapterId: String): List<String> =
        Pager(PagingConfig(pageSize = 2, enablePlaceholders = false)) { dao.pagingSource(chapterId) }
            .flow
            .asSnapshot()
            .map { it.event.id }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun pagesInChapterListOrderNotStartTime() =
        runTest {
            dao.upsertEvents(
                listOf(
                    graph(event("b-same-start")),
                    graph(event("a-same-start")),
                    graph(event("late", startsAt = later)),
                    graph(event("other-chapter", chapterId = "mombasa")),
                ),
            )

            dao.replaceChapterList(
                "nairobi",
                eventIds = listOf("late", "a-same-start", "b-same-start"),
                nextCursor = null,
                syncedAt = syncedAt,
            )

            assertEquals(listOf("late", "a-same-start", "b-same-start"), pagedIds("nairobi"))
        }

    @Test
    fun appendContinuesPositionsAfterTheLastOne() =
        runTest {
            dao.upsertEvents(listOf(graph(event("a")), graph(event("b")), graph(event("c"))))
            dao.replaceChapterList("nairobi", listOf("c"), nextCursor = "page-2", syncedAt = syncedAt)

            dao.appendToChapterList("nairobi", listOf("a", "b"), nextCursor = null)

            assertEquals(listOf("c", "a", "b"), pagedIds("nairobi"))
        }

    @Test
    fun clearChapterListEmptiesThePageButKeepsEventAndSessions() =
        runTest {
            dao.upsertEvent(graph(event("one")))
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

            assertEquals(emptyList(), pagedIds("nairobi"))
            assertNotNull(dao.observeEvent("one").first())
            assertEquals(listOf("talk"), sessionDao.observeSessions("one").first().map { it.session.id })
        }

    @Test
    fun anotherChaptersListIsUntouchedByAClear() =
        runTest {
            dao.upsertEvents(listOf(graph(event("n1")), graph(event("m1-event", chapterId = "mombasa"))))
            dao.replaceChapterList("nairobi", listOf("n1"), nextCursor = null, syncedAt = syncedAt)
            dao.replaceChapterList("mombasa", listOf("m1-event"), nextCursor = "next", syncedAt = syncedAt)

            dao.clearChapterList("nairobi")

            assertEquals(emptyList(), pagedIds("nairobi"))
            assertEquals(listOf("m1-event"), pagedIds("mombasa"))
            assertEquals(
                EventRemoteKeyEntity("mombasa", nextCursor = "next", lastSyncedAt = syncedAt),
                dao.remoteKey("mombasa"),
            )
        }

    @Test
    fun deletingAnEventRemovesItsMembershipFromTheList() =
        runTest {
            dao.upsertEvents(listOf(graph(event("a")), graph(event("b"))))
            dao.replaceChapterList("nairobi", listOf("a", "b"), nextCursor = null, syncedAt = syncedAt)

            dao.deleteEvent("a")

            assertEquals(listOf("b"), pagedIds("nairobi"))
        }

    @Test
    fun deleteEventEmitsNullAndLeavesOtherEventsLinked() =
        runTest {
            dao.upsertEvent(graph(event("doomed"), sponsors = listOf(sponsor to "Host")))
            dao.upsertEvent(graph(event("kept"), sponsors = listOf(sponsor to "Support")))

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
            dao.upsertEvent(graph(event("doomed"), sponsors = listOf(sponsor to "Host")))
            dao.deleteEvent("doomed")

            dao.upsertEvent(graph(event("fresh"), sponsors = listOf(sponsor to "Host")))

            assertEquals(
                listOf(SponsoredBy(sponsor, "Host")),
                dao.observeEvent("fresh").first()?.sponsors,
            )
        }

    @Test
    fun remoteKeyReadsBackCursorAndLastSyncedAt() =
        runTest {
            dao.upsertEvent(graph(event("a")))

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
    fun appendUpdatesCursorAndKeepsLastSyncedAt() =
        runTest {
            dao.upsertEvents(listOf(graph(event("a")), graph(event("b"))))
            dao.replaceChapterList("nairobi", listOf("a"), nextCursor = "cursor-1", syncedAt = syncedAt)

            dao.appendToChapterList("nairobi", listOf("b"), nextCursor = "cursor-2")

            assertEquals(
                EventRemoteKeyEntity("nairobi", nextCursor = "cursor-2", lastSyncedAt = syncedAt),
                dao.remoteKey("nairobi"),
            )
        }

    @Test
    fun remoteKeyIsNullForAnUnknownChapter() =
        runTest {
            assertNull(dao.remoteKey("nowhere"))
        }
}
