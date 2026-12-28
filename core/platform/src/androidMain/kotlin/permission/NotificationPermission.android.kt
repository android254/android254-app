package ke.kotlinke.android254.core.platform.permission

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenSource
import org.koin.compose.koinInject

internal fun notificationPermissionStatus(
    context: Context,
    pushTokenSource: PushTokenSource,
): NotificationPermissionStatus =
    when {
        pushTokenSource == NoPushTokenSource -> NotificationPermissionStatus.Unavailable
        context.getSystemService(NotificationManager::class.java).areNotificationsEnabled() -> NotificationPermissionStatus.Granted
        else -> NotificationPermissionStatus.NotGranted
    }

@Composable
actual fun rememberNotificationPermission(): NotificationPermissionState {
    val context = LocalContext.current
    val pushTokenSource = koinInject<PushTokenSource>()
    val statusState = remember(context, pushTokenSource) { mutableStateOf(notificationPermissionStatus(context, pushTokenSource)) }
    val refresh = { statusState.value = notificationPermissionStatus(context, pushTokenSource) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
    return remember(context, launcher, statusState) {
        object : NotificationPermissionState {
            override val status: NotificationPermissionStatus
                get() = statusState.value

            override fun request() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            override fun openSettings() {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        }
    }
}
