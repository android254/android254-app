package ke.kotlinke.android254.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import coil3.SingletonImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Sizes
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** A sponsor's logos. [iconUrl] fills the 48dp tile in a SponsorRow; [wideUrl] is the wide logo. Null means no logo. */
@Immutable
data class SponsorLogo(
    val iconUrl: String? = null,
    val wideUrl: String? = null,
)

/** A sponsor for a SponsorLogoRow: the [name] (read by TalkBack and used for the monogram) and an optional [logo]. */
@Immutable
data class Sponsor(
    val name: String,
    val logo: SponsorLogo? = null,
)

/** The letter shown on a sponsor's placeholder mark: the first letter of [name], upper-cased. Empty for a blank name. */
internal fun sponsorMonogram(name: String): String = name.trim().take(1).uppercase()

/**
 * The URL a Wide tile in a SponsorLogoRow draws: the icon when there is one, otherwise the wide logo, otherwise null,
 * which shows the monogram. Pure, so it's unit-tested in `SponsorRowTest`.
 */
internal fun sponsorRowLogoUrl(logo: SponsorLogo?): String? = logo?.iconUrl ?: logo?.wideUrl

/** How a SponsorLogoRow splits its sponsors: the [shown] tiles and the number left for a "+N" overflow tile. */
internal data class SponsorStack(
    val shown: List<Sponsor>,
    val overflow: Int,
)

/**
 * How a SponsorLogoRow splits [sponsors] between tiles and a "+N" overflow tile. Up to [maxVisible] sponsors all
 * show as tiles. With more, the last tile becomes the overflow, so the row never shows more than [maxVisible] tiles
 * in all. Pure, so it's unit-tested in `SponsorRowTest`.
 */
internal fun sponsorLogoStack(
    sponsors: List<Sponsor>,
    maxVisible: Int,
): SponsorStack {
    val limit =
        if (sponsors.size > maxVisible) {
            maxVisible - 1
        } else {
            maxVisible
        }
    return SponsorStack(shown = sponsors.take(limit), overflow = (sponsors.size - limit).coerceAtLeast(0))
}

// region Backdrop

/** WCAG relative luminance of a colour with channels in 0..1 (sRGB, linearised). */
internal fun relativeLuminance(
    red: Float,
    green: Float,
    blue: Float,
): Float = 0.2126f * linearChannel(red) + 0.7152f * linearChannel(green) + 0.0722f * linearChannel(blue)

internal fun relativeLuminance(color: Color): Float = relativeLuminance(color.red, color.green, color.blue)

private fun linearChannel(channel: Float): Float =
    if (channel <= 0.03928f) {
        channel / 12.92f
    } else {
        ((channel + 0.055f) / 1.055f).pow(2.4f)
    }

/**
 * The mean relative luminance of the opaque pixels in [pixels] (ARGB ints). Pixels with an alpha below the token's
 * threshold are skipped, so transparent margins don't count. Returns null when every pixel is transparent.
 */
internal fun averageLuminance(pixels: IntArray): Float? {
    val threshold = Android254Theme.logoBackdrop.ALPHA_THRESHOLD
    var total = 0f
    var count = 0
    for (argb in pixels) {
        if (argb ushr 24 < threshold) {
            continue
        }
        total +=
            relativeLuminance(
                red = (argb shr 16 and 0xFF) / 255f,
                green = (argb shr 8 and 0xFF) / 255f,
                blue = (argb and 0xFF) / 255f,
            )
        count++
    }
    return if (count == 0) {
        null
    } else {
        total / count
    }
}

/** The WCAG contrast ratio between two relative luminances, from 1 to 21. */
internal fun contrastRatio(
    l1: Float,
    l2: Float,
): Float {
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * The backdrop for a wide logo of [logoLuminance]. It's [plate] when the logo reaches the token's contrast ratio
 * (3:1) against it. Otherwise it's whichever of [plate] and [inverse] contrasts more with the logo.
 */
internal fun wideLogoBackdrop(
    logoLuminance: Float,
    plate: Color,
    inverse: Color,
): Color {
    val plateContrast = contrastRatio(logoLuminance, relativeLuminance(plate))
    if (plateContrast >= Android254Theme.logoBackdrop.MIN_CONTRAST_RATIO) {
        return plate
    }
    val inverseContrast = contrastRatio(logoLuminance, relativeLuminance(inverse))
    return if (inverseContrast > plateContrast) {
        inverse
    } else {
        plate
    }
}

/** ARGB int of [color], with each channel rounded from 0..1 to 0..255. */
private fun argbOf(color: Color): Int {
    fun channel(value: Float): Int = (value * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (channel(color.alpha) shl 24) or
        (channel(color.red) shl 16) or
        (channel(color.green) shl 8) or
        channel(color.blue)
}

/**
 * The average luminance of [logo] as drawn into a small software ImageBitmap. The bitmap is read back with
 * `toPixelMap()`. Returns null when every sampled pixel is transparent.
 */
internal fun measureLogoLuminance(
    logo: Painter,
    density: Density,
    layoutDirection: LayoutDirection,
): Float? {
    val side = Android254Theme.logoBackdrop.SAMPLE_SIZE
    val bounds = Size(side.toFloat(), side.toFloat())
    val bitmap = ImageBitmap(side, side)
    CanvasDrawScope().draw(density, layoutDirection, Canvas(bitmap), bounds) {
        with(logo) { draw(bounds) }
    }
    val pixelMap = bitmap.toPixelMap()
    val pixels = IntArray(side * side) { index -> argbOf(pixelMap[index % side, index / side]) }
    return averageLuminance(pixels)
}

/**
 * Loads the logo at [url] with Coil and returns its painter once it has loaded successfully. Returns null while it
 * loads, on error, and when [url] is null, so the caller shows the monogram. [measurable] applies the platform's
 * request options for a logo that is measured (see `measurableLogoOptions`).
 */
@Composable
private fun rememberLoadedLogo(
    url: String?,
    measurable: Boolean,
): Painter? {
    val context = LocalPlatformContext.current
    val model =
        remember(url, measurable, context) {
            url?.let { data ->
                val builder = ImageRequest.Builder(context).data(data)
                (
                    if (measurable) {
                        builder.measurableLogoOptions()
                    } else {
                        builder
                    }
                ).build()
            }
        }
    val painter = rememberAsyncImagePainter(model = model, imageLoader = SingletonImageLoader.get(context))
    val loaded by produceState(initialValue = false, key1 = painter) {
        painter.state.collect { value = it is AsyncImagePainter.State.Success }
    }
    return if (loaded) {
        painter
    } else {
        null
    }
}

/**
 * The plate behind a wide logo. It's the default plate when there's no logo or it can't be measured (for example,
 * every pixel is transparent). Otherwise it's [wideLogoBackdrop] for the logo's measured luminance.
 */
@Composable
private fun rememberLogoBackdrop(
    logo: Painter?,
    logoUrl: String?,
): Color {
    val colorScheme = MaterialTheme.colorScheme
    val plate = colorScheme.surfaceContainerLowest
    val inverse = colorScheme.inverseSurface
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    // The URL is in the key: a reused Coil painter can keep its drawable across URLs, so the painter alone goes stale.
    val luminance = remember(logo, logoUrl) { logo?.let { measureLogoLuminance(it, density, layoutDirection) } }
    return luminance?.let { wideLogoBackdrop(it, plate, inverse) } ?: plate
}

// endregion

/**
 * A single sponsor attribution row: the [label] ("Supported by") as the overline, the sponsor's [name], the [roleLine]
 * (for example "Venue partner · Gold sponsor") and a chevron. The sponsor's [logo] `iconUrl` fills the 48dp tile at the
 * start, loaded by Coil. Without one, or while it loads or fails, a monogram of the name is drawn. The whole row is one
 * button, and [onClick] runs on tap. The logo is decorative, because the name is in the text.
 */
@Composable
fun SponsorRow(
    label: String,
    name: String,
    roleLine: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    logo: SponsorLogo? = null,
) {
    val icon = rememberLoadedLogo(url = logo?.iconUrl, measurable = false)
    SponsorRowBody(label = label, name = name, roleLine = roleLine, onClick = onClick, modifier = modifier, logo = icon)
}

/** The stateless SponsorRow: [logo] is the loaded icon painter, or null for the monogram. Previews render this. */
@Composable
internal fun SponsorRowBody(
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
 * [sponsors], at equal widths. Each tile draws the sponsor's icon when it has one, then its wide logo, then the
 * monogram and name. Up to [maxVisible] sponsors show as tiles. With more, the last tile becomes a "+N" overflow tile,
 * so the row holds [maxVisible] tiles at most. The row is display-only, so tiles aren't buttons. [maxVisible] must be
 * at least 2.
 */
@Composable
fun SponsorLogoRow(
    label: String,
    sponsors: List<Sponsor>,
    maxVisible: Int = 3,
    modifier: Modifier = Modifier,
) {
    require(maxVisible >= 2) { "maxVisible must be at least 2 so an overflow tile fits beside a logo" }
    val stack = sponsorLogoStack(sponsors, maxVisible)
    SponsorLogoRowLayout(label = label, overflow = stack.overflow, modifier = modifier) {
        stack.shown.forEach { sponsor ->
            SponsorWideTile(
                name = sponsor.name,
                logoUrl = sponsorRowLogoUrl(sponsor.logo),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** The label and the tiles of a SponsorLogoRow, with the "+[overflow]" tile at the end when there's any overflow. */
@Composable
internal fun SponsorLogoRowLayout(
    label: String,
    overflow: Int,
    modifier: Modifier = Modifier,
    tiles: @Composable RowScope.() -> Unit,
) {
    val spacing = Android254Theme.spacing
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
            tiles()
            if (overflow > 0) {
                SponsorOverflowTile(count = overflow)
            }
        }
    }
}

/** The 48dp square tile at the start of a SponsorRow: the logo fitted inside, or a monogram when there's none. */
@Composable
private fun SponsorLogoTile(
    name: String,
    logo: Painter?,
) {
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

/**
 * A Wide sponsor tile for a SponsorLogoRow. It loads [logoUrl] with Coil and draws the logo once it has loaded.
 * While it loads, on error, or with no URL, it shows the monogram and name. The tile reads as one node.
 */
@Composable
private fun SponsorWideTile(
    name: String,
    logoUrl: String?,
    modifier: Modifier = Modifier,
) {
    val logo = rememberLoadedLogo(url = logoUrl, measurable = true)
    SponsorWideTileBody(name = name, logo = logo, logoUrl = logoUrl, modifier = modifier)
}

/**
 * The stateless Wide tile: [logo] is the loaded painter, or null for the monogram and name. The plate's colour is
 * chosen from the logo's luminance (see [rememberLogoBackdrop]). [logoUrl] is the URL [logo] was loaded from; it keys
 * the luminance so a new URL is measured again. Previews pass a painter without a URL.
 */
@Composable
internal fun SponsorWideTileBody(
    name: String,
    logo: Painter?,
    modifier: Modifier = Modifier,
    logoUrl: String? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val spacing = Android254Theme.spacing
    val backdrop = rememberLogoBackdrop(logo, logoUrl)
    SponsorPlate(
        modifier.height(Android254Sizes.logoTile).semantics(mergeDescendants = true) {},
        backdrop = backdrop,
    ) {
        if (logo != null) {
            Image(
                painter = logo,
                contentDescription = name,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = spacing.space8, vertical = spacing.space4),
                contentScale = ContentScale.Fit,
            )
        } else {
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
}

/** The "+N" tile at the end of a SponsorLogoRow. Its TalkBack label says how many more sponsors there are. */
@Composable
private fun SponsorOverflowTile(count: Int) {
    val overflowLabel = stringResource(Android254Strings.SponsorOverflow, count)
    SponsorPlate(
        Modifier
            .width(Android254Sizes.sponsorOverflowWidth)
            .height(Android254Sizes.logoTile)
            .clearAndSetSemantics { contentDescription = overflowLabel },
    ) {
        Text(
            text = "+$count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * The plate behind a sponsor logo: surfaceContainerLowest with a 1dp outline and 12dp corners (Figma: Plate=Theme).
 * [backdrop] changes only the fill, so a wide logo's plate keeps the same shape and border.
 */
@Composable
private fun SponsorPlate(
    modifier: Modifier,
    backdrop: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier
            .background(backdrop, shape)
            .border(Android254Theme.sizes.outlineBorder, colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** A logo for previews, as a flat colour. Previews never reach Coil. */
enum class SponsorLogoTone { None, Light, Dark, Mid }

/** The painter for a preview [SponsorLogoTone]: null for none, otherwise a flat colour that tests both backdrops. */
@Composable
private fun SponsorLogoTone.painter(): Painter? {
    val colorScheme = MaterialTheme.colorScheme
    return when (this) {
        SponsorLogoTone.None -> null

        // qrPlate is white in both themes, so it's a light logo on the light and dark plates alike.
        SponsorLogoTone.Light -> ColorPainter(Android254Theme.extendedColors.qrPlate)

        SponsorLogoTone.Dark -> ColorPainter(colorScheme.scrim)

        SponsorLogoTone.Mid -> ColorPainter(colorScheme.outline)
    }
}

/** One SponsorRow sample: with a logo tone (none shows the monogram). */
data class SponsorRowSample(
    val tone: SponsorLogoTone,
)

class SponsorRowPreviewProvider : PreviewParameterProvider<SponsorRowSample> {
    override val values: Sequence<SponsorRowSample> =
        sequenceOf(
            SponsorRowSample(tone = SponsorLogoTone.None),
            SponsorRowSample(tone = SponsorLogoTone.Light),
        )
}

@Android254ComponentPreviews
@Composable
private fun SponsorRowPreview(
    @PreviewParameter(SponsorRowPreviewProvider::class) sample: SponsorRowSample,
) {
    ComponentPreviewWrapper {
        SponsorRowBody(
            label = "Supported by",
            name = "Kasha Health",
            roleLine = "Venue partner · Gold sponsor",
            onClick = {},
            logo = sample.tone.painter(),
        )
    }
}

/** One wide tile sample: a light, dark or mid-tone logo, or the monogram when [tone] is None. */
data class SponsorWideTileSample(
    val tone: SponsorLogoTone,
)

class SponsorWideTilePreviewProvider : PreviewParameterProvider<SponsorWideTileSample> {
    override val values: Sequence<SponsorWideTileSample> =
        SponsorLogoTone.entries.asSequence().map {
            SponsorWideTileSample(tone = it)
        }
}

@Android254ComponentPreviews
@Composable
private fun SponsorWideTilePreview(
    @PreviewParameter(SponsorWideTilePreviewProvider::class) sample: SponsorWideTileSample,
) {
    ComponentPreviewWrapper {
        SponsorWideTileBody(name = "Kasha Health", logo = sample.tone.painter(), modifier = Modifier.fillMaxWidth())
    }
}

/** One SponsorLogoRow sample: the tone of each shown tile, and how many sponsors overflow to a "+N" tile. */
data class SponsorLogoRowSample(
    val tones: List<SponsorLogoTone>,
    val overflow: Int,
)

class SponsorLogoRowPreviewProvider : PreviewParameterProvider<SponsorLogoRowSample> {
    override val values: Sequence<SponsorLogoRowSample> =
        sequenceOf(
            SponsorLogoRowSample(tones = listOf(SponsorLogoTone.None, SponsorLogoTone.None, SponsorLogoTone.None), overflow = 0),
            SponsorLogoRowSample(tones = listOf(SponsorLogoTone.Light, SponsorLogoTone.Dark, SponsorLogoTone.Mid), overflow = 0),
            SponsorLogoRowSample(tones = listOf(SponsorLogoTone.Light, SponsorLogoTone.Dark), overflow = 2),
        )
}

@Android254ComponentPreviews
@Composable
private fun SponsorLogoRowPreview(
    @PreviewParameter(SponsorLogoRowPreviewProvider::class) sample: SponsorLogoRowSample,
) {
    val names = listOf("Kasha", "Twiga", "Pesa")
    ComponentPreviewWrapper {
        SponsorLogoRowLayout(label = "Supported by", overflow = sample.overflow) {
            sample.tones.forEachIndexed { index, tone ->
                SponsorWideTileBody(
                    name = names[index],
                    logo = tone.painter(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
