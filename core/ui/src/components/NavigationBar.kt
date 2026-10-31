package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/**
 * One tab in [Android254NavigationBar]: its [label], its [icon], and the [selectedIcon] drawn while it is selected.
 * [selectedIcon] defaults to [icon] for tabs that have no filled glyph.
 */
data class NavigationItem(
    val label: String,
    val icon: DrawableResource,
    val selectedIcon: DrawableResource = icon,
)

/**
 * The bottom navigation bar for compact widths. Each [items] entry is one tab in a selectable group, and the one at
 * [selectedIndex] is selected. Tapping a tab calls [onItemClick] with its index, and the caller decides whether to
 * change the selection. The selected tab has a primaryContainer pill behind its filled icon and an onSurface label.
 * Labels are single-line and truncate with an ellipsis. The bar pads for the navigation-bar window insets.
 */
@Composable
fun Android254NavigationBar(
    items: List<NavigationItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(items.isNotEmpty()) { "A navigation bar needs at least one item." }
    require(selectedIndex in items.indices) { "selectedIndex $selectedIndex is outside 0..${items.lastIndex}." }
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .selectableGroup(),
    ) {
        items.forEachIndexed { index, item ->
            NavigationItemContent(
                item = item,
                selected = index == selectedIndex,
                onClick = { onItemClick(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * One tab. The indicator pill is 64x32dp, centred in a touch target of at least 48dp. Its colours fade on the effects
 * spring, the icon crossfades between [NavigationItem.icon] and [NavigationItem.selectedIcon] on the same spring, and
 * the shared focus ring and pressed state layer sit on the pill.
 */
@Composable
internal fun NavigationItemContent(
    item: NavigationItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val colorSpec = Android254Theme.motion.effects<Color>()
    // Selection fades the indicator and the content colour on the effects spring. Under reduce motion they snap.
    val indicatorColor by animateColorAsState(
        if (selected) {
            scheme.primaryContainer
        } else {
            Color.Transparent
        },
        colorSpec,
    )
    val contentColor by animateColorAsState(
        if (selected) {
            scheme.onSurface
        } else {
            scheme.onSurfaceVariant
        },
        colorSpec,
    )
    val iconSpec = Android254Theme.motion.effects<Float>()
    val pill = Android254Theme.shapes.pill

    Column(
        modifier
            .defaultMinSize(minWidth = sizes.touchMin, minHeight = sizes.touchMin)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ).padding(top = spacing.space12, bottom = spacing.space16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .width(sizes.navigationIndicatorWidth)
                .height(sizes.navigationIndicatorHeight)
                .focusRing(focused, pill)
                .clip(pill)
                .background(indicatorColor)
                .stateLayer(
                    overlay = contentColor.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                    active = pressed,
                    shape = pill,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val icon =
                if (selected) {
                    item.selectedIcon
                } else {
                    item.icon
                }
            // The outlined and filled glyphs crossfade when the selection changes. Reduce motion snaps them.
            Crossfade(
                targetState = icon,
                animationSpec = iconSpec,
                label = "NavigationItemIcon",
            ) { current ->
                Icon(
                    painter = painterResource(current),
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconLg),
                    tint = contentColor,
                )
            }
        }
        Text(
            text = item.label,
            modifier = Modifier.padding(top = spacing.space4).fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal val previewNavigationItems =
    listOf(
        NavigationItem(label = "Home", icon = Android254Icons.Home, selectedIcon = Android254Icons.HomeFilled),
        NavigationItem(label = "Events", icon = Android254Icons.Event, selectedIcon = Android254Icons.EventFilled),
        NavigationItem(label = "Community", icon = Android254Icons.Groups, selectedIcon = Android254Icons.GroupsFilled),
        NavigationItem(label = "Profile", icon = Android254Icons.Person, selectedIcon = Android254Icons.PersonFilled),
    )

/** Each tab of the four-tab bar as the selected one. */
class NavigationBarSelectionPreviewProvider : PreviewParameterProvider<Int> {
    override val values: Sequence<Int> = sequenceOf(0, 1, 2, 3)
}

@Android254ComponentPreviews
@Composable
private fun NavigationBarPreview(
    @PreviewParameter(NavigationBarSelectionPreviewProvider::class) selectedIndex: Int,
) {
    ComponentPreviewWrapper {
        Android254NavigationBar(
            items = previewNavigationItems,
            selectedIndex = selectedIndex,
            onItemClick = {},
        )
    }
}

/** The bar with its own selection, so tapping a tab moves the indicator and the colour fade. */
@Android254ComponentPreviews
@Composable
private fun NavigationBarInteractivePreview() {
    ComponentPreviewWrapper {
        NavigationBarDemo()
    }
}

@Composable
private fun NavigationBarDemo() {
    var selectedIndex by remember { mutableIntStateOf(0) }
    Android254NavigationBar(
        items = previewNavigationItems,
        selectedIndex = selectedIndex,
        onItemClick = { selectedIndex = it },
    )
}
