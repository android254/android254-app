package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.feature.events.impl.calendar.EventsCalendarMode
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import ke.kotlinke.android254.feature.events.impl.calendar.filteredEvents
import ke.kotlinke.android254.feature.events.impl.calendar.visibleDateRange
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

data class EventsUiState(
    val selectedDate: LocalDate,
    val calendarMode: EventsCalendarMode = EventsCalendarMode.Week,
    val timeFilter: EventsTimeFilter = EventsTimeFilter.Upcoming,
    val homeChapter: Chapter? = null,
    val homeChapterLoading: Boolean = true,
    val homeChapterError: Boolean = false,
    val events: List<Event> = emptyList(),
    val workshopEventIds: Set<EventId> = emptySet(),
    val rsvpedEventIds: Set<EventId> = emptySet(),
    val sessionsReady: Boolean = false,
    val refreshLoading: Boolean = true,
    val refreshError: Boolean = false,
    val appendLoading: Boolean = false,
    val appendError: Boolean = false,
    val endOfPaginationReached: Boolean = false,
    val rangeCovered: Boolean = false,
    val now: Instant,
) {
    val visibleRange get() = visibleDateRange(selectedDate, calendarMode)

    val selectedEvents: List<Event>
        get() =
            filteredEvents(
                events = events,
                selectedDate = selectedDate,
                filter = timeFilter,
                now = now,
            )

    val isLoading get() = homeChapterLoading || (events.isEmpty() && refreshLoading)
    val isOffline get() = (refreshError || appendError) && events.isNotEmpty()
    val isError get() = homeChapterError || ((refreshError || appendError) && events.isEmpty())
    val isEmptyDay get() = !isLoading && !isError && !isOffline && rangeCovered && selectedEvents.isEmpty()
}

sealed interface EventsEvent {
    data class SelectDate(
        val date: LocalDate,
    ) : EventsEvent

    data object Previous : EventsEvent

    data object Next : EventsEvent

    data class SetCalendarMode(
        val mode: EventsCalendarMode,
    ) : EventsEvent

    data class SetTimeFilter(
        val filter: EventsTimeFilter,
    ) : EventsEvent

    data class OpenEventClicked(
        val eventId: EventId,
    ) : EventsEvent

    data object Retry : EventsEvent

    data class PagesChanged(
        val events: List<Event>,
        val refreshLoading: Boolean,
        val refreshError: Boolean,
        val appendLoading: Boolean,
        val appendError: Boolean,
        val endOfPaginationReached: Boolean,
    ) : EventsEvent
}

sealed interface EventsEffect {
    data class OpenEvent(
        val eventId: EventId,
    ) : EventsEffect

    data object Retry : EventsEffect
}
