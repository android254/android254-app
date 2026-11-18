package ke.kotlinke.android254.feature.talks.impl.details

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.summary
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Drives the Talk details screen: reads one of the viewer's submissions and, for a panel, lists its speakers with the
 * author first.
 *
 * @param submissionId the submission to show.
 * @param talks reads the submission.
 * @param members reads the signed-in member, who is the author's row on a panel.
 */
class TalkDetailsViewModel(
    private val submissionId: TalkSubmissionId,
    private val talks: TalkSubmissionRepository,
    private val members: MemberRepository,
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
        }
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
        )
    }
}
