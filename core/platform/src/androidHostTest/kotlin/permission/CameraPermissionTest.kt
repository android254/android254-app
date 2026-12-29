package ke.kotlinke.android254.core.platform.permission

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CameraPermissionTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val context: Context = app

    @Test
    fun withCameraGrantedTheStatusIsGranted() {
        shadowOf(app).grantPermissions(Manifest.permission.CAMERA)

        assertEquals(CameraPermissionStatus.Granted, cameraPermissionStatus(context, refusedBefore = false))
    }

    @Test
    fun withoutCameraTheStatusIsNotGranted() {
        assertIs<CameraPermissionStatus.NotGranted>(cameraPermissionStatus(context, refusedBefore = false))
    }

    @Test
    fun aNonActivityContextNeverAsksForARationale() {
        assertEquals(
            CameraPermissionStatus.NotGranted(shouldShowRationale = false, permanentlyDenied = false),
            cameraPermissionStatus(context, refusedBefore = false),
        )
    }

    @Test
    fun askedAndRefusedWithoutRationaleIsPermanentlyDenied() {
        assertTrue(cameraPermanentlyDenied(refusedBefore = true, shouldShowRationale = false))
    }

    @Test
    fun neverAskedIsNotPermanentlyDenied() {
        assertFalse(cameraPermanentlyDenied(refusedBefore = false, shouldShowRationale = false))
    }

    @Test
    fun withRationaleIsNotPermanentlyDenied() {
        assertFalse(cameraPermanentlyDenied(refusedBefore = true, shouldShowRationale = true))
    }
}
