package ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import kotlinx.datetime.LocalDate

internal data class FeedbackUiState(
    val forTalk: Boolean,
    val phase: FeedbackPhase = FeedbackPhase.Loading,
    val offline: Boolean = false,
    val header: FeedbackHeader? = null,
    val results: FeedbackResults? = null,
    val talks: List<FeedbackTalk> = emptyList(),
    val savingCommentId: String? = null,
)

internal enum class FeedbackPhase { Loading, Failed, NotEnough, Ready }

internal data class FeedbackHeader(
    val title: String,
    val date: LocalDate,
    val minutes: Int?,
)

internal data class FeedbackResults(
    val average: String,
    val ratingCount: Int,
    val attendedCount: Int,
    val firstMeetupCount: Int?,
    val bars: List<FeedbackBar>,
    val comments: List<FeedbackComment>,
) {
    val screening: Boolean get() = comments.any { it.status != null }
}

internal enum class FeedbackAnswer { LovedIt, Good, Okay, Meh }

internal data class FeedbackBar(
    val answer: FeedbackAnswer,
    val people: Int,
    val share: Float,
)

internal data class FeedbackComment(
    val id: String,
    val text: String,
    val status: CommentStatusDomain?,
)

internal data class FeedbackTalk(
    val sessionId: String,
    val title: String,
    val speakers: String,
)

internal sealed interface FeedbackEvent {
    data object RetryClicked : FeedbackEvent

    data class TalkClicked(
        val sessionId: String,
    ) : FeedbackEvent

    data class CommentScreened(
        val commentId: String,
        val show: Boolean,
    ) : FeedbackEvent
}

internal sealed interface FeedbackEffect {
    data class Navigate(
        val key: NavKey,
    ) : FeedbackEffect

    data object CommentChanged : FeedbackEffect

    data class ScreeningFailed(
        val offline: Boolean,
    ) : FeedbackEffect
}
