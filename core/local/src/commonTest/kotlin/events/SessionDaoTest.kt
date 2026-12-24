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
    fun sessionInBothUpsertsKeepsItsIdAndReadsBackNewTitle() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            val original = session("a", startsAt = 1_774_001_000_000L)
            dao.upsertSessions(event.id, listOf(original to listOf(ada)))

            dao.upsertSessions(
                event.id,
                listOf(original.copy(title = "Renamed talk") to listOf(grace)),
            )

            val read = dao.observeSessions(event.id).first().single()
            assertEquals("a", read.session.id)
            assertEquals("Renamed talk", read.session.title)
            assertEquals(listOf(grace), read.speakers)
        }

    @Test
    fun sessionDroppedFromSecondPayloadIsGone() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            dao.upsertSessions(
                event.id,
                listOf(
                    session("a", startsAt = 1_774_001_000_000L) to listOf(ada),
                    session("b", startsAt = 1_774_002_000_000L) to listOf(grace),
                ),
            )

            dao.upsertSessions(event.id, listOf(session("a", startsAt = 1_774_001_000_000L) to listOf(ada)))

            assertEquals(listOf("a"), dao.observeSessions(event.id).first().map { it.session.id })
            assertNull(dao.observeSession("b").first())
        }

    @Test
    fun emptyPayloadRemovesAllOfTheEventsSessions() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            dao.upsertSessions(
                event.id,
                listOf(
                    session("a", startsAt = 1_774_001_000_000L) to listOf(ada),
                    session("b", startsAt = 1_774_002_000_000L) to listOf(grace),
                ),
            )

            dao.upsertSessions(event.id, emptyList())

            assertEquals(emptyList(), dao.observeSessions(event.id).first())
        }

    @Test
    fun otherEventsSessionsAreUntouched() =
        runTest {
            val otherEvent = event.copy(id = "event-2")
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            eventDao.upsertEvent(EventGraph(otherEvent, venue = null, sponsors = emptyList(), attendees = emptyList()))
            val otherSession = session("other", startsAt = 1_774_001_000_000L).copy(eventId = otherEvent.id)
            dao.upsertSessions(otherEvent.id, listOf(otherSession to listOf(linus)))
            dao.upsertSessions(event.id, listOf(session("a", startsAt = 1_774_001_000_000L) to listOf(ada)))

            dao.upsertSessions(event.id, emptyList())

            val other = dao.observeSessions(otherEvent.id).first().single()
            assertEquals("other", other.session.id)
            assertEquals(listOf(linus), other.speakers)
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
    fun upsertSessionLeavesTheEventsOtherSessionsAlone() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            dao.upsertSessions(
                event.id,
                listOf(
                    session("a", startsAt = 1_774_001_000_000L) to listOf(ada),
                    session("b", startsAt = 1_774_002_000_000L) to listOf(grace),
                ),
            )

            dao.upsertSession(session("c", startsAt = 1_774_003_000_000L), listOf(linus))

            val sessions = dao.observeSessions(event.id).first()
            assertEquals(listOf("a", "b", "c"), sessions.map { it.session.id })
            assertEquals(listOf(ada), sessions[0].speakers)
            assertEquals(listOf(grace), sessions[1].speakers)
            assertEquals(listOf(linus), sessions[2].speakers)
        }

    @Test
    fun upsertSessionUpdatesACachedSessionAndReplacesItsSpeakersInOrder() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            val original = session("a", startsAt = 1_774_001_000_000L)
            dao.upsertSessions(event.id, listOf(original to listOf(ada), session("b", startsAt = 1_774_002_000_000L) to listOf(linus)))

            dao.upsertSession(original.copy(title = "Renamed talk"), listOf(grace, ada))

            val read = dao.observeSession("a").first()!!
            assertEquals("Renamed talk", read.session.title)
            assertEquals(listOf(grace, ada), read.speakers)
            assertEquals(listOf("a", "b"), dao.observeSessions(event.id).first().map { it.session.id })
        }

    @Test
    fun upsertSessionReadsBackContentListsAndSpeakerTag() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            val tagged = ada.copy(tag = "Google Developer Expert")
            val rich =
                session("a", startsAt = 1_774_001_000_000L).copy(
                    topics = listOf(SessionTopicEntry("compose", "Compose", "Android", null), SessionTopicEntry("arch", "Architecture", null, "Layers")),
                    takeaways = listOf(SessionTakeawayEntry("One", "First"), SessionTakeawayEntry("Two", null)),
                    resources = listOf(SessionResourceEntry("SLIDES", "https://example.com/s", "PDF"), SessionResourceEntry("RECORDING", null, null)),
                )

            dao.upsertSessions(event.id, listOf(rich to listOf(tagged)))
            dao.upsertSession(rich, listOf(tagged))

            val read = dao.observeSession("a").first()!!
            assertEquals(rich.topics, read.session.topics)
            assertEquals(rich.takeaways, read.session.takeaways)
            assertEquals(rich.resources, read.session.resources)
            assertEquals("Google Developer Expert", read.speakers.single().tag)
        }

    @Test
    fun upsertSessionResolvesItsPollSponsor() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = listOf(sponsor to "Host"), attendees = emptyList()))

            dao.upsertSession(session("poll", startsAt = 1_774_001_000_000L, pollOpen = true, pollSponsorId = sponsor.id), emptyList())

            assertEquals(sponsor, dao.observeSession("poll").first()?.pollSponsor)
        }

    @Test
    fun deleteSessionRemovesOnlyThatSessionAndItsSpeakerLinks() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            dao.upsertSessions(
                event.id,
                listOf(
                    session("a", startsAt = 1_774_001_000_000L) to listOf(ada),
                    session("b", startsAt = 1_774_002_000_000L) to listOf(grace),
                ),
            )

            dao.deleteSession("a")

            assertNull(dao.observeSession("a").first())
            val remaining = dao.observeSessions(event.id).first().single()
            assertEquals("b", remaining.session.id)
            assertEquals(listOf(grace), remaining.speakers)
        }

    @Test
    fun deleteUnknownSessionLeavesTheOthersCached() =
        runTest {
            eventDao.upsertEvent(EventGraph(event, venue = null, sponsors = emptyList(), attendees = emptyList()))
            dao.upsertSession(session("a", startsAt = 1_774_001_000_000L), listOf(ada))

            dao.deleteSession("missing")

            assertEquals(listOf("a"), dao.observeSessions(event.id).first().map { it.session.id })
        }

    @Test
    fun unknownSessionEmitsNull() =
        runTest {
            assertNull(dao.observeSession("missing").first())
        }
}
