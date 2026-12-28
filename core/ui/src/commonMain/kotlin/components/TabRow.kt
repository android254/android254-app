package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import kotlin.math.roundToInt

/** Where a tab's label sits, in root coordinates, and how wide it is. The indicator follows these. */
private data class LabelSpan(
    val startPx: Float,
    val widthPx: Float,
)

/**
 * A row of two or more equal-width tabs with one selected by [selectedIndex]. The selected label is primary, the
 * others are onSurfaceVariant, and an indicator sits under the selected label. A divider runs under the row.
 * Each tab is at least 48dp tall and its label wraps, so at 200% font nothing is cut off.
 *
 * The indicator's offset and width move on the spatial spring, and snap under reduce motion. Tabs are radio-style
 * selectables with [Role.Tab], so TalkBack announces each as a tab and says whether it is selected.
 */
@Composable
fun TabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(tabs.size >= 2) { "A TabRow needs at least two tabs." }
    require(selectedIndex in tabs.indices) { "selectedIndex $selectedIndex is outside 0..${tabs.lastIndex}." }
    val scheme = MaterialTheme.colorScheme
    val sizes = Android254Theme.sizes
    val motion = Android254Theme.motion
    val density = LocalDensity.current

    val spans = remember { mutableStateMapOf<Int, LabelSpan>() }
    var rowStartPx by remember { mutableFloatStateOf(0f) }

    val selectedSpan = spans[selectedIndex]
    val spatial = motion.spatial<Float>()
    val indicatorStart by animateFloatAsState(
        targetValue = selectedSpan?.let { it.startPx - rowStartPx } ?: 0f,
        animationSpec = spatial,
    )
    val indicatorWidth by animateFloatAsState(
        targetValue = selectedSpan?.widthPx ?: 0f,
        animationSpec = spatial,
    )

    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { rowStartPx = it.positionInRoot().x },
        ) {
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                tabs.forEachIndexed { index, label ->
                    TabRowTab(
                        label = label,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        onLabelPositioned = { startPx, widthPx -> spans[index] = LabelSpan(startPx, widthPx) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(indicatorStart.roundToInt(), 0) }
                    .width(with(density) { indicatorWidth.toDp() })
                    .height(sizes.tabIndicatorHeight)
                    .background(scheme.primary, Android254Theme.shapes.pill),
            )
        }
        HorizontalDivider(color = scheme.outlineVariant)
    }
}

@Composable
private fun TabRowTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLabelPositioned: (startPx: Float, widthPx: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val pill = Android254Theme.shapes.pill

    // Selection fades the label colour on the effects spring. Under reduce motion it snaps.
    val content by animateColorAsState(
        if (selected) {
            scheme.primary
        } else {
            scheme.onSurfaceVariant
        },
        Android254Theme.motion.effects<Color>(),
    )

    Box(
        modifier
            .defaultMinSize(minHeight = sizes.touchMin)
            // The focused tab draws after its neighbours, so its ring isn't covered by the next tab.
            .zIndex(
                if (focused) {
                    1f
                } else {
                    0f
                },
            ).selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .padding(horizontal = spacing.space12, vertical = spacing.space8)
                .focusRing(focused, pill)
                .clip(pill)
                .stateLayer(content.copy(alpha = Android254StateLayer.PRESSED_OPACITY), active = pressed, shape = pill),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.onGloballyPositioned { coords ->
                        onLabelPositioned(coords.positionInRoot().x, coords.size.width.toFloat())
                    },
            )
        }
    }
}

private const val JOBS_TAB = "Jobs"
private const val PEOPLE_TAB = "People"

/** A set of tab labels for previews. */
class TabRowPreviewProvider : PreviewParameterProvider<List<String>> {
    override val values: Sequence<List<String>> =
        sequenceOf(
            listOf(JOBS_TAB, PEOPLE_TAB),
            listOf("Content", JOBS_TAB, PEOPLE_TAB),
        )
}

@Android254ComponentPreviews
@Composable
private fun TabRowPreview(
    @PreviewParameter(TabRowPreviewProvider::class) tabs: List<String>,
) {
    ComponentPreviewWrapper {
        TabRow(
            tabs = tabs,
            selectedIndex = 0,
            onSelect = {},
        )
    }
}

/** Three tabs that move their own selection, so the indicator's spring can be watched. */
@Composable
private fun TabRowToggleDemo() {
    var selectedIndex by remember { mutableStateOf(0) }
    TabRow(
        tabs = listOf("Content", JOBS_TAB, PEOPLE_TAB),
        selectedIndex = selectedIndex,
        onSelect = { selectedIndex = it },
    )
}

/** Tap a tab to select it. The indicator slides on the spatial spring and the label colour fades. */
@Android254ComponentPreviews
@Composable
private fun TabRowInteractivePreview() {
    ComponentPreviewWrapper {
        TabRowToggleDemo()
    }
}

/** The same selection under reduce motion. The indicator and colours snap, with no spring. */
@Android254ComponentPreviews
@Composable
private fun TabRowReduceMotionPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            TabRowToggleDemo()
        }
    }
}
