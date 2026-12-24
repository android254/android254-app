package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import ke.kotlinke.android254.core.domain.attendance.EntryType
import kotlin.time.Instant

sealed interface CheckInOutcome {
    data class CheckedIn(
        val attendeeName: String,
        val entryType: EntryType?,
        val checkedInAt: Instant,
        val attendeeAvatarUrl: String? = null,
    ) : CheckInOutcome

    data class AlreadyCheckedIn(
        val attendeeName: String,
        val firstCheckedInAt: Instant,
        val attendeeAvatarUrl: String? = null,
    ) : CheckInOutcome

    data object NotOnList : CheckInOutcome
}

data class CheckInScannerUiState(
    val eventTitle: String? = null,
    val isChecking: Boolean = false,
    val result: CheckInOutcome? = null,
    val checkInFailed: Boolean = false,
    val eventFailed: Boolean = false,
    val isManualEntryOpen: Boolean = false,
    val manualCode: String = "",
) {
    val canSubmitCode: Boolean get() = manualCode.length == MANUAL_CODE_LENGTH && !isChecking
}

private const val MANUAL_CODE_LENGTH = 6

sealed interface CheckInScannerEvent {
    data class QrScanned(
        val payload: String,
    ) : CheckInScannerEvent

    data object ResultDismissed : CheckInScannerEvent

    data object TypeCodeClicked : CheckInScannerEvent

    data class ManualCodeChanged(
        val value: String,
    ) : CheckInScannerEvent

    data object ManualCodeSubmitted : CheckInScannerEvent

    data object FailureDismissed : CheckInScannerEvent
}

sealed interface CheckInScannerEffect
