package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * A modal that asks the user to confirm an action (Figma: AlertDialog, 440:46388). It shows a title, a body, and two
 * text buttons aligned to the end: [dismissLabel] calls [onDismiss], and [confirmLabel] calls [onConfirm].
 *
 * [onDismiss] also runs for the back gesture and for a tap outside the dialog. With [destructive] the confirm label
 * uses the error colour, for an action that can't be undone, such as leaving a panel. With an [icon] the dialog shows it
 * in a circle above centred text, and the confirm button is filled (Figma: Event detail / Notification ask, 2621:23859).
 */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
) {
    val spacing = Android254Theme.spacing
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // The window is full screen, so a tap outside the card never reaches the platform's dismissal. This scrim
        // catches those taps instead, and the card consumes its own taps so they don't dismiss.
        val scrimInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onDismiss,
                ).padding(horizontal = spacing.space24),
            contentAlignment = Alignment.Center,
        ) {
            ConfirmDialogContent(
                title = title,
                body = body,
                confirmLabel = confirmLabel,
                dismissLabel = dismissLabel,
                onConfirm = onConfirm,
                onDismiss = onDismiss,
                destructive = destructive,
                icon = icon,
                modifier =
                    modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) { detectTapGestures { } },
            )
        }
    }
}

/**
 * The dialog surface without the window: a surfaceContainerHigh card with the card shape and 24dp padding. The title
 * is a heading and the dialog's pane title for TalkBack. The confirm button moves below the dismiss one when the two
 * don't fit on one line. Previews render this, because a Dialog window doesn't render in a preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfirmDialogContent(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    icon: DrawableResource? = null,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    val textColors = ButtonStyle.Text.colors(colorScheme)
    val textAlign = TextAlign.Start.takeIf { icon == null } ?: TextAlign.Center
    val confirmColors =
        if (destructive) {
            textColors.copy(
                content = colorScheme.error,
                pressedOverlay = colorScheme.error.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
            )
        } else {
            textColors
        }

    Column(
        modifier
            .widthIn(max = sizes.cardMaxWidth)
            .background(colorScheme.surfaceContainerHigh, Android254Theme.shapes.card)
            .padding(spacing.space24)
            .semantics { paneTitle = title },
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(sizes.dialogIconTile)
                    .background(colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(sizes.dialogIcon),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colorScheme.onSurface,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap, Alignment.End),
        ) {
            Button(
                text = dismissLabel,
                onClick = onDismiss,
                style = ButtonStyle.Text,
            )
            if (icon != null && !destructive) {
                Button(text = confirmLabel, onClick = onConfirm)
            } else {
                Button(
                    text = confirmLabel,
                    onClick = onConfirm,
                    colors = confirmColors,
                    horizontalPadding = spacing.space12,
                )
            }
        }
    }
}

/** One ConfirmDialog sample for previews: the copy and whether the confirm action is destructive. */
data class ConfirmDialogSample(
    val title: String,
    val body: String,
    val confirmLabel: String,
    val dismissLabel: String,
    val destructive: Boolean,
    val icon: DrawableResource? = null,
)

class ConfirmDialogPreviewProvider : PreviewParameterProvider<ConfirmDialogSample> {
    override val values: Sequence<ConfirmDialogSample> =
        sequenceOf(
            ConfirmDialogSample(
                title = "Leave this panel?",
                body = "You won’t be able to rejoin or be invited to this panel again. The organisers will be told.",
                confirmLabel = "Leave panel",
                dismissLabel = "Stay on panel",
                destructive = true,
            ),
            ConfirmDialogSample(
                title = "Add to calendar?",
                body = "We will add this session to your calendar.",
                confirmLabel = "Add",
                dismissLabel = "Not now",
                destructive = false,
            ),
            ConfirmDialogSample(
                title = "Sign in to RSVP",
                body = "Use your GitHub account so we can save your seat and give you a ticket.",
                confirmLabel = "Sign in",
                dismissLabel = "Not now",
                destructive = false,
                icon = Android254Icons.BrandGithub,
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun ConfirmDialogPreview(
    @PreviewParameter(ConfirmDialogPreviewProvider::class) sample: ConfirmDialogSample,
) {
    ComponentPreviewWrapper {
        ConfirmDialogContent(
            title = sample.title,
            body = sample.body,
            confirmLabel = sample.confirmLabel,
            dismissLabel = sample.dismissLabel,
            onConfirm = {},
            onDismiss = {},
            destructive = sample.destructive,
            icon = sample.icon,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
