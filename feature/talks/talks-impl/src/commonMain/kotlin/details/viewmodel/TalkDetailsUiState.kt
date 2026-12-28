package ke.kotlinke.android254.feature.talks.impl.details.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import kotlin.time.Instant

/** What the Talk details screen shows. */
sealed interface TalkDetailsUiState {
    /** The submission is being read. */
    data object Loading : TalkDetailsUiState

    /** The submission could not be read, or doesn't exist. Retry reads it again. */
    data object Error : TalkDetailsUiState

    /**
     * The submission, read-only.
     *
     * @property submission the submission as last read.
     * @property speakers who speaks on a panel: the author first, then each invite. Empty for a single talk.
     * @property isSending true while the latest change is queued and hasn't reached the server.
     * @property callClosed true once the call for speakers has closed, so editing is no longer offered.
     * @property closesAt when the call for speakers closes.
     */
    data class Loaded(
        val submission: TalkSubmission,
        val speakers: List<PanelSpeaker>,
        val isSending: Boolean,
        val callClosed: Boolean = false,
        val closesAt: Instant = CallForSpeakers.closesAt,
    ) : TalkDetailsUiState
}

/** What the Talk details screen sends in. */
sealed interface TalkDetailsEvent {
    /** Try again was tapped on the error state. */
    data object Retry : TalkDetailsEvent

    /** Edit talk was tapped. */
    data object EditClicked : TalkDetailsEvent

    /** Fix and resend was tapped. */
    data object FixAndResendClicked : TalkDetailsEvent

    /** Discard change was tapped. */
    data object DiscardChangeClicked : TalkDetailsEvent

    /** Share the news was tapped. */
    data object ShareNewsClicked : TalkDetailsEvent

    /** View session was tapped. */
    data object ViewSessionClicked : TalkDetailsEvent

    /** Reuse as a new draft was tapped. */
    data object ReuseClicked : TalkDetailsEvent
}

/** What the Talk details screen does once, outside its state. */
sealed interface TalkDetailsEffect {
    /**
     * Push [key] on top of this screen.
     *
     * @property key where to go.
     */
    data class Navigate(
        val key: NavKey,
    ) : TalkDetailsEffect

    /**
     * Leave this screen and open [key] in its place.
     *
     * @property key where to go.
     */
    data class ReplaceWith(
        val key: NavKey,
    ) : TalkDetailsEffect

    /**
     * Show a toast.
     *
     * @property message which toast to show.
     */
    data class ShowToast(
        val message: TalkDetailsMessage,
    ) : TalkDetailsEffect
}

/** The toasts the Talk details screen can show. The screen turns each into its text. */
enum class TalkDetailsMessage {
    /** The change could not be discarded. The screen stays as it was. */
    DiscardFailed,

    /** The talk could not be reused as a draft. */
    ReuseFailed,
}
