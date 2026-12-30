package ke.kotlinke.android254.core.data.organiser

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.WifiInfo
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.organiser.models.EventFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventStatusDomain
import ke.kotlinke.android254.core.network.events.EventLocationDto
import ke.kotlinke.android254.core.network.events.WifiInfoDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventDto
import ke.kotlinke.android254.core.network.organiser.models.ManagedEventStatusDto
import ke.kotlinke.android254.core.network.organiser.models.NewVenueDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.people.TopicDto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class OrganiserMappersTest {
    private val form =
        EventFormDomain(
            title = "March meetup",
            description = "Talks on testing.",
            chapterId = ChapterId("nairobi"),
            startsAt = Instant.parse("2027-03-20T06:00:00Z"),
            endsAt = Instant.parse("2027-03-20T09:00:00Z"),
            doorsOpenAt = null,
            place = EventPlaceDomain.SavedVenue(VenueId("ven_1")),
            capacity = null,
            topicIds = listOf(TopicId("compose")),
            organiserIds = listOf(MemberId("mem_2")),
            copiedFromEventId = EventId("evt_0"),
        )

    @Test
    fun aManagedEventKeepsItsStageTopicsAndOrganisers() {
        val event =
            ManagedEventDto(
                id = "evt_1",
                chapterId = "nairobi",
                title = "March meetup",
                description = "Talks on testing.",
                startsAt = form.startsAt,
                endsAt = form.endsAt,
                doorsOpenAt = form.startsAt,
                location = EventLocationDto.Online("https://meet.example.com"),
                capacity = null,
                goingCount = 4,
                status = ManagedEventStatusDto.SCHEDULED,
                coverImageUrl = "https://img.example.com/poster.jpg",
                topics = listOf(TopicDto("compose", "Compose")),
                organisers = listOf(MemberSummaryDto("mem_1", "Njeri Mwangi", "njeri", avatarUrl = null)),
            ).toDomain()

        assertEquals(ManagedEventStatusDomain.Published, event.status)
        assertEquals(EventLocation.Online("https://meet.example.com"), event.location)
        assertEquals("https://img.example.com/poster.jpg", event.posterUrl)
        assertEquals(listOf("Compose"), event.topics.map { it.name })
        assertEquals(listOf("Njeri Mwangi"), event.organisers.map { it.displayName })
    }

    @Test
    fun aSavedVenueIsSentByItsId() {
        val sent = form.toDto()

        assertEquals("IN_PERSON", sent.locationType)
        assertEquals("ven_1", sent.venueId)
        assertNull(sent.newVenue)
        assertNull(sent.joinUrl)
        assertEquals("evt_0", sent.copiedFromEventId)
    }

    @Test
    fun aNewVenueIsSentInFull() {
        val sent = form.copy(place = EventPlaceDomain.NewVenue("Hub", "Westlands", "Third floor", mapUrl = null)).toDto()

        assertEquals(NewVenueDto("Hub", "Westlands", "Third floor", mapUrl = null), sent.newVenue)
        assertNull(sent.venueId)
    }

    @Test
    fun wifiIsSentEvenWhenItIsClearedSoTheVenuesIsUsedAgain() {
        assertEquals(WifiInfoDto("Guest", "today"), form.copy(wifi = WifiInfo("Guest", "today")).toDto().wifi)
        assertEquals(WifiInfoDto("", ""), form.copy(wifi = null).toDto().wifi)
    }

    @Test
    fun anOnlineMeetupIsSentWithItsLink() {
        val sent = form.copy(place = EventPlaceDomain.Online("https://meet.example.com")).toDto()

        assertNull(sent.wifi)
        assertEquals("ONLINE", sent.locationType)
        assertEquals("https://meet.example.com", sent.joinUrl)
        assertNull(sent.venueId)
    }
}
