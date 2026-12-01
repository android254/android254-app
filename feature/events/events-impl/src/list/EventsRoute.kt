package ke.kotlinke.android254.feature.events.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.LocalOpenAppMenu
import ke.kotlinke.android254.core.navigation.LocalOpenNotifications
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.feature.events.api.EventPlaceholderKey
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEffect
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEvent
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EventsRoute() {
    val viewModel: EventsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val openMenu = LocalOpenAppMenu.current
    val openNotifications = LocalOpenNotifications.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is EventsEffect.OpenEvent -> navigator.push(EventPlaceholderKey(effect.eventId.value))
        }
    }

    EventsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onRetry = { viewModel.onEvent(EventsEvent.Retry) },
        onOpenEvent = { viewModel.onEvent(EventsEvent.OpenEventClicked(it.id)) },
        onOpenMenu = openMenu,
        onOpenNotifications = openNotifications,
    )
}
