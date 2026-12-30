package ke.kotlinke.android254.feature.events.impl.ticket.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.rules.isEventDay
import ke.kotlinke.android254.core.platform.vibration.VibrationPattern
import ke.kotlinke.android254.core.platform.vibration.VibrationService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class TicketViewModel(
    private val rsvpRepository: RsvpRepository,
    private val eventRepository: EventRepository,
    private val clock: Clock,
    private val connectivityMonitor: ConnectivityMonitor,
    private val vibrationService: VibrationService,
    private val eventId: EventId,
) : Android254ViewModel<TicketUiState, TicketEvent, TicketEffect>(TicketUiState.Loading) {
    private val attempt = MutableStateFlow(0)
    private var offline = false
    private var openedBefore = false
    private val onScreen = MutableStateFlow(false)
    private var awaitingWelcome = false

    init {
        viewModelScope.launch {
            connectivityMonitor.isOnline.collect { online ->
                offline = !online
                val current = state.value
                if (current is TicketUiState.Content) {
                    setState { current.copy(offline = offline) }
                }
            }
        }
        viewModelScope.launch {
            attempt
                .flatMapLatest {
                    combine(
                        rsvpRepository.observeTicket(eventId).tracked(),
                        eventRepository.observeEvent(eventId).tracked(),
                    ) { ticket, event -> Pair(ticket, event) }
                }.collect { (ticket, event) -> publish(ticket, event) }
        }
        viewModelScope.launch {
            combine(state, onScreen) { current, visible -> visible && current.awaitsCheckIn() }
                .distinctUntilChanged()
                .collectLatest { waiting ->
                    while (waiting) {
                        delay(CHECK_IN_REFRESH)
                        rsvpRepository.refreshTicket(eventId)
                    }
                }
        }
    }

    override fun onEvent(event: TicketEvent) {
        when (event) {
            TicketEvent.Retry -> {
                if (state.value !is TicketUiState.Content) {
                    setState { TicketUiState.Loading }
                }
                attempt.value += 1
            }

            TicketEvent.Resumed -> {
                if (openedBefore) {
                    attempt.value += 1
                }
                openedBefore = true
                onScreen.value = true
                welcomeIfJustCheckedIn()
            }

            TicketEvent.Paused -> {
                onScreen.value = false
            }
        }
    }

    private fun TicketUiState.awaitsCheckIn(): Boolean = this is TicketUiState.Content && today && !offline && ticket.checkedInAt == null

    private fun <T> Flow<DomainResult<T>>.tracked(): Flow<DomainResult<T>?> {
        val source: Flow<DomainResult<T>?> = this
        return source
            .onStart { emit(null) }
            .catch { emit(DomainResult.Failure(DomainError.Unknown(it.message))) }
    }

    private fun publish(
        ticketResult: DomainResult<Ticket>?,
        eventResult: DomainResult<Event>?,
    ) {
        val current = state.value
        when {
            ticketResult is DomainResult.Failure && ticketResult.error is DomainError.NotFound -> {
                setState { TicketUiState.NoTicket }
            }

            ticketResult is DomainResult.Success && eventResult is DomainResult.Success -> {
                val ticket = ticketResult.value
                val event = eventResult.value
                setState { TicketUiState.Content(ticket, event, isEventDay(event, clock.now()), offline) }
                if (ticket.checkedInAt == null) {
                    awaitingWelcome = true
                }
                welcomeIfJustCheckedIn()
            }

            current is TicketUiState.Content || current is TicketUiState.NoTicket -> {
                return
            }

            ticketResult is DomainResult.Failure || eventResult is DomainResult.Failure -> {
                setState { TicketUiState.Error(offline = ticketResult.isOffline() || eventResult.isOffline()) }
            }
        }
    }

    private fun welcomeIfJustCheckedIn() {
        val content = state.value as? TicketUiState.Content ?: return
        val checkedInAt = content.ticket.checkedInAt ?: return
        if (awaitingWelcome && onScreen.value) {
            awaitingWelcome = false
            if ((clock.now() - checkedInAt).absoluteValue <= WELCOME_WINDOW) {
                vibrationService.vibrate(VibrationPattern.Accepted)
                sendEffect(
                    TicketEffect.Welcome(
                        firstName =
                            content.ticket.attendeeName
                                .trim()
                                .substringBefore(' '),
                        eventTitle = content.event.title,
                    ),
                )
            }
        }
    }

    private fun DomainResult<*>?.isOffline(): Boolean = this is DomainResult.Failure && error == DomainError.Network

    private companion object {
        val CHECK_IN_REFRESH = 3.seconds
        val WELCOME_WINDOW = 2.minutes
    }
}
