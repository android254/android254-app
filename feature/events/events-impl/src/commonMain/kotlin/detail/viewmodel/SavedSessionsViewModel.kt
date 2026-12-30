package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.SavedSessionRepository
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.launch

class SavedSessionsViewModel(
    private val savedSessionRepository: SavedSessionRepository,
) : Android254ViewModel<SavedSessionsUiState, SavedSessionsEvent, SavedSessionsEffect>(SavedSessionsUiState()) {
    init {
        viewModelScope.launch {
            savedSessionRepository.savedSessionIds.collect { ids -> setState { copy(savedIds = ids) } }
        }
    }

    override fun onEvent(event: SavedSessionsEvent) {
        when (event) {
            is SavedSessionsEvent.SaveToggled -> {
                viewModelScope.launch {
                    savedSessionRepository
                        .setSaved(event.id, event.id !in state.value.savedIds)
                        .onFailure { sendEffect(SavedSessionsEffect.SaveFailed) }
                }
            }
        }
    }
}
