package ke.kotlinke.android254.core.local.database

import ke.kotlinke.android254.core.local.events.EventEntity
import ke.kotlinke.android254.core.local.events.EventGraph
import ke.kotlinke.android254.core.local.support.RobolectricTests
import ke.kotlinke.android254.core.local.support.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

class DatabaseTransactionRunnerTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val runner: DatabaseTransactionRunner = RoomTransactionRunner(database)
    private val dao = database.eventDao()

    private val event =
        EventEntity(
            id = "event-1",
            chapterId = "nairobi",
            title = "Kotlin Night",
            description = "",
            startsAt = Instant.fromEpochMilliseconds(1_774_000_000_000L),
            endsAt = Instant.fromEpochMilliseconds(1_774_010_000_000L),
            doorsOpenAt = Instant.fromEpochMilliseconds(1_773_995_000_000L),
            venueId = null,
            joinUrl = "https://meet.example.com/kotlin-night",
            capacity = null,
            attendeeCount = 0,
            sessionCount = 0,
            status = "Scheduled",
            coverImageUrl = null,
        )

    private val graph = EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList())

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun blockThatThrowsRollsBackItsWrites() =
        runTest {
            assertFailsWith<IllegalStateException> {
                runner.inTransaction {
                    dao.upsertEvent(graph)
                    error("boom")
                }
            }

            assertNull(dao.observeEvent(event.id).first())
        }

    @Test
    fun blockThatReturnsKeepsItsWritesAndReturnsItsValue() =
        runTest {
            val result =
                runner.inTransaction {
                    dao.upsertEvent(graph)
                    "saved"
                }

            assertEquals("saved", result)
            assertNotNull(dao.observeEvent(event.id).first())
        }
}
