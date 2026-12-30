package ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.stageAt
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.organise.api.SessionFormKey
import ke.kotlinke.android254.feature.organise.impl.timeRangeLabel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

internal class AgendaViewModel(
    private val eventId: EventId,
    private val agenda: AgendaRepository,
    private val meetups: ManagedEventRepository,
    private val clock: Clock,
) : Android254ViewModel<AgendaUiState, AgendaEvent, AgendaEffect>(AgendaUiState()) {
    private var stage = EventStageDomain.Upcoming

    override fun onEvent(event: AgendaEvent) {
        when (event) {
            AgendaEvent.Opened, AgendaEvent.RetryClicked -> load()
            AgendaEvent.AddClicked -> sendEffect(AgendaEffect.Navigate(SessionFormKey(eventId.value)))
            is AgendaEvent.ItemClicked -> openItem(event.id)
            is AgendaEvent.MoveUpClicked -> move(event.id, by = -1)
            is AgendaEvent.MoveDownClicked -> move(event.id, by = 1)
            is AgendaEvent.RemoveClicked -> setState { copy(removing = items.firstOrNull { it.id == event.id }) }
            AgendaEvent.RemoveDismissed -> setState { copy(removing = null) }
            AgendaEvent.RemoveConfirmed -> remove()
        }
    }

    private fun load() {
        setState { copy(loading = items.isEmpty(), failed = false) }
        viewModelScope.launch {
            coroutineScope {
                val meetup = async { meetups.event(eventId).onSuccess { stage = it.stageAt(clock.now()) } }
                val sessions = async { agenda.agenda(eventId) }
                val error = listOf(meetup.await(), sessions.await()).firstNotNullOfOrNull { (it as? DomainResult.Failure)?.error }
                when (error) {
                    null -> sessions.await().onSuccess { show(it) }
                    else -> setState { copy(loading = false, failed = items.isEmpty(), offline = error == DomainError.Network) }
                }
            }
        }
    }

    private fun show(sessions: List<Session>) {
        val open = stage == EventStageDomain.Draft || stage == EventStageDomain.Upcoming
        val now = clock.now().takeIf { stage == EventStageDomain.Upcoming } ?: Instant.DISTANT_PAST
        setState { copy(loading = false, failed = false, open = open, items = sessions.toAgendaItems(now), changingId = null) }
    }

    private fun openItem(id: String) {
        val isSession = state.value.items.any { it.id == id && it.format != SessionFormat.Break }
        if (isSession && state.value.open && state.value.changingId == null) {
            sendEffect(AgendaEffect.Navigate(SessionFormKey(eventId.value, id)))
        }
    }

    private fun move(
        id: String,
        by: Int,
    ) {
        val items = state.value.items
        val other = items.getOrNull(items.indexOfFirst { it.id == id } + by) ?: return
        val place =
            when {
                by < 0 -> SessionPlaceDomain.Before(SessionId(other.id))
                else -> SessionPlaceDomain.After(SessionId(other.id))
            }
        change(id) { agenda.place(eventId, SessionId(id), place) }
    }

    private fun remove() {
        val item = state.value.removing ?: return
        setState { copy(removing = null) }
        change(item.id, onDone = { sendEffect(AgendaEffect.Removed) }) { agenda.remove(eventId, SessionId(item.id)) }
    }

    private fun change(
        id: String,
        onDone: () -> Unit = {},
        request: suspend () -> DomainResult<List<Session>>,
    ) {
        if (state.value.changingId != null) {
            return
        }
        setState { copy(changingId = id) }
        viewModelScope.launch {
            request()
                .onSuccess { sessions ->
                    show(sessions)
                    onDone()
                }.onFailure { error ->
                    setState { copy(changingId = null) }
                    when (error) {
                        is DomainError.Conflict, DomainError.NotFound, DomainError.Forbidden -> {
                            sendEffect(AgendaEffect.ChangeRefused)
                            load()
                        }

                        else -> {
                            sendEffect(AgendaEffect.ChangeFailed(offline = error == DomainError.Network))
                        }
                    }
                }
        }
    }
}

private fun List<Session>.toAgendaItems(now: Instant): List<AgendaItem> =
    mapIndexed { index, session ->
        AgendaItem(
            id = session.id.value,
            title = session.title,
            time = timeRangeLabel(session.startsAt, session.endsAt),
            format = session.format,
            room = session.room,
            speakers = session.speakers.map { it.name },
            canMoveUp = index > 0 && this[index - 1].startsAt > now,
            canMoveDown = index < lastIndex && session.startsAt > now,
        )
    }
