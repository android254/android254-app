package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource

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

/**
 * The Android254 mark: the Kotlin K on a tile, from Figma `280:1130`. The tile follows `inverseSurface`, so it is
 * dark in light theme and light in dark theme. Launcher and store art use a fixed `#2F3037` instead.
 *
 * Use 36dp in the TopAppBar, 120dp for hero art, and 24dp as the minimum. Sizes below 24dp draw at 24dp.
 * The logo is decorative by default, for example next to the "Android254" wordmark. Pass `"Android254"` as
 * [contentDescription] when the logo stands alone.
 */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    contentDescription: String? = null,
) {
    val metrics = appLogoMetrics(size)
    val kotlinMark = Android254Theme.brand.kotlinMark
    val semanticsModifier =
        if (contentDescription != null) {
            Modifier.semantics {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        } else {
            Modifier
        }
    Box(
        modifier
            .then(semanticsModifier)
            .size(metrics.tile)
            .background(MaterialTheme.colorScheme.inverseSurface, RoundedCornerShape(metrics.corner)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Android254Icons.BrandKotlin),
            contentDescription = null,
            modifier =
                Modifier
                    .size(metrics.mark)
                    // The glyph spans 2..22 of its 24-unit viewport, so the gradient is fitted to the glyph, as in Figma.
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        inset(this.size.width / 12f) {
                            drawRect(kotlinMark, blendMode = BlendMode.SrcIn)
                        }
                    },
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun AppLogoPreview() {
    ComponentPreviewWrapper {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLogo(size = 24.dp)
            AppLogo(size = 36.dp)
            AppLogo(size = 56.dp)
            AppLogo(size = 120.dp)
        }
    }
}
