package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.firstName
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.repository.JobRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.community.api.CommunityTabOrder
import ke.kotlinke.android254.feature.community.api.OpenCommunityTab
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

private const val AFTERNOON_STARTS_AT = 12
private const val EVENING_STARTS_AT = 17

class HomeViewModel(
    private val memberRepository: MemberRepository,
    private val chapterRepository: ChapterRepository,
    private val eventRepository: EventRepository,
    private val rsvpRepository: RsvpRepository,
    private val topicRepository: TopicRepository,
    private val jobRepository: JobRepository,
    private val openCommunityTab: OpenCommunityTab,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : Android254ViewModel<HomeUiState, HomeEvent, HomeEffect>(HomeUiState()) {
    private val attempts = MutableStateFlow(0)

    init {
        setState {
            copy(
                greeting = HomeGreeting(timeOfDay(), firstName = null),
                callForSpeakersClosesAt = CallForSpeakers.closesAt.takeIf { it > clock.now() },
            )
        }
        observeGreeting()
        observeOpenRoles()
        observeChapterFeed()
    }

    override fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.MeetupClicked -> sendEffect(HomeEffect.OpenTab(TopLevelDestination.Events))
            HomeEvent.AllEventsClicked -> sendEffect(HomeEffect.OpenTab(TopLevelDestination.Events))
            HomeEvent.JobsClicked -> openCommunity(CommunityTabOrder.JOBS)
            HomeEvent.PeopleClicked -> openCommunity(CommunityTabOrder.PEOPLE)
            HomeEvent.QuickConnectClicked -> sendEffect(HomeEffect.OpenTab(TopLevelDestination.Community))
            HomeEvent.SubmitTalkClicked -> sendEffect(HomeEffect.Navigate(SubmitTalkKey))
            HomeEvent.RetryClicked -> retry()
        }
    }

    private fun openCommunity(order: Int) {
        openCommunityTab(order)
        sendEffect(HomeEffect.OpenTab(TopLevelDestination.Community))
    }

    private fun retry() {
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

    private fun observeGreeting() {
        viewModelScope.launch {
            memberRepository.observeMe().collect { result ->
                val firstName = result.getOrNull()?.firstName?.takeIf { it.isNotBlank() }
                setState { copy(greeting = greeting.copy(firstName = firstName)) }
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
            attempts.flatMapLatest { shownChapter() }.collectLatest { chapter ->
                chapter.onSuccess { showChapter(it) }
                chapter.onFailure { setState { copy(loading = false, failed = true) } }
                chapter.getOrNull()?.let { observeChapter(it.id) }
            }
        }
    }

    private fun showChapter(chapter: Chapter) {
        setState { copy(chapterName = chapter.name) }
    }

    private fun shownChapter(): Flow<DomainResult<Chapter>> =
        combine(chapterRepository.observeHomeChapter(), chapterRepository.observeChapters()) { home, chapters ->
            home.getOrNull()?.let { DomainResult.Success(it) }
                ?: chapters.minByOrNull { it.name }?.let { DomainResult.Success(it) }
                ?: home
        }.distinctUntilChanged()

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

    private suspend fun observeNextMeetup(chapterId: ChapterId) {
        eventRepository.observeNextEvent(chapterId).collectLatest { result ->
            result.onFailure { setState { copy(loading = false, failed = true) } }
            result.onSuccess { event ->
                setState {
                    copy(
                        loading = false,
                        failed = false,
                        nextMeetup = event?.toHomeMeetup(rsvpFor(event)),
                        openingSession = openingSession?.takeIf { it.eventId == event?.id?.value },
                    )
                }
            }
            result.getOrNull()?.let { event ->
                coroutineScope {
                    launch {
                        rsvpRepository.observeRsvp(event.id).collect { rsvp ->
                            setState { copy(nextMeetup = nextMeetup?.copy(rsvp = rsvp.status)) }
                        }
                    }
                    launch {
                        eventRepository.observeSessions(event.id).collect { sessions ->
                            setState { copy(openingSession = sessions.minByOrNull { it.startsAt }?.toHomeSession()) }
                        }
                    }
                }
            }
        }
    }
}
