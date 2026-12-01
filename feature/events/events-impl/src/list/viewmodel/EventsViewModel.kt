package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.impl.calendar.loadWindow
import ke.kotlinke.android254.feature.events.impl.calendar.moveCalendar
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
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
    private val rsvpRepository: RsvpRepository,
    private val chapters: ChapterRepository,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<EventsUiState, EventsEvent, EventsEffect>(
        EventsUiState(selectedDate = clock.now().toEatDate(), now = clock.now()),
    ) {
    private val homeChapter = MutableStateFlow<Chapter?>(null)
    private var refreshJob: Job? = null

    init {
        observeHomeChapter()
        observeWindowEvents()
        observeMarks()
    }

    override fun onEvent(event: EventsEvent) {
        when (event) {
            is EventsEvent.SelectDate -> setState { copy(selectedDate = event.date) }
            EventsEvent.Previous -> setState { copy(selectedDate = selectedDate.moveCalendar(calendarMode, -1)) }
            EventsEvent.Next -> setState { copy(selectedDate = selectedDate.moveCalendar(calendarMode, 1)) }
            is EventsEvent.SetCalendarMode -> setState { copy(calendarMode = event.mode) }
            is EventsEvent.SetTimeFilter -> setState { copy(timeFilter = event.filter) }
            is EventsEvent.OpenEventClicked -> sendEffect(EventsEffect.OpenEvent(event.eventId))
            EventsEvent.Retry -> homeChapter.value?.let { refresh(it.id) }
        }
    }

    private fun observeHomeChapter() {
        viewModelScope.launch {
            chapters.observeHomeChapter().collect { result ->
                result
                    .onSuccess { chapter ->
                        val changed = homeChapter.value?.id != chapter.id
                        if (changed) {
                            setState { copy(windowEvents = emptyList(), workshopEventIds = emptySet(), rsvpedEventIds = emptySet()) }
                        }
                        setState { copy(homeChapter = chapter, homeChapterLoading = false, homeChapterError = false) }
                        homeChapter.value = chapter
                        if (changed) {
                            refresh(chapter.id)
                        }
                    }.onFailure {
                        refreshJob?.cancel()
                        homeChapter.value = null
                        setState {
                            copy(
                                homeChapter = null,
                                homeChapterLoading = false,
                                homeChapterError = true,
                                windowEvents = emptyList(),
                                workshopEventIds = emptySet(),
                                rsvpedEventIds = emptySet(),
                                refreshing = false,
                                refreshFailed = false,
                            )
                        }
                    }
            }
        }
    }

    private fun observeWindowEvents() {
        viewModelScope.launch {
            combine(
                homeChapter.filterNotNull(),
                state.map { loadWindow(it.selectedDate) }.distinctUntilChanged(),
            ) { chapter, window -> chapter.id to window }
                .flatMapLatest { (chapterId, window) ->
                    eventsRepository.observeEvents(chapterId, window.start, window.endInclusive)
                }.collect { events ->
                    setState { copy(windowEvents = events, now = clock.now()) }
                }
        }
    }

    private fun observeMarks() {
        viewModelScope.launch {
            state
                .map { it.windowEvents }
                .distinctUntilChanged()
                .flatMapLatest { events ->
                    combine(rsvpedIds(events), workshopIds(events)) { rsvped, workshops -> rsvped to workshops }
                }.collect { (rsvped, workshops) ->
                    setState { copy(rsvpedEventIds = rsvped, workshopEventIds = workshops) }
                }
        }
    }

    private fun rsvpedIds(events: List<Event>): Flow<Set<EventId>> =
        if (events.isEmpty()) {
            flowOf(emptySet())
        } else {
            combine(events.map { rsvpRepository.observeRsvp(it.id) }) { rsvps ->
                events
                    .zip(rsvps.toList())
                    .filter { (_, rsvp) -> rsvp.status == RsvpStatus.Going }
                    .map { (event, _) -> event.id }
                    .toSet()
            }
        }

    private fun workshopIds(events: List<Event>): Flow<Set<EventId>> =
        if (events.isEmpty()) {
            flowOf(emptySet())
        } else {
            combine(events.map { eventsRepository.observeSessions(it.id) }) { sessionLists ->
                events
                    .zip(sessionLists.toList())
                    .filter { (_, sessions) -> sessions.any { it.format == SessionFormat.Workshop } }
                    .map { (event, _) -> event.id }
                    .toSet()
            }
        }

    private fun refresh(chapterId: ChapterId) {
        refreshJob?.cancel()
        refreshJob =
            viewModelScope.launch {
                setState { copy(refreshing = true, refreshFailed = false) }
                eventsRepository
                    .refresh(chapterId)
                    .onSuccess { setState { copy(refreshing = false, refreshFailed = false) } }
                    .onFailure { setState { copy(refreshing = false, refreshFailed = true) } }
            }
    }
}
