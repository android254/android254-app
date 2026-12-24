package ke.kotlinke.android254.feature.talks.impl.mytalks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksEffect
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun MyTalksRoute() {
    val viewModel: MyTalksViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val items = viewModel.rows.collectAsLazyPagingItems()
    val navigator = LocalNavigator.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MyTalksEffect.Navigate -> {
                navigator.push(effect.key)
            }
        }
    }
    MyTalksContent(
        state = state,
        items = items,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
