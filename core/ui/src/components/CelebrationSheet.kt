package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.motion.TimelinePlayback
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import org.jetbrains.compose.resources.DrawableResource

/**
 * A celebration in [Android254BottomSheet] (Figma Celebration `151:652`): the [CelebrationSection] is the sheet's
 * content, with no header title, because the celebration's own [title] is the heading. [title] is also the sheet's
 * pane title, so TalkBack announces it when the sheet opens.
 *
 * The celebration plays once per [key] while the sheet is composed. Change [key] to replay it. The caller decides when
 * an achievement fires, and it should compose this sheet once per achievement, so the celebration doesn't replay on
 * revisit. [primaryAction] is an optional filled button, such as "View ticket".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CelebrationSheet(
    title: String,
    body: String,
    onDismissRequest: () -> Unit,
    closeContentDescription: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Android254Icons.Event,
    primaryAction: BottomSheetAction? = null,
    key: Any? = Unit,
) {
    val playback = rememberCelebrationPlayback(key)
    // Android254BottomSheet already draws the sheet's BottomSheetContent, so the celebration goes straight into its slot.
    Android254BottomSheet(
        onDismissRequest = onDismissRequest,
        title = null,
        closeContentDescription = closeContentDescription,
        modifier = modifier,
        primaryAction = primaryAction,
        paneTitle = title,
    ) {
        CelebrationSection(
            title = title,
            body = body,
            playback = playback,
            modifier = Modifier.fillMaxWidth(),
            icon = icon,
        )
    }
}

/**
 * The stateless body of [CelebrationSheet] (no modal), so previews can render it. It is a [BottomSheetContent] without a
 * title, holding the [CelebrationSection]. Closing with ✕ calls [onClose].
 */
@Composable
fun CelebrationSheetContent(
    title: String,
    body: String,
    playback: TimelinePlayback,
    onClose: () -> Unit,
    closeContentDescription: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource = Android254Icons.Event,
    primaryAction: BottomSheetAction? = null,
) {
    BottomSheetContent(
        title = null,
        onClose = onClose,
        closeContentDescription = closeContentDescription,
        modifier = modifier,
        primaryAction = primaryAction,
    ) {
        CelebrationSection(
            title = title,
            body = body,
            playback = playback,
            modifier = Modifier.fillMaxWidth(),
            icon = icon,
        )
    }
}

private const val SHEET_SAMPLE_TITLE = "You’re in!"
private const val SHEET_SAMPLE_BODY = "See you at iHub on Sun, 24 Jan at 9:30 AM. We’ll remind you the day before."

private class CelebrationSheetActionProvider : PreviewParameterProvider<Boolean> {
    // Without a primary action, then with "View ticket".
    override val values = sequenceOf(false, true)
}

/** The settled celebration in the sheet, with and without a primary action, at 100% and 200% text. */
@Android254ComponentPreviews
@Composable
private fun CelebrationSheetContentPreview(
    @PreviewParameter(CelebrationSheetActionProvider::class) withPrimary: Boolean,
) {
    ComponentPreviewWrapper {
        CelebrationSheetContent(
            title = SHEET_SAMPLE_TITLE,
            body = SHEET_SAMPLE_BODY,
            playback = TimelinePlayback(progress = { 1f }),
            onClose = {},
            closeContentDescription = "Close",
            primaryAction =
                if (withPrimary) {
                    BottomSheetAction("View ticket") {}
                } else {
                    null
                },
        )
    }
}

/** Interactive mode: Open sheet shows the sheet, and each opening replays the celebration with a new key. */
@OptIn(ExperimentalMaterial3Api::class)
@PreviewLightDark
@Composable
private fun CelebrationSheetPlaygroundPreview() {
    ComponentPreviewWrapper {
        var open by remember { mutableStateOf(false) }
        var replays by remember { mutableIntStateOf(0) }
        Button(
            text = "Open sheet",
            onClick = {
                replays++
                open = true
            },
        )
        if (open) {
            CelebrationSheet(
                title = SHEET_SAMPLE_TITLE,
                body = SHEET_SAMPLE_BODY,
                onDismissRequest = { open = false },
                closeContentDescription = "Close",
                primaryAction = BottomSheetAction("View ticket") { open = false },
                key = replays,
            )
        }
    }
}
