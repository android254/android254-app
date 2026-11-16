package ke.kotlinke.android254.core.platform.qr

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType

/** Temporary placeholder until the CameraX and ML Kit scanner replaces it. It shows the same message and never calls [onScanned]. */
@Composable
actual fun QrScanner(
    onScanned: (String) -> Unit,
    modifier: Modifier,
) {
    StateMessage(
        type = StateMessageType.Offline,
        title = SCAN_UNAVAILABLE_TITLE,
        body = SCAN_UNAVAILABLE_BODY,
        modifier = modifier,
    )
}
