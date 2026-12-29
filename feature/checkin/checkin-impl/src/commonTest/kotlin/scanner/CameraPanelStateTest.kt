package ke.kotlinke.android254.feature.checkin.impl.scanner

import ke.kotlinke.android254.core.platform.permission.CameraPermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class CameraPanelStateTest {
    private val notGranted = CameraPermissionStatus.NotGranted(shouldShowRationale = false, permanentlyDenied = false)

    @Test
    fun `a granted camera is starting until it delivers frames`() {
        assertEquals(CameraPanelState.Starting, cameraPanelState(CameraPermissionStatus.Granted, hasAnswered = false, isDelivering = false, hasFailed = false))
        assertEquals(CameraPanelState.Ready, cameraPanelState(CameraPermissionStatus.Granted, hasAnswered = false, isDelivering = true, hasFailed = false))
    }

    @Test
    fun `a camera not granted is starting until the request is answered, then off`() {
        assertEquals(CameraPanelState.Starting, cameraPanelState(notGranted, hasAnswered = false, isDelivering = false, hasFailed = false))
        assertEquals(CameraPanelState.Off, cameraPanelState(notGranted, hasAnswered = true, isDelivering = false, hasFailed = false))
    }

    @Test
    fun `a platform without a camera permission is unavailable`() {
        assertEquals(CameraPanelState.Unavailable, cameraPanelState(CameraPermissionStatus.Unavailable, hasAnswered = false, isDelivering = false, hasFailed = false))
    }

    @Test
    fun `a granted camera that failed is failed, even if it was delivering`() {
        assertEquals(
            CameraPanelState.Failed,
            cameraPanelState(CameraPermissionStatus.Granted, hasAnswered = false, isDelivering = false, hasFailed = true),
        )
        assertEquals(
            CameraPanelState.Failed,
            cameraPanelState(CameraPermissionStatus.Granted, hasAnswered = false, isDelivering = true, hasFailed = true),
        )
    }

    @Test
    fun `a camera that isn't granted never shows failed`() {
        assertEquals(CameraPanelState.Off, cameraPanelState(notGranted, hasAnswered = true, isDelivering = false, hasFailed = true))
        assertEquals(CameraPanelState.Starting, cameraPanelState(notGranted, hasAnswered = false, isDelivering = false, hasFailed = true))
        assertEquals(
            CameraPanelState.Unavailable,
            cameraPanelState(CameraPermissionStatus.Unavailable, hasAnswered = false, isDelivering = false, hasFailed = true),
        )
    }

    @Test
    fun `only a starting or ready camera can scan`() {
        assertEquals(listOf(CameraPanelState.Starting, CameraPanelState.Ready), CameraPanelState.entries.filter { it.isLive })
    }
}
