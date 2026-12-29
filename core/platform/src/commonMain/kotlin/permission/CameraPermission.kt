package ke.kotlinke.android254.core.platform.permission

import androidx.compose.runtime.Composable

/** Where the camera permission stands. [Unavailable] means this platform has no camera permission to ask for. */
sealed interface CameraPermissionStatus {
    data object Granted : CameraPermissionStatus

    /**
     * The user hasn't granted the camera. [shouldShowRationale] is true when the platform suggests explaining why the
     * app needs the camera before asking again.
     *
     * @param permanentlyDenied true once the user has refused a request and Android has stopped showing the dialog, so
     * the only way to grant the camera is the app's settings.
     */
    data class NotGranted(
        val shouldShowRationale: Boolean,
        val permanentlyDenied: Boolean,
    ) : CameraPermissionStatus

    data object Unavailable : CameraPermissionStatus
}

/**
 * The current [status], and [request] to ask the user for the camera. The status updates with the answer, and
 * [hasAnswered] turns true once a request has been answered. [openSettings] opens the app's settings.
 */
interface CameraPermissionState {
    val status: CameraPermissionStatus

    val hasAnswered: Boolean

    fun request()

    fun openSettings()
}

/** Remembers the camera permission state for the calling composable. Check [CameraPermissionState.status] before showing `QrScanner`. */
@Composable
expect fun rememberCameraPermission(): CameraPermissionState
