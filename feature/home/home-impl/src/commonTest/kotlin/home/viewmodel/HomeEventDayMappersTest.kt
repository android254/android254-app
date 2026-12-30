package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.time.Eat
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class HomeEventDayMappersTest {
    private val event = Fixtures.meetup
    private val sessions = Fixtures.meetupSessions

    private fun eat(
        day: Int,
        hour: Int,
        minute: Int,
    ) = LocalDateTime(2027, 1, day, hour, minute).toInstant(Eat)

    private fun eventDay(
        rsvp: RsvpStatus = RsvpStatus.Going,
        now: Instant = eat(23, 8, 30),
        event: Event = this.event,
    ) = toHomeEventDay(event, rsvp, Fixtures.meTicket, sessions, now)

    @Test
    fun `is null when the member is waitlisted`() {
        assertNull(eventDay(rsvp = RsvpStatus.Waitlisted(position = 1)))
    }

    @Test
    fun `is null when the member has not responded`() {
        assertNull(eventDay(rsvp = RsvpStatus.NotResponded))
    }

    @Test
    fun `is null for an online event`() {
        assertNull(eventDay(event = Fixtures.onlineEvent, now = Fixtures.onlineEvent.startsAt))
    }

    @Test
    fun `is null the day before`() {
        assertNull(eventDay(now = eat(22, 12, 0)))
    }

    @Test
    fun `has nothing on and the opening talk next before the first session`() {
        val day = assertNotNull(eventDay(now = eat(23, 8, 30)))

        assertNull(day.now)
        assertEquals(Fixtures.openingTalk.id.value, day.next?.sessionId)
        assertEquals(event.doorsOpenAt, day.doorsOpenAt)
        assertEquals(Fixtures.meTicket.qrPayload, day.ticket?.qrPayload)
    }

    @Test
    fun `shows what an organiser picked as on now whatever the planned times say`() {
        val phases = mapOf(Fixtures.openingTalk.id to Phase.Ended, Fixtures.teaBreak.id to Phase.Ended, Fixtures.testingPanel.id to Phase.Live)
        val picked = sessions.map { it.copy(pickedPhase = phases[it.id] ?: Phase.Upcoming) }

        val day = assertNotNull(toHomeEventDay(event, RsvpStatus.Going, Fixtures.meTicket, picked, eat(23, 9, 20)))

        assertEquals(Fixtures.testingPanel.id.value, day.now?.sessionId)
        assertEquals(Fixtures.onDeviceTalk.id.value, day.next?.sessionId)
    }

    @Test
    fun `has the talk on and the break next during the opening talk`() {
        val day = assertNotNull(eventDay(now = eat(23, 9, 20)))

        assertEquals(Fixtures.openingTalk.id.value, day.now?.sessionId)
        assertEquals(Fixtures.teaBreak.id.value, day.next?.sessionId)
        assertFalse(day.next!!.opens)
        assertEquals(true, day.now?.opens)
    }

    @Test
    fun `has the break on instead of the talk once the talk ends`() {
        val day = assertNotNull(eventDay(now = eat(23, 9, 45)))

        assertEquals(Fixtures.teaBreak.id.value, day.now?.sessionId)
    }

    @Test
    fun `has neither on nor next after the last session`() {
        val day = assertNotNull(eventDay(now = eat(23, 12, 0)))

        assertNull(day.now)
        assertNull(day.next)
    }

    @Test
    fun `names the host sponsor even when a support sponsor is listed first`() {
        val supportFirst = event.copy(sponsors = event.sponsors.reversed())

        val day = assertNotNull(eventDay(event = supportFirst))

        assertEquals("Twiga Cloud Services", day.host?.name)
    }

    @Test
    fun `has no host when no sponsor hosts the event`() {
        val supportOnly = event.copy(sponsors = listOf(EventSponsor(sponsor = Fixtures.pwaniLabs, role = SponsorRole.Support)))

        val day = assertNotNull(eventDay(event = supportOnly))

        assertNull(day.host)
    }

    @Test
    fun `the ticket has the check-in time only while the member is checked in`() {
        fun checkedInAt(ticket: Ticket) = assertNotNull(toHomeEventDay(event, RsvpStatus.Going, ticket, sessions, eat(23, 9, 45))?.ticket).checkedInAt

        val scannedAt = eat(23, 9, 41)

        assertEquals(scannedAt, checkedInAt(Fixtures.meTicket.copy(checkedInAt = scannedAt)))
        assertNull(checkedInAt(Fixtures.meTicket.copy(checkedInAt = null)))
    }

    @Test
    fun `keeps a member's ticket until the event ends`() {
        assertNotNull(eventDay(now = event.endsAt - 1.seconds)?.ticket)
        assertNull(assertNotNull(eventDay(now = event.endsAt)).ticket)
    }

    @Test
    fun `keeps an organiser's ticket until the event ends`() {
        fun organiserDay(now: Instant) = assertNotNull(toHomeEventDay(event, null, Fixtures.meTicket, sessions, now, isOrganiser = true))

        assertNotNull(organiserDay(event.endsAt - 1.seconds).ticket)
        assertNull(organiserDay(event.endsAt).ticket)
    }

    @Test
    fun `says the meetup has ended from its end time`() {
        assertEquals(false, eventDay(now = event.endsAt - 1.seconds)?.ended)
        assertEquals(true, eventDay(now = event.endsAt)?.ended)
    }

    @Test
    fun `changes at the end of the event once the last session is over`() {
        assertEquals(event.endsAt, nextEventDayChange(event, sessions, event.endsAt - 1.seconds))
    }

    @Test
    fun `changes at the start of the day before the day`() {
        assertEquals(eat(23, 0, 0), nextEventDayChange(event, sessions, eat(22, 12, 0)))
    }

    @Test
    fun `changes at the end of the current session during a session`() {
        assertEquals(Fixtures.openingTalk.endsAt, nextEventDayChange(event, sessions, eat(23, 9, 20)))
    }

    @Test
    fun `changes at midnight after the last session`() {
        assertEquals(eat(24, 0, 0), nextEventDayChange(event, sessions, eat(23, 12, 0)))
    }

    @Test
    fun `has no change left after the day`() {
        assertNull(nextEventDayChange(event, sessions, eat(24, 1, 0)))
    }
}
