package ke.kotlinke.android254.core.platform.qr

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Shown in place of the scanner on platforms without one. Strings are constants because core/platform has no composeResources. */
internal const val SCAN_UNAVAILABLE_TITLE = "Scanning isn't available on iOS yet"
internal const val SCAN_UNAVAILABLE_BODY = "Open Android254 on Android to scan a code."

/**
 * Shows the camera and calls [onScanned] with each QR payload it reads, at most once per payload every 2 s (see
 * [ScanDeduplicator]). It reads QR codes only.
 *
 * It assumes the camera permission is granted. Check `rememberCameraPermission()` first and show this only when the
 * status is `Granted`.
 *
 * [torchOn] switches the torch while the camera runs. [onReady] is called on the main thread once the camera delivers
 * frames, with whether it has a torch, and again when frames return after an error.
 *
 * @param onError called on the main thread when the camera can't start or stops with an error.
 */
@Composable
expect fun QrScanner(
    onScanned: (String) -> Unit,
    modifier: Modifier = Modifier,
    torchOn: Boolean = false,
    onReady: (hasTorch: Boolean) -> Unit = {},
    onError: () -> Unit = {},
)
