package ke.kotlinke.android254.feature.talks.impl.details

import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkSubmission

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
     */
    data class Loaded(
        val submission: TalkSubmission,
        val speakers: List<PanelSpeaker>,
        val isSending: Boolean,
    ) : TalkDetailsUiState
}

/** What the Talk details screen sends in. */
sealed interface TalkDetailsEvent {
    /** Try again was tapped on the error state. */
    data object Retry : TalkDetailsEvent
}

/** What the Talk details screen does once. It has none, and the type keeps the screen on the shared MVI shape. */
sealed interface TalkDetailsEffect
