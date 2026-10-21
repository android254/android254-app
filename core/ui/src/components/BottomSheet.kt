package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254BottomSheetTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme

/** A button in a bottom sheet's actions row. [onClick] runs when the button is tapped. */
data class BottomSheetAction(
    val label: String,
    val onClick: () -> Unit,
)

/**
 * How many buttons the actions row shows. A secondary action alone is ignored, because the row needs the primary
 * one to sit beside it: 0 without a primary, 1 with only a primary, and 2 with both.
 */
internal fun bottomSheetActionCount(
    primary: BottomSheetAction?,
    secondary: BottomSheetAction?,
): Int =
    when {
        primary == null -> 0
        secondary == null -> 1
        else -> 2
    }

/**
 * The body of a bottom sheet (Figma BottomSheet, `70:279`): a drag handle, a header with an optional title and a close
 * button, the [content] slot, and an optional actions row. It is stateless, and it sits inside a modal sheet or on its
 * own in previews.
 *
 * Pass a [title] for most sheets. A `null` [title] shows only the close button, for content that brings its own
 * heading, such as a celebration. The sheet's container and handle are drawn here, so don't put a Material drag handle
 * on the modal around it. [closeContentDescription] names the close button for TalkBack. [primaryAction] is a filled
 * button, and [secondaryAction] an outlined one to its left. Both share the row. The secondary action shows only with a
 * primary, see [bottomSheetActionCount].
 */
@Composable
fun BottomSheetContent(
    title: String?,
    onClose: () -> Unit,
    closeContentDescription: String,
    modifier: Modifier = Modifier,
    primaryAction: BottomSheetAction? = null,
    secondaryAction: BottomSheetAction? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = Android254Theme.spacing
    val actionCount = bottomSheetActionCount(primaryAction, secondaryAction)
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, Android254BottomSheetTokens.sheetShape)
            .padding(bottom = spacing.space24),
    ) {
        DragHandleArea()
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.space24, vertical = spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { heading() },
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            IconButton(
                icon = Android254Icons.Close,
                contentDescription = closeContentDescription,
                onClick = onClose,
                style = IconButtonStyle.Standard,
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.space24, vertical = spacing.space8),
            content = content,
        )
        if (actionCount > 0) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.space16, start = spacing.space24, end = spacing.space24),
                horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                if (actionCount == 2 && secondaryAction != null) {
                    Button(
                        text = secondaryAction.label,
                        onClick = secondaryAction.onClick,
                        style = ButtonStyle.Outlined,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (primaryAction != null) {
                    Button(
                        text = primaryAction.label,
                        onClick = primaryAction.onClick,
                        style = ButtonStyle.Filled,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** The handle area above the header: 16dp above the handle and 8dp below it, with the handle centred. */
@Composable
private fun DragHandleArea() {
    val spacing = Android254Theme.spacing
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = spacing.space16, bottom = spacing.space8),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(
                    width = Android254BottomSheetTokens.dragHandleWidth,
                    height = Android254BottomSheetTokens.dragHandleHeight,
                ).clip(Android254Theme.shapes.pill)
                .background(
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = Android254BottomSheetTokens.DRAG_HANDLE_ALPHA),
                ),
        )
    }
}

/** One BottomSheetContent sample for previews. */
data class BottomSheetSample(
    val title: String?,
    val primary: Boolean,
    val secondary: Boolean,
)

class BottomSheetPreviewProvider : PreviewParameterProvider<BottomSheetSample> {
    override val values: Sequence<BottomSheetSample> =
        sequenceOf(
            BottomSheetSample(title = "Update topics", primary = true, secondary = false),
            BottomSheetSample(title = "Update topics", primary = true, secondary = true),
            BottomSheetSample(title = null, primary = false, secondary = false),
            BottomSheetSample(
                title = "Update the topics shown on your personalised feed for this season",
                primary = true,
                secondary = true,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun BottomSheetContentPreview(
    @PreviewParameter(BottomSheetPreviewProvider::class) sample: BottomSheetSample,
) {
    val primary: BottomSheetAction? =
        if (sample.primary) {
            BottomSheetAction("Save topics") {}
        } else {
            null
        }
    val secondary: BottomSheetAction? =
        if (sample.secondary) {
            BottomSheetAction("Not now") {}
        } else {
            null
        }
    ComponentPreviewWrapper {
        BottomSheetContent(
            title = sample.title,
            onClose = {},
            closeContentDescription = "Close",
            primaryAction = primary,
            secondaryAction = secondary,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(Android254Theme.shapes.tile)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Placeholder content",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
