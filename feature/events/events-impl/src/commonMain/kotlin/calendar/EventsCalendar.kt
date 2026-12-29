package ke.kotlinke.android254.feature.events.impl.calendar

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.rules.hasEnded
import ke.kotlinke.android254.core.domain.time.toEatDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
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
        EventsCalendarMode.Month -> plus(direction, DateTimeUnit.MONTH)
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
            val lastOfMonth = firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
            val rows = (firstDayOffset + lastOfMonth.day + 6) / 7
            (0 until rows * 7).map { gridStart.plus(DatePeriod(days = it)) }
        }
    }

fun selectedWeekRow(selectedDate: LocalDate): Int {
    val firstOfMonth = LocalDate(selectedDate.year, selectedDate.month, 1)
    val firstDayOffset = (firstOfMonth.dayOfWeek.ordinal + 1) % 7
    return (firstDayOffset + selectedDate.day - 1) / 7
}

fun loadWindow(selectedDate: LocalDate): EventsDateRange {
    val firstOfMonth = LocalDate(selectedDate.year, selectedDate.month, 1)
    val start = firstOfMonth.minus(1, DateTimeUnit.MONTH)
    val end = firstOfMonth.plus(2, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
    return EventsDateRange(start, end)
}

data class EventsDaySummary(
    val eventCount: Int,
    val hasWorkshop: Boolean,
    val allCancelled: Boolean = false,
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
                allCancelled = dayEvents.all { it.status == EventStatus.Cancelled },
            )
        }

fun nextEventDate(
    events: List<Event>,
    after: LocalDate,
    filter: EventsTimeFilter,
    now: Instant,
): LocalDate? =
    events
        .filter { it.status != EventStatus.Cancelled && it.matches(filter, now) }
        .map { it.startsAt.toEatDate() }
        .filter { it > after }
        .minOrNull()

private fun Event.matches(
    filter: EventsTimeFilter,
    now: Instant,
): Boolean =
    when (filter) {
        EventsTimeFilter.Upcoming -> !hasEnded(this, now)
        EventsTimeFilter.Past -> hasEnded(this, now)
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
