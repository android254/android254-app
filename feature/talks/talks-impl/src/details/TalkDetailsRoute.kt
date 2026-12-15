package ke.kotlinke.android254.feature.talks.impl.details

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsEvent
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The Talk details screen: builds its ViewModel for [submissionId], goes back through [LocalNavigator], and renders [TalkDetailsContent]. */
@Composable
internal fun TalkDetailsRoute(submissionId: TalkSubmissionId) {
    val viewModel: TalkDetailsViewModel = koinViewModel(parameters = { parametersOf(submissionId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    TalkDetailsContent(
        state = state,
        onRetry = { viewModel.onEvent(TalkDetailsEvent.Retry) },
        onBack = { navigator.goBack() },
    )
}
