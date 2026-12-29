package ke.kotlinke.android254.feature.talks.impl.panelinvite

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.repository.TalkSubmissionRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Drives the Panel invite screen: shows the viewer's invitation, sends their answer, and lets them leave the panel
 * once they've accepted.
 *
 * @param submissionId the panel submission the invitation is for.
 * @param talks reads the invitation and sends the answer.
 * @param analytics records each answer.
 * @param clock tells the time the days left are counted from.
 */
class PanelInviteViewModel(
    private val submissionId: TalkSubmissionId,
    private val talks: TalkSubmissionRepository,
    private val analytics: Analytics,
    private val clock: Clock = Clock.System,
) : Android254ViewModel<PanelInviteUiState, PanelInviteEvent, PanelInviteEffect>(PanelInviteUiState.Loading) {
    private var observeJob: Job? = null

    init {
        observe()
    }

    override fun onEvent(event: PanelInviteEvent) {
        when (event) {
            PanelInviteEvent.Accept -> {
                respond(accept = true)
            }

            PanelInviteEvent.Decline -> {
                respond(accept = false)
            }

            PanelInviteEvent.Leave -> {
                setLoaded {
                    if (responding) {
                        this
                    } else {
                        copy(showLeaveConfirm = true)
                    }
                }
            }

            PanelInviteEvent.DismissLeave -> {
                setLoaded { copy(showLeaveConfirm = false) }
            }

            PanelInviteEvent.ConfirmLeave -> {
                leave()
            }

            PanelInviteEvent.Retry -> {
                setState { PanelInviteUiState.Loading }
                observe()
            }
        }
    }

    private fun observe() {
        observeJob?.cancel()
        observeJob =
            viewModelScope.launch {
                talks.observeInvitation(submissionId).collect { result ->
                    when (result) {
                        is DomainResult.Success -> {
                            setState {
                                val current = this as? PanelInviteUiState.Loaded
                                PanelInviteUiState.Loaded(
                                    invitation = result.value,
                                    daysLeft = daysLeft(result.value),
                                    responding = current?.responding ?: false,
                                    showLeaveConfirm = current?.showLeaveConfirm ?: false,
                                )
                            }
                        }

                        is DomainResult.Failure -> {
                            setState { PanelInviteUiState.Error(offline = result.error == DomainError.Network) }
                        }
                    }
                }
            }
    }

    private fun respond(accept: Boolean) {
        val loaded = state.value as? PanelInviteUiState.Loaded ?: return
        if (loaded.responding || loaded.invitation.myStatus != PanelInviteStatus.Pending) {
            return
        }
        viewModelScope.launch {
            setLoaded { copy(responding = true) }
            when (val result = talks.respondToInvite(submissionId, accept)) {
                is DomainResult.Success -> {
                    analytics.track(PANEL_INVITE_ANSWERED, mapOf("accepted" to accept))
                    setLoaded { copy(invitation = result.value, daysLeft = daysLeft(result.value), responding = false) }
                }

                is DomainResult.Failure -> {
                    setLoaded { copy(responding = false) }
                    sendEffect(PanelInviteEffect.ShowToast(PanelInviteMessage.RespondFailed))
                }
            }
        }
    }

    private fun leave() {
        val loaded = state.value as? PanelInviteUiState.Loaded ?: return
        if (loaded.responding) {
            return
        }
        viewModelScope.launch {
            setLoaded { copy(responding = true, showLeaveConfirm = false) }
            when (talks.leavePanel(submissionId)) {
                is DomainResult.Success -> {
                    sendEffect(PanelInviteEffect.ShowToast(PanelInviteMessage.Left))
                    sendEffect(PanelInviteEffect.Close)
                }

                is DomainResult.Failure -> {
                    setLoaded { copy(responding = false) }
                    sendEffect(PanelInviteEffect.ShowToast(PanelInviteMessage.LeaveFailed))
                }
            }
        }
    }

    /** Applies [reduce] when the screen is Loaded, and leaves any other state alone. */
    private fun setLoaded(reduce: PanelInviteUiState.Loaded.() -> PanelInviteUiState.Loaded) {
        setState {
            if (this is PanelInviteUiState.Loaded) {
                reduce()
            } else {
                this
            }
        }
    }

    private fun daysLeft(invitation: PanelInvitation): Int =
        (invitation.expiresAt - clock.now())
            .inWholeDays
            .toInt()
            .coerceAtLeast(0)

    private companion object {
        const val PANEL_INVITE_ANSWERED = "panel_invite_answered"
    }
}
