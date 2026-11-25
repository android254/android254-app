package ke.kotlinke.android254.feature.events.impl.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailEvent
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun EventDetailRoute(eventId: String) {
    val id = EventId(eventId)
    val viewModel: EventDetailViewModel = koinViewModel(key = id.value) { parametersOf(id) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current

    LaunchedEffect(id) { viewModel.onEvent(EventDetailEvent.EventChanged(id)) }
    CollectEffects(viewModel.effects) { /* #93 has no one-off navigation or RSVP effects. */ }

    EventDetailContent(
        state = state,
        onBack = { navigator.goBack() },
        onRetry = { viewModel.onEvent(EventDetailEvent.Retry) },
    )
}
