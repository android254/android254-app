package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.Rsvp
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.notifications.NotificationPromptRepository
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.RsvpRepository
import ke.kotlinke.android254.core.domain.repository.keepRefreshing
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.rules.Phase
import ke.kotlinke.android254.core.domain.rules.checkInPhase
import ke.kotlinke.android254.core.domain.rules.eventPhase
import ke.kotlinke.android254.core.domain.rules.hasEnded
import ke.kotlinke.android254.core.domain.rules.isEventDay
import ke.kotlinke.android254.core.domain.rules.sessionPhase
import ke.kotlinke.android254.core.platform.calendar.CalendarService
import ke.kotlinke.android254.core.platform.share.ShareService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.impl.detail.eventShareText
import ke.kotlinke.android254.feature.events.impl.detail.inPersonVenue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

private val LIVE_CHECK = 10.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailViewModel(
    private val eventRepository: EventRepository,
    private val rsvpRepository: RsvpRepository,
    private val calendarService: CalendarService,
    private val memberRepository: MemberRepository,
    private val notificationPromptRepository: NotificationPromptRepository,
    private val checkInRepository: CheckInRepository,
    private val shareService: ShareService,
    eventId: EventId,
    private val clock: Clock,
) : Android254ViewModel<EventDetailUiState, EventDetailEvent, EventDetailEffect>(EventDetailUiState.Loading) {
    private data class Request(
        val eventId: EventId,
        val attempt: Int,
    )

    private val request = MutableStateFlow(Request(eventId, 0))
    private val visibleEvent = MutableStateFlow<Event?>(null)
    private val visibleRsvp = MutableStateFlow<Rsvp?>(null)
    private val visibleSessions = MutableStateFlow(emptyList<ke.kotlinke.android254.core.domain.events.Session>())
    private val onScreen = MutableStateFlow(false)
    private val isOrganiser = MutableStateFlow<Boolean?>(null)
    private val checkedIn = MutableStateFlow<Int?>(null)
    private val roleAttempts = MutableStateFlow(0)
    private val countAttempts = MutableStateFlow(0)
    private val agendaAttempts = MutableStateFlow(0)
    private var organiserId: MemberId? = null
    private var roleFailed = false
    private var countFailed = false
    private var agendaRead = false
    private var promotionPending = false
    private var refreshQueued = false
    private var actionSequence = 0L
    private var confirmedWriteSequence = 0L

    init {
        viewModelScope.launch {
            request
                .flatMapLatest { current ->
                    eventRepository
                        .observeEvent(current.eventId)
                        .onStart {
                            if (visibleEvent.value?.id != current.eventId) {
                                visibleEvent.value = null
                                visibleSessions.value = emptyList()
                                setState { EventDetailUiState.Loading }
                            }
                        }.catch {
                            val cached = visibleEvent.value?.takeIf { it.id == current.eventId }
                            if (cached != null) {
                                setState { stateFor(cached) }
                            } else {
                                setState { EventDetailUiState.Error(offline = false) }
                            }
                        }.onCompletion { cause ->
                            if (cause == null && visibleEvent.value?.id != current.eventId && request.value == current) {
                                setState { EventDetailUiState.Error(offline = false) }
                            }
                        }
                }.collectLatest { result ->
                    result
                        .onSuccess {
                            visibleEvent.value = it
                            setState { stateFor(it) }
                        }.onFailure { error ->
                            if (visibleEvent.value == null) {
                                setState { EventDetailUiState.Error(offline = error == DomainError.Network) }
                            }
                        }
                }
        }
        viewModelScope.launch {
            request
                .flatMapLatest { current -> rsvpRepository.observeRsvp(current.eventId) }
                .collect { rsvp ->
                    val latest = visibleRsvp.value
                    if (latest == null || rsvp.updatedAt >= latest.updatedAt) {
                        notifyIfPromoted(rsvp)
                        visibleRsvp.value = rsvp
                        updateContent { copy(rsvp = rsvp.status) }
                    }
                }
        }
        viewModelScope.launch {
            roleAttempts
                .flatMapLatest { memberRepository.observeMe().catch { emit(DomainResult.Failure(DomainError.Unknown(it.message))) } }
                .collect { result ->
                    result
                        .onSuccess {
                            roleFailed = false
                            organiserId = it.id.takeIf { _ -> it.isOrganiser }
                            isOrganiser.value = it.isOrganiser
                        }.onFailure { error ->
                            val guest = error == DomainError.Unauthorized
                            organiserId = organiserId.takeUnless { guest }
                            roleFailed = !guest
                            isOrganiser.value = !guest && isOrganiser.value == true
                        }
                    val role = isOrganiser.value
                    val organiser = role == true
                    updateContent {
                        copy(
                            isOrganiser = organiser,
                            roleKnown = role != null,
                            canManage = canManage(event),
                            cancelDialog = cancelDialog && !organiser,
                            confirmationSheet = confirmationSheet && !organiser,
                        ).rechecked()
                    }
                    announcePendingPromotion()
                }
        }
        viewModelScope.launch {
            combine(request, countAttempts) { current, _ -> current }
                .flatMapLatest { current ->
                    isOrganiser
                        .map { it == true }
                        .distinctUntilChanged()
                        .flatMapLatest { organiser ->
                            if (organiser) {
                                checkInRepository
                                    .observeSummary(current.eventId)
                                    .catch { emit(DomainResult.Failure(DomainError.Unknown(it.message))) }
                            } else {
                                flowOf(null)
                            }
                        }
                }.collect { result ->
                    if (result == null) {
                        checkedIn.value = null
                        countFailed = false
                    } else {
                        result
                            .onSuccess {
                                checkedIn.value = it.checkedIn
                                countFailed = false
                            }.onFailure { countFailed = true }
                    }
                    updateContent { rechecked() }
                }
        }
        viewModelScope.launch {
            combine(request, agendaAttempts) { current, _ -> current }
                .flatMapLatest { current ->
                    eventRepository
                        .observeSessions(current.eventId)
                        .catch { emit(emptyList()) }
                        .onStart {
                            visibleSessions.value = emptyList()
                            agendaRead = false
                        }.map { current.eventId to it }
                }.collect { (eventId, sessions) ->
                    val current = request.value.eventId
                    if (eventId != current) {
                        return@collect
                    }
                    val sorted = sessions.sortedBy { it.startsAt }
                    visibleSessions.value = sorted
                    agendaRead = true
                    val content = state.value as? EventDetailUiState.Content
                    if (content != null && content.event.id == current) {
                        setState { content.copy(sessions = sorted, liveSessionId = liveSessionId(content.event), agenda = agendaFor(content.event, content)) }
                    }
                }
        }
        viewModelScope.launch {
            combine(onScreen, state) { visible, current ->
                (current as? EventDetailUiState.Content)?.event?.takeIf { visible && it.status == EventStatus.Scheduled && isEventDay(it, clock.now()) }?.id
            }.distinctUntilChanged()
                .collectLatest { eventId ->
                    if (eventId != null) {
                        coroutineScope {
                            launch { eventRepository.keepRefreshing(eventId) }
                            while (true) {
                                updateContent { copy(liveSessionId = liveSessionId(event)) }
                                delay(LIVE_CHECK)
                            }
                        }
                    }
                }
        }
    }

    override fun onEvent(event: EventDetailEvent) {
        when (event) {
            EventDetailEvent.Retry -> {
                retryFailed()
                request.value = request.value.copy(attempt = request.value.attempt + 1)
            }

            EventDetailEvent.RsvpClicked -> {
                if (!closeActionsIfEnded()) {
                    writeRsvp(PendingAction.Rsvp)
                }
            }

            EventDetailEvent.CancelClicked -> {
                if (!closeActionsIfEnded() && isOrganiser.value == false) {
                    updateContent { copy(cancelDialog = true) }
                }
            }

            EventDetailEvent.KeepRsvpClicked -> {
                updateContent { copy(cancelDialog = false) }
            }

            EventDetailEvent.ConfirmCancelClicked -> {
                updateContent { copy(cancelDialog = false) }
                if (!closeActionsIfEnded()) {
                    writeRsvp(PendingAction.Cancel)
                }
            }

            EventDetailEvent.MapClicked -> {
                val current = state.value as? EventDetailUiState.Content ?: return
                inPersonVenue(current.event.location)?.mapUrl?.let { sendEffect(EventDetailEffect.OpenMap(it)) }
            }

            EventDetailEvent.AgendaRetryClicked -> {
                val current = state.value as? EventDetailUiState.Content ?: return
                if (current.agenda == AgendaStatus.Failed) {
                    updateContent { copy(agenda = AgendaStatus.Retrying) }
                    agendaAttempts.value += 1
                }
            }

            EventDetailEvent.Paused -> {
                onScreen.value = false
            }

            EventDetailEvent.Resumed -> {
                onScreen.value = true
                retryFailed()
                updateContent { rechecked() }
            }

            EventDetailEvent.RefreshPulled -> {
                retryFailed()
                refresh()
            }

            EventDetailEvent.ConfirmationDismissed -> {
                val sheetWasOpen = (state.value as? EventDetailUiState.Content)?.confirmationSheet == true
                updateContent { copy(confirmationSheet = false) }
                if (sheetWasOpen) {
                    askForNotifications()
                }
            }

            EventDetailEvent.NotificationPromptShown -> {
                viewModelScope.launch { notificationPromptRepository.markShown() }
            }

            EventDetailEvent.CheckInClicked -> {
                updateContent { rechecked() }
                val current = state.value as? EventDetailUiState.Content ?: return
                if (current.canCheckIn) {
                    sendEffect(EventDetailEffect.OpenCheckIn)
                }
            }

            EventDetailEvent.ManageClicked -> {
                sendEffect(EventDetailEffect.OpenManage)
            }

            EventDetailEvent.ShareClicked -> {
                val current = state.value as? EventDetailUiState.Content ?: return
                shareService.shareText(eventShareText(current.event))
            }

            EventDetailEvent.AddToCalendarClicked -> {
                val current = state.value as? EventDetailUiState.Content ?: return
                viewModelScope.launch {
                    calendarService
                        .addEvent(current.event)
                        .onFailure { sendEffect(EventDetailEffect.AddToCalendarFailed) }
                }
            }

            is EventDetailEvent.EventChanged -> {
                if (event.eventId != request.value.eventId) {
                    visibleEvent.value = null
                    visibleRsvp.value = null
                    visibleSessions.value = emptyList()
                    checkedIn.value = null
                    countFailed = false
                    promotionPending = false
                    setState { EventDetailUiState.Loading }
                    request.value = Request(event.eventId, request.value.attempt + 1)
                }
            }
        }
    }

    private fun stateFor(event: Event): EventDetailUiState =
        when (event.location) {
            is EventLocation.InPerson -> {
                val old = state.value as? EventDetailUiState.Content
                val ended = hasEndedNow(event)
                EventDetailUiState.Content(
                    event = event,
                    sessions = visibleSessions.value,
                    rsvp = old?.rsvp ?: visibleRsvp.value?.status ?: RsvpStatus.NotResponded,
                    pendingAction = old?.pendingAction,
                    checkingStatus = old?.checkingStatus ?: false,
                    cancelDialog = old?.cancelDialog == true && !ended,
                    confirmationSheet = old?.confirmationSheet == true && !ended,
                    unresolved = old?.unresolved ?: false,
                    actionError = old?.actionError ?: false,
                    refreshing = old?.refreshing ?: false,
                    checkIn = checkInFor(event),
                    isOrganiser = isOrganiser.value == true,
                    hasEnded = ended,
                    roleKnown = isOrganiser.value != null,
                    canManage = canManage(event),
                    liveSessionId = liveSessionId(event),
                    agenda = agendaFor(event, old),
                )
            }

            is EventLocation.Online -> {
                EventDetailUiState.UnsupportedOnline
            }
        }

    private fun agendaFor(
        event: Event,
        old: EventDetailUiState.Content?,
    ): AgendaStatus =
        when {
            visibleSessions.value.isNotEmpty() || event.sessionCount == 0 -> AgendaStatus.Ready
            agendaRead -> AgendaStatus.Failed
            else -> old?.agenda ?: AgendaStatus.Ready
        }

    private fun canManage(event: Event): Boolean = organiserId != null && (event.organisers.isEmpty() || event.organisers.any { it.id == organiserId })

    private fun liveSessionId(event: Event): SessionId? {
        val now = clock.now()
        return visibleSessions.value
            .firstOrNull { sessionPhase(it, now) == Phase.Live }
            ?.id
            ?.takeIf { eventPhase(event, now) == Phase.Live || eventPhase(event, now) == Phase.Upcoming }
    }

    private fun hasEndedNow(event: Event): Boolean = hasEnded(event, clock.now())

    private fun closeActionsIfEnded(): Boolean {
        val content = state.value as? EventDetailUiState.Content ?: return false
        val ended = hasEndedNow(content.event)
        if (ended) {
            updateContent { rechecked() }
        }
        return ended
    }

    private fun EventDetailUiState.Content.rechecked(): EventDetailUiState.Content {
        val ended = hasEndedNow(event)
        return copy(
            checkIn = checkInFor(event),
            hasEnded = ended,
            cancelDialog = cancelDialog && !ended,
            confirmationSheet = confirmationSheet && !ended,
        )
    }

    private fun checkInFor(event: Event): EventCheckIn? {
        if (isOrganiser.value != true) {
            return null
        }
        return checkInPhase(event, clock.now())?.let { EventCheckIn(it, checkedIn.value, countFailed) }
    }

    private fun retryFailed() {
        if (roleFailed) {
            roleAttempts.value += 1
        }
        if (countFailed) {
            countAttempts.value += 1
        }
    }

    private fun updateContent(reduce: EventDetailUiState.Content.() -> EventDetailUiState.Content) {
        setState { (this as? EventDetailUiState.Content)?.reduce() ?: this }
    }

    private fun writeRsvp(action: PendingAction) {
        val initial = state.value as? EventDetailUiState.Content ?: return
        if (isOrganiser.value != false || initial.pendingAction != null || initial.checkingStatus || initial.unresolved || initial.event.status == EventStatus.Cancelled) {
            return
        }
        viewModelScope.launch {
            updateContent { copy(pendingAction = action, actionError = false) }
            val result =
                withTimeoutOrNull(10.seconds) {
                    if (action == PendingAction.Rsvp) {
                        rsvpRepository.rsvp(initial.event.id)
                    } else {
                        rsvpRepository.cancelRsvp(initial.event.id)
                    }
                }
            if (result == null) {
                updateContent { copy(checkingStatus = true) }
                reconcileStatus(action)
            } else {
                var eventCancellationReported = false
                var actionFailed = false
                var signInNeeded = false
                result
                    .onSuccess { applyRsvp(it, action) }
                    .onFailure { error ->
                        actionFailed = true
                        signInNeeded = needsSignIn(error, action)
                        eventCancellationReported = error is ke.kotlinke.android254.core.domain.result.DomainError.Validation
                    }
                if (eventCancellationReported && action == PendingAction.Rsvp) {
                    refreshEventForCancellation(initial.event.chapterId)
                }
                val eventCancelled = (state.value as? EventDetailUiState.Content)?.event?.status == EventStatus.Cancelled
                if (actionFailed) {
                    updateContent { copy(pendingAction = null, checkingStatus = false, actionError = !eventCancelled && !signInNeeded) }
                }
                if (signInNeeded) {
                    sendEffect(EventDetailEffect.SignInToRsvp)
                }
            }
            finishWrite()
        }
    }

    private suspend fun reconcileStatus(action: PendingAction) {
        val result = withTimeoutOrNull(3.seconds) { rsvpRepository.refreshRsvp(request.value.eventId) }
        if (result == null) {
            updateContent { copy(pendingAction = null, checkingStatus = false, unresolved = true) }
        } else {
            result
                .onSuccess {
                    val notCompleted = action == PendingAction.Rsvp && it.status == RsvpStatus.NotResponded
                    applyRsvp(it, action, actionError = notCompleted)
                }.onFailure { error ->
                    val signInNeeded = needsSignIn(error, action)
                    updateContent { copy(pendingAction = null, checkingStatus = false, unresolved = !signInNeeded) }
                    if (signInNeeded) {
                        sendEffect(EventDetailEffect.SignInToRsvp)
                    }
                }
        }
    }

    private fun needsSignIn(
        error: DomainError,
        action: PendingAction,
    ): Boolean = error == DomainError.Unauthorized && action == PendingAction.Rsvp

    private fun applyRsvp(
        rsvp: Rsvp,
        action: PendingAction,
        actionError: Boolean = false,
    ) {
        val status = rsvp.status
        val ended = (state.value as? EventDetailUiState.Content)?.let { hasEndedNow(it.event) } == true
        val newRsvp = action == PendingAction.Rsvp && isOrganiser.value == false && !ended
        visibleRsvp.value = rsvp
        confirmedWriteSequence += 1
        updateContent {
            copy(
                rsvp = status,
                pendingAction = null,
                checkingStatus = false,
                unresolved = false,
                actionError = actionError,
                confirmationSheet = status == RsvpStatus.Going && newRsvp,
            ).rechecked()
        }
        if (status == RsvpStatus.Going && newRsvp) {
            actionSequence += 1
            sendEffect(EventDetailEffect.PlayCelebration(actionSequence))
        }
        if (status is RsvpStatus.Waitlisted && newRsvp) {
            askForNotifications()
        }
        viewModelScope.launch { eventRepository.refreshEvent(rsvp.eventId) }
    }

    private fun askForNotifications() {
        viewModelScope.launch {
            if (notificationPromptRepository.wasShown().getOrNull() == false) {
                sendEffect(EventDetailEffect.AskForNotifications)
            }
        }
    }

    private fun notifyIfPromoted(new: Rsvp) {
        if (isOrganiser.value == true || visibleEvent.value?.let(::hasEndedNow) == true) {
            return
        }
        val content = state.value as? EventDetailUiState.Content
        val writeInFlight = content != null && (content.pendingAction != null || content.checkingStatus)
        if (visibleRsvp.value?.status is RsvpStatus.Waitlisted && new.status == RsvpStatus.Going && !writeInFlight) {
            if (isOrganiser.value == null) {
                promotionPending = true
            } else {
                sendEffect(EventDetailEffect.WaitlistPromoted)
            }
        }
    }

    private fun announcePendingPromotion() {
        if (!promotionPending || isOrganiser.value == null) {
            return
        }
        promotionPending = false
        val stillGoing = visibleRsvp.value?.status == RsvpStatus.Going
        if (isOrganiser.value == false && stillGoing && visibleEvent.value?.let(::hasEndedNow) != true) {
            sendEffect(EventDetailEffect.WaitlistPromoted)
        }
    }

    private suspend fun finishWrite() {
        if (refreshQueued) {
            refreshQueued = false
            refreshNow()
        }
    }

    private fun refresh() {
        val current = state.value as? EventDetailUiState.Content ?: return
        if (current.pendingAction != null || current.checkingStatus) {
            refreshQueued = true
            return
        }
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        val current = state.value as? EventDetailUiState.Content ?: return
        val startingWriteSequence = confirmedWriteSequence
        updateContent { copy(refreshing = true) }
        val result =
            withTimeoutOrNull(3.seconds) {
                coroutineScope {
                    val event = async { eventRepository.refreshEvent(current.event.id) }
                    val rsvp = async { rsvpRepository.refreshRsvp(current.event.id) }
                    event.await() to rsvp.await()
                }
            }
        if (result == null) {
            updateContent { copy(refreshing = false).rechecked() }
            sendEffect(EventDetailEffect.RefreshFailed)
        } else {
            val (eventResult, rsvpResult) = result
            var refreshFailed = false
            var eventGone = false
            eventResult.onFailure {
                if (it is DomainError.NotFound) {
                    eventGone = true
                } else {
                    refreshFailed = true
                }
            }
            if (eventGone) {
                visibleEvent.value = null
                visibleSessions.value = emptyList()
                setState { EventDetailUiState.Error(offline = false) }
                return
            }
            rsvpResult.onFailure { refreshFailed = refreshFailed || it != DomainError.Unauthorized }
            rsvpResult.onSuccess {
                if (confirmedWriteSequence == startingWriteSequence) {
                    notifyIfPromoted(it)
                    visibleRsvp.value = it
                    updateContent { copy(rsvp = it.status, unresolved = false) }
                }
            }
            updateContent { copy(refreshing = false).rechecked() }
            if (refreshFailed) {
                sendEffect(EventDetailEffect.RefreshFailed)
            }
        }
    }

    private suspend fun refreshEventForCancellation(chapterId: ChapterId) {
        withTimeoutOrNull(3.seconds) { eventRepository.refresh(chapterId) }
    }
}
