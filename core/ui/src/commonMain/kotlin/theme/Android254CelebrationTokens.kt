package ke.kotlinke.android254.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sizes and confetti geometry for the celebrations (`components/Celebration.kt`). Figma's values, with their node IDs
 * in each KDoc. The timings stay with the components, since they describe the timeline rather than the layout.
 */
@Immutable
internal object Android254CelebrationTokens {
    /** The burst's box (Celebration `151:653`, 240x136dp), with everything centred on its middle. */
    val burstWidth: Dp = 240.dp
    val burstHeight: Dp = 136.dp

    /** The primaryContainer halo's radius at rest (Celebration `151:655`). */
    val haloRadius: Dp = 60.dp

    /** The Kotlin-gradient medallion's radius (Celebration `151:654`). */
    val medallionRadius: Dp = 48.dp

    /** The white icon's box, centred on the medallion (Celebration `151:656`). */
    val iconSize: Dp = 44.dp

    /** How far the title and body rise as they fade in (Celebration `151:670`, `151:671`). */
    val textRise: Dp = 12.dp

    /** The gap above the section, which is `Android254Spacing`'s 8dp rather than a new value. */
    val sectionTopPadding: Dp = Android254Spacing.space8
}

/** The confetti token colours Figma uses: primary, inversePrimary, success, warning, error. */
internal enum class ConfettiColor { Primary, InversePrimary, Success, Warning, Error }

/**
 * A confetti piece, in dp from the burst centre. It rests at ([restX], [restY]), sized [width] x [height] (a dot when
 * [round]), and starts the burst offset by ([fromX], [fromY]) from there, as Figma's keyframes do. Rotations are in
 * degrees.
 */
internal class ConfettiPiece(
    val restX: Dp,
    val restY: Dp,
    val fromX: Dp,
    val fromY: Dp,
    val fromDegrees: Float,
    val toDegrees: Float,
    val width: Dp,
    val height: Dp,
    val round: Boolean,
    val color: ConfettiColor,
    val cornerRadius: Dp = 2.dp,
)

// Confetti (151:658–151:669) in burst order. Rest = the layer's centre minus (120, 68); rotations from radians.
internal val Pieces =
    listOf(
        ConfettiPiece(-97.dp, -33.dp, 97.dp, 33.dp, 120f, 0f, 10.dp, 10.dp, round = true, ConfettiColor.Primary),
        ConfettiPiece(-73.4f.dp, 32.7f.dp, 76.dp, (-35).dp, -182f, -25f, 8.dp, 14.dp, round = false, ConfettiColor.Success),
        ConfettiPiece(-87.dp, (-3).dp, 87.dp, 3.dp, 194f, 0f, 6.dp, 6.dp, round = true, ConfettiColor.Warning),
        ConfettiPiece(81.dp, (-39).dp, (-81).dp, 39.dp, -231f, 0f, 10.dp, 10.dp, round = true, ConfettiColor.Success),
        ConfettiPiece(90.dp, 24.1f.dp, (-94).dp, (-23).dp, 178f, 30f, 8.dp, 14.dp, round = false, ConfettiColor.Primary),
        ConfettiPiece(65.dp, 47.dp, (-65).dp, (-47).dp, -185f, 0f, 6.dp, 6.dp, round = true, ConfettiColor.Error),
        ConfettiPiece(-56.3f.dp, (-58).dp, 58.dp, 54.dp, 177f, -45f, 8.dp, 8.dp, round = false, ConfettiColor.Warning),
        ConfettiPiece(51.dp, (-59).dp, (-51).dp, 59.dp, -139f, 0f, 6.dp, 6.dp, round = true, ConfettiColor.Primary),
        ConfettiPiece(-108.dp, 46.dp, 108.dp, (-46).dp, 176f, 0f, 8.dp, 8.dp, round = true, ConfettiColor.InversePrimary),
        ConfettiPiece(106.2f.dp, -13.9f.dp, (-105).dp, 13.dp, -228f, -15f, 6.dp, 10.dp, round = false, ConfettiColor.Warning),
        ConfettiPiece(-63.dp, 59.dp, 63.dp, (-59).dp, 130f, 0f, 6.dp, 6.dp, round = true, ConfettiColor.Success),
        ConfettiPiece(35.7f.dp, 58.dp, (-34).dp, (-62).dp, -212f, -45f, 8.dp, 8.dp, round = false, ConfettiColor.Primary),
    )

/*
 * BadgeWrap's specks (289:1183), in dp from the badge centre. Each one bursts out of the centre. Their timing follows
 * Figma's motion storyboard (289:25594): they start once the badge rests at 300ms, one stagger step apart, not the
 * 80ms start the ramble used. See `celebrateToastSpeckStartMillis`.
 */
internal val ToastPieces =
    listOf(
        ConfettiPiece((-21).dp, (-15).dp, 21.dp, 15.dp, 150f, 0f, 6.dp, 6.dp, round = true, ConfettiColor.Success),
        ConfettiPiece(18.2f.dp, (-21.8f).dp, (-18.2f).dp, 21.8f.dp, -180f, -30f, 5.dp, 8.dp, round = false, ConfettiColor.Warning, 1.5f.dp),
        ConfettiPiece(21.dp, 13.dp, (-21).dp, (-13).dp, -150f, 0f, 6.dp, 6.dp, round = true, ConfettiColor.InversePrimary),
        ConfettiPiece((-18.8f).dp, 14.2f.dp, 18.8f.dp, (-14.2f).dp, 120f, -30f, 5.dp, 8.dp, round = false, ConfettiColor.Error, 1.5f.dp),
        ConfettiPiece(0.dp, (-25).dp, 0.dp, 25.dp, 150f, 0f, 4.dp, 4.dp, round = true, ConfettiColor.Primary),
    )

/** The confetti colours from the theme, keyed by token. */
@Composable
internal fun confettiColors(): Map<ConfettiColor, Color> {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColors = Android254Theme.extendedColors
    return ConfettiColor.entries.associateWith {
        when (it) {
            ConfettiColor.Primary -> colorScheme.primary
            ConfettiColor.InversePrimary -> colorScheme.inversePrimary
            ConfettiColor.Success -> extendedColors.success
            ConfettiColor.Warning -> extendedColors.warning
            ConfettiColor.Error -> colorScheme.error
        }
    }
}
