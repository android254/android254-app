package ke.kotlinke.android254.feature.talks.impl.details.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.platform.share.ShareService
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
import ke.kotlinke.android254.feature.talks.impl.submit.callClosesLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Drives the Talk details screen: reads one of the viewer's submissions and, for a panel, lists its speakers with the
 * author first.
 *
 * @param submissionId the submission to show.
 * @param talks reads the submission.
 * @param members reads the signed-in member, who is the author's row on a panel.
 * @param shareService opens the share sheet for Share the news.
 * @param clock tells whether the call for speakers has closed.
 */
class TalkDetailsViewModel(
    private val submissionId: TalkSubmissionId,
    private val talks: TalkSubmissionRepository,
    private val members: MemberRepository,
    private val shareService: ShareService,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<TalkDetailsUiState, TalkDetailsEvent, TalkDetailsEffect>(TalkDetailsUiState.Loading) {
    private var observeJob: Job? = null

    init {
        observe()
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
                val slot = (loadedOrNull()?.submission?.status as? TalkSubmissionStatus.Accepted)?.slot
                slot?.let { sendEffect(TalkDetailsEffect.Navigate(EventDetailKey(it.eventId.value))) }
            }

            TalkDetailsEvent.ReuseClicked -> {
                viewModelScope.launch {
                    talks
                        .reuseAsDraft(submissionId)
                        .onSuccess { sendEffect(TalkDetailsEffect.ReplaceWith(SubmitTalkKey(it.id.value))) }
                        .onFailure { sendEffect(TalkDetailsEffect.ShowToast(TalkDetailsMessage.ReuseFailed)) }
                }
            }
        }
    }

    private fun loadedOrNull(): TalkDetailsUiState.Loaded? = state.value as? TalkDetailsUiState.Loaded

    private fun shareText(submission: TalkSubmission): String {
        val base = "I'm speaking at Android254: ${submission.title}"
        val slot = (submission.status as? TalkSubmissionStatus.Accepted)?.slot ?: return base
        return "$base · ${slot.eventTitle}, ${callClosesLabel(slot.startsAt)}"
    }

    private fun observe() {
        observeJob?.cancel()
        observeJob =
            viewModelScope.launch {
                combine(talks.observeSubmission(submissionId), members.observeMe()) { submission, me -> submission to me }
                    .collect { (submission, me) ->
                        setState {
                            when (submission) {
                                is DomainResult.Success -> loaded(submission.value, (me as? DomainResult.Success)?.value)
                                is DomainResult.Failure -> TalkDetailsUiState.Error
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
            callClosed = clock.now() >= CallForSpeakers.closesAt,
        )
    }
}
