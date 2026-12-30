package ke.kotlinke.android254.feature.events.impl.session.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.SavedSessionRepository
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.keepRefreshing
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.rules.sessionPhase
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.platform.share.ShareService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.impl.session.sessionNumber
import ke.kotlinke.android254.feature.events.impl.session.sessionShareText
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class SessionDetailViewModel(
    private val eventRepository: EventRepository,
    private val savedSessionRepository: SavedSessionRepository,
    private val memberRepository: MemberRepository,
    private val shareService: ShareService,
    private val clock: Clock,
    private val sessionId: SessionId,
) : Android254ViewModel<SessionDetailUiState, SessionDetailEvent, SessionDetailEffect>(SessionDetailUiState.Loading) {
    private val attempt = MutableStateFlow(0)
    private val session = MutableStateFlow<Session?>(null)
    private val eventSessions = MutableStateFlow(emptyList<Session>())
    private val eventCancelled = MutableStateFlow(false)
    private val saved = MutableStateFlow(false)
    private val saveCount = MutableStateFlow(0)
    private val onScreen = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            attempt
                .flatMapLatest {
                    eventRepository
                        .observeSession(sessionId)
                        .map<_, Result<DomainResult<Session>>> { Result.success(it) }
                        .catch { emit(Result.failure(it)) }
                }.collect { outcome ->
                    val result = outcome.getOrNull()
                    if (result == null) {
                        if (session.value == null) {
                            setState { SessionDetailUiState.Error(offline = false) }
                        }
                        return@collect
                    }
                    result
                        .onSuccess {
                            session.value = it
                            publish()
                        }.onFailure {
                            if (it is DomainError.NotFound) {
                                session.value = null
                            }
                            if (session.value == null) {
                                setState { SessionDetailUiState.Error(offline = it == DomainError.Network) }
                            }
                        }
                }
        }
        viewModelScope.launch {
            session
                .map { it?.eventId }
                .filterNotNull()
                .distinctUntilChanged()
                .flatMapLatest { eventId -> eventRepository.observeSessions(eventId).catch { } }
                .collect {
                    eventSessions.value = it
                    publish()
                }
        }
        viewModelScope.launch {
            session
                .map { it?.eventId }
                .filterNotNull()
                .distinctUntilChanged()
                .flatMapLatest { eventId -> eventRepository.observeEvent(eventId).catch { } }
                .collect { result ->
                    result.onSuccess {
                        eventCancelled.value = it.status == EventStatus.Cancelled
                        publish()
                    }
                }
        }
        viewModelScope.launch {
            savedSessionRepository.savedSessionIds.collect {
                saved.value = sessionId in it
                publish()
            }
        }
        viewModelScope.launch {
            val myId = memberRepository.observeMe().catch { }.map { it.getOrNull()?.id }
            combine(onScreen, session, myId) { visible, current, me ->
                visible && me != null && current?.speakers.orEmpty().any { it.memberId == me }
            }.distinctUntilChanged()
                .collectLatest { speakerIsLooking ->
                    if (speakerIsLooking) {
                        savedSessionRepository.saveCount(sessionId).onSuccess {
                            saveCount.value = it
                            publish()
                        }
                    }
                }
        }
        viewModelScope.launch {
            session.filterNotNull().distinctUntilChanged().collectLatest { current ->
                while (true) {
                    val now = clock.now()
                    val next = listOf(current.startsAt, current.endsAt).firstOrNull { it > now } ?: break
                    delay(next - now)
                    publish()
                }
            }
        }
        viewModelScope.launch {
            combine(onScreen, session) { visible, current -> current?.takeIf { visible && it.startsAt.toEatDate() == clock.now().toEatDate() }?.eventId }
                .distinctUntilChanged()
                .collectLatest { eventId ->
                    if (eventId != null) {
                        eventRepository.keepRefreshing(eventId)
                    }
                }
        }
    }

    override fun onEvent(event: SessionDetailEvent) {
        when (event) {
            SessionDetailEvent.Retry -> {
                if (session.value == null) {
                    setState { SessionDetailUiState.Loading }
                }
                attempt.value += 1
            }

            SessionDetailEvent.Shown -> {
                onScreen.value = true
            }

            SessionDetailEvent.Hidden -> {
                onScreen.value = false
            }

            SessionDetailEvent.SaveToggled -> {
                val content = state.value as? SessionDetailUiState.Content ?: return
                viewModelScope.launch {
                    savedSessionRepository
                        .setSaved(content.session.id, !content.saved)
                        .onFailure { sendEffect(SessionDetailEffect.SaveFailed) }
                }
            }

            SessionDetailEvent.ShareClicked -> {
                val content = state.value as? SessionDetailUiState.Content ?: return
                shareService.shareText(sessionShareText(content.session))
            }

            is SessionDetailEvent.SpeakerClicked -> {
                sendEffect(SessionDetailEffect.OpenMember(event.memberId))
            }

            is SessionDetailEvent.ResourceClicked -> {
                sendEffect(SessionDetailEffect.OpenLink(event.url))
            }
        }
    }

    private fun publish() {
        val current = session.value ?: return
        setState {
            SessionDetailUiState.Content(
                session = current,
                phase = sessionPhase(current, clock.now()),
                number = sessionNumber(current.id, eventSessions.value),
                eventCancelled = eventCancelled.value,
                saved = saved.value,
                saveCount = saveCount.value,
            )
        }
    }
}
