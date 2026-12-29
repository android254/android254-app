package ke.kotlinke.android254.feature.talks.impl.details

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
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsEffect
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsMessage
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun TalkDetailsRoute(submissionId: TalkSubmissionId) {
    val viewModel: TalkDetailsViewModel = koinViewModel(parameters = { parametersOf(submissionId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val discardFailedMessage = stringResource(Android254Strings.TalksYourDiscardFailed)
    val reuseFailedMessage = stringResource(Android254Strings.TalksYourReuseFailed)
    val deletedMessage = stringResource(Android254Strings.TalksDeleteDeleted)
    val deleteFailedMessage = stringResource(Android254Strings.TalksDeleteFailed)
    val deleteRefusedMessage = stringResource(Android254Strings.TalksDeleteAccepted)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is TalkDetailsEffect.Navigate -> {
                navigator.push(effect.key)
            }

            is TalkDetailsEffect.ReplaceWith -> {
                // core/navigation has no replace: pop this screen, then push the next, so Back skips this one.
                navigator.goBack()
                navigator.push(effect.key)
            }

            TalkDetailsEffect.Close -> {
                navigator.goBack()
            }

            is TalkDetailsEffect.ShowToast -> {
                when (effect.message) {
                    // Close follows right away, so this toast has to outlive the screen.
                    TalkDetailsMessage.Deleted -> toasts.showAppScoped(ToastMessage(message = deletedMessage, tone = ToastTone.Success))

                    TalkDetailsMessage.DiscardFailed -> toasts.show(ToastMessage(message = discardFailedMessage, tone = ToastTone.Error))

                    TalkDetailsMessage.ReuseFailed -> toasts.show(ToastMessage(message = reuseFailedMessage, tone = ToastTone.Error))

                    TalkDetailsMessage.DeleteFailed -> toasts.show(ToastMessage(message = deleteFailedMessage, tone = ToastTone.Error))

                    TalkDetailsMessage.ServerFailed -> toasts.show(ToastMessage(message = serverErrorMessage, tone = ToastTone.Error))

                    TalkDetailsMessage.DeleteRefused -> toasts.show(ToastMessage(message = deleteRefusedMessage, tone = ToastTone.Error))
                }
            }
        }
    }
    TalkDetailsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
