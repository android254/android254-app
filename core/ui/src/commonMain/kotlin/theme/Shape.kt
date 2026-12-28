package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Values come from Figma Foundations, radius/xs..xl and radius/full (node 56:378).

/** Material slots: xs 4, sm 8, md 12, lg 16, xl 24. */
internal val Android254Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )

/** Semantic shape aliases that Material's Shapes doesn't name. */
@Immutable
object Android254ShapeTokens {
    /** Fully rounded ends. Only for buttons, chips and badges. */
    val pill: Shape = RoundedCornerShape(percent = 50)
    val card: Shape = RoundedCornerShape(24.dp)

    /** Corner radius of StatTile and ShortcutTile (Figma radius/lg, 16dp). Content cards use [card]. */
    val tile: Shape = RoundedCornerShape(16.dp)

    /** Icon tile inside a ShortcutTile (Figma: ShortcutTile / Icon tile, 10dp). */
    val iconTile: Shape = RoundedCornerShape(10.dp)

    /**
     * Bottom sheet corners (Figma BottomSheet, 24dp). Only the top corners are rounded, since the sheet sits on the
     * bottom edge. Both the modal and the content use this one shape.
     */
    val sheet: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    /** Toast pill (Figma: Toast / radius 28). */
    val toast: Shape = RoundedCornerShape(28.dp)
    val button: Shape = pill

    /** Corner radius of a sponsor's monogram mark (Figma: SponsorLogo / Mark, 6dp). */
    val mark: Shape = RoundedCornerShape(6.dp)

    /** Corner radius of a SelectableCard checkbox (Figma: Checkbox, 2dp). */
    val checkbox: Shape = RoundedCornerShape(2.dp)
}

internal val LocalShapeTokens = staticCompositionLocalOf { Android254ShapeTokens }
