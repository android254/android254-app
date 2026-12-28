package ke.kotlinke.android254.core.platform.qr

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType

/** iOS has no scanner yet. It shows a message and never calls [onScanned]. */
@Composable
actual fun QrScanner(
    onScanned: (String) -> Unit,
    modifier: Modifier,
    torchOn: Boolean,
    onReady: (hasTorch: Boolean) -> Unit,
    onError: () -> Unit,
) {
    StateMessage(
        type = StateMessageType.Offline,
        title = SCAN_UNAVAILABLE_TITLE,
        body = SCAN_UNAVAILABLE_BODY,
        modifier = modifier,
    )
}
