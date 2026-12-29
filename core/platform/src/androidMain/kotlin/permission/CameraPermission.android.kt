package ke.kotlinke.android254.core.platform.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * Reads the camera permission now. The rationale flag comes from [context] when it is an [Activity]; otherwise it is
 * false, because only an Activity can say whether to show a rationale. [refusedBefore] says whether a request was
 * refused, which tells a permanent denial apart from a camera that was never asked for.
 */
internal fun cameraPermissionStatus(
    context: Context,
    refusedBefore: Boolean,
): CameraPermissionStatus {
    if (context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
        return CameraPermissionStatus.Granted
    }
    val shouldShowRationale =
        (context as? Activity)?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) ?: false
    return CameraPermissionStatus.NotGranted(
        shouldShowRationale = shouldShowRationale,
        permanentlyDenied = cameraPermanentlyDenied(refusedBefore, shouldShowRationale),
    )
}

internal fun cameraPermanentlyDenied(
    refusedBefore: Boolean,
    shouldShowRationale: Boolean,
): Boolean = refusedBefore && !shouldShowRationale

/**
 * Starts from the permission as it is now. [CameraPermissionState.request] asks for `CAMERA`, and once the user answers
 * the status is read again, so a denial also refreshes the rationale flag. The status is read again on resume, so
 * returning from [CameraPermissionState.openSettings] updates it.
 */
@Composable
actual fun rememberCameraPermission(): CameraPermissionState {
    val context = LocalContext.current
    val refusedBefore: MutableState<Boolean> = rememberSaveable { mutableStateOf(false) }
    val answeredState = rememberSaveable { mutableStateOf(false) }
    val statusState: MutableState<CameraPermissionStatus> =
        remember { mutableStateOf(cameraPermissionStatus(context, refusedBefore.value)) }
    val refresh = { statusState.value = cameraPermissionStatus(context, refusedBefore.value) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                refusedBefore.value = true
            }
            answeredState.value = true
            refresh()
        }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
    return remember(context, launcher, statusState, answeredState) {
        object : CameraPermissionState {
            override val status: CameraPermissionStatus
                get() = statusState.value

            override val hasAnswered: Boolean
                get() = answeredState.value

            override fun request() = launcher.launch(Manifest.permission.CAMERA)

            override fun openSettings() {
                val intent =
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                if (context !is Activity) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }
}
