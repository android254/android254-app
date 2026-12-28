package ke.kotlinke.android254.feature.events.impl.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Instant

class EventsCalendarTest {
    @Test
    fun `selected week row is the first row for a date in the first week`() {
        assertEquals(0, selectedWeekRow(LocalDate(2026, Month.AUGUST, 1)))
    }

    @Test
    fun `selected week row is a middle row for a date in the middle of a six-row month`() {
        assertEquals(3, selectedWeekRow(LocalDate(2026, Month.AUGUST, 20)))
    }

    @Test
    fun `selected week row is the last row for a date in the last week of a six-row month`() {
        assertEquals(5, selectedWeekRow(LocalDate(2026, Month.AUGUST, 31)))
    }

    @Test
    fun `week begins on Sunday and includes seven dates`() {
        val dates = visibleCalendarDates(LocalDate(2027, Month.JANUARY, 24), EventsCalendarMode.Week)

        assertEquals(LocalDate(2027, Month.JANUARY, 24), dates.first())
        assertEquals(LocalDate(2027, Month.JANUARY, 30), dates.last())
    }

    @Test
    fun `month grid includes leading and trailing week dates`() {
        val dates = visibleCalendarDates(LocalDate(2024, Month.FEBRUARY, 12), EventsCalendarMode.Month)

        assertEquals(LocalDate(2024, Month.JANUARY, 28), dates.first())
        assertEquals(LocalDate(2024, Month.MARCH, 2), dates.last())
        assertEquals(35, dates.size)
    }

    @Test
    fun `month navigation clamps the day to the end of a shorter month`() {
        assertEquals(LocalDate(2027, Month.FEBRUARY, 28), LocalDate(2027, Month.JANUARY, 31).moveCalendar(EventsCalendarMode.Month, 1))
        assertEquals(LocalDate(2028, Month.FEBRUARY, 29), LocalDate(2028, Month.JANUARY, 31).moveCalendar(EventsCalendarMode.Month, 1))
        assertEquals(LocalDate(2027, Month.JANUARY, 28), LocalDate(2027, Month.FEBRUARY, 28).moveCalendar(EventsCalendarMode.Month, -1))
        assertEquals(LocalDate(2028, Month.JANUARY, 29), LocalDate(2028, Month.FEBRUARY, 29).moveCalendar(EventsCalendarMode.Month, -1))
    }

    @Test
    fun `month navigation keeps the day across a year boundary and back`() {
        assertEquals(LocalDate(2028, Month.JANUARY, 15), LocalDate(2027, Month.DECEMBER, 15).moveCalendar(EventsCalendarMode.Month, 1))
        assertEquals(LocalDate(2027, Month.DECEMBER, 15), LocalDate(2028, Month.JANUARY, 15).moveCalendar(EventsCalendarMode.Month, -1))
    }

    @Test
    fun `week navigation moves by seven days in both directions`() {
        assertEquals(LocalDate(2027, Month.JANUARY, 31), LocalDate(2027, Month.JANUARY, 24).moveCalendar(EventsCalendarMode.Week, 1))
        assertEquals(LocalDate(2027, Month.JANUARY, 17), LocalDate(2027, Month.JANUARY, 24).moveCalendar(EventsCalendarMode.Week, -1))
    }

    @Test
    fun `EAT conversion places events on the Nairobi date`() {
        assertEquals(LocalDate(2027, Month.JANUARY, 2), Instant.parse("2027-01-01T22:30:00Z").toEatDate())
        assertEquals(LocalDate(2027, Month.JANUARY, 1), Instant.parse("2027-01-01T20:59:00Z").toEatDate())
    }

    @Test
    fun `window spans the previous month to the next month for a mid-year date`() {
        val window = loadWindow(LocalDate(2027, Month.JUNE, 15))

        assertEquals(LocalDate(2027, Month.MAY, 1), window.start)
        assertEquals(LocalDate(2027, Month.JULY, 31), window.endInclusive)
    }

    @Test
    fun `window crosses back over the year boundary in January`() {
        val window = loadWindow(LocalDate(2027, Month.JANUARY, 10))

        assertEquals(LocalDate(2026, Month.DECEMBER, 1), window.start)
        assertEquals(LocalDate(2027, Month.FEBRUARY, 28), window.endInclusive)
    }

    @Test
    fun `window crosses forward over the year boundary in December`() {
        val window = loadWindow(LocalDate(2027, Month.DECEMBER, 20))

        assertEquals(LocalDate(2027, Month.NOVEMBER, 1), window.start)
        assertEquals(LocalDate(2028, Month.JANUARY, 31), window.endInclusive)
    }

    @Test
    fun `day summaries count only events matching the filter`() {
        val now = Instant.parse("2027-01-24T10:00:00Z")
        val past = eventAt(Fixtures.meetup, Instant.parse("2027-01-24T05:00:00Z"))
        val upcoming = eventAt(Fixtures.openEvent, Instant.parse("2027-01-24T12:00:00Z"))
        val workshopIds = setOf(upcoming.id)
        val date = LocalDate(2027, Month.JANUARY, 24)

        val upcomingSummary = daySummaries(listOf(past, upcoming), workshopIds, EventsTimeFilter.Upcoming, now)
        val pastSummary = daySummaries(listOf(past, upcoming), workshopIds, EventsTimeFilter.Past, now)

        assertEquals(mapOf(date to EventsDaySummary(eventCount = 1, hasWorkshop = true)), upcomingSummary)
        assertEquals(mapOf(date to EventsDaySummary(eventCount = 1, hasWorkshop = false)), pastSummary)
    }

    @Test
    fun `next event date is the earliest later date with a matching event`() {
        val now = Instant.parse("2027-01-24T10:00:00Z")
        val later = eventAt(Fixtures.meetup, Instant.parse("2027-02-03T09:00:00Z"))
        val latest = eventAt(Fixtures.openEvent, Instant.parse("2027-02-20T09:00:00Z"))
        val earlier = eventAt(Fixtures.pastEvent, Instant.parse("2027-01-20T09:00:00Z"))
        val date = LocalDate(2027, Month.JANUARY, 24)

        assertEquals(
            LocalDate(2027, Month.FEBRUARY, 3),
            nextEventDate(listOf(latest, later, earlier), date, EventsTimeFilter.Upcoming, now),
        )
        assertNull(nextEventDate(listOf(earlier), date, EventsTimeFilter.Upcoming, now))
        assertNull(nextEventDate(listOf(later), date, EventsTimeFilter.Past, now))
    }

    @Test
    fun `next event date skips a cancelled earlier event`() {
        val now = Instant.parse("2027-01-24T10:00:00Z")
        val cancelled = eventAt(Fixtures.cancelledEvent, Instant.parse("2027-02-03T09:00:00Z"))
        val scheduled = eventAt(Fixtures.meetup, Instant.parse("2027-02-10T09:00:00Z"))

        assertEquals(
            LocalDate(2027, Month.FEBRUARY, 10),
            nextEventDate(listOf(cancelled, scheduled), LocalDate(2027, Month.JANUARY, 24), EventsTimeFilter.Upcoming, now),
        )
    }

    @Test
    fun `next event date is null when the only later event is cancelled`() {
        val now = Instant.parse("2027-01-24T10:00:00Z")
        val cancelled = eventAt(Fixtures.cancelledEvent, Instant.parse("2027-02-03T09:00:00Z"))

        assertNull(nextEventDate(listOf(cancelled), LocalDate(2027, Month.JANUARY, 24), EventsTimeFilter.Upcoming, now))
    }

    @Test
    fun `day summary marks a day with only cancelled events and not a mixed day`() {
        val now = Instant.parse("2027-01-24T10:00:00Z")
        val cancelledDay = eventAt(Fixtures.cancelledEvent, Instant.parse("2027-02-03T09:00:00Z"))
        val mixedCancelled = eventAt(Fixtures.cancelledEvent.copy(id = EventId("mixed-cancelled")), Instant.parse("2027-02-04T09:00:00Z"))
        val mixedScheduled = eventAt(Fixtures.meetup, Instant.parse("2027-02-04T10:00:00Z"))

        val summaries = daySummaries(listOf(cancelledDay, mixedCancelled, mixedScheduled), emptySet(), EventsTimeFilter.Upcoming, now)

        assertTrue(summaries.getValue(LocalDate(2027, Month.FEBRUARY, 3)).allCancelled)
        assertFalse(summaries.getValue(LocalDate(2027, Month.FEBRUARY, 4)).allCancelled)
        assertEquals(2, summaries.getValue(LocalDate(2027, Month.FEBRUARY, 4)).eventCount)
    }

    @Test
    fun `upcoming keeps live and cancelled events while past starts after the end instant`() {
        val now = Instant.parse("2027-01-24T10:00:00Z")
        val live =
            Fixtures.meetup.copy(
                startsAt = now.minus(Duration.parse("1h")),
                endsAt = now,
                doorsOpenAt = now.minus(Duration.parse("90m")),
            )
        val cancelled =
            Fixtures.cancelledEvent.copy(
                startsAt = now,
                endsAt = now.plus(Duration.parse("1h")),
                doorsOpenAt = now.minus(Duration.parse("30m")),
            )
        val ended = Fixtures.pastEvent.copy(startsAt = now.minus(Duration.parse("2h")), endsAt = now.minus(Duration.parse("1ns")))
        val date = now.toEatDate()

        assertEquals(listOf(live, cancelled), filteredEvents(listOf(live, cancelled, ended), date, EventsTimeFilter.Upcoming, now))
        assertEquals(listOf(ended), filteredEvents(listOf(live, cancelled, ended), date, EventsTimeFilter.Past, now))
    }

    @Test
    fun `workshop markers require an actual workshop session`() {
        val workshop = Fixtures.openingTalk.copy(format = SessionFormat.Workshop)
        val ids = workshopEventIds(mapOf(workshop.eventId to listOf(workshop)))

        assertEquals(setOf(workshop.eventId), ids)
        assertTrue(workshopEventIds(mapOf(EventId("empty") to emptyList())).isEmpty())
    }
}

private fun eventAt(
    event: Event,
    startsAt: Instant,
): Event =
    event.copy(
        startsAt = startsAt,
        endsAt = startsAt + Duration.parse("1h"),
        doorsOpenAt = startsAt,
    )
