package ke.kotlinke.android254.feature.jobs.impl.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.JobId
import ke.kotlinke.android254.core.navigation.LocalMultiPane
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.jobs.impl.board.rememberJobLabels
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Job detail screen: builds its ViewModel for [jobId], hands it the resolved card strings, shows its toasts, opens
 * links, goes back, and renders [JobDetailContent].
 */
@Composable
internal fun JobDetailRoute(jobId: JobId) {
    val viewModel: JobDetailViewModel = koinViewModel(key = jobId.value) { parametersOf(jobId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val labels = rememberJobLabels()
    LaunchedEffect(labels) {
        viewModel.onEvent(JobDetailEvent.LabelsResolved(labels))
    }
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val signInMessage = stringResource(Android254Strings.JobsSignInToSave)
    val saveFailedMessage = stringResource(Android254Strings.JobsSaveFailed)
    val openLinkFailedMessage = stringResource(Android254Strings.JobsOpenLinkFailed)
    val openUrl: (String) -> Unit = { url ->
        @Suppress("TooGenericExceptionCaught")
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            toasts.show(ToastMessage(openLinkFailedMessage, ToastTone.Error))
        }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is JobDetailEffect.OpenUrl -> {
                openUrl(effect.url)
            }

            JobDetailEffect.GoBack -> {
                navigator.goBack()
            }

            JobDetailEffect.SignInToSave -> {
                toasts.show(ToastMessage(signInMessage, ToastTone.Info))
            }

            JobDetailEffect.SaveFailed -> {
                toasts.show(ToastMessage(saveFailedMessage, ToastTone.Error))
            }
        }
    }
    val sponsorUrl = (state as? JobDetailUiState.Loaded)?.sponsor?.websiteUrl
    JobDetailContent(
        state = state,
        onBack =
            if (LocalMultiPane.current) {
                null
            } else {
                { navigator.goBack() }
            },
        onToggleSave = { viewModel.onEvent(JobDetailEvent.ToggleSave) },
        onApply = { viewModel.onEvent(JobDetailEvent.Apply) },
        onBrowseSimilar = { viewModel.onEvent(JobDetailEvent.BrowseSimilar) },
        onRetry = { viewModel.onEvent(JobDetailEvent.Retry) },
        onOpenSponsor = { sponsorUrl?.let(openUrl) },
    )
}
