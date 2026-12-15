package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.components.filterManualCode
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class CheckInScannerViewModel(
    private val eventId: EventId,
    private val eventRepository: EventRepository,
    private val checkInRepository: CheckInRepository,
) : Android254ViewModel<CheckInScannerUiState, CheckInScannerEvent, CheckInScannerEffect>(CheckInScannerUiState()) {
    init {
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

    private fun checkIn(payload: String) {
        val current = state.value
        if (current.isChecking || current.result != null) {
            return
        }
        setState { copy(isChecking = true) }
        viewModelScope.launch {
            val response = checkInRepository.checkIn(eventId, payload)
            setState { copy(isChecking = false) }
            response.onSuccess { outcome -> setState { copy(result = outcome.toOutcome()) } }
        }
    }

    private fun CheckInResult.toOutcome(): CheckInOutcome =
        when (this) {
            is CheckInResult.CheckedIn -> CheckInOutcome.CheckedIn(attendeeName, entryType)
            is CheckInResult.AlreadyCheckedIn -> CheckInOutcome.AlreadyCheckedIn(attendeeName, firstCheckedInAt)
            is CheckInResult.NotOnList -> CheckInOutcome.NotOnList(displayCode(scannedCode))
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
