package ke.kotlinke.android254.feature.events.impl.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.minus
import kotlinx.datetime.plus

enum class EventsCalendarMode {
    Week,
    Month,
}

enum class EventsTimeFilter {
    Upcoming,
    Past,
}

data class EventsDateRange(
    val start: LocalDate,
    val endInclusive: LocalDate,
)

fun LocalDate.startOfSundayWeek(): LocalDate {
    // DayOfWeek is ordered Monday through Sunday, so Sunday maps to zero.
    val daysSinceSunday = (dayOfWeek.ordinal + 1) % 7
    return minus(DatePeriod(days = daysSinceSunday))
}

fun LocalDate.moveCalendar(
    mode: EventsCalendarMode,
    direction: Int,
): LocalDate =
    when (mode) {
        EventsCalendarMode.Week -> plus(DatePeriod(days = direction * 7))
        EventsCalendarMode.Month -> moveMonth(direction)
    }

fun LocalDate.moveMonth(direction: Int): LocalDate {
    val zeroBasedMonth = year * 12 + month.ordinal + direction
    val nextYear = zeroBasedMonth / 12
    val nextMonthIndex = zeroBasedMonth - nextYear * 12
    val nextMonth = Month.entries[nextMonthIndex]
    val lastDay = LocalDate(nextYear, nextMonth, 1).daysInMonth()
    return LocalDate(nextYear, nextMonth, day.coerceAtMost(lastDay))
}

fun LocalDate.daysInMonth(): Int =
    when (month) {
        Month.FEBRUARY -> {
            if (isLeapYear(year)) {
                29
            } else {
                28
            }
        }

        Month.APRIL, Month.JUNE, Month.SEPTEMBER, Month.NOVEMBER -> {
            30
        }

        else -> {
            31
        }
    }

fun visibleCalendarDates(
    selectedDate: LocalDate,
    mode: EventsCalendarMode,
): List<LocalDate> =
    when (mode) {
        EventsCalendarMode.Week -> {
            (0..6).map { selectedDate.startOfSundayWeek().plus(DatePeriod(days = it)) }
        }

        EventsCalendarMode.Month -> {
            val firstOfMonth = LocalDate(selectedDate.year, selectedDate.month, 1)
            val gridStart = firstOfMonth.startOfSundayWeek()
            val firstDayOffset = (firstOfMonth.dayOfWeek.ordinal + 1) % 7
            val rows = (firstDayOffset + firstOfMonth.daysInMonth() + 6) / 7
            (0 until rows * 7).map { gridStart.plus(DatePeriod(days = it)) }
        }
    }

fun visibleDateRange(
    selectedDate: LocalDate,
    mode: EventsCalendarMode,
): EventsDateRange {
    val dates = visibleCalendarDates(selectedDate, mode)
    return EventsDateRange(dates.first(), dates.last())
}

fun eventStartsInRange(
    event: Event,
    range: EventsDateRange,
): Boolean = event.startsAt.toEatDate() in range.start..range.endInclusive

fun visibleRangeCoverage(
    events: List<Event>,
    range: EventsDateRange,
    endOfPaginationReached: Boolean,
): Boolean = events.any { it.startsAt.toEatDate() > range.endInclusive } || endOfPaginationReached

sealed interface EventsPageCoverageDecision {
    data object Covered : EventsPageCoverageDecision

    data object Waiting : EventsPageCoverageDecision

    data object Blocked : EventsPageCoverageDecision

    data class LoadNext(
        val index: Int,
    ) : EventsPageCoverageDecision
}

fun nextPageCoverageDecision(
    events: List<Event>,
    range: EventsDateRange,
    refreshLoading: Boolean,
    refreshError: Boolean,
    appendLoading: Boolean,
    appendError: Boolean,
    endOfPaginationReached: Boolean,
): EventsPageCoverageDecision =
    when {
        refreshError || appendError -> EventsPageCoverageDecision.Blocked
        refreshLoading || appendLoading -> EventsPageCoverageDecision.Waiting
        visibleRangeCoverage(events, range, endOfPaginationReached) -> EventsPageCoverageDecision.Covered
        else -> EventsPageCoverageDecision.LoadNext(events.size)
    }

fun filteredEvents(
    events: List<Event>,
    selectedDate: LocalDate,
    filter: EventsTimeFilter,
    now: kotlin.time.Instant,
): List<Event> =
    events.filter { event ->
        val matchesDate = event.startsAt.toEatDate() == selectedDate
        val matchesTime =
            when (filter) {
                EventsTimeFilter.Upcoming -> event.endsAt >= now
                EventsTimeFilter.Past -> event.endsAt < now
            }
        matchesDate && matchesTime
    }

fun workshopEventIds(
    sessionsByEvent: Map<ke.kotlinke.android254.core.domain.ids.EventId, List<Session>>,
): Set<ke.kotlinke.android254.core.domain.ids.EventId> = sessionsByEvent.filterValues { sessions -> sessions.any { it.format == SessionFormat.Workshop } }.keys

private fun isLeapYear(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
