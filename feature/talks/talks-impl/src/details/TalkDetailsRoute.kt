package ke.kotlinke.android254.feature.talks.impl.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import kotlin.time.Clock

@Composable
internal fun TalkDetailsRoute(submissionId: TalkSubmissionId) {
    val viewModel: TalkDetailsViewModel = koinViewModel(parameters = { parametersOf(submissionId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val now = remember { Clock.System.now() }
    val discardFailedMessage = stringResource(Android254Strings.TalksYourDiscardFailed)
    val reuseFailedMessage = stringResource(Android254Strings.TalksYourReuseFailed)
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

            is TalkDetailsEffect.ShowToast -> {
                val text =
                    when (effect.message) {
                        TalkDetailsMessage.DiscardFailed -> discardFailedMessage
                        TalkDetailsMessage.ReuseFailed -> reuseFailedMessage
                    }
                toasts.show(ToastMessage(message = text, tone = ToastTone.Error))
            }
        }
    }
    TalkDetailsContent(
        state = state,
        now = now,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
