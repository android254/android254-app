package ke.kotlinke.android254.feature.events.impl.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.time.Instant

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

fun selectedWeekRow(selectedDate: LocalDate): Int {
    val firstOfMonth = LocalDate(selectedDate.year, selectedDate.month, 1)
    val firstDayOffset = (firstOfMonth.dayOfWeek.ordinal + 1) % 7
    return (firstDayOffset + selectedDate.day - 1) / 7
}

fun loadWindow(selectedDate: LocalDate): EventsDateRange {
    val start = selectedDate.moveMonth(-1).let { LocalDate(it.year, it.month, 1) }
    val end = selectedDate.moveMonth(1).let { LocalDate(it.year, it.month, it.daysInMonth()) }
    return EventsDateRange(start, end)
}

data class EventsDaySummary(
    val eventCount: Int,
    val hasWorkshop: Boolean,
)

fun daySummaries(
    events: List<Event>,
    workshopEventIds: Set<EventId>,
    filter: EventsTimeFilter,
    now: Instant,
): Map<LocalDate, EventsDaySummary> =
    events
        .filter { it.matches(filter, now) }
        .groupBy { it.startsAt.toEatDate() }
        .mapValues { (_, dayEvents) ->
            EventsDaySummary(
                eventCount = dayEvents.size,
                hasWorkshop = dayEvents.any { it.id in workshopEventIds },
            )
        }

fun nextEventDate(
    events: List<Event>,
    after: LocalDate,
    filter: EventsTimeFilter,
    now: Instant,
): LocalDate? =
    events
        .filter { it.matches(filter, now) }
        .map { it.startsAt.toEatDate() }
        .filter { it > after }
        .minOrNull()

private fun Event.matches(
    filter: EventsTimeFilter,
    now: Instant,
): Boolean =
    when (filter) {
        EventsTimeFilter.Upcoming -> endsAt >= now
        EventsTimeFilter.Past -> endsAt < now
    }

fun filteredEvents(
    events: List<Event>,
    selectedDate: LocalDate,
    filter: EventsTimeFilter,
    now: Instant,
): List<Event> = events.filter { it.startsAt.toEatDate() == selectedDate && it.matches(filter, now) }

fun workshopEventIds(
    sessionsByEvent: Map<EventId, List<Session>>,
): Set<EventId> = sessionsByEvent.filterValues { sessions -> sessions.any { it.format == SessionFormat.Workshop } }.keys

private fun isLeapYear(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
