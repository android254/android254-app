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
) : Android254ViewModel<CheckInScannerUiState, CheckInScannerEvent, CheckInScannerEffect>(CheckInScannerUiState()) {
    private var countJob: Job? = null
    private var eventFailed = false
    private var summaryFailed = false
    private var handledPayload: String? = null
    private var ignoredPayload: String? = null
    private var ignoredPayloadSeenAt = Instant.DISTANT_PAST

    init {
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
                        manualFailed = false,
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
                            manualFailed = false,
                        )
                    }
                }
            }

            CheckInScannerEvent.ManualCodeSubmitted -> {
                if (state.value.canSubmitCode) {
                    handledPayload = null
                    checkIn(state.value.manualCode, isTyped = true)
                }
            }

            CheckInScannerEvent.FailureDismissed -> {
                ignoredPayloadSeenAt = clock.now()
                setState { copy(checkInFailed = false, manualCode = "") }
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
        if (isBusy() || state.value.isManualEntryOpen || isStillInView(payload)) {
            return
        }
        handledPayload = payload
        ignoredPayload = null
        checkIn(payload)
    }

    private fun isBusy(): Boolean = state.value.isChecking || state.value.result != null || state.value.checkInFailed

    private fun checkIn(
        payload: String,
        isTyped: Boolean = false,
    ) {
        if (isBusy()) {
            return
        }
        setState { copy(isChecking = true, manualResult = null, manualFailed = false) }
        viewModelScope.launch {
            val response = checkInRepository.checkIn(eventId, payload)
            val staysInManualEntry = isTyped && state.value.isManualEntryOpen
            setState { copy(isChecking = false, manualEntry = manualEntry.takeIf { staysInManualEntry }) }
            response
                .onSuccess { result ->
                    val outcome = result.toOutcome()
                    if (outcome is CheckInOutcome.CheckedIn) {
                        setState { copy(recentCheckIns = (listOf(outcome) + recentCheckIns).take(RECENT_LIMIT)) }
                    }
                    if (staysInManualEntry) {
                        showManualResult(outcome)
                    } else {
                        setState { copy(result = outcome) }
                    }
                }.onFailure {
                    if (staysInManualEntry) {
                        setState { copy(manualResult = null, manualFailed = true) }
                    } else {
                        setState { copy(checkInFailed = true) }
                    }
                }
        }
    }

    private fun showManualResult(outcome: CheckInOutcome) {
        setState {
            copy(
                manualCode = manualCode.takeIf { outcome == CheckInOutcome.NotOnList }.orEmpty(),
                manualResult = outcome,
                manualFailed = false,
            )
        }
    }

    private fun CheckInResult.toOutcome(): CheckInOutcome =
        when (this) {
            is CheckInResult.CheckedIn -> CheckInOutcome.CheckedIn(attendeeName, entryType, at, attendeeAvatarUrl)
            is CheckInResult.AlreadyCheckedIn -> CheckInOutcome.AlreadyCheckedIn(attendeeName, firstCheckedInAt, attendeeAvatarUrl)
            is CheckInResult.NotOnList -> CheckInOutcome.NotOnList
        }

    private companion object {
        val REREAD_GAP = 3.seconds
        const val RECENT_LIMIT = 20
    }
}
