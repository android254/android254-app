package ke.kotlinke.android254.core.testing.fixtures

import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.rules.SeatStatus
import ke.kotlinke.android254.core.domain.rules.eventPhase
import ke.kotlinke.android254.core.domain.rules.seatStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class EventFixturesTest {
    @Test
    fun `each event has the seat status its fixture is meant to show`() {
        assertEquals(SeatStatus.FewLeft(10), seatStatus(Fixtures.meetup))
        assertEquals(SeatStatus.Full, seatStatus(Fixtures.fullEvent))
        assertEquals(SeatStatus.Unlimited, seatStatus(Fixtures.openEvent))
    }

    @Test
    fun `the online event is held online`() {
        assertIs<EventLocation.Online>(Fixtures.onlineEvent.location)
    }

    @Test
    fun `the cancelled event is in the cancelled phase at any time`() {
        assertEquals(Phase.Cancelled, eventPhase(Fixtures.cancelledEvent, Instant.parse("2027-01-01T00:00:00Z")))
        assertEquals(Phase.Cancelled, eventPhase(Fixtures.cancelledEvent, Instant.parse("2020-01-01T00:00:00Z")))
    }

    @Test
    fun `the past event has ended by the start of 2027`() {
        assertEquals(Phase.Ended, eventPhase(Fixtures.pastEvent, Instant.parse("2027-01-01T00:00:00Z")))
    }

    @Test
    fun `event and session IDs are unique`() {
        assertEquals(
            Fixtures.events.size,
            Fixtures.events
                .map { it.id }
                .toSet()
                .size,
        )
        assertEquals(
            Fixtures.meetupSessions.size,
            Fixtures.meetupSessions
                .map { it.id }
                .toSet()
                .size,
        )
    }

    @Test
    fun `every meetup session belongs to the meetup and they run in start order`() {
        Fixtures.meetupSessions.forEach { assertEquals(Fixtures.meetup.id, it.eventId) }

        val starts = Fixtures.meetupSessions.map { it.startsAt }
        assertEquals(starts.sorted(), starts)
    }

    @Test
    fun `the meetup schedule has a talk, a panel and a break`() {
        val formats = Fixtures.meetupSessions.map { it.format }.toSet()

        assertTrue(Fixtures.meetupSessions.size >= 4)
        assertTrue(SessionFormat.Talk in formats)
        assertTrue(SessionFormat.Panel in formats)
        assertTrue(SessionFormat.Break in formats)
    }

    @Test
    fun `every event is held by a chapter in the fixtures`() {
        val chapterIds = Fixtures.chapters.map { it.id }.toSet()

        Fixtures.events.forEach { assertTrue(it.chapterId in chapterIds, "${it.id} chapter") }
    }

    @Test
    fun `the meetup ticket belongs to the meetup and another member also has one`() {
        assertEquals(Fixtures.meetup.id, Fixtures.meTicket.eventId)
        assertTrue(Fixtures.tickets.any { it.eventId == Fixtures.meetup.id && it != Fixtures.meTicket })
    }

    @Test
    fun `a speaker linked to a member points to a fixture member`() {
        val memberIds = Fixtures.members.map { it.id }.toSet()

        Fixtures.speakers.mapNotNull { it.memberId }.forEach { assertTrue(it in memberIds, "speaker member") }
    }
}
