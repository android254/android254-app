package ke.kotlinke.android254.feature.people.impl.connections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.people.impl.connections.viewmodel.ConnectionsEffect
import ke.kotlinke.android254.feature.people.impl.connections.viewmodel.ConnectionsViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ConnectionsRoute() {
    val viewModel: ConnectionsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val connections = viewModel.connections.collectAsLazyPagingItems()
    val navigator = LocalNavigator.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ConnectionsEffect.NavigateToMember -> navigator.push(MemberProfileKey(effect.memberId.value))
        }
    }
    ConnectionsContent(
        connections = connections,
        offline = state.offline,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
