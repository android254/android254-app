package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.elevation

/**
 * The navigation rail for medium and expanded widths, down the start edge of the screen. Each [items] entry is one
 * destination in a selectable group, stacked from the top, and the one at [selectedIndex] is selected. [header], if
 * given, sits above the items. Tapping a destination calls [onItemClick] with its index, and the caller decides whether
 * to change the selection. The rail fills the height it is given and pads for the system bars and display cutout on
 * its start side and at the top and bottom. Its items are the same as [Android254NavigationBar]'s.
 */
@Composable
fun Android254NavigationRail(
    items: List<NavigationItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable (ColumnScope.() -> Unit)? = null,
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
                .padding(vertical = Android254Theme.spacing.space16)
                .selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            header?.invoke(this)
            items.forEachIndexed { index, item ->
                NavigationItemContent(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = { onItemClick(index) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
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
    )
}
