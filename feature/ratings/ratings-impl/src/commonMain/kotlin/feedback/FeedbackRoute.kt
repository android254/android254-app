package ke.kotlinke.android254.feature.ratings.impl.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.ratings.api.FeedbackKey
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackEffect
import ke.kotlinke.android254.feature.ratings.impl.feedback.viewmodel.FeedbackViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun FeedbackRoute(key: FeedbackKey) {
    val viewModel: FeedbackViewModel = koinViewModel(parameters = { parametersOf(key) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val changedMessage = stringResource(Android254Strings.FeedbackCommentChanged)
    val failedMessage = stringResource(Android254Strings.FeedbackCommentFailed)
    val offlineMessage = stringResource(Android254Strings.RateErrorOffline)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is FeedbackEffect.Navigate -> navigator.push(effect.key)
            FeedbackEffect.CommentChanged -> toasts.show(ToastMessage(changedMessage, ToastTone.Info))
            is FeedbackEffect.ScreeningFailed -> toasts.show(ToastMessage(offlineMessage.takeIf { effect.offline } ?: failedMessage, ToastTone.Error))
        }
    }
    FeedbackContent(state = state, onEvent = viewModel::onEvent, onBack = { navigator.goBack() })
}
