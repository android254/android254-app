package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * A home shortcut: a 32dp icon tile, a [label] and an optional live [meta] line such as "48 open roles". The width
 * is up to the caller, and the tile is at least 56dp tall. The whole tile is one button, so TalkBack reads the label
 * and meta together, with the button role. It has a 10% pressed state and the shared focus ring.
 */
@Composable
fun ShortcutTile(
    label: String,
    icon: DrawableResource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
) {
    val spacing = Android254Theme.spacing
    val shapes = Android254Theme.shapes
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val overlay = colorScheme.onSurface.copy(alpha = Android254StateLayer.PRESSED_OPACITY)

    Row(
        modifier
            .defaultMinSize(minHeight = sizes.shortcutTileMinHeight)
            .semantics(mergeDescendants = true) {}
            .background(Android254Theme.extendedColors.surfaceCard, shapes.tile)
            .stateLayer(overlay, active = pressed, shapes.tile)
            .border(sizes.outlineBorder, colorScheme.outlineVariant, shapes.tile)
            .focusRing(focused, shapes.tile)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ).padding(
                start = sizes.shortcutTilePaddingStart,
                top = spacing.space8,
                end = spacing.space8,
                bottom = spacing.space8,
            ),
        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(sizes.shortcutIconTile)
                .clip(shapes.iconTile)
                .background(colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(sizes.iconMd),
                tint = colorScheme.onPrimaryContainer,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta != null) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** One Home shortcut for previews: its label, icon and optional meta line. */
data class ShortcutTileSample(
    val label: String,
    val icon: DrawableResource,
    val meta: String?,
)

class ShortcutTilePreviewProvider : PreviewParameterProvider<ShortcutTileSample> {
    override val values: Sequence<ShortcutTileSample> =
        sequenceOf(
            ShortcutTileSample(label = "Jobs", icon = Android254Icons.Work, meta = "48 open roles"),
            ShortcutTileSample(label = "People", icon = Android254Icons.Groups, meta = null),
            ShortcutTileSample(label = "Quick connect", icon = Android254Icons.QrCodeScanner, meta = null),
            ShortcutTileSample(label = "Submit a talk", icon = Android254Icons.Mic, meta = null),
        )
}

@Android254ComponentPreviews
@Composable
private fun ShortcutTilePreview(
    @PreviewParameter(ShortcutTilePreviewProvider::class) sample: ShortcutTileSample,
) {
    ComponentPreviewWrapper {
        ShortcutTile(
            label = sample.label,
            icon = sample.icon,
            meta = sample.meta,
            onClick = {},
            modifier = Modifier.width(160.dp),
        )
    }
}

/** A long label and meta in a narrow tile. At 200% font both truncate with an ellipsis, and the tile keeps its size. */
@Android254ComponentPreviews
@Composable
private fun ShortcutTileLongLabelPreview() {
    ComponentPreviewWrapper {
        ShortcutTile(
            label = "Submit a talk for the conference",
            icon = Android254Icons.Mic,
            meta = "Call for speakers closes Friday",
            onClick = {},
            modifier = Modifier.width(160.dp),
        )
    }
}
