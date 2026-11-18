package ke.kotlinke.android254.feature.talks.impl.panelinvite

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Panel invite screen: builds its ViewModel for [submissionId], shows its toasts, and leaves through
 * [LocalNavigator] once the viewer has left the panel. It renders [PanelInviteContent].
 */
@Composable
internal fun PanelInviteRoute(submissionId: TalkSubmissionId) {
    val viewModel: PanelInviteViewModel = koinViewModel(parameters = { parametersOf(submissionId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val leftMessage = stringResource(Android254Strings.TalksPanelInviteLeft)
    val respondFailedMessage = stringResource(Android254Strings.TalksPanelInviteRespondFailed)
    val leaveFailedMessage = stringResource(Android254Strings.TalksPanelInviteLeaveFailed)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PanelInviteEffect.Close -> {
                navigator.goBack()
            }

            is PanelInviteEffect.ShowToast -> {
                val (text, tone) =
                    when (effect.message) {
                        PanelInviteMessage.Left -> leftMessage to ToastTone.Success
                        PanelInviteMessage.RespondFailed -> respondFailedMessage to ToastTone.Error
                        PanelInviteMessage.LeaveFailed -> leaveFailedMessage to ToastTone.Error
                    }
                val toast = ToastMessage(message = text, tone = tone)
                if (effect.message == PanelInviteMessage.Left) {
                    // Close follows right away, so the toast has to outlive this screen.
                    toasts.showAppScoped(toast)
                } else {
                    toasts.show(toast)
                }
            }
        }
    }
    PanelInviteContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
