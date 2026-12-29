package ke.kotlinke.android254.feature.ratings.impl.rate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.components.title
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel.RateMeetupEffect
import ke.kotlinke.android254.feature.ratings.impl.rate.viewmodel.RateMeetupViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun RateMeetupRoute(eventId: EventId) {
    val viewModel: RateMeetupViewModel = koinViewModel(parameters = { parametersOf(eventId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val scope = rememberCoroutineScope()
    val offlineMessage = stringResource(Android254Strings.RateOffline)
    val failedMessage = stringResource(Android254Strings.RateFailed)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is RateMeetupEffect.Skipped -> {
                scope.launch {
                    val message = getString(Android254Strings.RateSkipped, effect.closesOn.title())
                    toasts.showAppScoped(ToastMessage(message, ToastTone.Info))
                    navigator.goBack()
                }
            }

            is RateMeetupEffect.SendFailed -> {
                toasts.show(ToastMessage(offlineMessage.takeIf { effect.offline } ?: failedMessage, ToastTone.Error))
            }
        }
    }
    RateMeetupContent(
        state = state,
        onEvent = viewModel::onEvent,
        onClose = { navigator.goBack() },
        onBackToHome = {
            navigator.goBack()
            navigator.selectTab(TopLevelDestination.Home)
        },
    )
}
