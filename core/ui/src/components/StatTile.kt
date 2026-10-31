package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.ExtendedColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The StatTile tones from Figma (Indicators & identity: StatTile, Tone=Neutral to Tone=Error, node 72:248). */
enum class StatTileTone { Neutral, Primary, Success, Warning, Error }

/** The value's colour for a tone, from theme colour roles and the extended status colours. */
fun StatTileTone.valueColor(
    colorScheme: ColorScheme,
    extendedColors: ExtendedColors,
): Color =
    when (this) {
        StatTileTone.Neutral -> colorScheme.onSurface
        StatTileTone.Primary -> colorScheme.primary
        StatTileTone.Success -> extendedColors.success
        StatTileTone.Warning -> extendedColors.warning
        StatTileTone.Error -> colorScheme.error
    }

/**
 * The status glyph a tone shows beside its value, or null for a tone without one. Neutral and Primary have none in
 * Figma. Success, Warning and Error show check_circle, warning and error, each in the value's colour.
 */
fun StatTileTone.icon(): DrawableResource? =
    when (this) {
        StatTileTone.Neutral, StatTileTone.Primary -> null
        StatTileTone.Success -> Android254Icons.CheckCircle
        StatTileTone.Warning -> Android254Icons.Warning
        StatTileTone.Error -> Android254Icons.Error
    }

/**
 * A stat in a small card: a large [value] with an optional tone glyph, and a [label] under it. The value and label
 * read as one TalkBack node. It's not clickable, and it hugs its content, so give the caller's layout the width.
 *
 * The tone glyph is decorative: the tone isn't part of the spoken text, so TalkBack doesn't announce the status.
 * Colour and glyph show it on screen only.
 */
@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    tone: StatTileTone = StatTileTone.Neutral,
) {
    val spacing = Android254Theme.spacing
    val shapes = Android254Theme.shapes
    val sizes = Android254Theme.sizes
    val colorScheme = MaterialTheme.colorScheme
    val valueColor = tone.valueColor(colorScheme, Android254Theme.extendedColors)
    val icon = tone.icon()

    Column(
        modifier
            .semantics(mergeDescendants = true) {}
            .background(Android254Theme.extendedColors.surfaceCard, shapes.tile)
            .border(sizes.outlineBorder, colorScheme.outlineVariant, shapes.tile)
            .padding(spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.space4),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = valueColor,
            )
            if (icon != null) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(sizes.iconMd),
                    tint = valueColor,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

/** One StatTile sample for previews: a tone, shown with a sample value and label. */
data class StatTileSample(
    val tone: StatTileTone,
)

class StatTilePreviewProvider : PreviewParameterProvider<StatTileSample> {
    override val values: Sequence<StatTileSample> = StatTileTone.entries.asSequence().map { StatTileSample(it) }
}

@Android254ComponentPreviews
@Composable
private fun StatTilePreview(
    @PreviewParameter(StatTilePreviewProvider::class) sample: StatTileSample,
) {
    ComponentPreviewWrapper {
        StatTile(value = "8", label = "Meetups attended", tone = sample.tone)
    }
}
