package ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.CommentStatusDomain
import ke.kotlinke.android254.core.domain.ratings.models.FeedbackDomain
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.ratings.api.FeedbackKey
import kotlinx.coroutines.launch

internal class FeedbackViewModel(
    private val eventId: EventId,
    private val sessionId: SessionId?,
    private val ratings: RatingRepository,
    private val events: EventRepository,
) : Android254ViewModel<FeedbackUiState, FeedbackEvent, FeedbackEffect>(FeedbackUiState(forTalk = sessionId != null)) {
    init {
        observeHeader()
        load()
    }

    override fun onEvent(event: FeedbackEvent) {
        when (event) {
            FeedbackEvent.RetryClicked -> load()
            is FeedbackEvent.TalkClicked -> sendEffect(FeedbackEffect.Navigate(FeedbackKey(eventId.value, event.sessionId)))
            is FeedbackEvent.CommentScreened -> screen(event.commentId, event.show)
        }
    }

    private fun observeHeader() {
        viewModelScope.launch {
            when (sessionId) {
                null -> events.observeEvent(eventId).collect { result -> result.onSuccess { setState { copy(header = it.toFeedbackHeader()) } } }
                else -> events.observeSession(sessionId).collect { result -> result.onSuccess { setState { copy(header = it.toFeedbackHeader()) } } }
            }
        }
        if (sessionId == null) {
            viewModelScope.launch {
                events.observeSessions(eventId).collect { sessions -> setState { copy(talks = sessions.toFeedbackTalks()) } }
            }
        }
    }

    private fun load() {
        setState { copy(phase = FeedbackPhase.Loading) }
        viewModelScope.launch {
            val feedback =
                when (sessionId) {
                    null -> ratings.meetupFeedback(eventId)
                    else -> ratings.talkFeedback(sessionId)
                }
            feedback
                .onSuccess(::show)
                .onFailure { error -> setState { copy(phase = FeedbackPhase.Failed, offline = error == DomainError.Network) } }
        }
    }

    private fun show(feedback: FeedbackDomain) {
        setState {
            when (feedback) {
                FeedbackDomain.NotEnoughRatings -> copy(phase = FeedbackPhase.NotEnough, results = null, savingCommentId = null)
                is FeedbackDomain.Ready -> copy(phase = FeedbackPhase.Ready, results = feedback.toResults(), savingCommentId = null)
            }
        }
    }

    private fun screen(
        commentId: String,
        show: Boolean,
    ) {
        if (sessionId == null || state.value.savingCommentId != null) {
            return
        }
        setState { copy(savingCommentId = commentId) }
        viewModelScope.launch {
            val status = CommentStatusDomain.Approved.takeIf { show } ?: CommentStatusDomain.Hidden
            ratings
                .screenComment(sessionId, commentId, status)
                .onSuccess(::show)
                .onFailure { error ->
                    setState { copy(savingCommentId = null) }
                    when (error) {
                        DomainError.NotFound -> {
                            sendEffect(FeedbackEffect.CommentChanged)
                            load()
                        }

                        else -> {
                            sendEffect(FeedbackEffect.ScreeningFailed(offline = error == DomainError.Network))
                        }
                    }
                }
        }
    }
}
