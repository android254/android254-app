package ke.kotlinke.android254.feature.organise.impl.updates.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.EventUpdateRepository
import ke.kotlinke.android254.core.domain.events.models.EVENT_UPDATE_MAX_LENGTH
import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.time.formatEatShortDateTime
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.launch
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal class MeetupUpdatesViewModel(
    private val eventId: EventId,
    private val repository: EventUpdateRepository,
) : Android254ViewModel<MeetupUpdatesUiState, MeetupUpdatesEvent, MeetupUpdatesEffect>(MeetupUpdatesUiState()) {
    private var requestKey = Uuid.random().toString()

    override fun onEvent(event: MeetupUpdatesEvent) {
        when (event) {
            MeetupUpdatesEvent.Opened, MeetupUpdatesEvent.RetryClicked -> load()
            is MeetupUpdatesEvent.TextChanged -> changeText(event.text)
            MeetupUpdatesEvent.SendClicked -> confirm()
            MeetupUpdatesEvent.SendDismissed -> setState { copy(confirming = false) }
            MeetupUpdatesEvent.SendConfirmed -> send()
        }
    }

    private fun load() {
        setState { copy(loading = sent.isEmpty(), failed = false) }
        viewModelScope.launch {
            repository
                .sentUpdates(eventId)
                .onSuccess { result ->
                    setState { copy(loading = false, audienceCount = result.audienceCount, sent = result.updates.map { it.toSentUpdate() }) }
                }.onFailure { error -> setState { copy(loading = false, failed = sent.isEmpty(), offline = error == DomainError.Network) } }
        }
    }

    private fun changeText(text: String) {
        if (!state.value.sending) {
            requestKey = Uuid.random().toString()
            setState { copy(text = text.take(EVENT_UPDATE_MAX_LENGTH)) }
        }
    }

    private fun confirm() {
        if (state.value.canSend) {
            setState { copy(confirming = true) }
        }
    }

    private fun send() {
        if (!state.value.confirming || !state.value.canSend) {
            return
        }
        setState { copy(confirming = false, sending = true) }
        viewModelScope.launch {
            repository
                .send(eventId, state.value.text.trim(), requestKey)
                .onSuccess { result ->
                    requestKey = Uuid.random().toString()
                    setState { copy(sending = false, text = "", sent = listOf(result.update.toSentUpdate()) + sent) }
                    sendEffect(MeetupUpdatesEffect.Sent(result.notifiedCount))
                }.onFailure { error ->
                    setState { copy(sending = false) }
                    sendEffect(error.toEffect())
                }
        }
    }
}

private fun DomainError.toEffect(): MeetupUpdatesEffect =
    when (this) {
        is DomainError.Conflict, is DomainError.Validation, DomainError.Forbidden, DomainError.NotFound -> MeetupUpdatesEffect.SendRefused
        else -> MeetupUpdatesEffect.SendFailed(offline = this == DomainError.Network)
    }

private fun EventUpdateDomain.toSentUpdate(): SentUpdate = SentUpdate(id = id, text = text, sentAt = sentAt.formatEatShortDateTime())
