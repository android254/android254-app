package ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.organiser.AgendaRepository
import ke.kotlinke.android254.core.domain.organiser.ManagedEventRepository
import ke.kotlinke.android254.core.domain.organiser.models.AgendaTimesDomain
import ke.kotlinke.android254.core.domain.organiser.models.BreakFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.domain.organiser.models.ManagedEventDomain
import ke.kotlinke.android254.core.domain.organiser.models.SessionPlaceDomain
import ke.kotlinke.android254.core.domain.organiser.models.TimesFormDomain
import ke.kotlinke.android254.core.domain.organiser.models.stageAt
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.rules.sessionPhase
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.organise.api.SessionFormKey
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.instantOf
import ke.kotlinke.android254.feature.organise.impl.timeRangeLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal const val PLANNED_TIMES = "planned-times"

private val REFRESH_EVERY = 30.seconds
private val PREVIEW_AFTER = 300.milliseconds

@OptIn(ExperimentalUuidApi::class)
internal class AgendaViewModel(
    private val eventId: EventId,
    private val agenda: AgendaRepository,
    private val meetups: ManagedEventRepository,
    private val clock: Clock,
) : Android254ViewModel<AgendaUiState, AgendaEvent, AgendaEffect>(AgendaUiState()) {
    private var meetup: ManagedEventDomain? = null
    private var requestKey = Uuid.random().toString()
    private var watching: Job? = null
    private var previewing: Job? = null
    private var sessions = emptyList<Session>()
    private var changes = 0

    override fun onEvent(event: AgendaEvent) {
        when (event) {
            AgendaEvent.Opened -> watch()
            AgendaEvent.Paused -> watching?.cancel()
            AgendaEvent.RetryClicked -> load()
            is AgendaEvent.StartClicked -> openTimes(event.id, starting = true)
            is AgendaEvent.TimesClicked -> openTimes(event.id, starting = false)
            is AgendaEvent.TimesChanged -> preview(event.form)
            is AgendaEvent.TimesPickerOpened -> setState { copy(timesForm = timesForm?.copy(picker = event.picker)) }
            AgendaEvent.TimesPickerDismissed -> setState { copy(timesForm = timesForm?.copy(picker = null)) }
            is AgendaEvent.TimePicked -> state.value.timesForm?.let { preview(it.picked(event.time)) }
            AgendaEvent.TimesSaveClicked -> saveTimes()
            AgendaEvent.TimesDismissed -> closeTimes()
            AgendaEvent.PlannedTimesClicked -> change(PLANNED_TIMES) { agenda.followPlannedTimes(eventId) }
            AgendaEvent.AddClicked -> sendEffect(AgendaEffect.Navigate(SessionFormKey(eventId.value)))
            is AgendaEvent.ItemClicked -> openItem(event.id)
            is AgendaEvent.MoveUpClicked -> move(event.id, by = -1)
            is AgendaEvent.MoveDownClicked -> move(event.id, by = 1)
            is AgendaEvent.RemoveClicked -> setState { copy(removing = items.firstOrNull { it.id == event.id }) }
            AgendaEvent.RemoveDismissed -> setState { copy(removing = null) }
            AgendaEvent.RemoveConfirmed -> remove()
            is AgendaEvent.AddBreakClicked -> openNewBreak(event.title)
            is AgendaEvent.BreakChanged -> changeBreak(event.form)
            AgendaEvent.BreakSaveClicked -> saveBreak()
            AgendaEvent.BreakDismissed -> setState { copy(breakForm = breakForm?.takeIf { it.saving }) }
        }
    }

    private fun openNewBreak(title: String) {
        val items = state.value.items
        val places =
            listOfNotNull(BreakPlace(after = null, title = null).takeIf { items.firstOrNull()?.startsLater == true }) +
                items.filter { it.breakFits }.map { BreakPlace(after = it.id, title = it.title) }
        val usual = places.firstOrNull { it.after != null } ?: return
        changeBreak(BreakForm(title = title, after = usual.after, places = places))
    }

    private fun changeBreak(form: BreakForm) {
        if (state.value.breakForm?.saving == true) {
            return
        }
        requestKey = Uuid.random().toString()
        setState { copy(breakForm = form.copy(title = form.title.take(BREAK_TITLE_MAX), problem = null)) }
    }

    private fun saveBreak() {
        val form = state.value.breakForm?.takeIf { it.canSave } ?: return
        setState { copy(breakForm = form.copy(saving = true, problem = null)) }
        changes += 1
        viewModelScope.launch {
            push(form)
                .onSuccess { sessions ->
                    setState { copy(breakForm = null) }
                    show(sessions)
                    sendEffect(AgendaEffect.BreakSaved)
                }.onFailure { error -> refuseBreak(form, error) }
        }
    }

    private suspend fun push(form: BreakForm): DomainResult<List<Session>> {
        val details = BreakFormDomain(title = form.title.trim(), minutes = form.minutes)
        return when (form.id) {
            null -> agenda.addBreak(eventId, details, form.after?.let(::SessionId), requestKey)
            else -> agenda.updateBreak(eventId, SessionId(form.id), details)
        }
    }

    private fun refuseBreak(
        form: BreakForm,
        error: DomainError,
    ) {
        if (error.isOutOfDate()) {
            setState { copy(breakForm = null) }
            sendEffect(AgendaEffect.ChangeRefused)
            load()
            return
        }
        val problem =
            when (error) {
                DomainError.Network -> BreakProblem.Offline
                is DomainError.Validation -> BreakProblem.NotAccepted
                else -> BreakProblem.Failed
            }
        setState { copy(breakForm = form.copy(saving = false, problem = problem)) }
    }

    private fun watch() {
        load()
        watching?.cancel()
        watching =
            viewModelScope.launch {
                while (true) {
                    delay(REFRESH_EVERY)
                    if (state.value.running && state.value.changingId == null) {
                        load()
                    }
                }
            }
    }

    private fun load() {
        val changesBefore = changes
        setState { copy(loading = items.isEmpty(), failed = false) }
        viewModelScope.launch {
            coroutineScope {
                val details = async { meetups.event(eventId).onSuccess { meetup = it } }
                val sessions = async { agenda.agenda(eventId) }
                val error = listOf(details.await(), sessions.await()).firstNotNullOfOrNull { (it as? DomainResult.Failure)?.error }
                when {
                    error != null -> setState { copy(loading = false, failed = items.isEmpty(), offline = error == DomainError.Network) }
                    changes == changesBefore -> sessions.await().onSuccess { show(it) }
                }
            }
        }
    }

    private fun show(sessions: List<Session>) {
        this.sessions = sessions
        val now = clock.now()
        val stage = meetup?.stageAt(now) ?: EventStageDomain.Upcoming
        val open = stage == EventStageDomain.Draft || stage == EventStageDomain.Upcoming
        val running = meetup?.isRunning(now) == true
        val items = sessions.toAgendaItems(now.takeIf { stage == EventStageDomain.Upcoming } ?: Instant.DISTANT_PAST, running)
        setState {
            copy(
                loading = false,
                failed = false,
                open = open,
                items = items,
                changingId = null,
                running = running,
                picked = running && sessions.any { it.pickedPhase != null },
                nextUpId =
                    sessions
                        .firstOrNull { running && sessionPhase(it, now) == Phase.Upcoming }
                        ?.id
                        ?.value,
            )
        }
    }

    private fun openTimes(
        id: String,
        starting: Boolean,
    ) {
        val item = state.value.items.firstOrNull { it.id == id } ?: return
        val session = sessions.firstOrNull { it.id.value == id } ?: return
        val allowed =
            when (starting) {
                true -> item.canStart
                false -> item.canChangeTimes
            }
        if (state.value.changingId != null || !state.value.open || !allowed) {
            return
        }
        preview(
            TimesForm(
                id = id,
                title = item.title,
                starting = starting,
                previousStartsAt = session.startsAt,
                previousEndsAt = session.endsAt,
                canMoveStart = !starting && session.pickedPhase != Phase.Live,
            ),
        )
    }

    private fun preview(form: TimesForm) {
        if (state.value.timesForm?.saving == true) {
            return
        }
        previewing?.cancel()
        if (form.minutes < SHORTEST_MINUTES) {
            setState { copy(timesForm = form.copy(changes = null, meetupEnds = null, problem = TimesProblem.TooShort)) }
            return
        }
        val asked = form.copy(changes = null, meetupEnds = null, problem = null)
        if (!form.starting && !form.edited) {
            setState { copy(timesForm = asked.copy(changes = emptyList())) }
            return
        }
        setState { copy(timesForm = asked) }
        previewing =
            viewModelScope.launch {
                delay(PREVIEW_AFTER)
                val times =
                    when {
                        form.starting -> agenda.previewStart(eventId, SessionId(form.id), form.moveLater)
                        else -> agenda.previewTimes(eventId, SessionId(form.id), form.toDomain())
                    }
                times
                    .onSuccess { setState { copy(timesForm = asked.copy(changes = sessions.changesTo(it), meetupEnds = it.laterEnd())) } }
                    .onFailure { refuseTimes(asked, it) }
            }
    }

    private fun AgendaTimesDomain.laterEnd(): String? = endsAt.takeIf { ends -> meetup?.let { ends > it.endsAt } == true }?.formatEatClockTime()

    private fun saveTimes() {
        val form = state.value.timesForm?.takeIf { it.canSave } ?: return
        setState { copy(timesForm = form.copy(saving = true)) }
        changes += 1
        viewModelScope.launch {
            val saved =
                when {
                    form.starting -> agenda.start(eventId, SessionId(form.id), form.moveLater)
                    else -> agenda.changeTimes(eventId, SessionId(form.id), form.toDomain())
                }
            saved
                .onSuccess { sessions ->
                    setState { copy(timesForm = null) }
                    show(sessions)
                    sendEffect(
                        when {
                            form.starting -> AgendaEffect.Started(form.title)
                            else -> AgendaEffect.TimesSaved
                        },
                    )
                    load()
                }.onFailure { refuseTimes(form, it) }
        }
    }

    private fun closeTimes() {
        if (state.value.timesForm?.saving != true) {
            previewing?.cancel()
            setState { copy(timesForm = null) }
        }
    }

    private fun refuseTimes(
        form: TimesForm,
        error: DomainError,
    ) {
        if (error.isOutOfDate()) {
            setState { copy(timesForm = null) }
            sendEffect(AgendaEffect.ChangeRefused)
            load()
            return
        }
        val problem =
            when {
                error == DomainError.Network -> TimesProblem.Offline
                error is DomainError.Validation && error.field == "overlap" -> TimesProblem.Overlap
                error is DomainError.Validation -> TimesProblem.NotAccepted
                else -> TimesProblem.Failed
            }
        setState { copy(timesForm = form.copy(saving = false, problem = problem)) }
    }

    private fun openItem(id: String) {
        val item = state.value.items.firstOrNull { it.id == id }
        if (item == null || !item.canOpen || !state.value.open || state.value.changingId != null) {
            return
        }
        if (item.isBreak) {
            changeBreak(BreakForm(id = id, title = item.title, minutes = item.minutes))
        } else {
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
        change(item.id, onDone = { sendEffect(AgendaEffect.Removed) }) {
            when (item.isBreak) {
                true -> agenda.removeBreak(eventId, SessionId(item.id))
                false -> agenda.remove(eventId, SessionId(item.id))
            }
        }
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
        changes += 1
        viewModelScope.launch {
            request()
                .onSuccess { sessions ->
                    show(sessions)
                    onDone()
                }.onFailure { error ->
                    setState { copy(changingId = null) }
                    if (error.isOutOfDate()) {
                        sendEffect(AgendaEffect.ChangeRefused)
                        load()
                    } else {
                        sendEffect(AgendaEffect.ChangeFailed(offline = error == DomainError.Network))
                    }
                }
        }
    }
}

private fun DomainError.isOutOfDate(): Boolean = this is DomainError.Conflict || this == DomainError.NotFound || this == DomainError.Forbidden

internal fun ManagedEventDomain.isRunning(now: Instant): Boolean = stageAt(now) == EventStageDomain.Upcoming && (startsAt <= now || startsAt.toEatDate() == now.toEatDate())

internal fun List<Session>.toAgendaItems(
    now: Instant,
    running: Boolean,
): List<AgendaItem> =
    mapIndexed { index, session ->
        val live = running && sessionPhase(session, now) == Phase.Live
        AgendaItem(
            id = session.id.value,
            title = session.title,
            time = timeRangeLabel(session.startsAt, session.endsAt),
            format = session.format,
            room = session.room,
            speakers = session.speakers.map { it.name },
            minutes = (session.endsAt - session.startsAt).inWholeMinutes.toInt(),
            canMoveUp = index > 0 && this[index - 1].startsAt > now,
            canMoveDown = index < lastIndex && session.startsAt > now,
            canOpen = session.format != SessionFormat.Break || session.endsAt > now,
            startsLater = session.startsAt > now,
            breakFits = getOrNull(index + 1)?.let { it.startsAt > now } ?: true,
            live = live,
            plannedForNow = live && session.pickedPhase == null,
            canStart = running && !(live && session.pickedPhase != null),
            canChangeTimes = !running || sessionPhase(session, now) != Phase.Ended,
        )
    }

private fun TimesForm.picked(time: LocalTime): TimesForm {
    val instant = instantOf(previousStartsAt.toEatDate(), time)
    return when (picker) {
        TimesPicker.Start -> copy(startsAt = instant, endsAt = instant + (endsAt - startsAt), picker = null)
        TimesPicker.End -> copy(endsAt = instant, picker = null)
        null -> this
    }
}

private fun TimesForm.toDomain(): TimesFormDomain =
    TimesFormDomain(
        startsAt = startsAt,
        endsAt = endsAt,
        previousStartsAt = previousStartsAt,
        previousEndsAt = previousEndsAt,
        moveLater = moveLater,
    )

private fun List<Session>.changesTo(times: AgendaTimesDomain): List<TimeChange> =
    times.sessions.mapNotNull { new ->
        firstOrNull { it.id == new.id && (it.startsAt != new.startsAt || it.endsAt != new.endsAt) }?.let { old ->
            TimeChange(title = old.title, before = timeRangeLabel(old.startsAt, old.endsAt), after = timeRangeLabel(new.startsAt, new.endsAt))
        }
    }
