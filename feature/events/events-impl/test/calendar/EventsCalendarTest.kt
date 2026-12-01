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
import kotlin.test.assertTrue
import kotlin.time.Instant

class EventsCalendarTest {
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
    fun `month navigation clamps the day across month lengths and leap years`() {
        assertEquals(LocalDate(2027, Month.FEBRUARY, 28), LocalDate(2027, Month.JANUARY, 31).moveMonth(1))
        assertEquals(LocalDate(2028, Month.FEBRUARY, 29), LocalDate(2028, Month.JANUARY, 31).moveMonth(1))
        assertEquals(LocalDate(2027, Month.DECEMBER, 31), LocalDate(2028, Month.JANUARY, 31).moveMonth(-1))
    }

    @Test
    fun `EAT conversion places events on the Nairobi date`() {
        assertEquals(LocalDate(2027, Month.JANUARY, 2), Instant.parse("2027-01-01T22:30:00Z").toEatDate())
        assertEquals(LocalDate(2027, Month.JANUARY, 1), Instant.parse("2027-01-01T20:59:00Z").toEatDate())
    }

    @Test
    fun `range is covered only after a later EAT date or successful end of pagination`() {
        val range = EventsDateRange(LocalDate(2027, Month.JANUARY, 24), LocalDate(2027, Month.JANUARY, 30))
        val inRange = eventAt(Fixtures.meetup, Instant.parse("2027-01-30T20:59:00Z"))
        val nextDay = eventAt(Fixtures.openEvent, Instant.parse("2027-01-30T21:00:00Z"))

        assertFalse(visibleRangeCoverage(listOf(inRange), range, endOfPaginationReached = false))
        assertTrue(visibleRangeCoverage(listOf(inRange), range, endOfPaginationReached = true))
        assertTrue(visibleRangeCoverage(listOf(inRange, nextDay), range, endOfPaginationReached = false))
    }

    @Test
    fun `page coverage requests every page through the last in-range event and stops at the next date`() {
        val range = EventsDateRange(LocalDate(2027, Month.JANUARY, 24), LocalDate(2027, Month.JANUARY, 30))
        val firstPage = listOf(eventAt(Fixtures.meetup, Instant.parse("2027-01-24T09:00:00Z")))
        val secondPage =
            listOf(
                eventAt(Fixtures.openEvent, Instant.parse("2027-01-30T09:00:00Z")),
                eventAt(Fixtures.meetup.copy(id = EventId("same-day-second")), Instant.parse("2027-01-30T20:59:00Z")),
            )
        val boundaryPage = listOf(eventAt(Fixtures.pastEvent, Instant.parse("2027-01-30T21:00:00Z")))
        var loaded = firstPage
        var loads = 0
        var decision = nextPageCoverageDecision(loaded, range, false, false, false, false, false)

        while (decision is EventsPageCoverageDecision.LoadNext) {
            loads++
            loaded =
                loaded +
                if (loads == 1) {
                    secondPage
                } else {
                    boundaryPage
                }
            decision = nextPageCoverageDecision(loaded, range, false, false, false, false, false)
        }

        assertEquals(2, loads)
        assertEquals(EventsPageCoverageDecision.Covered, decision)
        assertEquals(firstPage + secondPage + boundaryPage, loaded)
        assertEquals(3, loaded.count { it.startsAt.toEatDate() in range.start..range.endInclusive })
    }

    @Test
    fun `page coverage waits during loads and blocks empty claims after errors`() {
        val range = EventsDateRange(LocalDate(2027, Month.JANUARY, 24), LocalDate(2027, Month.JANUARY, 30))

        assertEquals(
            EventsPageCoverageDecision.Waiting,
            nextPageCoverageDecision(emptyList(), range, false, false, true, false, false),
        )
        assertEquals(
            EventsPageCoverageDecision.Blocked,
            nextPageCoverageDecision(emptyList(), range, false, false, false, true, false),
        )
        assertEquals(
            EventsPageCoverageDecision.Covered,
            nextPageCoverageDecision(emptyList(), range, false, false, false, false, true),
        )
    }

    @Test
    fun `an active or failed append blocks a cached boundary from proving empty`() {
        val range = EventsDateRange(LocalDate(2027, Month.JANUARY, 24), LocalDate(2027, Month.JANUARY, 30))
        val boundary = eventAt(Fixtures.openEvent, Instant.parse("2027-01-30T21:00:00Z"))

        assertEquals(
            EventsPageCoverageDecision.Waiting,
            nextPageCoverageDecision(listOf(boundary), range, false, false, true, false, false),
        )
        assertEquals(
            EventsPageCoverageDecision.Blocked,
            nextPageCoverageDecision(listOf(boundary), range, false, false, false, true, false),
        )
    }

    @Test
    fun `upcoming keeps live and cancelled events while past starts after the end instant`() {
        val now = Instant.parse("2027-01-24T10:00:00Z")
        val live =
            Fixtures.meetup.copy(
                startsAt = now.minus(kotlin.time.Duration.parse("1h")),
                endsAt = now,
                doorsOpenAt = now.minus(kotlin.time.Duration.parse("90m")),
            )
        val cancelled =
            Fixtures.cancelledEvent.copy(
                startsAt = now,
                endsAt = now.plus(kotlin.time.Duration.parse("1h")),
                doorsOpenAt = now.minus(kotlin.time.Duration.parse("30m")),
            )
        val ended = Fixtures.pastEvent.copy(startsAt = now.minus(kotlin.time.Duration.parse("2h")), endsAt = now.minus(kotlin.time.Duration.parse("1ns")))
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
        endsAt = startsAt + kotlin.time.Duration.parse("1h"),
        doorsOpenAt = startsAt,
    )
