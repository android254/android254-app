package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.ui.components.MANUAL_CODE_LENGTH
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

enum class ManualEntryMode { Quick, Full }

data class CheckInScannerUiState(
    val checkedIn: Int? = null,
    val totalAttendees: Int? = null,
    val isChecking: Boolean = false,
    val result: CheckInOutcome? = null,
    val checkInFailed: Boolean = false,
    val countFailed: Boolean = false,
    val manualEntry: ManualEntryMode? = null,
    val manualCode: String = "",
    val manualResult: CheckInOutcome? = null,
    val manualFailed: Boolean = false,
    val recentCheckIns: List<CheckInOutcome.CheckedIn> = emptyList(),
) {
    val isManualEntryOpen: Boolean get() = manualEntry != null
    val showsManualResult: Boolean get() = manualEntry == ManualEntryMode.Quick && manualResult != null && manualResult != CheckInOutcome.NotOnList
    val canSubmitCode: Boolean get() = manualCode.length == MANUAL_CODE_LENGTH && !isChecking
}

sealed interface CheckInScannerEvent {
    data class QrScanned(
        val payload: String,
    ) : CheckInScannerEvent

    data object ResultDismissed : CheckInScannerEvent

    data class EnterCodeClicked(
        val canScan: Boolean,
    ) : CheckInScannerEvent

    data object ManualEntryExpanded : CheckInScannerEvent

    data object ManualEntryDismissed : CheckInScannerEvent

    data class ManualCodeChanged(
        val value: String,
    ) : CheckInScannerEvent

    data object ManualCodeSubmitted : CheckInScannerEvent

    data object FailureDismissed : CheckInScannerEvent

    data object CountRetried : CheckInScannerEvent
}

sealed interface CheckInScannerEffect
