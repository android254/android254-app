package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import org.jetbrains.compose.resources.DrawableResource

/**
 * The detail pane's content while a list shows beside no open detail. Each list owns its [title] and [body], so the
 * copy says what to pick.
 *
 * It fills the pane inside [Android254Scaffold], so it clears the status and navigation bars the same way other detail
 * panes do, and [StateMessage] is centred both ways in the space that's left.
 */
@Composable
fun DetailPlaceholder(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Android254Icons.Info,
) {
    Android254Scaffold(modifier = modifier) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            StateMessage(
                type = StateMessageType.Empty,
                title = title,
                body = body,
                icon = icon,
            )
        }
    }
}

@Android254ScreenPreviews
@Composable
private fun DetailPlaceholderPreview() {
    ScreenPreviewWrapper {
        DetailPlaceholder(title = "Pick a role", body = "Choose a job to see the role, its stack and how to apply.")
    }
}
