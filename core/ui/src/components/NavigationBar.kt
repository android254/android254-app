package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Constraints
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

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
 * change the selection. The selected tab has a primaryContainer pill behind its filled icon, and that pill slides to
 * the newly selected tab on a bouncy spring. Labels are single-line and truncate with an ellipsis. The bar pads for
 * the navigation-bar window insets.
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
    NavigationSelectionHost(
        selectedIndex = selectedIndex,
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .windowInsetsPadding(WindowInsets.navigationBars),
    ) { positions ->
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            items.forEachIndexed { index, item ->
                NavigationItemContent(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = { onItemClick(index) },
                    onPillPositioned = { positions.setPill(index, it) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Where each tab's selection pill sits, in root coordinates, and where its host sits. [NavigationSelectionIndicator]
 * reads these to slide the one shared pill to the selected tab. Each tab reports its pill as it is placed.
 */
@Stable
internal class NavigationPillPositions {
    private val pills = mutableStateMapOf<Int, Offset>()

    /** The root position of the host, so a pill's position relative to the host is `pill - host`. */
    var host: Offset by mutableStateOf(Offset.Zero)

    fun pillOf(index: Int): Offset? = pills[index]

    fun setPill(
        index: Int,
        position: Offset,
    ) {
        if (pills[index] != position) {
            pills[index] = position
        }
    }
}

/**
 * The frame for a bar or a rail. The shared selection pill is drawn behind [content] and slides to the selected tab.
 * [content] gets the [NavigationPillPositions] to hand each tab, so the tabs can report where their pills sit.
 */
@Composable
internal fun NavigationSelectionHost(
    selectedIndex: Int,
    modifier: Modifier,
    content: @Composable (NavigationPillPositions) -> Unit,
) {
    val positions = remember { NavigationPillPositions() }
    Box(modifier.onGloballyPositioned { positions.host = it.positionInRoot() }) {
        NavigationSelectionIndicator(selectedIndex = selectedIndex, positions = positions)
        content(positions)
    }
}

/**
 * The selection pill: 64x32dp, primaryContainer, drawn once for the whole bar or rail. It slides to the selected tab on
 * the bouncy spatial spring, but only when the selection changes. A first placement, or a resize that moves the tabs
 * while the selection stays put, snaps. Until the pill has settled once, it is drawn at its target on the frame the
 * target is known, and it is not drawn at all while no tab has been measured. Under reduce motion the spring snaps.
 *
 * The pill is placed with absolute coordinates inside a layer that fills the host, so it lands at the same spot in LTR
 * and RTL. Its layer sits at the host's origin whatever the layout direction is.
 */
@Composable
private fun BoxScope.NavigationSelectionIndicator(
    selectedIndex: Int,
    positions: NavigationPillPositions,
) {
    val sizes = Android254Theme.sizes
    val pill = Android254Theme.shapes.pill
    val reduceMotion = Android254Theme.reduceMotion
    val spec = remember(reduceMotion) { Android254MotionTokens.spatialBouncySpec<Offset>(reduceMotion) }
    val slide = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    // The selection the slide last settled on or is animating to. Null until the first placement.
    var anchoredIndex by remember { mutableStateOf<Int?>(null) }
    val target = positions.pillOf(selectedIndex)?.let { it - positions.host }
    LaunchedEffect(selectedIndex, target) {
        val to = target ?: return@LaunchedEffect
        val previous = anchoredIndex
        if (previous != null && previous != selectedIndex) {
            anchoredIndex = selectedIndex
            slide.animateTo(to, spec)
        } else {
            slide.snapTo(to)
            anchoredIndex = selectedIndex
        }
    }
    Layout(
        modifier = Modifier.matchParentSize(),
        content = {
            Box(
                Modifier
                    .width(sizes.navigationIndicatorWidth)
                    .height(sizes.navigationIndicatorHeight)
                    .clip(pill)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(Constraints())
        layout(constraints.maxWidth, constraints.maxHeight) {
            val current = positions.pillOf(selectedIndex)?.let { it - positions.host }
            val shown =
                if (anchoredIndex == null) {
                    current
                } else {
                    slide.value
                }
            if (shown != null) {
                placeable.place(shown.x.roundToInt(), shown.y.roundToInt())
            }
        }
    }
}

/**
 * One tab. The selection pill itself is drawn by [NavigationSelectionHost], so this tab only reports where its 64x32dp
 * pill sits through [onPillPositioned]. The pill is centred in a touch target of at least 48dp. The label colour fades on
 * the effects spring, the icon crossfades between [NavigationItem.icon] and [NavigationItem.selectedIcon] on the same
 * spring, and the shared focus ring and pressed state layer sit on the pill.
 */
@Composable
internal fun NavigationItemContent(
    item: NavigationItem,
    selected: Boolean,
    onClick: () -> Unit,
    onPillPositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val colorSpec = Android254Theme.motion.effects<Color>()
    // Selection fades the content colour on the effects spring. Under reduce motion it snaps.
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
                .onGloballyPositioned { onPillPositioned(it.positionInRoot()) }
                .focusRing(focused, pill)
                .clip(pill)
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
        NavigationItem(label = "Events", icon = Android254Icons.CalendarMonth, selectedIcon = Android254Icons.CalendarMonthFilled),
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
