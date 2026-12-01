package ke.kotlinke.android254.feature.events.impl.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.LocalOpenAppMenu
import ke.kotlinke.android254.core.navigation.LocalOpenNotifications
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.feature.events.api.EventPlaceholderKey
import ke.kotlinke.android254.feature.events.impl.calendar.EventsPageCoverageDecision
import ke.kotlinke.android254.feature.events.impl.calendar.nextPageCoverageDecision
import ke.kotlinke.android254.feature.events.impl.calendar.visibleDateRange
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEvent
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EventsRoute() {
    val viewModel: EventsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pagingItems = viewModel.events.collectAsLazyPagingItems()
    val navigator = LocalNavigator.current
    val openMenu = LocalOpenAppMenu.current
    val openNotifications = LocalOpenNotifications.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEffect.OpenEvent -> navigator.push(EventPlaceholderKey(effect.eventId.value))
            ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEffect.Retry -> pagingItems.retry()
        }
    }

    LaunchedEffect(pagingItems, state.selectedDate, state.calendarMode) {
        val range = visibleDateRange(state.selectedDate, state.calendarMode)
        snapshotFlow { pagingItems.itemSnapshotList.items to pagingItems.loadState }
            .collect { (snapshot, load) ->
                val refresh = load.refresh
                val append = load.append
                val decision =
                    nextPageCoverageDecision(
                        events = snapshot,
                        range = range,
                        refreshLoading = refresh is LoadState.Loading,
                        refreshError = refresh is LoadState.Error,
                        appendLoading = append is LoadState.Loading,
                        appendError = append is LoadState.Error,
                        endOfPaginationReached = load.append.endOfPaginationReached || (snapshot.isEmpty() && refresh is LoadState.NotLoading && refresh.endOfPaginationReached),
                    )
                viewModel.onEvent(
                    EventsEvent.PagesChanged(
                        events = snapshot,
                        refreshLoading = refresh is LoadState.Loading,
                        refreshError = refresh is LoadState.Error,
                        appendLoading = append is LoadState.Loading,
                        appendError = append is LoadState.Error,
                        endOfPaginationReached = load.append.endOfPaginationReached || (snapshot.isEmpty() && refresh is LoadState.NotLoading && refresh.endOfPaginationReached),
                    ),
                )
                if (decision is EventsPageCoverageDecision.LoadNext && snapshot.isNotEmpty()) {
                    pagingItems[snapshot.lastIndex]
                }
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
