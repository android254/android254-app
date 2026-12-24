package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class EventModelTest {
    private val start = Instant.parse("2027-01-22T15:00:00Z")
    private val end = Instant.parse("2027-01-22T18:00:00Z")

    private val venue =
        Venue(
            id = VenueId("ven_01"),
            name = "Kasha Hub",
            address = "Westlands, Nairobi",
            directions = null,
            wifi = null,
            mapUrl = null,
        )

    @Test
    fun `an event that ends before it starts is rejected`() {
        assertFailsWith<IllegalArgumentException> { event(startsAt = end, endsAt = start) }
    }

    @Test
    fun `an event with negative capacity is rejected`() {
        assertFailsWith<IllegalArgumentException> { event(capacity = -1) }
    }

    @Test
    fun `an event with a negative going count is rejected`() {
        assertFailsWith<IllegalArgumentException> { event(goingCount = -1) }
    }

    @Test
    fun `an event whose doors open after it starts is rejected`() {
        assertFailsWith<IllegalArgumentException> { event(doorsOpenAt = start + 1.minutes) }
    }

    @Test
    fun `an event whose doors open when it starts is valid`() {
        event(doorsOpenAt = start)
    }

    @Test
    fun `an event that ends when it starts is valid`() {
        event(startsAt = start, endsAt = start)
    }

    @Test
    fun `an online event with no capacity is valid`() {
        event(location = EventLocation.Online(joinUrl = "https://meet.example.com/android254"), capacity = null)
    }

    @Test
    fun `a session that ends before it starts is rejected`() {
        assertFailsWith<IllegalArgumentException> { session(startsAt = end, endsAt = start) }
    }

    @Test
    fun `a session that ends when it starts is valid`() {
        session(startsAt = start, endsAt = start)
    }

    private fun event(
        startsAt: Instant = start,
        endsAt: Instant = end,
        doorsOpenAt: Instant = startsAt,
        location: EventLocation = EventLocation.InPerson(venue = venue),
        capacity: Int? = 120,
        goingCount: Int = 85,
    ) = Event(
        id = EventId("evt_2701"),
        chapterId = ChapterId("chp_nairobi"),
        title = "Android254 January meetup",
        description = "Compose, coroutines and a lightning round.",
        startsAt = startsAt,
        endsAt = endsAt,
        doorsOpenAt = doorsOpenAt,
        location = location,
        capacity = capacity,
        attendees = CappedList(items = emptyList<MemberSummary>(), totalCount = goingCount),
        sessionCount = 6,
        status = EventStatus.Scheduled,
        sponsors = emptyList(),
        coverImageUrl = null,
    )

    private fun session(
        startsAt: Instant,
        endsAt: Instant,
    ) = Session(
        id = SessionId("ses_01"),
        eventId = EventId("evt_2701"),
        title = "Compose state without tears",
        description = "Where state lives and why.",
        format = SessionFormat.Talk,
        startsAt = startsAt,
        endsAt = endsAt,
        speakers =
            listOf(
                Speaker(
                    id = SpeakerId("spk_01"),
                    name = "Wanjiru Kamau",
                    headline = null,
                    company = null,
                    avatarUrl = null,
                    bio = null,
                    memberId = null,
                ),
            ),
        room = "Hall A",
        poll = null,
    )
}
