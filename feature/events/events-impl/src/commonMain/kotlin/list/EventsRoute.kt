package ke.kotlinke.android254.feature.events.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalHasUnreadNotifications
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.LocalOpenNotifications
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.events.api.TicketKey
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEffect
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEvent
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsViewModel
import ke.kotlinke.android254.feature.ratings.api.RateMeetupKey
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EventsRoute() {
    val viewModel: EventsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val openNotifications = LocalOpenNotifications.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is EventsEffect.OpenEvent -> navigator.push(EventDetailKey(effect.eventId.value))
            is EventsEffect.OpenCheckIn -> navigator.push(CheckInKey(effect.eventId.value))
            is EventsEffect.OpenTicket -> navigator.push(TicketKey(effect.eventId.value))
            is EventsEffect.OpenRating -> navigator.push(RateMeetupKey(effect.eventId.value))
        }
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(EventsEvent.Resumed)
        onPauseOrDispose { }
    }

    EventsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onRetry = { viewModel.onEvent(EventsEvent.Retry) },
        onOpenEvent = { viewModel.onEvent(EventsEvent.OpenEventClicked(it.id)) },
        onOpenNotifications = openNotifications,
        hasUnreadNotifications = LocalHasUnreadNotifications.current,
    )
}
