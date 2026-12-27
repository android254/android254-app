package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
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
                checkIn(event.payload)
            }

            CheckInScannerEvent.ResultDismissed -> {
                ignoreHandledPayload()
                setState { copy(result = null) }
            }

            CheckInScannerEvent.FailureDismissed -> {
                setState { copy(checkInFailed = false) }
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
        ignoredPayload = handledPayload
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

    private fun checkIn(payload: String) {
        val current = state.value
        if (current.isChecking || current.result != null || current.checkInFailed) {
            return
        }
        if (isStillInView(payload)) {
            return
        }
        handledPayload = payload
        ignoredPayload = null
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

    private companion object {
        val REREAD_GAP = 3.seconds
    }
}
