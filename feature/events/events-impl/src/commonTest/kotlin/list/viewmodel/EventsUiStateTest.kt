package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.feature.events.impl.calendar.EventsCalendarMode
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class EventsUiStateTest {
    private val today = LocalDate(2027, 1, 24)
    private val now = Instant.parse("2027-01-24T08:00:00Z")

    @Test
    fun `an organiser is organising until the event ends and organised it afterwards`() {
        val event = Fixtures.meetup

        assertEquals(CompactEventBadge.Organising, compactEventBadge(event, isOrganiser = true, rsvped = false, now = event.endsAt))
        assertEquals(CompactEventBadge.Organised, compactEventBadge(event, isOrganiser = true, rsvped = false, now = event.endsAt + 1.seconds))
    }

    @Test
    fun `a member's RSVP badge turns past tense once the event ends`() {
        val event = Fixtures.meetup

        assertEquals(CompactEventBadge.Rsvpd, compactEventBadge(event, isOrganiser = false, rsvped = true, now = event.endsAt))
        assertEquals(CompactEventBadge.RsvpdPast, compactEventBadge(event, isOrganiser = false, rsvped = true, now = event.endsAt + 1.seconds))
        assertEquals(null, compactEventBadge(event, isOrganiser = false, rsvped = false, now = event.endsAt + 1.seconds))
    }

    @Test
    fun `a cancelled event keeps its badges after its end`() {
        val event = Fixtures.meetup.copy(status = EventStatus.Cancelled)
        val after = event.endsAt + 1.seconds

        assertEquals(null, compactEventBadge(event, isOrganiser = true, rsvped = false, now = after))
        assertEquals(CompactEventBadge.Rsvpd, compactEventBadge(event, isOrganiser = false, rsvped = true, now = after))
    }

    @Test
    fun `dayLeadUp is Today on the same day`() {
        assertEquals(DayLeadUp.Today, dayLeadUp(today, today, isNextEventDate = false))
    }

    @Test
    fun `dayLeadUp is Tomorrow one day ahead`() {
        assertEquals(DayLeadUp.Tomorrow, dayLeadUp(LocalDate(2027, 1, 25), today, isNextEventDate = false))
    }

    @Test
    fun `dayLeadUp counts days from two to seven`() {
        assertEquals(DayLeadUp.InDays(3), dayLeadUp(LocalDate(2027, 1, 27), today, isNextEventDate = false))
        assertEquals(DayLeadUp.InDays(7), dayLeadUp(LocalDate(2027, 1, 31), today, isNextEventDate = false))
    }

    @Test
    fun `dayLeadUp is NextUp beyond seven days when it is the next event date`() {
        assertEquals(DayLeadUp.NextUp, dayLeadUp(LocalDate(2027, 2, 1), today, isNextEventDate = true))
    }

    @Test
    fun `dayLeadUp is null beyond seven days when it is not the next event date`() {
        assertEquals(null, dayLeadUp(LocalDate(2027, 2, 1), today, isNextEventDate = false))
    }

    @Test
    fun `dayLeadUp is null for a past date`() {
        assertEquals(null, dayLeadUp(LocalDate(2027, 1, 23), today, isNextEventDate = false))
    }

    @Test
    fun `state shows NextUp when the only upcoming event is ten days out and selected`() {
        val tenDaysOut =
            Fixtures.meetup.copy(
                startsAt = Instant.parse("2027-02-03T06:00:00Z"),
                endsAt = Instant.parse("2027-02-03T09:00:00Z"),
            )
        val state =
            EventsUiState(
                selectedDate = LocalDate(2027, 2, 3),
                calendarMode = EventsCalendarMode.Week,
                timeFilter = EventsTimeFilter.Upcoming,
                windowEvents = listOf(tenDaysOut),
                now = now,
            )
        assertEquals(DayLeadUp.NextUp, state.dayLeadUp)
    }
}
