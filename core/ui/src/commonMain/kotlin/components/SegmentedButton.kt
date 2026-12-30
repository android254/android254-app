package ke.kotlinke.android254.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ke.kotlinke.android254.core.ui.motion.LocalReduceMotion
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254StateLayer
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.focusRing
import ke.kotlinke.android254.core.ui.theme.stateLayer
import org.jetbrains.compose.resources.painterResource

/** Which outer corners of a segment are rounded. Inner corners stay square, as in Figma. */
data class SegmentCorners(
    val roundedStart: Boolean,
    val roundedEnd: Boolean,
)

/**
 * The outer corners of segment [index] out of [count]. The first segment rounds its start, the last rounds its end,
 * and a single segment rounds both. Middle segments round neither.
 */
fun segmentCorners(
    index: Int,
    count: Int,
): SegmentCorners = SegmentCorners(roundedStart = index == 0, roundedEnd = index == count - 1)

/**
 * The shape of segment [index] out of [count]. Its outer corners are full pills, so the group reads as one pill.
 * Inner corners are square.
 */
fun segmentShape(
    index: Int,
    count: Int,
): Shape {
    val corners = segmentCorners(index, count)
    val outer = CornerSize(percent = 50)
    return RoundedCornerShape(
        topStart =
            if (corners.roundedStart) {
                outer
            } else {
                ZeroCornerSize
            },
        bottomStart =
            if (corners.roundedStart) {
                outer
            } else {
                ZeroCornerSize
            },
        topEnd =
            if (corners.roundedEnd) {
                outer
            } else {
                ZeroCornerSize
            },
        bottomEnd =
            if (corners.roundedEnd) {
                outer
            } else {
                ZeroCornerSize
            },
    )
}

/**
 * A single-select segmented button, with one segment per option in [options] and at most one selected by
 * [selectedIndex], which is `null` for a question nobody has answered yet. The pill draws 40dp tall, and each segment's touch target is at least 48dp. The selected
 * segment has a check and a secondaryContainer fill. Segments are radio buttons in a selectable group.
 */
@Composable
fun SegmentedButton(
    options: List<String>,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(options.size >= 2) { "A SegmentedButton needs at least two segments." }
    require(selectedIndex == null || selectedIndex in options.indices) { "selectedIndex $selectedIndex is outside 0..${options.lastIndex}." }
    val sizes = Android254Theme.sizes
    // The pill is drawn inset so that its 40dp sits centred inside a 48dp touch target.
    val inset = (sizes.touchMin - sizes.segmentedHeight) / 2
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .selectableGroup(),
        ) {
            options.forEachIndexed { index, label ->
                SegmentedButtonSegment(
                    label = label,
                    selected = index == selectedIndex,
                    shape = segmentShape(index, options.size),
                    hasDivider = index < options.lastIndex,
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // The outline is drawn over the segments. It takes no input, so taps reach the segments underneath.
        Box(
            Modifier
                .matchParentSize()
                .padding(vertical = inset)
                .border(sizes.outlineBorder, MaterialTheme.colorScheme.outline, Android254Theme.shapes.pill),
        )
    }
}

@Composable
private fun SegmentedButtonSegment(
    label: String,
    selected: Boolean,
    shape: Shape,
    hasDivider: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()

    val motion = Android254Theme.motion
    val colorSpec = motion.effects<Color>()
    // Selection fades the fill and the content colour on the effects spring. Under reduce motion they snap.
    val container by animateColorAsState(
        if (selected) {
            scheme.secondaryContainer
        } else {
            Color.Transparent
        },
        colorSpec,
    )
    val content by animateColorAsState(
        if (selected) {
            scheme.onSecondaryContainer
        } else {
            scheme.onSurface
        },
        colorSpec,
    )
    val overlay = content.copy(alpha = Android254StateLayer.PRESSED_OPACITY)
    val inset = (sizes.touchMin - sizes.segmentedHeight) / 2

    Box(
        modifier
            .fillMaxHeight()
            .defaultMinSize(minHeight = sizes.touchMin)
            // The focused segment draws after its neighbours, so its outer ring isn't covered by the next segment.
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
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(vertical = inset)
                .focusRing(focused, shape)
                .clip(shape)
                .background(container)
                .stateLayer(overlay, active = pressed)
                .drawBehind {
                    if (hasDivider) {
                        val stroke = sizes.outlineBorder.toPx()
                        val x = size.width - stroke / 2
                        drawLine(scheme.outline, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier.padding(horizontal = spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.space8, Alignment.CenterHorizontally),
            ) {
                // The check scales and fades in on the spatial spring. The label shifts with it as the width changes.
                AnimatedVisibility(
                    visible = selected,
                    enter =
                        fadeIn(motion.spatial<Float>()) +
                            scaleIn(motion.spatial<Float>(), initialScale = Android254MotionTokens.BADGE_POP_FROM_SCALE) +
                            expandHorizontally(motion.spatial<IntSize>()),
                    exit =
                        fadeOut(motion.spatial<Float>()) +
                            scaleOut(motion.spatial<Float>(), targetScale = Android254MotionTokens.BADGE_POP_FROM_SCALE) +
                            shrinkHorizontally(motion.spatial<IntSize>()),
                ) {
                    Icon(
                        painter = painterResource(Android254Icons.Check),
                        contentDescription = null,
                        modifier = Modifier.size(sizes.segmentedCheck),
                        tint = content,
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

/** One SegmentedButton sample for previews: its options and which one is selected. */
data class SegmentedButtonSample(
    val options: List<String>,
    val selectedIndex: Int?,
)

class SegmentedButtonPreviewProvider : PreviewParameterProvider<SegmentedButtonSample> {
    override val values: Sequence<SegmentedButtonSample> =
        sequence {
            val two = listOf("Scan", "My code")
            val three = listOf("Day", "Week", "Month")
            for (index in two.indices) yield(SegmentedButtonSample(two, index))
            for (index in three.indices) yield(SegmentedButtonSample(three, index))
            yield(SegmentedButtonSample(listOf("Yes", "No"), selectedIndex = null))
        }
}

@Android254ComponentPreviews
@Composable
private fun SegmentedButtonPreview(
    @PreviewParameter(SegmentedButtonPreviewProvider::class) sample: SegmentedButtonSample,
) {
    ComponentPreviewWrapper {
        SegmentedButton(
            options = sample.options,
            selectedIndex = sample.selectedIndex,
            onSelect = {},
        )
    }
}

/**
 * A narrow group with a label that's too long for its segment. The label truncates with an ellipsis, and the segments
 * keep their height and shape. The check and label stay together as one centred group.
 */
@Android254ComponentPreviews
@Composable
private fun SegmentedButtonEllipsisLabelPreview() {
    ComponentPreviewWrapper {
        Box(Modifier.width(240.dp)) {
            SegmentedButton(
                options = listOf("Scan", "Scan a ticket with the camera"),
                selectedIndex = 1,
                onSelect = {},
            )
        }
    }
}

/** A two-segment group that moves its own selection, so the fill and check animations can be watched. */
@Composable
private fun SegmentedButtonToggleDemo() {
    var selectedIndex by remember { mutableStateOf(0) }
    SegmentedButton(
        options = listOf("Scan", "My code"),
        selectedIndex = selectedIndex,
        onSelect = { selectedIndex = it },
    )
}

/** Tap a segment to select it. The fill fades, and the check springs in. */
@Android254ComponentPreviews
@Composable
private fun SegmentedButtonInteractivePreview() {
    ComponentPreviewWrapper {
        SegmentedButtonToggleDemo()
    }
}

/** The same selection under reduce motion. Everything snaps, with no fade or spring. */
@Android254ComponentPreviews
@Composable
private fun SegmentedButtonReduceMotionPreview() {
    ComponentPreviewWrapper {
        CompositionLocalProvider(LocalReduceMotion provides true) {
            SegmentedButtonToggleDemo()
        }
    }
}
