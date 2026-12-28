package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource

private const val BODY_MAX_LINES = 2

@Composable
fun NotificationItem(
    category: String,
    icon: DrawableResource,
    title: String,
    body: String,
    age: String,
    unread: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Android254Theme.spacing.screenMargin,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val unreadLabel = stringResource(Android254Strings.NotificationsItemUnread)
    val container =
        if (unread) {
            colorScheme.surfaceContainerLow
        } else {
            Color.Transparent
        }
    val interaction =
        if (onClick != null) {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
        } else {
            Modifier
        }
    Row(
        modifier
            .fillMaxWidth()
            .background(container)
            .semantics(mergeDescendants = true) {
                if (unread) {
                    stateDescription = unreadLabel
                }
            }.stateLayer(colorScheme.onSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY), active = pressed)
            .focusRing(focused, RectangleShape)
            .then(interaction)
            .padding(horizontal = horizontalPadding, vertical = spacing.space16),
        horizontalArrangement = Arrangement.spacedBy(spacing.space12),
    ) {
        if (unread) {
            ListItemIcon(icon = icon)
        } else {
            ListItemIcon(
                icon = icon,
                containerColor = colorScheme.surfaceContainerHighest,
                contentColor = colorScheme.onSurfaceVariant,
            )
        }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            NotificationItemMeta(category = category, age = age, unread = unread)
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                maxLines = BODY_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NotificationItemMeta(
    category: String,
    age: String,
    unread: Boolean,
) {
    val spacing = Android254Theme.spacing
    val colorScheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = category,
            style = Android254Theme.monoTypography.overline,
            color =
                if (unread) {
                    colorScheme.primary
                } else {
                    colorScheme.onSurfaceVariant
                },
            modifier = Modifier.weight(1f),
        )
        Text(
            text = age,
            style = Android254Theme.monoTypography.meta,
            color = colorScheme.onSurfaceVariant,
        )
        if (unread) {
            Box(
                Modifier
                    .size(spacing.space8)
                    .background(colorScheme.primary, Android254Theme.shapes.pill),
            )
        }
    }
}

private class NotificationItemPreviewProvider : PreviewParameterProvider<Boolean> {
    override val values: Sequence<Boolean> = sequenceOf(true, false)
}

@Android254ComponentPreviews
@Composable
private fun NotificationItemPreview(
    @PreviewParameter(NotificationItemPreviewProvider::class) unread: Boolean,
) {
    ComponentPreviewWrapper {
        NotificationItem(
            category = "EVENTS",
            icon = Android254Icons.Event,
            title = "Meetup in 3 days",
            body = "January Android254 & Kotlin Meetup, Sun 24 Jan at iHub Nairobi, 9:30 AM. See you there.",
            age = "4H AGO",
            unread = unread,
            onClick = {},
        )
    }
}
