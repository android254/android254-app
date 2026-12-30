package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.platform.vibration.VibrationPattern
import ke.kotlinke.android254.core.platform.vibration.VibrationService
import ke.kotlinke.android254.core.ui.components.filterManualCode
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CheckInScannerViewModel(
    private val eventId: EventId,
    private val eventRepository: EventRepository,
    private val checkInRepository: CheckInRepository,
    private val clock: Clock,
    private val connectivityMonitor: ConnectivityMonitor,
    private val analytics: Analytics,
    private val vibrationService: VibrationService,
) : Android254ViewModel<CheckInScannerUiState, CheckInScannerEvent, CheckInScannerEffect>(CheckInScannerUiState()) {
    private var countJob: Job? = null
    private var eventFailed = false
    private var summaryFailed = false
    private var lastAttempt: Attempt? = null
    private var handledPayload: String? = null
    private var ignoredPayload: String? = null
    private var ignoredPayloadSeenAt = Instant.DISTANT_PAST

    init {
        viewModelScope.launch {
            connectivityMonitor.isOnline.collect { online ->
                val isBackOnline = online && state.value.isOffline
                setState { copy(isOffline = !online) }
                if (isBackOnline && state.value.countFailed) {
                    observeCount()
                }
            }
        }
        observeCount()
    }

    override fun onEvent(event: CheckInScannerEvent) {
        when (event) {
            is CheckInScannerEvent.QrScanned -> {
                onScanned(event.payload)
            }

            CheckInScannerEvent.ResultDismissed -> {
                ignoreHandledPayload()
                setState { copy(result = null, manualCode = "") }
            }

            is CheckInScannerEvent.EnterCodeClicked -> {
                val mode =
                    if (event.canScan) {
                        ManualEntryMode.Quick
                    } else {
                        ManualEntryMode.Full
                    }
                setState { copy(manualEntry = mode) }
            }

            CheckInScannerEvent.ManualEntryExpanded -> {
                if (state.value.isManualEntryOpen) {
                    setState {
                        copy(
                            manualEntry = ManualEntryMode.Full,
                            manualResult = manualResult.takeUnless { showsManualResult },
                        )
                    }
                }
            }

            CheckInScannerEvent.ManualEntryDismissed -> {
                ignoredPayloadSeenAt = clock.now()
                setState {
                    copy(
                        manualEntry = null,
                        manualCode = manualCode.takeIf { isChecking }.orEmpty(),
                        manualResult = null,
                        manualFailure = null,
                    )
                }
            }

            is CheckInScannerEvent.ManualCodeChanged -> {
                val code = filterManualCode(event.value)
                if (!state.value.isChecking && code != state.value.manualCode) {
                    setState {
                        copy(
                            manualCode = code,
                            manualResult = null,
                            manualFailure = null,
                        )
                    }
                }
            }

            CheckInScannerEvent.ManualCodeSubmitted -> {
                if (state.value.canSubmitCode) {
                    handledPayload = null
                    checkIn(Attempt(state.value.manualCode, isTyped = true))
                }
            }

            CheckInScannerEvent.RetryClicked -> {
                val attempt = lastAttempt
                if (attempt != null && state.value.failure?.canRetry == true && !state.value.isOffline) {
                    setState { copy(failure = null) }
                    checkIn(attempt)
                }
            }

            CheckInScannerEvent.FailureDismissed -> {
                if (state.value.failure?.canRetry == false) {
                    ignoreHandledPayload()
                } else {
                    ignoredPayloadSeenAt = clock.now()
                }
                setState { copy(failure = null, manualCode = "") }
            }

            CheckInScannerEvent.CountRetried -> {
                observeCount()
            }
        }
    }

    private fun observeCount() {
        countJob?.cancel()
        eventFailed = false
        summaryFailed = false
        setState { copy(countFailed = false) }
        countJob =
            viewModelScope.launch {
                launch {
                    eventRepository
                        .observeEvent(eventId)
                        .catch { onTotalLoaded(null) }
                        .collect { result -> onTotalLoaded(result.getOrNull()?.attendees?.totalCount) }
                }
                launch {
                    checkInRepository
                        .observeSummary(eventId)
                        .catch { onCheckedInLoaded(null) }
                        .collect { result -> onCheckedInLoaded(result.getOrNull()?.checkedIn) }
                }
            }
    }

    private fun onTotalLoaded(total: Int?) {
        eventFailed = total == null
        setState { copy(totalAttendees = total ?: totalAttendees).withCountFailure() }
    }

    private fun onCheckedInLoaded(count: Int?) {
        summaryFailed = count == null
        setState { copy(checkedIn = count ?: checkedIn).withCountFailure() }
    }

    private fun CheckInScannerUiState.withCountFailure(): CheckInScannerUiState = copy(countFailed = (eventFailed && totalAttendees == null) || (summaryFailed && checkedIn == null))

    private fun ignoreHandledPayload() {
        ignoredPayload = handledPayload ?: ignoredPayload
        ignoredPayloadSeenAt = clock.now()
    }

    private fun isStillInView(payload: String): Boolean {
        if (payload != ignoredPayload) {
            return false
        }
        val now = clock.now()
        val isStillInView = now - ignoredPayloadSeenAt < REREAD_GAP
        ignoredPayloadSeenAt = now
        return isStillInView
    }

    private fun onScanned(payload: String) {
        if (isBusy() || state.value.isOffline || state.value.isManualEntryOpen || isStillInView(payload)) {
            return
        }
        handledPayload = payload
        ignoredPayload = null
        checkIn(Attempt(payload, isTyped = false))
    }

    private fun isBusy(): Boolean = state.value.isChecking || state.value.result != null || state.value.failure != null

    private fun checkIn(attempt: Attempt) {
        if (isBusy()) {
            return
        }
        lastAttempt = attempt
        val startedAt = clock.now()
        setState { copy(isChecking = true, manualResult = null, manualFailure = null) }
        viewModelScope.launch {
            val response = checkInRepository.checkIn(eventId, attempt.payload)
            setState { copy(isChecking = false) }
            response
                .onSuccess { result ->
                    val outcome = result.toOutcome()
                    track(attempt, outcome.analyticsResult(), startedAt)
                    showOutcome(attempt, outcome)
                }.onFailure { error ->
                    val failure = error.toFailure()
                    if (attempt.isTyped && failure == CheckInFailure.NotATicket) {
                        track(attempt, RESULT_NOT_ON_LIST, startedAt)
                        showOutcome(attempt, CheckInOutcome.NotOnList)
                    } else {
                        track(attempt, RESULT_FAILED, startedAt)
                        showFailure(attempt, failure)
                    }
                }
        }
    }

    private fun showOutcome(
        attempt: Attempt,
        outcome: CheckInOutcome,
    ) {
        if (outcome is CheckInOutcome.CheckedIn) {
            setState { copy(recentCheckIns = (listOf(outcome) + recentCheckIns).take(RECENT_LIMIT)) }
            vibrationService.vibrate(VibrationPattern.Accepted)
        } else {
            vibrationService.vibrate(VibrationPattern.NeedsAttention)
        }
        if (attempt.isTyped && state.value.isManualEntryOpen) {
            showManualResult(outcome)
        } else {
            setState { copy(result = outcome, manualEntry = null) }
        }
    }

    private fun showFailure(
        attempt: Attempt,
        failure: CheckInFailure,
    ) {
        vibrationService.vibrate(VibrationPattern.NeedsAttention)
        if (attempt.isTyped && state.value.isManualEntryOpen && !failure.endsCheckIn) {
            setState { copy(manualFailure = failure) }
        } else {
            setState { copy(failure = failure, manualEntry = null) }
        }
    }

    private fun track(
        attempt: Attempt,
        result: String,
        startedAt: Instant,
    ) {
        analytics.track(
            CHECK_IN_COMPLETED,
            mapOf(
                PROPERTY_METHOD to attempt.method,
                PROPERTY_RESULT to result,
                PROPERTY_DURATION to (clock.now() - startedAt).inWholeMilliseconds,
            ),
        )
    }

    private fun showManualResult(outcome: CheckInOutcome) {
        setState {
            copy(
                manualCode = manualCode.takeIf { outcome == CheckInOutcome.NotOnList }.orEmpty(),
                manualResult = outcome,
                manualFailure = null,
            )
        }
    }

    private fun CheckInResult.toOutcome(): CheckInOutcome =
        when (this) {
            is CheckInResult.CheckedIn -> CheckInOutcome.CheckedIn(attendeeName, entryType, at, attendeeAvatarUrl)
            is CheckInResult.AlreadyCheckedIn -> CheckInOutcome.AlreadyCheckedIn(attendeeName, firstCheckedInAt, attendeeAvatarUrl)
            is CheckInResult.NotOnList -> CheckInOutcome.NotOnList
        }

    private fun CheckInOutcome.analyticsResult(): String =
        when (this) {
            is CheckInOutcome.CheckedIn -> RESULT_CHECKED_IN
            is CheckInOutcome.AlreadyCheckedIn -> RESULT_ALREADY_CHECKED_IN
            CheckInOutcome.NotOnList -> RESULT_NOT_ON_LIST
        }

    private fun DomainError.toFailure(): CheckInFailure =
        when (this) {
            DomainError.Network -> CheckInFailure.Connection
            DomainError.Unauthorized -> CheckInFailure.SignedOut
            DomainError.Forbidden -> CheckInFailure.NotOrganiser
            DomainError.NotFound -> CheckInFailure.EventNotFound
            is DomainError.Conflict -> CheckInFailure.OnlineEvent
            is DomainError.Validation -> CheckInFailure.NotATicket
            is DomainError.Unknown -> CheckInFailure.Server
        }

    private class Attempt(
        val payload: String,
        val isTyped: Boolean,
    ) {
        val method: String get() =
            if (isTyped) {
                METHOD_CODE
            } else {
                METHOD_SCAN
            }
    }

    private companion object {
        val REREAD_GAP = 3.seconds
        const val RECENT_LIMIT = 20
        const val CHECK_IN_COMPLETED = "check_in_completed"
        const val PROPERTY_METHOD = "method"
        const val PROPERTY_RESULT = "result"
        const val PROPERTY_DURATION = "duration_ms"
        const val METHOD_SCAN = "scan"
        const val METHOD_CODE = "code"
        const val RESULT_CHECKED_IN = "checked_in"
        const val RESULT_ALREADY_CHECKED_IN = "already_checked_in"
        const val RESULT_NOT_ON_LIST = "not_on_list"
        const val RESULT_FAILED = "failed"
    }
}
