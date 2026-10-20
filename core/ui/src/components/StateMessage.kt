package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The states Figma draws for StateMessage. Each one maps to a tile colour pair and an action style. */
enum class StateMessageType { Empty, Error, Offline }

/** How the single action is drawn: a tonal fill or an outline. */
enum class StateMessageActionStyle { Tonal, Outlined }

/** The icon tile's container colour and the colour its icon is tinted with. */
@Immutable
data class StateMessageIconTileColors(val container: Color, val content: Color)

/** Figma's tile colours for each type, from theme colour roles. Offline's icon tint is an assumption: Figma gives no icon colour for it. */
fun StateMessageType.iconTileColors(colors: ColorScheme): StateMessageIconTileColors = when (this) {
    StateMessageType.Empty -> StateMessageIconTileColors(colors.primaryContainer, colors.onPrimaryContainer)
    StateMessageType.Error -> StateMessageIconTileColors(colors.errorContainer, colors.onErrorContainer)
    StateMessageType.Offline -> StateMessageIconTileColors(colors.surfaceContainerHighest, colors.onSurfaceVariant)
}

/** Figma's action style for each type: Empty is tonal, Error and Offline are outlined. */
fun StateMessageType.actionStyle(): StateMessageActionStyle = when (this) {
    StateMessageType.Empty -> StateMessageActionStyle.Tonal
    StateMessageType.Error, StateMessageType.Offline -> StateMessageActionStyle.Outlined
}

/** Figma's icon for each type: an event for Empty, a warning for Error and an info glyph for Offline. */
fun StateMessageType.icon(): DrawableResource = when (this) {
    StateMessageType.Empty -> Android254Icons.Event
    StateMessageType.Error -> Android254Icons.Warning
    StateMessageType.Offline -> Android254Icons.Info
}

/**
 * A centred full-area state for a list or screen: an icon in a tile, a title, a body and at most one action.
 * The action shows only when both [actionLabel] and [onAction] are set, with a 48dp touch target.
 *
 * Use the typed overload [StateMessage] with a [StateMessageType] by default. This overload is for states
 * Figma doesn't draw, and it leaves the styling to the caller.
 */
@Composable
fun StateMessage(
    title: String,
    body: String,
    iconTileColors: StateMessageIconTileColors,
    actionStyle: StateMessageActionStyle,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.space24, vertical = spacing.space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(sizes.stateIconTile)
                    .background(iconTileColors.container, Android254Theme.shapes.card),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconLg),
                    tint = iconTileColors.content,
                )
            }
        }
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            val actionModifier = Modifier.defaultMinSize(minHeight = sizes.touchMin)
            val actionPadding = PaddingValues(horizontal = spacing.space24)
            when (actionStyle) {
                StateMessageActionStyle.Tonal -> FilledTonalButton(
                    onClick = onAction,
                    modifier = actionModifier,
                    shape = Android254Theme.shapes.button,
                    contentPadding = actionPadding,
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
                StateMessageActionStyle.Outlined -> OutlinedButton(
                    onClick = onAction,
                    modifier = actionModifier,
                    shape = Android254Theme.shapes.button,
                    contentPadding = actionPadding,
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * A centred full-area state for a list or screen, styled from Figma for [type]: Empty, Error or Offline.
 * This is the default way to use StateMessage. It calls the styled overload with the type's colours and action style.
 */
@Composable
fun StateMessage(
    type: StateMessageType,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = type.icon(),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    StateMessage(
        title = title,
        body = body,
        iconTileColors = type.iconTileColors(MaterialTheme.colorScheme),
        actionStyle = type.actionStyle(),
        modifier = modifier,
        icon = icon,
        actionLabel = actionLabel,
        onAction = onAction,
    )
}

/** One StateMessage sample for previews. */
data class StateMessageSample(
    val type: StateMessageType,
    val title: String,
    val body: String,
    val icon: DrawableResource,
    val actionLabel: String?,
)

class StateMessagePreviewProvider : PreviewParameterProvider<StateMessageSample> {
    override val values: Sequence<StateMessageSample> = sequenceOf(
        StateMessageSample(
            type = StateMessageType.Empty,
            title = "No upcoming events yet",
            body = "New meetups are announced every month. Turn on reminders so you don’t miss the next one.",
            icon = Android254Icons.Event,
            actionLabel = null,
        ),
        StateMessageSample(
            type = StateMessageType.Error,
            title = "Couldn’t load events",
            body = "Check your connection and try again. Saved events are still available offline.",
            icon = Android254Icons.Warning,
            actionLabel = "Try again",
        ),
        StateMessageSample(
            type = StateMessageType.Offline,
            title = "You’re offline",
            body = "Showing events saved on this device. We’ll refresh when you’re back online.",
            icon = Android254Icons.Info,
            actionLabel = "Retry",
        ),
    )
}

@Android254ComponentPreviews
@Composable
private fun StateMessagePreview(@PreviewParameter(StateMessagePreviewProvider::class) sample: StateMessageSample) {
    ComponentPreviewWrapper {
        StateMessage(
            type = sample.type,
            title = sample.title,
            body = sample.body,
            icon = sample.icon,
            actionLabel = sample.actionLabel,
            onAction = if (sample.actionLabel != null) ({}) else null,
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun StateMessageCustomStylePreview() {
    val colors = MaterialTheme.colorScheme
    ComponentPreviewWrapper {
        StateMessage(
            title = "Nothing saved yet",
            body = "Save an event and it will show up here.",
            iconTileColors = StateMessageIconTileColors(colors.secondaryContainer, colors.onSecondaryContainer),
            actionStyle = StateMessageActionStyle.Outlined,
            icon = Android254Icons.Event,
            actionLabel = "Browse events",
            onAction = {},
        )
    }
}
