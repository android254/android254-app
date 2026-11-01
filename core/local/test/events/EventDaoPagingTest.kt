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
import kotlin.test.assertNull
import kotlin.time.Instant

class EventDaoPagingTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.eventDao()

    private val startsAt = Instant.fromEpochMilliseconds(1_774_000_000_000L)
    private val later = Instant.fromEpochMilliseconds(1_774_500_000_000L)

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
    fun pagesOnlyTheRequestedChapterInStartTimeThenIdOrder() =
        runTest {
            dao.upsertEvent(graph(event("b-same-start")))
            dao.upsertEvent(graph(event("a-same-start")))
            dao.upsertEvent(graph(event("late", startsAt = later)))
            dao.upsertEvent(graph(event("other-chapter", chapterId = "mombasa")))

            assertEquals(listOf("a-same-start", "b-same-start", "late"), pagedIds("nairobi"))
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
    fun clearEventsEmptiesThePagedList() =
        runTest {
            dao.upsertEvent(graph(event("one"), sponsors = listOf(sponsor to "Host")))
            dao.upsertEvent(graph(event("two")))

            dao.clearEvents()

            assertEquals(emptyList(), pagedIds("nairobi"))
        }
}
