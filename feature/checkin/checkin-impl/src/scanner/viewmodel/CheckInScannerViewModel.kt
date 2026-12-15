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
import ke.kotlinke.android254.core.ui.components.filterManualCode
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

class CheckInScannerViewModel(
    private val eventId: EventId,
    private val eventRepository: EventRepository,
    private val checkInRepository: CheckInRepository,
    private val clock: Clock,
    private val connectivityMonitor: ConnectivityMonitor,
    private val analytics: Analytics,
) : Android254ViewModel<CheckInScannerUiState, CheckInScannerEvent, CheckInScannerEffect>(CheckInScannerUiState()) {
    private val failedAttemptStartedAt = mutableMapOf<String, Instant>()
    private var lastPayload: String? = null
    private var lastMethod = METHOD_SCAN

    init {
        viewModelScope.launch {
            connectivityMonitor.isOnline.collect { online -> setState { copy(isOffline = !online) } }
        }
        viewModelScope.launch {
            eventRepository
                .observeEvent(eventId)
                .catch { }
                .collect { result ->
                    result.getOrNull()?.let { event -> setState { copy(eventTitle = event.title) } }
                }
        }
    }

    override fun onEvent(event: CheckInScannerEvent) {
        when (event) {
            is CheckInScannerEvent.QrScanned -> {
                checkIn(event.payload, METHOD_SCAN)
            }

            CheckInScannerEvent.RetryClicked -> {
                lastPayload?.let { payload -> checkIn(payload, lastMethod, isRetry = true) }
            }

            CheckInScannerEvent.FailureDismissed -> {
                setState { copy(failure = null) }
            }

            CheckInScannerEvent.ResultDismissed -> {
                setState { copy(result = null, manualCode = "") }
            }

            CheckInScannerEvent.TypeCodeClicked -> {
                setState { copy(isManualEntryOpen = true) }
            }

            is CheckInScannerEvent.ManualCodeChanged -> {
                setState { copy(manualCode = filterManualCode(event.value)) }
            }

            CheckInScannerEvent.ManualCodeSubmitted -> {
                if (state.value.canSubmitCode) {
                    checkIn(state.value.manualCode, METHOD_CODE)
                }
            }
        }
    }

    private fun checkIn(
        payload: String,
        method: String,
        isRetry: Boolean = false,
    ) {
        val current = state.value
        val blocked = current.isChecking || current.result != null || current.isOffline || (current.failure != null && !isRetry)
        if (blocked) {
            return
        }
        lastPayload = payload
        lastMethod = method
        val startedAt = clock.now()
        setState { copy(isChecking = true, failure = null) }
        viewModelScope.launch {
            val response = checkInRepository.checkIn(eventId, payload)
            setState { copy(isChecking = false) }
            response
                .onSuccess { outcome ->
                    val earlierAttempt = failedAttemptStartedAt.remove(payload)
                    val shown = outcome.toOutcome(earlierAttempt)
                    setState { copy(result = shown) }
                    trackCompleted(method, shown.analyticsResult(), startedAt)
                }.onFailure { error ->
                    val failure = error.toFailure()
                    if (failure == CheckInFailure.Retryable) {
                        failedAttemptStartedAt.getOrPut(payload) { startedAt }
                    } else {
                        failedAttemptStartedAt.remove(payload)
                    }
                    setState { copy(failure = failure) }
                    trackCompleted(method, RESULT_FAILED, startedAt)
                }
        }
    }

    private fun trackCompleted(
        method: String,
        result: String,
        startedAt: Instant,
    ) {
        analytics.track(
            "check_in_completed",
            mapOf(
                "method" to method,
                "result" to result,
                "duration_ms" to (clock.now() - startedAt).inWholeMilliseconds,
            ),
        )
    }

    private fun CheckInOutcome.analyticsResult(): String =
        when (this) {
            is CheckInOutcome.CheckedIn -> "checked_in"
            is CheckInOutcome.AlreadyCheckedIn -> "already_checked_in"
            is CheckInOutcome.NotOnList -> "not_on_list"
        }

    private fun DomainError.toFailure(): CheckInFailure =
        when (this) {
            DomainError.Forbidden -> CheckInFailure.NotOrganiser
            is DomainError.Conflict -> CheckInFailure.OnlineEvent
            DomainError.NotFound -> CheckInFailure.EventNotFound
            is DomainError.Validation -> CheckInFailure.NotATicket
            else -> CheckInFailure.Retryable
        }

    private fun CheckInResult.toOutcome(retryStartedAt: Instant?): CheckInOutcome =
        when (this) {
            is CheckInResult.CheckedIn -> {
                CheckInOutcome.CheckedIn(attendeeName, entryType)
            }

            is CheckInResult.AlreadyCheckedIn -> {
                if (retryStartedAt != null && firstCheckedInAt >= retryStartedAt) {
                    CheckInOutcome.CheckedIn(attendeeName, entryType = null)
                } else {
                    CheckInOutcome.AlreadyCheckedIn(attendeeName, firstCheckedInAt)
                }
            }

            is CheckInResult.NotOnList -> {
                CheckInOutcome.NotOnList(displayCode(scannedCode))
            }
        }

    private fun displayCode(scanned: String): String? {
        val candidate =
            when {
                TICKET_CODE_PATTERN.matches(scanned) -> scanned
                scanned.startsWith(TICKET_PAYLOAD_PREFIX) -> scanned.substringAfterLast('-')
                else -> return null
            }
        return candidate.takeIf { TICKET_CODE_PATTERN.matches(it) }
    }

    private companion object {
        const val METHOD_SCAN = "scan"
        const val METHOD_CODE = "code"
        const val RESULT_FAILED = "failed"
        const val TICKET_PAYLOAD_PREFIX = "kke254:ticket:"
        val TICKET_CODE_PATTERN = Regex("[A-Z0-9]{6}")
    }
}
