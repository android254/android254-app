package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEffect
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun HomeRoute() {
    val viewModel: HomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HomeEffect.Navigate -> navigator.push(effect.key)
            is HomeEffect.OpenTab -> navigator.selectTab(effect.tab)
        }
    }
    HomeContent(state = state, onEvent = viewModel::onEvent)
}
