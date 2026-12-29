package ke.kotlinke.android254.feature.profile.impl.notificationsettings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.platform.permission.NotificationPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberNotificationPermission
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel.NotificationSettingsEffect
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel.NotificationSettingsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun NotificationSettingsRoute() {
    val viewModel: NotificationSettingsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val permission = rememberNotificationPermission()
    NotificationSettingsEffects(viewModel)
    NotificationSettingsContent(
        state = state,
        blocked = permission.status == NotificationPermissionStatus.NotGranted,
        onEvent = viewModel::onEvent,
        onOpenSystemSettings = permission::openSettings,
        onBack = { navigator.goBack() },
    )
}

@Composable
internal fun NotificationSettingsEffects(viewModel: NotificationSettingsViewModel) {
    val toasts = rememberToastController()
    val saveFailedMessage = stringResource(Android254Strings.NotificationSettingsSaveFailed)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is NotificationSettingsEffect.ShowSaveFailed -> {
                toasts.show(ToastMessage(saveFailedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }
        }
    }
}
