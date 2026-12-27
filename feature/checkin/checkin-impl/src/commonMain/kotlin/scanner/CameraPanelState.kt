package ke.kotlinke.android254.feature.checkin.impl.scanner

import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus

internal enum class CameraPanelState { Starting, Ready, Off, Unavailable }

internal fun cameraPanelState(
    status: CameraPermissionStatus,
    hasAnswered: Boolean,
    isDelivering: Boolean,
): CameraPanelState =
    when (status) {
        CameraPermissionStatus.Granted -> {
            if (isDelivering) {
                CameraPanelState.Ready
            } else {
                CameraPanelState.Starting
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
