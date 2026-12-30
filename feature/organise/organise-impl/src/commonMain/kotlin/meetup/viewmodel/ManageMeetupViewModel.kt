package ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.canAnnounce
import ke.kotlinke.android254.core.domain.organiser.models.canCancel
import ke.kotlinke.android254.core.domain.organiser.models.canEdit
import ke.kotlinke.android254.core.domain.organiser.models.canRemove
import ke.kotlinke.android254.core.domain.organiser.models.stageAt
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.organise.api.MeetupAgendaKey
import ke.kotlinke.android254.feature.organise.api.MeetupFormKey
import ke.kotlinke.android254.feature.organise.api.MeetupUpdatesKey
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.isRunning
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.toAgendaItems
import ke.kotlinke.android254.feature.organise.impl.dateLabel
import ke.kotlinke.android254.feature.organise.impl.shortDateLabel
import ke.kotlinke.android254.feature.organise.impl.timeRangeLabel
import ke.kotlinke.android254.feature.organise.impl.venueName
import ke.kotlinke.android254.feature.ratings.api.FeedbackKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

internal class ManageMeetupViewModel(
    private val eventId: EventId,
    private val repository: ManagedEventRepository,
    private val agenda: AgendaRepository,
    private val clock: Clock,
) : Android254ViewModel<ManageMeetupUiState, ManageMeetupEvent, ManageMeetupEffect>(ManageMeetupUiState()) {
    private var loading: Job? = null
    private var loadingAgenda: Job? = null
    private var event: ManagedEventDomain? = null
    private var sessions: List<Session>? = null

    override fun onEvent(event: ManageMeetupEvent) {
        when (event) {
            ManageMeetupEvent.Opened -> load()
            ManageMeetupEvent.RetryClicked -> load()
            ManageMeetupEvent.EditClicked -> sendEffect(ManageMeetupEffect.Navigate(MeetupFormKey(eventId = eventId.value)))
            ManageMeetupEvent.CopyClicked -> sendEffect(ManageMeetupEffect.Navigate(MeetupFormKey(copiedFromEventId = eventId.value)))
            ManageMeetupEvent.ViewPageClicked -> sendEffect(ManageMeetupEffect.Navigate(EventDetailKey(eventId.value)))
            ManageMeetupEvent.FeedbackClicked -> sendEffect(ManageMeetupEffect.Navigate(FeedbackKey(eventId.value)))
            ManageMeetupEvent.UpdatesClicked -> sendEffect(ManageMeetupEffect.Navigate(MeetupUpdatesKey(eventId.value)))
            ManageMeetupEvent.AgendaClicked -> sendEffect(ManageMeetupEffect.Navigate(MeetupAgendaKey(eventId.value)))
            is ManageMeetupEvent.ActionClicked -> confirm(event.action)
            ManageMeetupEvent.ActionDismissed -> setState { copy(confirming = null) }
            ManageMeetupEvent.ActionConfirmed -> run()
        }
    }

    private fun load() {
        if (loading?.isActive == true || state.value.running != null) {
            return
        }
        setState { copy(loading = meetup == null, failed = false) }
        loadAgenda()
        loading =
            viewModelScope.launch {
                repository
                    .event(eventId)
                    .onSuccess(::show)
                    .onFailure { error ->
                        val hasMeetup = state.value.meetup != null
                        val offline = error == DomainError.Network
                        setState { copy(loading = false, failed = !hasMeetup, offline = offline) }
                        if (hasMeetup) {
                            sendEffect(ManageMeetupEffect.RefreshFailed(offline))
                        }
                    }
            }
    }

    private fun loadAgenda() {
        loadingAgenda?.cancel()
        loadingAgenda =
            viewModelScope.launch {
                agenda
                    .agenda(eventId)
                    .onSuccess { latest ->
                        sessions = latest
                        showAgenda()
                    }.onFailure { setState { copy(agendaFailed = agenda == null) } }
            }
    }

    private fun show(event: ManagedEventDomain) {
        this.event = event
        setState { copy(loading = false, failed = false, meetup = event.toDetails(clock.now())) }
        showAgenda()
    }

    private fun showAgenda() {
        val now = clock.now()
        val running = event?.isRunning(now) ?: return
        val items = sessions?.toAgendaItems(now, running) ?: return
        setState { copy(agenda = items, agendaFailed = false) }
    }

    private fun confirm(action: MeetupAction) {
        if (state.value.running == null) {
            setState { copy(confirming = action) }
        }
    }

    private fun run() {
        val action = state.value.confirming ?: return
        loading?.cancel()
        setState { copy(confirming = null, running = action, loading = false) }
        viewModelScope.launch {
            when (action) {
                MeetupAction.Publish -> repository.publish(eventId).finish(action, ::show) { ManageMeetupEffect.Published }
                MeetupAction.Announce -> repository.announce(eventId).finish(action, { show(it.event) }) { ManageMeetupEffect.Announced(it.notifiedCount) }
                MeetupAction.Cancel -> repository.cancel(eventId).finish(action, ::show) { ManageMeetupEffect.Cancelled }
                MeetupAction.Remove -> repository.remove(eventId).finish(action, {}) { ManageMeetupEffect.Removed }
            }
        }
    }

    private fun <T> DomainResult<T>.finish(
        action: MeetupAction,
        update: (T) -> Unit,
        effect: (T) -> ManageMeetupEffect,
    ) {
        setState { copy(running = null) }
        onSuccess {
            update(it)
            sendEffect(effect(it))
        }
        onFailure { error ->
            when (error) {
                is DomainError.Conflict, is DomainError.Validation -> {
                    sendEffect(ManageMeetupEffect.ActionRefused(action))
                    load()
                }

                else -> {
                    sendEffect(ManageMeetupEffect.ActionFailed(offline = error == DomainError.Network))
                }
            }
        }
    }
}

private fun ManagedEventDomain.toDetails(now: Instant): MeetupDetails =
    MeetupDetails(
        title = title,
        description = description,
        stage = stageAt(now),
        date = dateLabel(startsAt.toEatDate()),
        time = timeRangeLabel(startsAt, endsAt),
        venue = location.venueName(),
        goingCount = goingCount,
        capacity = capacity,
        posterUrl = posterUrl,
        topics = topics.map { it.name },
        organisers = organisers.map { MeetupOrganiser(name = it.displayName, avatarUrl = it.avatarUrl) },
        announcement =
            MeetupAnnouncement(
                sent = announcedAt != null,
                canSend = canAnnounce(now),
                day = shortDateLabel(startsAt.toEatDate()),
                time = startsAt.formatEatClockTime(),
            ).takeIf { stageAt(now) == EventStageDomain.Upcoming && (it.sent || it.canSend) },
        canEdit = canEdit(now),
        canCancel = canCancel(now),
        canRemove = canRemove(),
        canRun = canRun,
    )
