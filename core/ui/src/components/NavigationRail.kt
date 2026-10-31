package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.elevation
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.painterResource

/**
 * The navigation rail for medium and expanded widths, down the start edge of the screen. Each [items] entry is one
 * destination in a selectable group, stacked from the top, and the one at [selectedIndex] is selected. Tapping a
 * destination calls [onItemClick] with its index, and the caller decides whether to change the selection. [header], if
 * given, sits above the items. [footer], if it isn't null or empty, is a group of secondary actions pinned to the bottom
 * of the rail, below a divider. Tapping one calls [onFooterItemClick] with its index. The rail fills the height it is
 * given and pads for the system bars and display cutout on its start side and at the top and bottom. Its items are the
 * same as [Android254NavigationBar]'s, and its selection pill slides between them the same way.
 */
@Composable
fun Android254NavigationRail(
    items: List<NavigationItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable (ColumnScope.() -> Unit)? = null,
    footer: List<NavigationRailSecondaryItem>? = null,
    onFooterItemClick: (Int) -> Unit = {},
) {
    require(items.isNotEmpty()) { "A navigation rail needs at least one item." }
    require(selectedIndex in items.indices) { "selectedIndex $selectedIndex is outside 0..${items.lastIndex}." }
    // The system bars and display cutout on the rail's start side, and the top and bottom of the bars.
    val insets =
        WindowInsets.systemBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
    Row(
        modifier
            .fillMaxHeight()
            .elevation(Android254Theme.elevation.level3, RectangleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(insets),
    ) {
        Column(
            Modifier
                .width(Android254Theme.sizes.navigationRailWidth)
                .fillMaxHeight()
                .padding(vertical = Android254Theme.spacing.space16),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NavigationSelectionHost(
                selectedIndex = selectedIndex,
                modifier = Modifier.fillMaxWidth(),
            ) { positions ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    header?.invoke(this)
                    items.forEachIndexed { index, item ->
                        NavigationItemContent(
                            item = item,
                            selected = index == selectedIndex,
                            onClick = { onItemClick(index) },
                            onPillPositioned = { positions.setPill(index, it) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (!footer.isNullOrEmpty()) {
                // Pushes the footer to the bottom of the rail. It's only composed with a footer, so the rail is unchanged without one.
                Spacer(Modifier.weight(1f))
                NavigationRailDivider()
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    footer.forEachIndexed { index, item ->
                        NavigationRailSecondaryItemContent(
                            item = item,
                            onClick = { onFooterItemClick(index) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

/** The divider above the footer: 8dp of space, a 1dp line 48dp wide, then 8dp, as in Figma (17dp in all). */
@Composable
private fun NavigationRailDivider() {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .width(sizes.navigationRailDividerWidth)
                .height(sizes.navigationRailDividerHeight)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

/**
 * One footer action. It's a button, not a tab, so it has no selected state. The icon pill is 48x28dp and sits in a
 * column at least 56dp tall, with the label under it. The whole item is one touch target with the button role, and the
 * shared focus ring and pressed state layer sit on the pill. The pill has no fill, because nothing is selected.
 */
@Composable
internal fun NavigationRailSecondaryItemContent(
    item: NavigationRailSecondaryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val pill = Android254Theme.shapes.pill
    val contentColor = scheme.onSurfaceVariant

    Column(
        modifier
            .defaultMinSize(minHeight = sizes.navigationSecondaryItemMinHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ).padding(vertical = spacing.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space4),
    ) {
        Box(
            Modifier
                .width(sizes.navigationSecondaryIndicatorWidth)
                .height(sizes.navigationSecondaryIndicatorHeight)
                .focusRing(focused, pill)
                .clip(pill)
                .stateLayer(
                    overlay = contentColor.copy(alpha = Android254StateLayer.PRESSED_OPACITY),
                    active = pressed,
                    shape = pill,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                modifier = Modifier.size(sizes.iconMd),
                tint = contentColor,
            )
        }
        Text(
            text = item.label,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Tall enough for the rail's full height to show, since the rail fills the height it is given. */
private val RailPreviewHeight = 640.dp

/** Theme, then a surface of [RailPreviewHeight], so the rail renders at its real height. */
@Composable
private fun TallRailPreviewWrapper(content: @Composable () -> Unit) {
    Android254Theme {
        Surface(Modifier.height(RailPreviewHeight)) {
            content()
        }
    }
}

/** The footer of the rail in Figma: Submit, Conduct, About, Sponsors and Settings. */
internal val previewNavigationRailFooter =
    listOf(
        NavigationRailSecondaryItem(label = "Submit", icon = Android254Icons.Mic),
        NavigationRailSecondaryItem(label = "Conduct", icon = Android254Icons.Article),
        NavigationRailSecondaryItem(label = "About", icon = Android254Icons.Info),
        NavigationRailSecondaryItem(label = "Sponsors", icon = Android254Icons.Business),
        NavigationRailSecondaryItem(label = "Settings", icon = Android254Icons.Settings),
    )

@Android254ComponentPreviews
@Composable
private fun NavigationRailPreview(
    @PreviewParameter(NavigationBarSelectionPreviewProvider::class) selectedIndex: Int,
) {
    TallRailPreviewWrapper {
        Android254NavigationRail(
            items = previewNavigationItems,
            selectedIndex = selectedIndex,
            onItemClick = {},
        )
    }
}

/** The rail with a footer, which sits at the bottom below a divider. */
@Android254ComponentPreviews
@Composable
private fun NavigationRailWithFooterPreview() {
    TallRailPreviewWrapper {
        Android254NavigationRail(
            items = previewNavigationItems,
            selectedIndex = 0,
            onItemClick = {},
            footer = previewNavigationRailFooter,
        )
    }
}

/** An empty footer renders like no footer: no divider and no gap. */
@Android254ComponentPreviews
@Composable
private fun NavigationRailEmptyFooterPreview() {
    TallRailPreviewWrapper {
        Android254NavigationRail(
            items = previewNavigationItems,
            selectedIndex = 0,
            onItemClick = {},
            footer = emptyList(),
        )
    }
}

/** The rail with its own selection, so tapping a destination moves the indicator and the colour fade. */
@Android254ComponentPreviews
@Composable
private fun NavigationRailInteractivePreview() {
    TallRailPreviewWrapper {
        NavigationRailDemo()
    }
}

@Composable
private fun NavigationRailDemo() {
    var selectedIndex by remember { mutableIntStateOf(0) }
    Android254NavigationRail(
        items = previewNavigationItems,
        selectedIndex = selectedIndex,
        onItemClick = { selectedIndex = it },
        footer = previewNavigationRailFooter,
    )
}
