package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId

sealed interface EventDetailUiState {
    data object Loading : EventDetailUiState

    data class Content(
        val event: Event,
        val sessions: List<Session> = emptyList(),
    ) : EventDetailUiState

    data object Error : EventDetailUiState

    data object UnsupportedOnline : EventDetailUiState
}

sealed interface EventDetailEvent {
    data object Retry : EventDetailEvent
    data class EventChanged(val eventId: EventId) : EventDetailEvent
}

sealed interface EventDetailEffect
