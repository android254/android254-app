package ke.kotlinke.android254.feature.notifications.impl.inbox

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.domain.result.isNetworkFailure
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsEffect
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsEvent
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsMessage
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun NotificationsRoute() {
    val viewModel: NotificationsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notifications = viewModel.notifications.collectAsLazyPagingItems()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val markAllReadFailedMessage = stringResource(Android254Strings.NotificationsMarkAllReadFailed)
    val refreshFailedMessage = stringResource(Android254Strings.NotificationsRefreshFailed)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is NotificationsEffect.Navigate -> {
                navigator.push(effect.key)
            }

            NotificationsEffect.OpenSignIn -> {
                navigator.selectTab(TopLevelDestination.Profile)
            }

            is NotificationsEffect.ShowMessage -> {
                val text =
                    when (effect.message) {
                        NotificationsMessage.MarkAllReadFailed -> markAllReadFailedMessage
                        NotificationsMessage.RefreshFailed -> refreshFailedMessage
                        NotificationsMessage.ServerFailed -> serverErrorMessage
                    }
                toasts.show(ToastMessage(text, ToastTone.Error))
            }
        }
    }

    val refresh = notifications.loadState.refresh
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(refresh) {
        if (pulled && refresh !is LoadState.Loading) {
            pulled = false
            if (refresh is LoadState.Error && notifications.itemCount > 0) {
                viewModel.onEvent(NotificationsEvent.PullRefreshFailed(offline = refresh.error.isNetworkFailure()))
            }
        }
    }
    var stopped by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { stopped = true }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (stopped) {
            stopped = false
            notifications.refresh()
        }
    }

    NotificationsContent(
        state = state,
        notifications = notifications,
        message =
            inboxMessage(
                refresh = refresh,
                append = notifications.loadState.append,
                itemCount = notifications.itemCount,
                filter = state.filter,
            ),
        refreshing = pulled && refresh is LoadState.Loading,
        onRefresh = {
            pulled = true
            notifications.refresh()
        },
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
