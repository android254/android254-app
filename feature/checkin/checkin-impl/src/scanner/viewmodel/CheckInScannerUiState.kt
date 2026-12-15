package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import ke.kotlinke.android254.core.domain.attendance.EntryType
import kotlin.time.Instant

sealed interface CheckInOutcome {
    data class CheckedIn(
        val attendeeName: String,
        val entryType: EntryType?,
    ) : CheckInOutcome

    data class AlreadyCheckedIn(
        val attendeeName: String,
        val firstCheckedInAt: Instant,
    ) : CheckInOutcome

    data class NotOnList(
        val code: String?,
    ) : CheckInOutcome
}

data class CheckInScannerUiState(
    val eventTitle: String? = null,
    val isChecking: Boolean = false,
    val result: CheckInOutcome? = null,
)

sealed interface CheckInScannerEvent {
    data class QrScanned(
        val payload: String,
    ) : CheckInScannerEvent

    data object ResultDismissed : CheckInScannerEvent
}

sealed interface CheckInScannerEffect
