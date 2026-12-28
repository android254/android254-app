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

class EventDaoTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val dao = database.eventDao()

    private val venue =
        VenueEntity(
            id = "kasha-hub",
            name = "Kasha Hub",
            address = "Kilimani, Nairobi",
            directions = null,
            wifiNetwork = null,
            wifiPassword = null,
            mapUrl = null,
        )

    private val hostSponsor = SponsorEntity("acme", "Acme", "https://img.example.com/acme.png", null, null)
    private val supportSponsor = SponsorEntity("globex", "Globex", "https://img.example.com/globex.png", null, null)

    private val alice = MemberSummaryEntity("m3", "Alice", "alice", null)
    private val bob = MemberSummaryEntity("m1", "Bob", "bob", "https://img.example.com/bob.png")
    private val carol = MemberSummaryEntity("m2", "Carol", "carol", null)

    private val inPerson =
        EventEntity(
            id = "event-1",
            chapterId = "nairobi",
            title = "Kotlin Night",
            description = "Talks and pizza",
            startsAt = Instant.fromEpochMilliseconds(1_774_000_000_000L),
            endsAt = Instant.fromEpochMilliseconds(1_774_010_000_000L),
            doorsOpenAt = Instant.fromEpochMilliseconds(1_773_995_000_000L),
            venueId = venue.id,
            joinUrl = null,
            capacity = 80,
            attendeeCount = 42,
            sessionCount = 3,
            status = "Scheduled",
            coverImageUrl = null,
        )

    private val inPersonGraph =
        EventGraph(
            event = inPerson,
            venue = venue,
            sponsors = listOf(hostSponsor to "Host", supportSponsor to "Support"),
            attendees = listOf(alice, bob, carol),
        )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun attendeesReadBackWithTheirTagsInOrder() =
        runTest {
            val tagged = alice.copy(tags = listOf(MemberSummaryTag("mentor", "Mentor"), MemberSummaryTag("gde", "GDE")))
            dao.upsertEvent(inPersonGraph.copy(attendees = listOf(tagged, bob)))

            val details = dao.observeEvent(inPerson.id).first()

            assertEquals(listOf(tagged, bob), details?.attendees)
        }

    @Test
    fun upsertedGraphReadsBackWithVenueSponsorsAndAttendees() =
        runTest {
            dao.upsertEvent(inPersonGraph)

            val details = dao.observeEvent(inPerson.id).first()

            assertEquals(inPerson, details?.event)
            assertEquals(venue, details?.venue)
            assertEquals(
                listOf(SponsoredBy(hostSponsor, "Host"), SponsoredBy(supportSponsor, "Support")),
                details?.sponsors,
            )
            assertEquals(listOf(alice, bob, carol), details?.attendees)
        }

    @Test
    fun onlineEventWithoutVenueReadsBackWithNullVenue() =
        runTest {
            val online =
                inPerson.copy(
                    id = "event-online",
                    venueId = null,
                    joinUrl = "https://meet.example.com/kotlin-night",
                )

            dao.upsertEvent(EventGraph(online, venue = null, sponsors = emptyList(), attendees = emptyList()))

            val details = dao.observeEvent(online.id).first()

            assertEquals(online, details?.event)
            assertNull(details?.venue)
            assertEquals(emptyList(), details?.sponsors)
            assertEquals(emptyList(), details?.attendees)
        }

    @Test
    fun reupsertWithFewerSponsorsLeavesOnlyTheNewOnes() =
        runTest {
            dao.upsertEvent(inPersonGraph)

            dao.upsertEvent(inPersonGraph.copy(sponsors = listOf(supportSponsor to "Support")))

            val details = dao.observeEvent(inPerson.id).first()

            assertEquals(listOf(SponsoredBy(supportSponsor, "Support")), details?.sponsors)
        }

    @Test
    fun unknownIdEmitsNull() =
        runTest {
            assertNull(dao.observeEvent("missing").first())
        }

    @Test
    fun upsertSponsorsThenSponsorByIdReadsTheRowBack() =
        runTest {
            dao.upsertSponsors(listOf(hostSponsor))

            assertEquals(hostSponsor, dao.sponsorById(hostSponsor.id))
            assertNull(dao.sponsorById("spn_unknown"))
        }
}
