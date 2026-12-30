package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import ke.kotlinke.android254.core.domain.rules.SeatStatus
import ke.kotlinke.android254.core.domain.rules.seatStatus

sealed interface EventDetailUiState {
    data object Loading : EventDetailUiState

    data class Content(
        val event: Event,
        val sessions: List<Session> = emptyList(),
        val rsvp: RsvpStatus = RsvpStatus.NotResponded,
        val pendingAction: PendingAction? = null,
        val checkingStatus: Boolean = false,
        val cancelDialog: Boolean = false,
        val confirmationSheet: Boolean = false,
        val unresolved: Boolean = false,
        val unresolvedAction: PendingAction? = null,
        val actionError: Boolean = false,
        val refreshing: Boolean = false,
        val checkIn: EventCheckIn? = null,
        val isOrganiser: Boolean = false,
        val hasEnded: Boolean = false,
        val roleKnown: Boolean = true,
        val canManage: Boolean = false,
        val savedSessionIds: Set<SessionId> = emptySet(),
    ) : EventDetailUiState {
        val canCheckIn: Boolean get() = checkIn != null && checkIn.phase != CheckInPhase.Closed
        val seatStatus: SeatStatus get() = seatStatus(event)
    }

    data class Error(
        val offline: Boolean,
    ) : EventDetailUiState

    data object UnsupportedOnline : EventDetailUiState
}

sealed interface EventDetailEvent {
    data object Retry : EventDetailEvent

    data class EventChanged(
        val eventId: EventId,
    ) : EventDetailEvent

    data object RsvpClicked : EventDetailEvent

    data object CancelClicked : EventDetailEvent

    data object KeepRsvpClicked : EventDetailEvent

    data object ConfirmCancelClicked : EventDetailEvent

    data object CheckStatusClicked : EventDetailEvent

    data object RefreshPulled : EventDetailEvent

    data object ConfirmationDismissed : EventDetailEvent

    data object AddToCalendarClicked : EventDetailEvent

    data object CheckInClicked : EventDetailEvent

    data object ManageClicked : EventDetailEvent

    data object ShareClicked : EventDetailEvent

    data class SessionSaveToggled(
        val sessionId: SessionId,
    ) : EventDetailEvent

    data object NotificationPromptShown : EventDetailEvent

    data object Resumed : EventDetailEvent
}

enum class PendingAction { Rsvp, Cancel }

data class EventCheckIn(
    val phase: CheckInPhase,
    val checkedIn: Int? = null,
    val countFailed: Boolean = false,
)

sealed interface EventDetailEffect {
    data class PlayCelebration(
        val actionId: Long,
    ) : EventDetailEffect

    data object RefreshFailed : EventDetailEffect

    data object WaitlistPromoted : EventDetailEffect

    data object AddToCalendarFailed : EventDetailEffect

    data object SessionSaveFailed : EventDetailEffect

    data object OpenCheckIn : EventDetailEffect

    data object OpenManage : EventDetailEffect

    data object AskForNotifications : EventDetailEffect
}
