package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

/**
 * Lets a label that has `Modifier.weight(1f, fill = false)` keep its natural width in a Row with unbounded width
 * (a `LazyRow` or `horizontalScroll`). There the Row hands a weighted child a max width of zero, so the label would
 * collapse. Put this after `weight` on the label. A bounded Row is unaffected: the label still truncates against the
 * width the weight gives it. It measures the label only, so it adds no subcomposition and intrinsic measurement
 * (`IntrinsicSize`) still works.
 */
internal fun Modifier.naturalWidthWhenUnbounded(): Modifier =
    layout { measurable, constraints ->
        val adjusted =
            if (constraints.maxWidth == 0) {
                constraints.copy(maxWidth = Constraints.Infinity)
            } else {
                constraints
            }
        val placeable = measurable.measure(adjusted)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
