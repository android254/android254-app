package ke.kotlinke.android254.feature.events.impl.ticket

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.platform.brightness.FullScreenBrightness
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketEvent
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketUiState
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun TicketRoute(eventId: String) {
    val viewModel: TicketViewModel = koinViewModel(key = eventId) { parametersOf(EventId(eventId)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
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
