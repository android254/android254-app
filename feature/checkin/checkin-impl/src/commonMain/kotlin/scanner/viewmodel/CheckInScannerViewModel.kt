package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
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
                .catch { setState { copy(eventFailed = true) } }
                .collect { result ->
                    val event = result.getOrNull()
                    if (event != null) {
                        setState { copy(eventTitle = event.title, eventFailed = false) }
                    } else {
                        setState { copy(eventFailed = true) }
                    }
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

            CheckInScannerEvent.FailureDismissed -> {
                setState { copy(checkInFailed = false) }
            }
        }
    }

    private fun checkIn(payload: String) {
        val current = state.value
        if (current.isChecking || current.result != null || current.checkInFailed) {
            return
        }
        setState { copy(isChecking = true) }
        viewModelScope.launch {
            val response = checkInRepository.checkIn(eventId, payload)
            setState { copy(isChecking = false) }
            response
                .onSuccess { outcome -> setState { copy(result = outcome.toOutcome()) } }
                .onFailure { setState { copy(checkInFailed = true) } }
        }
    }

    private fun CheckInResult.toOutcome(): CheckInOutcome =
        when (this) {
            is CheckInResult.CheckedIn -> CheckInOutcome.CheckedIn(attendeeName, entryType, at, attendeeAvatarUrl)
            is CheckInResult.AlreadyCheckedIn -> CheckInOutcome.AlreadyCheckedIn(attendeeName, firstCheckedInAt, attendeeAvatarUrl)
            is CheckInResult.NotOnList -> CheckInOutcome.NotOnList
        }
}
