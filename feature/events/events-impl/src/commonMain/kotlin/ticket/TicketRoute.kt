package ke.kotlinke.android254.feature.events.impl.ticket

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.DeepLink
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.platform.brightness.FullScreenBrightness
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketEffect
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketEvent
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketUiState
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketViewModel
import ke.kotlinke.android254.feature.home.api.HomeKey
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun TicketRoute(eventId: String) {
    val viewModel: TicketViewModel = koinViewModel(key = eventId) { parametersOf(EventId(eventId)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val scope = rememberCoroutineScope()
    val agendaLabel = stringResource(Android254Strings.TicketWelcomeAction)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is TicketEffect.Welcome -> {
                scope.launch {
                    toasts.show(
                        ToastMessage(
                            message = getString(Android254Strings.TicketWelcome, effect.eventTitle, effect.firstName),
                            tone = ToastTone.Celebrate,
                            actionLabel = agendaLabel,
                            onAction = { navigator.open(DeepLink(TopLevelDestination.Home, listOf(HomeKey))) },
                            durationMillis = Android254MotionTokens.LONG_TOAST_TIMEOUT_MILLIS,
                        ),
                    )
                }
            }
        }
    }
    if (state is TicketUiState.Content) {
        FullScreenBrightness()
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(TicketEvent.Resumed)
        onPauseOrDispose { viewModel.onEvent(TicketEvent.Paused) }
    }
    TicketContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
