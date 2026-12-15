package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import androidx.lifecycle.viewModelScope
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
) : Android254ViewModel<CheckInScannerUiState, CheckInScannerEvent, CheckInScannerEffect>(CheckInScannerUiState()) {
    private val failedAttemptStartedAt = mutableMapOf<String, Instant>()
    private var lastPayload: String? = null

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
                checkIn(event.payload)
            }

            CheckInScannerEvent.RetryClicked -> {
                lastPayload?.let { payload -> checkIn(payload, isRetry = true) }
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
                    checkIn(state.value.manualCode)
                }
            }
        }
    }

    private fun checkIn(
        payload: String,
        isRetry: Boolean = false,
    ) {
        val current = state.value
        val blocked = current.isChecking || current.result != null || current.isOffline || (current.failure != null && !isRetry)
        if (blocked) {
            return
        }
        lastPayload = payload
        val startedAt = clock.now()
        setState { copy(isChecking = true, failure = null) }
        viewModelScope.launch {
            val response = checkInRepository.checkIn(eventId, payload)
            setState { copy(isChecking = false) }
            response
                .onSuccess { outcome ->
                    val earlierAttempt = failedAttemptStartedAt.remove(payload)
                    setState { copy(result = outcome.toOutcome(earlierAttempt)) }
                }.onFailure { error ->
                    val failure = error.toFailure()
                    if (failure == CheckInFailure.Retryable) {
                        failedAttemptStartedAt.getOrPut(payload) { startedAt }
                    } else {
                        failedAttemptStartedAt.remove(payload)
                    }
                    setState { copy(failure = failure) }
                }
        }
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
        const val TICKET_PAYLOAD_PREFIX = "kke254:ticket:"
        val TICKET_CODE_PATTERN = Regex("[A-Z0-9]{6}")
    }
}
