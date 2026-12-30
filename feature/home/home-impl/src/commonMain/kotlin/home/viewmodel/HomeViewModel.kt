package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.people.observeShownChapter
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.repository.keepRefreshing
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.platform.clipboard.ClipboardService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.community.api.OpenCommunityTab
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.events.api.TicketKey
import ke.kotlinke.android254.feature.ratings.api.RateMeetupKey
import ke.kotlinke.android254.feature.talks.api.MyTalksKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val AFTERNOON_STARTS_AT = 12
private const val EVENING_STARTS_AT = 17

const val START_CHAPTER_URL = "https://github.com/android254/android254-app/issues/new?title=New%20chapter%3A%20"

private const val NEW_MEMBER_DAYS = 7

private const val WIFI_LABEL = "Wi-Fi password"

private val TICKET_REFRESH = 5.seconds

internal fun isNewMember(
    joinedOn: LocalDate,
    today: LocalDate,
): Boolean = joinedOn.daysUntil(today) in 0 until NEW_MEMBER_DAYS

class HomeViewModel(
    private val memberRepository: MemberRepository,
    private val chapterRepository: ChapterRepository,
    private val eventRepository: EventRepository,
    private val rsvpRepository: RsvpRepository,
    private val topicRepository: TopicRepository,
    private val jobRepository: JobRepository,
    private val openCommunityTab: OpenCommunityTab,
    private val clipboardService: ClipboardService,
    private val connectivityMonitor: ConnectivityMonitor,
    private val checkInRepository: CheckInRepository,
    private val ratingRepository: RatingRepository,
    private val eventUpdateRepository: EventUpdateRepository,
    private val clock: Clock,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : Android254ViewModel<HomeUiState, HomeEvent, HomeEffect>(HomeUiState(roleKnown = false)) {
    private val attempts = MutableStateFlow(0)
    private val sheetOpen = MutableStateFlow(false)
    private val followOverrides = MutableStateFlow<Map<ChapterId, Boolean>>(emptyMap())
    private val isOrganiser = MutableStateFlow<Boolean?>(null)
    private val roleAttempts = MutableStateFlow(0)
    private val countAttempts = MutableStateFlow(0)
    private var roleFailed = false
    private var ratePromptJob: Job? = null
    private val eventDayInputs = MutableStateFlow<EventDayInputs?>(null)
    private val meetupQuery = MutableStateFlow(MeetupQuery())
    private val resumes = MutableStateFlow(0)
    private val onScreen = MutableStateFlow(false)
    private var meetupReadAt = Instant.DISTANT_PAST

    init {
        refreshTimeOfDay()
        observeGreeting()
        observeOpenRoles()
        observeChapterFeed()
        observeChapterSheet()
        observeEventDay()
        observeConnectivity()
        viewModelScope.launch {
            combine(state, onScreen) { current, visible -> current.eventAwaitingCheckIn().takeIf { visible } }
                .distinctUntilChanged()
                .collectLatest { eventId ->
                    while (eventId != null) {
                        rsvpRepository.refreshTicket(eventId)
                        delay(TICKET_REFRESH)
                    }
                }
        }
        viewModelScope.launch {
            combine(state, onScreen) { current, visible -> current.eventDay?.eventId.takeIf { visible } }
                .distinctUntilChanged()
                .collectLatest { eventId ->
                    if (eventId != null) {
                        coroutineScope {
                            launch { eventRepository.keepRefreshing(EventId(eventId)) }
                            eventUpdateRepository.observeUpdates(EventId(eventId)).collect { updates -> setState { copy(updates = updates) } }
                        }
                    }
                }
        }
    }

    override fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.MeetupClicked -> sendEffect(HomeEffect.OpenTab(TopLevelDestination.Events))
            HomeEvent.AllEventsClicked -> sendEffect(HomeEffect.OpenTab(TopLevelDestination.Events))
            HomeEvent.JobsClicked -> openCommunity(CommunityTabOrder.JOBS)
            HomeEvent.PeopleClicked -> openCommunity(CommunityTabOrder.PEOPLE)
            HomeEvent.QuickConnectClicked -> sendEffect(HomeEffect.OpenTab(TopLevelDestination.Community))
            HomeEvent.SubmitTalkClicked -> sendEffect(HomeEffect.Navigate(MyTalksKey))
            HomeEvent.RetryClicked -> retry()
            HomeEvent.ChapterSwitcherClicked -> sheetOpen.value = true
            HomeEvent.ChapterSheetDismissed -> sheetOpen.value = false
            is HomeEvent.HomeChapterPicked -> pickHomeChapter(ChapterId(event.chapterId))
            is HomeEvent.FollowToggled -> toggleFollow(ChapterId(event.chapterId))
            HomeEvent.StartChapterClicked -> sendEffect(HomeEffect.OpenUrl(START_CHAPTER_URL))
            HomeEvent.TicketClicked -> openForEventDay { sendEffect(HomeEffect.Navigate(TicketKey(it.eventId))) }
            HomeEvent.OpenScannerClicked -> openForEventDay { openScanner(it) }
            HomeEvent.AgendaSeeAllClicked -> openForEventDay { sendEffect(HomeEffect.Navigate(EventDetailKey(it.eventId))) }
            is HomeEvent.AgendaItemClicked -> sendEffect(HomeEffect.Navigate(SessionDetailKey(event.sessionId)))
            HomeEvent.DirectionsClicked -> openForEventDay { day -> day.venue.mapUrl?.let { sendEffect(HomeEffect.OpenUrl(it)) } }
            HomeEvent.HostClicked -> openForEventDay { openHost(it) }
            HomeEvent.WifiCopyClicked -> copyWifiPassword()
            HomeEvent.RateClicked -> state.value.ratePrompt?.let { sendEffect(HomeEffect.Navigate(RateMeetupKey(it.eventId.value))) }
            HomeEvent.Resumed -> resume()
            HomeEvent.Paused -> onScreen.value = false
        }
    }

    private fun resume() {
        onScreen.value = true
        refreshTimeOfDay()
        retryFailed()
        ratePromptJob?.cancel()
        ratePromptJob =
            viewModelScope.launch {
                ratingRepository.unskippedPrompt().onSuccess { prompt -> setState { copy(ratePrompt = prompt) } }
            }
        if (clock.now() < meetupReadAt) {
            meetupQuery.update { MeetupQuery(rewinds = it.rewinds + 1) }
        }
        resumes.value += 1
    }

    private fun retryFailed() {
        if (roleFailed) {
            roleAttempts.value += 1
        }
        if (eventDayInputs.value?.countFailed == true) {
            countAttempts.value += 1
        }
    }

    private fun refreshTimeOfDay() {
        setState { copy(greeting = greeting.copy(timeOfDay = timeOfDay())) }
    }

    private fun openForEventDay(action: (HomeEventDay) -> Unit) {
        state.value.eventDay?.let(action)
    }

    private fun openScanner(day: HomeEventDay) {
        if (day.isOrganiser) {
            sendEffect(HomeEffect.Navigate(CheckInKey(day.eventId)))
        }
    }

    private fun openHost(day: HomeEventDay) {
        val website = day.host?.websiteUrl
        when {
            website != null -> sendEffect(HomeEffect.OpenUrl(website))
            else -> sendEffect(HomeEffect.Navigate(EventDetailKey(day.eventId)))
        }
    }

    private fun copyWifiPassword() {
        val wifi =
            state.value.eventDay
                ?.venue
                ?.wifi ?: return
        clipboardService
            .copyText(label = WIFI_LABEL, text = wifi.password, sensitive = true)
            .onSuccess { sendEffect(HomeEffect.ShowToast(HomeMessage.WifiCopied)) }
            .onFailure { sendEffect(HomeEffect.ShowToast(HomeMessage.WifiCopyFailed)) }
    }

    private fun pickHomeChapter(id: ChapterId) {
        viewModelScope.launch {
            chapterRepository.setHomeChapter(id).onFailure { sendEffect(HomeEffect.ShowToast(HomeMessage.ChaptersFailed)) }
        }
    }

    private fun toggleFollow(id: ChapterId) {
        val following =
            state.value.chapterSheet
                ?.followChapters
                ?.firstOrNull { it.id == id.value }
                ?.following ?: return
        viewModelScope.launch {
            val result =
                when {
                    following -> chapterRepository.unfollowChapter(id)
                    else -> chapterRepository.followChapter(id)
                }
            result
                .onSuccess { followOverrides.update { it + (id to !following) } }
                .onFailure { sendEffect(HomeEffect.ShowToast(HomeMessage.ChaptersFailed)) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeChapterSheet() {
        viewModelScope.launch {
            sheetOpen
                .flatMapLatest { open ->
                    when {
                        open -> chapterSheet()
                        else -> flowOf(null)
                    }
                }.collect { sheet -> setState { copy(chapterSheet = sheet) } }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun chapterSheet(): Flow<HomeChapterSheet> {
        val chapters = chapterRepository.observeChapters()
        val nextMeetups =
            chapters
                .map { list -> list.filter { it.kind == ChapterKind.City }.map { it.id } }
                .distinctUntilChanged()
                .flatMapLatest { ids -> nextMeetupTimes(ids) }
        return combine(
            chapters,
            chapterRepository.observeHomeChapter(),
            memberRepository.observeMe(),
            followOverrides,
            nextMeetups,
        ) { all, home, me, overrides, meetups ->
            val homeId = home.getOrNull()?.id
            val followed =
                me
                    .getOrNull()
                    ?.followedChapters
                    ?.items
                    ?.map { it.id }
                    .orEmpty()
                    .toSet()
            val sorted = all.sortedBy { it.name }
            val cities = sorted.filter { it.kind == ChapterKind.City }
            HomeChapterSheet(
                homeChapters = cities.map { it.toHomeChapterOption(meetups[it.id], selected = it.id == homeId) },
                followChapters =
                    sorted
                        .filter { it.id != homeId }
                        .map { it.toHomeFollowOption(following = overrides[it.id] ?: (it.id in followed)) },
                single = cities.size == 1,
            )
        }
    }

    private fun nextMeetupTimes(ids: List<ChapterId>): Flow<Map<ChapterId, Instant?>> =
        when {
            ids.isEmpty() -> {
                flowOf(emptyMap())
            }

            else -> {
                combine(
                    ids.map { id ->
                        eventRepository
                            .observeNextEvent(id)
                            .map { result -> id to result.getOrNull()?.startsAt }
                            .onStart { emit(id to null) }
                    },
                ) { pairs -> pairs.toMap() }
            }
        }

    private fun openCommunity(order: Int) {
        openCommunityTab(order)
        sendEffect(HomeEffect.OpenTab(TopLevelDestination.Community))
    }

    private fun retry() {
        retryFailed()
        setState { copy(loading = true, failed = false) }
        attempts.value += 1
    }

    private fun timeOfDay(): TimeOfDay {
        val hour = clock.now().toLocalDateTime(timeZone).hour
        return when {
            hour < AFTERNOON_STARTS_AT -> TimeOfDay.Morning
            hour < EVENING_STARTS_AT -> TimeOfDay.Afternoon
            else -> TimeOfDay.Evening
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeGreeting() {
        viewModelScope.launch {
            roleAttempts
                .flatMapLatest { memberRepository.observeMe().catch { emit(DomainResult.Failure(DomainError.Unknown(it.message))) } }
                .collect { result ->
                    result
                        .onSuccess { member ->
                            roleFailed = false
                            val firstName = member.firstName.takeIf { it.isNotBlank() }
                            val newMember = isNewMember(member.joinedOn, clock.now().toEatDate())
                            val organiser = member.isOrganiser
                            isOrganiser.value = organiser
                            setState {
                                copy(
                                    greeting = greeting.copy(firstName = firstName, newMember = newMember),
                                    isOrganiser = organiser,
                                    roleKnown = true,
                                )
                            }
                        }.onFailure { error ->
                            val guest = error == DomainError.Unauthorized
                            roleFailed = !guest
                            val organiser = !guest && isOrganiser.value == true
                            isOrganiser.value = organiser
                            setState {
                                copy(
                                    greeting = greeting.copy(firstName = null, newMember = false),
                                    isOrganiser = organiser,
                                    roleKnown = true,
                                )
                            }
                        }
                }
        }
    }

    private fun observeOpenRoles() {
        viewModelScope.launch {
            jobRepository.observeJobCount(query = "", filters = JobFilters()).collect { count ->
                setState { copy(openRoles = count) }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeChapterFeed() {
        viewModelScope.launch {
            attempts.flatMapLatest { chapterRepository.observeShownChapter() }.collectLatest { chapter ->
                chapter.onSuccess { showChapter(it) }
                chapter.onFailure { error -> setState { copy(loading = false, failed = true, unreachable = error == DomainError.Network) } }
                chapter.getOrNull()?.let { observeChapter(it.id) }
            }
        }
    }

    private fun showChapter(chapter: Chapter) {
        setState { copy(chapterName = chapter.name) }
    }

    private suspend fun observeChapter(chapterId: ChapterId) =
        coroutineScope {
            launch {
                topicRepository.observeTrending(chapterId).collect { topics ->
                    setState { copy(trendingTopics = topics.map { it.toHomeTopic() }) }
                }
            }
            launch { observeNextMeetup(chapterId) }
        }

    private fun HomeUiState.rsvpFor(event: Event): RsvpStatus = nextMeetup?.takeIf { it.eventId == event.id.value }?.rsvp ?: RsvpStatus.NotResponded

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun observeNextMeetup(chapterId: ChapterId) {
        val results =
            meetupQuery.flatMapLatest {
                meetupReadAt = clock.now()
                eventRepository.observeNextEvent(chapterId)
            }
        results.collectLatest { result ->
            result.onFailure { error ->
                setState {
                    copy(
                        loading = false,
                        failed = true,
                        unreachable = error == DomainError.Network,
                        nextMeetup = nextMeetup?.takeUnless { it.eventId == meetupQuery.value.endedId?.value },
                    )
                }
            }
            result.onSuccess { event ->
                setState {
                    copy(
                        loading = false,
                        failed = false,
                        nextMeetup = event?.takeUnless { isOverForHome(it, clock.now()) }?.toHomeMeetup(rsvpFor(event)),
                        openingSession = openingSession?.takeIf { it.eventId == event?.id?.value && !isOverForHome(event, clock.now()) },
                        eventDay = eventDay?.takeIf { it.eventId == event?.id?.value },
                    )
                }
            }
            result.onSuccess { event ->
                eventDayInputs.update { current ->
                    when {
                        event == null -> null
                        current?.event?.id == event.id -> current.copy(event = event)
                        else -> EventDayInputs(event, isOrganiser = isOrganiser.value)
                    }
                }
            }
            result.getOrNull()?.let { event ->
                coroutineScope {
                    launch {
                        rsvpRepository.observeRsvp(event.id).collect { rsvp ->
                            setState { copy(nextMeetup = nextMeetup?.copy(rsvp = rsvp.status)) }
                            updateEventDayInputs(event) { copy(rsvp = rsvp.status) }
                        }
                    }
                    launch {
                        eventRepository.observeSessions(event.id).collect { sessions ->
                            val opening = sessions.minByOrNull { it.startsAt }?.takeUnless { isOverForHome(event, clock.now()) }
                            setState { copy(openingSession = opening?.toHomeSession()) }
                            updateEventDayInputs(event) { copy(sessions = sessions) }
                        }
                    }
                    launch { observeTicket(event) }
                    launch { observeCheckIns(event) }
                }
            }
        }
    }

    private fun updateEventDayInputs(
        event: Event,
        transform: EventDayInputs.() -> EventDayInputs,
    ) {
        eventDayInputs.update { current ->
            when {
                current != null && current.event.id == event.id -> current.transform()
                else -> current
            }
        }
    }

    private suspend fun observeTicket(event: Event) {
        rsvpRepository.observeTicket(event.id).catch { }.collect { result ->
            updateEventDayInputs(event) {
                when (result) {
                    is DomainResult.Success -> {
                        copy(ticket = result.value)
                    }

                    is DomainResult.Failure -> {
                        when (result.error) {
                            DomainError.NotFound -> copy(ticket = null)
                            else -> this
                        }
                    }
                }
            }
        }
    }

    private suspend fun observeCheckIns(event: Event) {
        isOrganiser.collectLatest { organiser ->
            updateEventDayInputs(event) {
                copy(
                    isOrganiser = organiser,
                    checkedIn = checkedIn.takeIf { organiser == true },
                    countFailed = countFailed && organiser == true,
                )
            }
            if (organiser == true) {
                countAttempts.collectLatest {
                    checkInRepository
                        .observeSummary(event.id)
                        .catch { emit(DomainResult.Failure(DomainError.Unknown(it.message))) }
                        .collect { result ->
                            result
                                .onSuccess { updateEventDayInputs(event) { copy(checkedIn = it.checkedIn, countFailed = false) } }
                                .onFailure { updateEventDayInputs(event) { copy(countFailed = true) } }
                        }
                }
            }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityMonitor.isOnline.collect { online -> setState { copy(offline = !online) } }
        }
    }

    private fun observeEventDay() {
        viewModelScope.launch {
            combine(eventDayInputs, resumes) { inputs, _ -> inputs }.collectLatest { inputs ->
                when (inputs) {
                    null -> setState { copy(eventDay = null) }
                    else -> keepEventDayCurrent(inputs)
                }
            }
        }
    }

    private suspend fun keepEventDayCurrent(inputs: EventDayInputs) {
        while (true) {
            val now = clock.now()
            val eventDay =
                inputs.isOrganiser?.let {
                    toHomeEventDay(inputs.event, inputs.rsvp, inputs.ticket, inputs.sessions, now, it, inputs.checkedIn, inputs.countFailed)
                }
            val ended = isOverForHome(inputs.event, now)
            setState {
                copy(
                    eventDay = eventDay,
                    nextMeetup =
                        when {
                            ended -> nextMeetup
                            else -> inputs.event.toHomeMeetup(inputs.rsvp ?: rsvpFor(inputs.event))
                        },
                    openingSession =
                        when {
                            ended -> openingSession?.takeUnless { it.eventId == inputs.event.id.value }
                            else -> inputs.sessions.minByOrNull { it.startsAt }?.toHomeSession() ?: openingSession
                        },
                )
            }
            if (ended && eventDay == null && inputs.isOrganiser != null) {
                meetupQuery.update { it.copy(endedId = inputs.event.id) }
            }
            val next = nextEventDayChange(inputs.event, inputs.sessions, now) ?: break
            delay(next - now)
        }
    }

    private data class MeetupQuery(
        val endedId: EventId? = null,
        val rewinds: Int = 0,
    )

    private data class EventDayInputs(
        val event: Event,
        val rsvp: RsvpStatus? = null,
        val ticket: Ticket? = null,
        val sessions: List<Session> = emptyList(),
        val isOrganiser: Boolean? = null,
        val checkedIn: Int? = null,
        val countFailed: Boolean = false,
    )
}
