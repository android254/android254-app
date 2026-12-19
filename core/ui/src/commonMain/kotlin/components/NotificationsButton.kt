package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

@Composable
fun NotificationsButton(
    hasUnread: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description =
        if (hasUnread) {
            Android254Strings.NotificationsButtonUnread
        } else {
            Android254Strings.NotificationsTitle
        }
    Box(modifier) {
        IconButton(
            icon = Android254Icons.Notifications,
            contentDescription = stringResource(description),
            onClick = onClick,
        )
        if (hasUnread) {
            DotIndicator(Modifier.align(Alignment.TopEnd).padding(Android254Theme.spacing.space12))
        }
    }
}

private class NotificationsButtonPreviewProvider : PreviewParameterProvider<Boolean> {
    override val values: Sequence<Boolean> = sequenceOf(false, true)
}

@Android254ComponentPreviews
@Composable
private fun NotificationsButtonPreview(
    @PreviewParameter(NotificationsButtonPreviewProvider::class) hasUnread: Boolean,
) {
    ComponentPreviewWrapper {
        NotificationsButton(hasUnread = hasUnread, onClick = {})
    }
}
