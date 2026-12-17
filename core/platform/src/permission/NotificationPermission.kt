package ke.kotlinke.android254.core.platform.permission

import androidx.compose.runtime.Composable

enum class NotificationPermissionStatus {
    Granted,
    NotGranted,
    Unavailable,
}

interface NotificationPermissionState {
    val status: NotificationPermissionStatus

    fun request()

    fun openSettings()
}

@Composable
expect fun rememberNotificationPermission(): NotificationPermissionState
