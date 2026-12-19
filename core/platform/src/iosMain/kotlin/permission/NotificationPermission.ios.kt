package ke.kotlinke.android254.core.platform.permission

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberNotificationPermission(): NotificationPermissionState =
    remember {
        object : NotificationPermissionState {
            override val status: NotificationPermissionStatus = NotificationPermissionStatus.Unavailable

            override fun request() = Unit

            override fun openSettings() = Unit
        }
    }
