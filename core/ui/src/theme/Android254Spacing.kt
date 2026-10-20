package ke.kotlinke.android254.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** Spacing scale from Figma Foundations (space/2 … space/64, node 56:340). No 6, 10 or 14. */
@Immutable
object Android254Spacing {
    val space2 = 2.dp
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp
    val space40 = 40.dp
    val space48 = 48.dp
    val space64 = 64.dp

    /** Horizontal inset for screen content. */
    val screenMargin = space16

    /** Inner padding of cards. */
    val cardPadding = space16

    /** Gap between stacked items. */
    val stackGap = space12

    /** Gap between an icon and its label, or between inline items. */
    val inlineGap = space8

    /** Gap between sections of a screen. */
    val sectionGap = space32
}

internal val LocalSpacing = staticCompositionLocalOf { Android254Spacing }
