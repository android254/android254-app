package ke.kotlinke.android254.feature.talks.impl.details.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.events.SavedSessionRepository
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.domain.talks.models.TalkSlotDomain
import ke.kotlinke.android254.core.platform.share.ShareService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.ratings.api.FeedbackKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.impl.dayLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Drives the Talk details screen: reads one of the viewer's submissions and, for a panel, lists its speakers with the
 * author first.
 *
 * @param submissionId the submission to show.
 * @param talks reads the submission.
 * @param members reads the signed-in member, who is the author's row on a panel.
 * @param savedSessions reads how many people saved the talk's session.
 * @param shareService opens the share sheet for Share the news.
 * @param clock tells whether the talk has been given.
 */
class TalkDetailsViewModel(
    private val submissionId: TalkSubmissionId,
    private val talks: TalkSubmissionRepository,
    private val members: MemberRepository,
    private val savedSessions: SavedSessionRepository,
    private val shareService: ShareService,
    private val clock: Clock,
) : Android254ViewModel<TalkDetailsUiState, TalkDetailsEvent, TalkDetailsEffect>(TalkDetailsUiState.Loading) {
    private var observeJob: Job? = null

    init {
        observe()
        viewModelScope.launch {
            state
                .map { (it as? TalkDetailsUiState.Loaded)?.submission?.slot()?.sessionId }
                .distinctUntilChanged()
                .collectLatest { sessionId ->
                    if (sessionId != null) {
                        savedSessions.saveCount(sessionId).onSuccess { updateLoaded { copy(saveCount = it) } }
                    }
                }
        }
    }

    override fun onEvent(event: TalkDetailsEvent) {
        when (event) {
            TalkDetailsEvent.Retry -> {
                setState { TalkDetailsUiState.Loading }
                observe()
            }

            TalkDetailsEvent.EditClicked, TalkDetailsEvent.FixAndResendClicked -> {
                sendEffect(TalkDetailsEffect.Navigate(SubmitTalkKey(submissionId.value)))
            }

            TalkDetailsEvent.DiscardChangeClicked -> {
                viewModelScope.launch {
                    talks
                        .discardChange(submissionId)
                        .onFailure { sendEffect(TalkDetailsEffect.ShowToast(TalkDetailsMessage.DiscardFailed)) }
                }
            }

            TalkDetailsEvent.ShareNewsClicked -> {
                loadedOrNull()?.let { shareService.shareText(shareText(it.submission)) }
            }

            TalkDetailsEvent.ViewSessionClicked -> {
                loadedOrNull()?.submission?.slot()?.let { sendEffect(TalkDetailsEffect.Navigate(EventDetailKey(it.eventId.value))) }
            }

            TalkDetailsEvent.SeeFeedbackClicked -> {
                loadedOrNull()?.submission?.slot()?.let { sendEffect(TalkDetailsEffect.Navigate(FeedbackKey(it.eventId.value, it.sessionId.value))) }
            }

            TalkDetailsEvent.ReuseClicked -> {
                viewModelScope.launch {
                    talks
                        .reuseAsDraft(submissionId)
                        .onSuccess { sendEffect(TalkDetailsEffect.ReplaceWith(SubmitTalkKey(it.id.value))) }
                        .onFailure { sendEffect(TalkDetailsEffect.ShowToast(TalkDetailsMessage.ReuseFailed)) }
                }
            }

            TalkDetailsEvent.DeleteClicked -> {
                updateLoaded { copy(confirmingDelete = canDelete) }
            }

            TalkDetailsEvent.DeleteDismissed -> {
                updateLoaded { copy(confirmingDelete = false) }
            }

            TalkDetailsEvent.DeleteConfirmed -> {
                delete()
            }
        }
    }

    private fun delete() {
        if (loadedOrNull()?.confirmingDelete != true) {
            return
        }
        updateLoaded { copy(confirmingDelete = false, deleting = true) }
        viewModelScope.launch {
            talks
                .delete(submissionId)
                .onSuccess {
                    sendEffect(TalkDetailsEffect.ShowToast(TalkDetailsMessage.Deleted))
                    sendEffect(TalkDetailsEffect.Close)
                }.onFailure { error ->
                    updateLoaded { copy(deleting = false) }
                    val message =
                        when (error) {
                            is DomainError.Conflict -> TalkDetailsMessage.DeleteRefused
                            DomainError.Network -> TalkDetailsMessage.DeleteFailed
                            else -> TalkDetailsMessage.ServerFailed
                        }
                    sendEffect(TalkDetailsEffect.ShowToast(message))
                }
        }
    }

    private fun updateLoaded(change: TalkDetailsUiState.Loaded.() -> TalkDetailsUiState.Loaded) {
        setState { (this as? TalkDetailsUiState.Loaded)?.change() ?: this }
    }

    private fun loadedOrNull(): TalkDetailsUiState.Loaded? = state.value as? TalkDetailsUiState.Loaded

    private fun shareText(submission: TalkSubmission): String {
        val base = "I'm speaking at Android254: ${submission.title}"
        val slot = submission.slot() ?: return base
        return "$base · ${slot.eventTitle}, ${dayLabel(slot.startsAt)}"
    }

    private fun TalkSubmission.slot(): TalkSlotDomain? = (status as? TalkSubmissionStatus.Accepted)?.slot

    private fun observe() {
        observeJob?.cancel()
        observeJob =
            viewModelScope.launch {
                combine(talks.observeSubmission(submissionId), members.observeMe()) { submission, me -> submission to me }
                    .collect { (submission, me) ->
                        setState {
                            val shown = this as? TalkDetailsUiState.Loaded
                            when {
                                submission is DomainResult.Success -> {
                                    loaded(submission.value, (me as? DomainResult.Success)?.value).copy(
                                        confirmingDelete = shown?.confirmingDelete == true,
                                        deleting = shown?.deleting == true,
                                        saveCount = shown?.saveCount ?: 0,
                                    )
                                }

                                shown?.deleting == true -> {
                                    shown
                                }

                                else -> {
                                    TalkDetailsUiState.Error(offline = (submission as? DomainResult.Failure)?.error == DomainError.Network)
                                }
                            }
                        }
                    }
            }
    }

    private fun loaded(
        submission: TalkSubmission,
        me: Member?,
    ): TalkDetailsUiState.Loaded {
        val author =
            listOfNotNull(
                me?.let { PanelSpeaker(it.summary(), submission.ownRole, PanelInviteStatus.Accepted) },
            )
        val invited = submission.panelists.map { PanelSpeaker(it.member, it.role, it.status) }
        return TalkDetailsUiState.Loaded(
            submission = submission,
            speakers =
                if (submission.format == TalkFormat.Panel) {
                    author + invited
                } else {
                    emptyList()
                },
            isSending = submission.sync == SyncStatus.Pending,
            canDelete = submission.status !is TalkSubmissionStatus.Accepted,
            given = submission.slot()?.let { it.startsAt <= clock.now() } == true,
        )
    }
}
