package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalHasUnreadNotifications
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.LocalOpenNotifications
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEffect
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEvent
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeMessage
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun HomeRoute() {
    val viewModel: HomeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val chaptersFailedMessage = stringResource(Android254Strings.HomeChaptersError)
    val wifiCopiedMessage = stringResource(Android254Strings.HomeWifiCopied)
    val wifiCopyFailedMessage = stringResource(Android254Strings.HomeWifiCopyFailed)
    val openLinkFailedMessage = stringResource(Android254Strings.HomeOpenLinkFailed)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HomeEffect.Navigate -> {
                navigator.push(effect.key)
            }

            is HomeEffect.OpenTab -> {
                navigator.selectTab(effect.tab)
            }

            is HomeEffect.OpenUrl -> {
                @Suppress("TooGenericExceptionCaught")
                try {
                    uriHandler.openUri(effect.url)
                } catch (_: Exception) {
                    toasts.show(ToastMessage(openLinkFailedMessage, ToastTone.Error))
                }
            }

            is HomeEffect.ShowToast -> {
                val (text, tone) =
                    when (effect.message) {
                        HomeMessage.ChaptersFailed -> chaptersFailedMessage to ToastTone.Error
                        HomeMessage.WifiCopied -> wifiCopiedMessage to ToastTone.Success
                        HomeMessage.WifiCopyFailed -> wifiCopyFailedMessage to ToastTone.Error
                    }
                toasts.show(ToastMessage(message = text, tone = tone))
            }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(HomeEvent.Resumed)
        onPauseOrDispose { viewModel.onEvent(HomeEvent.Paused) }
    }
    HomeContent(
        state = state,
        onEvent = viewModel::onEvent,
        hasUnreadNotifications = LocalHasUnreadNotifications.current,
        onOpenNotifications = LocalOpenNotifications.current,
    )
}
