package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.impl.calendar.moveCalendar
import ke.kotlinke.android254.feature.events.impl.calendar.nextPageCoverageDecision
import ke.kotlinke.android254.feature.events.impl.calendar.visibleDateRange
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class EventsViewModel(
    private val eventsRepository: EventRepository,
    rsvpRepository: RsvpRepository,
    chapters: ChapterRepository,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<EventsUiState, EventsEvent, EventsEffect>(
        EventsUiState(selectedDate = clock.now().toEatDate(), now = clock.now()),
    ) {
    private val homeChapter = MutableStateFlow<ke.kotlinke.android254.core.domain.people.Chapter?>(null)
    private val pageEvents = MutableStateFlow<List<Event>>(emptyList())

    val events =
        homeChapter
            .filterNotNull()
            .flatMapLatest { chapter -> eventsRepository.observeEvents(chapter.id) }
            .cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            chapters.observeHomeChapter().collect { result ->
                result
                    .onSuccess { chapter ->
                        val changed = homeChapter.value?.id != chapter.id
                        homeChapter.value = chapter
                        setState {
                            copy(
                                homeChapter = chapter,
                                homeChapterLoading = false,
                                homeChapterError = false,
                                events =
                                    if (changed) {
                                        emptyList()
                                    } else {
                                        events
                                    },
                                workshopEventIds =
                                    if (changed) {
                                        emptySet()
                                    } else {
                                        workshopEventIds
                                    },
                                rsvpedEventIds =
                                    if (changed) {
                                        emptySet()
                                    } else {
                                        rsvpedEventIds
                                    },
                                refreshLoading =
                                    if (changed) {
                                        true
                                    } else {
                                        refreshLoading
                                    },
                                rangeCovered =
                                    if (changed) {
                                        false
                                    } else {
                                        rangeCovered
                                    },
                            )
                        }
                        if (changed) {
                            pageEvents.value = emptyList()
                        }
                    }.onFailure {
                        homeChapter.value = null
                        pageEvents.value = emptyList()
                        setState {
                            copy(
                                homeChapter = null,
                                homeChapterLoading = false,
                                homeChapterError = true,
                                events = emptyList(),
                                workshopEventIds = emptySet(),
                                rsvpedEventIds = emptySet(),
                                rangeCovered = false,
                            )
                        }
                    }
            }
        }
        viewModelScope.launch {
            combine(
                pageEvents,
                state.map { it.selectedDate to it.calendarMode }.distinctUntilChanged(),
            ) { loaded, (selectedDate, mode) ->
                val range = visibleDateRange(selectedDate, mode)
                loaded.filter { it.startsAt.toEatDate() in range.start..range.endInclusive }
            }.distinctUntilChanged()
                .flatMapLatest { visibleEvents ->
                    if (visibleEvents.isEmpty()) {
                        flowOf(emptySet<ke.kotlinke.android254.core.domain.ids.EventId>())
                    } else {
                        combine(visibleEvents.map { rsvpRepository.observeRsvp(it.id) }) { rsvps ->
                            visibleEvents
                                .zip(rsvps.toList())
                                .filter { (_, rsvp) -> rsvp.status == RsvpStatus.Going }
                                .map { (event, _) -> event.id }
                                .toSet()
                        }
                    }
                }.collect { rsvpedIds -> setState { copy(rsvpedEventIds = rsvpedIds) } }
        }
        viewModelScope.launch {
            combine(
                pageEvents,
                state.map { it.selectedDate to it.calendarMode }.distinctUntilChanged(),
            ) { loaded, (selectedDate, mode) ->
                val range = visibleDateRange(selectedDate, mode)
                loaded.filter { it.startsAt.toEatDate() in range.start..range.endInclusive }
            }.distinctUntilChanged()
                .flatMapLatest { visibleEvents ->
                    if (visibleEvents.isEmpty()) {
                        flowOf(emptySet<ke.kotlinke.android254.core.domain.ids.EventId>())
                    } else {
                        val sessionFlows = visibleEvents.map { event -> eventsRepository.observeSessions(event.id) }
                        combine(sessionFlows) { lists ->
                            visibleEvents
                                .zip(lists.toList())
                                .filter { (_, sessions) -> sessions.any { it.format == SessionFormat.Workshop } }
                                .map { (event, _) -> event.id }
                                .toSet()
                        }
                    }
                }.collect { workshopIds ->
                    setState {
                        copy(
                            workshopEventIds = workshopIds,
                            sessionsReady = true,
                        )
                    }
                }
        }
    }

    override fun onEvent(event: EventsEvent) {
        when (event) {
            is EventsEvent.SelectDate -> updateCalendar { copy(selectedDate = event.date) }
            EventsEvent.Previous -> updateCalendar { copy(selectedDate = selectedDate.moveCalendar(calendarMode, -1)) }
            EventsEvent.Next -> updateCalendar { copy(selectedDate = selectedDate.moveCalendar(calendarMode, 1)) }
            is EventsEvent.SetCalendarMode -> updateCalendar { copy(calendarMode = event.mode) }
            is EventsEvent.SetTimeFilter -> setState { copy(timeFilter = event.filter) }
            is EventsEvent.OpenEventClicked -> sendEffect(EventsEffect.OpenEvent(event.eventId))
            EventsEvent.Retry -> sendEffect(EventsEffect.Retry)
            is EventsEvent.PagesChanged -> updatePages(event)
        }
    }

    private fun updateCalendar(reduce: EventsUiState.() -> EventsUiState) {
        setState {
            val updated = reduce()
            val range = visibleDateRange(updated.selectedDate, updated.calendarMode)
            val coverage =
                nextPageCoverageDecision(
                    events = updated.events,
                    range = range,
                    refreshLoading = updated.refreshLoading,
                    refreshError = updated.refreshError,
                    appendLoading = updated.appendLoading,
                    appendError = updated.appendError,
                    endOfPaginationReached = updated.endOfPaginationReached,
                )
            updated.copy(
                rangeCovered = coverage == ke.kotlinke.android254.feature.events.impl.calendar.EventsPageCoverageDecision.Covered,
                sessionsReady = false,
            )
        }
    }

    private fun updatePages(event: EventsEvent.PagesChanged) {
        pageEvents.value = event.events
        setState {
            val range = visibleDateRange(selectedDate, calendarMode)
            val coverage =
                nextPageCoverageDecision(
                    events = event.events,
                    range = range,
                    refreshLoading = event.refreshLoading,
                    refreshError = event.refreshError,
                    appendLoading = event.appendLoading,
                    appendError = event.appendError,
                    endOfPaginationReached = event.endOfPaginationReached,
                )
            copy(
                events = event.events,
                refreshLoading = event.refreshLoading,
                refreshError = event.refreshError,
                appendLoading = event.appendLoading,
                appendError = event.appendError,
                endOfPaginationReached = event.endOfPaginationReached,
                rsvpedEventIds = rsvpedEventIds,
                rangeCovered = coverage == ke.kotlinke.android254.feature.events.impl.calendar.EventsPageCoverageDecision.Covered,
                now = clock.now(),
                sessionsReady = false,
            )
        }
    }
}
