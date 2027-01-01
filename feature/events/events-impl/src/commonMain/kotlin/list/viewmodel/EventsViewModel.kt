package ke.kotlinke.android254.feature.events.impl.list.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.observeShownChapter
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.prompt
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.rules.hasEnded
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import ke.kotlinke.android254.feature.events.impl.calendar.filteredEvents
import ke.kotlinke.android254.feature.events.impl.calendar.loadWindow
import ke.kotlinke.android254.feature.events.impl.calendar.moveCalendar
import ke.kotlinke.android254.feature.events.impl.calendar.nextEventDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EventsViewModel(
    private val eventsRepository: EventRepository,
    private val rsvpRepository: RsvpRepository,
    private val chapters: ChapterRepository,
    private val memberRepository: MemberRepository,
    private val ratingRepository: RatingRepository,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<EventsUiState, EventsEvent, EventsEffect>(
        EventsUiState(selectedDate = clock.now().toEatDate(), now = clock.now(), roleKnown = false),
    ) {
    private val homeChapter = MutableStateFlow<Chapter?>(null)
    private var refreshJob: Job? = null
    private var quietRefreshJob: Job? = null
    private var ratePromptJob: Job? = null
    private var refreshSettled = false
    private var windowSettled = false
    private var datePickedByApp = false
    private val roleAttempts = MutableStateFlow(0)
    private var roleFailed = false
    private val chapterAttempts = MutableStateFlow(0)

    init {
        observeHomeChapter()
        observeWindowEvents()
        observeMarks()
        observeRole()
    }

    override fun onEvent(event: EventsEvent) {
        when (event) {
            is EventsEvent.SelectDate -> {
                chooseDate { event.date }
            }

            EventsEvent.Previous -> {
                chooseDate { selectedDate.moveCalendar(calendarMode, -1) }
            }

            EventsEvent.Next -> {
                chooseDate { selectedDate.moveCalendar(calendarMode, 1) }
            }

            is EventsEvent.SetCalendarMode -> {
                setState { copy(calendarMode = event.mode) }
            }

            is EventsEvent.SetTimeFilter -> {
                setState { copy(timeFilter = event.filter) }
            }

            is EventsEvent.OpenEventClicked -> {
                sendEffect(EventsEffect.OpenEvent(event.eventId))
            }

            is EventsEvent.ShowTicketClicked -> {
                showTicket(event.eventId)
            }

            is EventsEvent.OpenScannerClicked -> {
                openScanner(event.eventId)
            }

            EventsEvent.RateClicked -> {
                state.value.ratePrompt?.let { sendEffect(EventsEffect.OpenRating(it.eventId)) }
            }

            EventsEvent.Retry -> {
                retryRole()
                val chapter = homeChapter.value
                if (chapter != null) {
                    refresh(chapter.id)
                } else if (state.value.homeChapterError) {
                    setState { copy(homeChapterLoading = true, homeChapterError = false) }
                    chapterAttempts.value += 1
                }
            }

            EventsEvent.Resumed -> {
                retryRole()
                setState { copy(now = clock.now()) }
                loadRatePrompt()
                refreshQuietly()
            }
        }
    }

    private fun chooseDate(date: EventsUiState.() -> LocalDate) {
        datePickedByApp = false
        setState { copy(selectedDate = date(), dateChosen = true) }
    }

    private fun refreshQuietly() {
        val chapter = homeChapter.value
        if (chapter == null || refreshJob?.isActive == true || quietRefreshJob?.isActive == true) {
            return
        }
        quietRefreshJob =
            viewModelScope.launch {
                eventsRepository.refresh(chapter.id).onSuccess { setState { copy(refreshFailed = false) } }
            }
    }

    private fun loadRatePrompt() {
        ratePromptJob?.cancel()
        ratePromptJob =
            viewModelScope.launch {
                ratingRepository.meetupToRate().onSuccess { waiting -> setState { copy(ratePrompt = waiting?.prompt()) } }
            }
    }

    private fun showTicket(eventId: EventId) {
        if (state.value.roleKnown && !state.value.isOrganiser) {
            sendEffect(EventsEffect.OpenTicket(eventId))
        }
    }

    private fun openScanner(eventId: EventId) {
        setState { copy(now = clock.now()) }
        val current = state.value
        val ended = current.windowEvents.any { it.id == eventId && hasEnded(it, current.now) }
        if (current.isOrganiser && !ended) {
            sendEffect(EventsEffect.OpenCheckIn(eventId))
        }
    }

    private fun retryRole() {
        if (roleFailed) {
            roleAttempts.value += 1
        }
    }

    private fun observeRole() {
        viewModelScope.launch {
            roleAttempts
                .flatMapLatest { memberRepository.observeMe().catch { emit(DomainResult.Failure(DomainError.Unknown(it.message))) } }
                .collect { result ->
                    result
                        .onSuccess { member ->
                            roleFailed = false
                            setState { copy(isOrganiser = member.isOrganiser, roleKnown = true) }
                        }.onFailure { error ->
                            val guest = error == DomainError.Unauthorized
                            roleFailed = !guest
                            setState { copy(isOrganiser = isOrganiser && !guest, roleKnown = true) }
                        }
                }
        }
    }

    private fun observeHomeChapter() {
        viewModelScope.launch {
            chapterAttempts.flatMapLatest { chapters.observeShownChapter() }.collect { result ->
                result
                    .onSuccess { chapter ->
                        val changed = homeChapter.value?.id != chapter.id
                        if (changed) {
                            refreshSettled = false
                            windowSettled = false
                            setState {
                                copy(
                                    windowEvents = emptyList(),
                                    workshopEventIds = emptySet(),
                                    rsvpedEventIds = emptySet(),
                                    dateChosen = false,
                                )
                            }
                        }
                        setState { copy(homeChapter = chapter, homeChapterLoading = false, homeChapterError = false) }
                        homeChapter.value = chapter
                        if (changed) {
                            refresh(chapter.id)
                        }
                    }.onFailure { error ->
                        refreshJob?.cancel()
                        homeChapter.value = null
                        setState {
                            copy(
                                homeChapter = null,
                                homeChapterLoading = false,
                                homeChapterError = true,
                                offline = error == DomainError.Network,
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
                    val now = clock.now()
                    setState { copy(windowEvents = events, now = now) }
                    windowSettled = true
                    if (events.any { it.status != EventStatus.Cancelled && !hasEnded(it, now) } || refreshSettled) {
                        chooseInitialDate()
                    }
                    moveToEarlierMeetup()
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
                    .onSuccess {
                        setState { copy(refreshing = false, refreshFailed = false) }
                        settleAfterRefresh()
                    }.onFailure { error ->
                        setState { copy(refreshing = false, refreshFailed = true, offline = error == DomainError.Network) }
                        settleAfterRefresh()
                    }
            }
    }

    private fun settleAfterRefresh() {
        refreshSettled = true
        if (windowSettled) {
            chooseInitialDate()
        }
    }

    private fun chooseInitialDate() {
        if (state.value.dateChosen) {
            return
        }
        datePickedByApp = true
        setState { copy(selectedDate = initialSelectedDate(this, clock.now()), dateChosen = true) }
    }

    private fun moveToEarlierMeetup() {
        if (datePickedByApp && state.value.dateChosen) {
            setState { copy(selectedDate = minOf(selectedDate, initialSelectedDate(this, clock.now()))) }
        }
    }

    private fun initialSelectedDate(
        state: EventsUiState,
        now: Instant,
    ): LocalDate {
        val today = now.toEatDate()
        if (state.timeFilter != EventsTimeFilter.Upcoming) {
            return today
        }
        val todayHasUpcoming = filteredEvents(state.windowEvents, today, EventsTimeFilter.Upcoming, now).isNotEmpty()
        return if (todayHasUpcoming) {
            today
        } else {
            nextEventDate(state.windowEvents, today, EventsTimeFilter.Upcoming, now) ?: today
        }
    }
}
