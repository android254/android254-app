package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Elevation as Figma drop shadows (Foundations, node 56:407). Each level is a list of layers.
 * Dark theme resolves every level to no shadow, see [elevationFor].
 */
@Immutable
data class Android254Elevation(
    val level1: List<Shadow>,
    val level2: List<Shadow>,
    val level3: List<Shadow>,
    /** Primary Glow. Defined here; applied in the components phase. */
    val primaryGlow: List<Shadow>,
)

internal fun elevationFor(darkTheme: Boolean): Android254Elevation {
    if (darkTheme) {
        return Android254Elevation(
            level1 = emptyList(),
            level2 = emptyList(),
            level3 = emptyList(),
            primaryGlow = emptyList(),
        )
    }
    return Android254Elevation(
        level1 =
            listOf(
                Shadow(radius = 2.dp, color = Color(0x0D000000), offset = DpOffset(0.dp, 1.dp)),
                Shadow(
                    radius = 6.dp,
                    color = Color(0x0D000000),
                    spread = (-2).dp,
                    offset = DpOffset(0.dp, 2.dp),
                ),
            ),
        level2 =
            listOf(
                Shadow(
                    radius = 4.dp,
                    color = Color(0x14000000),
                    spread = (-2).dp,
                    offset = DpOffset(0.dp, 2.dp),
                ),
                Shadow(
                    radius = 12.dp,
                    color = Color(0x14000000),
                    spread = (-2).dp,
                    offset = DpOffset(0.dp, 4.dp),
                ),
            ),
        level3 =
            listOf(
                Shadow(radius = 24.dp, color = Color(0x14000000), offset = DpOffset(0.dp, (-4).dp)),
            ),
        primaryGlow =
            listOf(
                Shadow(
                    radius = 14.dp,
                    color = Color(0x406633E5),
                    spread = (-6).dp,
                    offset = DpOffset(0.dp, 6.dp),
                ),
            ),
    )
}

/** Applies each shadow layer to the shape's outline. An empty list leaves the content unshadowed. */
fun Modifier.elevation(
    shadows: List<Shadow>,
    shape: Shape,
): Modifier = shadows.fold(this) { acc, shadow -> acc.dropShadow(shape, shadow) }

internal val LocalElevation = staticCompositionLocalOf { elevationFor(darkTheme = false) }
