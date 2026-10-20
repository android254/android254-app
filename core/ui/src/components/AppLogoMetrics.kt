package ke.kotlinke.android254.core.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The sizes of an [AppLogo] tile and its K mark, from Figma `280:1130` (36dp tile, 8dp corner, 20dp mark). */
internal data class AppLogoMetrics(
    val tile: Dp,
    val corner: Dp,
    val mark: Dp,
)

/** Scales the Figma 36dp logo to [size], with the tile never smaller than 24dp. */
internal fun appLogoMetrics(size: Dp): AppLogoMetrics {
    val tile = maxOf(size, 24.dp)
    return AppLogoMetrics(
        tile = tile,
        corner = tile * 8f / 36f,
        mark = tile * 20f / 36f,
    )
}
