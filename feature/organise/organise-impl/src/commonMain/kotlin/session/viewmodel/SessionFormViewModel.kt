package ke.kotlinke.android254.feature.organise.impl.session.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.cachedIn
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionFormDomain
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val SEARCH_DEBOUNCE = 300.milliseconds
private val SEARCHING =
    LoadStates(
        refresh = LoadState.Loading,
        prepend = LoadState.NotLoading(endOfPaginationReached = true),
        append = LoadState.NotLoading(endOfPaginationReached = true),
    )

@OptIn(ExperimentalUuidApi::class, ExperimentalCoroutinesApi::class)
internal class SessionFormViewModel(
    private val eventId: EventId,
    private val sessionId: SessionId?,
    private val agenda: AgendaRepository,
    private val meetups: ManagedEventRepository,
    private val members: MemberRepository,
) : Android254ViewModel<SessionFormUiState, SessionFormEvent, SessionFormEffect>(SessionFormUiState(isNew = sessionId == null)) {
    private var requestKey = Uuid.random().toString()
    private var savedForm = SessionForm()
    private var setting: SessionSetting? = null

    val speakerResults: Flow<PagingData<Member>> =
        state
            .map { it.speakerQuery.trim() }
            .distinctUntilChanged()
            .transformLatest { query ->
                if (query.length < SPEAKER_QUERY_MIN) {
                    emit(PagingData.empty())
                } else {
                    emit(PagingData.empty(SEARCHING))
                    delay(SEARCH_DEBOUNCE)
                    emitAll(members.searchMembers(query))
                }
            }.cachedIn(viewModelScope)

    init {
        load()
    }

    override fun onEvent(event: SessionFormEvent) {
        when (event) {
            is SessionFormEvent.TextChanged -> changeText(event.field, event.text)
            is SessionFormEvent.FormatClicked -> change(SessionField.Format) { copy(format = event.format) }
            is SessionFormEvent.PickerOpened -> setState { copy(picker = event.picker) }
            SessionFormEvent.PickerDismissed -> setState { copy(picker = null) }
            is SessionFormEvent.TimePicked -> pickTime(event)
            SessionFormEvent.SpeakerSheetOpened -> setState { copy(addingSpeaker = canAddSpeaker) }
            SessionFormEvent.SpeakerSheetClosed -> closeSpeakerSheet()
            is SessionFormEvent.SpeakerQueryChanged -> setState { copy(speakerQuery = event.query.take(SPEAKER_NAME_MAX)) }
            is SessionFormEvent.SpeakerPicked -> addSpeaker(event.speaker)
            is SessionFormEvent.SpeakerRemoved -> change(SessionField.Speakers) { copy(speakers = speakers - event.speaker) }
            SessionFormEvent.SaveClicked -> save()
            SessionFormEvent.BackClicked -> back()
            SessionFormEvent.DiscardConfirmed -> discard()
            SessionFormEvent.DiscardDismissed -> setState { copy(confirmDiscard = false) }
            SessionFormEvent.RetryClicked -> load()
        }
    }

    private fun load() {
        setState { copy(loading = true, failed = false) }
        viewModelScope.launch {
            coroutineScope {
                val meetup = async { meetups.event(eventId) }
                val sessions = async { agenda.agenda(eventId) }
                val event = meetup.await()
                val list = sessions.await()
                if (event is DomainResult.Success && list is DomainResult.Success) {
                    show(event.value, list.value)
                } else {
                    val offline = listOf(event, list).any { (it as? DomainResult.Failure)?.error == DomainError.Network }
                    setState { copy(loading = false, failed = true, offline = offline) }
                }
            }
        }
    }

    private fun show(
        event: ManagedEventDomain,
        sessions: List<Session>,
    ) {
        val session = sessions.firstOrNull { it.id == sessionId }
        if (sessionId != null && session == null) {
            setState { copy(loading = false, failed = true) }
            return
        }
        savedForm = session?.toForm() ?: newSessionForm(event, sessions)
        setting = sessionSetting(sessionId, event, sessions)
        setState {
            copy(loading = false, form = savedForm, opensAt = event.doorsOpenAt.formatEatClockTime(), endsAt = event.endsAt.formatEatClockTime())
        }
    }

    private fun changeText(
        field: SessionField,
        text: String,
    ) {
        change(field) {
            when (field) {
                SessionField.Title -> copy(title = text)
                SessionField.Description -> copy(description = text)
                SessionField.Room -> copy(room = text)
                else -> this
            }
        }
    }

    private fun pickTime(event: SessionFormEvent.TimePicked) {
        val picker = state.value.picker
        setState { copy(picker = null) }
        when (picker) {
            SessionPicker.Start -> change(SessionField.Start, SessionField.End) { copy(startsAt = event.time) }
            SessionPicker.End -> change(SessionField.Start, SessionField.End) { copy(endsAt = event.time) }
            null -> Unit
        }
    }

    private fun addSpeaker(speaker: SessionSpeaker) {
        if (state.value.canAddSpeaker &&
            state.value.form.speakers
                .none { it.source == speaker.source }
        ) {
            change(SessionField.Speakers) { copy(speakers = speakers + speaker) }
        }
        closeSpeakerSheet()
    }

    private fun closeSpeakerSheet() {
        setState { copy(addingSpeaker = false, speakerQuery = "") }
    }

    private fun change(
        vararg fields: SessionField,
        update: SessionForm.() -> SessionForm,
    ) {
        if (state.value.saving) {
            return
        }
        requestKey = Uuid.random().toString()
        setState {
            val next = form.update()
            copy(form = next, problems = problems - fields.toSet(), changed = next != savedForm)
        }
    }

    private fun back() {
        when {
            state.value.saving -> Unit
            state.value.changed -> setState { copy(confirmDiscard = true) }
            else -> sendEffect(SessionFormEffect.Close)
        }
    }

    private fun discard() {
        setState { copy(confirmDiscard = false) }
        sendEffect(SessionFormEffect.Close)
    }

    private fun save() {
        val setting = setting
        if (!state.value.canSave || setting == null) {
            return
        }
        val problems = state.value.form.problems(setting)
        val form = state.value.form.toDomain(setting.date)
        setState { copy(problems = problems) }
        if (problems.isNotEmpty() || form == null) {
            sendEffect(SessionFormEffect.CheckAnswers)
            return
        }
        setState { copy(saving = true) }
        viewModelScope.launch {
            push(form)
                .onSuccess { sendEffect(SessionFormEffect.Saved(isNew = sessionId == null)) }
                .onFailure(::refuse)
        }
    }

    private suspend fun push(form: SessionFormDomain): DomainResult<List<Session>> =
        when (sessionId) {
            null -> agenda.add(eventId, form, requestKey)
            else -> agenda.update(eventId, sessionId, form)
        }

    private fun refuse(error: DomainError) {
        val refused = refusedField((error as? DomainError.Validation)?.field)
        setState { copy(saving = false, problems = listOfNotNull(refused).toMap()) }
        sendEffect(
            when {
                refused != null -> SessionFormEffect.CheckAnswers
                error is DomainError.Conflict || error == DomainError.NotFound || error == DomainError.Forbidden -> SessionFormEffect.SaveRefused
                else -> SessionFormEffect.SaveFailed(offline = error == DomainError.Network)
            },
        )
    }
}
