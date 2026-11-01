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

class SessionDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val eventDao = database.eventDao()
    private val dao = database.sessionDao()

    private val event =
        EventEntity(
            id = "event-1",
            chapterId = "nairobi",
            title = "Kotlin Night",
            description = "Talks and pizza",
            startsAt = Instant.fromEpochMilliseconds(1_774_000_000_000L),
            endsAt = Instant.fromEpochMilliseconds(1_774_010_000_000L),
            doorsOpenAt = Instant.fromEpochMilliseconds(1_773_995_000_000L),
            venueId = null,
            joinUrl = "https://meet.example.com/kotlin-night",
            capacity = null,
            attendeeCount = 0,
            sessionCount = 3,
            status = "Scheduled",
            coverImageUrl = null,
        )

    private val sponsor = SponsorEntity("acme", "Acme", "https://img.example.com/acme.png", null, null)

    private val ada = SpeakerEntity("s1", "Ada", "Android lead", "Acme", null, null, "m1")
    private val grace = SpeakerEntity("s2", "Grace", null, null, null, null, null)
    private val linus = SpeakerEntity("s3", "Linus", null, null, null, null, null)

    private fun session(
        id: String,
        startsAt: Long,
        pollOpen: Boolean? = null,
        pollSponsorId: String? = null,
    ) = SessionEntity(
        id = id,
        eventId = event.id,
        title = "Session $id",
        description = "About $id",
        format = "Talk",
        startsAt = Instant.fromEpochMilliseconds(startsAt),
        endsAt = Instant.fromEpochMilliseconds(startsAt + 1_800_000L),
        room = "Hall A",
        pollOpen = pollOpen,
        pollSponsorId = pollSponsorId,
    )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun sessionsReadBackOrderedByStartThenIdWithSpeakersInGivenOrder() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            val later = session("b", startsAt = 1_774_003_000_000L)
            val earlierTieA = session("a", startsAt = 1_774_001_000_000L)
            val earlierTieB = session("c", startsAt = 1_774_001_000_000L)

            dao.upsertSessions(
                event.id,
                listOf(
                    later to listOf(linus),
                    earlierTieB to listOf(grace, ada),
                    earlierTieA to emptyList(),
                ),
            )

            val sessions = dao.observeSessions(event.id).first()

            assertEquals(listOf("a", "c", "b"), sessions.map { it.session.id })
            assertEquals(listOf(grace.id, ada.id), sessions[1].speakers.map { it.id })
            assertEquals(emptyList(), sessions[0].speakers)
            assertEquals(listOf(linus), sessions[2].speakers)
        }

    @Test
    fun pollSponsorResolvesWhenSet() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = listOf(sponsor to "Host"), attendees = emptyList()))
            dao.upsertSessions(
                event.id,
                listOf(session("poll", startsAt = 1_774_001_000_000L, pollOpen = true, pollSponsorId = sponsor.id) to emptyList()),
            )

            val read = dao.observeSession("poll").first()

            assertEquals(sponsor, read?.pollSponsor)
            assertEquals(true, read?.session?.pollOpen)
        }

    @Test
    fun secondUpsertLeavesOnlyTheNewSessions() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            dao.upsertSessions(
                event.id,
                listOf(
                    session("a", startsAt = 1_774_001_000_000L) to listOf(ada),
                    session("b", startsAt = 1_774_002_000_000L) to listOf(grace),
                ),
            )

            dao.upsertSessions(event.id, listOf(session("c", startsAt = 1_774_003_000_000L) to listOf(linus)))

            val sessions = dao.observeSessions(event.id).first()

            assertEquals(listOf("c"), sessions.map { it.session.id })
            assertEquals(listOf(linus), sessions.single().speakers)
        }

    @Test
    fun deletingEventEmptiesItsSessions() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            dao.upsertSessions(event.id, listOf(session("a", startsAt = 1_774_001_000_000L) to listOf(ada)))

            eventDao.deleteEvent(event.id)

            assertEquals(emptyList(), dao.observeSessions(event.id).first())
        }

    @Test
    fun unknownSessionEmitsNull() =
        runTest {
            assertNull(dao.observeSession("missing").first())
        }
}
