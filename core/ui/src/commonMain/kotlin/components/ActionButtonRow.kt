package ke.kotlinke.android254.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import kotlin.math.max

internal val LocalButtonLabelMaxLines = compositionLocalOf { 1 }

internal const val STACKED_LABEL_MAX_LINES = 2

internal fun actionButtonsFitOnOneLine(
    intrinsicWidths: List<Int>,
    gap: Int,
    available: Int,
): Boolean = intrinsicWidths.size <= 1 || intrinsicWidths.sum() + (intrinsicWidths.size - 1) * gap <= available

@Composable
fun ActionButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gap = Android254Theme.spacing.space8
    Layout(
        content = { CompositionLocalProvider(LocalButtonLabelMaxLines provides STACKED_LABEL_MAX_LINES, content = content) },
        modifier = modifier,
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val available = constraints.maxWidth
        val intrinsic = measurables.map { it.maxIntrinsicWidth(0) }
        val gaps = (measurables.size - 1).coerceAtLeast(0) * gapPx
        val fitsOnOneLine = actionButtonsFitOnOneLine(intrinsic, gapPx, available)
        if (fitsOnOneLine) {
            val extra =
                if (measurables.isEmpty()) {
                    0
                } else {
                    (available - intrinsic.sum() - gaps) / measurables.size
                }
            val placeables =
                measurables.mapIndexed { index, measurable ->
                    val width =
                        if (measurables.size == 1) {
                            available
                        } else {
                            intrinsic[index] + extra
                        }
                    measurable.measure(Constraints(minWidth = width, maxWidth = width))
                }
            val height = placeables.maxOfOrNull { it.height } ?: 0
            layout(available, height) {
                var x = 0
                placeables.forEach {
                    it.placeRelative(x, (height - it.height) / 2)
                    x += it.width + gapPx
                }
            }
        } else {
            val placeables = measurables.map { it.measure(Constraints(minWidth = available, maxWidth = available)) }
            val height = placeables.sumOf { it.height } + gaps
            layout(available, max(height, 0)) {
                var y = 0
                placeables.asReversed().forEach {
                    it.placeRelative(0, y)
                    y += it.height + gapPx
                }
            }
        }
    }
}
