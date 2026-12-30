package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.time.formatEatShortDateTime
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class EventUpdatesViewModel(
    private val eventId: EventId,
    private val repository: EventUpdateRepository,
) : Android254ViewModel<EventUpdatesUiState, EventUpdatesEvent, EventUpdatesEffect>(EventUpdatesUiState()) {
    private var watching: Job? = null

    override fun onEvent(event: EventUpdatesEvent) {
        watching?.cancel()
        when (event) {
            EventUpdatesEvent.Shown -> watch()
            EventUpdatesEvent.Hidden -> watching = null
        }
    }

    private fun watch() {
        watching =
            viewModelScope.launch {
                repository.observeUpdates(eventId).collect { updates ->
                    setState { copy(updates = updates.map { EventUpdate(id = it.id, text = it.text, sentAt = it.sentAt.formatEatShortDateTime()) }) }
                }
            }
    }
}
