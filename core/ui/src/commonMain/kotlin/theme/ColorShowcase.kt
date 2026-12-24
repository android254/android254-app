package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper

private data class Swatch(
    val name: String,
    val color: Color,
    val onColor: Color? = null,
)

/** Scrollable grid of every colour role and extended colour, plus the brand gradient. */
@Composable
fun ColorShowcase(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val ext = Android254Theme.extendedColors
    val swatches =
        listOf(
            Swatch("primary", cs.primary, cs.onPrimary),
            Swatch("onPrimary", cs.onPrimary, cs.primary),
            Swatch("primaryContainer", cs.primaryContainer, cs.onPrimaryContainer),
            Swatch("onPrimaryContainer", cs.onPrimaryContainer, cs.primaryContainer),
            Swatch("inversePrimary", cs.inversePrimary, cs.inverseSurface),
            Swatch("secondary", cs.secondary, cs.onSecondary),
            Swatch("onSecondary", cs.onSecondary, cs.secondary),
            Swatch("secondaryContainer", cs.secondaryContainer, cs.onSecondaryContainer),
            Swatch("onSecondaryContainer", cs.onSecondaryContainer, cs.secondaryContainer),
            Swatch("tertiary", cs.tertiary, cs.onTertiary),
            Swatch("onTertiary", cs.onTertiary, cs.tertiary),
            Swatch("tertiaryContainer", cs.tertiaryContainer, cs.onTertiaryContainer),
            Swatch("onTertiaryContainer", cs.onTertiaryContainer, cs.tertiaryContainer),
            Swatch("error", cs.error, cs.onError),
            Swatch("onError", cs.onError, cs.error),
            Swatch("errorContainer", cs.errorContainer, cs.onErrorContainer),
            Swatch("onErrorContainer", cs.onErrorContainer, cs.errorContainer),
            Swatch("background", cs.background, cs.onBackground),
            Swatch("onBackground", cs.onBackground, cs.background),
            Swatch("surface", cs.surface, cs.onSurface),
            Swatch("onSurface", cs.onSurface, cs.surface),
            Swatch("onSurfaceVariant", cs.onSurfaceVariant, cs.surface),
            Swatch("surfaceVariant", cs.surfaceVariant, cs.onSurfaceVariant),
            Swatch("surfaceDim", cs.surfaceDim, cs.onSurface),
            Swatch("surfaceBright", cs.surfaceBright, cs.onSurface),
            Swatch("surfaceContainerLowest", cs.surfaceContainerLowest, cs.onSurface),
            Swatch("surfaceContainerLow", cs.surfaceContainerLow, cs.onSurface),
            Swatch("surfaceContainer", cs.surfaceContainer, cs.onSurface),
            Swatch("surfaceContainerHigh", cs.surfaceContainerHigh, cs.onSurface),
            Swatch("surfaceContainerHighest", cs.surfaceContainerHighest, cs.onSurface),
            Swatch("inverseSurface", cs.inverseSurface, cs.inverseOnSurface),
            Swatch("inverseOnSurface", cs.inverseOnSurface, cs.inverseSurface),
            Swatch("outline", cs.outline, cs.surface),
            Swatch("outlineVariant", cs.outlineVariant, cs.onSurface),
            Swatch("surfaceTint", cs.surfaceTint, cs.onPrimary),
            Swatch("scrim", cs.scrim, cs.surface),
            Swatch("success", ext.success, ext.onSuccess),
            Swatch("onSuccess", ext.onSuccess, ext.success),
            Swatch("successContainer", ext.successContainer, ext.onSuccessContainer),
            Swatch("onSuccessContainer", ext.onSuccessContainer, ext.successContainer),
            Swatch("warning", ext.warning, ext.onWarning),
            Swatch("onWarning", ext.onWarning, ext.warning),
            Swatch("warningContainer", ext.warningContainer, ext.onWarningContainer),
            Swatch("onWarningContainer", ext.onWarningContainer, ext.warningContainer),
            Swatch("surfaceCard", ext.surfaceCard, cs.onSurface),
            Swatch("qrPlate", ext.qrPlate, cs.onSurface),
        )

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize().padding(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Android254Theme.brand.kotlinGradient, RoundedCornerShape(12.dp)),
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(Android254Theme.brand.kotlinMark, RoundedCornerShape(12.dp)),
            )
        }
        items(swatches) { swatch -> SwatchTile(swatch) }
    }
}

@Composable
private fun SwatchTile(swatch: Swatch) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(swatch.color, RoundedCornerShape(8.dp))
            .padding(8.dp),
    ) {
        Text(
            text = swatch.name,
            style = MaterialTheme.typography.labelSmall,
            color = swatch.onColor ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun ColorShowcasePreview() {
    ComponentPreviewWrapper {
        ColorShowcase()
    }
}
