package ke.kotlinke.android254.core.platform.permission

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** iOS has no camera permission hook yet. The status is always [CameraPermissionStatus.Unavailable], and [CameraPermissionState.request] does nothing. */
@Composable
actual fun rememberCameraPermission(): CameraPermissionState =
    remember {
        object : CameraPermissionState {
            override val status: CameraPermissionStatus = CameraPermissionStatus.Unavailable

            override val hasAnswered: Boolean = false

            override fun request() = Unit

            override fun openSettings() = Unit
        }
    }
