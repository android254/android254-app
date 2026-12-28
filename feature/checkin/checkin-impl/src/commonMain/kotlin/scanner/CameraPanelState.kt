package ke.kotlinke.android254.feature.checkin.impl.scanner

import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus

internal enum class CameraPanelState {
    Starting,
    Ready,
    Off,
    Failed,
    Unavailable,
    ;

    val isLive: Boolean get() = this == Starting || this == Ready
}

internal fun cameraPanelState(
    status: CameraPermissionStatus,
    hasAnswered: Boolean,
    isDelivering: Boolean,
    hasFailed: Boolean,
): CameraPanelState =
    when (status) {
        CameraPermissionStatus.Granted -> {
            when {
                hasFailed -> CameraPanelState.Failed
                isDelivering -> CameraPanelState.Ready
                else -> CameraPanelState.Starting
            }
        }

        CameraPermissionStatus.Unavailable -> {
            CameraPanelState.Unavailable
        }

        is CameraPermissionStatus.NotGranted -> {
            if (hasAnswered) {
                CameraPanelState.Off
            } else {
                CameraPanelState.Starting
            }
        }
    }
