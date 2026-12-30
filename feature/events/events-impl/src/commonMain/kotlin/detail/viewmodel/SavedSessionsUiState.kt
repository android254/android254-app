package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.ids.SessionId

data class SavedSessionsUiState(
    val savedIds: Set<SessionId> = emptySet(),
)

sealed interface SavedSessionsEvent {
    data class SaveToggled(
        val id: SessionId,
    ) : SavedSessionsEvent
}

sealed interface SavedSessionsEffect {
    data object SaveFailed : SavedSessionsEffect
}
