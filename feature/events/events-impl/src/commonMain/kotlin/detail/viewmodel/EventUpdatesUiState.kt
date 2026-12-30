package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

data class EventUpdatesUiState(
    val updates: List<EventUpdate> = emptyList(),
)

data class EventUpdate(
    val id: String,
    val text: String,
    val sentAt: String,
)

sealed interface EventUpdatesEvent {
    data object Shown : EventUpdatesEvent

    data object Hidden : EventUpdatesEvent
}

sealed interface EventUpdatesEffect
