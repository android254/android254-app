package ke.kotlinke.android254.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper

/** Shapes, spacing scale, and elevation levels with their Primary Glow, for checking against Figma Foundations. */
@Composable
fun ShapeSpacingShowcase(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    val elevation = Android254Theme.elevation
    val cardColor = Android254Theme.extendedColors.surfaceCard
    val tokens = Android254ShapeTokens

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.space24),
    ) {
        ShowcaseSection("Shapes") {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space12)) {
                ShapeSample("xs 4", MaterialTheme.shapes.extraSmall)
                ShapeSample("sm 8", MaterialTheme.shapes.small)
                ShapeSample("md 12", MaterialTheme.shapes.medium)
                ShapeSample("lg 16", MaterialTheme.shapes.large)
                ShapeSample("xl 24", MaterialTheme.shapes.extraLarge)
                ShapeSample("pill", tokens.pill)
                ShapeSample("tile 16", tokens.tile)
                ShapeSample("icon tile 10", tokens.iconTile)
            }
        }

        ShowcaseSection("Spacing") {
            val steps =
                listOf(
                    "2" to spacing.space2,
                    "4" to spacing.space4,
                    "8" to spacing.space8,
                    "12" to spacing.space12,
                    "16" to spacing.space16,
                    "20" to spacing.space20,
                    "24" to spacing.space24,
                    "32" to spacing.space32,
                    "40" to spacing.space40,
                    "48" to spacing.space48,
                    "64" to spacing.space64,
                )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                steps.forEach { (label, size) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(spacing.space40),
                        )
                        Box(
                            Modifier
                                .width(size)
                                .height(spacing.space8)
                                .background(MaterialTheme.colorScheme.primary, tokens.pill),
                        )
                    }
                }
            }
        }

        ShowcaseSection("Elevation") {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space24)) {
                ElevationSample("Level 1", elevation.level1, tokens.card, cardColor)
                ElevationSample("Level 2", elevation.level2, tokens.card, cardColor)
                ElevationSample("Level 3", elevation.level3, tokens.card, cardColor)
                ElevationSample("Glow", elevation.primaryGlow, tokens.card, MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ShowcaseSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@Composable
private fun ShapeSample(
    label: String,
    shape: Shape,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(Android254Theme.spacing.space48)
                .background(MaterialTheme.colorScheme.secondaryContainer, shape),
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ElevationSample(
    label: String,
    shadows: List<Shadow>,
    shape: Shape,
    color: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(Android254Theme.spacing.space64)
                .elevation(shadows, shape)
                .background(color, shape),
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Android254ComponentPreviews
@Composable
private fun ShapeSpacingShowcasePreview() {
    ComponentPreviewWrapper {
        ShapeSpacingShowcase()
    }
}
