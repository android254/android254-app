package ke.kotlinke.android254.core.local.events

import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class EventDaoWindowTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.eventDao()

    private val windowStart = Instant.fromEpochMilliseconds(1_774_000_000_000L)
    private val windowEnd = Instant.fromEpochMilliseconds(1_774_086_400_000L)
    private val syncedAt = Instant.fromEpochMilliseconds(1_773_000_000_000L)

    private val member = MemberSummaryEntity("m1", "Bob", "bob", null)

    private fun event(
        id: String,
        chapterId: String = "nairobi",
        startsAt: Instant,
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

    private fun graph(event: EventEntity) = EventGraph(event, venue = null, sponsors = emptyList(), attendees = listOf(member))

    private suspend fun windowIds(chapterId: String = "nairobi"): List<String> =
        dao
            .observeChapterEventsBetween(chapterId, windowStart, windowEnd)
            .first()
            .map { it.event.id }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun returnsOnlyTheChaptersEventsInsideTheBoundsInStartOrder() =
        runTest {
            val inside =
                listOf(
                    event("first", startsAt = windowStart),
                    event("middle", startsAt = Instant.fromEpochMilliseconds(1_774_040_000_000L)),
                    event("last", startsAt = Instant.fromEpochMilliseconds(1_774_085_000_000L)),
                    event("boundary-end", startsAt = windowEnd),
                    event("before", startsAt = Instant.fromEpochMilliseconds(1_773_999_999_000L)),
                    event("other-chapter", chapterId = "mombasa", startsAt = windowStart),
                )
            dao.upsertEvents(inside.map { graph(it) })
            dao.replaceChapterList(
                "nairobi",
                listOf("last", "boundary-end", "before", "first", "middle"),
                nextCursor = null,
                syncedAt = syncedAt,
            )
            dao.replaceChapterList("mombasa", listOf("other-chapter"), nextCursor = null, syncedAt = syncedAt)

            assertEquals(listOf("first", "middle", "last"), windowIds())
        }

    @Test
    fun includesAnEventExactlyAtFromAndExcludesOneExactlyAtTo() =
        runTest {
            dao.upsertEvents(
                listOf(
                    graph(event("at-from", startsAt = windowStart)),
                    graph(event("at-to", startsAt = windowEnd)),
                ),
            )
            dao.replaceChapterList(
                "nairobi",
                listOf("at-to", "at-from"),
                nextCursor = null,
                syncedAt = syncedAt,
            )

            assertEquals(listOf("at-from"), windowIds())
        }

    @Test
    fun breaksStartTimeTiesByIdAndNotByChapterPosition() =
        runTest {
            dao.upsertEvents(
                listOf(
                    graph(event("b-same", startsAt = windowStart)),
                    graph(event("a-same", startsAt = windowStart)),
                ),
            )
            dao.replaceChapterList("nairobi", listOf("b-same", "a-same"), nextCursor = null, syncedAt = syncedAt)

            assertEquals(listOf("a-same", "b-same"), windowIds())
        }

    @Test
    fun emitsAnEventUpsertedIntoTheChapterListInTheNextEmission() =
        runTest {
            dao.upsertEvent(graph(event("existing", startsAt = windowStart)))
            dao.replaceChapterList("nairobi", listOf("existing"), nextCursor = null, syncedAt = syncedAt)

            val emissions = Channel<List<String>>(Channel.UNLIMITED)
            backgroundScope.launch {
                dao.observeChapterEventsBetween("nairobi", windowStart, windowEnd).collect { events ->
                    emissions.send(events.map { it.event.id })
                }
            }
            assertEquals(listOf("existing"), emissions.receive())

            val added = event("added", startsAt = Instant.fromEpochMilliseconds(1_774_050_000_000L))
            dao.upsertEvent(graph(added))
            dao.replaceChapterList(
                "nairobi",
                listOf("existing", "added"),
                nextCursor = null,
                syncedAt = syncedAt,
            )

            var latest = emissions.receive()
            while (latest != listOf("existing", "added")) {
                latest = emissions.receive()
            }
            assertEquals(listOf("existing", "added"), latest)
        }
}
