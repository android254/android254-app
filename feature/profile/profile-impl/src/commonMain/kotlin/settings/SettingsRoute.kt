package ke.kotlinke.android254.feature.profile.impl.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.platform.permission.rememberNotificationPermission
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.profile.api.NotificationSettingsKey
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.NotificationSettingsEffects
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel.NotificationSettingsViewModel
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsEffect
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsMessage
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SettingsRoute() {
    val viewModel: SettingsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notificationsViewModel: NotificationSettingsViewModel = koinViewModel()
    val notifications by notificationsViewModel.state.collectAsStateWithLifecycle()
    val notificationPermission = rememberNotificationPermission()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val networkFailedMessage = stringResource(Android254Strings.SettingsNetworkFailed)
    val themeFailedMessage = stringResource(Android254Strings.SettingsThemeFailed)
    val chapterFailedMessage = stringResource(Android254Strings.SettingsChapterFailed)
    val deleteFailedMessage = stringResource(Android254Strings.SettingsDeleteFailed)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SettingsEffect.ShowMessage -> {
                val text =
                    when (effect.message) {
                        SettingsMessage.NetworkFailed -> networkFailedMessage
                        SettingsMessage.ThemeFailed -> themeFailedMessage
                        SettingsMessage.ChapterFailed -> chapterFailedMessage
                        SettingsMessage.DeleteFailed -> deleteFailedMessage
                    }
                toasts.show(ToastMessage(text, ToastTone.Error))
            }
        }
    }
    NotificationSettingsEffects(notificationsViewModel)
    SettingsContent(
        state = state,
        notifications = notifications,
        notificationPermission = notificationPermission.status,
        onEvent = viewModel::onEvent,
        onNotificationsEvent = notificationsViewModel::onEvent,
        onOpenNotifications = { navigator.push(NotificationSettingsKey) },
        onBack = { navigator.goBack() },
    )
    SettingsSheets(state = state, onEvent = viewModel::onEvent)
}
