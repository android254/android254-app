package ke.kotlinke.android254.feature.events.impl.detail

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.rules.SeatStatus
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.ui.components.StatTileTone
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventDetailPresentationTest {
    @Test
    fun `stats preserve capacity and clamp seats at zero`() {
        val detail = eventStats(Fixtures.meetup)
        assertEquals(100, detail.capacity)
        assertEquals("90", detail.going)
        assertEquals("10", detail.seatsLeft)

        val full = eventStats(Fixtures.meetup.copy(attendees = Fixtures.meetup.attendees.copy(totalCount = 140)))
        assertEquals("0", full.seatsLeft)
        assertEquals("—", eventStats(Fixtures.openEvent).seatsLeft)
    }

    @Test
    fun `EAT formatting is stable across UTC date boundaries`() {
        val sameDay =
            formatEatDateTime(
                kotlin.time.Instant.parse("2027-01-23T06:30:00Z"),
                kotlin.time.Instant.parse("2027-01-23T10:30:00Z"),
            )
        assertEquals("Sat, 23 Jan 2027", sameDay.date)
        assertEquals("9:30 AM – 1:30 PM EAT", sameDay.time)

        val crossesEATDate =
            formatEatDateTime(
                kotlin.time.Instant.parse("2027-01-23T20:30:00Z"),
                kotlin.time.Instant.parse("2027-01-23T22:00:00Z"),
            )
        assertEquals("Sat, 23 Jan 2027", crossesEATDate.date)
        assertEquals("Sun, 24 Jan 2027 · 11:30 PM – 1:00 AM EAT", crossesEATDate.time)
    }

    @Test
    fun `venue optional fields are safe and online location has no in-person detail`() {
        val venue = inPersonVenue(Fixtures.meetup.location)
        assertEquals("Westlands Tech Hub", venue?.name)
        val emptyOptionalFields = inPersonVenue(EventLocation.InPerson(Fixtures.techHub.copy(directions = null, wifi = null, mapUrl = null)))
        assertNull(emptyOptionalFields?.mapUrl)
        assertNull(inPersonVenue(Fixtures.onlineEvent.location))
    }

    @Test
    fun `an online event says how to get its link until the viewer has it`() {
        val online = EventDetailUiState.Content(Fixtures.onlineEvent)
        val noLink = online.copy(event = Fixtures.onlineEvent.copy(location = EventLocation.Online(null)))

        assertEquals(OnlineHint.RsvpFirst, onlineHint(online))
        assertNull(onlineHint(online.copy(rsvp = RsvpStatus.Going)))
        assertEquals(OnlineHint.LinkMissing, onlineHint(noLink.copy(rsvp = RsvpStatus.Going)))
        assertEquals(OnlineHint.LinkMissing, onlineHint(noLink.copy(isOrganiser = true)))
        assertNull(onlineHint(online.copy(hasEnded = true)))
        assertNull(onlineHint(EventDetailUiState.Content(Fixtures.meetup)))
    }

    @Test
    fun `an online event shows its seats only when it has a limit`() {
        val limited = EventDetailUiState.Content(Fixtures.onlineEvent.copy(capacity = 12))

        assertFalse(EventDetailUiState.Content(Fixtures.onlineEvent).showsSeats)
        assertTrue(limited.showsSeats)
        assertTrue(EventDetailUiState.Content(Fixtures.meetup.copy(capacity = null)).showsSeats)
    }

    @Test
    fun `a waitlisted viewer of an online event gets no link and no hint`() {
        val waitlisted = EventDetailUiState.Content(Fixtures.onlineEvent.copy(capacity = 12), rsvp = RsvpStatus.Waitlisted(1))

        assertNull(waitlisted.joinUrl)
        assertNull(onlineHint(waitlisted))
    }

    @Test
    fun `share text leaves out the place for an online event`() {
        assertEquals(
            "${Fixtures.meetup.title} · Sat, 23 Jan 2027, 9:00 AM EAT · Android254",
            eventShareText(Fixtures.meetup.copy(location = Fixtures.onlineEvent.location)),
        )
    }

    @Test
    fun `sponsor attribution preserves host and support labels`() {
        assertEquals(listOf("Host", "Support"), sponsorAttributions(Fixtures.meetup.sponsors).map { it.role.name })
        assertEquals(emptyList(), sponsorAttributions(emptyList()))
    }

    @Test
    fun `optional speaker details are omitted when absent or blank`() {
        val speaker = Fixtures.meetupSessions.flatMap { it.speakers }.first()

        assertEquals("Android engineer, Savaricom", speakerSubtitle(speaker.copy(headline = "Android engineer", company = "Savaricom")))
        assertNull(speakerSubtitle(speaker.copy(headline = null, company = null)))
        assertNull(speakerSubtitle(speaker.copy(headline = " ", company = "")))
    }

    @Test
    fun `unavailable or missing sponsor logo falls back to sponsor name`() {
        assertEquals("Savanna Cloud", sponsorFallbackLabel("Savanna Cloud", "https://logo.invalid/logo.png", logoUnavailable = true))
        assertEquals("Savanna Cloud", sponsorFallbackLabel("Savanna Cloud", "", logoUnavailable = false))
        assertNull(sponsorFallbackLabel("", "https://logo.invalid/logo.png", logoUnavailable = true))
    }

    @Test
    fun `badge is the first match in priority order`() {
        val scheduled = EventStatus.Scheduled
        val none = RsvpStatus.NotResponded
        assertEquals(EventDetailBadge.Cancelled, eventBadge(EventStatus.Cancelled, none, SeatStatus.Available(50)))
        assertEquals(EventDetailBadge.Going, eventBadge(scheduled, RsvpStatus.Going, SeatStatus.Available(50)))
        assertEquals(EventDetailBadge.Waitlisted, eventBadge(scheduled, RsvpStatus.Waitlisted(1), SeatStatus.Full))
        assertEquals(EventDetailBadge.Full, eventBadge(scheduled, none, SeatStatus.Full))
        assertEquals(EventDetailBadge.FewSeats, eventBadge(scheduled, none, SeatStatus.FewLeft(10)))
        assertEquals(EventDetailBadge.Open, eventBadge(scheduled, none, SeatStatus.Available(50)))
        assertEquals(EventDetailBadge.Open, eventBadge(scheduled, none, SeatStatus.Unlimited))
    }

    @Test
    fun `a going viewer at a full event is still going`() {
        assertEquals(EventDetailBadge.Going, eventBadge(EventStatus.Scheduled, RsvpStatus.Going, SeatStatus.Full))
    }

    @Test
    fun `a cancelled event shows cancelled even when the viewer is going`() {
        assertEquals(EventDetailBadge.Cancelled, eventBadge(EventStatus.Cancelled, RsvpStatus.Going, SeatStatus.Full))
    }

    @Test
    fun `seats left tone follows the seat status`() {
        assertEquals(StatTileTone.Warning, seatsLeftTone(SeatStatus.FewLeft(5)))
        assertEquals(StatTileTone.Error, seatsLeftTone(SeatStatus.Full))
        assertEquals(StatTileTone.Neutral, seatsLeftTone(SeatStatus.Available(50)))
        assertEquals(StatTileTone.Neutral, seatsLeftTone(SeatStatus.Unlimited))
    }

    @Test
    fun `an ended event speaks in the past tense`() {
        val scheduled = EventStatus.Scheduled
        val full = SeatStatus.Full

        assertEquals(EventDetailBadge.Organised, eventBadge(scheduled, RsvpStatus.Going, full, isOrganiser = true, hasEnded = true))
        assertEquals(EventDetailBadge.Attended, eventBadge(scheduled, RsvpStatus.Going, full, hasEnded = true))
        assertEquals(EventDetailBadge.WasWaitlisted, eventBadge(scheduled, RsvpStatus.Waitlisted(1), full, hasEnded = true))
        assertEquals(EventDetailBadge.Ended, eventBadge(scheduled, RsvpStatus.NotResponded, full, hasEnded = true))
        assertEquals(EventDetailBadge.Ended, eventBadge(scheduled, RsvpStatus.Cancelled, SeatStatus.FewLeft(2), hasEnded = true))
        assertEquals(EventDetailBadge.Ended, eventBadge(scheduled, RsvpStatus.NotResponded, SeatStatus.Available(50), hasEnded = true))
    }

    @Test
    fun `a cancelled event stays cancelled after its end`() {
        assertEquals(EventDetailBadge.Cancelled, eventBadge(EventStatus.Cancelled, RsvpStatus.Going, SeatStatus.Full, isOrganiser = true, hasEnded = true))
    }
}
