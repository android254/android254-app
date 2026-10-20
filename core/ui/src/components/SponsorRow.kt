package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.icons.Android254Icons
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource

/** The letter shown on a sponsor's placeholder mark: the first letter of [name], upper-cased. Empty for a blank name. */
internal fun sponsorMonogram(name: String): String = name.trim().take(1).uppercase()

/**
 * How a SponsorLogoRow splits [sponsors] between logo tiles and a "+N" overflow tile. Up to [maxVisible] sponsors all
 * show as tiles. With more, one of the tiles becomes the overflow, so the row never shows more than [maxVisible]
 * tiles in all. Pure, so it's unit-tested in `SponsorRowTest`.
 */
internal fun sponsorLogoStack(sponsors: List<String>, maxVisible: Int): AvatarStack {
    val limit = if (sponsors.size > maxVisible) maxVisible - 1 else maxVisible
    return avatarStack(sponsors, max = limit)
}

/**
 * A single sponsor attribution row: the [label] ("Supported by") as the overline, the sponsor's [name], the [roleLine]
 * (for example "Venue partner · Gold sponsor") and a chevron. The sponsor's [logo] fills the 48dp tile at the start;
 * without one, a monogram of the name is drawn instead. The whole row is one button, and [onClick] runs on tap.
 * The logo is decorative, because the name is in the text.
 */
@Composable
fun SponsorRow(
    label: String,
    name: String,
    roleLine: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    logo: Painter? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    ListItemBase(
        headline = name,
        headlineStyle = MaterialTheme.typography.titleSmall,
        headlineColor = colorScheme.onSurface,
        modifier = modifier,
        overline = label,
        supporting = roleLine,
        leading = { SponsorLogoTile(name = name, logo = logo) },
        trailing = {
            Icon(
                painter = painterResource(Android254Icons.ChevronRight),
                contentDescription = null,
                modifier = Modifier.size(Android254Sizes.iconLg),
                tint = colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
        overlineColor = colorScheme.onSurfaceVariant,
        supportingStyle = MaterialTheme.typography.bodySmall,
    )
}

/**
 * A row of sponsors for a "Supported by" section: the [label] as the overline, then one Wide tile per sponsor in
 * [sponsors], at equal widths. Up to [maxVisible] sponsors show as tiles. With more, the last tile becomes a "+N" overflow
 * tile, so the row holds [maxVisible] tiles at most. Tiles show each name with a monogram, because the row takes names
 * and no logos. The row is display-only, so tiles aren't buttons. [maxVisible] must be at least 2.
 */
@Composable
fun SponsorLogoRow(
    label: String,
    sponsors: List<String>,
    maxVisible: Int = 3,
    modifier: Modifier = Modifier,
) {
    require(maxVisible >= 2) { "maxVisible must be at least 2 so an overflow tile fits beside a logo" }
    val spacing = Android254Theme.spacing
    val stack = sponsorLogoStack(sponsors, maxVisible)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenMargin, vertical = spacing.space12),
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Text(
            text = label,
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
            stack.shown.forEach { name ->
                SponsorWideTile(name = name, modifier = Modifier.weight(1f))
            }
            if (stack.overflow > 0) {
                SponsorOverflowTile(count = stack.overflow)
            }
        }
    }
}

/** The 48dp square tile at the start of a SponsorRow: the logo fitted inside, or a monogram when there's none. */
@Composable
private fun SponsorLogoTile(name: String, logo: Painter?) {
    val colorScheme = MaterialTheme.colorScheme
    SponsorPlate(Modifier.size(Android254Sizes.logoTile)) {
        if (logo != null) {
            Image(
                painter = logo,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(Android254Theme.spacing.space4),
                contentScale = ContentScale.Fit,
            )
        } else {
            Box(
                Modifier
                    .size(Android254Sizes.sponsorMark)
                    .clip(Android254Theme.shapes.mark)
                    .background(colorScheme.tertiary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = sponsorMonogram(name),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A Wide sponsor tile for a SponsorLogoRow: a small monogram and the name. The tile reads as one node. */
@Composable
private fun SponsorWideTile(name: String, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val spacing = Android254Theme.spacing
    SponsorPlate(modifier.height(Android254Sizes.logoTile).semantics(mergeDescendants = true) {}) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = spacing.space8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            Box(
                Modifier
                    .size(Android254Sizes.sponsorMarkWide)
                    .clip(Android254Theme.shapes.mark)
                    .background(colorScheme.tertiary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = sponsorMonogram(name),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onTertiary,
                    maxLines = 1,
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

/** The "+N" tile at the end of a SponsorLogoRow. Its TalkBack label says how many more sponsors there are. */
@Composable
private fun SponsorOverflowTile(count: Int) {
    SponsorPlate(
        Modifier
            .width(Android254Sizes.sponsorOverflowWidth)
            .height(Android254Sizes.logoTile)
            .clearAndSetSemantics { contentDescription = "$count more sponsors" },
    ) {
        Text(
            text = "+$count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** The neutral plate behind a sponsor logo: surfaceContainerLowest with a 1dp outline and 12dp corners (Figma: Plate=Theme). */
@Composable
private fun SponsorPlate(modifier: Modifier, content: @Composable () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier
            .background(colorScheme.surfaceContainerLowest, shape)
            .border(Android254Theme.sizes.outlineBorder, colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** One SponsorRow sample: with a logo, or with the monogram. */
data class SponsorRowSample(val hasLogo: Boolean)

class SponsorRowPreviewProvider : PreviewParameterProvider<SponsorRowSample> {
    override val values: Sequence<SponsorRowSample> = sequenceOf(
        SponsorRowSample(hasLogo = false),
        SponsorRowSample(hasLogo = true),
    )
}

@Android254ComponentPreviews
@Composable
private fun SponsorRowPreview(@PreviewParameter(SponsorRowPreviewProvider::class) sample: SponsorRowSample) {
    ComponentPreviewWrapper {
        SponsorRow(
            label = "Supported by",
            name = "Kasha Health",
            roleLine = "Venue partner · Gold sponsor",
            onClick = {},
            logo = if (sample.hasLogo) ColorPainter(MaterialTheme.colorScheme.primary) else null,
        )
    }
}

/** One SponsorLogoRow sample: three sponsors fit, and four overflow to a "+2" tile. */
data class SponsorLogoRowSample(val sponsors: List<String>)

class SponsorLogoRowPreviewProvider : PreviewParameterProvider<SponsorLogoRowSample> {
    override val values: Sequence<SponsorLogoRowSample> = sequenceOf(
        SponsorLogoRowSample(sponsors = listOf("Kasha", "Twiga", "Pesa")),
        SponsorLogoRowSample(sponsors = listOf("Kasha", "Twiga", "Pesa", "Safaricom")),
    )
}

@Android254ComponentPreviews
@Composable
private fun SponsorLogoRowPreview(@PreviewParameter(SponsorLogoRowPreviewProvider::class) sample: SponsorLogoRowSample) {
    ComponentPreviewWrapper {
        SponsorLogoRow(label = "Supported by", sponsors = sample.sponsors)
    }
}
