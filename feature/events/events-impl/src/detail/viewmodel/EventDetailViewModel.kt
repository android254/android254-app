package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailViewModel(
    private val eventRepository: EventRepository,
    eventId: EventId,
) : Android254ViewModel<EventDetailUiState, EventDetailEvent, EventDetailEffect>(EventDetailUiState.Loading) {
    private data class Request(val eventId: EventId, val attempt: Int)

    private val request = MutableStateFlow(Request(eventId, 0))
    private val visibleEvent = MutableStateFlow<Event?>(null)
    private val visibleSessions = MutableStateFlow(emptyList<ke.kotlinke.android254.core.domain.events.Session>())

    init {
        viewModelScope.launch {
            request.flatMapLatest { current ->
                eventRepository.observeEvent(current.eventId).onStart {
                    if (visibleEvent.value?.id != current.eventId) {
                        visibleEvent.value = null
                        visibleSessions.value = emptyList()
                        setState { EventDetailUiState.Loading }
                    }
                }.catch {
                    val cached = visibleEvent.value?.takeIf { it.id == current.eventId }
                    if (cached != null) {
                        setState { stateFor(cached) }
                    } else {
                        setState { EventDetailUiState.Error }
                    }
                }.onCompletion { cause ->
                    if (cause == null && visibleEvent.value?.id != current.eventId && request.value == current) {
                        setState { EventDetailUiState.Error }
                    }
                }
            }.collectLatest { result ->
                when (result) {
                    is DomainResult.Success -> {
                        visibleEvent.value = result.value
                        setState { stateFor(result.value) }
                    }

                    is DomainResult.Failure -> {
                        if (visibleEvent.value == null) setState { EventDetailUiState.Error }
                    }
                }
            }
        }
        viewModelScope.launch {
            request.flatMapLatest { current ->
                eventRepository.observeSessions(current.eventId)
                    .catch { emit(emptyList()) }
                    .onStart { visibleSessions.value = emptyList() }
                    .map { current.eventId to it }
            }.collect { (eventId, sessions) ->
                val current = request.value.eventId
                if (eventId != current) return@collect
                val sorted = sessions.sortedBy { it.startsAt }
                visibleSessions.value = sorted
                val content = state.value as? EventDetailUiState.Content
                if (content != null && content.event.id == current) {
                    setState { EventDetailUiState.Content(content.event, sorted) }
                }
            }
        }
    }

    override fun onEvent(event: EventDetailEvent) {
        when (event) {
            EventDetailEvent.Retry -> request.value = request.value.copy(attempt = request.value.attempt + 1)
            is EventDetailEvent.EventChanged -> {
                if (event.eventId != request.value.eventId) {
                    visibleEvent.value = null
                    visibleSessions.value = emptyList()
                    setState { EventDetailUiState.Loading }
                    request.value = Request(event.eventId, request.value.attempt + 1)
                }
            }
        }
    }

    private fun stateFor(event: Event): EventDetailUiState =
        when (event.location) {
            is EventLocation.InPerson -> EventDetailUiState.Content(event, visibleSessions.value)
            is EventLocation.Online -> EventDetailUiState.UnsupportedOnline
        }

}
