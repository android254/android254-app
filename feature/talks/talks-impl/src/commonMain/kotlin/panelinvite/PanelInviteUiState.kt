package ke.kotlinke.android254.feature.talks.impl.panelinvite

import ke.kotlinke.android254.core.domain.talks.PanelInvitation

/** What the Panel invite screen shows. */
sealed interface PanelInviteUiState {
    /** The invitation is being fetched. */
    data object Loading : PanelInviteUiState

    /** The invitation could not be fetched, or the viewer isn't invited. Retry fetches it again. */
    data class Error(
        val offline: Boolean,
    ) : PanelInviteUiState

    /**
     * The invitation, ready to answer or already answered.
     *
     * @property invitation the invitation, as the server last reported it.
     * @property daysLeft whole days until the invitation expires, never below zero.
     * @property responding true while an answer or a leave is being sent, so the buttons stay off.
     * @property showLeaveConfirm true while the leave confirmation is open.
     */
    data class Loaded(
        val invitation: PanelInvitation,
        val daysLeft: Int,
        val responding: Boolean = false,
        val showLeaveConfirm: Boolean = false,
    ) : PanelInviteUiState
}

/** What the Panel invite screen sends in. */
sealed interface PanelInviteEvent {
    /** Accept invite was tapped. */
    data object Accept : PanelInviteEvent

    /** Decline was tapped. */
    data object Decline : PanelInviteEvent

    /** Leave panel was tapped. Opens the confirmation. */
    data object Leave : PanelInviteEvent

    /** Leave was confirmed. The viewer is removed from the panel. */
    data object ConfirmLeave : PanelInviteEvent

    /** The leave confirmation was dismissed. */
    data object DismissLeave : PanelInviteEvent

    /** Try again was tapped on the error state. */
    data object Retry : PanelInviteEvent
}

/** What the Panel invite screen does once. */
sealed interface PanelInviteEffect {
    /** Leave the screen. */
    data object Close : PanelInviteEffect

    /**
     * Show a toast.
     *
     * @property message which toast to show.
     */
    data class ShowToast(
        val message: PanelInviteMessage,
    ) : PanelInviteEffect
}

/** The toasts the Panel invite screen can show. The screen turns each into its text. */
enum class PanelInviteMessage {
    /** The answer could not be sent. The buttons are back. */
    RespondFailed,

    /** The viewer could not be removed from the panel. */
    LeaveFailed,

    /** The viewer left the panel: "You left the panel". */
    Left,
}
