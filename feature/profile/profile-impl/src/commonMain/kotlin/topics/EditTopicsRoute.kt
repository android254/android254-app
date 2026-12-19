package ke.kotlinke.android254.feature.profile.impl.topics

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.EditTopicsEffect
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.EditTopicsEvent
import ke.kotlinke.android254.feature.profile.impl.topics.viewmodel.EditTopicsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditTopicsRoute(onClose: () -> Unit) {
    val viewModel: EditTopicsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val close = {
        viewModel.onEvent(EditTopicsEvent.Closed)
        onClose()
    }
    LaunchedEffect(viewModel) { viewModel.onEvent(EditTopicsEvent.Opened) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            EditTopicsEffect.Saved -> close()
        }
    }
    Android254BottomSheet(
        onDismissRequest = close,
        title = stringResource(Android254Strings.TopicsSheetTitle),
        closeContentDescription = stringResource(Android254Strings.TopBarClose),
    ) {
        EditTopicsSheetBody(state = state, onEvent = viewModel::onEvent)
    }
}
