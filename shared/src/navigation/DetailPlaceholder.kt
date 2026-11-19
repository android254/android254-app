package ke.kotlinke.android254.navigation

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import org.jetbrains.compose.resources.stringResource

/**
 * The detail pane's content while a list shows beside no open detail. The copy is generic so it fits every tab that
 * shares the list's key, such as Community's Jobs and People.
 */
@Composable
fun DetailPlaceholder() {
    StateMessage(
        type = StateMessageType.Empty,
        title = stringResource(Android254Strings.DetailPlaceholderTitle),
        body = stringResource(Android254Strings.DetailPlaceholderBody),
        icon = Android254Icons.Info,
    )
}

@Android254ScreenPreviews
@Composable
private fun DetailPlaceholderPreview() {
    ScreenPreviewWrapper { DetailPlaceholder() }
}
