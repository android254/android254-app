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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254BottomSheetTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import kotlinx.coroutines.launch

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
 * on the modal around it. [closeContentDescription] names the close button for TalkBack. A `null` [onClose] hides the
 * close button, for a sheet that Figma draws without one. [primaryAction] is a filled
 * button, and [secondaryAction] an outlined one to its left. Both share the row. The secondary action shows only with a
 * primary, see [bottomSheetActionCount].
 */
@Composable
fun BottomSheetContent(
    title: String?,
    onClose: (() -> Unit)?,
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
            .background(MaterialTheme.colorScheme.surfaceContainerLow, Android254Theme.shapes.sheet)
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
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { heading() },
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (onClose != null) {
                IconButton(
                    icon = Android254Icons.Close,
                    contentDescription = closeContentDescription,
                    onClick = onClose,
                    style = IconButtonStyle.Standard,
                )
            }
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

/**
 * A [BottomSheetContent] in Material's modal bottom sheet (Figma BottomSheet, `70:279`), with a 32% scrim.
 *
 * The sheet hugs its content and has no Material drag handle, because [BottomSheetContent] draws its own. Its corners are
 * `Android254Theme.shapes.sheet`, the same shape the content uses. [modifier] goes on the modal.
 *
 * No Figma elevation (Level 3) shadow is drawn. Material's modal has no upward shadow, and a drop shadow on [modifier]
 * sits at the modal's un-offset bounds, not on the sheet, because the sheet's anchor offset is applied inside it. A
 * shadow inside [BottomSheetContent] would be clipped by the sheet's shape. Drawing it needs a custom overlay that tracks
 * the sheet offset.
 *
 * Closing with the ✕ or a primary or secondary action hides the sheet first, then calls [onDismissRequest]. Dragging
 * the sheet down or tapping the scrim calls [onDismissRequest] too. The caller removes the sheet from composition there.
 * [paneTitle] is announced by TalkBack when the sheet opens, and it defaults to [title]. Pass `null` to skip it.
 *
 * @param lightStatusBarIcons Keeps the status bar icons light while the sheet is open, for a sheet over a dark top
 * bar. Android only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Android254BottomSheet(
    onDismissRequest: () -> Unit,
    title: String?,
    closeContentDescription: String,
    modifier: Modifier = Modifier,
    sheetState: SheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    primaryAction: BottomSheetAction? = null,
    secondaryAction: BottomSheetAction? = null,
    paneTitle: String? = title,
    lightStatusBarIcons: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    val shape = Android254Theme.shapes.sheet
    val colorScheme = MaterialTheme.colorScheme
    val contentModifier =
        if (paneTitle != null) {
            Modifier.semantics { this.paneTitle = paneTitle }
        } else {
            Modifier
        }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = shape,
        containerColor = colorScheme.surfaceContainerLow,
        scrimColor = colorScheme.scrim.copy(alpha = Android254BottomSheetTokens.SCRIM_ALPHA),
        dragHandle = null,
        properties = bottomSheetProperties(lightStatusBarIcons, colorScheme.surfaceContainerLow),
    ) {
        BottomSheetContent(
            title = title,
            onClose = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() } },
            closeContentDescription = closeContentDescription,
            modifier = contentModifier,
            primaryAction = primaryAction,
            secondaryAction = secondaryAction,
            content = content,
        )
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
            BottomSheetPlaceholder()
        }
    }
}

/** Stand-in content for previews. */
@Composable
private fun BottomSheetPlaceholder() {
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

@OptIn(ExperimentalMaterial3Api::class)
@Android254ComponentPreviews
@Composable
private fun Android254BottomSheetPlaygroundPreview() {
    var open by remember { mutableStateOf(false) }
    ComponentPreviewWrapper {
        Button(text = "Open sheet", onClick = { open = true })
        if (open) {
            Android254BottomSheet(
                onDismissRequest = { open = false },
                title = "Pick topics",
                closeContentDescription = "Close",
                primaryAction = BottomSheetAction("Save topics") { open = false },
            ) {
                BottomSheetPlaceholder()
            }
        }
    }
}
